package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;

import java.util.*;

/** D-pad paths across Games and Data. All payloads come from fixtures or the local title index. */
final class DataScenarios {
  private final TestData fixtures = new TestData();
  private final DesktopSurface surface = new DesktopSurface();
  private Deck d;
  private int checks;

  private DataScenarios() throws Exception {}

  static int run() throws Exception {
    DataScenarios suite = new DataScenarios();
    suite.timeline();
    suite.seasonRoutes();
    suite.teams();
    suite.groupedTeams();
    suite.domesticLeague();
    suite.qualifiers();
    suite.offline();
    return suite.checks
        + new SquadScenarios(suite.fixtures, suite.surface).run()
        + new ArchiveBetaScenarios(suite.fixtures, suite.surface).run()
        + new AwardScenarios().run(suite.fixtures, suite.surface)
        + new DataBarScenarios(suite.fixtures, suite.surface).run();
  }

  private void check(boolean condition, String reason) {
    if (!condition)
      throw new AssertionError(reason + " on " + d.page + ", focus " + FocusLabels.focusLabel(d));
    checks++;
  }

  private void keys(Deck.Key... keys) {
    for (Deck.Key key : keys) check(d.input(key, fixtures.now), "unexpected exit on " + key);
  }

  private void start(boolean offline) {
    d = new Deck(offline ? new Boards() : fixtures.boards);
    d.catalog = fixtures.names;
    if (offline) {
      for (League l : League.ALL) d.boards.fail(l);
    }
    d.reconcile(fixtures.now);
    if (!offline) d.focusGame(d.boards.match("nba:401910132"));
  }

  private void draw() {
    surface.labels.clear();
    surface.requested.clear();
    new DeckPainter(surface, d, fixtures.now).draw();
    check(surface.balanced(), "unbalanced clips");
    check(surface.focusCount == 1, "expected one visible focus ring, found " + surface.focusCount);
    check(!FocusLabels.focusLabel(d).isEmpty(), "missing spoken focus");
    surface.textBounds.check(167, 247);
  }

  private void focus(String id) {
    List<SpokenControls.Item> items = new SpokenControls(d, fixtures.now).items;
    for (SpokenControls.Item item : items) {
      if (!item.identity.equals(id)) continue;
      check(item.selected, "inactive control " + id);
      check(!item.text.isEmpty() && item.focus != null, "unlabelled or inert " + id);
      check(
          item.x >= 0 && item.y >= 0 && item.x + item.w <= 1920 && item.y + item.h <= 1080,
          "control outside screen " + id);
      return;
    }
    throw new AssertionError("missing control " + id);
  }

  private void data() {
    keys(UP, RIGHT, RIGHT, DOWN);
    check(d.page == RANKINGS && d.data.view == DataHub.HUB && !d.navigation, "Data landing page");
    check(d.browse.league == League.NBA && d.data.cursor == DataHub.SEARCH, "entry context");
    focus("data/nba/" + DataHub.SEARCH);
  }

  private void timeline() {
    start(false);
    keys(UP, DOWN);
    focus("games/time/0");
    draw();
    check(d.current().live(), "opening near live play");
    for (int i = 1; i < d.list().size(); i++)
      check(d.list().get(i - 1).start <= d.list().get(i).start, "kickoff order");
    check(
        d.list().get(0).state == Match.State.FINAL
            && d.list().get(d.list().size() - 1).state == Match.State.PRE,
        "results and fixtures on one screen");
    keys(RIGHT, RIGHT, RIGHT, OK);
    check(d.menu.active() && d.menu.columns == 4, "date year grid");
    keys(OK, OK, OK);
    check(
        d.page == SCHEDULE
            && d.studio.screen == null
            && d.filter == 0
            && "202612".equals(d.timeline.period.key),
        "month within the all-competition list");
    focus("games/time/3");
    keys(RIGHT, OK);
    check(d.studio.wantsKeyboard && d.studio.screen == null, "Games opens search directly");
    d.search("");
    check(!d.studio.wantsKeyboard && d.page == SCHEDULE, "dismiss search without changing page");

    keys(LEFT, LEFT, LEFT, LEFT, OK, DOWN, DOWN);
    check(d.filter == League.PREMIER.position() + 1, "select Premier League");
    keys(BACK, DOWN, RIGHT, OK);
    check(
        d.page == SCHEDULE
            && d.timeline.league() == League.PREMIER
            && d.timeline.period.key.equals("20261207"),
        "selected league carries into the previous week");
    keys(RIGHT, RIGHT, OK, OK, OK, RIGHT, OK);
    check(
        d.studio.screen == null
            && d.timeline.league() == League.PREMIER
            && "20261201".equals(d.timeline.period.key),
        "calendar day inherits the active league");
    focus("games/time/3");
    keys(PREV);
    check(d.timeline.period.key.equals("20261130"), "previous day across months");
    keys(NEXT, BACK, RIGHT, RIGHT, DOWN);
    check(d.page == RANKINGS && d.browse.league == League.PREMIER, "Games carries league to Data");
    keys(BACK, LEFT, LEFT);
    check(
        d.page == SCHEDULE
            && d.navigation
            && d.nav == 0
            && d.timeline.period.key.equals("20261201"),
        "same date after leaving Games");
  }

  private void seasonRoutes() {
    start(false);
    data();
    keys(RIGHT, RIGHT, RIGHT, OK);
    check(d.menu.columns == 4 && d.menu.items.get(0).current, "Latest is the default edition");
    keys(NEXT);
    check(d.menu.cursor == 20, "season grid can skip five rows");
    keys(BACK);
    check(d.browse.season == 0 && d.data.cursor == DataHub.SEASON, "cancel preserves the edition");
    keys(OK, DOWN, OK);
    check(
        d.browse.season == 2024 && d.browse.seasonLabel(true).equals("2023/24"),
        "NBA picker uses closing years");
    keys(RIGHT, OK);
    check(
        d.menu.items.get(d.menu.cursor).label.startsWith("2024"),
        "date picker opens on season year");
    keys(BACK);
    focus("data/nba/" + DataHub.CALENDAR);
    check(d.browse.season == 2024, "calendar cancel keeps the season");
    keys(LEFT, LEFT, DOWN);
    check(
        d.data.view == DataHub.TABLE && d.browse.focus == Browse.Focus.OPTIONS,
        "Rankings opens category controls");
    keys(UP, OK);
    check(
        d.menu.items.get(d.menu.cursor).current
            && d.menu.items.get(d.menu.cursor).label.equals("2023/24"),
        "picker reopens on this season");
    keys(BACK);
    check(d.data.cursor == DataHub.SEASON, "cancel returns to the table season selector");
    draw();
    keys(RIGHT, RIGHT, OK);
    bracket(BracketView.TREE);
    keys(BACK);
    focus("data/nba/" + DataHub.DRAW);
    keys(RIGHT, OK);
    SeasonAwards season = d.data.awards;
    check(d.data.view == DataHub.AWARDS && season.year == 2024, "awards follow selected season");
    draw();
    keys(LEFT);
    check(season.year == 2023 && d.browse.season == 2024, "independent awards browser");
    keys(RIGHT, UP, RIGHT, RIGHT, OK);
    check(d.data.view == DataHub.CHAMPIONS, "open champions without a feed request");
    List<DataIndex.Entry> titles = d.data.index.list();
    DataIndex.Entry selected = titles.get(d.data.index.at);
    check(
        "2024".equals(selected.year) && selected.subject.team.id.equals("2"),
        "champions opens on the selected season's team");
    check(
        selected.subject.player == null && selected.subject.league == League.NBA,
        "titles identify teams in this competition");
    int selectedIndex = d.data.index.at;
    draw();
    check(
        selected.season().equals("2023/24") && selected.prior.equals("2007/08"),
        "prior championship is scoped to the same franchise");
    check(
        surface.labels.contains(selected.season()) && surface.labels.contains(selected.prior),
        "show both championship seasons");
    for (int i = 1; i < titles.size(); i++)
      if (titles.get(i - 1).year.compareTo(titles.get(i).year) < 0)
        throw new AssertionError("championship years must descend");
    keys(RIGHT, LEFT);
    focus("directory/" + selected.key());
    keys(OK);
    check(
        d.directory.current.team.id.equals("2")
            && d.directory.current.requestedYears.contains(2024),
        "title opens its historical team record");
    keys(BACK);
    check(
        d.directory.current == null
            && d.data.index.at == selectedIndex
            && d.data.index.list().get(selectedIndex).key().equals(selected.key()),
        "return to the exact championship, including year");
    keys(BACK, BACK, BACK, RIGHT, LEFT, DOWN);
    check(d.browse.season == 2024 && d.data.view == DataHub.HUB, "season survives a tab visit");
  }

  private void bracket(int mode) {
    Studio.Screen screen = d.studio.screen;
    check(
        screen != null && screen.view == Studio.View.BRACKET && screen.bracket.mode == mode,
        "wrong archive mode");
    check(screen.league == League.NBA && screen.year == 2024, "draw follows selected edition");
  }

  private void teams() throws Exception {
    start(false);
    data();
    keys(RIGHT, RIGHT, RIGHT, OK, RIGHT, OK, RIGHT, RIGHT, RIGHT, DOWN, OK);
    check(d.data.view == DataHub.TEAMS && d.browse.season == 2027, "NBA team directory");
    check(d.data.index.list().isEmpty(), "fixed season cannot borrow current teams while loading");
    Rankings ranks =
        new RankingParser(fixtures.names)
            .parse(
                League.NBA,
                Rankings.Metric.TABLE,
                Archive.json(TestData.bytes("standings-nba")),
                2027,
                null);
    d.browse.replaceRanking(d, ranks, fixtures.now);
    List<DataIndex.Entry> list = d.data.index.list();
    check(list.size() == 30, "both conferences in one team directory");
    Set<String> ids = new HashSet<>();
    for (DataIndex.Entry team : list)
      check(
          ids.add(team.subject.key) && team.subject.player == null, "duplicate team in directory");
    draw();
    check(surface.requested.size() <= d.data.pageSize(), "only visible team artwork");
    check(
        d.data.pageSize() == 8 && !list.get(0).tied && !list.get(15).tied,
        "conference leaders do not tie across groups");
    keys(NEXT, DOWN);
    check(d.data.index.at == d.data.pageSize() + 1, "team list page navigation");
    check(
        d.data.index.limit() == 15 && d.data.index.pages() == 4,
        "no western team under the eastern conference");
    keys(NEXT);
    check(
        d.data.index.first() == 15 && d.data.index.at == 16,
        "west starts on a new page, keeping row offset");
    draw();
    keys(PREV);
    DataIndex.Entry team = list.get(d.data.index.at);
    focus("directory/" + team.key());
    keys(STAR);
    check(d.library.has(team.subject), "follow the exact highlighted team");
    keys(OK);
    check(
        d.directory.current.team.id.equals(team.subject.team.id)
            && d.directory.current.requestedYears.contains(2027),
        "team profile inherits season");
    keys(BACK);
    focus("directory/" + team.key());
    keys(PREV);
    String identity = list.get(d.data.index.at).key();
    List<Rankings.Page> pages = new ArrayList<>(ranks.pages);
    List<Rankings.Row> first = new ArrayList<>(pages.get(0).rows);
    Collections.swap(first, 1, 2);
    pages.set(0, new Rankings.Page(pages.get(0).group, first));
    Rankings refreshed =
        new Rankings(ranks.league, ranks.metric, ranks.season, pages, ranks.edition);
    d.browse.replaceRanking(d, refreshed, fixtures.now + 1);
    focus("directory/" + identity);
    check(d.data.index.at == 2, "reordered team stays selected by ID");
    keys(UP, UP);
    String row = FocusLabels.focusLabel(d);
    keys(UP);
    check(
        d.data.view == DataHub.TEAMS
            && FocusLabels.focusLabel(d).equals(d.data.label(DataHub.SEASON)),
        "first row reaches directory controls");
    draw();
    keys(OK);
    check(d.menu.items.get(d.menu.cursor).label.equals("2026/27"), "directory season control");
    keys(BACK);
    keys(BACK);
    check(
        d.data.view == DataHub.TEAMS && FocusLabels.focusLabel(d).equals(row),
        "Back from controls restores the row");
    d.largeRankings(true);
    keys(NEXT);
    draw();
    check(d.data.pageSize() == 6 && d.data.index.at == 6, "large list paging");
    check(surface.requested.size() <= 6, "large text limits media to six teams");
    surface.textBounds.check(250, 965);
    keys(PREV, UP, RIGHT, OK);
    check(d.studio.wantsKeyboard && d.data.header == 1, "team search in the filter row");
    d.search("");
    keys(BACK);
    keys(BACK);
    focus("data/nba/" + DataHub.CLUBS);
  }

  private void groupedTeams() throws Exception {
    start(false);
    data();
    d.english = true;
    Browse b = d.browse;
    b.enter(League.WORLD);
    keys(RIGHT, RIGHT, RIGHT, RIGHT, RIGHT, RIGHT, DOWN, OK);
    RankingParser parser = new RankingParser(fixtures.names);
    b.replaceRanking(
        d, parser.parse(League.WORLD, b.metric(), TestData.bytes("standings-world")), fixtures.now);
    List<DataIndex.Entry> teams = d.data.index.list();
    draw();
    check(
        surface.labels.contains("Group A") && surface.labels.contains("Group B"),
        "each team carries its own group");
    check(
        teams.get(0).place().equals("1") && teams.get(4).place().equals("1"),
        "rank restarts by group without a false tie");
    keys(BACK);
    b.enter(League.FA_CUP);
    keys(OK);
    org.json.JSONObject scores = Archive.json(TestData.bytes("leaders-eng"));
    scores.getJSONObject("league").put("slug", b.league.key);
    b.replaceRanking(d, parser.parse(b.league, b.metric(), scores, 0, null), fixtures.now);
    DataIndex.Entry source = d.data.index.list().get(0);
    draw();
    check(
        source.fromScorer() && source.rank() == 0 && source.record.rank == 1,
        "an athlete's goals cannot establish a team rank");
    check(
        !surface.labels.contains("Rank") && surface.labels.contains("Top scorers"),
        "knockout teams display their source");
    keys(BACK);
    b.enter(League.NBA);
    keys(OK);
    draw();
    check(
        surface.labels.contains("Recent games") && d.data.index.list().get(0).rank() == 0,
        "live-board-only team has no invented position");
  }

  private void domesticLeague() {
    start(false);
    data();
    keys(LEFT, DOWN, RIGHT);
    check(d.browse.league == League.PREMIER && !d.data.draw(), "league without knockout rounds");
    keys(RIGHT);
    check(
        d.data.view == DataHub.TABLE && d.browse.metric() == Rankings.Metric.GOALS,
        "scorers beside standings");
    keys(RIGHT);
    check(
        d.browse.metric() == Rankings.Metric.ASSISTS && d.studio.screen == null,
        "assists beside scorers");
    keys(UP, RIGHT, RIGHT, OK);
    keys(UP, RIGHT, RIGHT, OK);
    check(d.data.view == DataHub.CHAMPIONS, "league champions");
    DataIndex.Entry title = d.data.index.list().get(d.data.index.at);
    keys(OK);
    check(
        d.directory.current.requestedYears.contains(Integer.parseInt(title.year) - 1),
        "European champion opens the competition's starting year");
    keys(BACK, BACK, BACK);
    focus("data/eng.1/" + DataHub.TITLES);
  }

  private void qualifiers() {
    start(false);
    data();
    keys(RIGHT, RIGHT, RIGHT, OK, DOWN, OK, LEFT, LEFT, LEFT, LEFT);
    for (int i = 0; i < League.WORLD_QUAL.position(); i++) keys(DOWN);
    keys(RIGHT);
    check(
        d.browse.league == League.WORLD_QUAL && d.browse.season == 0,
        "a different competition discards the previous edition");
    check(!d.data.titles(), "qualifiers cannot offer championship titles");
    keys(UP, RIGHT, RIGHT, OK);
    check(
        d.studio.screen.league == League.WORLD_QUAL
            && d.studio.screen.bracket.mode == BracketView.ROUNDS,
        "qualifying tournaments open directly by round");
    keys(BACK);
    check(
        d.data.view == DataHub.HUB && d.data.cursor == DataHub.DRAW,
        "qualifying rounds return to the toolbar");
  }

  private void offline() {
    for (boolean english : new boolean[] {false, true}) {
      for (int theme : new int[] {1, 2}) {
        start(true);
        d.english = english;
        d.appearance = theme;
        d.reduceMotion = true;
        keys(UP, DOWN);
        check(d.timeline.bar == 0 && d.list().isEmpty(), "empty slate exposes date controls");
        draw();
        keys(BACK, RIGHT, RIGHT, DOWN);
        d.browse.failed = 1;
        draw();
        check(surface.labels.contains(d.tr("分区排名", "Standings")), "localized Data controls");
        keys(RIGHT, RIGHT, RIGHT, RIGHT, RIGHT, RIGHT, DOWN, OK);
        check(d.data.index.list().isEmpty(), "no invented offline clubs");
        draw();
        keys(UP);
        draw();
        keys(BACK);
        d.browse.retry = false;
        keys(OK);
        check(d.browse.retry, "empty directory can retry");
        keys(BACK, BACK, BACK, BACK, BACK);
        check(d.page == HOME && !d.navigation, "Back returns to Home");
      }
    }
  }
}
