package tv.sportdeck;

import static tv.sportdeck.DataHub.*;
import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.League.*;

import java.util.*;

/** Exercise the same contextual controls with the remote and the virtual accessibility tree. */
final class DataBarScenarios {
  private final TestData f;
  private final Deck d;
  private final Browse b;
  private final DesktopSurface surface;
  private int checks;

  DataBarScenarios(TestData f, DesktopSurface surface) {
    this.f = f;
    this.surface = surface;
    d = f.deck;
    b = d.browse;
    d.page = Deck.Page.RANKINGS;
    d.navigation = false;
    d.reduceMotion = true;
  }

  private void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(b.league + " " + b.metric() + " " + message);
    checks++;
  }

  private void keys(Deck.Key... keys) {
    for (Deck.Key k : keys) check(d.input(k, f.now), "exit " + k);
  }

  private void open(League league) {
    b.enter(league);
    d.data.enter();
  }

  private void frame() {
    surface.labels.clear();
    new DeckPainter(surface, d, f.now + 600).draw();
    check(surface.focusCount == 1 && surface.balanced(), "single visible focus");
    surface.textBounds.check(164, 954);
  }

  private void toolbar() {
    DataBar bar = new DataBar(d.data);
    boolean qualifying = b.league == WORLD_QUAL || b.league == EURO_QUAL;
    boolean cup = b.league.knockoutOnly();
    boolean league =
        b.league.position() >= PREMIER.position() && b.league.position() <= LIGUE_1.position()
            || b.league.key.endsWith(".2");
    check((DataBar.position(bar.top, DRAW) >= 0) == !league, "competition format");
    check((DataBar.position(bar.top, TITLES) >= 0) == !qualifying, "champion catalog");
    check(!qualifying || d.data.roundsFirst(), "no fictitious knockout tree");
    check(bar.metrics.size() == (b.league == NBA ? 6 : cup ? 2 : 3), "real metric count");
    check(
        bar.metrics.contains(Rankings.Metric.TABLE) != cup, "only ranked competitions get tables");
    check(
        (DataBar.position(bar.tools, CLUBS) >= 0) == (b.metric() == Rankings.Metric.TABLE),
        "expand current table");
    check(bar.top[1] == TEAM_BOOK && bar.top[2] == PLAYER_BOOK, "directories beside search");
    List<SpokenControls.Item> controls = new ArrayList<>();
    int selected = 0;
    for (SpokenControls.Item item : new SpokenControls(d, f.now).items) {
      if (!item.identity.startsWith("metric/") && !item.identity.startsWith("data/")) continue;
      check(
          !item.text.isEmpty()
              && item.focus != null
              && item.x >= 88
              && item.x + item.w <= 1832
              && item.y >= 169
              && item.y + item.h <= 334,
          "interactive bounds " + item.text);
      for (SpokenControls.Item other : controls)
        if (item.y < other.y + other.h
            && other.y < item.y + item.h
            && item.x < other.x + other.w
            && other.x < item.x + item.w)
          throw new AssertionError(item.text + " collides with " + other.text);
      controls.add(item);
      if (item.selected) selected++;
    }
    check(
        selected == 1 && controls.size() == bar.metrics.size() + bar.top.length + bar.tools.length,
        "unique controls");
  }

  private void competitions() {
    for (League league : League.ALL) {
      for (boolean english : new boolean[] {false, true}) {
        open(league);
        d.english = english;
        d.appearance = english ? 1 : 2;
        d.largeRankings(english);
        b.chooseSeason(RankingSeason.years(league, f.now).get(0));
        toolbar();
        frame();
        keys(DOWN);
        for (int i = 0; i < Rankings.Metric.forLeague(league).size(); i++) {
          if (i > 0) keys(RIGHT);
          check(d.data.view == TABLE && b.metricIndex == i, "browse by metric");
          toolbar();
        }
        if (league == NBA) {
          check(b.more == english, "large text shows blocks immediately");
          keys(RIGHT, OK);
          check(b.metric() == Rankings.Metric.BLK_TOTAL, "toggle on current stat");
          frame();
          keys(OK);
        }
        if (league.knockoutOnly()) {
          keys(RIGHT, OK);
          check(d.data.view == PLAYERS && b.metric() == Rankings.Metric.ASSISTS, "expand assists");
          keys(BACK, LEFT, UP, LEFT, LEFT, OK);
          check(d.data.view == BOOK && !d.data.book.players, "team directory outside rankings");
          keys(BACK);
          check(b.metric() == Rankings.Metric.ASSISTS, "return to assists");
        }
      }
    }
    open(WORLD);
    b.chooseSeason(1950);
    check(d.data.roundsFirst(), "round robin finals");
  }

  private void groups() throws Exception {
    d.largeRankings(false);
    open(NBA);
    Rankings nba =
        new RankingParser(f.names).parse(NBA, b.metric(), TestData.bytes("standings-nba"));
    b.replaceRanking(d, nba, f.now);
    toolbar();
    frame();
    check(
        surface.labels.stream().filter(label -> label.contains(nba.season)).count() == 1,
        "display edition once");
    keys(DOWN, OK, DOWN, OK);
    check(b.page == 2 && b.focus == Browse.Focus.OPTIONS, "switch to West directly on standings");
    keys(DOWN);
    Rankings.Row west = d.rankingRows().get(0);
    check(d.pick == 0, "no extra page selection");
    keys(OK);
    check(d.directory.current.team.id.equals(west.team.id), "open selected team");
    keys(BACK);
    check(d.pick == 0 && b.page == 2, "restore team on West");
    keys(BACK, UP, RIGHT, RIGHT, RIGHT, DOWN, OK);
    check(
        d.data.view == TEAMS && d.data.index.list().get(d.data.index.at).record == west,
        "expand on West");
    keys(PREV, BACK);
    check(b.page == 1 && d.data.cursor == CLUBS, "collapse onto second East page");
    keys(LEFT);
    check(d.data.cursor == CONTEXT, "context next to expand");
    b.replaceRanking(
        d,
        new Rankings(NBA, b.metric(), nba.season, Collections.singletonList(nba.pages.get(0))),
        f.now);
    check(d.data.cursor == CLUBS, "focus stays on the toolbar if groups disappear");
    frame();
    d.largeRankings(true);
    keys(DOWN, LEFT);
    check(b.more && d.pick == 0, "columns accessible without losing row");
    frame();
    d.largeRankings(false);
    open(WORLD);
    b.replaceRanking(
        d,
        new RankingParser(f.names).parse(WORLD, b.metric(), TestData.bytes("standings-world")),
        f.now);
    frame();
    int n = 0;
    for (SpokenControls.Item item : new SpokenControls(d, f.now).items) {
      if (!item.identity.startsWith("rank/")) continue;
      check(item.y == 416 + 107 * n && item.h == 107, "group row bounds");
      item.focus.run();
      check(d.pick == n++ && d.data.view == TABLE, "focus a group row directly");
    }
    check(n == 4, "all four group rows");
  }

  int run() throws Exception {
    competitions();
    groups();
    return checks;
  }
}
