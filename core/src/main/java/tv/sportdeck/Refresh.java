package tv.sportdeck;

import java.util.*;

/** Per-competition polling and retry deadlines. */
public final class Refresh {
  private Refresh() {}

  public static long next(List<Match> games, long now) {
    long wait = 300000;
    for (Match g : games) {
      if (g.live()) return 15000;
      if (g.state == Match.State.PAUSED) wait = Math.min(wait, 60000);
      if (g.state == Match.State.PRE) {
        long remaining = g.start - now;
        wait = Math.min(wait, remaining >= -7200000L && remaining <= 600000 ? 30000 : 120000);
      }
    }
    return wait;
  }

  public static long backoff(int failures) {
    return Math.min(300000, 15000L << Math.min(5, Math.max(0, failures - 1)));
  }

  public static boolean stale(Match m, long fetched, long now) {
    return fetched <= 0 || now >= expires(m, fetched);
  }

  static long expires(Match m, long fetched) {
    return fetched + (m.live() ? 45000 : m.state == Match.State.PRE ? 300000 : 900000) + 1;
  }

  /**
   * Network callbacks and button presses repaint immediately. A quiet screen only needs these
   * deadlines.
   */
  public static long nextPaint(Deck deck, long now) {
    long next = (now / 60000 + 1) * 60000;
    if (deck.page == Deck.Page.HOME_FILTER && deck.home.canUndo(now))
      next = Math.min(next, deck.home.undoUntil);
    if (deck.toastUntil > now) next = Math.min(next, deck.toastUntil);
    for (Match game : ViewerPlayback.games(deck)) {
      LiveMoments.Change change = deck.moments.recent(game, now);
      if (change != null) next = Math.min(next, change.at + ScoreMotion.HOLD);
      long expiry = expires(game, deck.boards.fetched(game.league));
      if (expiry > now) next = Math.min(next, expiry);
    }
    if (deck.page == Deck.Page.DETAIL) {
      if (deck.tab == 1 && deck.pick >= 0 && deck.detailControls.revealAt > now)
        next = Math.min(next, deck.detailControls.revealAt);
      Match game = deck.current();
      Match.Detail detail = deck.boards.details(game);
      if (detail != null && game.live() && detail.fetched + 60001 > now)
        next = Math.min(next, detail.fetched + 60001);
    }
    return next;
  }

  public static final Comparator<Match> ORDER =
      (a, b) -> {
        int p = rank(a) - rank(b);
        if (p != 0) return p;
        int time = Long.compare(a.start, b.start);
        if (time != 0) return a.state == Match.State.FINAL ? -time : time;
        return a.key.compareTo(b.key);
      };

  private static int rank(Match m) {
    return m.live() ? 0 : m.state == Match.State.PRE ? 1 : m.state == Match.State.FINAL ? 2 : 3;
  }
}
