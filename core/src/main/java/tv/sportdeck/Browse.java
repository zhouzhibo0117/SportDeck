package tv.sportdeck;

import java.util.*;

/** Schedule and result queries have their own date cursor. */
final class Browse {
  enum Focus {
    LEAGUE,
    OPTIONS,
    RESULTS
  }

  Focus focus = Focus.LEAGUE;
  League league = League.ALL.get(0);
  int weeksAgo, metricIndex, page, shortcut;
  static final int DRAW = 1, SEASON = 2, ROUNDS = 3;

  static String shortcutLabel(int option, boolean en) {
    if (option == SEASON) return en ? "Season" : "按赛季";
    if (option == ROUNDS) return en ? "Rounds" : "按轮次";
    return en ? "Bracket" : "对阵图";
  }

  HistoryWeek week;
  Rankings ranking;
  List<Match> results = Collections.emptyList();
  String selected = "", day = "";
  int pending, failed;
  long received;
  boolean retry, large, more;
  final Map<String, Integer> positions = new HashMap<>();
  private boolean pickedWeek;

  Rankings.Metric metric() {
    return Rankings.Metric.forLeague(league).get(metricIndex);
  }

  /** A refresh can reorder the selection across pages or remove it entirely. */
  void replaceRanking(Deck deck, Rankings updated, long at) {
    Rankings.Row anchor = null;
    if (deck.pick >= 0 && page < pages()) {
      List<Rankings.Row> rows = ranking.pages.get(page).rows;
      if (deck.pick < rows.size()) anchor = rows.get(deck.pick);
    }
    ranking = large ? updated.resize(6) : updated;
    received = at;
    page = Math.max(0, Math.min(page, pages() - 1));
    if (pages() == 0) {
      if (focus == Focus.RESULTS) focus = Focus.OPTIONS;
      deck.pick = -1;
      deck.pickTeam = false;
      return;
    }
    if (deck.pick < 0) return;
    if (anchor != null) {
      for (int i = 0; i < pages(); i++) {
        List<Rankings.Row> rows = ranking.pages.get(i).rows;
        for (int j = 0; j < rows.size(); j++) {
          Rankings.Row row = rows.get(j);
          if (!anchor.team.id.equals(row.team.id)) continue;
          if (ranking.metric == Rankings.Metric.TABLE
              ? anchor.team.id.isEmpty()
              : anchor.athlete == null
                  || row.athlete == null
                  || anchor.athlete.id.isEmpty()
                  || !anchor.athlete.id.equals(row.athlete.id)) continue;
          page = i;
          deck.pick = j;
          return;
        }
      }
    }
    deck.pick = -1;
    deck.pickTeam = false;
  }

  boolean hasGroups() {
    if (page < 0 || page >= pages() || ranking.metric != Rankings.Metric.TABLE) return false;
    String group = ranking.pages.get(page).group;
    if (group.isEmpty()) return false;
    for (Rankings.Page other : ranking.pages)
      if (!other.group.isEmpty() && !other.group.equals(group)) return true;
    return false;
  }

  boolean datesOnOk() {
    return failed == 0;
  }

  boolean hasExtraColumns() {
    return large && pages() > 0 && (league.basketball() || metric() == Rankings.Metric.TABLE);
  }

  int index() {
    for (int i = 0; i < results.size(); i++) if (results.get(i).key.equals(selected)) return i;
    return 0;
  }

  Match current() {
    return results.isEmpty() ? null : results.get(index());
  }

  int pages() {
    return ranking == null ? 0 : ranking.pages.size();
  }

  boolean hasRows(boolean history) {
    return history ? !results.isEmpty() : pages() > 0;
  }

  /** Restore only view state and published snapshots. Requests belong to BrowseEngine. */
  void copyFrom(Browse saved) {
    reset();
    focus = saved.focus;
    league = saved.league;
    weeksAgo = saved.weeksAgo;
    pickedWeek = saved.pickedWeek;
    week = saved.week;
    day = saved.day;
    metricIndex = saved.metricIndex;
    shortcut = saved.shortcut;
    ranking = saved.ranking;
    if (ranking != null && large != saved.large) ranking = ranking.resize(large ? 6 : 8);
    page = Math.min(saved.page, Math.max(0, pages() - 1));
    more = large && saved.more;
    if (large == saved.large) positions.putAll(saved.positions);
    results = saved.results;
    selected = saved.selected;
    received = saved.received;
  }

  void reset() {
    shortcut = 0;
    day = "";
    results = Collections.emptyList();
    more = false;
    positions.clear();
    selected = "";
    page = 0;
    ranking = null;
    received = 0;
    failed = 0;
    pending = 0;
    retry = false;
  }

  void enter(League from, long now, boolean history) {
    league = from;
    pickedWeek = false;
    weeksAgo = metricIndex = 0;
    focus = Focus.LEAGUE;
    if (history) week = new HistoryWeek(now, 0);
    reset();
  }

  /** In the off-season a cup can have its latest known result months ago. */
  void suggestWeek(List<Match> slate, long now) {
    if (pickedWeek) return;
    long latest = 0;
    for (Match m : slate)
      if (m.league == league && m.state == Match.State.FINAL && m.start <= now)
        latest = Math.max(latest, m.start);
    week = new HistoryWeek(now, 0);
    weeksAgo = 0;
    if (latest > 0 && latest < week.start) {
      weeksAgo = (int) ((week.end - 1 - latest) / (7L * 86400000));
      week = new HistoryWeek(now, weeksAgo);
      if (latest < week.start) week = new HistoryWeek(now, ++weeksAgo);
      else if (latest >= week.end) week = new HistoryWeek(now, --weeksAgo);
    }
  }

  void changeWeek(int delta, long now) {
    // Calendar math avoids shifting by an hour on daylight-saving boundaries.
    int next = Math.max(0, weeksAgo + delta);
    if (next == weeksAgo && day.isEmpty()) return;
    HistoryWeek value = new HistoryWeek(now, next);
    if (value.end <= 0) return;
    pickedWeek = true;
    weeksAgo = next;
    week = value;
    reset();
    focus = Focus.OPTIONS;
  }

  void chooseDay(int index, long stamp, long now) {
    changeWeek(index - weeksAgo, now);
    reset();
    pickedWeek = true;
    day = Dates.format(stamp, "yyyyMMdd");
    focus = Focus.OPTIONS;
  }

  void publish(List<Match> list, long at) {
    results = Collections.unmodifiableList(new ArrayList<>(list));
    if (!results.isEmpty()) selected = current().key;
    else if (focus == Focus.RESULTS) focus = Focus.OPTIONS;
    received = at;
  }

  /** True requests focus on the top-level navigation. Opening a match is handled by Deck. */
  boolean move(boolean history, int dx, int dy, int pg, boolean ok, long now) {
    if (pg != 0 && history && focus != Focus.RESULTS) {
      changeWeek(-4 * pg, now);
      return false;
    }
    if (pg != 0 && !history && pages() > 0) {
      page = Math.max(0, Math.min(pages() - 1, page + pg));
      focus = Focus.RESULTS;
      return false;
    }
    if (focus == Focus.LEAGUE) {
      int index = league.position();
      if (dy < 0 && index == 0) return true;
      if (dy != 0 && index + dy < League.ALL.size()) {
        league = League.ALL.get(index + dy);
        metricIndex = 0;
        reset();
      }
      if (ok && failed > 0) retry = true;
      else if (ok && hasRows(history)) focus = Focus.RESULTS;
      else if (dx > 0 || ok) focus = Focus.OPTIONS;
    } else if (focus == Focus.OPTIONS) {
      if (dy < 0) return true;
      if (dx != 0) {
        if (history) changeWeek(-dx, now);
        else {
          int count = Rankings.Metric.forLeague(league).size();
          if (dx < 0 && metricIndex == 0) {
            focus = Focus.LEAGUE;
            return false;
          }
          metricIndex = (metricIndex + dx + count) % count;
          reset();
        }
      }
      if (ok || dy > 0) {
        if (ok && failed > 0) {
          retry = true;
          return false;
        }
        if (hasRows(history)) focus = Focus.RESULTS;
        else if (ok && pending == 0) retry = true;
      }
    } else if (history) {
      int i = index();
      if (dx < 0) focus = Focus.LEAGUE;
      else if (dy < 0 && i == 0) focus = Focus.OPTIONS;
      else if (!results.isEmpty())
        selected = results.get(Math.max(0, Math.min(i + dy + pg * 6, results.size() - 1))).key;
    } else {
      if (dx < 0) focus = Focus.LEAGUE;
      else if (dy < 0 && page == 0) focus = Focus.OPTIONS;
      else if (pages() > 0)
        page = ok ? (page + 1) % pages() : Math.max(0, Math.min(pages() - 1, page + dy + dx));
    }
    return false;
  }
}
