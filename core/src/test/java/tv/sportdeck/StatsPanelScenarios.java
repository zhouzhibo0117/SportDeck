package tv.sportdeck;

import java.util.*;
import tv.sportdeck.PlayerMotion.Score;

/** The player must not reveal details ahead of the delayed scoreboard. */
final class StatsPanelScenarios {
  private final PlaybackScenarios data;
  private int checks;

  StatsPanelScenarios(PlaybackScenarios data) {
    this.data = data;
  }

  private void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
    checks++;
  }

  private void draw(DesktopSurface s, StatsPanel panel) {
    s.beginFrame(false);
    s.labels.clear();
    panel.draw(s);
    s.textBounds.check(0, PlayerLayout.PANEL_H);
    for (DesktopSurface.Rect box : s.textBounds.boxes)
      check(box.x >= 0 && box.x + box.width <= PlayerLayout.PANEL_W, "Current game label bounds");
  }

  int run(DesktopSurface s) throws Exception {
    check(PlayerNames.onAir("LeBron James", "James").equals("L.James"), "No space after initial");
    check(PlayerNames.onAir("L. James", null).equals("L.James"), "Existing initial");
    check(PlayerNames.onAir("Pelé", null).equals("Pelé"), "Mononym");
    check(PlayerNames.onAir("Nikola Jokić", "Jokic").equals("N.Jokić"), "Accented last name");
    check(
        PlayerNames.onAir("Randal Kolo Muani", "Kolo Muani").equals("R.Kolo Muani"),
        "Compound family name");
    check(PlayerNames.onAir("Virgil van Dijk", "Dijk").equals("V.van Dijk"), "Name particle");
    check(PlayerNames.onAir("Gary Trent Jr.", "Trent").equals("G.Trent Jr."), "Suffix");
    check(
        PlayerNames.onAir("Nickeil Alexander-Walker", null).equals("N.Alexander-Walker"),
        "Hyphenated surname");
    Catalog catalog = TestData.catalog();
    kickoff(s, catalog);
    athletes(s, catalog, League.NBA, "nbaPrev");
    athletes(s, catalog, League.BUNDESLIGA, "ger.1");
    // The board observes the first snapshot before the live update arrives.
    long at = data.at + 32000;
    Match prior = data.match("814", 97, 109);
    Match game = data.match("814", 102, 113);
    Match second = data.game(League.PREMIER, game.id, Match.State.LIVE, at - 50000, 2, 1, "84′");
    Deck deck = data.board(prior, second);
    Match.Detail earlier = new Match.Detail(game.key, at - 30000);
    deck.library.playback.history.remember(earlier);
    deck.boards.replace(game.league, Collections.singletonList(game), at);
    deck.reconcile(at);
    Match.Detail first = new Match.Detail(game.key, at);
    first.sides[1].stats = Collections.singletonMap("totalRebounds", "45");
    first.sides[0].stats = Collections.singletonMap("totalRebounds", "38");
    deck.boards.put(first);
    WatchSession session = new WatchSession(deck, game, at);
    session.adjust(30, at);
    check(session.stats(at) == earlier, "Retain eligible observations when calibrating in video");
    session.adjust(-30, at);
    Score original = session.current;
    check(session.stats(at) == first, "Use the detail cache on entry");
    for (boolean en : new boolean[] {true, false})
      for (boolean dark : new boolean[] {true, false}) {
        StatsPanel panel = new StatsPanel(session, en, dark);
        String label = panel.bind(at, false);
        check(
            label.contains(en ? "45  Rebounds  38" : "45  篮板  38")
                && label.contains("93.71%")
                && label.contains("113 – 102"),
            "Away first and board fallback");
        draw(s, panel);
        panel.move(1);
        panel.move(1);
        check(panel.bind(at, true).contains("582"), "Period data survives summary failure");
        draw(s, panel);
        panel.reset();
        check(panel.bind(at, false).equals(label), "Always reopen at stats");
      }

    Match.Detail newDetail = new Match.Detail(game.key, at + 20000);
    newDetail.sides[0].stats = Collections.singletonMap("totalRebounds", "49");
    check(session.receive(original, newDetail), "Receive a fresh observation");
    check(
        !session.receive(original, new Match.Detail(second.key, at)), "Same event in other league");
    Match reversed =
        new Match(
            game.league,
            game.id,
            game.start,
            game.state,
            game.phase,
            game.clock,
            game.period,
            game.away,
            game.home,
            "",
            "",
            "");
    check(!session.receive(new Score(reversed, at), first), "Same key but swapped team IDs");
    session.adjust(120, at);
    StatsPanel panel = new StatsPanel(session, true, true);
    check(session.stats(at + 119999) == earlier, "Newest detail stays hidden before delay cutoff");
    check(session.stats(at + 80000) == null, "Delay hides the raw score and stats together");
    for (int page = 0; page < 2; page++) {
      panel.move(page);
      String words = panel.bind(at + 80000, false);
      check(
          !words.contains("113") && !words.contains("582") && !words.contains("93.71"),
          "No early speech on page " + page);
      draw(s, panel);
      check(!s.labels.contains("582") && !s.labels.contains("93.71%"), "No hidden text drawn");
    }
    check(
        session.stats(at + 120000) == first && session.stats(at + 140000) == newDetail,
        "120 second boundary uses the player calibration");
    panel.reset();
    check(!panel.bind(at + 120000, false).contains("Stats delayed"), "Viewer delay is intentional");
    check(panel.bind(at + 200001, false).contains("Stats delayed"), "Label old data");

    ViewerPlayback.menu(deck, game);
    deck.input(Deck.Key.OK, at);
    check(
        !session.receive(original, first) && session.stats(at + 200001) == null, "Protection wins");
    check(panel.bind(at + 200001, false).contains("Score hidden"), "Shield on stats page");
    panel.move(1);
    check(!panel.bind(at + 200001, false).contains("582"), "Shield on details page");
    session.adjust(-120, at);
    Score other = session.others.get(0);
    check(session.commit(session.confirm(other), second.key), "Switch to the other game");
    check(!session.receive(original, newDetail) && session.stats(at) == null, "Late previous game");
    panel.reset();
    check(
        panel.bind(at, true).contains("Data unavailable"), "Missing stats have an explicit state");
    draw(s, panel);
    Match.Detail match = new Match.Detail(second.key, at);
    match.sides[0].stats = Collections.singletonMap("totalShots", "0");
    match.events.add(new Match.Moment("82′", 1, "Shot On Target", "Felix North"));
    match.sides[0].players.add(
        new Match.Player("100", "LeBron James", "James", "", "", "", new String[] {"1"}));
    match.sides[0].players.add(
        new Match.Player(
            "101", "Albin Extraordinary-Extended-Family-Name", "", "", "", "", new String[] {"0"}));
    check(session.receive(other, match), "New event can update");
    check(!session.receive(other, new Match.Detail(second.key, 0)), "No undated player updates");
    check(
        panel.bind(at, false).contains("0  Shots  –"),
        "Zero differs from missing, football home first");
    panel.move(1);
    check(panel.bind(at, false).contains("Felix North"), "Football incident shown");
    draw(s, panel);
    check(s.labels.contains("F.North") && !s.labels.contains("Felix North"), "Compact events");
    panel.players();
    check(panel.bind(at, false).contains("LeBron James"), "Full accessible name");
    draw(s, panel);
    check(
        Collections.frequency(s.textBounds.text, "L.James") == 2,
        "Initial and family name on both the player row and card");
    boolean ellipsis = false;
    for (String text : s.labels)
      if (text.startsWith("A.Extra") && text.endsWith("…")) ellipsis = true;
    check(ellipsis, "Ellipsis only after abbreviating a long last name");
    session.close(false);
    check(!session.receive(other, match), "No delivery after exit");
    return checks;
  }

  private void kickoff(DesktopSurface surface, Catalog catalog) throws Exception {
    Match pre = new EspnFeed(catalog, null).parse(League.NBA, TestData.bytes("nba")).get(0);
    long at = data.at;
    Match.Detail preview =
        new SummaryParser(catalog).parse(pre, TestData.bytes("detail-" + pre.id), at - 1000);
    Match live =
        new Match(
            pre.league, pre.id, pre.start, Match.State.LIVE, "STATUS_IN_PROGRESS", "11:55", 1,
            pre.home, pre.away, pre.venue, "", pre.logo);
    Deck deck = data.board(live);
    deck.boards.put(preview);
    deck.library.playback.history.remember(preview);
    check(
        deck.boards.details(pre) == preview && preview.sides[1].players.get(0).stats[0].equals("31.2"),
        "The pregame leader has a season average");
    check(deck.boards.details(live) == null, "Kickoff invalidates the preview for live views");
    WatchSession session = new WatchSession(deck, live, at);
    check(session.history.detail(pre, at) == preview, "Keep the pregame observation in history");
    check(session.history.detail(live, at) == null, "A fresh preview cannot postpone a live fetch");
    check(!session.receive(session.current, preview), "Reject a late preview after kickoff");
    StatsPanel panel = new StatsPanel(session, true, true);
    panel.bind(at, true);
    panel.players();
    check(panel.bind(at, true).contains("Data unavailable"), "No season leader during a failed fetch");
    draw(surface, panel);
    check(!surface.labels.contains("31.2"), "Season average is never drawn as game points");
    Match.Detail first = new Match.Detail(live.key, at + 1000, Match.State.LIVE);
    check(session.receive(session.current, first), "Allow the first live payload immediately");
    session.adjust(30, at);
    check(session.stats(at + 30000) == null, "Delay never falls back to season averages");
    check(session.stats(at + 31000) == first, "First live payload appears at its own cutoff");
    check(session.history.detail(pre, at + 31000) == preview, "A delayed preview stays pregame");
  }

  private void athletes(DesktopSurface surface, Catalog catalog, League league, String file)
      throws Exception {
    Match m = new EspnFeed(catalog, null).parse(league, TestData.bytes(file)).get(0);
    long at = data.at;
    Match.Detail detail = new SummaryParser(catalog).parse(m, TestData.bytes("detail-" + m.id), at);
    Deck deck = data.board(m);
    deck.boards.put(detail);
    WatchSession session = new WatchSession(deck, m, at);
    for (boolean dark : new boolean[] {false, true})
      for (boolean en : new boolean[] {false, true}) {
        StatsPanel panel = new StatsPanel(session, en, dark);
        String original = panel.bind(at, false);
        panel.players();
        for (int slot = 0; slot < 2; slot++) {
          if (slot == 1) panel.team(1);
          List<Match.Player> list = detail.sides[m.sideAt(slot)].players;
          check(list.size() == (m.nba() ? 9 : 11), "Played athletes only");
          String last = "";
          for (int i = 0; i < list.size(); i++) {
            if (i > 0) panel.move(1);
            Match.Player p = list.get(i);
            last = panel.bind(at, false);
            check(
                last.contains(p.en) && last.contains(m.teamAt(slot).name(en)), "Athlete and team");
            draw(surface, panel);
            if (p.en.equals("Nikola Jokić")) {
              check(
                  last.contains(en ? "PTS  29" : "得分  29")
                      && last.contains(en ? "TO  10" : "失误  10")
                      && last.contains(en ? "+/-  -3" : "正负值  -3"),
                  "Negative plus/minus retained");
            }
            if (p.en.equals("Nickeil Alexander-Walker"))
              check(last.contains("5/12") && last.contains("32"), "Three-pointers and points");
            if (p.en.equals("Luis Díaz"))
              check(last.contains(en ? "Saves  –" : "扑救  –"), "Unreported saves are not zero");
            if (p.en.equals("Jonas Urbig"))
              check(last.contains(en ? "Saves  0" : "扑救  0"), "Reported zero saves");
            if (p.en.equals("Karl Hein"))
              check(last.contains(en ? "Saves  4" : "扑救  4"), "Visiting goalkeeper");
          }
          panel.move(1);
          check(last.equals(panel.bind(at, false)), "Last player clamps");
        }
        check(panel.back() && original.equals(panel.bind(at, false)), "Return to exact team view");
        panel.move(1);
        panel.bind(at, false);
        draw(surface, panel);
        panel.players();
        panel.bind(at, true);
        draw(surface, panel);
        check(
            panel.back() && panel.bind(at, false).contains(en ? "Game details" : "比赛详情"),
            "Return to events after inspecting players");
      }

    StatsPanel panel = new StatsPanel(session, true, true);
    panel.bind(at, false);
    panel.players();
    panel.bind(at, false);
    panel.move(1);
    String focus = detail.sides[m.sideAt(0)].players.get(1).en;
    Match.Detail reordered =
        new SummaryParser(catalog).parse(m, TestData.bytes("detail-" + m.id), at + 5000);
    Collections.reverse(reordered.sides[m.sideAt(0)].players);
    session.receive(session.current, reordered);
    check(panel.bind(at + 5000, false).contains(focus), "Player follows ID after sorting");
    session.adjust(10, at);
    check(
        !panel.bind(at + 5001, false).contains(focus) && !panel.inPlayers(),
        "No player before delay");
    panel.players();
    check(!panel.inPlayers(), "Delay cannot be bypassed");
    panel.bind(at + 11000, false);
    panel.players();
    check(
        panel.bind(at + 11000, false).contains(detail.sides[m.sideAt(0)].players.get(0).en),
        "Select using only eligible details");
    ViewerPlayback.menu(deck, m);
    deck.input(Deck.Key.OK, at);
    check(
        !panel.bind(at + 20000, false).contains(focus) && !panel.inPlayers(),
        "Protection closes player view");
  }
}
