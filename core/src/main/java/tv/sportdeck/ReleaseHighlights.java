package tv.sportdeck;

/** The signed build and the short release notes share these exact bilingual highlights. */
final class ReleaseHighlights {
  static final String VERSION = "1.2.0-beta.3";

  static AboutContent page(Deck d) {
    return new AboutContent(d.tr("本版更新", "What’s new") + "    " + d.about.version())
        .add(
            Icon.LIVE,
            d.tr("看直播", "Live TV"),
            d.tr(
                "比分条增添赛事标志，自动导播用进度条提示切换",
                "See the competition badge on the score strip and follow the Auto Director progress"
                    + " bar."))
        .add(
            Icon.CALENDAR,
            d.tr("找比赛", "Find a game"),
            d.tr(
                "日历右上角标出场次，淘汰赛双方队名与比分同排显示",
                "Find games by count badges on the calendar. See each knockout result on one"
                    + " line."))
        .add(
            Icon.INSIGHTS,
            d.tr("看分析", "Explore stats"),
            d.tr(
                "连续得分的时间上下对齐，同一时刻的每次罚球都可单独查看",
                "Scan scoring times in one column and review each free throw at the same clock"
                    + " time."));
  }
}
