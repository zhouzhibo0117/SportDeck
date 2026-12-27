package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;
import static tv.sportdeck.Rankings.Metric.*;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.json.*;

final class BrowseScenarios {
  private final TestData data;
  private final Deck d;
  private final Browse b;
  private final long now;
  private final DesktopSurface canvas;
  private final RankingParser parser;
  private int count;

  BrowseScenarios(DesktopSurface canvas) throws Exception {
    this.canvas = canvas;
    data = new TestData();
    d = data.deck;
    b = d.browse;
    now = data.now;
    parser = new RankingParser(data.names);
  }

  int run() throws Exception {
    TimeZone saved = TimeZone.getDefault();
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
      dates();
      count += new CalendarScenarios().run(canvas);
      rankingRefresh();
      tables();
      remote();
      statistics();
      network();
      count += new RankingSeasonScenarios().run();
      count += new DiscoverScenarios().run(canvas);
      count += DataScenarios.run();
      count += new ArchiveSearchScenarios().run(canvas);
      count += new StatScopeScenarios(canvas).run();
      return count;
    } finally {
      TimeZone.setDefault(saved);
    }
  }

  private void check(boolean value, String reason) {
    if (!value) throw new AssertionError(reason);
    count++;
  }

  private void press(Deck.Key... keys) {
    for (Deck.Key key : keys) check(d.input(key, now), "exit on " + key);
  }

  private void render() {
    canvas.requested.clear();
    canvas.labels.clear();
    new DeckPainter(canvas, d, now).draw();
  }

  private void rankingRefresh() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    d.english = true;
    long n = t.now;
    d.page = Deck.Page.RANKINGS;
    d.navigation = false;
    Browse b = d.browse;
    b.enter(League.PREMIER);
    b.focus = Browse.Focus.RESULTS;
    b.large = true;
    b.metricIndex = 1;
    Rankings goals =
        new RankingParser(t.names)
            .parse(League.PREMIER, Rankings.Metric.GOALS, TestData.bytes("leaders-eng"));
    b.replaceRanking(d, goals, n);
    b.failed = 1;
    canvas.labels.clear();
    new DeckPainter(canvas, d, n).draw();
    check(
        !canvas.labels.contains("→ Columns") && !canvas.labels.contains("OK to retry"),
        "rankings hints match available keys");
    d.pick = 2;
    Rankings.Row chosen = d.rankingRows().get(2);
    List<Rankings.Row> rows = new ArrayList<>(d.rankingRows());
    Collections.swap(rows, 2, 1);
    b.replaceRanking(
        d,
        new Rankings(
            b.league,
            goals.metric,
            goals.season,
            Collections.singletonList(new Rankings.Page("", rows))),
        n + 1);
    check(d.pick == 1 && d.rankingRows().get(1) == chosen, "reordered player remains selected");
    b.replaceRanking(
        d,
        new Rankings(
            b.league,
            goals.metric,
            goals.season,
            Collections.singletonList(new Rankings.Page("", rows.subList(0, 1)))),
        n + 2);
    check(d.pick == -1 && !d.pickTeam, "removed player exits row selection");
    b.enter(League.CHAMPIONS);
    b.focus = Browse.Focus.RESULTS;
    b.large = true;
    b.replaceRanking(
        d,
        new Rankings(
            b.league,
            Rankings.Metric.TABLE,
            goals.season,
            Collections.singletonList(new Rankings.Page("League Phase", rows))),
        n);
    check(!b.hasGroups(), "a single named table does not have groups");
    boolean priorColumns = b.more;
    d.input(RIGHT, n);
    check(
        !d.menu.active() && b.more != priorColumns, "single table uses the right key for columns");
    b.enter(League.NBA);
    b.focus = Browse.Focus.RESULTS;
    b.large = true;
    Rankings divisions =
        new RankingParser(t.names)
            .parse(League.NBA, Rankings.Metric.TABLE, TestData.bytes("standings-nba"));
    b.replaceRanking(d, divisions, n);
    d.input(RIGHT, n);
    check(d.menu.items.size() == 2, "group switch menu open");
    b.replaceRanking(
        d,
        new Rankings(League.NBA, divisions.metric, divisions.season, Collections.emptyList()),
        n + 1);
    d.menu.choose(1);
    check(
        b.focus == Browse.Focus.OPTIONS && !d.menu.active(),
        "empty refreshed table closes stale group picker safely");
  }

  private void dates() throws Exception {
    GamePeriod week = GamePeriod.week(now);
    check(week.start == week.next(-1).end && week.end == week.next(1).start, "no calendar gap");
    check(
        week.label(false).equals("2026年12月14日 – 12月20日")
            && week.label(true).equals("Dec 14 – Dec 20, 2026"),
        "dates follow TV");
    List<Match> games = data.feed.parse(League.PREMIER, TestData.bytes("results-eng"));
    Explorer.Data matches =
        Explorer.calendar(
            League.PREMIER,
            week,
            (query, result) -> {
              check(query.equals("202612"), "bounded provider month query");
              return games;
            });
    check(
        matches.games.size() == 2 && matches.games.get(0).start >= week.start,
        "after-midnight kickoff retained");
    check(week.contains(d.hero().start), "live event appears in Games");
    GamePeriod cross = GamePeriod.week(Dates.parse("2027-01-01T08:00Z"));
    List<String> queries = new ArrayList<>();
    Explorer.calendar(
        League.PREMIER,
        cross,
        (query, result) -> {
          queries.add(query);
          return games;
        });
    check(
        queries.size() == 2 && queries.containsAll(Arrays.asList("202612", "202701")),
        "two months across the year");
    for (Match m : data.feed.parse(League.NBA, TestData.bytes("results-nba")))
      check(
          week.contains(m.start) && Dates.shortDate(m.start, true).equals("Dec 16"),
          "NBA local day");
    TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
    GamePeriod dst = GamePeriod.week(Dates.parse("2026-03-08T17:30Z"));
    check(
        dst.end - dst.start == 167L * 3600000 && dst.start == dst.next(-1).end,
        "short week continuity");
    dst = GamePeriod.week(Dates.parse("2026-11-01T18:00Z"));
    check(
        dst.end - dst.start == 169L * 3600000 && dst.end == dst.next(1).start,
        "long week continuity");
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
  }

  private Rankings parse(League l, Rankings.Metric m, String source) throws Exception {
    return parser.parse(l, m, TestData.bytes(source));
  }

  private void tables() throws Exception {
    Rankings pl = parse(League.PREMIER, TABLE, "standings-eng");
    check(pl.season.equals("2026-27") && pl.pages.size() == 3, "season and pages");
    Rankings.Row first = pl.pages.get(0).rows.get(0);
    check(
        first.rank == 1 && first.team.zh.equals("阿森纳") && first.cells[7].equals("34"),
        "football rank and points");
    Rankings nba = parse(League.NBA, TABLE, "standings-nba");
    check(nba.pages.size() == 4 && nba.pages.get(1).rows.size() == 7, "conference boundaries");
    check(
        nba.pages.get(0).rows.get(0).team.en.equals("Boston Celtics"),
        "conference seed beats provider order");
    check(
        nba.pages.get(2).title(false).equals("西部") && nba.pages.get(2).rows.get(0).rank == 1,
        "west restarts rank");
    Rankings cup = parse(League.WORLD, TABLE, "standings-world");
    check(cup.pages.size() == 12 && cup.pages.get(11).title(false).equals("L 组"), "group L");
    Rankings goals = parse(League.PREMIER, GOALS, "leaders-eng");
    check(
        goals.pages.size() == 7 && goals.pages.get(0).rows.get(0).player.equals("Erling Haaland"),
        "scoring list");
    check(
        goals.pages.get(0).rows.get(2).rank == goals.pages.get(0).rows.get(3).rank, "tied players");
    Rankings assists = parse(League.PREMIER, ASSISTS, "leaders-eng");
    check(assists.pages.get(0).rows.get(0).cells[1].equals("6"), "assists field");
    Rankings players = parse(League.NBA, PTS, "leaders-nba");
    first = players.pages.get(0).rows.get(0);
    check(
        first.cells[1].equals("36.1")
            && first.cells[0].equals("22")
            && first.team.zh.contains("湖人"),
        "points, games and team ID");
    check(first.cells[2].equals("6.6") && first.cells[3].equals("7.7"), "column map");
    check(first.team.logo.endsWith("lal.png"), "team ID logo");
    check(first.team.abbr.equals("LAL"), "compact fallback before the team logo loads");
    try {
      parse(League.NBA, TABLE, "leaders-nba");
      throw new AssertionError("bad table");
    } catch (IOException rejected) {
      count++;
    }
    try {
      parse(League.BUNDESLIGA, ASSISTS, "leaders-eng");
      throw new AssertionError("wrong league");
    } catch (IOException rejected) {
      count++;
    }
    d.page = RANKINGS;
    for (Rankings r : Arrays.asList(pl, nba, cup, goals, assists, players)) {
      b.enter(r.league);
      b.metricIndex = Rankings.Metric.forLeague(r.league).indexOf(r.metric);
      b.ranking = r;
      for (boolean en : new boolean[] {false, true}) {
        d.english = en;
        d.appearance = en ? 1 : 2;
        b.page = r.pages.size() - 1;
        render();
        canvas.textBounds.check(166, 335);
        check(canvas.requested.size() <= 16, "visible rows only");
        b.page = 0;
        render();
        check(
            canvas.labels.contains(d.data.label(DataHub.SEASON))
                && d.data.label(DataHub.SEASON).contains(r.season)
                && canvas.labels.contains("1 / " + r.pages.size()),
            "season visible");
        if (r == players && en) {
          check(
              canvas.labels.contains("Los Angeles Lakers")
                  && (canvas.labels.contains("Oklahoma City Thunder")
                      || (canvas.labels.contains("Oklahoma")
                          && canvas.labels.contains("City Thunder"))
                      || (canvas.labels.contains("Oklahoma City")
                          && canvas.labels.contains("Thunder"))),
              "complete team names alongside NBA leaders");
          check(
              canvas.labels.stream().noneMatch(label -> label.contains("…")),
              "no truncated text on NBA points page");
        }
      }
    }
    d.english = false;
    d.appearance = 2;
    press(BACK, BACK);
  }

  private void remote() throws Exception {
    press(UP, DOWN, RIGHT, OK);
    check(d.page == SCHEDULE && d.timeline.period.key.equals("20261207"), "previous week");
    press(PREV, NEXT);
    check(d.timeline.period.key.equals("20261207"), "channel keys change weeks");
    press(BACK, DOWN, DOWN, DOWN, DOWN);
    check(d.timeline.league() == League.PREMIER, "choose league");
    d.timeline.publish(
        League.PREMIER, data.feed.parse(League.PREMIER, TestData.bytes("results-eng")), now);
    press(RIGHT, NEXT);
    check(d.selected(d.list()) == 6, "page of six results");
    String id = d.current().key;
    press(OK);
    check(d.archived() && d.current().key.equals(id), "archived game opens");
    d.reconcile(now);
    check(d.current().key.equals(id) && d.boards.match(id) == null, "held outside live slate");
    press(BACK);
    check(
        d.page == SCHEDULE && d.selected(d.list()) == 6 && d.current().key.equals(id),
        "results back restores focus");
    press(BACK, BACK, RIGHT, RIGHT, OK);
    check(d.page == RANKINGS && b.league == League.PREMIER, "league follows across sections");
    press(LEFT, UP, RIGHT, UP, RIGHT, RIGHT);
    check(b.league == League.NBA && d.data.cursor == DataHub.DRAW, "bracket next to standings");
    press(OK);
    check(d.studio.screen.view == Studio.View.BRACKET, "open the playoff tree from Rankings");
    press(BACK, LEFT, LEFT, DOWN, RIGHT);
    check(b.league == League.NBA && b.metric() == PTS, "basketball categories");
    press(RIGHT, RIGHT, RIGHT, RIGHT);
    check(b.metric() == BLK, "blocks reachable");
    press(RIGHT);
    check(d.data.cursor == DataHub.CONTEXT, "basis reachable beside blocks");
    press(LEFT, LEFT, LEFT, LEFT, LEFT, LEFT);
    check(b.metric() == TABLE, "return to conference ranks");
    b.ranking = parse(League.NBA, TABLE, "standings-nba");
    press(DOWN, NEXT, NEXT);
    check(b.page == 2 && b.ranking.pages.get(b.page).title(false).equals("西部"), "west via remote");
    press(BACK, BACK, BACK);
    check(d.page == RANKINGS && d.navigation, "return to ranking tab");
    press(BACK);
    check(d.page == HOME, "leave rankings");
  }

  private void statistics() throws Exception {
    press(OK, RIGHT, DOWN);
    render();
    check(canvas.labels.contains("Mick Schmetgens"), "full lineup name");
    press(RIGHT);
    render();
    check(canvas.labels.contains("Luis Díaz"), "accent in Chinese UI");
    press(RIGHT, RIGHT);
    render();
    check(
        d.tab == 4 && canvas.labels.contains("技术统计") && canvas.labels.contains("传球成功"),
        "technical page");
    press(DOWN, DOWN);
    render();
    check(
        canvas.labels.contains("Luis Díaz") && canvas.labels.contains("射正"), "football box score");
    check(canvas.requested.size() <= 3, "no portraits in box score");
    press(UP);
    check(d.extra == 1 && !d.tools, "previous stats panel");
    press(BACK);
    data.choose("401910132");
    press(OK, LEFT);
    render();
    check(d.tab == 4 && canvas.labels.contains("罚球命中率"), "one left from overview");
    int pages = d.infoCount(d.current());
    for (int i = 0; i < pages; i++) {
      render();
      check(canvas.requested.size() <= 3, "only game and team badges");
      press(DOWN);
    }
    check(d.extra == 0 && pages > 4, "all team and player sheets reachable");
    press(LEFT, LEFT);
    render();
    check(
        canvas.labels.contains("Nickeil") && canvas.labels.contains("Alexander-Walker")
            || canvas.labels.contains("Nickeil Alexander-Walker"),
        "long English name in full");
    press(RIGHT, RIGHT, UP, LEFT, LEFT, OK, BACK, OK);
    check(d.tab == 4, "default technical page persists in navigation");
    press(BACK);
    data.choose("401910133");
    press(OK);
    render();
    check(
        d.infoCount(d.current()) == 1 && canvas.labels.contains("本场尚未开始"),
        "no invented pregame statistics");
    canvas.labels.clear();
    Painter painter = new DeckPainter(canvas, d, now);
    painter.playerLabel("Jean-Christophe Alexander-Walker", 960, 808, 370, 38, Surface.CENTER);
    check(
        canvas.labels.size() == 2 && canvas.labels.stream().noneMatch(n -> n.contains("…")),
        "long compound name without truncation");
    canvas.labels.clear();
    painter.playerLabel(
        "Verylongsinglesurnamewithoutaspaceseparator", 960, 808, 350, 27, Surface.CENTER);
    check(
        canvas.labels.size() == 2 && canvas.labels.stream().noneMatch(n -> n.contains("…")),
        "unbroken long name can wrap");
    press(BACK);
  }

  private void network() throws Exception {
    BlockingQueue<Runnable> ui = new LinkedBlockingQueue<>();
    AtomicBoolean partial = new AtomicBoolean(true);
    AtomicInteger requests = new AtomicInteger();
    List<Match> games = data.feed.parse(League.PREMIER, TestData.bytes("results-eng"));
    Rankings table = parse(League.NBA, TABLE, "standings-nba");
    Feed controlled =
        new Feed() {
          public List<Match> board(League l, String key) {
            throw new AssertionError("Periods must not replace the live board");
          }

          public Explorer.Data period(League l, GamePeriod period) throws IOException {
            requests.incrementAndGet();
            if (partial.get()) throw new IOException("offline");
            Explorer.Data result = new Explorer.Data();
            result.games.addAll(games);
            result.games.addAll(games);
            result.games.add(d.hero());
            return result;
          }

          public Rankings rankings(League l, Rankings.Metric m) {
            return table;
          }

          public Match.Detail detail(Match m) {
            throw new AssertionError();
          }
        };
    BrowseEngine engine = new BrowseEngine(controlled, d, ui::add, () -> {});
    try {
      d.go(1, now);
      d.timeline.jump(League.PREMIER, "20261213", now);
      engine.check(now);
      check(d.timeline.pending == 1, "one request for selected league");
      ui.poll(4, TimeUnit.SECONDS).run();
      check(d.timeline.failed == 1 && d.list().isEmpty(), "unavailable historical day");
      partial.set(false);
      press(DOWN, OK);
      engine.check(now);
      ui.poll(4, TimeUnit.SECONDS).run();
      check(d.timeline.failed == 0 && d.list().size() == 4, "retry deduplicated one local day");
      check(d.list().get(0).start < d.list().get(3).start, "chronological games");
      check(
          d.boards.games().size() == 17 && d.boards.match(d.current().key) == null,
          "archive stays separate");
      int before = requests.get();
      long published = d.timeline.received;
      check(published > 0, "period publish timestamp");
      engine.check(now);
      check(requests.get() == before && d.timeline.pending == 0, "no duplicate query");
      d.timeline.jump(League.PREMIER, "20261212", now);
      engine.check(now);
      Runnable oldPeriod = ui.poll(4, TimeUnit.SECONDS);
      d.timeline.jump(League.PREMIER, "20261213", now);
      // Test warm-cache age relative to the actual publication, even if the host clock changes.
      engine.check(published + 1000L);
      oldPeriod.run();
      check(
          d.timeline.pending == 0 && d.list().size() == 4 && requests.get() == before + 1,
          "cache hit and late response for previous day");
      d.timeline.jump(League.PREMIER, "20261214", now);
      engine.check(now);
      Runnable afterStop = ui.poll(4, TimeUnit.SECONDS);
      engine.stop();
      afterStop.run();
      check(d.timeline.pending == 0 && d.list().isEmpty(), "ignore late game results after stop");
      d.timeline.leave();
      d.page = RANKINGS;
      d.data.view = DataHub.TABLE;
      b.enter(League.NBA);
      engine.check(now);
      Runnable stale = ui.poll(4, TimeUnit.SECONDS);
      press(RIGHT, RIGHT, RIGHT);
      engine.check(now);
      stale.run();
      check(b.ranking == null && b.pending == 1, "ignore stale table");
      Runnable paused = ui.poll(4, TimeUnit.SECONDS);
      engine.stop();
      paused.run();
      check(b.ranking == null && b.pending == 0, "ignore callback after leaving foreground");
    } finally {
      engine.stop();
    }
  }
}
