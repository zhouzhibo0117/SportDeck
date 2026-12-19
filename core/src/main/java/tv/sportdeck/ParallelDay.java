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
      int h = 0, a = 0;
      for (Analysis.Play p : data.plays) {
        if (p.elapsed > time) break;
        h = p.home;
        a = p.away;
      }
      return new int[] {h, a};
    }
  }

  final List<Track> games = new ArrayList<>();
  final List<Integer> moments = new ArrayList<>();
  long changedAt;
  int elapsed, duration;
  boolean playing, showPoints;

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
    Map<String, Points> rows = new LinkedHashMap<>();
    if (!canRank()) return Collections.emptyList();
    for (Track track : games) {
      int[] score = track.at(elapsed);
      for (int i = 0; i < 2; i++) {
        Match.Team team = track.game.team(i);
        Points row = rows.get(team.id);
        if (row == null) rows.put(team.id, row = new Points(team));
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
    TreeSet<Integer> events = new TreeSet<>();
    events.add(0);
    for (Track t : games) {
      duration = Math.max(duration, t.data.duration);
      for (Analysis.Play p : t.data.plays) events.add(p.elapsed);
    }
    events.add(duration);
    moments.clear();
    moments.addAll(events);
  }

  void step(int direction) {
    playing = false;
    int index = Collections.binarySearch(moments, elapsed);
    if (index < 0) index = -index - 1 + (direction < 0 ? -1 : 0);
    else index += direction;
    elapsed = moments.get(Math.max(0, Math.min(index, moments.size() - 1)));
  }

  void play(long now) {
    if (elapsed >= duration) elapsed = 0;
    playing = !playing;
    changedAt = now;
  }

  boolean tick(long now) {
    if (!playing || now - changedAt < 700) return false;
    changedAt = now;
    elapsed = Math.min(duration, elapsed + 60000);
    if (elapsed >= duration) playing = false;
    return true;
  }
}
