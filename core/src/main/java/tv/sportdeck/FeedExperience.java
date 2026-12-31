package tv.sportdeck;

import java.util.*;

/** Short-lived, in-memory statistics. A label only means something for one event. */
final class FeedExperience {
  private static final long WINDOW = 30 * 60 * 1000L;

  static final class Sample {
    private int starts, stalls, failures;
    private long warmup, timestamp, stalledAt, lastFailure;
    private String dimensions = "";

    int penalty(boolean fast) {
      int start = starts == 0 ? 6000 : (int) Math.min(20000, warmup);
      return start + stalls * (fast ? 1000 : 11000) + failures * 20000;
    }

    String describe(boolean en) {
      if (failures > 0 && lastFailure == timestamp) return en ? "Last start failed" : "上次失败";
      if (stalls > 0) return stalls + (en ? " stalls" : " 次卡顿");
      return starts == 0
          ? (en ? "Unplayed" : "未播放")
          : String.format(Locale.ROOT, "%.1f s", warmup / 1000f) + (en ? " start" : " 起播");
    }
  }

  private final Map<String, Sample> recent =
      new LinkedHashMap<String, Sample>(32, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Sample> row) {
          return size() > 64;
        }
      };
  private final Deque<Long> starts = new ArrayDeque<>();
  private long lastStart;

  private Sample sample(String game, String label, long now, boolean create) {
    String id = game + "/" + label;
    Sample s = recent.get(id);
    if (s != null && (now < s.timestamp || now - s.timestamp > WINDOW)) {
      recent.remove(id);
      s = null;
    }
    if (s == null && create) recent.put(id, s = new Sample());
    return s;
  }

  void first(String game, String label, long ms, int width, int height, long now) {
    Sample s = sample(game, label, now, true);
    s.timestamp = now;
    s.warmup = s.starts++ == 0 ? ms : (s.warmup + ms) / 2;
    s.failures /= 2;
    s.stalls /= 2;
    if (width > 0 && height > 0) s.dimensions = width + " × " + height;
    if (now - lastStart > WINDOW) starts.clear();
    lastStart = now;
    starts.addLast(ms);
    if (starts.size() > 9) starts.removeFirst();
  }

  void dimensions(String game, String label, int width, int height, long now) {
    Sample s = sample(game, label, now, false);
    if (s != null && width > 0 && height > 0) s.dimensions = width + " × " + height;
  }

  void fail(String game, String label, long now) {
    Sample s = sample(game, label, now, true);
    s.lastFailure = s.timestamp = now;
    s.failures = Math.min(5, s.failures + 1);
  }

  boolean stall(String game, String label, long now) {
    Sample s = sample(game, label, now, true);
    if (s.stalls > 0 && now - s.stalledAt < 2500) return false;
    s.stalledAt = s.timestamp = now;
    s.stalls = Math.min(8, s.stalls + 1);
    return s.stalls >= 2;
  }

  long slow(long now) {
    if (starts.isEmpty() || now - lastStart > WINDOW) return 6500;
    List<Long> times = new ArrayList<>(starts);
    Collections.sort(times);
    return Math.max(4200, Math.min(14500, times.get(times.size() / 2) * 2 + 800));
  }

  private static String language(String label, boolean en) {
    if (LiveSources.chinese(label)) return en ? "Chinese" : "中文解说";
    if (label.contains("原声")) return en ? "Original audio" : "原声";
    return en ? "Language unknown" : "解说未知";
  }

  private static String number(String label) {
    String code = label.replaceFirst(".*?(?:1080[Pp]?)?([MQ]?(?:[①-⑳]|[0-9]{1,2}))$", "$1");
    return code.equals(label) || label.endsWith("1080") ? "" : code;
  }

  static String identifier(String label, int index) {
    String code = number(label);
    return code.isEmpty() ? Integer.toString(index + 1) : code;
  }

  static String shortName(String label, boolean en) {
    return (language(label, en) + "  " + number(label)).trim();
  }

  String name(String game, String label, boolean en, long now) {
    Sample s = sample(game, label, now, false);
    String language = language(label, en);
    String size =
        s == null || s.dimensions.isEmpty()
            ? (en ? "Unmeasured" : "未实测")
            : (en ? "Decoded " : "实测 ") + s.dimensions;
    String id = number(label);
    String state = s == null ? (en ? "Unplayed" : "未播放") : s.describe(en);
    return language + " · " + size + "\n" + state + (id.isEmpty() ? "" : "  ·  " + id);
  }

  String summary(String game, String label, boolean en, long now, boolean focus) {
    Sample s = sample(game, label, now, false);
    String text = language(label, en);
    if (s != null && !s.dimensions.isEmpty()) text += "   " + s.dimensions;
    if (focus && s != null) text += "\n" + s.describe(en);
    return text;
  }

  int preferred(String game, VideoSelection selection, int mode, int current, long now) {
    if (mode == ViewerPlayback.QUALITY || !selection.automatic()) return current;
    int best = current;
    List<String> labels = selection.labels;
    boolean fast = mode == ViewerPlayback.FAST;
    Sample start = sample(game, labels.get(current), now, false);
    int cost = start == null ? 6500 : start.penalty(fast);
    for (int i = 0; i < labels.size(); i++) {
      if (i == current
          || selection.unavailable(i, now)
          || LiveSources.chinese(labels.get(i)) != LiveSources.chinese(labels.get(current)))
        continue;
      Sample trial = sample(game, labels.get(i), now, false);
      int next = trial == null ? 6500 : trial.penalty(fast);
      if (next + 400 >= cost) continue;
      best = i;
      cost = next;
    }
    return best;
  }
}
