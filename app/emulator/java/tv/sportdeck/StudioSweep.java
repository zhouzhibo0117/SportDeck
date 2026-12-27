package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** Start each secondary view from a fixture, independently of network availability and time. */
final class StudioSweep {
  private final EmulatorSuite suite;
  private final CoverageMatrix matrix;
  private final TestData t;
  private final Explorer.Data people, recent, race = new Explorer.Data();
  private final Match nba, football, semi, finalGame, asia;
  private int actions;

  StudioSweep(EmulatorSuite suite, CoverageMatrix matrix) throws Exception {
    this.suite = suite;
    this.matrix = matrix;
    t = new TestData();
    CenterScenarios samples = new CenterScenarios(t);
    nba = t.boards.match("nba:401910132");
    football = samples.game("mls", League.MLS);
    semi = samples.game("semi", League.CHAMPIONS);
    finalGame = samples.game("ucl", League.CHAMPIONS);
    asia = samples.game("asia", League.ASIAN);
    people = samples.search();
    recent = samples.recent();
    race.table =
        new RankingParser(t.names)
            .parse(League.NBA, Rankings.Metric.TABLE, TestData.bytes("standings-nba"));
  }

  private Deck open(Studio.View view, boolean english) {
    Deck d = new Deck(t.boards);
    d.catalog = t.names;
    d.english = english;
    d.appearance = english ? 1 : 2;
    d.reduceMotion = true;
    d.reconcile(t.now);
    d.go(Deck.SECTIONS.indexOf(Deck.Page.STUDIO), t.now);
    Studio u = d.studio;
    Subject player = people.people.get(0);
    switch (view) {
      case ROOT:
        break;
      case EXTRA:
        MatchExtras.menu(d, nba);
        break;
      case TITLE_PATH:
        u.read(view, new Championship(new Subject(League.NBA, nba.home, null), 2016));
        u.screen.data = new Explorer.Data();
        break;
      case COMPARE:
        for (int side = 0; side < 2; side++) {
          Match.Player athlete = t.boards.details(nba).sides[side].players.get(0);
          d.data.comparison.add(
              new Subject(League.NBA, nba.team(side), athlete), 0, Rankings.Metric.PTS);
        }
        break;
      case SEARCH:
        u.results("Arsenal");
        u.screen.data = people;
        break;
      case PERSON:
      case RECENT:
      case TARGET:
        u.person(player);
        if (view != Studio.View.PERSON) {
          u.open(view);
          if (view == Studio.View.RECENT) u.screen.data = recent;
        }
        break;
      case FOLLOW:
        for (Subject item : people.people) u.toggle(item);
        u.open(view);
        break;
      case TEAM:
      case APPEARANCE:
        u.person(new Subject(League.NBA, nba.teamAt(0), null));
        u.open(view);
        u.screen.text = Dates.eventDate(nba.start, 0);
        u.screen.data = new Explorer.Data();
        u.screen.data.games.add(nba);
        break;
      case SLOT:
        u.open(Studio.View.WALL);
        u.open(view);
        break;
      case BRACKET:
        u.open(view);
        u.screen.year = 2026;
        u.screen.league = League.CHAMPIONS;
        u.screen.data = new Explorer.Data();
        u.screen.data.games.add(semi);
        u.screen.data.games.add(finalGame);
        break;
      case RACE:
        u.competitions.race(
            new Subject(League.NBA, race.table.pages.get(0).rows.get(0).team, null));
        u.screen.data = race;
        break;
      case REPLAY:
      case PLAY:
        for (Match m : Arrays.asList(football, asia))
          if (!u.replay.toggle(m, t.boards.details(m))) throw new AssertionError("Replay setup");
        u.open(Studio.View.REPLAY);
        if (view == Studio.View.PLAY) {
          u.input(OK, t.now);
          u.replay.elapsed = 65 * 60000;
        }
        break;
      case MATCH:
      case PREVIEW:
      case AVAILABILITY:
      case STARTERS:
      case FOOT:
      case NBA:
      case UNITS:
        u.match(view == Studio.View.FOOT ? football : nba);
        if (view != Studio.View.MATCH) u.open(view);
        break;
      case TONIGHT:
      case LEAGUES:
      case WALL:
      case FIND:
      case UPDATES:
        u.open(view);
        break;
      default:
        throw new AssertionError("Missing fixture for " + view);
    }
    u.rebuild();
    if (u.screen == null || u.screen.view != view || u.title.isEmpty())
      throw new AssertionError("Wrong view for " + view);
    return d;
  }

  int run() {
    for (Studio.View view : Studio.View.values()) {
      try {
        for (boolean english : new boolean[] {false, true}) {
          Deck d = open(view, english);
          matrix.frame(d, t.now, false);
          for (Deck.Key key : new Deck.Key[] {DOWN, NEXT, PREV, UP, RIGHT, LEFT}) {
            d.input(key, t.now);
            matrix.frame(d, t.now, false);
          }
          if (view == Studio.View.BRACKET && d.studio.screen.bracket.header >= 0) {
            // The first Back moves from the header into the draw. A second leaves the draw.
            d.input(BACK, t.now);
            if (d.studio.screen == null || d.studio.screen.bracket.header >= 0)
              throw new AssertionError("Header focus was not restored");
            matrix.frame(d, t.now, false);
          }
          d.input(BACK, t.now);
          matrix.frame(d, t.now, false);
          if (view == Studio.View.ROOT
              ? !d.navigation
              : d.studio.screen != null && d.studio.screen.view == view)
            throw new AssertionError("Back did not exit " + view);
        }
        // Dispatch every enabled first-page accessibility action in isolation.
        Deck initial = open(view, false);
        List<SpokenControls.Item> items = new SpokenControls(initial, t.now).items;
        for (int i = 0; i < items.size(); i++) {
          if (items.get(i).focus == null) continue;
          Deck d = open(view, false);
          SpokenControls.Item item = new SpokenControls(d, t.now).items.get(i);
          if (item.focus == SpokenControls.BACK) d.input(BACK, t.now);
          else {
            item.focus.run();
            d.input(OK, t.now);
          }
          matrix.frame(d, t.now, false);
          d.input(BACK, t.now);
          matrix.frame(d, t.now, false);
          actions++;
        }
      } catch (Throwable failure) {
        throw new AssertionError("Studio " + view, failure);
      }
    }
    suite.report.append("secondary view clicks ").append(actions).append("\n");
    return Studio.View.values().length;
  }
}
