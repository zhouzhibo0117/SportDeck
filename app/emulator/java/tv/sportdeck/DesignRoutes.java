package tv.sportdeck;

import static tv.sportdeck.RemoteWalk.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;

/** D-pad routes plus an Android accessibility shortcut, in both languages and text sizes. */
final class DesignRoutes {
  private DesignRoutes() {}

  // Match the centre of the control. Painter.focusRing expands every edge by six.
  private static boolean surrounds(FocusMotion c, float x, float y, float w, float h) {
    return c.visible && c.bounds[0] + c.bounds[2] / 2 == x + w / 2
        && c.bounds[1] + c.bounds[3] / 2 == y + h / 2
        && c.bounds[2] == w + 12 && c.bounds[3] == h + 12;
  }

  // A settled Activity screenshot alone cannot establish that the temporary layer drew.
  private static void checkStrip(RemoteWalk w, MotionView layer, boolean gear, boolean held) {
    w.expect("temporary outline", d -> {
      int width = layer.getWidth(), height = layer.getHeight();
      float unit = Math.min(width / 1920f, height / 1080f);
      float x = (width - 1920 * unit) / 2, y = (height - 1080 * unit) / 2;
      if (layer.strip.getHeight() != (int) Math.ceil(y + 148 * unit)) return false;
      Bitmap b = Bitmap.createBitmap(width, layer.strip.getHeight(), Bitmap.Config.ARGB_8888);
      try {
        layer.strip.draw(new Canvas(b));
        int cy = Math.round(y + 89 * unit);
        int settings = Color.alpha(b.getPixel(Math.round(x + 1758 * unit), cy));
        int games = Color.alpha(b.getPixel(Math.round(x + (d.tabs.x(0) - 6) * unit), cy));
        return (held && gear ? settings > 128 : settings == 0)
            && (held && !gear ? games > 128 : games == 0);
      } finally {
        b.recycle();
      }
    });
  }

  static int emptyFollowing(RemoteWalk w) throws Exception {
    w.key(U, R, R, R);
    w.expect("empty Following tab",
        d -> d.page == Deck.Page.FOLLOWING && d.tabs.focused() && d.nav == 4 && d.list().isEmpty());
    w.shot("following-empty");
    w.key(OK);
    w.expect("one press opens Search",
        d -> d.studio.screen != null && d.studio.screen.view == Studio.View.FIND);
    w.shot("following-search");
    w.key(BACK);
    w.expect("return to Following", d -> d.tabs.focused() && d.nav == 4);
    AccessibilityNodeInfo action =
        SpokenRoute.control(w, false, "查找球队或球员");
    if (action.isSelected() || !action.performAction(
        AccessibilityNodeInfo.ACTION_CLICK))
      throw new AssertionError("Cannot activate the empty list button");
    w.await("Android Search action",
        d -> d.studio.screen != null && d.studio.screen.view == Studio.View.FIND);
    w.key(BACK);
    w.expect("return to empty action", d -> d.page == Deck.Page.FOLLOWING && !d.navigation);
    return w.presses;
  }

  static int focus(RemoteWalk w) throws Exception {
    w.await("first game", d -> d.hero() != null);
    w.key(U);
    FocusMotion cursor = w.cursor();
    MotionView layer = w.overlay();
    w.expect("Games", d -> d.tabs.focused() && d.nav == 0);
    w.hold(R, 5, 68, () -> checkStrip(w, layer, true, true));
    w.expect("gear outline", d -> d.tabs.focused() && d.nav == 6
        && surrounds(cursor, 1764, 55, 68, 68));
    w.shot("bar-settings");
    w.hold(L, 5, 68, () -> checkStrip(w, layer, false, true));
    w.expect("reverse to Games", d -> d.tabs.focused() && d.nav == 0
        && surrounds(cursor, d.tabs.x(0), 56, d.tabs.w(0), 66));
    long until = android.os.SystemClock.uptimeMillis() + 220;
    while (w.changingTab() && android.os.SystemClock.uptimeMillis() < until)
      android.os.SystemClock.sleep(8);
    if (w.changingTab()) throw new AssertionError("Tab did not settle");
    checkStrip(w, layer, false, false);
    w.shot("bar-games");
    w.hold(R, 5, 68);
    w.key(OK);
    w.expect("gear on immediate OK", d -> d.page == Deck.Page.SETTINGS && d.row == 0);
    int steps = w.read(d -> ViewerOptions.rows(d).length - 1);
    w.hold(D, steps, 68);
    w.expect("last setting", d -> ViewerOptions.at(d) == ViewerOptions.ABOUT);
    w.shot("bar-about");
    w.hold(U, steps, 68);
    w.expect("first setting", d -> ViewerOptions.at(d) == ViewerOptions.LANGUAGE);
    w.key(BACK);
    w.expect("back to gear", d -> d.tabs.focused() && d.nav == 6);
    w.hold(L, 5, 68);
    w.key(OK);
    w.expect("Home content", d -> d.page == Deck.Page.HOME && !d.navigation);
    w.shot("bar-home");
    return w.presses;
  }

  static void logoMotionAndAbout(RemoteWalk w) throws Exception {
    w.expect("logo animation default",
        d -> ViewerOptions.at(d) == ViewerOptions.LOGO_MOTION && d.logoMotion && d.col == 1);
    w.key(L);
    w.expect("preview Off", d -> d.logoMotion && d.col == 0);
    w.key(OK);
    w.expect("logo animations off",
        d -> !d.logoMotion && d.effects == 0 && w.suite.viewer.logoMotionSaved(false));
    w.shot("settings-logo-off");
    w.key(R, OK);
    w.expect("logo animations on", d -> d.logoMotion && w.suite.viewer.logoMotionSaved(true));
    w.key(D, OK);
  }

  static int games(RemoteWalk w) throws Exception {
    w.await("featured game", d -> d.hero() != null);
    w.key(U);
    w.expect("Games tab", d -> d.tabs.focused() && d.nav == 0);
    w.shot("games-shortcuts");
    w.key(U);
    w.expect("Find", d -> d.studio.screen != null && d.studio.screen.view == Studio.View.FIND);
    w.shot("games-find");
    w.key(BACK);
    w.expect("back to Games", d -> d.tabs.focused() && d.nav == 0);
    w.key(D);
    w.expect("first schedule control", d -> d.page == Deck.Page.SCHEDULE && d.timeline.bar == 0);
    w.shot("games-schedule");
    w.key(U, OK);
    w.expect("same home layout", d -> d.page == Deck.Page.HOME && !d.navigation);
    w.shot("games-home");
    return w.presses;
  }

  private static void searchFocus(RemoteWalk w, Deck.Page page) throws Exception {
    FocusMotion cursor = w.cursor();
    w.expect("Search button on " + page,
        d -> d.page == page && d.tabs.focused() && d.nav == TabNavigation.FIND);
    w.await("outline around Search",
        d -> surrounds(cursor, TabNavigation.FIND_X, 55, TabNavigation.FIND_W, 68));
  }

  static int searchButton(RemoteWalk w) throws Exception {
    w.await("featured game", d -> d.hero() != null);
    w.key(U, R, R, R);
    w.expect("Following tab", d -> d.page == Deck.Page.FOLLOWING && d.tabs.focused() && d.nav == 4);
    w.shot("search-following");
    Rect following = new Rect();
    SpokenRoute.control(w, false, "查找").getBoundsInScreen(following);
    w.key(L, L, L);
    w.expect("Games tab", d -> d.tabs.focused() && d.nav == 0);
    w.key(L);
    w.expect("filter beside Games", d -> d.tabs.focused() && d.nav == Deck.FILTER);
    w.key(L);
    w.expect("layout beside filter", d -> d.tabs.focused() && d.nav == Deck.LAYOUT);
    w.key(L);
    searchFocus(w, Deck.Page.HOME);
    w.shot("search-button");
    Rect home = new Rect();
    SpokenRoute.control(w, false, "查找").getBoundsInScreen(home);
    if (home.isEmpty() || !following.equals(home))
      throw new AssertionError("Search moved between Following and Games");
    w.key(OK);
    w.expect("Find from button",
        d -> d.studio.screen != null && d.studio.screen.view == Studio.View.FIND);
    w.shot("search-open");
    w.key(BACK);
    searchFocus(w, Deck.Page.HOME);
    w.key(L);
    searchFocus(w, Deck.Page.HOME);
    w.hold(R, 3, 68);
    w.expect("return to Games", d -> d.tabs.focused() && d.nav == 0);
    w.key(L, L, L, BACK);
    w.expect("Back restores Games", d -> d.tabs.focused() && d.nav == 0);

    w.key(OK, MENU, R, OK, D, R, R, OK, D, R, OK, BACK);
    w.expect("English light with reduced motion",
        d -> d.english && d.appearance == 1 && d.effects == 1);
    w.tab(1);
    w.key(U, L, L, L);
    searchFocus(w, Deck.Page.SCHEDULE);
    w.shot("search-schedule-en");
    AccessibilityNodeInfo search = SpokenRoute.control(w, false, "Search");
    if (!search.isClickable() || !search.performAction(AccessibilityNodeInfo.ACTION_CLICK))
      throw new AssertionError("Cannot open Search from Android");
    w.await("accessible Find",
        d -> d.studio.screen != null && d.studio.screen.view == Studio.View.FIND);
    w.key(BACK);
    searchFocus(w, Deck.Page.SCHEDULE);
    w.key(R);
    w.expect("schedule layout", d -> d.page == Deck.Page.SCHEDULE && d.nav == Deck.LAYOUT);
    w.key(R);
    w.expect("schedule filter", d -> d.page == Deck.Page.SCHEDULE && d.nav == Deck.FILTER);
    w.key(R);
    w.expect("schedule retained",
        d -> d.page == Deck.Page.SCHEDULE && d.tabs.focused() && d.nav == 0);
    return w.presses;
  }

  static int compare(RemoteWalk w, boolean large) throws Exception {
    String tag = large ? "pair-large-" : "pair-regular-";
    if (large) w.key(MENU, R, OK, D, R, R, OK, D, R, OK, D, D, D, R, OK, BACK);
    w.expect(
        "reading mode",
        d ->
            d.browse.large == large
                && d.english == large
                && (!large || d.effects == 1 && d.appearance == 1));
    w.competition(League.NBA);
    w.season(2012);
    w.key(D, R);
    w.await(
        "2012 scorers",
        d ->
            d.browse.hasRows()
                && d.browse.ranking.edition == 2012
                && d.browse.ranking.metric == Rankings.Metric.PTS);
    w.key(D);
    w.shot(tag + "player");
    SpokenRoute.shortcut(w, large);
    for (int i = 0; i < 2; i++) {
      if (i > 0) w.key(L, D);
      int index = i;
      w.expect("player name", d -> d.pick == index && !d.pickTeam && !d.menu.active());
      String name = w.read(d -> d.rankingRows().get(d.pick).player);
      w.key(R);
      w.expect("team", d -> d.pickTeam && d.pick == index);
      if (i == 0) w.shot(tag + "team");
      w.key(R);
      w.expect("same player", d -> d.menu.active() && name.equals(d.menu.title)
          && d.menu.items.get(d.menu.cursor).icon == Icon.PEOPLE);
      if (i == 0) {
        w.shot(tag + "tools");
        w.key(BACK);
        w.expect("same cell", d -> d.pickTeam && d.pick == 0 && !d.menu.active());
        w.key(R);
      }
      w.key(OK);
      if (i == 0) {
        w.expect("first player confirmed", d -> !d.menu.active() && d.pickTeam
            && d.data.comparison.hint().equals(name));
        w.shot(tag + "pending");
        SpokenRoute.control(w, true, name, large ? "Pick one more" : "再选一人");
        w.key(R, D, D, OK);
        w.expect("full ranking", d -> d.data.view == DataHub.PLAYERS && d.data.index.at == 0);
        w.key(R);
        android.os.SystemClock.sleep(10100);
        w.expect("first player after paging and toast timeout",
            d -> d.data.index.page() > 0 && d.data.comparison.showProgress()
                && FocusLabels.spokenAction(d).contains(name));
        w.shot(tag + "pending-page");
        SpokenRoute.control(w, true, name, large ? "Pick one more" : "再选一人");
        w.key(BACK);
        w.expect("original team with selection", d -> d.pick == 0 && d.pickTeam
            && d.data.comparison.pending());
        w.key(L, D, R, R, D);
        w.expect("cancel from another player", d -> d.menu.active()
            && d.menu.items.get(d.menu.cursor).icon == Icon.RETURN);
        w.shot(tag + "cancel");
        SpokenRoute.control(w, true, large ? "Clear " : "清除已选的 ", name);
        SpokenRoute.control(w, false, large ? "Compare with " : "与 ", name, "Kobe Bryant");
        w.key(OK);
        w.expect("cancel preserves second row", d -> !d.menu.active() && d.pickTeam
            && d.pick == 1 && !d.data.comparison.pending());
        SpokenRoute.control(w, true, "Kobe Bryant", large ? "Rank 2" : "第 2 名");
        w.key(L, U, R, R, OK);
        w.expect("reselect first player", d -> d.data.comparison.hint().equals(name));
      }
    }
    w.expect(
        "both selected",
        d ->
            !d.data.comparison.pending() && d.studio.screen != null
                && d.studio.screen.view == Studio.View.COMPARE
                && d.studio.screen.year == 2012
                && d.studio.rows.size() >= 5);
    w.shot(tag + "comparison");
    SpokenRoute.control(w, false, "Kevin Durant", "28.0", "+0.1", "+2.6");
    SpokenRoute.control(w, false, "Kobe Bryant", "27.9", "−0.1", "+1.1");
    w.key(D, OK);
    w.expect(
        "player in season",
        d -> d.directory.current != null && d.directory.current.careerYear == 2012);
    w.key(BACK, BACK);
    w.expect("original team cell", d -> d.pick == 1 && d.pickTeam && d.browse.season == 2012);
    SpokenRoute.control(w, true, "Kobe Bryant", large ? "Rank 2" : "第 2 名");
    return w.presses;
  }
}
