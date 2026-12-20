package tv.sportdeck;

import static tv.sportdeck.Deck.*;

final class NavigationHints {
  private NavigationHints() {}

  static Painter.Hint[] forTab(Deck d) {
    boolean following = d.nav == ALERTS || d.nav == MANAGE_FOLLOWS;
    boolean action = d.nav < 0 || d.nav == SECTIONS.size();
    return new Painter.Hint[] {
      new Painter.Hint(
          Icon.LEFTRIGHT, following ? d.tr("切换操作", "Switch action") : d.tr("切换页签", "Switch tabs")),
      action
          ? new Painter.Hint(Icon.OK, FocusLabels.focusLabel(d))
          : new Painter.Hint(Icon.DOWN, d.tr("进入页面", "Enter page")),
      new Painter.Hint(Icon.RETURN, action ? d.tr("页签", "Tabs") : d.tr("赛场", "Home"))
    };
  }
}
