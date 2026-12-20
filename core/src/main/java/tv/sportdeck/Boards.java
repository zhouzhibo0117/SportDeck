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

  public void replace(League league, List<Match> data, long at) {
    Long previous = times.get(league);
    if (previous != null && previous > at && !pending.contains(league) && !failed.contains(league))
      return;
    buckets.put(league, data);
    times.put(league, at);
    failed.remove(league);
    pending.remove(league);
    lastSuccess = Math.max(lastSuccess, at);
    rebuild();
  }

  public void recent(List<Match> data) {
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
  }

  boolean mergeDetail(Match.Detail d) {
    Match.Detail previous = details.get(d.key);
    if (previous != null && previous.fetched > d.fetched) return false;
    details.put(d.key, d);
    if (d.key.equals(detailError)) detailError = "";
    return true;
  }

  public Match.Detail details(Match m) {
    return m == null ? null : details.get(m.key);
  }
}
