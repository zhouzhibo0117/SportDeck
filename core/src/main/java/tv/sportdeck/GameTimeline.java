package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;

import java.util.*;

/** One chronological list for all match states. Historical responses never write to Boards. */
final class GameTimeline {
  private final Deck d;
  int bar = -1, pending, failed;
  long received;
  boolean retry, autoSelect, followingOnly;
  final Set<League> failures = EnumSet.noneOf(League.class);
  League retryOne;
  private String original = "";
  String wanted = "";
  private final Map<String, Match> redirects = new HashMap<>();
  GamePeriod period;
  private boolean followWeek = true;
  private Visit parent;
  private int fromNav;
  private List<Match> board, rows = Collections.emptyList();
  private final EnumMap<League, List<Match>> loaded = new EnumMap<>(League.class);
  private int shownFilter = -1;
  static final Icon[] ICONS = {
    Icon.CLOCK, Icon.LEFT, Icon.RIGHT, Icon.CALENDAR, Icon.SEARCH, Icon.CLOCK, Icon.FILTER
  };
  static final int[] EDGES = {88, 254, 408, 562, 761, 901, 1058, 1190};

  GameTimeline(Deck deck) {
    d = deck;
  }

  String label(int index) {
    switch (index) {
      case 0:
        return d.tr("本周", "This week");
      case 1:
      case 2:
        boolean back = index == 1;
        if (period != null && period.unit == GamePeriod.Unit.NIGHT)
          return back ? d.tr("前一晚", "Prev night") : d.tr("后一晚", "Next night");
        if (period != null && period.unit == GamePeriod.Unit.DAY)
          return back ? d.tr("前一天", "Prev day") : d.tr("后一天", "Next day");
        if (period != null && period.unit == GamePeriod.Unit.MONTH)
          return back ? d.tr("上个月", "Prev mo.") : d.tr("下个月", "Next mo.");
        return back ? d.tr("上周", "Prev wk") : d.tr("下周", "Next wk");
      case 3:
        return d.tr("选择日期", "Go to date");
      case 5:
        return d.tr("看球夜", "Evening");
      case 6:
        return followingOnly ? d.tr("已筛选", "Filtered") : d.tr("筛选", "Filter");
      default:
        return d.tr("搜索", "Search");
    }
  }

  League league() {
    if (d.filter > 0) return League.ALL.get(d.filter - 1);
    Match game = d.current();
    return game == null ? League.NBA : game.league;
  }

  void ensure(long now) {
    if (period == null || followWeek && !period.contains(now)) change(GamePeriod.week(now), true);
    else if (!period.zone.equals(TimeZone.getDefault().getID())) {
      GamePeriod local = GamePeriod.date(period.key);
      change(
          period.unit == GamePeriod.Unit.WEEK
              ? GamePeriod.week(local.start)
              : period.unit == GamePeriod.Unit.NIGHT ? GamePeriod.night(local.end - 1) : local,
          followWeek);
    }
  }

  private void change(GamePeriod next, boolean automatic) {
    wanted = original = "";
    followWeek = automatic;
    autoSelect = true;
    period = next;
    loaded.clear();
    board = null;
    failures.clear();
    retryOne = null;
    pending = failed = 0;
    received = 0;
    retry = false;
  }

  void jump(League league, String date, long now) {
    if (d.page != SCHEDULE || d.studio.screen != null) {
      parent = new Visit(d, false);
      fromNav = d.nav;
      d.studio.close();
      d.directory.current = d.directory.parent = null;
      d.pick = -1;
      d.page = SCHEDULE;
      d.nav = 0;
    }
    d.navigation = false;
    d.filter = league == null ? 0 : league.position() + 1;
    change(GamePeriod.date(date), false);
    d.filterFocus = true;
    bar = 3;
    d.restoreRow("", now);
  }

  void leave() {
    parent = null;
    bar = -1;
    followingOnly = false;
    wanted = original = "";
    board = null;
  }

  private boolean back(long now) {
    if (parent == null) return false;
    Visit origin = parent;
    leave();
    d.nav = fromNav;
    origin.restore(d);
    d.reconcile(now);
    return true;
  }

  static Match latest(Deck d, Match selection) {
    Match dated = ViewerPlayback.original(selection);
    if (dated == null) return null;
    Match board = d.boards.match(dated.key);
    if (board == null
        || preferDate(dated, board)
        || !dated.home.id.equals(board.home.id)
        || !dated.away.id.equals(board.away.id)) return dated;
    return board;
  }

  private static boolean preferDate(Match dated, Match current) {
    return dated != null
        && (current == null
            || !dated.home.id.isEmpty()
                && !dated.away.id.isEmpty()
                && dated.home.id.equals(current.home.id)
                && dated.away.id.equals(current.away.id)
                && (dated.state == Match.State.FINAL && current.state != Match.State.FINAL
                    || dated.live() && current.state == Match.State.PRE));
  }

  static int boundary(List<Match> games, long now) {
    for (int i = 0; i < games.size(); i++)
      if (games.get(i).live() || games.get(i).start > now) return i;
    return games.size();
  }

  void publish(League league, List<Match> games, long at) {
    loaded.put(league, games);
    for (Match m : games) if (m.league == league) d.library.playback.sampleQuery(m, at);
    if (!wanted.isEmpty() && d.page == SCHEDULE && !d.navigation && d.filterFocus && bar == 3) {
      for (Match m : games)
        if (m.key.equals(wanted) && m.league == league && period.contains(m.start)) {
          wanted = "";
          board = null;
          autoSelect = false;
          d.restoreRow(m.key, at);
          d.openMatch(m);
          break;
        }
    }
    received = Math.max(at, received);
    board = null;
  }

  List<Match> list() {
    List<Match> source =
        d.filter == 0 ? d.boards.games() : d.boards.games(League.ALL.get(d.filter - 1));
    List<Match> visible = ViewerPlayback.games(d);
    if (board == visible && shownFilter == d.filter) return rows;
    board = visible;
    shownFilter = d.filter;
    Map<String, Match> games = new HashMap<>();
    for (Map.Entry<League, List<Match>> group : loaded.entrySet()) {
      League l = group.getKey();
      if (d.filter != 0 && d.filter != l.position() + 1) continue;
      for (Match m : group.getValue())
        if (m.league == l && period.contains(m.start)) games.put(m.key, m);
    }
    for (Match m : source) {
      Match result = games.get(m.key);
      if (preferDate(result, m)) continue;
      if (period == null || period.contains(m.start)) games.put(m.key, m);
      else games.remove(m.key);
    }
    redirects.clear();
    if (period != null) {
      for (Boards.Move move : d.boards.moves.values()) {
        Match before = move.before, after = d.boards.match(before.key);
        if (after == null
            || !after.home.id.equals(before.home.id)
            || !after.away.id.equals(before.away.id)
            || after.start == before.start
            || !period.contains(before.start)
            || period.contains(after.start)
            || d.filter != 0 && before.league != league()) continue;
        games.put(before.key, before);
        redirects.put(before.key, after);
      }
    }
    ArrayList<Match> sorted = new ArrayList<>();
    for (Match m : games.values())
      if (!followingOnly || d.favorite(m) || d.library.match(m))
        sorted.add(ViewerPlayback.visible(d, m));
    Collections.sort(
        sorted,
        (a, b) -> a.start == b.start ? a.key.compareTo(b.key) : Long.compare(a.start, b.start));
    return rows = Collections.unmodifiableList(sorted);
  }

  String nearest(long now) {
    List<Match> games = list();
    if (games.isEmpty()) return "";
    if (period == null || !period.contains(now)) return games.get(0).key;
    for (Match game : games) if (game.live()) return game.key;
    Match best = games.get(0);
    for (Match game : games)
      if (Math.abs(game.start - now) < Math.abs(best.start - now)) best = game;
    return best.key;
  }

  // A local date can have no timed events even when the score archive has that edition.
  int archiveYear() {
    if (period == null || d.filter == 0 || pending > 0 || failed > 0 || received == 0) return 0;
    int year = Integer.parseInt(period.key.substring(0, 4));
    int month = Integer.parseInt(period.key.substring(4, 6));
    if (FootballEuro.covers(league(), year) && month >= 5 && month <= 7) return year;
    if (league() == League.NBA
        && year >= NbaPlayoffs.FIRST
        && year <= 2008
        && month >= 4
        && month <= 6) return year;
    return 0;
  }

  // A quiet competition may have its next match or last result many weeks away.
  Match nearby() {
    if (period == null || d.filter == 0 || pending > 0 || failed > 0 || received == 0) return null;
    Match best = null;
    long gap = Long.MAX_VALUE;
    for (Match m : d.boards.games(league())) {
      if (m.start == 0 || period.contains(m.start)) continue;
      long distance = m.start < period.start ? period.start - m.start : m.start - period.end;
      if (distance < gap) {
        best = m;
        gap = distance;
      }
    }
    return best;
  }

  boolean input(Deck.Key k, long now) {
    if (d.page != SCHEDULE) return false;
    wanted = "";
    if (k == BACK && (d.filterFocus || bar >= 0) && back(now)) return true;
    if (bar < 0) {
      if (!d.filterFocus && (k == OK || k == RIGHT)) {
        Match after = moved(d.current());
        if (after != null) {
          change(GamePeriod.week(after.start), false);
          autoSelect = false;
          d.restoreRow(after.key, now);
          return true;
        }
      }
      if (!d.filterFocus) autoSelect = false;
      if (k == UP && (d.filterFocus ? d.filter == 0 : d.selected(d.list()) == 0)
          || k == RIGHT && d.filterFocus && d.list().isEmpty()) {
        bar = 0;
        return true;
      }
      if (k == OK && d.filterFocus && failed > 0) {
        retry = true;
        return true;
      }
      if (k == OK && d.filterFocus && d.list().isEmpty()) {
        if (followingOnly) {
          toggleFollow(now);
          return true;
        }
        int archived = archiveYear();
        if (archived != 0) {
          BracketView.open(d.studio, league(), archived, BracketView.ROUNDS, "");
          return true;
        }
        Match game = nearby();
        if (game != null) {
          change(GamePeriod.week(game.start), false);
          autoSelect = false;
          d.restoreRow(game.key, now);
          d.filterFocus = false;
        }
        return true;
      }
      return false;
    }
    if (k == MENU) return false;
    if (k == LEFT || k == RIGHT) {
      bar = Deck.clamp(bar + (k == LEFT ? -1 : 1), ICONS.length);
    } else if (k == UP || k == BACK) {
      bar = -1;
      d.top(now);
    } else if (k == DOWN) {
      d.filterFocus = bar == 0 || d.list().isEmpty();
      if (!d.filterFocus) autoSelect = false;
      bar = -1;
    } else if (k == NEXT || k == PREV || k == OK && (bar == 1 || bar == 2)) {
      change(period.next(k == PREV || k == OK && bar == 1 ? -1 : 1), false);
      d.restoreRow("", now);
    } else if (k == OK) {
      if (bar == 0) {
        if (period.unit != GamePeriod.Unit.WEEK || !period.contains(now)) {
          change(GamePeriod.week(now), true);
          d.restoreRow("", now);
        } else followWeek = true;
        bar = -1;
        d.filterFocus = true;
      } else if (bar == 3) new DatePicker(d, d.filter == 0 ? null : league(), now).year();
      else if (bar == 5) eveningMenu(now);
      else if (bar == 6) filters(now);
      else d.studio.wantsKeyboard = true;
    }
    return true;
  }

  Match moved(Match row) {
    return row == null ? null : redirects.get(row.key);
  }

  void eveningMenu(long now) {
    GamePeriod current = GamePeriod.night(now);
    d.menu.start(Icon.CLOCK, d.tr("看球夜 · 当地时间", "Evening · local time"));
    for (int i = -1; i <= 1; i++) {
      GamePeriod window = current.next(i);
      String name =
          i == -1
              ? d.tr("昨晚", "Last night")
              : i == 0 ? d.tr("今晚", "Tonight") : d.tr("明晚", "Tomorrow night");
      d.menu.add(name, () -> showPeriod(window, now)).detail(window.label(d.english));
    }
    d.menu.cursor = 1;
    d.menu.add(
        Icon.CLOCK, d.tr("回到现在", "Jump to now"), () -> showPeriod(GamePeriod.week(now), now));
  }

  void showPeriod(GamePeriod window, long now) {
    change(window, window.unit == GamePeriod.Unit.WEEK && window.contains(now));
    bar = window.unit == GamePeriod.Unit.NIGHT ? 5 : 0;
    d.restoreRow("", now);
  }

  void changedFollows() {
    if (followingOnly) board = null;
  }

  void toggleFollow(long now) {
    Match current = d.current();
    if (!followingOnly) original = current == null ? "" : current.key;
    followingOnly = !followingOnly;
    board = null;
    autoSelect = false;
    d.restoreRow(original, now);
  }

  private void filters(long now) {
    d.menu.start(Icon.FILTER, d.tr("本次赛程", "This schedule"));
    d.menu
        .add(Icon.STAR, d.tr("只看关注", "Only following"), () -> toggleFollow(now))
        .current(followingOnly);
    d.menu.add(
        Icon.CLOCK, d.tr("回到现在", "Jump to now"), () -> showPeriod(GamePeriod.week(now), now));
    d.menu.add(Icon.CALENDAR, d.tr("下个比赛日", "Next known matchday"), () -> nextDay(now));
    if (failed > 0) {
      d.menu.add(Icon.SYNC, d.tr("重试失败的赛事", "Retry failed competitions"), () -> retry = true);
      if (pending == 0)
        for (League l : failures)
          d.menu
              .add(
                  Icon.SYNC,
                  d.tr("重试 ", "Retry ") + l.label(d.english),
                  () -> {
                    retryOne = l;
                    retry = true;
                  })
              .league(l);
    }
  }

  Collection<Match> known() {
    Map<String, Match> all = new LinkedHashMap<>();
    for (List<Match> batch : loaded.values()) for (Match m : batch) all.put(m.key, m);
    for (Match m : d.boards.games()) all.put(m.key, m);
    return all.values();
  }

  void nextDay(long now) {
    Match first = null;
    long start =
        GamePeriod.date(Dates.format(period.contains(now) ? now : period.start, "yyyyMMdd")).end;
    for (Match m : known())
      if (m.start >= start
          && (first == null || m.start < first.start)
          && (d.filter == 0 || m.league == league())
          && (!followingOnly || d.favorite(m) || d.library.match(m))) first = m;
    if (first == null) d.message(d.tr("已加载的赛程中没有更晚日期", "No later day loaded"), now);
    else showPeriod(GamePeriod.date(Dates.format(first.start, "yyyyMMdd")), now);
  }

  String progress() {
    int total = d.filter == 0 ? League.ALL.size() : 1;
    return pending > 0
        ? d.tr("正在查", "Loading") + "  " + Math.max(0, total - pending - failed) + " / " + total
        : d.tr("待重试 ", "Retry ") + failed + " / " + total;
  }

  void controls(SpokenControls c) {
    for (int i = 0; i < ICONS.length; i++) {
      int index = i;
      c.button(
          label(i) + (period == null ? "" : "  " + period.label(d.english)),
          EDGES[i],
          174,
          EDGES[i + 1] - EDGES[i] - 8,
          66,
          bar == i,
          () -> {
            d.navigation = false;
            bar = index;
          });
      c.identify("games/time/" + i);
    }
  }
}
