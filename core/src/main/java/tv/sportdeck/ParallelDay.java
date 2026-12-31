package tv.sportdeck;

import java.util.*;

/** Historical replay is a separate clock. It cannot mutate live boards or emit alerts. */
final class ParallelDay {
  static final class Track {
    final Match game;
    final Analysis data;

    Track(Match m, Analysis a) {
      game = m;
      data = a;
    }

    int[] at(long time) {
      return at(time, Integer.MAX_VALUE);
    }

    int[] at(long time, int allowed) {
      int h = 0, a = 0;
      for (Analysis.Play p : data.plays) {
        if (p.elapsed > time || p.elapsed == time && allowed-- <= 0) break;
        h = p.home;
        a = p.away;
      }
      return new int[] {h, a};
    }
  }

  final List<Track> games = new ArrayList<>();
  final List<Integer> moments = new ArrayList<>();
  private int cursor;
  private final List<Track> owners = new ArrayList<>();

  private int position() {
    if (cursor >= 0 && cursor < moments.size() && moments.get(cursor) == elapsed) return cursor;
    int pos = Collections.binarySearch(moments, elapsed);
    if (pos < 0) return -pos - 2;
    while (pos + 1 < moments.size() && moments.get(pos + 1) == elapsed) pos++;
    return pos;
  }

  int ordinal(Track track) {
    int p = position(), n = 0;
    for (int i = p; i >= 0 && moments.get(i) == elapsed; i--) if (owners.get(i) == track) n++;
    return n;
  }

  int[] score(Track track) {
    return track.at(elapsed, ordinal(track));
  }

  Track nextTrack() {
    int n = position() + 1;
    return n < owners.size() ? owners.get(n) : null;
  }

  long changedAt;
  int elapsed, duration;
  boolean playing, showPoints, demo;

  static final class Points {
    final Match.Team team;
    int points, scored, allowed;

    Points(Match.Team team) {
      this.team = team;
    }

    int differential() {
      return scored - allowed;
    }
  }

  boolean canRank() {
    if (games.size() < 2) return false;
    for (Track track : games) if (track.game.nba()) return false;
    return true;
  }

  List<Points> standings() {
    return standings(elapsed);
  }

  List<Points> standings(int when) {
    Map<String, Points> rows = new LinkedHashMap<>();
    if (!canRank()) return Collections.emptyList();
    for (Track track : games) {
      int[] score = when == elapsed ? score(track) : track.at(when);
      for (int i = 0; i < 2; i++) {
        Match.Team team = track.game.team(i);
        Points row = rows.get(team.id);
        if (row == null) {
          rows.put(team.id, row = new Points(team));
          if (demo) row.points = i == 0 ? 70 : 40;
        }
        row.scored += score[i];
        row.allowed += score[1 - i];
        row.points += score[i] > score[1 - i] ? 3 : score[i] == score[1 - i] ? 1 : 0;
      }
    }
    List<Points> ranked = new ArrayList<>(rows.values());
    Collections.sort(
        ranked,
        (a, b) ->
            a.points != b.points
                ? b.points - a.points
                : a.differential() != b.differential()
                    ? b.differential() - a.differential()
                    : b.scored - a.scored);
    return ranked;
  }

  int index(String key) {
    for (int i = 0; i < games.size(); i++) if (games.get(i).game.key.equals(key)) return i;
    return -1;
  }

  boolean canAdd(Deck d, Match m) {
    return m != null
        && m.state == Match.State.FINAL
        && index(m.key) < 0
        && games.size() < 4
        && !ViewerPlayback.hidden(d, m);
  }

  boolean masked(Deck d) {
    for (Track track : games) if (ViewerPlayback.hidden(d, track.game)) return true;
    return false;
  }

  boolean toggle(Match m, Match.Detail detail) {
    int i = index(m.key);
    if (i >= 0) games.remove(i);
    else {
      if (m.state != Match.State.FINAL
          || games.size() >= 4
          || detail == null
          || !detail.key.equals(m.key)
          || !detail.analysis.complete) return false;
      games.add(new Track(m, detail.analysis));
    }
    reset();
    return true;
  }

  void reset() {
    elapsed = 0;
    playing = showPoints = false;
    duration = 0;
    TreeMap<Integer, List<Track>> events = new TreeMap<>();
    for (Track t : games) {
      duration = Math.max(duration, t.data.duration);
      for (Analysis.Play p : t.data.plays) {
        duration = Math.max(duration, p.elapsed);
        if (!events.containsKey(p.elapsed)) events.put(p.elapsed, new ArrayList<>());
        events.get(p.elapsed).add(t);
      }
    }
    cursor = 0;
    owners.clear();
    moments.clear();
    moments.add(0);
    owners.add(null);
    for (Map.Entry<Integer, List<Track>> entry : events.entrySet())
      for (Track t : entry.getValue()) {
        moments.add(entry.getKey());
        owners.add(t);
      }
    if (moments.get(moments.size() - 1) < duration) {
      moments.add(duration);
      owners.add(null);
    }
  }

  void move(Deck d, int direction) {
    if (!masked(d)) {
      step(direction);
      return;
    }
    playing = false;
    cursor = -1;
    elapsed = Math.max(0, Math.min(duration, elapsed + direction * 60000));
  }

  void step(int direction) {
    playing = false;
    if (moments.isEmpty()) return;
    int p = position();
    if (direction < 0 && p >= 0 && moments.get(p) < elapsed) p++;
    cursor = Math.max(0, Math.min(p + direction, moments.size() - 1));
    elapsed = moments.get(cursor);
  }

  void play(long now) {
    if (elapsed >= duration && nextTrack() == null) elapsed = cursor = 0;
    playing = !playing;
    changedAt = now;
  }

  boolean tick(long now) {
    if (!playing || now - changedAt < 700) return false;
    changedAt = now;
    cursor = -1;
    elapsed = Math.min(duration, elapsed + 60000);
    if (elapsed >= duration) playing = false;
    return true;
  }

  static int rank(List<Points> rows, String id) {
    for (int i = 0; i < rows.size(); i++)
      if (rows.get(i).team.id.equals(id)) {
        Points row = rows.get(i);
        for (Points other : rows)
          if (other != row
              && row.points == other.points
              && row.differential() == other.differential()
              && row.scored == other.scored) return 0;
        return i + 1;
      }
    return -1;
  }

  List<Points> previous() {
    int p = position();
    if (p > 0 && owners.get(p) == null) p--;
    if (p <= 0) return standings(-1);
    int saved = cursor, time = elapsed;
    cursor = p - 1;
    elapsed = moments.get(cursor);
    try {
      return standings();
    } finally {
      cursor = saved;
      elapsed = time;
    }
  }

  String change(List<Points> rows, List<Points> previous, String id, boolean en) {
    int n = rank(rows, id), p = rank(previous, id);
    return n == 0
        ? (en ? "Tied" : "并列")
        : p < 1 || n == p ? "" : (p > n ? "↑" : "↓") + Math.abs(p - n);
  }

  String displayClock(Track track, boolean en) {
    for (int i = position() + 1; i < moments.size() && moments.get(i) == elapsed; i++) {
      if (owners.get(i) == track) {
        int skip = ordinal(track);
        for (Analysis.Play play : track.data.plays)
          if (play.elapsed == elapsed && skip-- == 0)
            return play.clock.isEmpty() ? elapsed / 60000 + "′" : play.clock;
      }
    }
    return clock(track, elapsed, en);
  }

  static String clock(Track track, int at, boolean en) {
    if (at >= track.data.duration) return en ? "Final" : "完场";
    if (!track.game.nba()) return at / 60000 + "′";
    int quarter = at / 720000 + 1;
    if (quarter > 4) quarter = 5 + (at - 2880000) / 300000;
    int seconds = (GameClock.end(quarter) - at) / 1000;
    return LeadPlot.label(quarter)
        + String.format(Locale.US, "  %d:%02d", seconds / 60, seconds % 60);
  }
}
