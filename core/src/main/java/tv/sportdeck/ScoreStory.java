package tv.sportdeck;

import java.util.*;

/** One scoreboard and one event log. Keep the original play objects through drill-down. */
final class ScoreStory {
  final Match game;
  final List<Analysis.Play> plays;
  final List<Integer> markers = new ArrayList<>();
  final int duration;
  private final int[] largest = new int[2];
  private int start = -1, finish;

  static ScoreStory create(Match m, Match.Detail v) {
    if (v == null
        || !m.key.equals(v.key)
        || !m.scored()
        || !(m.live() || m.state == Match.State.FINAL)
        || !v.analysis.reliable()
        || v.analysis.plays.isEmpty()) return null;
    int[] scores = {0, 0};
    int previous = -1, period = 0;
    for (Analysis.Play p : v.analysis.plays) {
      if (p.elapsed < previous
          || p.period < Math.max(1, period)
          || p.side < 0
          || p.side > 1
          || p.points <= 0
          || p.points > (m.nba() ? 4 : 1)
          || p.clock.isEmpty()) return null;
      scores[p.side] += p.points;
      if (scores[0] != p.home || scores[1] != p.away) return null;
      previous = p.elapsed;
      period = p.period;
    }
    if (scores[0] != m.home.score || scores[1] != m.away.score) return null;
    if (m.live() && m.nba()) {
      int left = GameClock.remaining(m.clock, m.period);
      if (left < 0 || GameClock.end(m.period) - left < previous) return null;
    }
    return new ScoreStory(m, v.analysis);
  }

  private ScoreStory(Match m, Analysis a) {
    game = m;
    plays = a.plays;
    duration = Math.max(1, a.duration);
    for (Analysis.Play p : plays) {
      largest[0] = Math.max(largest[0], p.home - p.away);
      largest[1] = Math.max(largest[1], p.away - p.home);
    }
    int prior = 0;
    boolean[] peak = new boolean[2];
    for (int i = 0; i < plays.size(); i++) {
      Analysis.Play p = plays.get(i);
      int diff = p.home - p.away;
      boolean max =
          !peak[p.side]
              && diff != 0
              && Math.abs(diff) == largest[p.side]
              && (diff > 0 ? 0 : 1) == p.side;
      if (max) peak[p.side] = true;
      if (max || diff == 0 || prior * diff <= 0) markers.add(i);
      if (prior * diff <= 0) start = finish = i;
      prior = diff;
    }
    if (m.live()) {
      finish = plays.size() - 1;
      if (m.nba()) {
        int now = GameClock.end(m.period) - GameClock.remaining(m.clock, m.period);
        start = finish + 1;
        while (start > 0 && plays.get(start - 1).elapsed > now - 180000) start--;
        if (now < 180000 || start > finish) start = -1;
      } else start = finish;
    }
  }

  String clock(Analysis.Play p) {
    return MatchVisuals.playTime(game, p);
  }

  String headline(boolean en) {
    if (start < 0) return "";
    Analysis.Play p = plays.get(finish);
    if (game.live() && game.nba()) {
      Analysis.Play before = start > 0 ? plays.get(start - 1) : null;
      int h = p.home - (before == null ? 0 : before.home);
      int a = p.away - (before == null ? 0 : before.away);
      return (en ? "Last 3 min  " : "近 3 分钟  ")
          + game.away.scoreLabel(en)
          + " "
          + a
          + "–"
          + h
          + " "
          + game.home.scoreLabel(en);
    }
    String team = game.team(p.side).scoreLabel(en);
    if (game.live()) return clock(p) + "  " + team + (en ? " scored" : " 进球");
    boolean tie = p.home == p.away;
    return clock(p)
        + "  "
        + team
        + (tie ? (en ? " tied it" : " 追平") : (en ? " took the lead for good" : " 领先至终场"));
  }

  private String label(Analysis.Play p, boolean en) {
    int delta = p.home - p.away;
    if (delta == 0) return en ? "Tied" : "追平";
    int before = delta + (p.side == 0 ? -p.points : p.points);
    int diff = Math.abs(delta);
    boolean max = largest[delta > 0 ? 0 : 1] == diff;
    String lead = before * delta <= 0 ? (en ? "Took lead" : "取得领先") : "";
    return max ? lead + (lead.isEmpty() ? "" : " · ") + (en ? "Max +" : "最大领先 ") + diff : lead;
  }

  void turns(Deck d, int period) {
    int cursor = 0;
    for (int i = 0; i < markers.size(); i++)
      if (plays.get(markers.get(i)).period <= period) cursor = i;
    MatchExtras.open(d, new Plot(), cursor);
  }

  static boolean fromTurn(Studio.Screen screen) {
    return screen.view == Studio.View.EXTRA && screen.parent != null
        && screen.parent.extra instanceof Plot;
  }

  private class Plot implements MatchExtras.Page {
    public void build(Studio u, Studio.Screen s) {
      u.title = u.t("比赛转折点", "Turning points");
      u.caption = u.pair(game);
      if (MatchExtras.protectedGame(u, game)) return;
      u.tip = u.t("左右跳到转折点", "Left / right · Turning point");
      for (int n : markers) {
        Analysis.Play p = plays.get(n);
        String text = label(p, u.d.english);
        u.row(
                    Icon.PULSE,
                    clock(p) + "   " + text,
                    game.team(p.side).name(u.d.english)
                        + (p.player.isEmpty() ? "" : "   ·   " + p.player),
                    game.displayScore(p),
                    () -> records(u.d, 0, plays.size() - 1, n))
                .play =
            p;
      }
    }

    public boolean move(Studio u, Studio.Screen s, int dx) {
      s.cursor = Deck.wrap(s.cursor + dx, u.rows.size());
      return true;
    }

    public boolean preview(ExtraPainter painter, Studio.Row row) {
      if (row == null || row.play == null) return false;
      painter.plot(ScoreStory.this, row.play, Math.max(largest[0], largest[1]));
      return true;
    }
  }

  void records(Deck d) {
    if (start >= 0) records(d, start, finish, start);
  }

  private void records(Deck d, int first, int last, int selected) {
    MatchExtras.open(
        d,
        (u, s) -> {
          u.title = u.t("得分记录", "Scoring plays");
          u.caption = u.pair(game);
          if (MatchExtras.protectedGame(u, game)) return;
          for (int i = first; i <= last; i++) {
            Analysis.Play p = plays.get(i);
            String who = p.player.isEmpty() ? game.team(p.side).name(d.english) : p.player;
            String detail = game.team(p.side).scoreLabel(d.english) + "   +" + p.points;
            if (!game.nba()) detail += "   ·   " + EventNames.event(p.label, d.english);
            u.row(Icon.PULSE, clock(p) + "   " + who, detail, game.displayScore(p), null);
            MatchVisuals.score(u, game, p, i > first ? plays.get(i - 1) : null, clock(p), true);
          }
        },
        selected - first);
  }
}
