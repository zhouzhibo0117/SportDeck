package tv.sportdeck;

import static tv.sportdeck.Deck.*;

/** Name both destinations wherever OK and Down are distinct. */
final class NavigationHints {
  private NavigationHints() {}

  static Painter.Hint[] forTab(Deck d) {
    boolean following = TabNavigation.followAction(d.nav);
    boolean action = d.nav < 0 || d.nav == SECTIONS.size();
    String enter = d.tr("内容", "Content"), down = d.tr("进入页面", "Enter page");
    if (action) {
      enter = d.nav == FILTER ? d.tr("筛选首页", "Filter Home") : FocusLabels.focusLabel(d);
      if (d.page == Page.HOME && !following) down = d.tr("主赛场", "Spotlight");
    } else if (d.nav == 0) {
      enter = d.tr("主赛场", "Spotlight");
      down = d.tr("前后赛程", "Schedule");
    } else if (d.nav == TabNavigation.CENTER) {
      enter = down = d.tr("观赛中心", "Game Center");
    } else if (d.nav == 4) {
      enter = d.tr("比赛", "Games");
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
      following ? null : new Painter.Hint(Icon.UP, d.tr("查找", "Search")),
      new Painter.Hint(Icon.RETURN, action ? d.tr("页签", "Tabs") : d.tr("赛场", "Home"))
    };
  }
}
