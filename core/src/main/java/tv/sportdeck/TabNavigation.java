package tv.sportdeck;

import static tv.sportdeck.Deck.*;
import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;

import java.util.Arrays;
import java.util.List;

/** Games owns the spotlight and schedule. Game Center and Settings open on activation. */
final class TabNavigation {
  static final int FIND = -5, RECAP = -6;

  int followEntry() {
    return d.library.extras.pending.isEmpty() ? MANAGE_FOLLOWS : RECAP;
  }

  void openEmptyFollowing() {
    d.studio.open(d.library.following.isEmpty() ? Studio.View.FIND : Studio.View.FOLLOW);
  }

  static boolean followAction(int key) {
    return key == ALERTS || key == MANAGE_FOLLOWS || key == RECAP;
  }

  private final Deck d;
  private int filter;
  private String scheduleKey = "", followingKey = "";
  private final Browse rankings = new Browse();
  private boolean seenRankings, returnToBar, scheduleVisible;
  private League selectedLeague;
  private Match context;

  static final int CENTER = 5;
  static final int FIND_X = 175, FIND_W = 68;
  static final int CENTER_X = 1406, CENTER_W = 184;
  // The remote follows the visible controls. Schedule shares the Games tab.
  private static final List<Integer> BAR =
      Arrays.asList(FIND, LAYOUT, FILTER, 0, 2, 3, 4, CENTER, SECTIONS.size());
  static final List<Integer> TABS = BAR.subList(BAR.indexOf(0), BAR.indexOf(CENTER));

  TabNavigation(Deck deck) {
    d = deck;
  }

  int x(int index) {
    if (index == FIND || index == LAYOUT || index == FILTER)
      return FIND_X + BAR.indexOf(index) * (FIND_W + 16);
    if (index == CENTER) return CENTER_X;
    return 540 + Math.max(0, index - 1) * 210;
  }

  int w(int index) {
    return index == CENTER ? CENTER_W : 210;
  }

  int active(int i) {
    return i == 1 ? 0 : i;
  }

  boolean homeTools() {
    return active(selected()) == 0;
  }

  // Keep the underlying return focus, but never move its outline across a foreground view.
  boolean focused() {
    return d.navigation
        && !d.menu.active()
        && !d.about.isOpen()
        && selected() >= 0
        && d.directory.current == null
        && (d.studio.screen == null || d.studio.atRoot());
  }

  String name(int index) {
    return (d.english ? FocusLabels.NAV_EN : FocusLabels.NAV_ZH)[index];
  }

  void games(long now) {
    show(1, now);
  }

  void find() {
    d.studio.open(Studio.View.FIND);
  }

  int selected() {
    return SECTIONS.indexOf(d.studio.atRoot() ? STUDIO : d.page);
  }

  void prepare(Page destination, long now) {
    d.timeline.leave();
    if (destination == SCHEDULE) d.timeline.ensure(now);
    if (destination != RANKINGS) return;
    League league = selectedLeague;
    if (league == null) {
      Match match = context != null ? context : d.hero();
      league = match == null ? League.NBA : match.league;
    }
    d.browse.enter(league);
    if (seenRankings && rankings.league == league) d.browse.copyFrom(rankings);
    d.data.enter();
  }

  boolean contentInput(Key key, long now) {
    if (d.navigation) return false;
    if (d.page == DISCOVER) return d.discover.input(key, now);
    if (d.page == RANKINGS) return d.data.input(key, now);
    if (d.page == SCHEDULE) return d.timeline.input(key, now);
    return false;
  }

  boolean search(long now) {
    if (d.directory.current != null
        || d.studio.screen != null && !d.studio.atRoot()
        || selected() < 0) return false;
    if (selected() != SECTIONS.indexOf(RANKINGS)) show(SECTIONS.indexOf(RANKINGS), now);
    d.data.enter();
    d.navigation = false;
    d.studio.wantsKeyboard = true;
    return true;
  }

  void top(long now) {
    if (d.auto() && !d.paused) d.frozenElapsed = Math.max(0, now - d.rotatedAt);
    context = d.studio.atRoot() ? d.studio.screen.game : d.current();
    d.nav = active(selected());
    d.navigation = true;
  }

  Match centerMatch(Studio.Screen s) {
    if (s.source == null) return d.current();
    if (s.source.state == Match.State.FINAL) return s.source;
    return GameTimeline.latest(d, s.source);
  }

  private void save() {
    if (d.studio.atRoot()) {
      d.studio.close();
      return;
    }
    if (d.page == HOME || d.page == SCHEDULE) scheduleVisible = d.page == SCHEDULE;
    switch (d.page) {
      case SCHEDULE:
        d.timeline.leave();
        if (d.filter > 0) selectedLeague = League.ALL.get(d.filter - 1);
        filter = d.filter;
        scheduleKey = d.current() == null ? "" : d.current().key;
        break;
      case FOLLOWING:
        followingKey = d.current() == null ? "" : d.current().key;
        break;
      case RANKINGS:
        selectedLeague = d.browse.league;
        seenRankings = true;
        rankings.large = d.browse.large;
        rankings.copyFrom(d.browse);
        break;
      default:
        break;
    }
  }

  private void show(int index, long now) {
    if (index == selected()) return;
    save();
    d.pick = -1;
    d.pickTeam = false;
    d.go(index, now);
    switch (SECTIONS.get(index)) {
      case SCHEDULE:
        d.filter = filter;
        d.restoreRow(scheduleKey, now);
        break;
      case FOLLOWING:
        d.restoreRow(followingKey, now);
        break;
      case STUDIO:
        if (context == null) context = d.hero();
        if (context != null) {
          d.studio.screen.source = context;
          d.studio.rebuild();
        }
        break;
      default:
        break;
    }
    d.navigation = true;
  }

  private void focus(int target, long now) {
    if (target >= 0 && target < CENTER) show(target, now);
    d.nav = target;
    d.navigation = true;
  }

  void optionsOpened() {
    returnToBar = d.navigation;
  }

  void optionsClosed() {
    d.navigation = returnToBar;
    returnToBar = false;
  }

  void input(Key key, long now) {
    if (key == MENU) {
      settings(now);
      return;
    }
    if (followAction(d.nav)) {
      if (key == LEFT) d.nav = d.nav == ALERTS ? MANAGE_FOLLOWS : RECAP;
      if (key == RIGHT) d.nav = d.nav == RECAP ? MANAGE_FOLLOWS : ALERTS;
      if (key == UP || key == BACK) d.nav = selected();
      if (key == DOWN) d.navigation = false;
      if (key == OK && d.nav == RECAP) MatchExtras.recap(d);
      else if (key == OK) d.studio.open(d.nav == ALERTS ? Studio.View.UPDATES : Studio.View.FOLLOW);
      return;
    }
    if (key == UP || key == OK && d.nav == FIND) {
      find();
      return;
    }
    if (key == LEFT || key == RIGHT) {
      int index = BAR.indexOf(active(d.nav)) + (key == RIGHT ? 1 : -1);
      if (index < 0 || index >= BAR.size()) return;
      int next = BAR.get(index);
      // Search can receive accessibility focus on pages without the two Games tools.
      if ((next == FILTER || next == LAYOUT) && !homeTools()) next = key == RIGHT ? 0 : FIND;
      if (next == 0 && (selected() == 1 || d.nav == 2 && scheduleVisible)) {
        show(1, now);
        d.nav = 0;
      } else focus(next, now);
    } else if (key == BACK) {
      if (d.nav != active(selected())) d.nav = active(selected());
      else {
        if (selected() != 0) focus(0, now);
        else d.cursor.startWall();
        d.navigation = false;
        d.resetTime(now);
      }
    } else if (key == OK || key == DOWN) {
      if (d.nav == CENTER) {
        show(CENTER, now);
        d.navigation = false;
        return;
      }
      // Accessibility can directly focus a different tab before activating it.
      if (d.nav >= 0 && d.nav < SECTIONS.size() && d.nav != active(selected())) focus(d.nav, now);
      if (d.nav == 0 && key == DOWN) {
        d.desk.schedule(now);
        return;
      }
      if (d.nav == 0 && (d.page == SCHEDULE || d.studio.atRoot()) && key == OK) {
        focus(0, now);
        d.navigation = false;
        return;
      }
      if (key == OK && d.nav == SECTIONS.size()) settings(now);
      else if (key == OK && d.nav == FILTER) d.options(HOME_FILTER);
      else if (key == OK && d.nav == LAYOUT) d.options(HOME_LAYOUT);
      // Keep the tab as the return target while its advertised action is open.
      else if (key == OK && d.nav == 4 && d.page == FOLLOWING && d.list().isEmpty())
        openEmptyFollowing();
      else if (key == DOWN && d.page == FOLLOWING && !d.studio.atRoot()) d.nav = followEntry();
      else {
        d.navigation = false;
        if (key == DOWN && d.page == SCHEDULE) d.timeline.bar = 0;
        d.resetTime(now);
      }
    }
  }

  private void settings(long now) {
    if (d.studio.atRoot()) d.suspendCenter();
    d.go(SECTIONS.size(), now);
  }
}
