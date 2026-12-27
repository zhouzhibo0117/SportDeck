package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;
import java.util.function.Consumer;

/** Exercise the focus callback and OK/Back pairing used by BoardNodes, on disposable decks. */
final class ControlSweep {
  private final EmulatorSuite suite;
  private final CoverageMatrix matrix;
  private TestData t;
  private int clicks, screens;

  ControlSweep(EmulatorSuite suite, CoverageMatrix matrix) {
    this.suite = suite;
    this.matrix = matrix;
  }

  private Deck open(Consumer<Deck> prepare) {
    Deck d = new Deck(t.boards);
    d.catalog = t.names;
    d.reduceMotion = true;
    d.reconcile(t.now);
    prepare.accept(d);
    return d;
  }

  private void tap(String name, Consumer<Deck> prepare) {
    int size = new SpokenControls(open(prepare), t.now).items.size();
    if (size == 0) throw new AssertionError("No controls for " + name);
    screens++;
    for (int i = 0; i < size; i++) {
      Deck d = open(prepare);
      SpokenControls.Item item = new SpokenControls(d, t.now).items.get(i);
      if (item.focus == null) continue;
      try {
        boolean back = item.focus == SpokenControls.BACK;
        if (!back) item.focus.run();
        d.input(back ? BACK : OK, t.now);
        matrix.frame(d, t.now + 500, false);
        d.input(BACK, t.now + 600);
        matrix.frame(d, t.now + 1000, false);
        clicks++;
      } catch (Throwable e) {
        throw new AssertionError(name + " control " + i + " " + item.identity, e);
      }
    }
  }

  int visible() throws Exception {
    t = new TestData();
    for (Deck.Page page : Deck.SECTIONS)
      tap(page.name(), d -> d.go(Deck.SECTIONS.indexOf(page), t.now));
    for (League l : League.ALL)
      tap(
          l.name(),
          d -> {
            d.go(3, t.now);
            d.browse.enter(l);
          });
    for (int m = 0; m < 3; m++) {
      int mode = m;
      tap(
          "home " + m,
          d -> {
            d.setLayout(mode, t.now);
            d.reconcile(t.now);
          });
      tap(
          "layout " + m,
          d -> {
            d.setLayout(mode, t.now);
            d.options(Deck.Page.HOME_LAYOUT);
          });
    }
    for (League l : new League[] {League.NBA, League.PREMIER, League.CHAMPIONSHIP})
      tap(
          "awards " + l,
          d -> {
            d.go(3, t.now);
            d.browse.enter(l);
            d.browse.chooseSeason(2024);
            d.data.control(DataHub.TITLES);
            d.input(OK, t.now);
          });
    tap("settings", d -> d.options(Deck.Page.SETTINGS));
    tap("filter", d -> d.options(Deck.Page.HOME_FILTER));
    for (About.Topic topic : About.TOPICS)
      tap(
          "about " + topic,
          d -> {
            d.options(Deck.Page.SETTINGS);
            d.about.open();
            for (int i = 0; i < topic.ordinal(); i++) d.input(DOWN, t.now);
          });
    for (Match game : t.boards.games()) {
      if (t.boards.details(game) == null) continue;
      for (int tab = 0; tab < Deck.DETAIL_TABS; tab++) {
        int number = tab;
        tap(
            game.key + " tab " + tab,
            d -> {
              d.openMatch(game);
              d.tab = number;
            });
      }
    }
    suite.report.append("virtual control screens ").append(screens).append("\n");
    return clicks;
  }

  int champions() throws Exception {
    t = new TestData();
    int total = 0;
    for (League league : League.ALL) {
      Deck d =
          open(
              deck -> {
                deck.go(3, t.now);
                deck.browse.enter(league);
              });
      if (!d.data.titles()) continue;
      d.data.control(DataHub.TITLES);
      d.input(OK, t.now);
      if (d.data.view != DataHub.AWARDS) throw new AssertionError("Missing awards " + league);
      matrix.frame(d, t.now, true);
      d.input(UP, t.now);
      SeasonAwards awards = d.data.awards;
      if (awards.header != 0) throw new AssertionError("No season control " + league);
      d.input(RIGHT, t.now);
      if (awards.visible(1)) {
        if (awards.header != 1) throw new AssertionError("Skipped award categories " + league);
        d.input(RIGHT, t.now);
      }
      if (awards.header != 2) throw new AssertionError("Unreachable champions " + league);
      d.input(OK, t.now);
      if (d.data.view != DataHub.CHAMPIONS) throw new AssertionError("Missing history " + league);
      List<DataIndex.Entry> winners = d.data.index.list();
      if (winners.size() != d.catalog.champions(league).size())
        throw new AssertionError("Missing champions " + league);
      for (int i = 0; i < winners.size(); i++) {
        DataIndex.Entry title = winners.get(i);
        try {
          if (i > 0) d.input(DOWN, t.now);
          if (d.data.index.at != i || !title.subject.valid())
            throw new AssertionError("Invalid item " + i);
          d.appearance = 1 + i % 2;
          d.english = i % 2 == 1;
          matrix.frame(d, t.now, true);
          d.input(OK, t.now);
          Directory.Entry e = d.directory.current;
          if (e == null
              || e.league != league
              || e.squadEdition != Integer.parseInt(title.year)
              || !e.team.id.equals(title.subject.team.id)) throw new AssertionError("Wrong team");
          matrix.frame(d, t.now, false);
          d.input(BACK, t.now);
          if (d.directory.current != null
              || d.data.index.at != i
              || d.data.view != DataHub.CHAMPIONS) throw new AssertionError("Lost selection " + i);
          total++;
        } catch (Throwable e) {
          throw new AssertionError(league + " " + title.year + " " + title.subject.key, e);
        }
      }
    }
    return total;
  }
}
