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
  boolean profiles, shooting;
  int leadPeriod;
  int playerSide;
  final Directory directory = new Directory();
  final HomeCompetitions home = new HomeCompetitions();
  final Library library = new Library();
  final LiveMoments moments = new LiveMoments(this);
  final BrowseActions shortcuts;
  final TabNavigation tabs = new TabNavigation(this);
  final About about = new About();
  final StoragePanel cache = new StoragePanel();
  final QuickMenu menu = new QuickMenu();
  final Studio studio = new Studio(this);
  final Deque<Visit> visits = new ArrayDeque<>();

  private boolean leaveStudio(boolean person) {
    if (visits.size() >= 8) {
      message(tr("先返回上一级", "Go back one level"), System.currentTimeMillis());
      return false;
    }
    visits.push(new Visit(this, person));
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

  void rememberEntry() {
    Directory.Entry entry = directory.current;
    library.remember(new Subject(entry.league, entry.team, entry.athlete));
    changed = true;
  }

  void openDirectory(League l, Match.Team t, Match.Player p) {
    directory.open(l, t, p);
    rememberEntry();
  }

  void visit(Subject item) {
    if (!leaveStudio(true)) return;
    openDirectory(item.league, item.team, item.player);
  }

  void restoreVisit(long now) {
    visits.pop().restore(this);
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

  int previousMode = -1;

  int homeMode() {
    return previousMode < 0 ? mode : previousMode;
  }

  void showWall() {
    visits.clear();
    directory.current = null;
    directory.parent = null;
    held = null;
    profiles = false;
    tools = false;
    pick = -1;
    previousMode = homeMode();
    mode = 1;
    go(0, System.currentTimeMillis());
    if (!list().isEmpty()) cursor.selectHero(list().get(0).key);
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
  int previewMode;
  public int mode, defaultTab, appearance, pace = 1;
  public boolean english, systemDark, reduceMotion;
  public boolean paused, interacted, retry, clearImages, changed;
  long railReveal;
  public long rotatedAt, frozenElapsed, toastUntil;
  public String toast = "";
  public Page page = Page.HOME;
  public boolean navigation, filterFocus = true, tools;
  public int nav, action, filter, tab, extra, row, col;
  Page origin = Page.HOME, settingsOrigin = Page.HOME;
  private Studio.Screen settingsCenter;
  Match held;
  static final int WATCH = 10, WATCH_TOOL = 11, DEFAULT_TOOL = 5;
  static final int LAYOUT = -2, FILTER = -1, MANAGE_FOLLOWS = -4, ALERTS = -3;
  final MatchChoices choices = new MatchChoices(this);
  final VideoFocus video = new VideoFocus(this);
  final DetailControls detailControls = new DetailControls(this);
  private final BoardCursor cursor = new BoardCursor(this);

  public Deck(Boards boards) {
    this.boards = boards;
    shortcuts = new BrowseActions(this);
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
    return cursor.inRail();
  }

  public boolean auto() {
    return page == Page.HOME && mode == 2 && studio.screen == null && directory.current == null;
  }

  public boolean favorite(Match m) {
    return m != null && favorites.contains(m.key);
  }

  public List<Match> list() {
    if (page == Page.HOME) return cursor.homeList();
    if (page == Page.HISTORY) return browse.results;
    if (page == Page.RANKINGS) return Collections.emptyList();
    if (page != Page.FOLLOWING && (page != Page.SCHEDULE || filter == 0)) return boards.games();
    if (page == Page.SCHEDULE) return boards.games(League.ALL.get(filter - 1));
    List<Match> out = new ArrayList<>();
    for (Match m : boards.games()) {
      if (favorite(m) || library.match(m)) out.add(m);
    }
    return out;
  }

  List<Match> homeGames() {
    return home.games(boards.games());
  }

  boolean filteredEmpty() {
    return page == Page.HOME
        && !home.all()
        && homeGames().isEmpty()
        && !home.pending(boards)
        && !home.failed(boards);
  }

  public Match hero() {
    return cursor.hero();
  }

  public Match current() {
    if (page == Page.HISTORY) return browse.current();
    if (page == Page.RANKINGS) return null;
    if (page == Page.DETAIL) return held;
    return cursor.current();
  }

  public List<Match> others() {
    return cursor.others();
  }

  int selected(List<Match> all) {
    return cursor.selected(all);
  }

  int railIndex(List<Match> all) {
    return cursor.railIndex(all);
  }

  static int wrap(int i, int n) {
    return n <= 0 ? 0 : (i % n + n) % n;
  }

  static int clamp(int i, int n) {
    return Math.max(0, Math.min(i, n - 1));
  }

  public void reconcile(long now) {
    cursor.reconcile();
    detailControls.restorePlayer();
    if (held != null && origin != Page.HISTORY && boards.match(held.key) != null)
      held = boards.match(held.key);
    if (rotatedAt == 0) rotatedAt = now;
    if (studio.screen != null) studio.rebuild();
  }

  long rotationElapsed(long now) {
    return Math.max(
        0,
        Math.min(
            seconds() * 1000L,
            paused || navigation || auto() && action != 0 ? frozenElapsed : now - rotatedAt));
  }

  public double progress(long now) {
    return rotationElapsed(now) / (seconds() * 1000.0);
  }

  public void tick(long now) {
    if (page == Page.HOME_FILTER) home.expire(now);
    if (studio.replaying() && studio.replay.tick(now)) rotatedAt = now;
    if (auto() && !paused && !navigation && !menu.active() && action == 0 && progress(now) >= 1) {
      Match next = moments.next(now);
      if (next != null) cursor.selectHero(next.key);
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
    previousMode = -1;
    cursor.swaps.clear();
    if (mode == value) return;
    mode = value;
    action = 0;
    cursor.leaveRail();
    paused = reduceMotion;
    resetTime(now);
  }

  void resetTime(long now) {
    rotatedAt = now;
    frozenElapsed = 0;
  }

  void favoriteToggle(Match m, long now) {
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

  void restoreRow(String key, long now) {
    cursor.row(key);
    reconcile(now);
  }

  void suspendCenter() {
    settingsCenter = studio.screen;
    studio.close();
  }

  void options(Page destination) {
    tabs.optionsOpened();
    settingsOrigin = page;
    page = destination;
    navigation = false;
    row = 0;
    if (page == Page.HOME_FILTER) home.start();
    else if (page == Page.HOME_LAYOUT) col = previewMode = homeMode();
    else col = ViewerOptions.at(this).choice(this);
    tools = false;
  }

  void go(int n, long now) {
    if (n == SECTIONS.size()) {
      options(Page.SETTINGS);
      return;
    }
    Page destination = SECTIONS.get(n);
    if (destination == Page.STUDIO) {
      navigation = false;
      studio.root();
      studio.screen.fromTab = true;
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
    if (destination != Page.HOME && previousMode >= 0) {
      mode = previousMode;
      previousMode = -1;
    }
    if (destination != Page.HOME) cursor.swaps.clear();
    page = destination;
    nav = n;
    navigation = false;
    action = 0;
    cursor.leaveRail();
    filterFocus = true;
    if (page == Page.HOME) resetTime(now);
    if (n == 1) filter = 0;
    cursor.clearRow();
    reconcile(now);
  }

  void openMatch(Match m) {
    if (m == null) {
      retry = true;
      return;
    }
    origin = page;
    held = m;
    page = Page.DETAIL;
    tools = false;
    profiles = false;
    shooting = false;
    detailControls.periods = false;
    leadPeriod = 0;
    choices.reset(m);
    detailControls.focusEvents = false;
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
    return detailControls.infoCount(m);
  }

  void top(long now) {
    tabs.top(now);
    if (page == Page.FOLLOWING && !studio.atRoot()) nav = MANAGE_FOLLOWS;
  }

  boolean back(long now) {
    if (page == Page.DETAIL && detailControls.focusEvents && !tools) {
      detailControls.exitEvents();
      return true;
    }
    if (about.isOpen()) return about.input(Key.BACK);
    if (video.service.back(this)) return true;
    if (ViewerOptions.active(page) || page == Page.HOME_FILTER) {
      page = settingsOrigin;
      tabs.optionsClosed();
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
    } else if (page == Page.SCHEDULE && !filterFocus) filterFocus = true;
    else if (page != Page.HOME) tabs.top(now);
    else if (cursor.railActive() || action != 0 || navigation) {
      if (navigation || auto()) resetTime(now);
      cursor.leaveRail();
      action = 0;
      navigation = false;
    } else return false;
    reconcile(now);
    return true;
  }

  /** False at the root lets Android close the activity. */
  public boolean input(Key key, long now) {
    if (menu.active()) {
      menu.input(key);
      return true;
    }
    if (about.isOpen()) return about.input(key);
    if (video.guard(key, now)) return true;
    video.onInput();
    interacted = true;
    if (navigation && (studio.screen == null || studio.atRoot()) && directory.current == null) {
      tabs.input(key, now);
      return true;
    }
    if (studio.atRoot() && studio.screen.fromTab && key == Key.BACK) {
      tabs.top(now);
      return true;
    }
    if (studio.screen != null) {
      studio.input(key, now);
      return true;
    }
    if (directory.current != null) {
      return new ArchiveTools(this, directory.current).input(key, now);
    }
    if (shortcuts.input(key, now)) return true;
    if (pick >= 0) {
      detailControls.selectRow(key, now);
      detailControls.savePlayer();
      return true;
    }
    if (page == Page.DETAIL && detailControls.periods && detailControls.period(key)) return true;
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
        home.toggle(now);
        if (home.cursor == HomeCompetitions.ALL) {
          cursor.selectHero("");
          cursor.leaveRail();
        }
        changed = true;
        reconcile(now);
      }
    } else if (ViewerOptions.active(page)) {
      ViewerOptions.input(this, dx, dy, ok, now);
    } else if (page == Page.DETAIL) {
      boolean handled = detailControls.input(dx, dy, pg, ok, now);
      detailControls.savePlayer();
      return handled;
    } else if (page == Page.HISTORY || page == Page.RANKINGS) {
      shortcuts.move(dx, dy, pg, ok, now);
    } else {
      int before = action;
      if (auto() && before == 0 && !paused) frozenElapsed = rotationElapsed(now);
      cursor.input(dx, dy, pg, ok, now);
      if (auto() && action == 0 && before != 0 && !paused)
        rotatedAt = now - Math.min(frozenElapsed, seconds() * 1000L - 1200);
    }
    return true;
  }

  public void largeRankings(boolean value) {
    shortcuts.largeRankings(value);
  }

  public boolean largeRankings() {
    return browse.large;
  }

  void focusHero(int n) {
    navigation = false;
    cursor.leaveRail();
    action = n;
  }

  void focusGame(Match m) {
    navigation = false;
    filterFocus = false;
    if (page == Page.HISTORY) {
      browse.focus = Browse.Focus.RESULTS;
      browse.selected = m.key;
    } else if (page == Page.HOME) cursor.selectHero(m.key);
    else cursor.row(m.key);
  }
}
