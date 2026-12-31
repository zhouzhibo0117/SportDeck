package tv.sportdeck;

/** The signed build and the short release notes share these exact bilingual highlights. */
final class ReleaseHighlights {
  static final String VERSION = "1.2.0-beta.1";

  static AboutContent page(Deck d) {
    return new AboutContent(d.tr("本版更新", "What’s new") + "    " + d.about.version())
        .add(
            Icon.LIVE,
            d.tr("看直播", "Live TV"),
            d.tr(
                "比分条突出队徽和比赛钟，按上键按编号选源",
                "See both crests and the game clock. Press Up to choose a numbered feed."))
        .add(
            Icon.CALENDAR,
            d.tr("找比赛", "Find a game"),
            d.tr(
                "按星期查看已载场次，星标标出关注的比赛",
                "Browse by weekday. Stars mark followed games in the loaded schedule."))
        .add(
            Icon.INSIGHTS,
            d.tr("看分析", "Explore stats"),
            d.tr(
                "对照双方数据，查看射门分布、球员表现和赛季荣誉",
                "Compare teams, shot locations, player stats and season honours."));
  }
}
