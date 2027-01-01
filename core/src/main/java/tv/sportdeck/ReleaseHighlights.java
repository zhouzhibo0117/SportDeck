package tv.sportdeck;

/** The signed build and the short release notes share these exact bilingual highlights. */
final class ReleaseHighlights {
  static final String VERSION = "1.2.1";

  static AboutContent page(Deck d) {
    return new AboutContent(d.tr("本版更新", "What’s new") + "    " + d.about.version())
        .add(
            Icon.STAR,
            d.tr("队徽动效", "Animated logos"),
            d.tr(
                "30 支 NBA 球队和 457 家足球俱乐部有了专属队徽动效，可在设置中关闭",
                "See custom animations for 30 NBA teams and 457 football clubs. Turn them off in"
                    + " Settings."))
        .add(
            Icon.LIVE,
            d.tr("直播看数据", "Live game stats"),
            d.tr(
                "全屏按左键看球队统计，上下切换比赛详情，按右键收起",
                "Press Left in full screen for team stats, Up or Down for game details and Right"
                    + " to close."))
        .add(
            Icon.PEOPLE,
            d.tr("球员数据", "Player stats"),
            d.tr(
                "再按左键看球员数据，上下选人，左右换队，按返回回到上一页",
                "Press Left again for player stats. Use Up or Down to pick a player and Left or"
                    + " Right to switch teams."));
  }
}
