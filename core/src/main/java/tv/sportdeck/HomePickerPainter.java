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
        muted);
    for (int i = 0; i < 3; i++) {
      int selected = 0, total = 0;
      for (League l : League.ALL)
        if (group(l) == i) {
          total++;
          if (home.includes(l)) selected++;
        }
      int x = 658 + 266 * i;
      int hue = i == 0 ? blue : i == 1 ? orange : dark ? 0xff79dfbd : 0xff016551;
      s.box(x, 174, 7, 44, 4, hue);
      left(
          (i == 0 ? t("联赛", "Leagues") : i == 1 ? t("杯赛", "Cups") : t("国家队", "National"))
              + "  "
              + selected
              + "/"
              + total,
          x + 20,
          196,
          222,
          25,
          ink);
    }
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
    GuideCues cues = new GuideCues(this);
    float batch = cues.batch();
    for (int i = 0; i < League.ALL.size(); i++) {
      League l = League.ALL.get(i);
      boolean checked = home.includes(l);
      float x = 88 + i % COLUMNS * 441, y = 347 + i / COLUMNS * 79;
      s.box(x, y, 420, 68, 19, checked ? blend(card, blue, dark ? .115f : .075f) : card);
      int type = group(l);
      s.box(
          x + 6,
          y + 15,
          5,
          38,
          2,
          type == 0 ? blue : type == 1 ? orange : dark ? 0xff79dfbd : 0xff016551);
      if (home.cursor == i + FIRST) ring(x, y, 420, 68, 19);
      if (!competitionBadge(l, x + 43, y + 34, 45)) {
        Trophy trophy = Trophy.find(l.key);
        if (trophy != null) trophy.draw(s, x + 43, y + 34, 42, dark);
        else Icon.BALL.draw(s, x + 43, y + 34, 37, muted);
      }
      left(l.label(en), x + 84, y + 34, 264, 28, checked ? ink : muted);
      if (batch < 1) cues.check(batch, i, checked, x + 376, y + 34);
      else if (checked) {
        disc(x + 376, y + 34, 18, blue);
        Icon.CHECK.draw(s, x + 376, y + 34, 26, bg);
      } else s.border(x + 359, y + 17, 34, 34, 17, 2, muted);
    }
    footer(
        Icon.CHECK,
        t("自动保存", "Autosaved"),
        hint(Icon.DPAD, "移动", "Move"),
        hint(Icon.OK, "选择", "Select"),
        hint(Icon.RETURN, "完成", "Done"));
  }

  private static int group(League league) {
    if (league.nationalTeams()) return 2;
    return league.knockoutOnly()
            || league == League.CHAMPIONS
            || league == League.CONFERENCE
            || league == League.EUROPA
            || league == League.CLUB_WORLD
        ? 1
        : 0;
  }
}
