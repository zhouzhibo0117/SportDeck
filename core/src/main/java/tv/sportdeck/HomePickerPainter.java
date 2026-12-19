package tv.sportdeck;

import static tv.sportdeck.HomeCompetitions.*;

final class HomePickerPainter extends Painter {
  private static final Icon[] ACTIONS = {Icon.GRID, Icon.STARRED, Icon.DELETE, Icon.CHECK};

  HomePickerPainter(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void draw() {
    HomeCompetitions home = d.home;
    heading(Icon.SCREEN, t("首页赛事", "Home competitions"), 88, 195, 1230, 46, ink);
    right(
        home.count() + " / " + League.ALL.size() + t(" 项已选", " selected"),
        1832,
        198,
        520,
        30,
        blue);
    for (int i = 0; i < COLUMNS; i++) {
      float cx = 298 + i * 441;
      boolean hot = home.cursor == i;
      control(cx - 210, 251, 420, 70, 35, false);
      pill(cx, 286, 420, 70, ACTIONS[i], home.label(d, i), hot, hot);
    }
    for (int i = 0; i < League.ALL.size(); i++) {
      League l = League.ALL.get(i);
      boolean checked = home.includes(l);
      float x = 88 + i % COLUMNS * 441, y = 353 + i / COLUMNS * 103;
      s.box(x, y, 420, 86, 22, checked ? blend(card, blue, dark ? .115f : .075f) : card);
      if (home.cursor == i + COLUMNS) ring(x, y, 420, 86, 22);
      if (!d.boards.games(l).isEmpty()) league(d.boards.games(l).get(0), x + 43, y + 43, 45);
      else {
        Trophy trophy = Trophy.find(l.key);
        if (trophy != null) trophy.outline(s, x + 43, y + 43, 42, dark);
        else Icon.BALL.draw(s, x + 43, y + 43, 37, muted);
      }
      left(l.label(en), x + 84, y + 43, 264, 28, checked ? ink : muted);
      if (checked) {
        disc(x + 376, y + 43, 18, blue);
        Icon.CHECK.draw(s, x + 376, y + 43, 26, bg);
      } else s.border(x + 359, y + 26, 34, 34, 17, 2, muted);
    }
    footer(
        home.cursor == TOP
            ? t("五大联赛、欧冠、世界杯、NBA", "Big five leagues, Champions League, World Cup and NBA")
            : t("仅影响首页 · 赛程保留所有赛事", "Home only · Schedule still shows all competitions"),
        hint(Icon.DPAD, "移动", "Move"),
        hint(Icon.OK, "选择", "Select"),
        hint(Icon.RETURN, "完成", "Done"));
  }
}
