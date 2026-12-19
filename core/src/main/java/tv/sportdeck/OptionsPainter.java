package tv.sportdeck;

final class OptionsPainter extends Painter {
  OptionsPainter(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  private void layouts() {
    heading(Icon.LAYOUT, ViewerOptions.MODE.title(d), 88, 196, 900, 46, ink);
    for (int i = 0; i < 3; i++) {
      float x = 88 + i * 591;
      s.box(x, 256, 562, 223, 28, card);
      if (d.row == 0 && d.col == i) ring(x, 256, 562, 223, 28);
      s.box(x + 10, 266, 542, 142, 22, blend(bg, blue, .09f));
      if (i == 1)
        for (int cell = 0; cell < 6; cell++) {
          float l = x + 26 + cell % 3 * 173, top = 280 + cell / 3 * 61;
          s.box(l, top, 161, 51, 11, soft);
          disc(l + 24, top + 26, 12, blue);
          disc(l + 136, top + 26, 12, orange);
          mid("–", l + 80, top + 25, 52, 24, ink);
        }
      else {
        Match game = d.hero();
        if (game != null) {
          badge(game.home, x + 126, 332, 82);
          badge(game.away, x + 436, 332, 82);
        }
        mid(
            game == null ? "vs" : game.scored() ? game.score() : Dates.format(game.start, "HH:mm"),
            x + 281,
            332,
            216,
            55,
            ink);
        if (i == 2) {
          s.box(x + 55, 388, 450, 5, 2, muted);
          s.box(x + 55, 388, 164, 5, 2, ink);
        }
      }
      heading(MODES[i], mode(i), x + 29, 443, 430, 30, ink);
      if (d.mode == i) Icon.CHECK.draw(s, x + 508, 443, 31, ink);
    }
  }

  void draw() {
    boolean layout = d.page == Deck.Page.HOME_LAYOUT;
    if (layout) layouts();
    else heading(Icon.GEAR, t("设置", "Settings"), 88, 204, 1250, 49, ink);
    ViewerOptions[] rows = ViewerOptions.rows(d);
    int first = layout ? 1 : 0;
    float top = layout ? 516 : 285;
    float height = layout ? 142 : 157;
    panelBox(88, top, 1744, height * (rows.length - first), 34);
    for (int i = first; i < rows.length; i++) {
      ViewerOptions item = rows[i];
      float y = top + height * (i - first + .5f);
      if (i > first) s.line(132, y - height / 2, 1788, y - height / 2, 2, soft);
      heading(item.icon, item.title(d), 139, y - 21, 720, 33, ink);
      text(item.note(d), 139, y + 27, 751, 24, false, Surface.LEFT, muted);
      for (int j = 0; j < item.size; j++) {
        float cx = 1648 - (item.size - 1 - j) * 282;
        boolean action = item.size == 1,
            hot = d.row == i && d.col == j,
            checked = !action && item.choice(d) == j;
        if (hot || checked || action) s.box(cx - 132, y - 34, 264, 68, 34, soft);
        if (hot) ring(cx - 132, y - 34, 264, 68, 34);
        Icon mark =
            action
                ? item == ViewerOptions.CACHE ? Icon.DELETE : Icon.RIGHT
                : checked ? Icon.CHECK : null;
        if (mark != null) centered(mark, item.value(d, j), cx, y, 240, 27, checked ? blue : ink);
        else mid(item.value(d, j), cx, y, 242, 27, hot ? ink : muted);
      }
    }
    footer(
        Icon.CHECK,
        t("选择后自动保存", "Changes save automatically"),
        hint(Icon.DPAD, "选择", "Select"),
        hint(Icon.OK, "应用", "Apply"),
        hint(Icon.RETURN, "完成", "Done"));
  }
}
