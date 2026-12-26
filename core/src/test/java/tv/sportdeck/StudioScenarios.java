package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Rankings.Metric.*;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.json.*;

final class StudioScenarios {
  private int assertions;
  private final TestData data;
  private final DesktopSurface canvas;

  StudioScenarios(DesktopSurface canvas) throws Exception {
    this.canvas = canvas;
    data = new TestData();
  }

  private void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
    assertions++;
  }

  int run() throws Exception {
    motion();
    animatedHeader();
    centerLayout();
    centerDashboard();
    centerPreviews();
    centerRefresh();
    shotPreparation();
    calendarHistory();
    competitions();
    analytics();
    profiles();
    assertions += new DirectoryScenarios(canvas).run();
    return assertions;
  }

  private void motion() {
    FocusMotion f = new FocusMotion();
    f.move(20, 50, 200, 60, 28, 2, 0, false);
    check(!f.sample(0) && f.bounds[0] == 20, "static selection");
    f.move(180, 50, 200, 60, 28, 2, 100, true);
    check(f.sample(155) && f.bounds[0] > 20 && f.bounds[0] < 180, "moving focus");
    float mid = f.bounds[0];
    f.move(340, 50, 200, 60, 28, 2, 155, true);
    check(f.bounds[0] == mid, "retarget starts at visible position");
    check(!f.sample(246) && f.bounds[0] == 340, "no stale key queue");
    f.move(100, 700, 420, 228, 26, 2, 250, true);
    check(f.bounds[1] >= 700, "no sweep across unrelated controls");
    f.move(20, 50, 200, 60, 28, 2, 260, false);
    check(!f.sample(260) && f.bounds[0] == 20, "less motion snaps");
    f.hide();
    check(!f.visible, "hidden when no item is focused");
  }

  private void animatedHeader() {
    Deck deck = new Deck(new Boards());
    FocusMotion focus = new FocusMotion();
    canvas.overlay = focus;
    try {
      deck.input(UP, data.now);
      for (int i = 0; i <= Deck.SECTIONS.size(); i++) {
        focus.begin();
        new DeckPainter(canvas, deck, data.now).draw();
        focus.move(1764, 55, 68, 68, 34, 2, 0, true);
        int before = canvas.vectors;
        focus.draw(canvas, 30, true, true);
        check(
            deck.navigation
                && deck.nav == i
                && canvas.vectors - before == Deck.SECTIONS.size() + (i == 0 ? 3 : 1),
            "navigation includes sections, settings, layout and funnel");
        deck.input(RIGHT, data.now);
      }
      focus.begin();
      int before = canvas.vectors;
      focus.draw(canvas, 60, true, true);
      check(canvas.vectors == before, "no icons retained after a frame reset");
    } finally {
      canvas.overlay = null;
    }
  }

  private void centerRefresh() {
    Boards b = new Boards();
    Deck d = new Deck(b);
    Match first = data.boards.games(League.BUNDESLIGA).get(0);
    Match next = data.boards.games(League.NBA).get(0);
    b.replace(first.league, Collections.singletonList(first), data.now);
    d.reconcile(data.now);
    d.studio.root();
    d.input(UP, data.now);
    check(d.studio.screen.cursor == Studio.TOOLS, "Match action selected");
    b.replace(first.league, Collections.emptyList(), data.now + 1);
    d.reconcile(data.now + 1);
    check(
        d.studio.screen.game == null && d.studio.screen.cursor == 0,
        "Removed game releases the action");
    b.replace(next.league, Collections.singletonList(next), data.now + 2);
    d.reconcile(data.now + 2);
    check(
        d.studio.screen.game == next && d.studio.screen.league == next.league,
        "Center follows the replacement match");
  }

  private void centerDashboard() {
    for (Boards boards : Arrays.asList(data.boards, new Boards())) {
      Deck deck = new Deck(boards);
      deck.reconcile(data.now);
      deck.studio.root();
      for (boolean english : new boolean[] {false, true}) {
        deck.english = english;
        deck.studio.rebuild();
        for (int theme : new int[] {1, 2}) {
          deck.appearance = theme;
          canvas.labels.clear();
          new DeckPainter(canvas, deck, data.now).draw();
          check(
              canvas.labels.contains(english ? "Search" : "搜索")
                  && canvas.labels.contains(english ? "Center" : "中心"),
              "Localized center with top bar");
          check(
              canvas.labels.contains(english ? "Match center" : "比赛分析")
                  == !boards.games().isEmpty(),
              "Context only for an actual game");
          check(!canvas.labels.contains(english ? "Filter" : "筛选"), "No Home-only actions");
        }
      }
      deck.input(UP, data.now);
      if (!boards.games().isEmpty()) deck.input(UP, data.now);
      check(
          deck.navigation && deck.nav == Deck.SECTIONS.indexOf(Deck.Page.STUDIO),
          "Center reaches its own tab");
      deck.input(BACK, data.now);
      deck.input(BACK, data.now);
      check(deck.studio.screen == null && !deck.navigation, "Back restores the prior page");
    }
  }

  private void centerLayout() {
    Deck deck = new Deck(data.boards);
    Match game = data.boards.match("nba:401910132");
    deck.studio.match(game);
    try {
      canvas.checkMatchPanel = true;
      for (boolean english : new boolean[] {false, true}) {
        deck.english = english;
        deck.studio.rebuild();
        canvas.centeredTeams = 0;
        new DeckPainter(canvas, deck, data.now).draw();
        check(canvas.centeredTeams >= 2, "team names centered below the two badges");
      }
    } finally {
      canvas.checkMatchPanel = false;
    }
    deck.studio.close();
    deck.studio.open(Studio.View.LEAGUES);
    deck.studio.screen.cursor = League.MLS.position();
    canvas.requested.clear();
    new DeckPainter(canvas, deck, data.now).draw();
    check(
        canvas.requested.contains(Trophy.MLS.url) && !canvas.requested.contains(Trophy.ASIAN.url),
        "only the highlighted competition requests its trophy");
  }

  private void centerPreviews() throws Exception {
    Deck deck = new Deck(data.boards);
    Studio ui = deck.studio;
    deck.reduceMotion = true;
    for (boolean english : new boolean[] {true, false}) {
      deck.english = english;
      deck.appearance = english ? 1 : 2;
      ui.open(Studio.View.FIND);
      canvas.labels.clear();
      new DeckPainter(canvas, deck, data.now).draw();
      check(
          !canvas.labels.contains(english ? "Recently viewed" : "最近浏览"),
          "No history caption on an empty search shelf");
      check(
          canvas.labels.contains(Dates.format(data.now, "yyyyMMdd")),
          "Search provides a local calendar example");
      ui.results("fixture-only-no-local-match");
      ui.screen.data = new Explorer.Data();
      for (int i = 0; i < 8; i++) {
        Match.Player player =
            new Match.Player(
                "" + i,
                "A deliberately long name for the test player " + i,
                "",
                "",
                "",
                "portrait-" + i,
                new String[0]);
        ui.screen.data.people.add(new Subject(League.NBA, null, player));
      }
      ui.rebuild();
      canvas.labels.clear();
      canvas.requested.clear();
      new DeckPainter(canvas, deck, data.now).draw();
      check(
          canvas.labels.contains(english ? "Search results" : "匹配结果")
              && canvas.labels.contains("8"),
          "Search summary counts matches across pages");
      check(
          !canvas.labels.contains(english ? "Game Center" : "观赛中心"),
          "Search has a standalone heading");
      check(
          canvas.requested.size() == 6
              && canvas.requested.contains("portrait-5")
              && !canvas.requested.contains("portrait-6"),
          "Edit search plus six visible players");
      deck.input(NEXT, data.now);
      canvas.requested.clear();
      new DeckPainter(canvas, deck, data.now).draw();
      canvas.textBounds.check(130, 930);
      check(
          canvas.focusCount == 1
              && canvas.requested.size() == 2
              && canvas.requested.contains("portrait-6")
              && canvas.requested.contains("portrait-7"),
          "Only the next page is drawn, including the selected portrait");
      ui.close();
    }
    deck.english = true;
    ui.match(data.boards.match("nba:401910132"));
    canvas.labels.clear();
    new DeckPainter(canvas, deck, data.now).draw();
    check(
        canvas.labels.contains("Q4")
            && canvas.labels.contains("ATL")
            && canvas.labels.contains("DEN"),
        "Reconciled NBA period summary");
    ui.close();
    JSONObject root = new JSONObject(new String(TestData.bytes("nbaPrev"), "UTF-8"));
    JSONObject game = EspnFeed.first(EspnFeed.first(root, "events"), "competitions");
    EspnFeed.first(game, "competitors").put("score", "999");
    ui.match(data.feed.parse(League.NBA, root.toString().getBytes("UTF-8")).get(0));
    canvas.labels.clear();
    new DeckPainter(canvas, deck, data.now).draw();
    check(!canvas.labels.contains("Q4"), "Suppress inconsistent period scores");
    ui.close();
    ui.match(data.boards.match("ger.1:401884700"));
    canvas.labels.clear();
    new DeckPainter(canvas, deck, data.now).draw();
    check(
        canvas.labels.contains("73.2%") && canvas.labels.contains("26.8%"),
        "Football possession uses both supplied percentages");
  }

  private void shotPreparation() {
    Match game = data.boards.match("nba:401910132");
    Match.Detail source = data.boards.details(game);
    DetailPainter renderer = new DetailPainter(canvas, data.deck, data.now);
    canvas.prepared.clear();
    canvas.requested.clear();
    renderer.prepareShots(game, source);
    check(
        canvas.prepared.equals(EnumSet.of(Surface.Chart.HOME_SHOTS, Surface.Chart.AWAY_SHOTS)),
        "both shot charts prepared from loaded game");
    check(canvas.requested.isEmpty(), "preparation never requests player or team art");
    Match.Detail partial = new Match.Detail(game.key, 0);
    partial.sides[1].shots.addAll(source.sides[1].shots);
    canvas.prepared.clear();
    renderer.prepareShots(game, partial);
    check(
        canvas.prepared.equals(EnumSet.of(Surface.Chart.AWAY_SHOTS)),
        "a missing court has no cached placeholder");
  }

  private Match datedGame(String id, String at) {
    Match m = data.boards.match("nba:401910132");
    return new Match(
        m.league,
        id,
        Dates.parse(at),
        m.state,
        m.phase,
        m.clock,
        m.period,
        m.home,
        m.away,
        m.venue,
        "",
        "");
  }

  private void calendarHistory() throws Exception {
    TimeZone previous = TimeZone.getDefault();
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
      Match first = datedGame("1", "2025-05-31T16:00Z");
      Match before = datedGame("2", "2025-05-31T15:59Z");
      Match last = datedGame("3", "2025-06-30T15:59Z");
      Match after = datedGame("4", "2025-06-30T16:00Z");
      List<String> queries = new ArrayList<>();
      Explorer.CalendarRead read =
          (key, result) -> {
            queries.add(key);
            return key.length() == 6
                ? Arrays.asList(after, last, last)
                : Arrays.asList(first, before, last);
          };
      Explorer.Data june = Explorer.calendar(League.NBA, "202506", read);
      check(
          queries.equals(Arrays.asList("202506", "20250531")),
          "month requests its overlapping provider day");
      check(
          !june.partial && june.games.equals(Arrays.asList(first, last)),
          "local month is sorted, deduplicated and ends at exclusive midnight");
      june =
          Explorer.calendar(
              League.NBA,
              "202506",
              (key, result) -> {
                if (key.length() == 8) throw new IOException("offline");
                return Collections.singletonList(last);
              });
      check(
          june.partial && june.games.equals(Collections.singletonList(last)),
          "preserve the main month when the boundary day fails");
      TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"));
      queries.clear();
      Explorer.calendar(League.NBA, "202403", read);
      check(
          queries.equals(Arrays.asList("202403", "20240401")),
          "western zones include the next provider day across daylight saving time");
      TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
      long at = Dates.parse("1966-07-30T14:00Z");
      check(
          at < 0
              && Dates.stamp(at, false).equals("1966年7月30日  14:00")
              && Dates.full(at, true).equals("Jul 30, 1966")
              && Dates.relative(at, data.now, true).equals("Jul 30  Sat")
              && Dates.kickoff(at, data.now, false).equals("7月30日  14:00"),
          "archive kickoffs before 1970 remain visible in both languages");
      check(
          Dates.stamp(0, false).equals("—") && Dates.relative(0, data.now, true).equals("—"),
          "missing dates keep the placeholder");
    } finally {
      TimeZone.setDefault(previous);
    }
  }

  private void competitions() throws Exception {
    JSONObject samples = new JSONObject(new String(TestData.bytes("cups"), "UTF-8"));
    int parsed = 0;
    for (League l : League.ALL) {
      if (!samples.has(l.key)) continue;
      List<Match> list =
          data.feed.parse(l, samples.getJSONObject(l.key).toString().getBytes("UTF-8"));
      check(!list.isEmpty() && list.get(0).league == l, l.key);
      check(!list.get(0).home.zh.isEmpty() && !list.get(0).away.zh.isEmpty(), "local team names");
      check(forLeague(l).contains(TABLE) != l.knockoutOnly(), "categories " + l.key);
      parsed++;
    }
    check(parsed == 12 && League.ALL.size() == 29, "competition coverage");
    RankingParser parser = new RankingParser(data.names);
    Rankings nations = parser.parse(League.NATIONS, TABLE, TestData.bytes("standings-nations"));
    check(nations.pages.get(1).title(false).equals("A2 组"), "group label");
    check(
        parser.parse(League.COUPE, GOALS, TestData.bytes("cup-unpublished")).pages.isEmpty(),
        "unpublished statistics");
    Deck deck = data.deck;
    for (Deck.Key k : new Deck.Key[] {UP, RIGHT, OK}) deck.input(k, data.now);
    for (int i = 1; i <= League.ALL.size(); i++) {
      deck.input(DOWN, data.now);
      canvas.labels.clear();
      canvas.requested.clear();
      new DeckPainter(canvas, deck, data.now).draw();
      check(
          deck.filter == i && canvas.labels.contains(League.ALL.get(i - 1).zh),
          "rolling schedule " + i);
    }
    deck.input(BACK, data.now);
    deck.input(BACK, data.now);
  }

  private void analytics() throws Exception {
    Match nba = data.boards.match("nba:401910132");
    Advanced rates = new Advanced(nba, data.boards.details(nba));
    check(
        rates.display(0, 0).equals("53.9%") && rates.display(1, 0).equals("51.0%"),
        "effective field goals");
    check(
        rates.display(0, 1).equals("57.9%") && rates.display(1, 1).equals("55.3%"),
        "true shooting");
    check(
        rates.display(0, 4).equals("109.2") && rates.display(1, 5).equals("114.7"),
        "estimated possessions and rating");
    Match ger = data.boards.match("ger.1:401884700");
    Match.Detail info = data.boards.details(ger);
    check(info.sides[0].honors.contains("uefa.champions=2020"), "title keyed to event team");
    check(new Advanced(ger, info).display(0, 2).equals("90.2%"), "333 completed of 369 passes");
    Match.Detail absent = new Match.Detail(ger.key, 0);
    absent.sides[0].stats = Collections.singletonMap("totalShots", "0");
    check(new Advanced(ger, absent).display(0, 1).equals("–"), "no division by zero");
    check(new Advanced(nba, absent).display(1, 4).equals("–"), "missing components are not zero");
  }

  private void profiles() throws Exception {
    Profile keeper = Profile.parse(TestData.bytes("profile-323790"), "323790", data.names);
    check(
        keeper.originZh.equals("德国") && keeper.height.equals("188 cm"),
        "football country and height");
    try {
      Profile.parse(TestData.bytes("profile-323790"), "77", data.names);
      throw new AssertionError("wrong profile");
    } catch (IOException e) {
      assertions++;
    }
    Deck d = data.deck;
    data.choose("401910132");
    for (Deck.Key k : new Deck.Key[] {OK, RIGHT, RIGHT}) d.input(k, data.now);
    BlockingQueue<Runnable> ui = new LinkedBlockingQueue<>();
    AtomicInteger calls = new AtomicInteger();
    Feed feed =
        new Feed() {
          public List<Match> board(League l, String date) {
            throw new AssertionError();
          }

          public Match.Detail detail(Match m) {
            throw new AssertionError();
          }

          public Rankings rankings(League l, Rankings.Metric metric) {
            throw new AssertionError();
          }

          public Profile profile(League l, String id) throws IOException {
            calls.incrementAndGet();
            return Profile.parse(TestData.bytes("profile-" + id), id, data.names);
          }
        };
    ProfileEngine engine = new ProfileEngine(feed, d, ui::add, () -> {});
    try {
      engine.check();
      check(d.profilePending.isEmpty(), "no prefetch on player comparison");
      d.input(OK, data.now);
      engine.check();
      check(d.profiles && d.profilePending.size() == 2, "only visible profiles");
      Runnable a = ui.poll(3, TimeUnit.SECONDS), b = ui.poll(3, TimeUnit.SECONDS);
      d.input(BACK, data.now);
      engine.check();
      a.run();
      b.run();
      check(
          !d.profiles && d.page == Deck.Page.DETAIL && d.profileCache.isEmpty(),
          "late callback ignored");
      d.input(OK, data.now);
      engine.check();
      for (int i = 0; i < 2; i++) ui.poll(3, TimeUnit.SECONDS).run();
      check(d.profileCache.size() == 2 && d.profilePending.isEmpty(), "two matching profiles");
      check(d.profileCache.get("nba.3936299").metrics.size() == 4, "season data");
      d.input(BACK, data.now);
      engine.check();
      d.input(OK, data.now);
      engine.check();
      check(calls.get() == 4 && d.profilePending.isEmpty(), "profile cache is reused");
      for (boolean en : new boolean[] {true, false}) {
        d.appearance = en ? 1 : 2;
        d.english = en;
        canvas.labels.clear();
        new DeckPainter(canvas, d, data.now).draw();
        check(
            canvas.labels.contains("193 cm")
                && canvas.labels.contains(en ? "Feb 23, 1997" : "1997年2月23日"),
            "biographical facts");
        check(
            canvas.labels.stream().noneMatch(text -> text.contains("…")),
            "no clips on player profiles");
      }
    } finally {
      engine.stop();
    }
  }
}
