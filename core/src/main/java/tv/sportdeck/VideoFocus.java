package tv.sportdeck;

import static tv.sportdeck.Deck.*;

/** Offer, one-shot play request and focus restoration for the selected match. */
final class VideoFocus {
  private final Deck d;
  final LiveSettings service = new LiveSettings();

  VideoFocus(Deck d) {
    this.d = d;
  }

  private String watchKey = "", watchRequest = "", returnWatch = "";
  private Page returnPage;
  private boolean lost;

  final java.util.Map<String, Long> offers = new java.util.HashMap<>();
  String checking = "";
  long checkingUntil;

  boolean checking(Match m, long now) {
    return m.live() && m.key.equals(checking) && now < checkingUntil && !verified(m, now);
  }

  boolean verified(Match m, long now) {
    Long expires = offers.get(m.key);
    return m.live()
        && expires != null
        && now < expires
        && now >= expires - LiveTuning.TTL
        && !d.boards.stale(m, now)
        && d.boards.match(m.key) != null;
  }

  boolean lost() {
    return lost;
  }

  boolean guard(Key k, long now) {
    if (!lost) return false;
    lost = false;
    if (k != Key.OK) return false;
    d.message(d.tr("直播入口已关闭", "Live feed no longer available"), now);
    return true;
  }

  Match target(long now) {
    if (d.studio.screen != null || d.directory.current != null || d.archived()) return null;
    Match m =
        d.page == Page.HOME && d.mode != 1 ? d.hero() : d.page == Page.DETAIL ? d.current() : null;
    return m != null && m.live() && d.boards.match(m.key) != null && !d.boards.stale(m, now)
        ? m
        : null;
  }

  boolean watchable(Match m, long now) {
    if (m == null || !m.live() || !m.key.equals(watchKey)) return false;
    Match target = target(now);
    return target != null && target.key.equals(m.key);
  }

  void available(String key) {
    watchKey = key;
    if (key.isEmpty()) {
      if (returnWatch.isEmpty()
          && (d.page == Page.HOME && d.action == WATCH
              || d.page == Page.DETAIL && d.tools && d.col == WATCH_TOOL)) {
        lost = true;
        d.message(d.tr("直播入口已关闭", "Live feed no longer available"), System.currentTimeMillis());
      }
      if (d.action == WATCH) d.action = 0;
      if (d.page == Page.DETAIL && d.tools && d.col == WATCH_TOOL) d.col = 2;
    } else {
      if (key.equals(returnWatch) && d.page == returnPage) {
        if (d.page == Page.HOME) d.action = WATCH;
        if (d.page == Page.DETAIL && d.tools) d.col = WATCH_TOOL;
      }
      returnWatch = "";
    }
  }

  boolean consume(String key) {
    boolean play = !key.isEmpty() && key.equals(watchRequest);
    watchRequest = "";
    if (play) {
      d.desk.remember(d.boards.match(key));
      returnWatch = key;
      returnPage = d.page;
    }
    return play;
  }

  int nextControl(int from, int by, boolean detail, long now) {
    int left = detail ? 2 : 0, watch = detail ? WATCH_TOOL : WATCH;
    if (from == watch) return by < 0 ? left : left + 1;
    if ((from == left && by > 0 || from == left + 1 && by < 0) && watchable(d.current(), now))
      return watch;
    return detail ? wrap(from + by, DEFAULT_TOOL + 1) : from + by;
  }

  void onInput() {
    returnWatch = "";
  }

  void request(Match game, long now) {
    if (watchable(game, now)) watchRequest = game.key;
  }
}
