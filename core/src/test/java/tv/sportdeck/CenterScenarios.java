package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Studio.View.*;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** Small extracts of provider responses keep clock, score and identity joins reproducible. */
final class CenterScenarios {
  private final TestData data;
  private final JSONObject samples;
  private final Deck deck;
  private final Studio center;
  private int count;

  CenterScenarios(TestData data) throws Exception {
    this.data = data;
    deck = data.deck;
    center = deck.studio;
    samples = new JSONObject(new String(TestData.bytes("center"), "UTF-8"));
  }

  private void check(boolean assertion, String message) {
    if (!assertion) throw new AssertionError(message);
    count++;
  }

  private byte[] payload(String name) throws Exception {
    return samples.getJSONObject(name).toString().getBytes("UTF-8");
  }

  Match game(String key, League league) throws Exception {
    Match m = data.feed.parse(league, payload(key)).get(0);
    if (samples.has(key + "Summary"))
      data.boards.put(new SummaryParser(data.names).parse(m, payload(key + "Summary")));
    return m;
  }

  Explorer.Data recent() throws Exception {
    return data.feed.explorer().recent(samples.getJSONObject("overview"), League.NBA);
  }

  Explorer.Data search() throws Exception {
    return data.feed.explorer().results(samples.getJSONObject("search"));
  }

  private void keys(Deck.Key... keys) {
    for (Deck.Key k : keys) deck.input(k, data.now);
  }

  private void time() throws Exception {
    check(GameClock.remaining("18.7", 4) == 18700, "tenths with no colon");
    check(GameClock.remaining("0.03", 5) == 30, "hundredths");
    check(
        GameClock.remaining("5:00", 5) == 300000 && GameClock.remaining("5:00.1", 5) < 0,
        "OT length");
    for (String bad : new String[] {"-1", "60", "0:73", "3:1.1111", "NaN", "12:01", ""})
      check(GameClock.remaining(bad, 1) < 0, "reject " + bad);
    check(
        Explorer.restDays(Dates.parse("2026-03-08T01:30Z"), Dates.parse("2026-03-10T00:30Z")) == 1,
        "Eastern calendar and daylight savings");
    Match m = data.boards.match("nba:401910132");
    JSONObject test = new JSONObject().put("header", new JSONObject().put("id", m.id));
    JSONObject row =
        new JSONObject()
            .put("id", "501")
            .put("period", new JSONObject().put("number", 4))
            .put("clock", new JSONObject().put("displayValue", "9.8"))
            .put("homeScore", 2)
            .put("awayScore", 0)
            .put("scoringPlay", true);
    test.put("plays", new JSONArray().put(row).put(row));
    Match.Detail parsed = new SummaryParser(data.names).parse(m, test.toString().getBytes("UTF-8"));
    check(
        parsed.lead.size() == 1 && parsed.lead.get(0)[0] == 2870200,
        "deduplicate and retain final seconds");
    Boards cache = new Boards();
    cache.put(new Match.Detail(m.key, 2000));
    cache.mergeDetail(new Match.Detail(m.key, 1000));
    check(cache.details(m).fetched == 2000, "older optional lookup cannot replace newer details");
    check(
        !parsed.analysis.complete && parsed.analysis.units.isEmpty(),
        "partial game cannot be replayed or used as lineup proof");
  }

  private void context() throws Exception {
    GameInfo tie = new GameInfo(2026, "knockout-round-playoffs", 2, 5, 7, "", "");
    check(
        tie.label(false).equals("淘汰赛附加赛") && tie.label(true).equals("Knockout play-offs"),
        "localized knockout phase");
    Match semi = game("semi", League.CHAMPIONS), nba = game("playoffs", League.NBA);
    check(
        semi.context.leg == 2 && semi.context.home == 2 && semi.context.away == 1,
        "aggregate orientation");
    check(nba.context.home == 2 && nba.context.away == 3, "playoff series, not individual score");
    check(
        new Bracket(League.CHAMPIONS, Arrays.asList(semi, semi)).ties.size() == 1,
        "one row per tie");
    Match schedule = game("schedule", League.CHAMPIONS);
    check(
        schedule.scored() && schedule.start > 0 && schedule.state == Match.State.FINAL,
        "team schedule schema");
    Match ucl = game("ucl", League.CHAMPIONS);
    Analysis cup = data.boards.details(ucl).analysis;
    check(
        cup.shootout.size() == 10
            && cup.plays.size() == 2
            && cup.shootout.get(9).score().equals("4 – 3"),
        "penalties outside regulation score");
    check(!cup.mapAvailable && cup.attempts.isEmpty(), "no fabricated map");
    Match mls = game("mls", League.MLS);
    Analysis a = data.boards.details(mls).analysis;
    check(
        a.complete && !a.attempts.isEmpty() && a.totalShots[0] > 0 && a.totalShots[1] > 0,
        "MLS attempts by team");
    Match asia = game("asia", League.ASIAN),
        world = game("cup", League.CLUB_WORLD),
        america = game("copa", League.AMERICAS);
    for (Match m : Arrays.asList(asia, world, america, mls)) {
      check(center.replay.toggle(m, data.boards.details(m)), m.key + " add to replay");
    }
    ParallelDay day = center.replay;
    check(day.canRank() && day.standings().size() == 8, "selected-match table");
    check(!day.toggle(ucl, data.boards.details(ucl)), "limit to four matches");
    check(day.standings().get(0).points == 1, "kickoff is level");
    day.play(data.now);
    check(day.tick(data.now + 1000) && day.elapsed == 60000, "parallel time");
    day.step(1);
    check(!day.playing && day.elapsed > 60000, "next score pauses");
    day.elapsed = day.duration;
    for (ParallelDay.Track track : day.games) {
      int[] score = track.at(day.duration);
      check(
          score[0] == track.game.home.score && score[1] == track.game.away.score,
          "replay final " + track.game.key);
    }
    check(day.standings().get(0).points == 3, "results affect only the temporary table");
    center.open(PLAY);
    keys(DOWN);
    check(day.showPoints, "points toggle");
    keys(UP, BACK);
    check(
        day.elapsed == 0 && !day.playing && !day.showPoints && center.screen == null,
        "reset and return");
  }

  private void library() throws Exception {
    List<Subject> results = search().people;
    check(
        results.size() == 3
            && results.get(0).key.equals("nba/p/3936299")
            && results.get(1).key.equals("soccer/t/359"),
        "scope remote IDs");
    check(Subject.fold("João Félix").equals("joaofelix"), "search folds accents");
    Explorer.Data r = recent();
    check(
        r.logs.size() == 5
            && r.logs.get(0).metrics.stream()
                .anyMatch(stat -> stat.key.equals("points") && stat.value.equals("33"))
            && r.nextKey.equals("nba:401910148"),
        "game log keyed by stat name");
    Explorer.Data kane =
        data.feed.explorer().recent(samples.getJSONObject("footballOverview"), League.NATIONS);
    check(
        kane.logs.size() == 5
            && kane.logs.get(0).league == League.BUNDESLIGA
            && kane.logs.get(1).league == League.NATIONS
            && kane.logs.get(4).league == League.CHAMPIONS,
        "cross-competition log");
    check(kane.nextKey.startsWith("ger.1:"), "club game after international duty");
    Library lib = new Library();
    lib.toggle(results.get(0));
    lib.remember(results.get(1));
    lib.goals.put(results.get(0).key, "PTS 30");
    lib.goals.put("nba/p/009", "corrupt");
    List<Match> games = deck.boards.games();
    lib.mute(games.get(2));
    lib.assign(0, games.get(2).key);
    lib.assign(1, games.get(1).key);
    lib.assign(2, games.get(4).key);
    lib.assign(1, games.get(2).key);
    check(
        lib.wall(games).get(0) == games.get(1) && lib.wall(games).get(1) == games.get(2),
        "swap slots");
    lib.layout = 1;
    check(lib.wall(games).get(2) != games.get(4), "hidden pin out of rotation");
    Library copy = new Library();
    copy.restore(lib.save());
    check(
        copy.muted.equals(lib.muted)
            && copy.pins.equals(lib.pins)
            && copy.has(results.get(0))
            && copy.goals.size() == 1
            && copy.recent.size() == 1,
        "restore preferences and drop invalid targets");
    copy.restore("[");
    check(copy.layout == 1, "truncated record");
    copy.nextGames.put(results.get(0).key, games.get(0).key);
    check(copy.match(games.get(0)), "next game join");
    copy.toggle(results.get(0));
    check(!copy.match(games.get(0)), "remove follow key");
    Match.Player p =
        new Match.Player(
            "1",
            "Test Player",
            "Test",
            "",
            "",
            "",
            "",
            new String[] {"20", "12", "10", "0", "0", "4", "35", "2", "1"});
    check(
        Milestone.progress(true, p, "TD") == 3 && Milestone.progress(true, p, "AST 10") == 10,
        "targets");
  }

  private void localDay() throws Exception {
    TimeZone previous = TimeZone.getDefault();
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
      Match game = game("mls", League.MLS);
      String date = Dates.format(game.start, "yyyyMMdd");
      Set<String> days = new LinkedHashSet<>();
      Set<String> failed = new HashSet<>();
      Feed feed =
          new Feed() {
            public List<Match> board(League l, String key) throws IOException {
              days.add(key);
              if (failed.contains(key)) throw new IOException("offline");
              return Arrays.asList(game, game);
            }

            public Match.Detail detail(Match m) {
              throw new AssertionError();
            }

            public Rankings rankings(League l, Rankings.Metric metric) {
              throw new AssertionError();
            }
          };
      Explorer.Data result = Explorer.day(feed, League.MLS, date);
      check(
          date.equals("20261101")
              && days.equals(new HashSet<>(Arrays.asList("20261031", "20261101"))),
          "request the provider days overlapping local midnight and month rollover");
      check(
          !result.partial && result.games.equals(Collections.singletonList(game)),
          "deduplicated local result");
      check(Explorer.day(feed, League.MLS, "20261031").games.isEmpty(), "exclude next local day");
      failed.add("20261101");
      result = Explorer.day(feed, League.MLS, date);
      check(result.partial && result.games.size() == 1, "one failed day retains the other");
      failed.add("20261031");
      try {
        Explorer.day(feed, League.MLS, date);
        throw new AssertionError("failed requests cannot produce an empty success");
      } catch (IOException expected) {
        count++;
      }
    } finally {
      TimeZone.setDefault(previous);
    }
  }

  private void navigation() throws Exception {
    keys(UP, RIGHT, RIGHT, RIGHT, RIGHT, OK);
    check(center.screen != null && center.screen.view == ROOT, "open from navigation");
    keys(RIGHT, RIGHT, DOWN);
    check(center.screen.cursor == 5, "Bottom-right replay card");
    keys(LEFT, OK);
    check(!deck.library.smart, "Director card toggles rotation");
    keys(OK, UP, UP);
    check(center.screen.cursor == Studio.TOOLS && deck.library.smart, "Match action above cards");
    keys(UP, RIGHT, OK);
    check(deck.page == Deck.Page.SETTINGS && center.screen == null, "Center opens global settings");
    keys(BACK);
    check(deck.navigation && deck.nav == Deck.SECTIONS.size(), "Settings returns to its button");
    keys(DOWN, DOWN);
    check(center.atRoot() && center.screen.cursor == 1, "Return to same column");
    keys(LEFT, UP, UP, LEFT);
    check(deck.page == Deck.Page.FOLLOWING && deck.tabs.focused() && center.screen == null,
        "Top bar leaves the center");
    keys(OK);
    check(center.screen != null && center.screen.view == FIND && center.screen.parent == null,
        "Following opens Search without reopening the center");
    keys(BACK, RIGHT, OK);
    check(center.atRoot() && center.screen.cursor == 0, "Search selected on entry");
    keys(OK, OK);
    check(center.wantsKeyboard, "keyboard request");
    deck.search("20260230");
    check(center.screen.view == FIND, "invalid date rejected");
    deck.search("20240210");
    check(
        center.screen == null
            && deck.page == Deck.Page.SCHEDULE
            && deck.timeline.period.key.equals("20240210"),
        "search by date");
    keys(BACK);
    deck.search("Jamal");
    center.screen.data = search();
    center.rebuild();
    keys(DOWN, OK);
    check(center.screen.view == PERSON, "open search result");
    keys(STAR);
    check(deck.library.has(center.screen.subject), "follow player");
    keys(OK);
    check(deck.directory.current != null && deck.directory.current.person(), "open profile");
    keys(BACK);
    check(center.screen.view == PERSON && center.screen.cursor == 0, "restore focus");
    keys(DOWN, OK);
    check(center.screen.view == RECENT, "open player focus");
    center.screen.data = recent();
    center.rebuild();
    keys(OK, OK);
    String who = center.screen.subject.key;
    check("PTS 20".equals(deck.library.goals.get(who)), "set a target");
    DesktopSurface screen = new DesktopSurface();
    boolean language = deck.english;
    for (boolean en : new boolean[] {false, true}) {
      deck.english = en;
      center.rebuild();
      screen.labels.clear();
      new DeckPainter(screen, deck, data.now).draw();
      check(
          screen.labels.contains(en ? "Stop tracking" : "取消追踪")
              && !screen.labels.contains(en ? "Page" : "翻页"),
          "checked target can be stopped on one page");
      keys(DOWN);
      screen.labels.clear();
      new DeckPainter(screen, deck, data.now).draw();
      check(screen.labels.contains(en ? "Switch target" : "更换目标"), "switching to another target");
      keys(OK);
      Library saved = new Library();
      saved.restore(deck.library.save());
      check("PTS 30".equals(saved.goals.get(who)), "persist selected target");
      keys(OK);
      check(!deck.library.goals.containsKey(who), "same target cancels");
      keys(UP);
      screen.labels.clear();
      new DeckPainter(screen, deck, data.now).draw();
      check(screen.labels.contains(en ? "Track" : "追踪"), "track after stopping");
      keys(OK);
    }
    deck.english = language;
    keys(BACK, BACK, BACK, BACK, BACK, BACK, BACK);
    check(center.screen == null && deck.visits.isEmpty(), "no residual modal navigation");
    center.root();
    Studio.Screen start = center.screen;
    Match prior = deck.current();
    deck.visit(game("copa", League.AMERICAS));
    check(deck.page == Deck.Page.DETAIL, "visit game");
    keys(BACK);
    check(center.screen == start && deck.current() == prior, "restore underlying match");
    center.close();
  }

  private static Match live(Match m, String clock, int home, int away) {
    Match.Team[] teams = new Match.Team[2];
    for (int i = 0; i < 2; i++) {
      Match.Team t = m.team(i);
      teams[i] =
          new Match.Team(
              t.id,
              t.en,
              t.zh,
              t.shortEn,
              t.abbr,
              t.logo,
              t.record,
              t.color,
              i == 0 ? home : away,
              -1,
              t.periods,
              t.stats);
    }
    return new Match(
        m.league,
        m.id,
        m.start,
        Match.State.LIVE,
        "STATUS_IN_PROGRESS",
        clock,
        4,
        teams[0],
        teams[1],
        "",
        "",
        "");
  }

  private void alerts() {
    Match source = data.boards.match("nba:401910132");
    Match lead = live(source, "2:02", 101, 98),
        tie = live(source, "25.2", 101, 101),
        swing = live(source, "8.1", 101, 104);
    Deck viewer = new Deck(new Boards());
    viewer.library.assign(0, source.key);
    viewer.library.mute(source);
    long now = data.now;
    for (Match m : Arrays.asList(lead, tie, swing)) {
      viewer.moments.change(League.NBA, Collections.singletonList(m), now);
      viewer.boards.replace(League.NBA, Collections.singletonList(m), now);
      now += 15000;
    }
    check(viewer.moments.entries.get(0).en.equals("Lead change"), "lead change through a tie");
    check(viewer.toastUntil == 0, "per-game mute keeps the log");
    viewer.library.mute(source);
    viewer.moments.failed(League.NBA);
    int alerts = viewer.moments.entries.size();
    viewer.moments.change(League.NBA, Collections.singletonList(lead), now);
    check(viewer.moments.entries.size() == alerts, "no replay of stale notifications");
    viewer.boards.replace(
        League.NBA,
        Arrays.asList(swing, live(data.boards.match("nba:401910131"), "9:00", 12, 13)),
        now);
    viewer.mode = 2;
    viewer.reconcile(now);
    check(GameClock.close(swing) && !GameClock.close(live(source, "6:00", 1, 2)), "clutch window");
    check(
        viewer.moments.next(now).key.equals(swing.key), "director prefers or holds a close finish");
    long[] evening = Studio.evening(data.now);
    check(data.now >= evening[0] && data.now < evening[1], "evening spans local midnight");
    check(data.names.searchText("拜仁慕尼黑").equals("Bayern Munich"), "Chinese local catalog alias");
    check(
        !Web.allowed(Web.COPA_TROPHY + "?x", true) && !Web.allowed(Web.COPA_TROPHY, false),
        "narrow trophy URL");
  }

  private void async() throws Exception {
    BlockingQueue<Runnable> queue = new LinkedBlockingQueue<>();
    StudioEngine worker = new StudioEngine(data.feed, deck, queue::add, () -> {});
    try {
      deck.library.following.clear();
      center.read(Studio.View.SEARCH, f -> new Explorer.Data());
      worker.check(data.now);
      Runnable late = queue.poll(3, TimeUnit.SECONDS);
      check(late != null, "worker response");
      center.back();
      center.open(FIND);
      worker.check(data.now);
      late.run();
      check(center.screen.view == FIND && center.screen.data == null, "ignore stale response");
    } finally {
      worker.stop();
      center.close();
    }
  }

  int run() throws Exception {
    time();
    localDay();
    alerts();
    library();
    context();
    navigation();
    async();
    return count + new BracketScenarios().run();
  }
}
