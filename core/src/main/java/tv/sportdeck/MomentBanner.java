package tv.sportdeck;

import static tv.sportdeck.ViewerPlayback.*;

/** Event marks shared by live alerts, the log, and notification preferences. */
final class MomentBanner {
  static Icon icon(int type) {
    if ((type & FINAL) != 0) return Icon.FINISH;
    if ((type & CLOSE) != 0) return Icon.TIMER;
    if ((type & GOAL) != 0) return Icon.BALL;
    if (type == START) return Icon.PLAY;
    if (type == SCORE) return Icon.PULSE;
    return Icon.CARD;
  }

  static boolean visible(Painter p) {
    return p.d.toastUntil > p.now && p.d.moments.banner() != null;
  }

  static boolean draw(Painter p) {
    LiveMoments.Notice n = p.d.moments.banner();
    if (n == null) return false;
    int cy = 1004;
    p.s.box(1158, 967, 674, 74, 32, p.card);
    p.s.border(1158, 967, 674, 74, 32, 2, p.blue);
    Match game = n.game;
    if (ViewerPlayback.hidden(p.d, game)) {
      p.centered(
          Icon.BELL, p.t("关注的比赛有新动态", "A followed game has an update"), 1495, cy, 621, 27, p.ink);
      return true;
    }
    p.heading(n.icon(), n.title(p.en), 1182, cy, 214, 26, p.blue);
    for (int i = 0; i < 2; i++) {
      float cx = i == 0 ? 1434 : 1786;
      if (i == n.scoreRaised) p.s.border(cx - 29, cy - 29, 58, 58, 29, 4, p.orange);
      p.badge(game.teamAt(i), cx, cy, 47);
      p.mid(
          game.teamAt(i).scoreLabel(p.en),
          i == 0 ? 1503 : 1718,
          cy,
          77,
          23,
          i == n.scoreRaised ? p.orange : p.ink);
    }
    p.mid(game.displayScore(), 1611, cy, 132, 29, p.ink);
    return true;
  }

  static SemanticRow log(LiveMoments.Notice n, boolean unread, boolean lastRead) {
    return (p, x, y, w, h, active) -> {
      Match game = n.game;
      float cy = y + h / 2;
      if (ViewerPlayback.hidden(p.d, game)) {
        p.heading(Icon.SHIELD, p.t("动态已隐藏", "Update hidden"), x + 30, cy, w - 60, 28, p.muted);
        return true;
      }
      if (unread) p.disc(x + 18, cy, 6, p.blue);
      int accent = n.icon() == Icon.CARD ? p.red : p.blue;
      n.icon().draw(p.s, x + 54, cy, 38, accent);
      p.left(n.title(p.en), x + 88, cy - 17, 211, 26, p.ink);
      p.left(Dates.format(n.at, "HH:mm:ss"), x + 88, cy + 19, 198, 23, p.muted);
      p.s.line(x + 306, y + 19, x + 306, y + h - 19, 2, p.soft);
      for (int side = 0; side < 2; side++) {
        float cx = x + (side == 0 ? 355 : 975);
        p.badge(game.teamAt(side), cx, cy, 58);
        int color = side == n.scoreRaised ? p.orange : p.ink;
        String name = CardNames.compact(game.teamAt(side), game.nba(), p.en);
        if (side == 0) p.left(name, x + 396, cy, 175, 26, color);
        else p.right(name, x + 934, cy, 175, 26, color);
      }
      p.mid(game.displayScore(), x + 665, cy - 18, 168, 31, p.ink);
      p.mid(game.status(p.en), x + 665, cy + 20, 168, 22, p.muted);
      if (lastRead) p.s.box(x + 45, y + 1, w - 90, 3, 1, p.blue);
      return true;
    };
  }
}
