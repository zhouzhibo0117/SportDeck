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

  void filters(boolean ok, int dx, int dy, long now) {
    if (!ok) {
      d.home.move(dx, dy);
      return;
    }
    d.home.toggle(now);
    if (d.home.cursor == HomeCompetitions.ALL) {
      selectHero("");
      leaveRail();
    }
    d.changed = true;
    d.reconcile(now);
  }

  List<Match> homeList() {
    List<Match> games = d.homeGames();
    if (d.mode != 1) return games;
    List<Match> wall = d.library.wall(games);
    if (swaps.isEmpty() || d.library.capacity() != 3) return wall;
    if (wall == wallInput && swaps.get(swaps.size() - 1) == latestSwap) return reordered;
    List<Match> out = new ArrayList<>(wall);
    for (String[] pair : swaps) {
      int a = index(out, pair[0]), b = index(out, pair[1]);
      if (a < out.size()
          && b < out.size()
          && a / 3 == b / 3
          && out.get(a).key.equals(pair[0])
          && out.get(b).key.equals(pair[1])) Collections.swap(out, a, b);
    }
    wallInput = wall;
    latestSwap = swaps.get(swaps.size() - 1);
    return reordered = Collections.unmodifiableList(out);
  }

  private List<Match> wallInput, reordered;
  private String[] latestSwap;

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

  boolean deepWall() {
    return d.page == Page.HOME && d.mode == 1 && selected(d.list()) >= d.library.capacity();
  }

  void startWall() {
    if (deepWall()) selectHero(d.list().get(0).key);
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
    Collections.sort(
        out, (a, b) -> Integer.compare(d.desk.order(a, clock), d.desk.order(b, clock)));
    railSource = all;
    railHero = heroKey;
    return railGames = Collections.unmodifiableList(out);
  }

  private List<Match> railSource, railGames;
  private String railHero;
  private long clock;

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

  void reconcile(long now) {
    clock = now;
    railSource = null;
    List<Match> all = d.homeGames();
    Match main = d.boards.match(heroKey);
    if (main == null
        || !d.home.includes(main.league)
        || !d.interacted && d.page == Page.HOME && d.mode != 2) {
      String next = all.isEmpty() ? "" : homeList().get(0).key;
      if (!all.isEmpty() && !d.interacted && d.mode == 0) {
        Match best = all.get(0);
        for (Match candidate : all)
          if (d.desk.order(candidate, now) < d.desk.order(best, now)) best = candidate;
        next = best.key;
      }
      if (!next.equals(heroKey)) {
        if (d.page == Page.HOME && d.action == WATCH) d.video.available("");
        d.action = 0;
      }
      heroKey = next;
    }
    if (all.size() < 2) rail = false;
    if (rail) {
      Match other = d.boards.match(railKey);
      if (other == null || !d.home.includes(other.league) || heroKey.equals(railKey))
        railKey = others().get(0).key;
    }
    if (d.page == Page.SCHEDULE || d.page == Page.FOLLOWING) {
      if (d.page == Page.SCHEDULE) {
        if (!d.filterFocus && d.timeline.bar < 0) d.timeline.autoSelect = false;
        if (rowKey.isEmpty() || d.timeline.autoSelect) rowKey = d.timeline.nearest(now);
      }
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

  static boolean scheduleFailed(Deck d) {
    if (d.timeline.period != null) return d.timeline.failed > 0;
    return d.filter == 0 ? d.boards.failures() > 0 : d.boards.failed(League.ALL.get(d.filter - 1));
  }

  void input(int dx, int dy, int pg, boolean ok, long now) {
    if (d.page == Page.SCHEDULE && d.filterFocus) {
      if (dy < 0 && d.filter == 0) d.top(now);
      else if (dy != 0) {
        d.filter = clamp(d.filter + dy, League.ALL.size() + 1);
        d.timeline.autoSelect = true;
        rowKey = "";
        d.reconcile(now);
      }
      if (ok || dx > 0) {
        if (!d.list().isEmpty()) {
          d.timeline.autoSelect = false;
          d.filterFocus = false;
        } else if (ok && scheduleFailed(d)) d.retry = true;
      }
    } else if (d.list().isEmpty()) {
      if (dy < 0) d.top(now);
      else if (dx > 0 && d.filteredEmpty() && d.home.count() > 0) d.go(1, now);
      else if (ok) {
        if (d.page == Page.FOLLOWING) d.tabs.openEmptyFollowing();
        else if (d.filteredEmpty()) d.options(Page.HOME_FILTER);
        else if (d.page == Page.HOME) {
          if (d.home.pending(d.boards)) return;
          if (d.home.failed(d.boards)) d.retry = true;
          else d.go(1, now);
        } else if (scheduleFailed(d)) d.retry = true;
      }
      if (dx < 0 && d.page == Page.SCHEDULE) d.filterFocus = true;
    } else if (d.page == Page.SCHEDULE || d.page == Page.FOLLOWING || d.mode == 1) {
      List<Match> all = d.list();
      boolean schedule = d.page == Page.SCHEDULE;
      int i = selected(all), width = schedule ? 1 : 3;
      if (d.page == Page.HOME && d.library.layout != 0) {
        int size = d.library.capacity(), slot = i % size;
        if (ok && size == 3 && slot != 0) {
          Match second = all.get(i), main = all.get(i - slot);
          d.menu.start(
              Icon.LAYOUT,
              second.teamAt(0).name(d.english) + "  ·  " + second.teamAt(1).name(d.english));
          d.menu.add(Icon.INSIGHTS, d.tr("比赛详情", "Game details"), () -> d.openMatch(second));
          d.menu.add(
                      Icon.SWAP,
                      d.tr("交换主画面", "Swap with main game"),
                      () -> {
                        List<Match> latest = homeList();
                        if (i >= latest.size()
                            || !latest.get(i).key.equals(second.key)
                            || !latest.get(i - slot).key.equals(main.key)) return;
                        d.motion.swap(main.key, second.key);
                        swaps.add(new String[] {main.key, second.key});
                        if (swaps.size() > 24) swaps.remove(0);
                        heroKey = second.key;
                      })
                  .visual =
              ViewingRows.slot(slot, 0, main, d.tr("交换主画面", "Swap with main"), false);
        } else if (ok) d.openMatch(all.get(i));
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
      else if (dy < 0 && (schedule ? i == 0 : i < width)) d.top(now);
      else if (schedule && dx > 0) d.desk.tools(all.get(i), now);
      else if (ok) d.openMatch(all.get(i));
      else {
        String id = all.get(clamp(i + dy * width + (schedule ? 0 : dx) + pg * 6, all.size())).key;
        if (d.page == Page.HOME) heroKey = id;
        else rowKey = id;
      }
    } else if (inRail()) {
      List<Match> other = others();
      if (dy < 0 || other.isEmpty()) rail = false;
      else if (dy > 0) {
        d.desk.tools(current(), now);
      } else if (ok) d.openMatch(current());
      else {
        d.railReveal = now + (d.animated() ? 180 : 0);
        railKey = other.get(wrap(railIndex(other) + dx + pg * 4, other.size())).key;
      }
    } else if (dy < 0) d.top(now);
    else if (dy > 0) {
      if (d.mode == 0 && d.homeGames().size() <= 1) d.desk.schedule(now);
      else if (d.mode == 2) d.action = 2;
      else if (d.homeGames().size() > 1) {
        d.railReveal = now + (d.animated() ? 180 : 0);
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

  final List<String[]> swaps = new ArrayList<>();

  void row(String key) {
    rowKey = key;
  }
}
