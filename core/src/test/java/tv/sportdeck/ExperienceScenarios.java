package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

final class ExperienceScenarios {
  int checks;

  void check(boolean ok, String what) {
    if (!ok) throw new AssertionError(what);
    checks++;
  }

  int run() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    Studio u = d.studio;
    long n = t.now;
    t.choose("401910132");
    u.root();
    u.results("Denver");
    d.input(DOWN, n);
    d.input(DOWN, n);
    String match = u.selected().game.key;
    u.screen.data = new CenterScenarios(t).search();
    u.rebuild();
    check(
        u.selected().game != null && match.equals(u.selected().game.key),
        "Search inserts an athlete before a selected match");
    d.input(OK, n);
    check(
        d.page == Deck.Page.DETAIL && match.equals(d.current().key),
        "Confirm still opens the game");
    d.input(OK, n);
    d.input(RIGHT, n);
    check(d.leadPeriod == 1 && d.tab == 0, "Quarter by D-pad");
    DesktopSurface plot = new DesktopSurface();
    new DeckPainter(plot, d, n).draw();
    check(plot.focusCount == 1, "Only the period chart has focus");
    d.input(BACK, n);
    d.input(RIGHT, n);
    check(d.tab == 1, "Exit period mode");
    t = new TestData();
    d = t.deck;
    d.mode = 2;
    d.video.available(d.hero().key);
    d.rotatedAt = n - d.seconds() * 1000L + 180;
    d.input(RIGHT, n);
    d.tick(n + 200);
    check(d.action == Deck.WATCH, "Director keeps the selected action");
    checks += new TabScenarios().run();
    bracketLayout();
    stickyFocus();
    teams();
    replays();
    rankings();
    people();
    calendar();
    smoke();
    return checks;
  }

  void bracketLayout() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    long n = t.now;
    DesktopSurface canvas = new DesktopSurface();
    for (boolean english : new boolean[] {false, true}) {
      d.english = english;
      d.studio.open(Studio.View.BRACKET);
      d.studio.screen.year = 2026;
      d.studio.screen.league = League.CHAMPIONS;
      d.studio.screen.data = new Explorer.Data();
      CenterScenarios games = new CenterScenarios(t);
      d.studio.screen.data.games.add(games.game("semi", League.CHAMPIONS));
      d.studio.screen.data.games.add(games.game("ucl", League.CHAMPIONS));
      d.studio.rebuild();
      new DeckPainter(canvas, d, n).draw();
      canvas.textBounds.check(860, 960);
      int seriesLines = 0;
      for (int i = 0; i < canvas.textBounds.text.size(); i++) {
        if (canvas.textBounds.boxes.get(i).getCenterX() > 738
            && canvas.textBounds.boxes.get(i).getCenterY() > 850
            && canvas.textBounds.text.get(i).startsWith(english ? "Aggregate " : "总比分 "))
          seriesLines++;
      }
      check(seriesLines == 1, "one aggregate label below the bracket");
      d.studio.close();
    }
  }

  void stickyFocus() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    long n = t.now;
    t.choose("401884700");
    Match game = d.hero();
    SpokenIds ids = new SpokenIds();
    d.video.available(game.key);
    int watch = -1, star = -1;
    for (Map.Entry<Integer, SpokenControls.Item> row : ids.update(d, n).entrySet()) {
      if (row.getValue().identity.endsWith("/watch")) watch = row.getKey();
      if (row.getValue().identity.endsWith("/star")) star = row.getKey();
    }
    check(watch > 0 && star > 0, "Both live actions are reachable");
    d.input(RIGHT, n);
    d.video.available("");
    Map<Integer, SpokenControls.Item> after = ids.update(d, n);
    check(
        !after.containsKey(watch) && after.get(star).identity.endsWith("/star"),
        "Disappearing control retires its virtual ID");
    d.input(OK, n);
    check(d.page == Deck.Page.HOME, "Lost watch action consumes OK");
    d.input(OK, n);
    d.input(RIGHT, n);
    d.input(OK, n);
    Match.Detail details = d.boards.details(game);
    d.playerSide = 1;
    d.pick = 4;
    String player = details.sides[1].starters.get(4).id;
    d.input(OK, n);
    check(
        d.directory.current != null && d.directory.current.athlete.id.equals(player),
        "Away starter profile");
    d.input(BACK, n);
    d.input(BACK, n);
    d.input(DOWN, n);
    d.input(OK, n);
    check(d.pick == 4 && d.playerSide == 1 && d.extra == 1, "Pitch and list remember away starter");
    Match.Detail newer =
        new SummaryParser(t.names).parse(game, TestData.bytes("detail-" + game.id), n + 1);
    Collections.swap(newer.sides[1].starters, 4, 6);
    d.boards.mergeDetail(newer);
    d.reconcile(n + 1);
    check(d.pick == 6 && d.playerSide == 1, "Starters rebind by identity");
    d.boards.detailError = game.key;
    check(
        !d.boards.mergeDetail(details)
            && game.key.equals(d.boards.detailError)
            && d.boards.details(game) == newer,
        "Rejected snapshot keeps warning");
    d.boards.mergeDetail(newer);
    check(d.boards.detailError.isEmpty(), "Successful retry clears its own warning");
  }

  void teams() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    t.choose("401884700");
    Match g = d.hero();
    org.json.JSONObject c =
        new org.json.JSONObject(
            "{series:{competitors:[{id:'"
                + g.home.id
                + "',aggregateScore:3,winner:true},{id:'"
                + g.away.id
                + "',aggregateScore:2}]},competitors:[{team:{id:'"
                + g.away.id
                + "'},winner:true}]}");
    org.json.JSONObject event = new org.json.JSONObject();
    check(
        g.home.id.equals(GameInfo.read(League.CHAMPIONS, event, c, g.home, g.away, null).advancing),
        "Series winner takes precedence");
    c.getJSONObject("series").put("completed", false);
    check(
        GameInfo.read(League.CHAMPIONS, event, c, g.home, g.away, null).advancing.isEmpty(),
        "Unfinished series");
    c.getJSONObject("series").remove("completed");
    c.getJSONObject("series").getJSONArray("competitors").getJSONObject(0).remove("winner");
    check(
        GameInfo.read(League.CHAMPIONS, event, c, g.home, g.away, null).advancing.isEmpty(),
        "Single game does not decide ambiguous tie");
    Match.Side side = new Match.Side();
    side.players.add(
        new Match.Player("5", "Alex Test", "Test", "8", "G", "", new String[] {"", "", "", "1-3"}));
    side.shots.add(new Match.Shot(11, 12, true, "5", 1));
    side.shots.add(new Match.Shot(1, 2, true, "5", 0));
    side.shots.add(new Match.Shot(2, 3, true, "other", 1));
    SummaryParser.verifyShots(side);
    check(
        side.shots.get(0).player.equals("5")
            && side.shots.get(1).player.isEmpty()
            && side.shots.get(2).player.isEmpty(),
        "Period and roster required for shooter");
    side.shots.add(new Match.Shot(11, 12, true, "5", 2));
    SummaryParser.verifyShots(side);
    check(
        side.shots.size() == 4
            && side.shots.get(0).player.isEmpty()
            && side.shots.get(3).player.isEmpty(),
        "Conflicting FG stays on team plot only");
    check(
        "1/1".equals(Advanced.fraction(1, 1)) && "".equals(Advanced.fraction(0, 0)),
        "Samples require a denominator");
    Match.Detail info = d.boards.details(g);
    Analysis stoppage = new Analysis();
    org.json.JSONObject extra = new org.json.JSONObject();
    org.json.JSONArray goals = new org.json.JSONArray();
    for (int[] item : new int[][] {{1, 2880}, {2, 2760}, {2, 5580}}) {
      goals.put(
          new org.json.JSONObject(
              "{id:'"
                  + item[1]
                  + "',type:{text:Goal},period:{number:"
                  + item[0]
                  + "},team:{id:'"
                  + g.home.id
                  + "'},clock:{value:"
                  + item[1]
                  + "},scoringPlay:true}"));
    }
    stoppage.parse(extra.put("keyEvents", goals), g, info);
    check(
        stoppage.duration == 5580000
            && stoppage.plays.get(0).elapsed < stoppage.plays.get(1).elapsed,
        "Stoppage goals remain in source order");
    ParallelDay replay = new ParallelDay();
    replay.games.add(new ParallelDay.Track(g, stoppage));
    replay.reset();
    replay.play(t.now);
    for (int j = 1; j <= 100; j++) replay.tick(t.now + 710 * j);
    check(
        !replay.playing && replay.score(replay.games.get(0))[0] == 3,
        "Automatic replay includes last stoppage goal");
    ParallelDay.Track second = new ParallelDay.Track(g, stoppage);
    replay.games.add(second);
    replay.reset();
    replay.elapsed = replay.duration;
    replay.step(-1);
    check(
        !replay.displayClock(second, true).equals("Final") && replay.score(second)[0] == 2,
        "A same-clock goal remains pending");
    replay.play(t.now);
    replay.tick(t.now + 710);
    check(
        replay.displayClock(second, true).equals("Final") && replay.score(second)[0] == 3,
        "Resume consumes the last goal before restart");
    info.analysis.availability.clear();
    String reports =
        "{injuries:[{team:{id:'"
            + g.home.id
            + "'},injuries:[{athlete:{id:42,displayName:'Alex"
            + " Test'},status:'Out',date:'2026-02-22T13:00Z'},{athlete:{id:42,displayName:'Alex"
            + " Test'},status:'Questionable',date:'2026-02-21T12:00Z'}]}]}";
    Analysis a = new Analysis();
    a.parse(new org.json.JSONObject(reports), g, info);
    check(
        a.availability.size() == 1 && a.availability.get(0).detail.equals("Out"),
        "Newer report by athlete ID");
    Analysis late = new Analysis();
    late.parse(new org.json.JSONObject(reports.replace("2026-02-", "2099-02-")), g, info);
    check(late.availability.isEmpty(), "Later injuries cannot change a historical pregame report");
    info.analysis.availability.addAll(a.availability);
    d.studio.match(g);
    d.studio.open(Studio.View.PREVIEW);
    d.studio.open(Studio.View.AVAILABILITY);
    check(
        d.studio.selected().reports[0] != null && d.studio.selected().reports[1] == null,
        "One-sided availability");
    d.input(BACK, t.now);
    check(d.studio.screen.view == Studio.View.PREVIEW, "Availability Back to preview");
  }

  void replays() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    t.choose("401910132");
    Match m = d.hero();
    ParallelDay day = new ParallelDay();
    check(day.toggle(m, t.boards.details(m)), "Replay selection");
    ParallelDay.Track track = day.games.get(0);
    day.elapsed = day.duration;
    day.step(-1);
    int[] second = day.score(track);
    if (second[1] != 122) throw new AssertionError("Last free throw");
    int at = day.elapsed;
    day.step(-1);
    check(
        at == day.elapsed && day.score(track)[1] == 121 && day.nextTrack() == track,
        "First of two at 33.1");
    day.step(1);
    check(day.elapsed == at && day.score(track)[1] == 122, "Second free throw remains addressable");
    day.step(-1);
    day.step(-1);
    check(day.score(track)[1] == 120, "Before both attempts");
    long n = t.now;
    d.input(OK, n);
    d.input(LEFT, n);
    d.input(OK, n);
    check(d.menu.items.size() == 3, "Box score team picker");
    d.menu.choose(1);
    Match.Detail info = t.boards.details(m);
    check(BoxScore.side(m, info, d.extra) == 1 && d.pick == 0, "Direct away team box");
    String who = BoxScore.visible(m, info, d.extra).get(0).id;
    Match.Detail newer =
        new SummaryParser(t.names).parse(m, TestData.bytes("detail-" + m.id), n + 2);
    Collections.swap(newer.sides[1].players, 0, 7);
    d.boards.mergeDetail(newer);
    d.reconcile(n + 2);
    check(
        who.equals(BoxScore.visible(m, newer, d.extra).get(d.pick).id),
        "Roster crosses pages on a refresh");
    d.input(BACK, n);
    d.tab = 1;
    d.extra = 0;
    d.input(OK, n);
    check(d.menu.items.size() == 5, "Do not infer an unknown shooter");
    d.input(BACK, n);
    Match.Side team = newer.sides[1];
    team.shots.add(new Match.Shot(10, 20, true, team.players.get(0).id, 1));
    SummaryParser.verifyShots(team);
    d.input(OK, n);
    check(d.menu.items.size() > 5, "Verified shooter offered after periods");
    d.menu.choose(d.menu.items.size() - 1);
    check(d.choices.side >= 0 && !d.choices.athlete.isEmpty(), "Shot selection");
    check(d.choices.filtered(1) && !d.choices.filtered(0), "Opponent keeps its team chart");
    check(!new Match.Shot(5, 75, true).visible(), "Off-chart attempts are not drawn");
    d.choices.pair[0] = newer.sides[0].players.get(0).id;
    d.choices.pair[1] = "retired";
    d.tab = 2;
    d.extra = 0;
    new DeckPainter(new DesktopSurface(), d, n).draw();
    check(d.choices.player(newer, 1, 0) == null, "Missing opponent stays unassigned");
  }

  void rankings() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    long n = t.now;
    d.page = Deck.Page.RANKINGS;
    Browse b = d.browse;
    b.enter(League.NBA);
    b.focus = Browse.Focus.RESULTS;
    b.received = n;
    b.ranking =
        new RankingParser(t.names)
            .parse(League.NBA, Rankings.Metric.TABLE, TestData.bytes("standings-nba"));
    check(d.rankingRows().size() == 8, "Regular table");
    d.largeRankings(true);
    check(d.rankingRows().size() == 6, "Large table");
    d.input(RIGHT, n);
    d.input(OK, n);
    check(b.more, "Additional columns");
    d.input(RIGHT, n);
    d.input(DOWN, n);
    d.input(OK, n);
    check(d.menu.items.size() == 2, "Jump between conferences");
    d.input(DOWN, n);
    check(
        d.menu.active() && d.menu.cursor == 1 && b.page == 0,
        "Down moves to West without accepting East");
    d.input(OK, n);
    check(
        !d.menu.active() && b.page > 0 && b.ranking.pages.get(b.page).title(false).equals("西部"),
        "Commit West with OK");
    d.input(RIGHT, n);
    d.input(DOWN, n);
    d.input(OK, n);
    d.input(UP, n);
    d.input(OK, n);
    check(b.page == 0, "Jump back to East");
    d.input(OK, n);
    d.pick = 5;
    d.input(DOWN, n);
    check(b.page == 1 && d.pick == 0, "Next ranking page");
    d.input(RIGHT, n);
    check(d.menu.items.size() >= 3, "Neighbors across pages");
    d.input(BACK, n);
    d.input(UP, n);
    check(b.page == 0 && d.pick == 5, "Reverse crossing");
    SpokenControls spoken = new SpokenControls(d, n);
    spoken.items.get(0).focus.run();
    d.input(OK, n);
    check(
        d.page == Deck.Page.HOME && d.pick < 0 && d.directory.current == null,
        "Spoken navigation clears ranking row");
    d.options(Deck.Page.SETTINGS);
    d.input(DOWN, n);
    int before = d.appearance;
    d.col = (before + 1) % 3;
    check(OptionsPainter.sampling(d), "Appearance preview");
    d.input(BACK, n);
    check(d.appearance == before && !OptionsPainter.sampling(d), "Discard preview");
  }

  void people() throws Exception {
    TestData t = new TestData();
    Profile p = Profile.parse(TestData.bytes("profile-3936299"), "3936299", t.names);
    List<Archive.Season> career =
        Archive.career(Archive.json(TestData.bytes("career-nba")), League.NBA, t.names);
    check("24".equals(p.sample(career)), "Match regular season, team, PTS, REB and AST");
    check("".equals(p.sample(career.subList(1, career.size()))), "Do not reuse last season GP");
    org.json.JSONObject root = Archive.json(TestData.bytes("player-titles"));
    org.json.JSONObject first = root.getJSONArray("honours").getJSONObject(0);
    first
        .put("strHonour", "Scoring Champion")
        .put("strSport", "Basketball")
        .put("idLeague", "4387");
    List<Archive.Award> out =
        Archive.honours(root, new Archive.Identity("34179705", "", ""), League.NBA);
    check(
        !out.isEmpty() && out.get(0).competition.isEmpty(), "Individual award is not a team title");
  }

  void smoke() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    SpokenIds ids = new SpokenIds();
    Random rng = new Random(1100);
    Deck.Key[] remote = {
      UP, UP, DOWN, DOWN, LEFT, RIGHT, OK, OK, OK, BACK, BACK, PREV, NEXT, MENU, STAR, PAUSE
    };
    long now = t.now;
    for (int i = 0; i < 50000; i++) {
      Deck.Key key = remote[rng.nextInt(remote.length)];
      now += i % 2 == 0 ? 68 : 100;
      if (!d.input(key, now)) d.go(0, now);
      if (i % 29 == 0) {
        d.tick(now);
        ids.update(d, now);
      }
      if (i % 800 == 0) {
        d.english = !d.english;
        d.appearance = 1 + (i / 800 / 2) % 2;
        d.reduceMotion = i % 1600 == 0;
      }
    }
    check(d.menu.cursor >= 0, "Mixed remote sequence");
  }

  void calendar() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    long n = t.now;
    DatePicker picker = new DatePicker(d, null, n);
    picker.year();
    check(d.menu.columns == 4 && d.menu.cursor == 1, "Year grid");
    d.input(DOWN, n);
    check(d.menu.cursor == 5, "Four years per row");
    picker.date.set(Calendar.YEAR, 2024);
    picker.month();
    d.menu.choose(1);
    check(d.menu.items.size() == 30 && d.menu.columns == 7, "Leap year with full month option");
    d.input(DOWN, n);
    check(d.menu.cursor == 1 && d.menu.weekday == 3, "Leap February begins on Thursday");
    d.input(DOWN, n);
    check(d.menu.cursor == 8, "One week down");
    d.input(BACK, n);
    check(!d.menu.active() && d.menu.columns == 1, "Cancel resets menu geometry");
  }
}
