package tv.sportdeck;

import static tv.sportdeck.HomeCompetitions.*;

final class HomePickerPainter extends Painter {
  private static final Icon[] ACTIONS = {Icon.GRID, Icon.DELETE, Icon.CHECK};

  HomePickerPainter(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void draw() {
    HomeCompetitions home = d.home;
    heading(Icon.FILTER, t("首页赛事", "Home competitions"), 88, 195, 1230, 46, ink);
    right(
        home.count() + " / " + League.ALL.size() + t(" 项已选", " selected"),
        1832,
        198,
        520,
        30,
        blue);
    for (int i = 0; i < ACTIONS.length; i++) {
      float cx = 372 + i * 588;
      boolean hot = home.cursor == i;
      if (i == CLEAR) {
        boolean undo = home.canUndo(now);
        if (hot) ring(cx - 218, 251, 436, 70, 35);
        centered(
            undo ? Icon.HISTORY : Icon.DELETE,
            home.label(d, i) + (undo ? "   " + ((home.undoUntil - now + 999) / 1000) + "s" : ""),
            cx,
            286,
            410,
            27,
            undo ? blue : hot ? red : muted);
      } else {
        control(cx - 284, 251, 568, 70, 35, false);
        pill(cx, 286, 568, 70, ACTIONS[i], home.label(d, i), hot, hot);
      }
    }
    for (int i = 0; i < League.ALL.size(); i++) {
      League l = League.ALL.get(i);
      boolean checked = home.includes(l);
      float x = 88 + i % COLUMNS * 441, y = 353 + i / COLUMNS * 103;
      s.box(x, y, 420, 86, 22, checked ? blend(card, blue, dark ? .115f : .075f) : card);
      if (home.cursor == i + FIRST) ring(x, y, 420, 86, 22);
      if (!d.boards.games(l).isEmpty()) league(d.boards.games(l).get(0), x + 43, y + 43, 45);
      else {
        Trophy trophy = Trophy.find(l.key);
        if (trophy != null) trophy.drawForYear(s, x + 43, y + 43, 42, dark, "");
        else Icon.BALL.draw(s, x + 43, y + 43, 37, muted);
      }
      left(l.label(en), x + 84, y + 43, 264, 28, checked ? ink : muted);
      if (checked) {
        disc(x + 376, y + 43, 18, blue);
        Icon.CHECK.draw(s, x + 376, y + 43, 26, bg);
      } else s.border(x + 359, y + 26, 34, 34, 17, 2, muted);
    }
    footer(
        Icon.CHECK,
        t("自动保存", "Autosaved"),
        hint(Icon.DPAD, "移动", "Move"),
        hint(Icon.OK, "选择", "Select"),
        hint(Icon.RETURN, "完成", "Done"));
  }
}
