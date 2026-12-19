package tv.sportdeck;

import java.util.*;

/** Remote focus and user preferences. Every selection is anchored by competition + event ID. */
public final class Deck {
  public enum Page {
    HOME,
    SCHEDULE,
    HISTORY,
    RANKINGS,
    FOLLOWING,
    STUDIO,
    DETAIL,
    SETTINGS,
    HOME_FILTER,
    HOME_LAYOUT
  }

  public enum Key {
    LEFT,
    RIGHT,
    UP,
    DOWN,
    OK,
    BACK,
    MENU,
    STAR,
    PAUSE,
    NEXT,
    PREV
  }

  static final List<Page> SECTIONS =
      Collections.unmodifiableList(
          Arrays.asList(
              Page.HOME, Page.SCHEDULE, Page.HISTORY, Page.RANKINGS, Page.FOLLOWING, Page.STUDIO));
  static final int DETAIL_TABS = 5;
  boolean profiles;
  int playerSide;
  final Directory directory = new Directory();
  final HomeCompetitions home = new HomeCompetitions();
  final Library library = new Library();
  final LiveMoments moments = new LiveMoments(this);
  final Studio studio = new Studio(this);
  final Deque<Visit> visits = new ArrayDeque<>();

  private final class Visit {
    final Studio.Screen screen = studio.screen;
    final Directory.Entry entry = directory.current, parent = directory.parent;
    final Match game = held;
    final Page base = page, from = origin;
    final boolean bar = tools, profile = profiles, navActive = navigation;
    final int savedTab = tab,
        savedExtra = extra,
        savedCol = col,
        side = playerSide,
        selected = pick;
    final boolean person;

    Visit(boolean person) {
      this.person = person;
    }

    void restore() {
      held = game;
      page = base;
      origin = from;
      tab = savedTab;
      extra = savedExtra;
      col = savedCol;
      playerSide = side;
      pick = selected;
      directory.parent = parent;
      directory.current = entry;
      tools = bar;
      profiles = profile;
      navigation = navActive;
      studio.screen = screen;
      studio.rebuild();
    }
  }

  private boolean leaveStudio(boolean person) {
    if (visits.size() >= 8) {
      message(tr("请先返回上一级", "Go back one level first"), System.currentTimeMillis());
      return false;
    }
    visits.push(new Visit(person));
    studio.close();
    directory.current = null;
    directory.parent = null;
    navigation = false;
    pick = -1;
    return true;
  }

  void visit(Match m) {
    if (!leaveStudio(false)) return;
    Match current = boards.match(m.key);
    openMatch(current == null ? m : current);
  }

  private void rememberEntry() {
    Directory.Entry entry = directory.current;
    library.remember(new Subject(entry.league, entry.team, entry.athlete));
    changed = true;
  }

  private void openDirectory(League l, Match.Team t, Match.Player p) {
    directory.open(l, t, p);
    rememberEntry();
  }

  void visit(Subject item) {
    if (!leaveStudio(true)) return;
    openDirectory(item.league, item.team, item.player);
  }

  private void restoreVisit(long now) {
    visits.pop().restore();
    reconcile(now);
  }

  boolean hasTarget(Match game) {
    Match.Detail detail = boards.details(game);
    if (detail == null || library.goals.isEmpty()) return false;
    for (Match.Side side : detail.sides)
      for (Match.Player p : side.players)
        if (library.goals.containsKey(game.league.sport() + "/p/" + p.id)) return true;
    return false;
  }

  void showWall() {
    visits.clear();
    directory.current = null;
    directory.parent = null;
    held = null;
    profiles = false;
    tools = false;
    pick = -1;
    mode = 1;
    changed = true;
    go(0, System.currentTimeMillis());
    if (!list().isEmpty()) heroKey = list().get(0).key;
  }

  public void search(String input) {
    studio.results(input);
    interacted = true;
  }

  int pick = -1;
  boolean pickTeam;

  List<Rankings.Row> rankingRows() {
    return browse.page >= browse.pages()
        ? Collections.emptyList()
        : browse.ranking.pages.get(browse.page).rows;
  }

  private void selectRow(Key key) {
    if (key == Key.BACK) {
      pick = -1;
      return;
    }
    int change = key == Key.UP ? -1 : key == Key.DOWN ? 1 : 0;
    if (page == Page.DETAIL && tab == 1) {
      Match.Detail detail = boards.details(current());
      if (detail == null) {
        pick = -1;
        return;
      }
      int column = playerSide * 2 + pick / 6;
      int lateral = key == Key.LEFT ? -1 : key == Key.RIGHT ? 1 : 0;
      column = clamp(column + lateral, 4);
      int count = Math.min(12, detail.sides[column / 2].starters.size());
      int start = (column % 2) * 6;
      if (start >= count) return;
      playerSide = column / 2;
      pick = start + clamp(pick % 6 + change, Math.min(6, count - start));
      if (key == Key.OK)
        openDirectory(
            current().league,
            current().team(playerSide),
            detail.sides[playerSide].starters.get(pick));
    } else if (page == Page.RANKINGS) {
      List<Rankings.Row> rows = rankingRows();
      if (rows.isEmpty()) {
        pick = -1;
        return;
      }
      pick = clamp(pick + change, rows.size());
      Rankings.Row selected = rows.get(pick);
      if (key == Key.RIGHT || key == Key.LEFT) pickTeam = key == Key.RIGHT;
      if (key == Key.OK)
        openDirectory(browse.league, selected.team, pickTeam ? null : selected.athlete);
    } else {
      Match.Detail info = boards.details(current());
      if (info == null) {
        pick = -1;
        return;
      }
      int index = extra % BoxScore.pages(info);
      List<Match.Player> players = BoxScore.visible(info, index);
      if (players.isEmpty()) {
        pick = -1;
        return;
      }
      pick = clamp(pick + change, players.size());
      if (key == Key.OK)
        openDirectory(
            current().league, current().team(BoxScore.side(info, index)), players.get(pick));
    }
  }

  final Set<String> profilePending = new HashSet<>();
  final Map<String, Profile> profileCache =
      new LinkedHashMap<String, Profile>(32, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Profile> e) {
          return size() > 48;
        }
      };
  public int effects;

  public boolean animated() {
    return !reduceMotion && effects == 0;
  }

  public boolean glass() {
    return effects != 2;
  }

  final Browse browse = new Browse();
  Catalog catalog;

  public static final int[] SPEEDS = {8, 15, 30};
  public final Boards boards;
  public final Set<String> favorites = new LinkedHashSet<>();
  public int mode, defaultTab, appearance, pace = 1;
  public boolean english, systemDark, reduceMotion;
  public boolean paused, interacted, retry, clearImages, changed;
  public long rotatedAt, frozenElapsed, toastUntil;
  public String toast = "";
  public Page page = Page.HOME;
  public boolean navigation, filterFocus = true, tools;
  public int nav, action, filter, tab, extra, row, col;
  private Page origin = Page.HOME, settingsOrigin = Page.HOME;
  private Studio.Screen settingsCenter;
  private String heroKey = "", rowKey = "", railKey = "";
  private Match held;
  private boolean rail;

  static final int WATCH = 10, WATCH_TOOL = 11, DEFAULT_TOOL = 5;
  static final int LAYOUT = -2, FILTER = -1, MANAGE_FOLLOWS = -4, ALERTS = -3;
  private String watchKey = "", watchRequest = "", returnWatch = "";
  private Page returnPage;

  Match videoTarget(long now) {
    if (studio.screen != null || directory.current != null || archived()) return null;
    Match m = page == Page.HOME && mode != 1 ? hero() : page == Page.DETAIL ? current() : null;
    return m != null && m.live() && boards.match(m.key) != null && !boards.stale(m, now) ? m : null;
  }

  boolean watchable(Match m, long now) {
    if (m == null || !m.live() || !m.key.equals(watchKey)) return false;
    Match target = videoTarget(now);
    return target != null && target.key.equals(m.key);
  }

  void videoAvailable(String key) {
    watchKey = key;
    if (key.isEmpty()) {
      if (action == WATCH) action = 0;
      if (page == Page.DETAIL && tools && col == WATCH_TOOL) col = 2;
    } else {
      if (key.equals(returnWatch) && page == returnPage) {
        if (page == Page.HOME) action = WATCH;
        if (page == Page.DETAIL && tools) col = WATCH_TOOL;
      }
      returnWatch = "";
    }
  }

  boolean consumeWatch(String key) {
    boolean play = !key.isEmpty() && key.equals(watchRequest);
    watchRequest = "";
    if (play) {
      returnWatch = key;
      returnPage = page;
    }
    return play;
  }

  private int nextControl(int from, int by, boolean detail, long now) {
    int left = detail ? 2 : 0, watch = detail ? WATCH_TOOL : WATCH;
    if (from == watch) return by < 0 ? left : left + 1;
    if ((from == left && by > 0 || from == left + 1 && by < 0) && watchable(current(), now))
      return watch;
    return detail ? wrap(from + by, DEFAULT_TOOL + 1) : from + by;
  }

  public Deck(Boards boards) {
    this.boards = boards;
  }

  public boolean dark() {
    return appearance == 2 || appearance == 0 && systemDark;
  }

  public String tr(String cn, String en) {
    return english ? en : cn;
  }

  public int seconds() {
    return SPEEDS[pace];
  }

  public boolean inRail() {
    return rail && mode == 0;
  }

  public boolean auto() {
    return page == Page.HOME && mode == 2 && studio.screen == null && directory.current == null;
  }

  public boolean favorite(Match m) {
    return m != null && favorites.contains(m.key);
  }

  public List<Match> list() {
    if (page == Page.HOME) return homeList();
    if (page == Page.HISTORY) return browse.results;
    if (page == Page.RANKINGS) return Collections.emptyList();
    if (page != Page.FOLLOWING && (page != Page.SCHEDULE || filter == 0)) return boards.games();
    List<Match> out = new ArrayList<>();
    if (page == Page.SCHEDULE) return boards.games(League.ALL.get(filter - 1));
    for (Match m : boards.games()) {
      if (favorite(m) || library.match(m)) out.add(m);
    }
    return out;
  }

  List<Match> homeGames() {
    return home.games(boards.games());
  }

  private List<Match> homeList() {
    List<Match> games = homeGames();
    return mode == 1 ? library.wall(games) : games;
  }

  boolean filteredEmpty() {
    return page == Page.HOME
        && !home.all()
        && homeGames().isEmpty()
        && !home.pending(boards)
        && !home.failed(boards);
  }

  public Match hero() {
    return at(homeList(), heroKey);
  }

  public Match current() {
    if (page == Page.HISTORY) return browse.current();
    if (page == Page.RANKINGS) return null;
    if (page == Page.DETAIL) return held;
    if (page == Page.HOME && inRail()) return at(others(), railKey);
    if (page == Page.FOLLOWING || page == Page.SCHEDULE) return at(list(), rowKey);
    return hero();
  }

  public List<Match> others() {
    List<Match> all = homeGames();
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
    return index(list, page == Page.HOME ? heroKey : rowKey);
  }

  int railIndex(List<Match> list) {
    return index(list, railKey);
  }

  private static int wrap(int i, int n) {
    return n <= 0 ? 0 : (i % n + n) % n;
  }

  private static int clamp(int i, int n) {
    return Math.max(0, Math.min(i, n - 1));
  }

  public void reconcile(long now) {
    List<Match> all = homeGames();
    Match main = boards.match(heroKey);
    if (main == null
        || !home.includes(main.league)
        || !interacted && page == Page.HOME && mode != 2) {
      String next = all.isEmpty() ? "" : homeList().get(0).key;
      if (!next.equals(heroKey)) action = 0;
      heroKey = next;
    }
    if (all.size() < 2) rail = false;
    if (rail) {
      Match other = boards.match(railKey);
      if (other == null || !home.includes(other.league) || heroKey.equals(railKey))
        railKey = others().get(0).key;
    }
    if (page == Page.SCHEDULE || page == Page.FOLLOWING) {
      Match selected = at(list(), rowKey);
      rowKey = selected == null ? "" : selected.key;
    }
    if (held != null && origin != Page.HISTORY && boards.match(held.key) != null)
      held = boards.match(held.key);
    if (rotatedAt == 0) rotatedAt = now;
    if (studio.screen != null) studio.rebuild();
  }

  public double progress(long now) {
    return Math.min(
        1,
        Math.max(
            0, (paused || navigation ? frozenElapsed : now - rotatedAt) / (seconds() * 1000.0)));
  }

  public void tick(long now) {
    if (studio.replaying() && studio.replay.tick(now)) rotatedAt = now;
    if (auto() && !paused && !navigation && progress(now) >= 1) {
      Match next = moments.next(now);
      if (next != null) heroKey = next.key;
      action = 0;
      resetTime(now);
    }
  }

  public void pause(long now) {
    if (!auto()) return;
    if (paused) rotatedAt = now - frozenElapsed;
    else frozenElapsed = Math.max(0, now - rotatedAt);
    paused = !paused;
  }

  void setLayout(int value, long now) {
    if (mode == value) return;
    mode = value;
    action = 0;
    rail = false;
    paused = reduceMotion;
    resetTime(now);
  }

  private void resetTime(long now) {
    rotatedAt = now;
    frozenElapsed = 0;
  }

  private void moveHero(int by, long now) {
    List<Match> all = homeGames();
    if (all.isEmpty()) return;
    heroKey = all.get(wrap(index(all, heroKey) + by, all.size())).key;
    action = 0;
    railKey = "";
    resetTime(now);
  }

  private void favoriteToggle(Match m, long now) {
    if (m == null) return;
    if (favorite(m)) favorites.remove(m.key);
    else {
      if (favorites.size() == 128) favorites.remove(favorites.iterator().next());
      favorites.add(m.key);
    }
    changed = true;
    message(favorite(m) ? tr("已关注本场", "Following game") : tr("已取消关注", "Game unfollowed"), now);
  }

  public void message(String value, long now) {
    toast = value;
    toastUntil = now + 1700;
  }

  private void options(Page destination) {
    settingsOrigin = page;
    page = destination;
    navigation = false;
    row = 0;
    if (page == Page.HOME_FILTER) home.start();
    else col = ViewerOptions.at(this).choice(this);
    tools = false;
  }

  private void navigation(int dx, int dy, boolean ok, long now) {
    if (page == Page.FOLLOWING && nav < 0) {
      if (dx != 0) nav = dx > 0 ? ALERTS : MANAGE_FOLLOWS;
      if (dy < 0) nav = SECTIONS.indexOf(page);
      if (dy > 0) navigation = false;
      if (ok) studio.open(nav == ALERTS ? Studio.View.UPDATES : Studio.View.FOLLOW);
      return;
    }
    int first = page == Page.HOME ? LAYOUT : 0;
    if (dx != 0) nav = first + wrap(nav - first + dx, SECTIONS.size() + 1 - first);
    if (ok) {
      if (nav == FILTER) options(Page.HOME_FILTER);
      else if (nav == LAYOUT) options(Page.HOME_LAYOUT);
      else go(nav, now);
    }
    if (dy > 0) {
      if (page == Page.FOLLOWING) nav = MANAGE_FOLLOWS;
      else {
        navigation = false;
        resetTime(now);
      }
    }
  }

  private void go(int n, long now) {
    if (n == SECTIONS.size()) {
      options(Page.SETTINGS);
      return;
    }
    Page destination = SECTIONS.get(n);
    if (destination == Page.STUDIO) {
      navigation = false;
      studio.root();
      return;
    }
    if ((destination == Page.HISTORY || destination == Page.RANKINGS) && destination != page) {
      League from =
          page == Page.HISTORY || page == Page.RANKINGS
              ? browse.league
              : page == Page.SCHEDULE && filter > 0
                  ? League.ALL.get(filter - 1)
                  : current() != null ? current().league : League.ALL.get(0);
      browse.enter(from, now, destination == Page.HISTORY);
      if (destination == Page.HISTORY) browse.suggestWeek(boards.games(), now);
    }
    page = destination;
    nav = n;
    navigation = false;
    action = 0;
    rail = false;
    filterFocus = true;
    if (page == Page.HOME) resetTime(now);
    if (n == 1) filter = 0;
    rowKey = "";
    reconcile(now);
  }

  private void openMatch(Match m) {
    if (m == null) {
      retry = true;
      return;
    }
    origin = page;
    held = m;
    page = Page.DETAIL;
    tools = false;
    profiles = false;
    tab = defaultTab;
    extra = 0;
    navigation = false;
  }

  boolean archived() {
    return page == Page.DETAIL
        && (origin == Page.HISTORY
            || held != null && boards.match(held.key) == null && held.state == Match.State.FINAL);
  }

  int infoCount(Match m) {
    Match.Detail d = boards.details(m);
    if (d == null) return 1;
    if (tab == 2) return Math.max(1, d.pairs());
    if (tab == 1
        && !m.nba()
        && m.state != Match.State.PRE
        && (Formation.positions(d.sides[0]) != null || Formation.positions(d.sides[1]) != null))
      return 2;
    if (tab == 3) return m.scored() ? 2 : 1;
    if (tab == 4 && m.state != Match.State.PRE) return BoxScore.pages(d);
    if (tab != 0 || m.state == Match.State.PRE) return 1;
    return m.nba() ? 2 : Math.max(1, (d.events.size() + 4) / 5);
  }

  private void top(long now) {
    if (auto() && !paused) frozenElapsed = Math.max(0, now - rotatedAt);
    nav = page == Page.FOLLOWING ? MANAGE_FOLLOWS : SECTIONS.indexOf(page);
    navigation = true;
  }

  private boolean back(long now) {
    if (ViewerOptions.active(page) || page == Page.HOME_FILTER) {
      page = settingsOrigin;
      navigation = false;
      if (settingsCenter != null) {
        studio.screen = settingsCenter;
        settingsCenter = null;
        studio.rebuild();
      }
      resetTime(now);
    } else if (page == Page.DETAIL && profiles) {
      profiles = false;
      tools = false;
    } else if (page == Page.DETAIL) {
      if (!visits.isEmpty() && !visits.peek().person) {
        restoreVisit(now);
        return true;
      }
      page = origin;
      tools = false;
      held = null;
      resetTime(now);
    } else if ((page == Page.HISTORY || page == Page.RANKINGS)
        && !navigation
        && browse.focus != Browse.Focus.LEAGUE) {
      browse.focus =
          browse.focus == Browse.Focus.RESULTS ? Browse.Focus.OPTIONS : Browse.Focus.LEAGUE;
    } else if (page == Page.FOLLOWING && navigation) navigation = false;
    else if (page != Page.HOME) go(0, now);
    else if (rail || action != 0 || navigation) {
      if (navigation) resetTime(now);
      rail = false;
      action = 0;
      navigation = false;
    } else return false;
    reconcile(now);
    return true;
  }

  /** False at the root lets Android close the activity. */
  public boolean input(Key key, long now) {
    returnWatch = "";
    interacted = true;
    if (studio.atRoot() && navigation) {
      if (key == Key.LEFT || key == Key.RIGHT)
        nav = wrap(nav + (key == Key.RIGHT ? 1 : -1), SECTIONS.size() + 1);
      if (key == Key.BACK || key == Key.DOWN) navigation = false;
      if (key == Key.OK || key == Key.MENU) {
        int target = key == Key.MENU ? SECTIONS.size() : nav;
        navigation = false;
        if (target != SECTIONS.indexOf(Page.STUDIO)) {
          if (target == SECTIONS.size()) settingsCenter = studio.screen;
          studio.close();
          go(target, now);
        }
      }
      return true;
    }
    if (studio.screen != null) {
      studio.input(key, now);
      return true;
    }
    if (directory.current != null) {
      Directory.Entry e = directory.current;
      if (key == Key.STAR) {
        Subject subject = new Subject(e.league, e.team, e.athlete);
        studio.toggle(subject);
        message(library.has(subject) ? tr("已关注", "Following") : tr("已取消关注", "Unfollowed"), now);
        return true;
      }
      if (key == Key.OK && e.tab == 0) {
        studio.root();
        return true;
      }
      directory.input(key);
      if (directory.current != null && directory.current != e) rememberEntry();
      if (directory.current == null && !visits.isEmpty() && visits.peek().person) restoreVisit(now);
      return true;
    }
    if (pick >= 0) {
      selectRow(key);
      return true;
    }
    if (key == Key.BACK) return back(now);
    if (key == Key.MENU) {
      if (ViewerOptions.active(page) || page == Page.HOME_FILTER) return back(now);
      options(Page.SETTINGS);
      return true;
    }
    if (key == Key.STAR && !ViewerOptions.active(page) && page != Page.HOME_FILTER) {
      favoriteToggle(current(), now);
      reconcile(now);
      return true;
    }
    if (key == Key.PAUSE) {
      pause(now);
      return true;
    }
    int dx = key == Key.LEFT ? -1 : key == Key.RIGHT ? 1 : 0,
        dy = key == Key.UP ? -1 : key == Key.DOWN ? 1 : 0;
    boolean ok = key == Key.OK;
    int pg = key == Key.NEXT ? 1 : key == Key.PREV ? -1 : 0;
    if (page == Page.HOME_FILTER) {
      if (!ok) home.move(dx, dy);
      else if (home.cursor == HomeCompetitions.DONE) return back(now);
      else {
        home.toggle();
        if (home.cursor == HomeCompetitions.ALL) {
          heroKey = "";
          rail = false;
        }
        changed = true;
        reconcile(now);
      }
    } else if (ViewerOptions.active(page)) {
      ViewerOptions.input(this, dx, dy, ok, now);
    } else if (page == Page.DETAIL) {
      if (tools) {
        if (dx != 0) col = nextControl(col, dx, true, now);
        if (dy > 0) tools = false;
        if (ok) {
          if (col == 0) return back(now);
          if (col == DEFAULT_TOOL) {
            defaultTab = tab;
            changed = true;
            message(tr("单场默认页 · ", "Default tab · ") + Painter.tabLabel(this, tab), now);
          } else if (col == WATCH_TOOL) {
            if (watchable(current(), now)) watchRequest = current().key;
          } else if (col == 4) studio.root();
          else if (col == 3) favoriteToggle(current(), now);
          else openDirectory(current().league, current().team(col - 1), null);
        }
      } else if (ok
          && tab == 1
          && !current().nba()
          && current().state != Match.State.PRE
          && boards.details(current()) != null) {
        Match.Detail detail = boards.details(current());
        playerSide = detail.sides[0].starters.isEmpty() ? 1 : 0;
        if (!detail.sides[playerSide].starters.isEmpty()) {
          pick = 0;
          extra = infoCount(current()) - 1;
        }
      } else if (ok && tab == 4 && extra % infoCount(current()) >= 2) {
        pick = 0;
      } else if (profiles && dx != 0) {
        Match.Detail info = boards.details(current());
        if (info != null && info.player(1 - playerSide, extra) != null) playerSide = 1 - playerSide;
      } else if (ok
          && tab == 2
          && boards.details(current()) != null
          && boards.details(current()).pairs() > 0) {
        Match.Detail info = boards.details(current());
        if (!profiles) {
          profiles = true;
          playerSide = info.player(0, extra) == null ? 1 : 0;
        } else {
          if (info.player(playerSide, extra) == null) playerSide = 1 - playerSide;
          openDirectory(
              current().league, current().team(playerSide), info.player(playerSide, extra));
        }
      } else if (dy < 0 && (tab == 4 || tab == 3 || profiles) && extra > 0) extra--;
      else if (dy < 0) {
        tools = true;
        col = 1;
      } else if (dx != 0) {
        profiles = false;
        tab = wrap(tab + dx, DETAIL_TABS);
        extra = 0;
      } else if (ok || dy > 0 || pg != 0)
        extra = wrap(extra + (pg < 0 ? -1 : 1), infoCount(current()));
    } else if (navigation) {
      navigation(dx, dy, ok, now);
    } else if (page == Page.HISTORY || page == Page.RANKINGS) {
      League previous = browse.league;
      if (page == Page.HISTORY && browse.focus == Browse.Focus.RESULTS && ok && current() != null)
        openMatch(current());
      else if (page == Page.RANKINGS
          && browse.focus == Browse.Focus.RESULTS
          && ok
          && !rankingRows().isEmpty()) {
        pick = 0;
        pickTeam = false;
      } else if (browse.move(page == Page.HISTORY, dx, dy, pg, ok, now)) top(now);
      if (page == Page.HISTORY && previous != browse.league)
        browse.suggestWeek(boards.games(), now);
    } else if (page == Page.SCHEDULE && filterFocus) {
      if (dy < 0 && filter == 0) top(now);
      else if (dy != 0) {
        filter = clamp(filter + dy, League.ALL.size() + 1);
        rowKey = "";
        reconcile(now);
      }
      if (ok || dx > 0) {
        if (!list().isEmpty()) filterFocus = false;
        else retry = true;
      }
    } else if (list().isEmpty()) {
      if (dy < 0) top(now);
      else if (ok) {
        if (page == Page.FOLLOWING) go(0, now);
        else if (filteredEmpty()) options(Page.HOME_FILTER);
        else retry = true;
      }
      if (dx < 0 && page == Page.SCHEDULE) filterFocus = true;
    } else if (page == Page.SCHEDULE || page == Page.FOLLOWING || mode == 1) {
      List<Match> all = list();
      boolean schedule = page == Page.SCHEDULE;
      int i = selected(all), width = schedule ? 1 : 3;
      if (page == Page.HOME && library.layout != 0) {
        int size = library.capacity(), slot = i % size;
        if (ok) openMatch(all.get(i));
        else if (dy < 0 && (size == 2 || slot < 2)) top(now);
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
        return true;
      }
      if (schedule && dx < 0) filterFocus = true;
      else if (dy < 0 && (schedule ? i == 0 : i % 6 < width)) top(now);
      else if (ok) openMatch(all.get(i));
      else {
        String id = all.get(clamp(i + dy * width + (schedule ? 0 : dx) + pg * 6, all.size())).key;
        if (page == Page.HOME) heroKey = id;
        else rowKey = id;
      }
    } else if (inRail()) {
      List<Match> other = others();
      if (dy < 0 || other.isEmpty()) rail = false;
      else if (ok) openMatch(current());
      else railKey = other.get(wrap(railIndex(other) + dx + pg * 4, other.size())).key;
    } else if (dy < 0) top(now);
    else if (dy > 0) {
      if (mode == 2) action = 2;
      else if (homeGames().size() > 1) {
        rail = true;
        railKey = at(others(), railKey).key;
      }
    } else if (ok) {
      if (action == 0) openMatch(hero());
      else if (action == WATCH) {
        if (watchable(hero(), now)) watchRequest = hero().key;
      } else if (action == 1) favoriteToggle(hero(), now);
      else pause(now);
    } else if (pg != 0) moveHero(pg, now);
    else if (dx != 0) {
      int next = nextControl(action, dx, false, now);
      if (next == WATCH) action = WATCH;
      else if (next < 0 || next > (mode == 2 ? 2 : 1)) moveHero(dx, now);
      else action = next;
    }
    return true;
  }
}
