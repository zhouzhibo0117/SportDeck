package tv.sportdeck;

import static tv.sportdeck.MotionTimeline.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

final class TableEffects extends Painter {

  final Step order, columns;
  final int[] from;
  final String[] labels;
  final int primary;
  final float start;
  final int offset;

  TableEffects(
      Surface s, Deck d, long now, Rankings.Page page, String[] labels, int primary, float first) {
    super(s, d, now);

    this.labels = labels;
    this.primary = primary;
    start = first;
    Browse b = d.browse;
    String key =
        b.league.key
            + "/"
            + labels.length
            + "/"
            + b.metric()
            + "/"
            + b.ranking.season
            + "/"
            + b.page
            + "/"
            + page.group
            + "/"
            + b.large;
    offset = b.more ? 4 : 0;
    columns = d.motion.change("column/" + key, offset, 175);
    order = d.motion.change("rows/" + key, page, 280);
    from =
        b.metric() == Rankings.Metric.TABLE ? positions((Rankings.Page) order.prior, page) : null;
  }

  static int[] positions(Rankings.Page old, Rankings.Page page) {
    if (old == null || !old.group.equals(page.group) || old.rows.size() != page.rows.size())
      return null;
    Map<String, Integer> indices = new HashMap<>();
    for (int i = 0; i < old.rows.size(); i++) {
      String id = old.rows.get(i).team.id;
      if (id.isEmpty() || indices.put(id, i) != null) return null;
    }
    int changes = 0;
    int[] positions = new int[page.rows.size()];
    for (int j = 0; j < positions.length; j++) {
      Integer oldIndex = indices.remove(page.rows.get(j).team.id);
      if (oldIndex == null || Math.abs(oldIndex - j) > 2) return null;
      positions[j] = oldIndex;
      if (oldIndex != j) changes++;
    }
    return changes > 0 && changes <= 4 ? positions : null;
  }

  int row(int i) {
    int picked = d.pick;
    if (from == null || picked < 0 || picked >= from.length || i < picked) return i;
    return i == from.length - 1 ? picked : i + 1;
  }

  float center(int j, float rowH) {
    float pos = from == null ? j : mix(from[j], j, order.ease()), y = 416 + rowH * (pos + .5f);
    if (from != null && j != from[j]) {
      if (d.pick == j) {
        s.lockFocus();
        s.box(504, y - rowH / 2 + 1, 1314, rowH - 2, 15, card);
      }
      (from[j] > j ? Icon.UP : Icon.DOWN).draw(s, 578, y, 20, blue);
    }
    return y;
  }

  void shade(int j, float y, float rowH) {
    if (from != null && from[j] != j && d.pick != j)
      s.box(
          504,
          y - rowH / 2 + 1,
          1314,
          rowH - 2,
          15,
          alpha(bg, (int) (95 * Math.sin(Math.PI * order.part))));
  }

  void data(Rankings.Row row, float y, float h) {
    s.clip(start, 350, 1808 - start, h);
    float width = 1808 - start;
    int direction = offset == 4 ? 1 : -1;
    if (columns.prior != null)
      cells(row, y, h, (Integer) columns.prior, start - direction * width * columns.ease());
    cells(row, y, h, offset, start + direction * width * (1 - columns.ease()));
    s.restoreClip();
  }

  private void cells(Rankings.Row row, float y, float h, int begin, float x) {
    int count = Math.min(4, labels.length - begin);
    boolean teamTotals = d.browse.totals && d.browse.hasTeamScores();
    float step = (1808 - start) / count;
    for (int j = 0; j < count; j++) {
      int i = begin + j;
      int field = d.browse.ranking.compact.index(i);
      float cx = x + (j + .5f) * step;
      if (cx + step / 2 <= start || cx - step / 2 >= 1808) continue;
      if (row == null) {
        if (i == primary)
          s.box(
              cx - step / 2 + 2, 360, step - 4, h - 20, 16, blend(card, blue, dark ? .12f : .08f));
        mid(labels[i], cx, y, step - 7, 23, i == primary ? blue : muted);
      } else
        text(
            i == primary && d.data.ranks.mode() > 0
                ? d.data.ranks.gap(row, field)
                : row.value(field, teamTotals),
            cx,
            y,
            step - 8,
            33,
            i == primary,
            CENTER,
            i == primary ? blue : ink);
    }
  }
}
