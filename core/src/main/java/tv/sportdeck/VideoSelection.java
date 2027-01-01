package tv.sportdeck;

import java.util.*;

/** A single tuning session. Site labels are hints, dimensions come from the native decoder. */
final class VideoSelection {
  // Discovery can replace its first choice. Preserve a missing feed by label, never by row index.
  static final class Outage {
    final String label;
    final long time;

    Outage(String label, long time) {
      this.label = label;
      this.time = time;
    }
  }

  final List<String> labels;
  static final int SETTLE_MS = 3600;

  static boolean steady(long elapsed, long played) {
    return elapsed >= SETTLE_MS && played >= elapsed - 600 && played <= elapsed + 1000;
  }

  private final LiveRules rules;
  private final int[] widths, heights;
  private final boolean[] tried;
  private final long[] retryAt;
  private final Map<Integer, String> decoded = new HashMap<>();
  private int best = -1;
  private boolean automatic = true;

  VideoSelection(List<String> labels) {
    this(labels, LiveRules.BUNDLED);
  }

  VideoSelection(List<String> labels, LiveRules rules) {
    this(labels, rules, null);
  }

  VideoSelection(List<String> labels, LiveRules rules, Outage failed) {
    this.rules = rules;
    this.labels = labels;
    widths = new int[labels.size()];
    heights = new int[labels.size()];
    tried = new boolean[labels.size()];
    retryAt = new long[labels.size()];
    if (failed != null) {
      int index = labels.indexOf(failed.label);
      if (index > 0) missing(index, failed.time);
    }
  }

  String name(int i, boolean english) {
    return FeedExperience.shortName(labels.get(i), english);
  }

  String display(int i, boolean english) {
    return rules.display(labels.get(i), english);
  }

  void missing(int i, long now) {
    retryAt[i] = now + LiveTuning.TTL;
  }

  long retryDeadline(int i) {
    return retryAt[i];
  }

  boolean unavailable(int i, long now) {
    return retryAt[i] > now;
  }

  boolean canSelect(int index, int playing, long now) {
    return index == playing || !unavailable(index, now);
  }

  long nextChange(long now) {
    long next = Long.MAX_VALUE;
    for (long deadline : retryAt) if (deadline > now) next = Math.min(next, deadline);
    return next;
  }

  static int firstVisible(int index, int size) {
    return Math.max(0, Math.min(index - 3, size - 7));
  }

  String status(LiveTuning tuning, int index, int rendered, boolean paused, boolean en, long now) {
    if (index == rendered) {
      String state = paused ? (en ? "Paused" : "已暂停") : (en ? "Playing" : "正在播放");
      return decodedSize(index).isEmpty() ? state : state + "  " + decodedSize(index);
    }
    if (unavailable(index, now)) return en ? "Unavailable" : "暂不可用";
    if (tuning.loading(index)) return en ? "Checking…" : "检查中…";
    if (tuning.get(index, now) != null) return en ? "Available" : "可用";
    return "";
  }

  static String pauseTime(long ms) {
    long sec = Math.max(0, ms / 1000);
    return sec >= 3600
        ? String.format(Locale.ROOT, "%d:%02d:%02d", sec / 3600, sec / 60 % 60, sec % 60)
        : String.format(Locale.ROOT, "%02d:%02d", sec / 60, sec % 60);
  }

  boolean automatic() {
    return automatic;
  }

  void manual() {
    automatic = false;
  }

  String quality(int i) {
    return heights[i] > 0 && widths[i] > 0 ? widths[i] + " × " + heights[i] : "";
  }

  String decodedSize(int index) {
    String value = decoded.get(index);
    return value == null ? "" : value;
  }

  void measured(int i, int width, int height) {
    if (width > 0 && height > 0) {
      widths[i] = width;
      heights[i] = height;
    }
  }

  boolean better(int candidate, int playing) {
    return heights[candidate] > heights[playing]
        && widths[candidate] > 0
        && LiveSources.chinese(labels.get(candidate)) == LiveSources.chinese(labels.get(playing));
  }

  // Stop at the first native Full HD stream. Never trade commentary for more pixels.
  int prepared(int i, boolean timeLeft) {
    tried[i] = true;
    if (!automatic) return i;
    if (best < 0 || heights[i] > heights[best]) best = i;
    if (timeLeft && heights[i] < 1080) {
      int next = next(i);
      if (next >= 0 && LiveSources.chinese(labels.get(i)) == LiveSources.chinese(labels.get(next)))
        return next;
    }
    automatic = false;
    return best;
  }

  int failed(int i, boolean timeLeft) {
    tried[i] = true;
    if (!automatic) return -1;
    if (best >= 0 && best != i) {
      automatic = false;
      return best;
    }
    best = -1;
    return timeLeft ? next(i) : -1;
  }

  private int next(int i) {
    for (int j = i + 1; j < labels.size(); j++) if (!tried[j]) return j;
    return -1;
  }

  void rendered(int index, int w, int h) {
    if (w > 0 && h > 0) {
      measured(index, w, h);
      decoded.put(index, quality(index));
    }
  }

  String rowStatus(
      LiveTuning tuning,
      int index,
      int playing,
      boolean paused,
      boolean en,
      long now,
      boolean focused) {
    if (playing == index || tuning.loading(index))
      return status(tuning, index, playing, paused, en, now);
    if (unavailable(index, now))
      return focused
          ? ((retryAt[index] - now + 999) / 1000) + (en ? "s to retry" : " 秒后重试")
          : status(tuning, index, playing, paused, en, now);
    if (retryAt[index] > 0 && tuning.get(index, now) == null) return en ? "Retry" : "可重试";
    if (decoded.containsKey(index)) return (en ? "Last " : "上次 ") + decoded.get(index);
    return status(tuning, index, playing, paused, en, now);
  }
}
