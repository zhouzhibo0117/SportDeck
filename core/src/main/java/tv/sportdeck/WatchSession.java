package tv.sportdeck;

import java.util.*;
import tv.sportdeck.PlayerMotion.Score;

/** One player surface. Checking a proposed game never changes the playing identity. */
final class WatchSession {
  final ViewerPlayback viewer;
  final Catalog names;
  final List<Score> others;
  final ScoreHistory history = new ScoreHistory();
  Score current;
  String previous = "";
  private Score checking;
  private final Map<String, String> chosenFeeds = new HashMap<>();
  private boolean closed;
  private int request;
  int delay;
  private long manualAt;

  WatchSession(Deck d, Match initial, long fetched) {
    viewer = d.library.playback;
    names = d.catalog;
    delay = viewer.delay;
    current = new Score(raw(d, initial), fetched);
    others = PlayerMotion.companions(d, initial);
    copy(d, current);
    for (int i = 0; i < others.size(); i++) {
      Score s = others.get(i);
      Score raw = new Score(raw(d, s.match), s.at);
      others.set(i, raw);
      copy(d, raw);
    }
  }

  private static Match raw(Deck d, Match m) {
    return GameTimeline.latest(d, m);
  }

  private void copy(Deck d, Score s) {
    viewer.history.copy(s.match, history);
    history.remember(s.match, s.at);
    if (s.accepts(d.boards.match(s.match.key))) {
      Match.Detail cached = d.boards.details(s.match);
      if (cached != null) history.remember(cached);
    }
  }

  Score display(Score s, long now) {
    if (viewer.protectedScore(s.match)) return null;
    // Kickoff is already public. Only a score needs to wait for an eligible observation.
    if (delay == 0 || s.match.state == Match.State.PRE) return s;
    return history.snapshot(s.match, now - delay * 1000L);
  }

  Match.Detail stats(long now) {
    Score visible = display(current, now);
    if (visible == null || visible.match.state == Match.State.PRE) return null;
    return history.detail(visible.match, now - delay * 1000L);
  }

  boolean receive(Score requested, Match.Detail update) {
    if (closed
        || update == null
        || update.fetched <= 0
        || !current.accepts(requested.match)
        || !update.matches(current.match)
        || viewer.protectedScore(current.match)) return false;
    history.remember(update);
    return true;
  }

  void adjust(int step, long now) {
    delay = Deck.clamp(delay + step, 121);
    manualAt = now;
  }

  void remember(String label) {
    chosenFeeds.put(current.match.key, label);
  }

  int resume(VideoSelection selection, long now) {
    String label = chosenFeeds.get(current.match.key);
    int i = label == null ? -1 : selection.labels.indexOf(label);
    return i < 0 || selection.unavailable(i, now) ? -1 : i;
  }

  void close(boolean text) {
    if (closed) return;
    closed = true;
    chosenFeeds.clear();
    if (manualAt > 0) viewer.calibration = delay;
    if (text) viewer.text = current.match;
    cancel();
  }

  boolean busy() {
    return checking != null;
  }

  boolean canSwitch(Score next) {
    return !closed
        && !busy()
        && next != null
        && next.match.live()
        && next.accepts(next.match)
        && !next.match.home.id.equals(next.match.away.id)
        && !current.match.key.equals(next.match.key)
        && others.contains(next);
  }

  int confirm(Score next) {
    if (!canSwitch(next)) return -1;
    checking = next;
    return ++request;
  }

  void cancel() {
    checking = null;
    request++;
  }

  boolean accepts(int ticket) {
    return checking != null && request == ticket;
  }

  boolean commit(int ticket, String verifiedGame) {
    if (!accepts(ticket) || !checking.match.key.equals(verifiedGame)) return false;
    Score chosen = null;
    for (Score s : others)
      if (checking.accepts(s.match) && checking.match.start == s.match.start && s.match.live())
        chosen = s;
    if (chosen == null) return false;
    previous = current.match.key;
    others.remove(chosen);
    others.add(0, current);
    current = chosen;
    cancel();
    return true;
  }

  static int verified(
      LiveTuning tuning, VideoSelection selection, int target, int playing, long now) {
    for (int i = 0; i < tuning.size(); i++) {
      if (i != target
          && i != playing
          && !selection.unavailable(i, now)
          && tuning.get(i, now) != null) return i;
    }
    return -1;
  }
}
