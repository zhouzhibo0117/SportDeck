package tv.sportdeck;

/** The signed build and the short release notes share these exact bilingual highlights. */
final class ReleaseHighlights {
  static final String VERSION = "1.2.2";

  static AboutContent page(Deck d) {
    return new AboutContent(d.tr("本版更新", "What’s new") + "    " + d.about.version())
        .add(
            Icon.STAR,
            d.tr("比赛动效", "Game motion"),
            d.tr(
                "新增 120 项短动效，覆盖比分、赛程、排名、球员档案和直播控件等界面",
                "See 120 short transitions across scores, schedules, standings, profiles and live controls."))
        .add(
            Icon.LIVE,
            d.tr("比分和投篮", "Scores and shots"),
            d.tr(
                "追平时比分横线短暂变成等号，NBA 投篮图在出手位置标记命中或未中",
                "The dash becomes an equals sign on a tie. New NBA shots appear where they were taken."))
        .add(
            Icon.PEOPLE,
            d.tr("NBA 排名", "NBA standings"),
            d.tr(
                "一颗球区分整场和半场胜差，长连胜或连败只展示首尾台阶，保留完整数字",
                "One ball shows whole and half games behind. Long streaks keep the exact count."));
  }
}
