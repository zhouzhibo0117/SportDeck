package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;

import java.util.*;

/** One chronological list for all match states. Historical responses never write to Boards. */
final class GameTimeline {
  private final Deck d;
  int bar = -1, pending, failed;
  long received;
  boolean retry, autoSelect;
  GamePeriod period;
  private boolean followWeek = true;
  private Visit parent;
  private int fromNav;
  private List<Match> board, rows = Collections.emptyList();
  private final EnumMap<League, List<Match>> loaded = new EnumMap<>(League.class);
  private int shownFilter = -1;
  static final Icon[] ICONS = {Icon.CLOCK, Icon.LEFT, Icon.RIGHT, Icon.CALENDAR, Icon.SEARCH};
  static final int[] EDGES = {88, 273, 439, 605, 825, 994};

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
        if (period != null && period.unit == GamePeriod.Unit.DAY)
          return back ? d.tr("前一天", "Prev day") : d.tr("后一天", "Next day");
        if (period != null && period.unit == GamePeriod.Unit.MONTH)
          return back ? d.tr("上个月", "Prev mo.") : d.tr("下个月", "Next mo.");
        return back ? d.tr("上周", "Prev wk") : d.tr("下周", "Next wk");
      case 3:
        return d.tr("选择日期", "Go to date");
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
          period.unit == GamePeriod.Unit.WEEK ? GamePeriod.week(local.start) : local, followWeek);
    }
  }

  private void change(GamePeriod next, boolean automatic) {
    followWeek = automatic;
    autoSelect = true;
    period = next;
    loaded.clear();
    board = null;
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
      d.nav = 1;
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

  void publish(League league, List<Match> games, long at) {
    loaded.put(league, games);
    received = Math.max(at, received);
    board = null;
  }

  List<Match> list() {
    List<Match> source =
        d.filter == 0 ? d.boards.games() : d.boards.games(League.ALL.get(d.filter - 1));
    if (board == source && shownFilter == d.filter) return rows;
    board = source;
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
      if (result != null
          && (result.state == Match.State.FINAL && m.state != Match.State.FINAL
              || result.live() && m.state == Match.State.PRE)) continue;
      if (period == null || period.contains(m.start)) games.put(m.key, m);
      else games.remove(m.key);
    }
    ArrayList<Match> sorted = new ArrayList<>(games.values());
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
    for (Match game : games) if (game.start >= now) return game.key;
    return games.get(games.size() - 1).key;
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
    if (k == BACK && (d.filterFocus || bar >= 0) && back(now)) return true;
    if (bar < 0) {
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
      else d.studio.wantsKeyboard = true;
    }
    return true;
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
