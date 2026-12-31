package tv.sportdeck;

import java.util.*;

/**
 * Never join across seasons with missing values, transfers in the same year, or competition
 * changes.
 */
final class CareerPlot extends Painter {
  CareerPlot(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  static double value(Archive.Season a, int index) {
    try {
      if (index >= 0 && index < a.values.length) {
        double n = Double.parseDouble(a.values[index].replace("%", ""));
        if (n >= 0 && n < 100000) return n;
      }
    } catch (NumberFormatException missing) {
    }
    return Double.NaN;
  }

  static boolean connected(Archive.Season a, Archive.Season b, int index) {
    return a != null
        && b != null
        && !a.competition.isEmpty()
        && a.competition.equals(b.competition)
        && a.year + 1 == b.year
        && !Double.isNaN(value(a, index))
        && !Double.isNaN(value(b, index));
  }

  void draw(Directory.Entry e) {
    List<Archive.Season> rows = e.records();
    if (rows.isEmpty()) return;
    int focus = Math.min(rows.size() - 1, e.point);
    Archive.Season selected = rows.get(focus);
    String label = RecordPainter.labels(d, e)[e.trend];
    String field = selected.values.length > e.trend ? selected.values[e.trend] : "—";
    panelBox(88, 402, 1744, 555, 34);
    heading(Icon.INSIGHTS, label + "   " + field, 139, 472, 542, 38, blue);
    right(
        selected.label
            + "    "
            + (e.person() ? (en ? selected.team : selected.zh) : e.name(en))
            + CareerVisuals.suffix(selected.competition, en),
        1781,
        472,
        1071,
        31,
        ink);
    double max = 1;
    for (Archive.Season r : rows) {
      double v = value(r, e.trend);
      if (!Double.isNaN(v)) max = Math.max(v, max);
    }
    int count = Math.min(12, rows.size()),
        first = Math.min(Math.max(0, focus - count / 2), rows.size() - count);
    float step = 1600f / Math.max(count - 1, 1);
    s.line(160, 842, 1760, 842, 2, soft);
    MotionTimeline.Step draw =
        d.motion.reveal(
            "trend",
            e.key
                + "/"
                + e.totals
                + "/"
                + e.trend
                + "/"
                + e.selectedSide()
                + "/"
                + e.rangeStart
                + "/"
                + e.rangeEnd,
            400);
    float front = draw.ease() * Math.max(count - 1, 1);
    Archive.Season last = null;
    float prior = 0;
    for (int i = 0; i < count; i++) {
      int index = first + count - 1 - i;
      Archive.Season row = rows.get(index);
      double n = value(row, e.trend);
      float x = count == 1 ? 960 : 160 + step * i;
      if (index == focus) s.box(x - 57, 547, 114, 375, 19, blend(card, blue, .14f));
      mid("" + row.year, x, 891, 112, 26, index == focus ? blue : muted);
      if (!Double.isNaN(n)) {
        float y = (float) (842 - 248 * n / max);
        if (connected(last, row, e.trend) && front > i - 1) {
          float p = Math.min(1, front - i + 1);
          s.line(x - step, prior, x - step * (1 - p), MotionTimeline.mix(prior, y, p), 4, blue);
        }
        disc(x, y, index == focus ? 12 : 6, front >= i ? blue : muted);
        prior = y;
        mid(row.values[e.trend], x, y - 33, 120, 23, ink);
      } else mid("—", x, 764, 96, 28, muted);
      if (last != null && row.year > last.year + 1)
        mid(t("暂无", "Gap"), x - step / 2, 552, Math.min(151, step - 8), 21, muted);
      last = row;
    }
    footer(
        Icon.CALENDAR,
        t("缺失赛季不连线", "Gaps remain open"),
        hint(Icon.LEFTRIGHT, "查看赛季", "Season"),
        hint(Icon.RETURN, "数据表", "Table"));
  }

  void composition(Archive.Season row, boolean nba, float x, float y) {
    try {
      int games = Integer.parseInt(row.values[0]),
          wins = Integer.parseInt(row.values[1]),
          draw = nba ? 0 : Integer.parseInt(row.values[2]),
          lost = Integer.parseInt(row.values[nba ? 2 : 3]);
      if (games <= 0 || wins < 0 || draw < 0 || lost < 0 || games != wins + draw + lost) return;
      float a = 465f * wins / games, b = 465f * draw / games;
      s.box(x, y, 465, 12, 5, soft);
      if (a > 0) s.box(x, y, a, 12, 4, blue);
      if (b > 0) s.box(x + a, y, b, 12, 3, muted);
      if (lost > 0) s.box(x + a + b, y, 465 - a - b, 12, 4, orange);
      left(
          games + t(" 场", " GP") + (row.total > 0 ? " / " + row.total : ""),
          x + 487,
          y + 5,
          231,
          24,
          ink);
    } catch (NumberFormatException absent) {
    }
  }
}
