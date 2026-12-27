package tv.sportdeck;

import java.util.*;

/** One decoding surface. Other matches are score records, never video requests. */
final class PlayerMotion {
  static final int STRIP = 3000, EDGE = 150, PANEL = 300, DOCK = 190, HANDOFF = 200, ROLLBACK = 230;

  static final class Score {
    final Match match;
    final long at;

    Score(Match m, long fetched) {
      match = m;
      at = fetched;
    }

    boolean accepts(Match next) {
      return next != null
          && match.key.equals(next.key)
          && !match.home.id.isEmpty()
          && !match.away.id.isEmpty()
          && match.home.id.equals(next.home.id)
          && match.away.id.equals(next.away.id);
    }
  }

  static List<Score> companions(Deck deck, Match main) {
    LinkedHashMap<String, Score> result = new LinkedHashMap<>();
    List<Match> visible = deck.homeGames();
    for (int pass = 0; pass < 3; pass++)
      for (Match m : visible) {
        if (m.key.equals(main.key)
            || result.containsKey(m.key)
            || !m.live() && m.state != Match.State.PRE && m.state != Match.State.FINAL) continue;
        if (pass == 0 && !deck.library.pins.contains(m.key) || pass == 1 && !m.live()) continue;
        result.put(m.key, new Score(m, deck.boards.observedAt(deck.boards.match(m.key))));
        if (result.size() == 2) return new ArrayList<>(result.values());
      }
    return new ArrayList<>(result.values());
  }

  static float fraction(long now, long start, long length) {
    return MotionTimeline.smooth((now - start) / (float) length);
  }

  static float strip(long elapsed, boolean animate) {
    if (elapsed < 0 || elapsed >= STRIP) return 0;
    return animate ? MotionTimeline.smooth(Math.min(elapsed, STRIP - elapsed) / (float) EDGE) : 1;
  }

  static float scale(float progress) {
    return 1 - .30f * progress;
  }

  static float dockAlpha(float part) {
    return Math.abs(1 - 2 * part);
  }

  static float offset(float part, boolean left) {
    return (left ? -1 : 1) * .12f * (1 - dockAlpha(part));
  }
}
