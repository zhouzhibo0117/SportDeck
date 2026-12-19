package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import org.json.*;

/**
 * Deliberately runs without a simulator, network, production credentials or external test runner.
 */
public final class Scenarios {
  private int assertions;
  private final TestData data;
  private final Deck d;
  private final DesktopSurface canvas;
  private final long now;

  private Scenarios() throws Exception {
    data = new TestData();
    d = data.deck;
    now = data.now;
    canvas = new DesktopSurface();
  }

  private void check(boolean valid, String what) {
    assertions++;
    if (!valid) throw new AssertionError(what);
  }

  private void press(Deck.Key... keys) {
    for (Deck.Key k : keys) check(d.input(k, now), "Unexpected exit on " + k);
  }

  private void render() {
    canvas.requested.clear();
    new DeckPainter(canvas, d, now).draw();
  }

  private Match changed(int score, String state, String name) throws Exception {
    JSONObject doc = new JSONObject(new String(TestData.bytes("ger.1"), "UTF-8"));
    JSONObject c =
        doc.getJSONArray("events").getJSONObject(0).getJSONArray("competitions").getJSONObject(0);
    c.getJSONObject("status").getJSONObject("type").put("state", state).put("name", name);
    c.getJSONArray("competitors").getJSONObject(0).put("score", String.valueOf(score));
    return data.feed.parse(League.BUNDESLIGA, doc.toString().getBytes("UTF-8")).get(0);
  }

  /** Mutate only the test snapshot. No synthetic score enters the production feed. */
  private void nbaTransitions() throws Exception {
    JSONObject root = new JSONObject(new String(TestData.bytes("nbaPrev"), "UTF-8"));
    JSONObject game = EspnFeed.first(EspnFeed.first(root, "events"), "competitions");
    JSONObject status = game.getJSONObject("status");
    JSONObject type = status.getJSONObject("type");
    type.put("state", "in").put("completed", false).put("name", "STATUS_END_PERIOD");
    status.put("period", 3).put("displayClock", "0:00");
    JSONArray sides = game.getJSONArray("competitors");
    sides.getJSONObject(0).put("score", "85");
    sides.getJSONObject(1).put("score", "89");
    Match third = data.feed.parse(League.NBA, root.toString().getBytes("UTF-8")).get(0);
    check(third.live() && third.status(true).equals("End of Q3"), "NBA quarter break");
    type.put("name", "STATUS_IN_PROGRESS");
    status.put("period", 4).put("displayClock", "0:02");
    sides.getJSONObject(0).put("score", "110");
    sides.getJSONObject(1).put("score", "110");
    Match fourth = data.feed.parse(League.NBA, root.toString().getBytes("UTF-8")).get(0);
    check(fourth.key.equals(third.key) && fourth.status(true).equals("Q4  0:02"), "NBA Q4 clock");
    check(
        fourth.score().equals("110 – 110") && third.score().equals("85 – 89"),
        "NBA score snapshots");
    status.put("period", 5).put("displayClock", "4:10");
    sides.getJSONObject(1).put("score", "113");
    Match extra = data.feed.parse(League.NBA, root.toString().getBytes("UTF-8")).get(0);
    check(
        extra.status(false).equals("加时 1  4:10") && extra.status(true).equals("OT1  4:10"),
        "NBA overtime");
    check(
        extra.score().equals("110 – 113")
            && Refresh.next(Collections.singletonList(extra), now) == 15000,
        "NBA live scoring interval");
  }

  private void parser() throws Exception {
    nbaTransitions();
    check(data.boards.games().size() == 17, "merged fixture count");
    Match m = d.hero();
    check(
        m.live() && m.home.zh.equals("拜仁慕尼黑") && m.away.en.equals("Werder Bremen"),
        "league + bilingual mapping");
    check(m.score().equals("1 – 0") && m.clock.equals("41′"), "score and clock");
    check(m.home.stats.get("possessionPct").equals("73.2%"), "possession");
    check(Refresh.next(data.boards.games(), now) == 15000, "live interval");
    check(Refresh.backoff(1) == 15000 && Refresh.backoff(100) == 300000, "bounded retries");
    check(changed(0, "pre", "STATUS_SCHEDULED").home.score == -1, "no fake 0-0 before kickoff");
    check(changed(0, "pre", "STATUS_POSTPONED").status(false).equals("延期"), "postponement");
    check(changed(0, "in", "STATUS_HALFTIME").status(true).equals("Halftime"), "halftime");
    check(changed(1, "post", "STATUS_FINAL_AET").status(true).equals("AET"), "extra time");
    Match.Detail football = data.boards.details(m);
    check(
        football.sides[0].starters.size() == 11 && football.sides[1].starters.size() == 11,
        "22 starters");
    check(football.sides[0].formation.equals("4-2-3-1"), "formation");
    check(football.events.size() >= 5, "shot events merged");
    int goals = 0;
    for (Match.Moment event : football.events)
      if (event.kind.equals("Goal") && event.en.equals("Luis Díaz")) goals++;
    check(goals == 1, "goal present exactly once");
    Match nba = data.boards.match("nba:401910132");
    Match.Detail stats = data.boards.details(nba);
    check(nba.home.abbr.equals("DEN") && nba.away.abbr.equals("ATL"), "NBA home/away mapping");
    check(nba.home.periods.size() == 4 && stats.lead.size() > 80, "periods and scoring plays");
    check(
        stats.sides[0].shots.size() == 90 && stats.sides[1].shots.size() == 98,
        "field goal attempts");
    for (Match.Side s : stats.sides) {
      int made = 0;
      for (Match.Shot p : s.shots) if (p.made) made++;
      check(made == 43, "made field goals match play-by-play");
    }
    check(stats.sides[0].players.get(0).stats[0].equals("33"), "leader by statistic key");
    int[] last = stats.lead.get(stats.lead.size() - 1);
    check(last[1] == nba.home.score - nba.away.score, "lead matches result");
    Match pre = data.boards.match("nba:401910133");
    check(
        !pre.scored() && data.boards.details(pre).sides[0].recent.get(0)[2].equals("111–117"),
        "team-first form");
    check(!data.boards.details(pre).sides[1].players.isEmpty(), "season leader");
    check(Dates.eventDate(now, 0).equals("20261218"), "competition local date");
    check(Dates.parse("2026-12-19T04:12+08:00") == now, "offset conversion");
    try {
      data.feed.parse(League.NBA, TestData.bytes("ger.1"));
      throw new AssertionError("mixed competitions");
    } catch (IOException expected) {
      assertions++;
    }
    try {
      new SummaryParser(data.names).parse(nba, TestData.bytes("detail-401884700"));
      throw new AssertionError("mixed details");
    } catch (IOException expected) {
      assertions++;
    }
  }

  private void remote() throws Exception {
    render();
    check(canvas.requested.contains(d.hero().background), "featured venue requested");
    check(canvas.requested.size() <= 16, "first frame bounded");
    Set<String> urls = new HashSet<>();
    for (Match m : data.boards.games()) {
      Match.Detail info = data.boards.details(m);
      if (info == null) continue;
      for (Match.Side side : info.sides)
        for (Match.Player p : side.players) if (!p.photo.isEmpty()) urls.add(p.photo);
    }
    check(Collections.disjoint(canvas.requested, urls), "no headshots on launch");
    press(OK, RIGHT);
    render();
    check(d.tab == 1 && Collections.disjoint(canvas.requested, urls), "lineup loads no portraits");
    press(RIGHT);
    render();
    check(d.tab == 2, "players tab");
    canvas.requested.retainAll(urls);
    check(canvas.requested.size() == 2, "two visible portraits only");
    press(DOWN);
    check(d.extra == 1, "next pair");
    press(BACK, DOWN, RIGHT);
    String selected = d.current().key;
    data.boards.replace(
        League.BUNDESLIGA,
        Collections.singletonList(changed(2, "post", "STATUS_FINAL")),
        now + 1000);
    d.reconcile(now + 1000);
    check(d.current().key.equals(selected), "reorder keeps selection");
    press(OK);
    check(d.page == DETAIL && d.current().key.equals(selected), "open focused game");
    press(BACK);
    check(d.current().key.equals(selected), "return to focused match");
    press(UP, UP, RIGHT, OK);
    for (int i = 0; i <= League.BUNDESLIGA.position(); i++) press(DOWN);
    press(RIGHT, OK);
    check(d.page == DETAIL && d.current().league == League.BUNDESLIGA, "schedule filter");
    press(UP, RIGHT, RIGHT, OK, BACK);
    check(d.favorites.size() == 1, "star from details");
    press(LEFT);
    for (int i = 0; i <= League.BUNDESLIGA.position() + 1; i++) press(UP);
    press(RIGHT, RIGHT, RIGHT, OK);
    check(d.page == FOLLOWING && d.list().size() == 1, "following");
    press(OK, UP, RIGHT, RIGHT, OK, BACK);
    check(d.list().isEmpty(), "unfollow last item");
    press(OK, OK, RIGHT, UP, LEFT, LEFT, OK, BACK);
    press(MENU, RIGHT, OK, BACK, UP, LEFT, LEFT, OK, RIGHT, OK, BACK);
    check(d.mode == 1 && d.english && d.defaultTab == 1, "independent settings");
    press(OK);
    check(d.page == DETAIL && d.tab == 1, "default detail tab");
    press(BACK, UP, UP, LEFT, LEFT, OK, RIGHT, OK, BACK);
    check(d.auto(), "director enabled");
    String first = d.hero().key;
    d.tick(now + 16000);
    check(!d.hero().key.equals(first), "timed rotation");
    d.input(PAUSE, now + 17000);
    String stopped = d.hero().key;
    d.tick(now + 120000);
    check(d.hero().key.equals(stopped), "pause persists");
    press(MENU, DOWN, DOWN, DOWN, OK);
    check(d.clearImages, "cache control");
    press(BACK);
    check(!d.input(BACK, now), "root back exits");
    d.boards.fail(League.NBA);
    check(d.boards.stale(d.boards.match("nba:401910133"), now), "failure marked stale");
    check(d.boards.games().size() == 17, "preserve last good data");
    check(d.boards.match("ger.1:401884700").home.score == 2, "other leagues unaffected");
  }

  private void cache() throws Exception {
    check(
        Web.allowed("https://a.espncdn.com/i/teamlogos/soccer/500/132.png", true),
        "media allowlist");
    check(
        !Web.allowed("http://a.espncdn.com/file", true)
            && !Web.allowed("https://unlisted.invalid/image", true),
        "HTTPS and host check");
    check(Web.ttl("private, max-age=90") == 0 && Web.ttl("max-age=812") == 812, "cache directives");
    try {
      Web.read(new ByteArrayInputStream(new byte[12]), 10);
      throw new AssertionError("unbounded input");
    } catch (IOException expected) {
      assertions++;
    }
    Path dir = Files.createTempDirectory("sd-cache-");
    Disk disk = new Disk(dir.toFile(), 130);
    try {
      disk.put("one", new byte[80], now, 60);
      check(disk.get("one", now).data.length == 80, "disk roundtrip");
      disk.put("two", new byte[80], now, 60);
      check(dir.toFile().list().length == 1, "disk budget");
      disk.clear();
      check(dir.toFile().list().length == 0, "cache purge");
      disk.put("expires", new byte[5], now, 1);
      check(disk.get("expires", now + 1001) == null, "expiry");
    } finally {
      disk.clear();
      Files.delete(dir);
    }
  }

  private void checkAfterUpdates(BlockingQueue<Runnable> ui, BooleanSupplier ready, String message)
      throws InterruptedException {
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
    while (!ready.getAsBoolean()) {
      long remaining = deadline - System.nanoTime();
      if (remaining <= 0) break;
      Runnable update = ui.poll(remaining, TimeUnit.NANOSECONDS);
      if (update == null) break;
      update.run();
    }
    check(ready.getAsBoolean(), message);
  }

  private void lifecycle() throws Exception {
    BlockingQueue<Runnable> ui = new LinkedBlockingQueue<>();
    Deck state = new Deck(new Boards());
    Match one = changed(1, "in", "STATUS_FIRST_HALF"), two = changed(2, "in", "STATUS_FIRST_HALF");
    Feed controlled =
        new Feed() {
          int calls;

          @Override
          public List<Match> board(League l, String day) {
            return l == League.BUNDESLIGA
                ? Collections.singletonList(++calls == 1 ? one : two)
                : Collections.emptyList();
          }

          @Override
          public Rankings rankings(League league, Rankings.Metric metric) {
            throw new AssertionError("No rankings on the live screen");
          }

          @Override
          public Match.Detail detail(Match game) {
            return data.boards.details(game);
          }
        };
    LiveEngine engine = new LiveEngine(controlled, state, ui::add, () -> {});
    try {
      engine.resume();
      checkAfterUpdates(
          ui,
          () -> !state.boards.pending() && state.hero() != null && state.hero().home.score == 1,
          "initial poll");
      state.input(OK, System.currentTimeMillis());
      engine.checkDetail(System.currentTimeMillis());
      checkAfterUpdates(
          ui, () -> state.boards.details(state.current()) != null, "detail arrives independently");
      // The live board and match detail refresh on separate executors. Either can finish first.
      engine.tick(System.currentTimeMillis() + 16000);
      checkAfterUpdates(
          ui,
          () -> state.current().key.equals(one.key) && state.current().home.score == 2,
          "selected game score auto-updates");
      engine.retry();
      engine.stop();
      Runnable stale = ui.poll(200, TimeUnit.MILLISECONDS);
      if (stale != null) stale.run();
      check(state.current().home.score == 2, "late callback ignored after stop");
    } finally {
      engine.stop();
    }
  }

  private void television() throws Exception {
    TestData sample = new TestData();
    Deck ui = sample.deck;
    Match playing = ui.hero();
    Match expected = ui.others().get(1);
    check(playing.live() && expected.nba(), "Q9L sample pairs football with the first NBA fixture");
    for (Deck.Key k : new Deck.Key[] {DOWN, RIGHT, OK}) check(ui.input(k, now), "TCL remote " + k);
    check(
        ui.page == DETAIL && ui.current().key.equals(expected.key),
        "D-pad opens the selected game");
    check(
        ui.input(BACK, now) && ui.inRail() && ui.current().key.equals(expected.key),
        "TCL Back restores rail selection");
    check(ui.input(UP, now) && ui.hero().key.equals(playing.key), "return to featured game");
    check(Refresh.nextPaint(ui, now) == now + 45001, "live expiry precedes the minute clock");
    check(Refresh.nextPaint(ui, now + 45001) == now + 60000, "expired boards wait for the clock");
    ui.message("test", now);
    check(Refresh.nextPaint(ui, now) == now + 1700, "toast expiration is independent of polling");
    check(ui.input(OK, now), "open current live game");
    ui.boards.put(new Match.Detail(playing.key, now - 54000));
    check(Refresh.nextPaint(ui, now + 1800) == now + 6001, "old detail gets a separate expiry");
    Deck idle = new Deck(new Boards());
    int redraws = 0;
    long deadline = Refresh.nextPaint(idle, now);
    for (int i = 1; i <= 60; i++) {
      long tick = now + i * 1000;
      if (tick >= deadline) {
        redraws++;
        deadline = Refresh.nextPaint(idle, tick);
      }
    }
    check(redraws == 1, "one minute clock tick in 60 idle seconds");

    Boards batches = new Boards();
    List<Match> cachedFootball = sample.feed.parse(League.BUNDESLIGA, TestData.bytes("ger.1"));
    List<Match> cachedNba = sample.feed.parse(League.NBA, TestData.bytes("nba"));
    List<Feed.Saved> saved =
        Arrays.asList(
            new Feed.Saved(League.BUNDESLIGA, cachedFootball, now - 30000),
            new Feed.Saved(League.NBA, cachedNba, now - 30000));
    check(
        batches.restore(saved)
            && batches.games().size() == cachedFootball.size() + cachedNba.size(),
        "publish both competition caches together");
    check(
        batches.stale(playing, now) && batches.lastSuccess == 0,
        "a fresh cache still waits for live confirmation");
    batches.replace(
        League.BUNDESLIGA, Collections.singletonList(changed(3, "in", "STATUS_FIRST_HALF")), now);
    check(
        !batches.restore(saved)
            && batches.match(playing.key).home.score == 3
            && !batches.stale(playing, now),
        "new score wins against late storage");
    Boards noGames = new Boards();
    noGames.replace(League.NBA, Collections.emptyList(), now);
    check(
        noGames.restore(saved) && noGames.games().size() == cachedFootball.size(),
        "an empty network slate remains empty after disk restore");

    Path path = Files.createTempDirectory("sd-restore-");
    Disk disk = new Disk(path.toFile(), 1000000);
    try {
      long at = System.currentTimeMillis();
      disk.put("nba", TestData.bytes("nba"), at, 60);
      disk.put("ger.1", new byte[] {123}, at, 60);
      List<Feed.Saved> loaded = new EspnFeed(sample.names, disk).restore();
      check(
          loaded.size() == 1 && loaded.get(0).league == League.NBA,
          "malformed football cache leaves NBA intact");
    } finally {
      disk.clear();
      Files.delete(path);
    }

    TimeZone zone = TimeZone.getDefault();
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
      check(Dates.format(now, "HH:mm").equals("20:12"), "UTC display");
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
      check(
          Dates.format(now, "HH:mm").equals("04:12"),
          "cached formatter follows TV time zone changes");
      check(Dates.eventDate(now, 0).equals("20261218"), "local time does not leak into NBA dates");
    } finally {
      TimeZone.setDefault(zone);
    }
    check(
        Dates.parse("2026-02-30T05:30Z") == 0 && Dates.parse("2026-12-18T20:12Z") == now,
        "parser recovers after invalid date");
  }

  private void seasonChanges() throws Exception {
    TestData t = new TestData();
    Match m = t.deck.hero();
    Match prior = t.feed.parse(League.BUNDESLIGA, TestData.bytes("result-401884701")).get(0);
    Match.Detail added =
        new SummaryParser(t.names).parse(prior, TestData.bytes("formation-401884701"));
    int[][] home = Formation.positions(added.sides[0]);
    check(
        home != null
            && home.length == 5
            && home[1].length == 3
            && home[2].length == 1
            && home[3].length == 4
            && home[4].length == 2,
        "3-1-4-2 from provider roles");
    check(
        added.sides[0].starters.get(home[2][0]).en.equals("Santiago Castaneda"),
        "single screening player from the original roster");
    List<String> times = new ArrayList<>();
    for (Match.Moment e : added.events) times.add(e.time);
    check(
        times.equals(
            Arrays.asList(
                "90+2′", "90+1′", "81′", "51′", "49′", "45+5′", "45+2′", "45+2′", "45+1′", "43′")),
        "added minutes sorted within their halves, latest first: " + times);
    Match.Detail late = new SummaryParser(t.names).parse(m, TestData.bytes("formation-401884700"));
    Match.Side visitors = late.sides[1];
    int[][] shape = Formation.positions(visitors);
    check(
        shape != null && shape.length == 5 && shape[2].length == 5, "3-5-1-1 displayed on the TCL");
    check(
        visitors.starters.get(shape[3][0]).en.equals("Justin Njinmah"),
        "supporting forward from live roles");
    check(
        visitors.starters.get(shape[4][0]).en.equals("Niclas Füllkrug"),
        "centre forward from live roles");
    for (Match.Side side : late.sides) {
      check(Formation.positions(side) != null, "both teams have complete tactics");
      for (Match.Player p : side.players)
        check(!p.en.trim().isEmpty() && !p.shortEn.isEmpty(), "preserve English name for " + p.en);
    }
    t.boards.put(late);
    t.deck.input(OK, now);
    t.deck.input(RIGHT, now);
    for (boolean en : new boolean[] {true, false}) {
      t.deck.english = en;
      new DeckPainter(canvas, t.deck, now).draw();
      check(t.deck.tab == 1, "revised pitch renders in both languages");
    }
    Collections.reverse(visitors.starters);
    int[][] shuffled = Formation.positions(visitors);
    check(
        shuffled != null && visitors.starters.get(shuffled[4][0]).en.equals("Niclas Füllkrug"),
        "provider ordering does not move the striker");
    visitors.starters.set(0, visitors.starters.get(1));
    check(Formation.positions(visitors) == null, "ambiguous roles use the roster fallback");
    visitors.starters.remove(0);
    check(Formation.positions(visitors) == null, "no invented eleventh player");

    JSONObject slate = new JSONObject(new String(TestData.bytes("nba"), "UTF-8"));
    JSONObject game = EspnFeed.first(EspnFeed.first(slate, "events"), "competitions");
    for (JSONObject item : EspnFeed.list(game, "competitors")) {
      JSONObject team = item.getJSONObject("team");
      team.put("shortDisplayName", "25".equals(team.optString("id")) ? "Thunder" : "Hornets");
    }
    Match next = t.feed.parse(League.NBA, slate.toString().getBytes("UTF-8")).get(0);
    check(
        next.away.en.equals("Oklahoma City Thunder") && next.away.shortEn.equals("Thunder"),
        "short labels retain the full name");
    check(next.home.shortEn.equals("Hornets"), "source short label available");
    check(
        t.boards.match("nba:401910132").home.shortEn.equals("Denver Nuggets"),
        "missing short label keeps provider spelling");
  }

  private void layout() throws Exception {
    TestData fixture = new TestData();
    Deck model = fixture.deck;
    for (int theme : new int[] {1, 2})
      for (boolean english : new boolean[] {false, true}) {
        model.appearance = theme;
        model.english = english;
        for (String id : new String[] {"401884700", "401910132", "401910133"}) {
          fixture.choose(id);
          for (int mode = 0; mode < 3; mode++) {
            model.mode = mode;
            new DeckPainter(canvas, model, now).draw();
            assertions++;
          }
          model.mode = 0;
          model.input(OK, now);
          for (int tab = 0; tab < Deck.DETAIL_TABS; tab++) {
            new DeckPainter(canvas, model, now).draw();
            model.input(RIGHT, now);
            assertions++;
          }
          model.input(BACK, now);
        }
        model.input(MENU, now);
        new DeckPainter(canvas, model, now).draw();
        model.input(BACK, now);
        assertions++;
      }
    new DeckPainter(canvas, new Deck(new Boards()), now).draw();
    assertions++;
  }

  public static void main(String[] args) throws Exception {
    Scenarios t = new Scenarios();
    t.parser();
    t.remote();
    t.cache();
    t.lifecycle();
    t.television();
    t.seasonChanges();
    t.layout();
    t.assertions += new NavigationScenarios().run();
    t.assertions += new HomeScenarios().run(t.canvas);
    t.assertions += new AtlasScenarios().run(t.canvas);
    t.assertions += new NoteScenarios().run(t.canvas);
    t.assertions += new LogoScenarios().run();
    t.assertions += new DirectoryRouteScenarios().run();
    t.assertions += new VideoScenarios().run(t.canvas);
    t.assertions += new BrowseScenarios(t.canvas).run();
    t.assertions += new StudioScenarios(t.canvas).run();
    t.assertions += new CenterScenarios(new TestData()).run();
    System.out.println("PASS: " + t.assertions + " scenarios, assertions and remote transitions");
  }
}
