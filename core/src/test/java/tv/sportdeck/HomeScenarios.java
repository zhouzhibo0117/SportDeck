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
    press(DOWN, UP, UP, LEFT);
    check(
        d.nav == Deck.FILTER && FocusLabels.focusLabel(d).contains("筛选"),
        "Funnel immediately left of Games");
    canvas.labels.clear();
    new DeckPainter(canvas, d, data.now).draw();
    check(
        !canvas.labels.contains("筛选") && !canvas.labels.contains("Filter"),
        "Funnel has no adjacent label");
    press(OK);
    check(
        d.page == Deck.Page.HOME_FILTER && d.home.cursor == HomeCompetitions.FIRST,
        "First competition ready to toggle");
    for (int theme : new int[] {1, 2})
      for (boolean en : new boolean[] {false, true}) {
        d.appearance = theme;
        d.english = en;
        canvas.labels.clear();
        new DeckPainter(canvas, d, data.now).draw();
        check(
            canvas.labels.contains(League.CONFERENCE.label(en))
                && FocusLabels.focusLabel(d).contains(League.NBA.label(en)),
            "Localized picker and focus");
      }
    press(OK);
    check(
        d.home.count() == League.ALL.size() - 1 && !d.home.includes(League.NBA),
        "Only the chosen competition changes");
    press(RIGHT, RIGHT, RIGHT, UP);
    check(d.home.cursor == HomeCompetitions.DONE, "Done directly above last column");
    press(DOWN);
    check(d.home.cursor == HomeCompetitions.FIRST + 3, "Preserve grid column");
    press(UP, LEFT, OK);
    check(d.changed && d.home.save().isEmpty(), "Clear all persists");
    press(BACK);
    check(
        d.page == Deck.Page.HOME && d.navigation && d.nav == Deck.FILTER,
        "Filter restores the funnel");
    check(
        d.filteredEmpty() && d.current() == null && d.others().isEmpty() && !d.inRail(),
        "No leakage or stale rail");
    new DeckPainter(canvas, d, data.now).draw();
    press(OK);
    check(d.page == Deck.Page.HOME_FILTER, "Recover empty home from remote");
    press(OK, BACK, DOWN);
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
          d.hero().league == League.NBA && d.video.target(data.now) != hidden,
          "Rotation and video follow Home");
      new DeckPainter(canvas, d, data.now).draw();
    }
    d.mode = 0;
    press(UP, DOWN, OK);
    check(d.page == Deck.Page.SCHEDULE && d.filter == 0, "Games ignores the Home filter");
    for (Match m : all)
      check(
          d.list().contains(m) == d.timeline.period.contains(m.start),
          "All leagues in selected period");
    press(BACK, RIGHT, RIGHT, RIGHT, OK);
    check(d.page == Deck.Page.FOLLOWING && d.list().contains(hidden), "Follows stay intact");
    press(UP, OK);
    check(d.studio.screen.view == Studio.View.FOLLOW, "Manage follows from Following");
    press(BACK, RIGHT, OK);
    check(d.studio.screen.view == Studio.View.UPDATES, "Alert settings from Following");
    press(BACK, DOWN, BACK, BACK);
    Deck wall = new Deck(data.boards);
    wall.mode = 1;
    wall.reconcile(data.now);
    wall.input(NEXT, data.now);
    check(wall.selected(wall.list()) == 6, "Second page starts on its first game");
    Match focused = wall.current();
    wall.input(BACK, data.now);
    check(wall.navigation && wall.nav == 0, "Back to tabs from any later wall page");
    wall.input(OK, data.now);
    check(!wall.navigation && wall.hero() == focused, "return to exact wall slot");
    wall.input(BACK, data.now);
    wall.input(BACK, data.now);
    check(!wall.navigation && wall.selected(wall.list()) == 0, "Back again reaches first page");
    wall.input(NEXT, data.now);
    wall.input(UP, data.now);
    check(!wall.navigation && wall.selected(wall.list()) == 3, "Up returns to the previous row");
    wall.input(DOWN, data.now);
    check(wall.hero() == focused, "Reverse navigation restores the exact slot");
    wall.input(UP, data.now);
    wall.input(UP, data.now);
    focused = wall.hero();
    wall.input(UP, data.now);
    check(wall.navigation && wall.nav == 0, "First row reaches navigation");
    wall.input(LEFT, data.now);
    wall.input(OK, data.now);
    check(wall.page == Deck.Page.HOME_FILTER, "Filter from the wall");
    wall.input(BACK, data.now);
    check(wall.hero() == focused, "No filter change preserves focused game");
    data.boards.replace(League.NBA, Collections.emptyList(), data.now + 50);
    data.boards.recent(Collections.emptyList());
    d.reconcile(data.now + 50);
    check(d.homeGames() != subset && d.filteredEmpty(), "New empty slate invalidates cache");
    press(OK, UP, OK, RIGHT, RIGHT, OK);
    check(d.page == Deck.Page.HOME && d.home.all() && d.current() != null, "Restore all and close");
    d.mode = 1;
    check(d.list().get(0).key.equals(hidden.key), "Hidden pin restored");
    press(UP, LEFT, LEFT, OK);
    check(d.page == Deck.Page.HOME_LAYOUT && d.col == 1, "Layout button opens on current mode");
    press(DOWN, OK);
    check(d.studio.screen.view == Studio.View.WALL, "Wall editor on layout page");
    press(BACK, UP, RIGHT, OK, DOWN, RIGHT, OK, DOWN, RIGHT, OK);
    check(d.pace == 2 && d.library.smart, "Director settings stay together");
    press(BACK, MENU);
    check(
        ViewerOptions.at(d) == ViewerOptions.LANGUAGE
            && ViewerOptions.rows(d).length == 8
            && ViewerOptions.rows(d)[6] == ViewerOptions.LOGO_MOTION
            && ViewerOptions.rows(d)[7] == ViewerOptions.ABOUT,
        "Global preferences only");
    for (boolean en : new boolean[] {true, false})
      for (int theme : new int[] {1, 2}) {
        d.english = en;
        d.appearance = theme;
        canvas.labels.clear();
        new DeckPainter(canvas, d, data.now).draw();
        check(
            canvas.labels.contains(ViewerOptions.CACHE.title(d))
                && canvas.labels.contains(ViewerOptions.LOGO_MOTION.title(d))
                && !canvas.labels.contains(ViewerOptions.MODE.title(d)),
            "Localized global settings");
      }
    press(BACK, DOWN);
    d.mode = 2;
    d.paused = false;
    d.rotatedAt = data.now - 4000;
    press(UP);
    double at = d.progress(data.now);
    check(d.progress(data.now + 20000) == at, "Navigation freezes director progress");
    press(LEFT, OK, BACK);
    check(!d.paused && d.auto(), "Closing funnel preserves automatic rotation");
    press(DOWN, PAUSE, UP, LEFT, LEFT, OK, BACK);
    check(d.paused, "Layout does not resume a manually paused director");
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
        loading.retry && loading.page == Deck.Page.HOME && canvas.labels.contains("Update failed"),
        "Retry failed selection");
    partial.replace(League.NBA, Collections.emptyList(), data.now + 5);
    partial.fail(hidden.league);
    check(
        loading.filteredEmpty(),
        "Unrelated failed and pending leagues do not mask empty selection");
    return checks;
  }
}
