package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;
import static tv.sportdeck.Painter.tabLabel;

import java.util.List;

/** Spoken focus labels share the visible names in the top bar. */
final class FocusLabels {
  private FocusLabels() {}

  static final String[] NAV_ZH = {"比赛", "赛程", "发现", "数据", "关注", "观赛中心", "设置"};
  static final String[] NAV_EN = {
    "Games", "Schedule", "Discover", "Data", "Following", "Game Center", "Settings"
  };

  static String emptyFollowing(Deck d) {
    return d.library.following.isEmpty()
        ? d.tr("查找球队或球员", "Find a team or player")
        : d.tr("管理关注", "Manage follows");
  }

  static String spokenAction(Deck d) {
    String label = focusLabel(d);
    if (focusedPlayer(d)) {
      Rankings.Row row = d.rankingRows().get(d.pick);
      label =
          row.player
              + (row.rank < 1 ? "" : d.english ? ", rank " + row.rank : "，第 " + row.rank + " 名")
              + (d.pickTeam ? "  ·  " + label : "");
    }
    if (!d.navigation && !d.menu.active() && d.data.comparison.showProgress())
      label += "  ·  " + d.data.comparison.progress();
    if (d.tabs.focused() && d.nav == 0)
      return label
          + d.tr("。下键看赛程，上键查找，确认回主赛场。", ". Down for schedule, Up for search, OK for Spotlight.");
    if (focusedPlayer(d)) {
      if (d.data.comparison.pending()) return label;
      return label
          + (d.pickTeam
              ? d.tr("。按右键打开对比菜单。", ". Right for the compare menu.")
              : d.tr("。按两次右键打开对比菜单。", ". Right twice for the compare menu."));
    }
    return label;
  }

  private static boolean focusedPlayer(Deck d) {
    return !d.navigation
        && !d.menu.active()
        && d.page == RANKINGS
        && d.data.view == DataHub.TABLE
        && d.directory.current == null
        && d.studio.screen == null
        && d.data.ranks.canCompare();
  }

  static String focusLabel(Deck d) {
    if (d.menu.active())
      return d.menu.title + "  " + d.menu.items.get(d.menu.cursor).spoken(d.english);
    if (d.about.isOpen()) return d.about.focus(d);
    if (d.video.lost()) return d.tr("直播入口已关闭", "Live feed unavailable");
    if (d.studio.screen != null && !(d.studio.atRoot() && d.navigation)) return d.studio.focus();
    if (d.directory.current != null) return d.directory.current.focus(d);
    if (!d.navigation && d.pick >= 0 && d.page == RANKINGS && d.browse.page < d.browse.pages()) {
      List<Rankings.Row> rows = d.browse.ranking.pages.get(d.browse.page).rows;
      if (d.pick < rows.size()) {
        Rankings.Row r = rows.get(d.pick);
        return d.pickTeam || r.athlete == null ? r.team.name(d.english) : r.player;
      }
    }
    if (d.page == HOME_FILTER) return d.home.focus(d);
    if (ViewerOptions.active(d.page)) {
      ViewerOptions item = ViewerOptions.at(d);
      String label = item.title(d) + "  " + item.value(d, d.col);
      if (!d.video.service.open) return label;
      if (item == ViewerOptions.CHECK)
        label += "  " + d.video.service.version(d) + "  " + d.video.service.status(d);
      return label + "  " + item.note(d);
    }
    if (d.navigation) {
      if (d.nav == Deck.FILTER)
        return d.tr("筛选首页赛事", "Filter Home competitions") + "  " + d.home.count();
      if (d.nav == TabNavigation.FIND) return d.tr("查找", "Search");
      if (d.nav == Deck.LAYOUT) return ViewerOptions.MODE.title(d);
      if (d.nav == TabNavigation.RECAP) return d.tr("我错过了什么", "Catch up");
      if (d.nav == Deck.MANAGE_FOLLOWS) return d.tr("管理关注", "Manage follows");
      if (d.nav == Deck.ALERTS) return d.tr("比赛提醒", "Game alerts");
      return d.tabs.name(d.nav);
    }
    if (d.page == DISCOVER) return d.discover.focus();
    if (d.page == RANKINGS && d.data.special()) return d.data.focus();
    if (d.page == SCHEDULE && d.timeline.bar >= 0)
      return d.timeline.label(d.timeline.bar)
          + (d.timeline.period == null ? "" : "  " + d.timeline.period.label(d.english));
    if (d.page == FOLLOWING && d.list().isEmpty()) return emptyFollowing(d);
    if (d.filteredEmpty()) return d.tr("调整首页赛事", "Edit home competitions");
    if (d.page == HOME && d.list().isEmpty())
      return d.home.pending(d.boards)
          ? d.tr("正在读取赛程", "Loading games")
          : d.home.failed(d.boards) ? d.tr("重试", "Retry") : d.tr("查看赛程", "View schedule");
    if (d.page == DETAIL) {
      if (!d.tools && d.current().original != null)
        return d.current().status(d.english) + d.tr("  确认打开观赛设置", "  OK for viewing options");
      Match.Detail detail = d.boards.details(d.current());
      if (!d.tools && detail != null) {
        if (d.profiles && d.choices.player(detail, d.playerSide, d.extra) != null)
          return d.choices.player(detail, d.playerSide, d.extra).en;
        if (d.pick >= 0) {
          List<Match.Player> rows =
              d.tab == 1
                  ? detail.sides[d.playerSide].starters
                  : BoxScore.visible(d.current(), detail, d.extra % BoxScore.pages(detail));
          if (d.pick < rows.size()) return rows.get(d.pick).en;
        }
      }
      if (d.detailControls.periods)
        return d.leadPeriod == 0 ? d.tr("全场", "Full game") : LeadPlot.label(d.leadPeriod);
      if (!d.tools) return tabLabel(d, d.tab);
      if (d.col == 1 || d.col == 2) return d.current().teamAt(d.col - 1).name(d.english);
      if (d.col == Deck.DEFAULT_TOOL)
        return (d.defaultTab == d.tab ? d.tr("默认页", "Default tab") : d.tr("设为默认", "Set default"))
            + "  "
            + tabLabel(d, d.tab);
      if (d.col == Deck.WATCH_TOOL) return d.tr("看直播", "Watch live");
      if (d.col == 0) return d.tr("返回", "Back");
      if (d.col == 4) return d.tr("比赛分析", "Match center");
    } else if (d.page == HOME && d.mode != 1 && !d.inRail()) {
      if (d.action == Deck.WATCH) return d.tr("看直播", "Watch live");
      if (d.action == 0) return d.tr("比赛详情", "Game details");
      if (d.action == 2)
        return d.paused ? d.tr("继续轮播", "Resume rotation") : d.tr("暂停轮播", "Pause rotation");
    } else if (d.page == RANKINGS) {
      Browse b = d.browse;
      return b.league.label(d.english)
          + "  "
          + (b.nbaPlayers() ? b.basis(d.english) + "  " : "")
          + b.metric().average().title(d.english, b.league);
    } else if (d.page == SCHEDULE && !d.filterFocus && d.current() != null) {
      return d.current().spoken(d.english);
    } else if (d.page == SCHEDULE && d.filterFocus) {
      return d.filter == 0
          ? d.tr("全部赛事", "All competitions")
          : League.ALL.get(d.filter - 1).label(d.english);
    } else return "";
    return d.favorite(d.current()) ? d.tr("取消关注", "Unfollow") : d.tr("关注比赛", "Follow game");
  }
}
