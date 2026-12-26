package tv.sportdeck;

import static tv.sportdeck.Deck.*;
import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;

/** The six tabs select pages. The adjacent controls are actions and wait for OK. */
final class TabNavigation {
  private final Deck d;
  private int filter;
  private String scheduleKey = "", followingKey = "";
  private final Browse rankings = new Browse();
  private boolean seenRankings, returnToBar;
  private League selectedLeague;
  private Match context;

  // Allow the longer English labels the same clearance from the moving focus ring.
  private static final int[] ENGLISH_EDGES = {432, 582, 752, 954, 1102, 1316, 1488};

  static int edge(boolean english, int index) {
    return english ? ENGLISH_EDGES[index] : 510 + 150 * index;
  }

  static int width(boolean english, int index) {
    return edge(english, index + 1) - edge(english, index);
  }

  TabNavigation(Deck deck) {
    d = deck;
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
    d.nav = selected();
    d.navigation = true;
  }

  Match centerMatch(Studio.Screen s) {
    if (s.source == null) return d.current();
    if (s.source.state == Match.State.FINAL) return s.source;
    Match fresh = d.boards.match(s.source.key);
    return fresh == null ? d.current() : fresh;
  }

  private void save() {
    if (d.studio.atRoot()) {
      d.studio.close();
      return;
    }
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
    if (target >= 0 && target < SECTIONS.size()) show(target, now);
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
    if (d.nav == ALERTS || d.nav == MANAGE_FOLLOWS) {
      if (key == LEFT || key == RIGHT) d.nav = key == RIGHT ? ALERTS : MANAGE_FOLLOWS;
      if (key == UP || key == BACK) d.nav = selected();
      if (key == DOWN) d.navigation = false;
      if (key == OK) d.studio.open(d.nav == ALERTS ? Studio.View.UPDATES : Studio.View.FOLLOW);
      return;
    }
    if (key == LEFT || key == RIGHT) {
      int next = Math.max(LAYOUT, Math.min(SECTIONS.size(), d.nav + (key == RIGHT ? 1 : -1)));
      focus(next, now);
    } else if (key == BACK) {
      if (d.nav != selected()) d.nav = selected();
      else {
        if (selected() != 0) focus(0, now);
        d.navigation = false;
        d.resetTime(now);
      }
    } else if (key == OK || key == DOWN) {
      // Accessibility can directly focus a different tab before activating it.
      if (d.nav >= 0 && d.nav < SECTIONS.size() && d.nav != selected()) focus(d.nav, now);
      if (key == OK && d.nav == SECTIONS.size()) settings(now);
      else if (key == OK && d.nav == FILTER) d.options(HOME_FILTER);
      else if (key == OK && d.nav == LAYOUT) d.options(HOME_LAYOUT);
      else if (key == DOWN && d.page == FOLLOWING && !d.studio.atRoot()) d.nav = MANAGE_FOLLOWS;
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
