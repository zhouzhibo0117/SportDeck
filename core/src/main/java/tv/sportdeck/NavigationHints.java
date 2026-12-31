package tv.sportdeck;

import static tv.sportdeck.Deck.*;

/** Footer hints for remote actions and player comparison. */
final class NavigationHints {
  private NavigationHints() {}

  private static final int KEY_WIDTH = 46, STEP = KEY_WIDTH + 6, LABEL_GAP = 11, GAP = 30;

  static void draw(Painter p, Icon icon, String note, Painter.Hint[] hints) {
    Deck d = p.d;
    Surface s = p.s;
    hints = ViewerType.shortcuts(p, hints);
    float hintSize = d.browse.large ? 27 : 24;
    PlayerCompare pair = d.data.comparison;
    boolean event = MomentBanner.visible(p);
    boolean progress = !event && pair.showProgress() && icon != Icon.WARNING;
    FooterNote caption =
        event || progress || note.isEmpty() ? null : new FooterNote(s, d, icon, note, p.muted);
    float x = 88;
    float limit = 1828 - (caption == null ? 0 : caption.width) - 64;
    if (event) limit = 1132;
    if (progress) limit = comparison(p, pair) - 42;
    float requested = 0;
    for (Painter.Hint hint : hints)
      if (hint != null)
        requested +=
            s.measure(hint.label, hintSize, false)
                + KEY_WIDTH
                + STEP * (hint.presses - 1)
                + LABEL_GAP
                + GAP;
    float scale = Math.min(1, (limit - x + GAP) / Math.max(requested, 1));
    for (Painter.Hint hint : hints) {
      if (hint == null) continue;
      float keyW = KEY_WIDTH * scale;
      for (int i = 0; i < hint.presses; i++) {
        if (i > 0) x += STEP * scale;
        s.box(x, 1004 - 18 * scale, keyW, 36 * scale, 10, p.soft);
        if (hint.key == Icon.OK) p.mid("OK", x + keyW / 2, 1004, keyW - 5, 20 * scale, p.ink);
        else hint.key.draw(s, x + keyW / 2, 1004, 28 * scale, p.ink);
      }
      x += (KEY_WIDTH + LABEL_GAP) * scale;
      float width = s.measure(hint.label, hintSize * scale, false);
      p.text(hint.label, x, 1004, width + 2, hintSize * scale, false, Surface.LEFT, p.muted);
      x += width + GAP * scale;
    }
    if (caption != null) s.footerNote(caption);
  }

  // Keep the second step readable even when the player's full name needs ellipsis.
  private static float comparison(Painter p, PlayerCompare pair) {
    float size = ViewerType.size(p.d, 24);
    String name = pair.hint(), step = pair.nextStep();
    float nameWidth = Math.min(398, p.s.measure(name, size, true) + 4);
    float stepWidth = p.s.measure(step, size, false) + 4;
    float x = 1832 - nameWidth - stepWidth - 108;
    p.s.box(x, 977, 1832 - x, 54, 19, Painter.blend(p.bg, p.blue, .13f));
    Icon.PEOPLE.draw(p.s, x + 30, 1004, 28, p.blue);
    p.left(name, x + 56, 1004, nameWidth, 24, p.ink);
    float split = x + 72 + nameWidth;
    p.s.line(split, 992, split, 1016, 2, p.blue);
    p.text(step, split + 16, 1004, stepWidth, 24, false, Surface.LEFT, p.blue);
    return x;
  }

  static Painter.Hint[] forTab(Deck d) {
    boolean following = TabNavigation.followAction(d.nav);
    boolean action = d.nav < 0 || d.nav == SECTIONS.size();
    String enter = d.tr("内容", "Content"), down = d.tr("进入页面", "Enter page");
    if (action) {
      enter = d.nav == FILTER ? d.tr("筛选首页", "Filter Home") : FocusLabels.focusLabel(d);
      if (d.page == Page.HOME && !following) down = d.tr("主赛场", "Spotlight");
    } else if (d.nav == 0) {
      enter = d.tr("主赛场", "Spotlight");
      down = d.tr("赛程", "Schedule");
    } else if (d.nav == TabNavigation.CENTER) {
      enter = down = d.tr("观赛中心", "Game Center");
    } else if (d.nav == 4) {
      enter =
          d.page == Page.FOLLOWING && d.list().isEmpty()
              ? d.library.following.isEmpty()
                  ? d.tr("去查找", "Go to search")
                  : d.tr("管理关注", "Manage follows")
              : d.tr("比赛", "Games");
      down =
          d.tabs.followEntry() == TabNavigation.RECAP
              ? d.tr("我错过了什么", "Catch up")
              : d.tr("管理关注", "Manage follows");
    }
    return new Painter.Hint[] {
      new Painter.Hint(
          Icon.LEFTRIGHT, following ? d.tr("切换操作", "Switch action") : d.tr("切换页签", "Switch tabs")),
      new Painter.Hint(Icon.OK, enter),
      enter.equals(down) ? null : new Painter.Hint(Icon.DOWN, down),
      following || d.nav == TabNavigation.FIND
          ? null
          : new Painter.Hint(Icon.UP, d.tr("查找", "Search")),
      new Painter.Hint(Icon.RETURN, action ? d.tr("页签", "Tabs") : d.tr("赛场", "Home"))
    };
  }
}
