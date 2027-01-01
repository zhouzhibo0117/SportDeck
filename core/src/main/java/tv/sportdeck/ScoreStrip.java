package tv.sportdeck;

import static tv.sportdeck.Surface.*;

/** A broadcast clock and the provider timestamp must never look like the same clock. */
final class ScoreStrip {
  static final int WIDTH = 1160, HEIGHT = 104, EXTENDED = 166;
  private final WatchSession session;
  private final boolean en;
  private final CompanionScore row;
  private final boolean editing;

  ScoreStrip(WatchSession session, boolean en, long at, boolean adjusting) {
    this.session = session;
    this.en = en;
    row = new CompanionScore(session, session.current, at, en);
    editing = adjusting && !session.viewer.protectedScore(row.game);
  }

  int height() {
    return editing ? EXTENDED : HEIGHT;
  }

  private String delay() {
    return (en ? "Score delay   " : "比分延迟   ") + session.delay + " s";
  }

  String spoken() {
    return row.league
        + "  "
        + row.game.teamAt(0).name(en)
        + "  "
        + (row.revealed ? row.center : "")
        + "  "
        + row.game.teamAt(1).name(en)
        + "  "
        + row.status
        + (row.updated.isEmpty() ? "" : (en ? "   Data " : "   数据 ") + row.updated)
        + (editing ? "  " + delay() : "");
  }

  void draw(Surface s) {
    s.tint(0, 0, WIDTH, height(), 26, 0xf61b3555, 0xf5102036);
    final int light = 0xfff7faff, blue = 0xff95dcff;
    Match game = row.game;
    // This overlay always uses its own dark broadcast plate, even in a light board.
    if (!BadgePainter.leagueImage(s, true, game.league, game, 53, 52, 82)) {
      TextFit.line(s, game.league.tile(en), 53, 52, 86, 24, true, CENTER, blue);
    }
    s.line(104, 20, 104, 84, 2, 0x48accdeb);
    for (int i = 0; i < 2; i++) {
      int cx = i == 0 ? 166 : 755;
      if (!BadgePainter.crest(s, session.names, true, row.game.teamAt(i), cx, 52, 76, 72))
        Icon.JERSEY.draw(s, cx, 52, 43, blue);
      TextFit.line(
          s, i == 0 ? row.left : row.right, i == 0 ? 278 : 642, 52, 133, 32, true, CENTER, light);
    }
    TextFit.line(
        s,
        row.revealed ? row.center : row.status,
        460,
        52,
        209,
        row.revealed ? 56 : 26,
        true,
        CENTER,
        light);
    s.line(815, 20, 815, 84, 2, 0x48accdeb);
    int cy = row.updated.isEmpty() ? 52 : 36;
    (row.revealed ? Icon.CLOCK : Icon.SHIELD).draw(s, 857, cy, 30, blue);
    TextFit.line(s, row.revealed ? row.status : row.league, 887, cy, 246, 29, true, LEFT, light);
    if (!row.updated.isEmpty()) {
      Icon.SYNC.draw(s, 857, 73, 21, blue);
      TextFit.line(
          s, (en ? "Data  " : "数据  ") + row.updated, 887, 73, 246, 23, false, LEFT, 0xffb8d2ed);
    }
    if (!editing) return;
    s.line(28, 104, WIDTH - 28, 104, 1, 0x48accdeb);
    Icon.TIMER.draw(s, 325, 135, 30, blue);
    TextFit.line(s, delay(), 356, 135, 271, 27, true, LEFT, light);
    for (int i = 0; i < 2; i++) {
      int x = 681 + i * 131;
      s.box(x - 22, 115, 44, 40, 11, 0xff2d4f78);
      (i == 0 ? Icon.LEFT : Icon.RIGHT).draw(s, x, 135, 26, light);
      TextFit.line(s, i == 0 ? "−1 s" : "+1 s", x + 33, 135, 80, 26, true, LEFT, blue);
    }
  }
}
