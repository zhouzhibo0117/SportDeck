package tv.sportdeck;

import static tv.sportdeck.Deck.*;

import java.util.*;

/** ID-based selection for Home, Schedule and Following. A board refresh can reorder rows. */
final class BoardCursor {
  private final Deck d;

  BoardCursor(Deck d) {
    this.d = d;
  }

  private String heroKey = "", rowKey = "", railKey = "";
  private boolean rail;

  List<Match> homeList() {
    List<Match> games = d.homeGames();
    return d.mode == 1 ? d.library.wall(games) : games;
  }

  Match hero() {
    return at(homeList(), heroKey);
  }

  Match current() {
    if (d.page == Page.HOME && inRail()) return at(others(), railKey);
    if (d.page == Page.FOLLOWING || d.page == Page.SCHEDULE) return at(d.list(), rowKey);
    return hero();
  }

  boolean inRail() {
    return rail && d.mode == 0;
  }

  boolean railActive() {
    return rail;
  }

  void leaveRail() {
    rail = false;
  }

  void selectHero(String key) {
    heroKey = key;
  }

  void clearRow() {
    rowKey = "";
  }

  List<Match> others() {
    List<Match> all = d.homeGames();
    if (all == railSource && heroKey.equals(railHero)) return railGames;
    List<Match> out = new ArrayList<>();
    int start = index(all, heroKey);
    for (int i = 1; i < all.size(); i++) out.add(all.get((start + i) % all.size()));
    railSource = all;
    railHero = heroKey;
    return railGames = Collections.unmodifiableList(out);
  }

  private List<Match> railSource, railGames;
  private String railHero;

  private static Match at(List<Match> list, String key) {
    return list.isEmpty() ? null : list.get(index(list, key));
  }

  private static int index(List<Match> list, String key) {
    for (int i = 0; i < list.size(); i++) if (list.get(i).key.equals(key)) return i;
    return 0;
  }

  int selected(List<Match> list) {
    return index(list, d.page == Page.HOME ? heroKey : rowKey);
  }

  int railIndex(List<Match> list) {
    return index(list, railKey);
  }

  void reconcile() {
    List<Match> all = d.homeGames();
    Match main = d.boards.match(heroKey);
    if (main == null
        || !d.home.includes(main.league)
        || !d.interacted && d.page == Page.HOME && d.mode != 2) {
      String next = all.isEmpty() ? "" : homeList().get(0).key;
      if (!next.equals(heroKey)) d.action = 0;
      heroKey = next;
    }
    if (all.size() < 2) rail = false;
    if (rail) {
      Match other = d.boards.match(railKey);
      if (other == null || !d.home.includes(other.league) || heroKey.equals(railKey))
        railKey = others().get(0).key;
    }
    if (d.page == Page.SCHEDULE || d.page == Page.FOLLOWING) {
      Match selected = at(d.list(), rowKey);
      rowKey = selected == null ? "" : selected.key;
    }
  }

  private void moveHero(int by, long now) {
    List<Match> all = d.homeGames();
    if (all.isEmpty()) return;
    heroKey = all.get(wrap(index(all, heroKey) + by, all.size())).key;
    d.action = 0;
    railKey = "";
    d.resetTime(now);
  }

  void input(int dx, int dy, int pg, boolean ok, long now) {
    if (d.page == Page.SCHEDULE && d.filterFocus) {
      if (dy < 0 && d.filter == 0) d.top(now);
      else if (dy != 0) {
        d.filter = clamp(d.filter + dy, League.ALL.size() + 1);
        rowKey = "";
        d.reconcile(now);
      }
      if (ok || dx > 0) {
        if (!d.list().isEmpty()) d.filterFocus = false;
        else d.retry = true;
      }
    } else if (d.list().isEmpty()) {
      if (dy < 0) d.top(now);
      else if (ok) {
        if (d.page == Page.FOLLOWING) d.go(0, now);
        else if (d.filteredEmpty()) d.options(Page.HOME_FILTER);
        else d.retry = true;
      }
      if (dx < 0 && d.page == Page.SCHEDULE) d.filterFocus = true;
    } else if (d.page == Page.SCHEDULE || d.page == Page.FOLLOWING || d.mode == 1) {
      List<Match> all = d.list();
      boolean schedule = d.page == Page.SCHEDULE;
      int i = selected(all), width = schedule ? 1 : 3;
      if (d.page == Page.HOME && d.library.layout != 0) {
        int size = d.library.capacity(), slot = i % size;
        if (ok) d.openMatch(all.get(i));
        else if (dy < 0 && (size == 2 || slot < 2)) d.top(now);
        else {
          int delta = dx + size * pg;
          if (size == 3) {
            if (dy > 0) delta = 2 - slot;
            if (dy < 0) delta = -1;
            if (slot == 2 && dx == -1) delta = -2;
            if (slot == 1 && dx == 1) delta = 2;
          }
          heroKey = all.get(clamp(i + delta, all.size())).key;
        }
        return;
      }
      if (schedule && dx < 0) d.filterFocus = true;
      else if (dy < 0 && (schedule ? i == 0 : i % 6 < width)) d.top(now);
      else if (ok) d.openMatch(all.get(i));
      else {
        String id = all.get(clamp(i + dy * width + (schedule ? 0 : dx) + pg * 6, all.size())).key;
        if (d.page == Page.HOME) heroKey = id;
        else rowKey = id;
      }
    } else if (inRail()) {
      List<Match> other = others();
      if (dy < 0 || other.isEmpty()) rail = false;
      else if (ok) d.openMatch(current());
      else railKey = other.get(wrap(railIndex(other) + dx + pg * 4, other.size())).key;
    } else if (dy < 0) d.top(now);
    else if (dy > 0) {
      if (d.mode == 2) d.action = 2;
      else if (d.homeGames().size() > 1) {
        rail = true;
        railKey = at(others(), railKey).key;
      }
    } else if (ok) {
      if (d.action == 0) d.openMatch(hero());
      else if (d.action == WATCH) {
        d.video.request(hero(), now);
      } else if (d.action == 1) d.favoriteToggle(hero(), now);
      else d.pause(now);
    } else if (pg != 0) moveHero(pg, now);
    else if (dx != 0) {
      int next = d.video.nextControl(d.action, dx, false, now);
      if (next == WATCH) d.action = WATCH;
      else if (next < 0 || next > (d.mode == 2 ? 2 : 1)) moveHero(dx, now);
      else d.action = next;
    }
  }
}
