package tv.sportdeck;

import static tv.sportdeck.Deck.Key.OK;

import tv.sportdeck.PlayerMotion.Score;

final class CompanionScenarios {
  private final PlaybackScenarios f;
  private final long at;
  private int checks;

  CompanionScenarios(PlaybackScenarios fixtures) {
    f = fixtures;
    at = fixtures.at;
  }

  private void check(boolean valid, String message) {
    if (!valid) throw new AssertionError(message);
    checks++;
  }

  int run(DesktopSurface surface) {
    Match a = f.match("2300", 113, 117);
    Match b = f.game(League.NBA, "2301", Match.State.PRE, at + 60000, 0, 0, "");
    Deck d = f.board(a, b);
    WatchSession s = new WatchSession(d, a, at);
    Match.Team home = Subject.team("11", "Northbridge Athletic", "北桥竞技", "", "");
    Match missing =
        new Match(
            League.CONFERENCE,
            "2300",
            at,
            Match.State.LIVE,
            "",
            "82'",
            2,
            home,
            Subject.team("12", "East", "东", "N12", ""),
            "",
            "",
            "");
    CompanionScore live = new CompanionScore(s, new Score(missing, 0), at, true);
    check(live.league.equals("UECL") && live.center.equals("–"), "missing score is not kickoff");
    check(live.left.equals(home.en) && live.right.equals("N12"), "home first with missing code");
    check(live.updated.isEmpty(), "no invented timestamp");
    render(surface, s, missing);
    s.adjust(20, at);
    CompanionScore pre = new CompanionScore(s, new Score(b, at), at, true);
    check(
        pre.status.equals("Upcoming") && pre.center.equals(Dates.format(b.start, "HH:mm")),
        "show kickoff immediately despite score delay or provider zeroes");
    Score newer = new Score(f.match(a.id, 119, 120), at + 10000);
    s.history.remember(newer.match, newer.at);
    CompanionScore wait = new CompanionScore(s, newer, at + 19999, true);
    check(
        wait.status.equals("Waiting for delay")
            && wait.center.equals("–")
            && wait.updated.isEmpty(),
        "no result or timestamp before delayed sample");
    CompanionScore delayed = new CompanionScore(s, newer, at + 20000, false);
    check(delayed.left.equals("LAC") && delayed.right.equals("IND"), "NBA away first");
    check(
        delayed.center.equals("117 – 113")
            && delayed.status.equals(a.status(false))
            && delayed.updated.equals(Dates.format(at, "HH:mm:ss")),
        "same delayed sample");
    ViewerPlayback.menu(d, a);
    d.input(OK, at);
    CompanionScore hidden = new CompanionScore(s, newer, at + 40000, false);
    check(
        hidden.status.equals("防剧透") && hidden.center.equals("–") && hidden.updated.isEmpty(),
        "privacy overrides eligible delayed score");
    return checks;
  }

  private void render(DesktopSurface surface, WatchSession session, Match missing) {
    String art = "https://a.espncdn.com/i/leaguelogos/soccer/500/23.png";
    check(
        CompetitionMarks.fit(League.PREMIER, art, true) == Surface.ImageFit.WHITE_CREST
            && CompetitionMarks.fit(League.PREMIER, art, false) == Surface.ImageFit.CONTAIN
            && CompetitionMarks.fit(League.PREMIER, art.replace("500/", "500-dark/"), true)
                == Surface.ImageFit.CONTAIN,
        "Only the monochrome Premier League light fallback needs white ink");
    Score pre = session.others.get(0);
    session.others.add(new Score(missing, at));
    for (boolean en : new boolean[] {true, false})
      for (boolean dark : new boolean[] {true, false}) {
        CompanionPanel panel = new CompanionPanel(session, en, dark);
        check(!session.canSwitch(pre) && session.confirm(pre) < 0, "Upcoming has no switch");
        panel.bind(0, false, at);
        draw(surface, panel);
        check(
            !surface.labels.contains("OK")
                && surface.labels.contains(Dates.compact(pre.match.start, at, en)),
            "Date with no unsupported action");
        panel.bind(1, false, at);
        draw(surface, panel);
        check(
            surface.labels.contains("OK") && surface.labels.contains(en ? "Switch" : "切换比赛"),
            "Switch action on eligible game");
        int token = session.confirm(session.others.get(1));
        panel.bind(1, false, at);
        draw(surface, panel);
        check(
            session.accepts(token)
                && surface.labels.contains(en ? "Cancel" : "取消")
                && !surface.labels.contains("OK"),
            "Cancel pending switch");
        session.cancel();
        panel.bind(1, true, at);
        draw(surface, panel);
        check(surface.labels.contains(en ? "Retry" : "重试"), "Retry without losing position");
      }
    session.others.remove(1);
  }

  private void draw(DesktopSurface surface, CompanionPanel panel) {
    surface.beginFrame(false);
    surface.labels.clear();
    panel.draw(surface);
    surface.textBounds.check(0, PlayerLayout.PANEL_H);
    for (int i = 0; i < surface.textBounds.boxes.size(); i++) {
      float left = surface.textBounds.boxes.get(i).x;
      float right = left + surface.textBounds.boxes.get(i).width;
      check(
          left >= 0 && right <= PlayerLayout.PANEL_W,
          "Label outside companion column " + surface.textBounds.text.get(i));
    }
  }
}
