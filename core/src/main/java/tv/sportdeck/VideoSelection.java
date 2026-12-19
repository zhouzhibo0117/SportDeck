package tv.sportdeck;

import java.util.*;

/** A single tuning session. Site labels are hints, dimensions come from the native decoder. */
final class VideoSelection {
  final List<String> labels;
  private final int[] widths, heights;
  private final boolean[] tried;
  private int best = -1;
  private boolean automatic = true;

  VideoSelection(List<String> labels) {
    this.labels = labels;
    widths = new int[labels.size()];
    heights = new int[labels.size()];
    tried = new boolean[labels.size()];
  }

  void manual() {
    automatic = false;
  }

  String quality(int i) {
    return heights[i] > 0 && widths[i] > 0 ? widths[i] + " × " + heights[i] : "";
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
}
