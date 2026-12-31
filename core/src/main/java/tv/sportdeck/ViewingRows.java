package tv.sportdeck;

/** The spatial previews share the wall's actual geometry. No pin order is duplicated here. */
final class ViewingRows {
  static void toggle(QuickMenu.Choice item, boolean on) {
    item.visual =
        (p, x, y, w, h, focus) -> {
          float cy = y + h / 2;
          int hue = on ? (p.dark ? 0xff72e7c5 : 0xff036351) : p.muted;
          p.disc(x + 55, cy, 30, Painter.blend(p.card, hue, .13f));
          item.icon.draw(p.s, x + 55, cy, 34, hue);
          p.left(item.label, x + 108, item.detail.isEmpty() ? cy : cy - 15, w - 338, 31, p.ink);
          if (!item.detail.isEmpty()) p.left(item.detail, x + 108, cy + 19, w - 340, 23, p.muted);
          p.right(item.value, x + w - 140, cy, 111, 27, hue);
          float start = x + w - 118;
          p.s.box(start, cy - 20, 78, 40, 20, on ? hue : Painter.blend(p.card, hue, .35f));
          p.disc(start + (on ? 57 : 21), cy, 14, on ? p.bg : p.ink);
          return true;
        };
  }

  static void delay(QuickMenu.Choice item, int seconds) {
    item.visual =
        (p, x, y, w, h, focus) -> {
          if (!focus) return false;
          float cy = y + h / 2;
          Icon.TIMER.draw(p.s, x + 54, cy, 36, p.blue);
          p.left(item.label, x + 95, item.detail.isEmpty() ? cy : cy - 14, 237, 30, p.ink);
          if (!item.detail.isEmpty()) p.left(item.detail, x + 95, cy + 19, 242, 22, p.muted);
          for (int i = 0; i < 2; i++) {
            float yy = cy + (i == 0 ? -17 : 17);
            p.right(i == 0 ? p.t("数据", "Data") : p.t("比分", "Score"), x + 448, yy, 99, 23, p.muted);
            p.s.box(x + 478, yy - 3, 250, 6, 3, Painter.alpha(p.muted, 80));
            float end = x + 478 + (i == 0 ? 0 : seconds * 250f / 120);
            if (end > x + 478) p.s.box(x + 478, yy - 3, end - x - 478, 6, 3, p.blue);
            p.disc(end, yy, 8, i == 0 ? p.ink : p.blue);
          }
          p.mid(
              seconds == 0
                  ? p.t("同步", "In sync")
                  : p.t("晚 " + seconds + " 秒", seconds + " s later"),
              x + 856,
              cy,
              201,
              26,
              p.blue);
          if (item.current) Icon.CHECK.draw(p.s, x + w - 38, cy, 30, p.blue);
          return true;
        };
  }

  static void game(QuickMenu.Choice item, Match m, String status) {
    item.visual =
        (p, x, y, w, h, focus) -> {
          float cy = y + h / 2;
          for (int i = 0; i < 2; i++) {
            float start = x + 41 + 337 * i;
            p.badge(m.teamAt(i), start, cy, 56);
            p.teamLabel(m.teamAt(i).name(p.en), start + 39, cy, 257, 27, p.ink);
          }
          p.s.line(x + 702, y + 17, x + 702, y + h - 17, 2, Painter.alpha(p.muted, 80));
          p.mid(status, x + 847, cy - 14, 269, 28, p.ink);
          p.mid(
              Dates.compact(m.start, p.now, p.en) + "  ·  " + m.league.tile(p.en),
              x + 847,
              cy + 18,
              268,
              22,
              p.muted);
          if (item.current || focus)
            (item.current ? Icon.CHECK : Icon.RIGHT).draw(p.s, x + w - 35, cy, 28, p.blue);
          return true;
        };
  }

  static SemanticRow slot(int source, int target, Match m, String action, boolean empty) {
    return (p, x, y, w, h, focus) -> {
      float cy = y + h / 2;
      int n = p.d.library.capacity();
      for (int i = 0; i < n; i++) {
        WallLayout cell = new WallLayout(n, i);
        float left = x + 23 + (cell.x - 88) * .083f, top = cy - 29 + (cell.y - 279) * .085f;
        float cw = cell.width * .083f - 2, ch = cell.height * .085f - 2;
        int hue = i == target ? p.blue : i == source ? p.orange : Painter.alpha(p.muted, 58);
        p.s.box(left, top, cw, ch, 5, hue);
        if (i == target || i == source)
          p.mid(
              i == target && empty ? "+" : String.valueOf(i + 1),
              left + cw / 2,
              top + ch / 2,
              cw - 3,
              21,
              p.bg);
      }
      if (!action.isEmpty()) p.left(action, x + 198, cy, 257, 27, p.ink);
      float start = x + (action.isEmpty() ? 202 : 476);
      if (m != null) {
        float step = (x + w - 45 - start) / 2;
        for (int i = 0; i < 2; i++) {
          p.badge(m.teamAt(i), start + 23, cy, 47);
          p.teamLabel(m.teamAt(i).name(p.en), start + 57, cy, step - 69, 26, p.ink);
          start += step;
        }
      }
      if (focus) Icon.RIGHT.draw(p.s, x + w - 30, cy, 25, p.blue);
      return true;
    };
  }
}
