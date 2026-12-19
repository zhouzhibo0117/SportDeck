package tv.sportdeck;

import java.util.*;

/** State of the two on-demand sections. A date query never changes the live scoreboard. */
final class Browse {
  enum Focus {
    LEAGUE,
    OPTIONS,
    RESULTS
  }

  Focus focus = Focus.LEAGUE;
  League league = League.ALL.get(0);
  int weeksAgo, metricIndex, page;
  HistoryWeek week;
  Rankings ranking;
  List<Match> results = Collections.emptyList();
  String selected = "";
  int pending, failed;
  long received;
  boolean retry;
  private boolean pickedWeek;

  Rankings.Metric metric() {
    return Rankings.Metric.forLeague(league).get(metricIndex);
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

  void reset() {
    results = Collections.emptyList();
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
    if (next == weeksAgo) return;
    HistoryWeek value = new HistoryWeek(now, next);
    if (value.end <= 0) return;
    pickedWeek = true;
    weeksAgo = next;
    week = value;
    reset();
    focus = Focus.OPTIONS;
  }

  void publish(List<Match> list, long at) {
    results = Collections.unmodifiableList(new ArrayList<>(list));
    if (!results.isEmpty()) selected = current().key;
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
