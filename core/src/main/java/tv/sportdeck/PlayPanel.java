package tv.sportdeck;

import java.util.List;

/** Left-hand context follows the selected play, independent of the final score. */
final class PlayPanel extends Painter {
  PlayPanel(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void play(Match m, Studio.Row row) {
    Analysis.Play p = row.play;
    Match.Detail detail = d.boards.details(m);
    if (detail == null && d.studio.screen.data != null) detail = d.studio.screen.data.detail;
    if (row.first != null && detail != null && run(m, detail.analysis, row)) return;
    centered(Icon.TIMER, LeadPlot.label(p.period) + "    " + p.clock, 413, 416, 560, 32, blue);
    for (int i = 0; i < 2; i++) {
      float x = 256 + 314 * i;
      badge(m.teamAt(i), x, 536, 150, 115);
      mid(m.teamAt(i).abbr, x, 633, 240, 30, i == 0 ? orange : blue);
    }
    mid(m.displayScore(p), 413, 722, 580, 83, ink);
    mid(m.status(en) + "     " + m.displayScore(), 413, 853, 570, 32, muted);
  }

  void penalties(Match m, List<Analysis.Play> kicks, int selected) {
    mid(t("点球大战", "Shootout"), 413, 416, 553, 31, blue);
    int[] count = new int[2];
    for (Analysis.Play p : kicks) count[p.side]++;
    int length = Math.max(5, Math.max(count[0], count[1]));
    float step = 414f / Math.min(10, length);
    int first = Math.max(0, Math.min(length - 10, selected / 2 - 4));
    for (int i = 0; i < 2; i++) {
      float y = 535 + i * 99;
      left(m.teamAt(i).abbr, 127, y, 103, 30, ink);
      int j = 0;
      for (Analysis.Play p : kicks)
        if (p.side == i) {
          float x = 266 + (j - first) * step;
          if (j >= first && j < first + 10) {
            if (p.points > 0) disc(x, y, 13, i == 0 ? orange : blue);
            else mid("×", x, y, 36, 37, red);
            if (selected < kicks.size() && p == kicks.get(selected))
              s.border(x - 19, y - 19, 38, 38, 19, 2, ink);
          }
          j++;
        }
      for (; j < Math.min(first + 10, length); j++)
        s.border(254 + (j - first) * step, y - 12, 24, 24, 12, 2, muted);
    }
    if (!kicks.isEmpty())
      mid(t("点球  ", "Pens  ") + kicks.get(kicks.size() - 1).score(), 413, 745, 550, 50, ink);
    mid(
        t("单场  ", "Match  ") + m.displayScore() + "   " + m.context.seriesLabel(m, en),
        413,
        856,
        550,
        26,
        muted);
  }

  boolean run(Match m, Analysis a, Studio.Row row) {
    int start = a.plays.indexOf(row.first), end = a.plays.indexOf(row.play);
    if (start < 0 || end < start || a.duration <= 0 || !a.complete) return false;
    int max = 1;
    for (Analysis.Play play : a.plays) max = Math.max(max, Math.abs(play.away - play.home));
    float x = 143, y = 628;
    mid(row.name, 413, 428, 531, 32, blue);
    s.line(143, y, 683, y, 2, soft);
    for (int j = 0; j < a.plays.size(); j++) {
      Analysis.Play play = a.plays.get(j);
      float next = 143 + 540f * play.elapsed / a.duration,
          level = 628 - 124f * (play.away - play.home) / max;
      boolean highlight = j >= start && j <= end;
      int color = highlight ? (play.side == m.sideAt(0) ? orange : blue) : muted;
      s.line(x, y, next, y, highlight ? 5 : 2, color);
      s.line(next, y, next, level, highlight ? 5 : 2, color);
      x = next;
      y = level;
      if (highlight) disc(x, y, 6, color);
    }
    mid(
        (start == 0 ? "0 – 0" : m.displayScore(a.plays.get(start - 1)))
            + "    →    "
            + m.displayScore(row.play),
        413,
        842,
        537,
        34,
        ink);
    return true;
  }
}
