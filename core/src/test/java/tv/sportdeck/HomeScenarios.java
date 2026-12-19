package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

final class HomeScenarios {
  private int checks;
  private final TestData data;
  private final Deck d;

  HomeScenarios() throws Exception {
    data = new TestData();
    d = data.deck;
  }

  private void check(boolean ok, String reason) {
    checks++;
    if (!ok) throw new AssertionError(reason);
  }

  private void press(Deck.Key... keys) {
    for (Deck.Key k : keys) check(d.input(k, data.now), "Handled " + k);
  }

  int run(DesktopSurface canvas) {
    List<Match> all = data.boards.games();
    check(d.home.all() && d.home.save() == null && d.list() == all, "Upgrades keep all leagues");
    data.choose("401884700");
    Match hidden = d.hero();
    d.library.assign(0, hidden.key);
    d.favorites.add(hidden.key);
    press(DOWN, MENU, DOWN, OK);
    check(d.home.open() && d.home.cursor == 4, "First competition ready to toggle");
    for (int theme : new int[] {1, 2})
      for (boolean en : new boolean[] {false, true}) {
        d.appearance = theme;
        d.english = en;
        canvas.labels.clear();
        new DeckPainter(canvas, d, data.now).draw();
        check(
            canvas.labels.contains(League.CONFERENCE.label(en))
                && DeckPainter.focusLabel(d).contains(League.BUNDESLIGA.label(en)),
            "Localized picker and focus");
      }
    press(UP, RIGHT, OK);
    check(
        d.home.count() == 8
            && d.home.includes(League.NBA)
            && d.home.includes(League.WORLD)
            && !d.home.includes(League.MLS),
        "Major competition preset");
    press(RIGHT, OK);
    check(d.changed && d.home.save().isEmpty(), "Clear all persists");
    press(BACK);
    check(d.row == 1 && !d.home.open(), "Back restores settings row");
    press(BACK);
    check(
        d.filteredEmpty() && d.current() == null && d.others().isEmpty() && !d.inRail(),
        "No leakage or stale rail");
    new DeckPainter(canvas, d, data.now).draw();
    press(OK);
    check(d.home.open(), "Recover empty home from remote");
    press(RIGHT, OK, BACK, BACK);
    check(d.hero().league == League.NBA && d.home.count() == 1, "NBA only");
    Set<String> saved = d.home.save();
    check(saved.equals(Collections.singleton("nba")), "Stable league key");
    HomeCompetitions copy = new HomeCompetitions();
    copy.restore(saved);
    check(copy.count() == 1 && copy.includes(League.NBA), "Round trip");
    copy.restore(Collections.emptySet());
    check(copy.count() == 0, "Explicit empty survives restart");
    copy.restore(Collections.singleton("obsolete"));
    check(copy.all(), "Removed keys do not blank Home");
    List<Match> subset = d.homeGames();
    check(
        subset == d.homeGames() && subset.size() < all.size() && !subset.contains(hidden),
        "Cached view excludes hidden pin");
    for (int mode = 0; mode < 3; mode++) {
      d.mode = mode;
      d.library.smart = true;
      d.reconcile(data.now);
      for (Match m : d.list()) check(m.league == League.NBA, "Filtered list");
      check(d.moments.next(data.now).league == League.NBA, "Smart director restricted");
      d.library.smart = false;
      d.tick(data.now + 60000);
      press(NEXT);
      check(
          d.hero().league == League.NBA && d.videoTarget(data.now) != hidden,
          "Rotation and video follow Home");
      new DeckPainter(canvas, d, data.now).draw();
    }
    d.mode = 0;
    press(UP, RIGHT, OK);
    check(d.page == Deck.Page.SCHEDULE && d.list() == all, "Schedule remains complete");
    press(BACK, UP, LEFT, LEFT, LEFT, OK);
    check(d.page == Deck.Page.FOLLOWING && d.list().contains(hidden), "Follows stay intact");
    press(BACK);
    data.boards.replace(League.NBA, Collections.emptyList(), data.now + 50);
    data.boards.recent(Collections.emptyList());
    d.reconcile(data.now + 50);
    check(d.homeGames() != subset && d.filteredEmpty(), "New empty slate invalidates cache");
    press(OK, UP, OK, RIGHT, RIGHT, RIGHT, OK, BACK);
    check(!d.home.open() && d.home.all() && d.current() != null, "Restore all and close");
    d.mode = 1;
    check(d.list().get(0).key.equals(hidden.key), "Hidden pin restored");
    Boards partial = new Boards();
    partial.replace(hidden.league, Collections.singletonList(hidden), data.now);
    Deck loading = new Deck(partial);
    loading.english = true;
    loading.home.restore(saved);
    canvas.labels.clear();
    new DeckPainter(canvas, loading, data.now).draw();
    check(
        !loading.filteredEmpty() && canvas.labels.contains("Loading games"),
        "Selected source still pending");
    partial.fail(League.NBA);
    canvas.labels.clear();
    new DeckPainter(canvas, loading, data.now).draw();
    loading.input(OK, data.now);
    check(
        loading.retry && !loading.home.open() && canvas.labels.contains("Update unavailable"),
        "Retry failed selection");
    partial.replace(League.NBA, Collections.emptyList(), data.now + 5);
    partial.fail(hidden.league);
    check(
        loading.filteredEmpty(),
        "Unrelated failed and pending leagues do not mask empty selection");
    return checks;
  }
}
