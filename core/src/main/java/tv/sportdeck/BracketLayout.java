package tv.sportdeck;

import java.util.*;

/** A focus-following viewport over a very wide tree. Rows stay in feeder order between columns. */
final class BracketLayout {
  final Bracket graph;
  final int first, end, capacity;
  final float pitch, width;
  final int[] offsets;
  final Bracket.Tie focus;

  BracketLayout(Bracket graph, Bracket.Tie focus) {
    this.graph = graph;
    this.focus = focus;
    int count = graph.columns.size(), visible = Math.min(count, graph.mirrored ? 7 : 5);
    int start = graph.mirrored ? graph.center - 3 : count - visible;
    first =
        Math.max(
            0,
            Math.min(
                count - visible,
                Math.max(focus.column - visible + 1, Math.min(start, focus.column))));
    end = first + visible;
    pitch = Math.min(525, 1792f / visible);
    width = pitch - (graph.mirrored ? 43 : 54);
    // Each tie has two team rows. Keep the line centres at least 44 units apart,
    // with space for the remote's focus ring between cards even in a large draw.
    capacity = graph.mirrored ? 4 : 6;
    offsets = new int[visible];
    float ratio = (focus.row + .5f) / size(focus.column);
    for (int i = first; i < end; i++) {
      int rows = size(i);
      offsets[i - first] =
          Math.max(0, Math.min(rows - capacity, (int) (ratio * rows) - capacity / 2));
    }
    // Follow the actual route through unbalanced draws instead of assuming a 2:1 split.
    for (Bracket.Tie p = focus; p != null; p = p.next) {
      if (p.column < first || p.column >= end) continue;
      int ix = p.column - first;
      offsets[ix] = Math.max(0, Math.min(p.row, Math.max(offsets[ix], p.row - capacity + 1)));
    }
  }

  boolean sameWindow(BracketLayout other) {
    return other != null
        && graph == other.graph
        && first == other.first
        && Arrays.equals(offsets, other.offsets);
  }

  int size(int col) {
    return graph.columns.get(col).ties.size();
  }

  float x(int col) {
    return 960 + pitch * (col + .5f - (first + end) * .5f);
  }

  float step(int col) {
    return 630f / Math.max(1, Math.min(size(col), capacity));
  }

  float height(int col) {
    return Math.min(step(col) - 16, graph.mirrored ? 132 : 128);
  }

  float y(Bracket.Tie t) {
    if (graph.columns.get(t.column).stage.equals("final") && size(t.column) == 2)
      return t.placement() ? 752 : 462;
    return 204 + step(t.column) * (t.row - offsets[t.column - first] + .5f);
  }

  boolean visible(Bracket.Tie t) {
    if (t.column < first || t.column >= end) return false;
    int r = t.row - offsets[t.column - first];
    return r >= 0 && r < capacity;
  }

  boolean onRoute(Bracket.Tie t) {
    for (Bracket.Tie n = focus; n != null; n = n.next) if (t == n) return true;
    return false;
  }
}
