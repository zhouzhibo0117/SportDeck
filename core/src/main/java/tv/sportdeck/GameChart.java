package tv.sportdeck;

/** Team colours follow the scoreboard slots, including NBA visitor-first order. */
final class GameChart {
  private GameChart() {}

  static int team(Painter p, Match game, int slot) {
    return game.chartColors(p.dark).slot(slot);
  }

  static int bySide(Painter p, Match game, int side) {
    return side == 0 || side == 1 ? team(p, game, side == game.sideAt(0) ? 0 : 1) : p.muted;
  }

  static int advantage(Painter p, Match game, int reference, int difference) {
    return difference == 0 ? p.muted : team(p, game, difference > 0 ? reference : 1 - reference);
  }

  // Split at the zero line so a change of lead never paints over the other team's half.
  static void step(
      Painter p, Match game, float x, float y, float next, float level, float zero, float stroke) {
    int before = y == zero ? p.muted : team(p, game, y < zero ? 0 : 1);
    p.s.line(x, y, next, y, stroke, before);
    if (y == level) return;
    if ((y - zero) * (level - zero) < 0) {
      p.s.line(next, y, next, zero, stroke, before);
      y = zero;
    }
    p.s.line(next, y, next, level, stroke, team(p, game, Math.min(y, level) < zero ? 0 : 1));
  }

  // Outcome is a separate dimension. Use the very same geometry for map and key.
  static int result(Painter p, boolean made) {
    if (made) return p.dark ? 0xff57e5c1 : 0xff006b56;
    return p.dark ? 0xffff94b7 : 0xffae2359;
  }

  static void shot(Painter p, boolean made, float x, float y, float scale, float dim) {
    int color = Painter.blend(result(p, made), p.card, dim);
    if (made) p.disc(x, y, 4.7f * scale, color);
    else {
      float r = 3 * scale;
      p.s.line(x - r, y - r, x + r, y + r, 2.4f * scale, color);
      p.s.line(x + r, y - r, x - r, y + r, 2.4f * scale, color);
    }
  }

  static void legend(Painter p, int x, int made, int missed) {
    for (int i = 0; i < 2; i++) {
      boolean hit = i == 0;
      float center = x + (hit ? 107 : 748);
      shot(p, hit, center, 671, 2.5f, 0);
      p.mid(String.valueOf(hit ? made : missed), center, 729, 158, 44, p.ink);
      p.mid(hit ? p.t("命中", "Made") : p.t("未中", "Missed"), center, 781, 158, 24, result(p, hit));
    }
  }
}
