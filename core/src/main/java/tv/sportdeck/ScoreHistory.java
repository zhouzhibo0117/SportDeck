package tv.sportdeck;

import java.util.*;
import tv.sportdeck.PlayerMotion.Score;

/** A bounded window of actual observations. Never shift a score's source timestamp. */
final class ScoreHistory {
  private final Map<String, Deque<Score>> scores = new LinkedHashMap<>();
  private final Map<String, Deque<Match.Detail>> details = new LinkedHashMap<>();
  // A team calendar and a main board can parse different instances of the same event.
  // Never promote the calendar response into the board's stream or redate a cached row.
  private final Map<Match, Long> independent = new WeakHashMap<>();

  void independently(Match game, long at) {
    if (at <= 0 || game == null || game.original != null || independent.containsKey(game)) return;
    independent.put(game, at);
    mark(at);
  }

  private final TreeSet<Long> deadlines = new TreeSet<>();
  private static final int MAX_ROWS = 16;

  private static <T> Deque<T> queue(Map<String, Deque<T>> values, String key, int bound) {
    Deque<T> q = values.get(key);
    if (q == null) {
      if (values.size() >= bound) values.remove(values.keySet().iterator().next());
      values.put(key, q = new ArrayDeque<>());
    }
    return q;
  }

  void remember(Match m, long at) {
    if (m == null
        || at <= 0
        || m.original != null
        || m.home.id.isEmpty()
        || m.away.id.isEmpty()
        || m.home.id.equals(m.away.id)) return;
    Deque<Score> q = queue(scores, m.key, 128);
    if (!q.isEmpty()) {
      Score last = q.getLast();
      if (at < last.at) return;
      if (!last.accepts(m)) {
        q.clear();
        details.remove(m.key);
      } else if (last.at == at) {
        if (last.match == m) return;
        q.removeLast();
      }
    }
    q.addLast(new Score(m, at));
    if (q.size() > MAX_ROWS) q.removeFirst();
    mark(at);
  }

  void copy(Match m, ScoreHistory destination) {
    Long separate = independent.get(m);
    if (separate != null) destination.independently(m, separate);
    Deque<Score> q = scores.get(m.key);
    if (q == null || q.isEmpty() || !q.getLast().accepts(m)) return;
    for (Score s : q) if (s.accepts(m)) destination.remember(s.match, s.at);
    // The player may change the delay, so preserve the original samples on both timelines.
    Deque<Match.Detail> log = details.get(m.key);
    if (log != null) for (Match.Detail d : log) destination.remember(d);
  }

  boolean has(Match m) {
    return scores.containsKey(m.key) || independent.containsKey(m);
  }

  boolean eligible(Match target, long cutoff) {
    Long separate = independent.get(target);
    if (separate != null && separate <= cutoff) return true;
    Deque<Score> q = scores.get(target.key);
    if (q != null) for (Score s : q) if (s.match == target && s.at <= cutoff) return true;
    return false;
  }

  Score snapshot(Match target, long cutoff) {
    Long separate = independent.get(target);
    if (separate != null && separate <= cutoff) return new Score(target, separate);
    Deque<Score> q = scores.get(target.key);
    if (q != null)
      for (Iterator<Score> it = q.descendingIterator(); it.hasNext(); ) {
        Score s = it.next();
        if (s.at <= cutoff && s.accepts(target)) return s;
      }
    return null;
  }

  void remember(Match.Detail next) {
    if (next.fetched <= 0) return;
    Deque<Match.Detail> q = queue(details, next.key, 8);
    if (!q.isEmpty() && next.fetched < q.getLast().fetched) return;
    if (!q.isEmpty() && next.fetched == q.getLast().fetched) q.removeLast();
    q.addLast(next);
    if (q.size() > 10) q.removeFirst();
    mark(next.fetched);
  }

  Match.Detail detail(Match game, long cutoff) {
    Deque<Match.Detail> q = details.get(game.key);
    if (q != null)
      for (Iterator<Match.Detail> it = q.descendingIterator(); it.hasNext(); ) {
        Match.Detail value = it.next();
        if (value.fetched <= cutoff && value.matches(game)) return value;
      }
    return null;
  }

  private void mark(long at) {
    deadlines.add(at);
    if (deadlines.size() > 512) deadlines.pollFirst();
  }

  boolean crossed(long from, long to) {
    if (to < from) return true;
    Long next = deadlines.higher(from);
    return next != null && next <= to;
  }
}
