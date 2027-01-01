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
    if (detail == null && d.studio.screen.data != null)
      detail = d.library.playback.detail(m, d.studio.screen.data.detail);
    if (row.first != null && detail != null && run(m, detail.analysis, row)) return;
    if (detail != null && sameClock(m, detail.analysis.plays, p)) return;
    centered(Icon.TIMER, LeadPlot.label(p.period) + "    " + p.clock, 413, 416, 560, 32, blue);
    for (int i = 0; i < 2; i++) {
      float x = 256 + 314 * i;
      badge(m.teamAt(i), x, 536, 150, 115);
      mid(m.teamAt(i).scoreLabel(en), x, 633, 240, 30, GameChart.team(this, m, i));
    }
    mid(m.displayScore(p), 413, 722, 580, 83, ink);
    mid(m.status(en) + "     " + m.displayScore(), 413, 853, 570, 32, muted);
  }

  private boolean sameClock(Match m, List<Analysis.Play> plays, Analysis.Play selected) {
    int index = plays.indexOf(selected);
    if (index < 0 || selected.clock.isEmpty()) return false;
    int first = index, last = index;
    while (first > 0 && at(plays.get(first - 1), selected)) first--;
    while (last + 1 < plays.size() && at(plays.get(last + 1), selected)) last++;
    if (last == first) return false;
    int begin = Math.max(first, Math.min(index - 1, last - 3));
    MotionTimeline.Step marker =
        d.motion.change(
            "clock/" + m.key + "/" + selected.period + "/" + selected.elapsed, index, 240);
    float chosen = index;
    if (marker.prior instanceof Integer) {
      int before = (Integer) marker.prior;
      if (before >= begin && before <= Math.min(begin + 3, last))
        chosen = MotionTimeline.mix(before, index, marker.ease());
    }
    centered(
        Icon.TIMER,
        LeadPlot.label(selected.period) + "    " + selected.clock,
        413,
        410,
        560,
        31,
        blue);
    int selectedTint = GameChart.bySide(this, m, selected.side);
    float top = 615 - 40 * Math.min(3, last - begin);
    s.line(174, top, 174, top + 80 * Math.min(3, last - begin), 3, muted);
    for (int i = begin; i <= last && i < begin + 4; i++) {
      Analysis.Play entry = plays.get(i);
      float y = top + 80 * (i - begin);
      if (i == index) s.box(203, y - 32, 475, 64, 19, blend(card, selectedTint, .13f));
      disc(174, y, 7, muted);
      left(
          (i - first + 1) + "/" + (last - first + 1) + "   " + m.team(entry.side).scoreLabel(en),
          228,
          y,
          184,
          27,
          i == index ? selectedTint : muted);
      right(m.displayScore(entry), 652, y, 219, 35, i == index ? ink : muted);
    }
    disc(174, top + 80 * (chosen - begin), 13, selectedTint);
    mid(m.status(en) + "     " + m.displayScore(), 413, 855, 570, 30, muted);
    return true;
  }

  private boolean at(Analysis.Play a, Analysis.Play b) {
    return a.period == b.period && a.elapsed == b.elapsed;
  }

  static boolean ordered(List<Analysis.Play> kicks) {
    int prior = -1;
    java.util.Set<String> ids = new java.util.HashSet<>();
    int[] score = {0, 0};
    for (Analysis.Play p : kicks) {
      if (p.side < 0
          || p.side > 1
          || p.side == prior
          || p.period != 5
          || p.id.isEmpty()
          || !ids.add(p.id)) return false;
      if (p.points != 0 && p.points != 1) return false;
      score[p.side] += p.points;
      if (p.home != score[0] || p.away != score[1]) return false;
      prior = p.side;
    }
    return !kicks.isEmpty();
  }

  void penalties(Match m, List<Analysis.Play> kicks, int selected) {
    mid(t("点球大战", "Shootout"), 413, 416, 553, 31, blue);
    if (kicks.isEmpty()) return;
    selected = Math.max(0, Math.min(kicks.size() - 1, selected));
    float progress = d.motion.change("kick/" + m.key, selected, 180).ease();
    int[] count = new int[2];
    for (Analysis.Play p : kicks) count[p.side]++;
    int length = Math.max(5, Math.max(count[0], count[1]));
    float step = 414f / Math.min(10, length);
    int first = Math.max(0, Math.min(length - 10, selected / 2 - 4));
    for (int j = first; j < Math.min(first + 10, length); j++)
      mid(Integer.toString(j + 1), 266 + (j - first) * step, 477, step - 4, 22, muted);
    for (int i = 0; i < 2; i++) {
      float y = 535 + i * 99;
      left(m.teamAt(i).scoreLabel(en), 127, y, 103, 30, GameChart.team(this, m, i));
      int j = 0;
      for (Analysis.Play p : kicks)
        if (p.side == i) {
          float x = 266 + (j - first) * step;
          if (j >= first && j < first + 10) {
            int n = kicks.indexOf(p);
            float z = n == selected ? progress : 1;
            if (n > selected || z < .04f) s.border(x - 12, y - 12, 24, 24, 12, 2, muted);
            else if (p.points > 0) {
              disc(x, y, 14 * z, GameChart.team(this, m, i));
              Icon.CHECK.draw(s, x, y, 22 * z, bg);
            } else mid("×", x, y, 36, 37 * z, red);
            if (selected < kicks.size() && p == kicks.get(selected))
              s.border(x - 19, y - 19, 38, 38, 19, 2, ink);
          }
          j++;
        }
      for (j = Math.max(j, first); j < Math.min(first + 10, length); j++)
        mid("–", 266 + (j - first) * step, y, step - 3, 27, muted);
    }
    if (!kicks.isEmpty())
      mid(t("点球  ", "Pens  ") + kicks.get(selected).score(), 413, 745, 550, 50, ink);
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
    float trace = d.motion.reveal("run/" + m.key, row.play, 480).ease();
    for (int j = start; j <= end; j++) {
      Analysis.Play e = a.plays.get(j);
      if (e.side != row.play.side || e.period != row.play.period || e.points <= 0) return false;
    }
    int max = 1;
    for (Analysis.Play play : a.plays) max = Math.max(max, Math.abs(play.away - play.home));
    float x = 143, y = 628;
    mid(row.name, 413, 428, 531, 32, GameChart.bySide(this, m, row.play.side));
    s.line(143, y, 683, y, 2, soft);
    for (int j = 0; j < a.plays.size(); j++) {
      Analysis.Play play = a.plays.get(j);
      float next = 143 + 540f * play.elapsed / a.duration,
          level = 628 - 124f * (play.away - play.home) / max;
      boolean highlight = j >= start && j <= end;
      int color = highlight ? GameChart.bySide(this, m, play.side) : muted;
      s.line(x, y, next, y, 2, muted);
      s.line(next, y, next, level, 2, muted);
      float segment = Math.min(1, Math.max(0, trace * (end - start + 1) - (j - start)));
      if (highlight && segment > 0) {
        s.line(x, y, MotionTimeline.mix(x, next, Math.min(1, 2 * segment)), y, 5, color);
        if (segment > .5f)
          s.line(next, y, next, MotionTimeline.mix(y, level, 2 * segment - 1), 5, color);
      }
      x = next;
      y = level;
      if (highlight && segment >= 1) disc(x, y, 6, color);
      if (j == end && trace >= 1) {
        int diff = play.away - play.home;
        mid(
            m.away.scoreLabel(en) + "  " + (diff > 0 ? "+" : "") + diff,
            413,
            782,
            435,
            25,
            GameChart.advantage(this, m, 0, diff));
      }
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
