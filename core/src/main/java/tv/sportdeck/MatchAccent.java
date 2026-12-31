package tv.sportdeck;

/** Emphasis only for a current, visible phase. Never infer a result from a hidden game. */
enum MatchAccent {
  NONE,
  CLOSE,
  EXTRA,
  SHOOTOUT;

  static MatchAccent forGame(Deck d, Match m, long now) {
    if (!m.live()
        || !m.scored()
        || d.archived()
        || ViewerPlayback.hidden(d, m)
        || d.library.playback.delayed(m)
        || d.boards.stale(m, now)
        || m.halftime()
        || m.phase.contains("BREAK")
        || m.phase.contains("END_PERIOD")) return NONE;
    if (!m.nba() && (m.phase.contains("PENALT") || m.period == 5)) return SHOOTOUT;
    if (GameClock.close(m)) return CLOSE;
    if (m.nba()
        ? m.period > 4 && GameClock.remaining(m.clock, m.period) >= 0
        : m.period == 3 || m.period == 4) return EXTRA;
    return NONE;
  }

  void trim(Painter p, Match m, float y, float width, boolean small) {
    // One short entrance. Score feedback always has priority over the phase transition.
    boolean quiet = p.d.moments.recent(m, p.now) != null;
    MotionTimeline.Step step =
        p.d.motion.change("finish/" + m.key, this, this == NONE || quiet ? 0 : 220);
    if (this == NONE || p.d.menu.active()) return;
    float h = small ? 17 : 30, offset = width / 2 + 13 + (quiet ? 0 : 15 * (1 - step.ease()));
    int color = this == CLOSE ? Brand.ACCENT : this == EXTRA ? p.blue : p.orange;
    for (int side = -1; side <= 1; side += 2) {
      float x = 960 + side * offset - h * .4f;
      Brand.cut(p.s, x, y - h / 2, h * .24f, h, color);
      Brand.cut(p.s, x + side * h * .4f, y - h / 2, h * .15f, h, Painter.alpha(color, 130));
    }
  }
}
