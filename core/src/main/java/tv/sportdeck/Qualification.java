package tv.sportdeck;

/** Only project an outcome for a recognized edition and round, never from a league result. */
final class Qualification {
  final Match game;
  final boolean en;
  String score = "", outlook = "", reason = "", winner = "";
  private final boolean done;
  int beneficiary = -1, seriesTarget;

  private Qualification(Match m, boolean en) {
    game = m;
    this.en = en;
    done = m.state == Match.State.FINAL;
  }

  static Qualification forGame(Deck d, Match m) {
    Qualification q = new Qualification(m, d.english);
    if (!BracketSeason.supports(m.league)
        || !BracketSeason.knockout(m)
        || ViewerPlayback.hidden(d, m)
        || m.home.id.isEmpty()
        || m.away.id.isEmpty()
        || m.home.id.equals(m.away.id)) return q;
    if (m.nba()) q.series();
    else q.football(d);
    return q;
  }

  String line() {
    return score + (score.isEmpty() || outlook.isEmpty() ? "" : "   ·   ") + outlook;
  }

  private String t(String zh, String english) {
    return en ? english : zh;
  }

  private void advance(int side) {
    beneficiary = side;
    Match.Team team = game.team(side);
    if (done) winner = team.id;
    boolean title = titleRound(game.context.stage);
    String outcome = title ? t("夺冠", " wins title") : t("晋级", " advances");
    outlook = (done ? "" : t("照此比分 ", "As it stands · ")) + team.scoreLabel(en) + outcome;
  }

  static boolean titleRound(String stage) {
    return stage.equals("final")
        || stage.equals("finals")
        || stage.equals("mls-cup")
        || stage.equals("nba-finals");
  }

  private void series() {
    GameInfo c = game.context;
    if (!c.series() || c.stage.contains("play-in")) return;
    score = c.seriesLabel(game, en);
    if (c.year < NbaPlayoffs.FIRST
        || !c.stage.matches("((east|west)-)?(first-round|semifinals|finals)|nba-finals")) return;
    int target = NbaPlayoffs.toWin(c.year, c.stage);
    if (c.home > target || c.away > target || c.home == target && c.away == target) return;
    seriesTarget = target;
    reason = t("先赢 " + target + " 场", "First to " + target + " wins");
    if (Math.max(c.home, c.away) == target) {
      int side = c.home > c.away ? 0 : 1;
      if (done
          && game.scored()
          && game.team(side).score > game.team(1 - side).score
          && c.advancing.equals(game.team(side).id)) advance(side);
    } else if (Math.max(c.home, c.away) == target - 1) {
      if (c.home != c.away) beneficiary = c.home > c.away ? 0 : 1;
      outlook =
          c.home == c.away
              ? t("双方赛点", "Both at match point")
              : game.team(c.home > c.away ? 0 : 1).scoreLabel(en) + t(" 赛点", " at match point");
    }
  }

  private boolean firstLeg(Match a) {
    return a.league == game.league
        && a.context.year == game.context.year
        && a.context.stage.equals(game.context.stage)
        && !a.key.equals(game.key)
        && a.context.leg == 1
        && a.start > 0
        && a.start < game.start
        && a.state == Match.State.FINAL
        && a.scored()
        && a.home.id.equals(game.away.id)
        && a.away.id.equals(game.home.id);
  }

  private Match first(Deck d) {
    for (Match a : d.boards.games(game.league)) if (firstLeg(a)) return a;
    for (Visit v : d.visits)
      for (Studio.Screen s = v.screen; s != null; s = s.parent)
        if (s.data != null) for (Match a : s.data.games) if (firstLeg(a)) return a;
    return null;
  }

  private void football(Deck d) {
    GameInfo c = game.context;
    if (c.leg == 1) {
      score = t("首回合", "First leg");
      return;
    }
    if (c.leg == 2) score = c.seriesLabel(game, en);
    if (!game.scored() || !(done || game.live()) || c.stage.contains("place")) return;
    int h = game.home.score, a = game.away.score;
    boolean european = BracketSeason.european(game.league);
    boolean known = false;
    if (c.leg == 2) {
      Match first = first(d);
      if (first != null && ViewerPlayback.hidden(d, first)) {
        score = "";
        return;
      }
      if (first != null) {
        h += first.away.score;
        a += first.home.score;
        if (c.series() && (h != c.home || a != c.away)) return;
        score = t("总比分 ", "Aggregate ") + h + "–" + a;
      } else if (c.series() && c.home >= h && c.away >= a) {
        h = c.home;
        a = c.away;
      } else return;
      known =
          european
              && c.year >= 1992
              && c.year <= 2026
              && (game.league != League.CONFERENCE || c.year >= 2021);
      if (known && h == a && c.year < 2021 && game.home.pens < 0 && game.away.pens < 0) {
        if (first == null) return;
        reason = t("当届按客场进球数决胜", "Away goals applied in this edition");
        if (first.away.score != game.away.score) {
          int side = first.away.score > game.away.score ? 0 : 1;
          if (!done || c.advancing.isEmpty() || c.advancing.equals(game.team(side).id)) {
            advance(side);
            outlook += t(" · 客场进球", " · Away goals");
          }
          return;
        }
      } else if (known && c.year >= 2021) {
        reason = t("当届不计客场进球优势", "No away-goals rule in this edition");
      }
    } else {
      known =
          c.leg == 0
              && !c.series()
              && c.year >= 2006
              && c.year <= 2026
              && ((game.league == League.WORLD || game.league == League.EURO)
                      && c.stage.matches("round-of-(16|32)|quarterfinals|semifinals|final")
                  || european && c.stage.equals("final"));
    }
    if (h == a && game.home.pens >= 0 && game.away.pens >= 0) {
      score +=
          (score.isEmpty() ? "" : " · ")
              + t("点球 ", "Pens ")
              + game.home.pens
              + "–"
              + game.away.pens;
      if (done && game.home.pens != game.away.pens)
        advance(game.home.pens > game.away.pens ? 0 : 1);
      return;
    }
    if (done
        && c.confirmed(game)
        && c.advancing.equals(game.home.id)
        && (known ? h >= a : c.leg == 2 || titleRound(c.stage))) advance(0);
    else if (done
        && c.confirmed(game)
        && c.advancing.equals(game.away.id)
        && (known ? a >= h : c.leg == 2 || titleRound(c.stage))) advance(1);
    else if (known && h != a && (!done || c.advancing.isEmpty())) advance(h > a ? 0 : 1);
    else if (known && game.live() && h == a) {
      outlook =
          game.period >= 5
              ? t("点球大战", "Shootout")
              : game.period > 2
                  ? t("仍平则点球", "Level → penalties")
                  : t("仍平则加时", "Level → extra time");
    }
  }
}
