package tv.sportdeck;

/** Covers only reveal identities, dates, and navigation state. Results belong to the game. */
final class ClassicPanels {
  static void chapter(Studio.Row row, Subject who, Match m, int number, int size) {
    row.aside =
        p -> {
          if (ViewerPlayback.hidden(p.d, m)) return hidden(p, 88, 344, 650, 580);
          if (who.player != null) {
            int accent = who.team == null ? p.blue : who.team.color;
            p.disc(413, 474, 83, Painter.blend(p.soft, accent, .18f));
            ViewerType.player(p, who.league, who.player, 413, 474, 165);
            if (who.team != null && !who.team.id.isEmpty())
              p.badgeBesidePortrait(who.team, 413, 474, 82, 57);
          } else if (who.team != null) p.badge(who.team, 413, 474, 161);
          p.mid(who.name(p.en), 413, 593, 530, 32, p.ink);
          float w = (500f - (size - 1) * 9) / size;
          for (int i = 0; i < size; i++)
            p.s.box(163 + i * (w + 9), 640, w, 7, 3, i + 1 == number ? p.blue : p.soft);
          fixture(p, m, 738);
          return true;
        };
    row.visual =
        (p, x, y, w, h, active) -> {
          if (ViewerPlayback.hidden(p.d, m)) return hidden(p, x, y, w, h);
          float cy = y + h / 2;
          p.badge(m.teamAt(0), x + 51, cy, 55);
          p.badge(m.teamAt(1), x + 111, cy, 55);
          p.left(p.d.studio.pair(m), x + 167, cy - 18, w - 354, 27, p.ink);
          p.left(
              Dates.full(m.start, p.en) + "   ·   " + m.league.label(p.en) + m.context.suffix(p.en),
              x + 167,
              cy + 19,
              w - 354,
              23,
              p.muted);
          p.right(
              number + " / " + size,
              x + w - 33,
              row.value.isEmpty() ? cy : cy - 18,
              142,
              28,
              p.blue);
          p.right(row.value, x + w - 33, cy + 19, 142, 22, p.muted);
          return true;
        };
  }

  static SemanticAside picks(Match m, int remaining, String scope, boolean watched) {
    return p -> {
      p.centered(Icon.FILTER, scope, 413, 412, 566, 26, p.muted);
      p.mid("" + remaining, 413, 507, 310, 72, p.ink);
      p.mid(p.t("剩余场次", remaining == 1 ? "Game left" : "Games left"), 413, 576, 540, 25, p.blue);
      p.s.line(131, 619, 695, 619, 2, p.soft);
      if (!ViewerPlayback.hidden(p.d, m)) {
        p.centered(
            watched ? Icon.CHECK : Icon.HISTORY,
            watched ? p.t("已看过 · 可撤销", "Watched · Undo available") : p.t("当前比赛", "Current game"),
            413,
            663,
            540,
            25,
            watched ? p.blue : p.muted);
        fixture(p, m, 756);
      } else hidden(p, 88, 631, 650, 270);
      return true;
    };
  }

  private static boolean hidden(Painter p, float x, float y, float w, float h) {
    p.centered(Icon.SHIELD, p.t("已隐藏", "Hidden"), x + w / 2, y + h / 2, w - 50, 28, p.muted);
    return true;
  }

  static void fixture(Painter p, Match m, float cy) {
    for (int i = 0; i < 2; i++) {
      float cx = 261 + i * 304;
      p.badge(m.teamAt(i), cx, cy, 128, 103);
      p.teamLabel(m.teamAt(i).name(p.en), cx, cy + 95, 252, 26, Surface.CENTER, p.ink);
    }
    p.mid("vs", 413, cy, 92, 27, p.muted);
  }
}
