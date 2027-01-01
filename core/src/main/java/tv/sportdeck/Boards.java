package tv.sportdeck;

import java.util.*;

/** Only the UI thread publishes snapshots. A failed source cannot erase a different league. */
public final class Boards {
  private final EnumMap<League, List<Match>> buckets = new EnumMap<>(League.class);
  private final EnumMap<League, Long> times = new EnumMap<>(League.class);
  private final EnumSet<League> failed = EnumSet.noneOf(League.class);
  private final EnumSet<League> pending = EnumSet.allOf(League.class);
  private List<Match> yesterday = Collections.emptyList();
  private List<Match> games = Collections.emptyList();
  private final EnumMap<League, List<Match>> byLeague = new EnumMap<>(League.class);

  List<Match> games(League l) {
    List<Match> games = byLeague.get(l);
    return games == null ? Collections.emptyList() : games;
  }

  private final Map<String, Match> byKey = new HashMap<>();
  private final Map<String, Match.Detail> details =
      new LinkedHashMap<String, Match.Detail>(12, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Match.Detail> e) {
          return size() > 8;
        }
      };
  ViewerPlayback viewer;
  public long lastSuccess;
  public String detailError = "";

  public boolean restore(List<Feed.Saved> snapshots) {
    boolean changed = false;
    for (Feed.Saved item : snapshots) {
      // A network result, including a fresh empty slate, always wins a race with storage.
      if (buckets.containsKey(item.league)) continue;
      buckets.put(item.league, item.games);
      times.put(item.league, item.fetched);
      changed = true;
    }
    if (changed) rebuild();
    return changed;
  }

  /** Keep a short redirect when the same two teams are rescheduled under the same event ID. */
  static final class Move {
    final Match before;

    Move(Match before) {
      this.before = before;
    }
  }

  final Map<String, Move> moves = new LinkedHashMap<>();

  public void replace(League league, List<Match> data, long at) {
    Long previous = times.get(league);
    if (previous != null && previous > at && !pending.contains(league) && !failed.contains(league))
      return;
    for (Match next : data) {
      Match old = byKey.get(next.key);
      if (old == null
          || old.start <= 0
          || next.start <= 0
          || old.start == next.start
          || old.state != Match.State.PRE && old.state != Match.State.POSTPONED
          || next.state != Match.State.PRE
          || old.home.id.isEmpty()
          || old.away.id.isEmpty()
          || !old.home.id.equals(next.home.id)
          || !old.away.id.equals(next.away.id)) continue;
      if (!moves.containsKey(next.key)) moves.put(next.key, new Move(old));
      if (moves.get(next.key).before.start == next.start) moves.remove(next.key);
      if (moves.size() > 64) moves.remove(moves.keySet().iterator().next());
    }
    buckets.put(league, data);
    times.put(league, at);
    failed.remove(league);
    pending.remove(league);
    lastSuccess = Math.max(lastSuccess, at);
    rebuild();
  }

  private long yesterdayAt;

  public void recent(List<Match> data) {
    recent(data, 0);
  }

  void recent(List<Match> data, long received) {
    if (received < yesterdayAt) return;
    yesterdayAt = received;
    List<Match> finals = new ArrayList<>();
    for (Match m : data) if (m.league == League.NBA && m.state == Match.State.FINAL) finals.add(m);
    yesterday = finals;
    rebuild();
  }

  private void rebuild() {
    byKey.clear();
    for (Match m : yesterday) byKey.put(m.key, m);
    for (List<Match> list : buckets.values()) for (Match m : list) byKey.put(m.key, m);
    ArrayList<Match> sorted = new ArrayList<>(byKey.values());
    Collections.sort(sorted, Refresh.ORDER);
    games = Collections.unmodifiableList(sorted);
    byLeague.clear();
    for (Match m : sorted) {
      List<Match> list = byLeague.get(m.league);
      if (list == null) byLeague.put(m.league, list = new ArrayList<>());
      list.add(m);
    }
    for (Map.Entry<League, List<Match>> item : byLeague.entrySet())
      item.setValue(Collections.unmodifiableList(item.getValue()));
  }

  public void fail(League league) {
    failed.add(league);
    pending.remove(league);
  }

  boolean pending(League league) {
    return pending.contains(league);
  }

  public boolean pending() {
    return !pending.isEmpty();
  }

  public int failures() {
    return failed.size();
  }

  public boolean failed(League league) {
    return failed.contains(league);
  }

  long observedAt(Match m) {
    m = ViewerPlayback.original(m);
    if (m == null) return 0;
    List<Match> current = buckets.get(m.league);
    if (current != null && current.contains(m)) return fetched(m.league);
    return m.league == League.NBA && yesterday.contains(m) ? yesterdayAt : 0;
  }

  public long fetched(League l) {
    Long v = times.get(l);
    return v == null ? 0 : v;
  }

  public boolean stale(Match m, long now) {
    return failed.contains(m.league)
        || pending.contains(m.league)
        || Refresh.stale(m, fetched(m.league), now);
  }

  public Match match(String id) {
    return byKey.get(id);
  }

  public List<Match> games() {
    return games;
  }

  public void put(Match.Detail d) {
    details.put(d.key, d);
    if (viewer != null && viewer.delay > 0) viewer.history.remember(d);
  }

  boolean mergeDetail(Match.Detail d) {
    Match.Detail previous = details.get(d.key);
    if (previous != null && previous.fetched > d.fetched) return false;
    details.put(d.key, d);
    if (viewer != null && viewer.delay > 0) viewer.history.remember(d);
    if (d.key.equals(detailError)) detailError = "";
    return true;
  }

  public Match.Detail details(Match m) {
    if (m == null) return null;
    Match.Detail current = details.get(m.key);
    if (viewer != null) return viewer.detail(m, current);
    return current != null && current.matches(m) ? current : null;
  }
}
