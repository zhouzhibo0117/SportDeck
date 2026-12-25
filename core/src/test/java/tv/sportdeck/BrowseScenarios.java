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
      historyHeader();
      rankingRefresh();
      tables();
      remote();
      statistics();
      network();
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
    b.enter(League.PREMIER, n, false);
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
    b.enter(League.CHAMPIONS, n, false);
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
    d.input(RIGHT, n);
    check(!d.menu.active() && b.more, "single table uses the right key for columns");
    b.enter(League.NBA, n, false);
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

  private void historyHeader() throws Exception {
    TestData sample = new TestData();
    Deck deck = sample.deck;
    deck.page = HISTORY;
    Browse view = deck.browse;
    view.enter(League.PREMIER, now, true);
    deck.navigation = false;
    view.focus = Browse.Focus.OPTIONS;
    deck.input(OK, now);
    check(deck.menu.active(), "empty current week offers the date picker");
    deck.input(BACK, now);
    view.failed = 1;
    deck.input(OK, now);
    check(view.retry && !deck.menu.active(), "a failed week keeps its retry action");
    view.enter(League.PREMIER, now, true);
    for (int weeks : new int[] {0, 1, 126}) {
      view.changeWeek(weeks - view.weeksAgo, now);
      if (weeks == 0)
        view.publish(sample.feed.parse(League.PREMIER, TestData.bytes("results-eng")), now);
      for (Browse.Focus focus : Browse.Focus.values())
        for (boolean english : new boolean[] {false, true}) {
          deck.english = english;
          deck.appearance = english ? 1 : 2;
          view.focus = focus;
          new DeckPainter(canvas, deck, now).draw();
          canvas.textBounds.check(171, 242);
          count++;
        }
    }
  }

  private void dates() throws Exception {
    HistoryWeek week = new HistoryWeek(now, 0), prev = new HistoryWeek(now, 1);
    check(week.start == prev.end, "no calendar gap");
    check(
        week.days.size() == 7 && week.days.contains("20261212") && week.days.contains("20261218"),
        "provider date translation");
    check(
        week.label(false).equals("2026年12月13日 – 19日") && week.label(true).equals("Dec 13–19, 2026"),
        "dates follow TV");
    int finals = 0;
    for (Match m : data.feed.parse(League.PREMIER, TestData.bytes("results-eng")))
      if (week.contains(m)) finals++;
    check(finals == 6, "after-midnight kickoff retained");
    check(!week.contains(d.hero()), "live event excluded from results");
    Browse cup = new Browse();
    cup.enter(League.WORLD, now, true);
    cup.suggestWeek(data.boards.games(), now);
    check(
        cup.weeksAgo > 10 && cup.week.contains(data.boards.match("fifa.world:760517")),
        "off-season cup opens on the last known result");
    cup.changeWeek(1, now);
    long picked = cup.week.start;
    cup.league = League.NBA;
    cup.suggestWeek(data.boards.games(), now);
    check(cup.week.start == picked, "explicit date survives league change");
    for (Match m : data.feed.parse(League.NBA, TestData.bytes("results-nba")))
      check(week.contains(m) && Dates.shortDate(m.start, true).equals("Dec 16"), "NBA local day");
    TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
    HistoryWeek dst = new HistoryWeek(Dates.parse("2026-03-10T17:30Z"), 0);
    check(dst.end - dst.start == 167L * 3600000, "week survives DST");
    check(dst.start == new HistoryWeek(Dates.parse("2026-03-10T17:30Z"), 1).end, "DST continuity");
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
      b.enter(r.league, now, false);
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
            canvas.labels.contains(r.season) && canvas.labels.contains("1 / " + r.pages.size()),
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
    press(UP, RIGHT, RIGHT, OK);
    check(d.page == HISTORY && b.league == League.BUNDESLIGA, "results from the hero league");
    press(RIGHT, LEFT);
    check(b.weeksAgo == 1, "previous week");
    press(PREV);
    check(b.weeksAgo == 5, "four-week jump");
    press(NEXT, RIGHT, RIGHT);
    check(b.weeksAgo == 0, "future disabled");
    press(BACK, UP, UP, UP);
    check(b.league == League.PREMIER, "choose league");
    b.publish(data.feed.parse(League.PREMIER, TestData.bytes("results-eng")), now);
    press(RIGHT, DOWN, NEXT);
    check(b.index() == 6, "page of six results");
    String id = d.current().key;
    press(OK);
    check(d.archived() && d.current().key.equals(id), "archived game opens");
    d.reconcile(now);
    check(d.current().key.equals(id) && d.boards.match(id) == null, "held outside live slate");
    press(BACK);
    check(
        d.page == HISTORY && b.index() == 6 && d.current().key.equals(id),
        "results back restores focus");
    press(BACK, UP, RIGHT, OK);
    check(d.page == RANKINGS && b.league == League.PREMIER, "league follows across sections");
    press(UP, RIGHT, RIGHT);
    check(b.league == League.NBA && b.shortcut == Browse.DRAW, "bracket next to standings");
    press(OK);
    check(d.studio.screen.view == Studio.View.BRACKET, "open the playoff tree from Rankings");
    press(BACK, RIGHT);
    check(b.league == League.NBA && b.metric() == PTS, "basketball categories");
    press(RIGHT, RIGHT, RIGHT, RIGHT);
    check(b.metric() == BLK, "blocks reachable");
    press(RIGHT);
    check(b.metric() == TABLE, "wrap to conference ranks");
    b.ranking = parse(League.NBA, TABLE, "standings-nba");
    press(DOWN, DOWN, DOWN);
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
          public List<Match> board(League l, String key) throws IOException {
            requests.incrementAndGet();
            if (key.equals("20261218") && partial.get()) throw new IOException("offline");
            return games;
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
      d.page = HISTORY;
      b.enter(League.PREMIER, now, true);
      engine.check(now);
      check(b.pending == b.week.days.size(), "requests for visible week only");
      d.studio.root();
      check(d.studio.screen.game == null, "Center opens while the archive is loading");
      while (b.pending > 0) ui.poll(4, TimeUnit.SECONDS).run();
      check(b.failed == 1 && b.results.size() == 6, "partial failure with deduplication");
      check(
          d.studio.screen.game == d.current() && d.current() != null,
          "Center updates on archive delivery");
      press(BACK);
      check(b.results.get(0).start > b.results.get(5).start, "newest first");
      check(d.boards.games().size() == 17, "archived records never enter live list");
      int before = requests.get();
      engine.check(now);
      check(requests.get() == before && b.pending == 0, "no duplicate query");
      partial.set(false);
      press(OK);
      engine.check(now);
      while (b.pending > 0) ui.poll(4, TimeUnit.SECONDS).run();
      check(b.failed == 0 && b.results.size() == 6, "retry after partial data");
      long later = Dates.parse("2026-12-19T06:00Z");
      engine.check(later);
      check(
          b.week.days.get(0).equals("20261219") && b.week.start == new HistoryWeek(now, 0).start,
          "provider midnight adds a date without moving the viewer week");
      while (b.pending > 0) ui.poll(4, TimeUnit.SECONDS).run();
      d.page = RANKINGS;
      b.enter(League.NBA, now, false);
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
