package tv.sportdeck;

import static tv.sportdeck.Deck.*;
import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;

/** The six tabs select pages. The adjacent controls are actions and wait for OK. */
final class TabNavigation {
  private final Deck d;
  private int filter;
  private String scheduleKey = "", followingKey = "";
  private final Browse history = new Browse(), rankings = new Browse();
  private boolean seenHistory, seenRankings, returnToBar;
  private Match context;

  // Allow the longer English labels the same clearance from the moving focus ring.
  private static final int[] ENGLISH_EDGES = {432, 578, 772, 940, 1132, 1328, 1488};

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
        filter = d.filter;
        scheduleKey = d.current() == null ? "" : d.current().key;
        break;
      case FOLLOWING:
        followingKey = d.current() == null ? "" : d.current().key;
        break;
      case HISTORY:
        seenHistory = true;
        history.large = d.browse.large;
        history.copyFrom(d.browse);
        break;
      case RANKINGS:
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
    Page from = d.studio.atRoot() ? STUDIO : d.page;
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
      case HISTORY:
      case RANKINGS:
        boolean results = d.page == HISTORY;
        Browse saved = results ? history : rankings;
        boolean inherit = from == HISTORY || from == RANKINGS || from == SCHEDULE && d.filter != 0;
        if ((results ? seenHistory : seenRankings)
            && (!inherit || saved.league == d.browse.league)) {
          d.browse.copyFrom(saved);
        } else if (!inherit && context != null && d.browse.league != context.league) {
          d.browse.enter(context.league, now, results);
          if (results) d.browse.suggestWeek(d.boards.games(), now);
        }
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
        d.resetTime(now);
      }
    }
  }

  private void settings(long now) {
    if (d.studio.atRoot()) d.suspendCenter();
    d.go(SECTIONS.size(), now);
  }
}
