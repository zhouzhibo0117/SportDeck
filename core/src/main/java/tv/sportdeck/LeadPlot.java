package tv.sportdeck;

import static tv.sportdeck.Surface.*;

/** The cursor follows actual scoring plays. Periods without a sample have no marker. */
final class LeadPlot extends Painter {
  LeadPlot(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  static int lastPeriod(Match game, Match.Detail data) {
    int end = Math.max(4, game.period);
    for (Analysis.Play play : data.analysis.plays) end = Math.max(end, play.period);
    return Math.min(64, end);
  }

  static String label(int i) {
    return i <= 4 ? "Q" + i : "OT" + (i - 4);
  }

  void draw(Match game, Match.Detail detail) {
    draw(game, detail, null);
  }

  void draw(Match game, Match.Detail detail, MatchCueState trace) {
    if (d.detailControls.periods) ring(109, 542, 812, 394, 24);
    int high = 0, low = 0;
    for (int[] p : detail.lead) {
      high = Math.max(high, -p[1]);
      low = Math.min(low, -p[1]);
    }
    int end = lastPeriod(game, detail);
    float max = Math.max(1, Math.max(high, -low)), duration = GameClock.end(end);
    for (int i = -1; i <= 1; i++) {
      float y = 686 - i * 115;
      s.line(180, y, 897, y, i == 0 ? 2 : 1, i == 0 ? muted : soft);
      right(i > 0 ? "+" + (int) max : String.valueOf((int) (max * i)), 169, y, 60, 21, muted);
    }
    // teamAt(0) is the away side for NBA games. Keep labels outside the plotted data.
    for (int side = 0; side < 2; side++) {
      Match.Team team = game.teamAt(side);
      String name = team.scoreLabel(en).isEmpty() ? CardNames.nba(team, en) : team.scoreLabel(en);
      mid(name, 144, side == 0 ? 623 : 745, 62, 21, GameChart.team(this, game, side));
    }
    for (int i = 1; i <= end; i++) {
      float x = 180 + 717f * GameClock.end(i) / duration;
      float start = 180 + 717f * GameClock.end(i - 1) / duration;
      s.line(x, 571, x, 801, 1, soft);
      if (d.leadPeriod == i) s.box(start, 563, x - start, 249, 9, alpha(blue, 26));
      if (x - start > 45 || i == d.leadPeriod)
        mid(label(i), (start + x) / 2, 838, 72, 21, i == d.leadPeriod ? blue : muted);
    }
    if (trace != null) trace.extend(this, game, detail, max, duration);
    else s.chart(Chart.LEAD, detail, game.chartColors(dark).lineKey(end), dark,
        () -> drawLine(game, detail, max, duration));
    if (d.leadPeriod > 0 && d.leadPeriod <= end) {
      Analysis.Play selected = null;
      for (Analysis.Play play : detail.analysis.plays)
        if (play.period == d.leadPeriod) selected = play;
      String caption = label(d.leadPeriod);
      if (selected != null) {
        new CourtCue(this).pin(game, selected, duration, max);
        caption +=
            (game.live() && game.period == d.leadPeriod
                    ? t(" 最近得分 ", " Latest score ")
                    : t(" 末次得分 ", " Last score "))
                + selected.clock
                + "   "
                + game.displayScore(selected);
      } else caption += t("   暂无记录", "   No scoring plays");
      centered(Icon.TIMER, caption, 515, 905, 699, 28, ink);
    } else {
      left(
          game.teamAt(0).scoreLabel(en) + t(" 最大领先 ", " max lead ") + high,
          132,
          903,
          356,
          24,
          GameChart.team(this, game, 0));
      right(
          game.teamAt(1).scoreLabel(en) + t(" 最大领先 ", " max lead ") + (-low),
          897,
          903,
          356,
          24,
          GameChart.team(this, game, 1));
    }
  }

  private void drawLine(Match game, Match.Detail detail, float max, float duration) {
    float prev = 180, baseline = 686;
    for (int[] p : detail.lead) {
      float x = 180 + 717 * Math.min(1, p[0] / duration), y = 686 + 115 * p[1] / max;
      GameChart.step(this, game, prev, baseline, x, y, 686, 4);
      prev = x;
      baseline = y;
    }
  }
}
