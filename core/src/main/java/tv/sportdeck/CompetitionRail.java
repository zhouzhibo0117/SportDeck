package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;

/** Same league geometry in Games and Data. */
final class CompetitionRail extends Painter {
  CompetitionRail(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  static void controls(SpokenControls c, Deck d, long now) {
    boolean all = d.page == SCHEDULE;
    int pos = all ? d.filter : d.browse.league.position();
    int begin = windowStart(pos, League.ALL.size() + (all ? 1 : 0), 9);
    for (int i = begin; i < begin + 9; i++) {
      League league = all && i == 0 ? null : League.ALL.get(i - (all ? 1 : 0));
      int index = i;
      c.button(
          league == null ? d.tr("全部赛事", "All competitions") : league.label(d.english),
          88,
          268 + (i - begin) * 77,
          369,
          67,
          pos == i,
          () -> {
            d.navigation = false;
            d.pick = d.timeline.bar = -1;
            if (all) {
              d.timeline.autoSelect = true;
              d.filter = index;
              d.filterFocus = true;
            } else {
              if (d.browse.league != league) {
                d.browse.enter(league);
              }
              d.browse.focus = Browse.Focus.LEAGUE;
              d.data.control(-1);
            }
            d.reconcile(now);
          });
      c.identify("competition/" + (league == null ? "all" : league.key));
    }
  }

  void draw(boolean focused) {
    boolean all = d.page == SCHEDULE;
    int pos = all ? d.filter : d.browse.league.position();
    int total = League.ALL.size() + (all ? 1 : 0);
    int begin = leagueWindow(pos, total, 9, 268, 9 * 77);
    for (int i = begin; i < begin + 9; i++) {
      League l = all && i == 0 ? null : League.ALL.get(i - (all ? 1 : 0));
      float y = 268 + (i - begin) * 77;
      if (i > begin && (l == League.NBA || l.startsGroup()))
        s.line(102, y - 5, 435, y - 5, 1.5f, alpha(muted, 48));
      if (pos == i) s.box(88, y, 369, 67, 19, soft);
      if (pos == i && focused && !d.navigation) ring(88, y, 369, 67, 19);
      if (!competitionBadge(l, 123, y + 33, 39))
        (l == null ? Icon.GRID : l.basketball() ? Icon.BASKETBALL : Icon.BALL)
            .draw(s, 123, y + 33, 35, pos == i ? blue : muted);
      left(
          l == null ? t("全部赛事  ·  ", "All competitions  ·  ") + League.ALL.size() : l.label(en),
          160,
          y + 33,
          275,
          27,
          all && l != null && d.timeline.period == null && d.boards.failed(l)
              ? red
              : pos == i ? ink : muted);
    }
  }

  void timeBar() {
    GamePeriod period = d.timeline.period;
    int[] edges = GameTimeline.EDGES;
    control(80, 166, edges[edges.length - 1] - 80, 82, 41, false);
    for (int i = 0; i < GameTimeline.ICONS.length; i++) {
      int width = edges[i + 1] - edges[i] - 8;
      boolean selected =
          period != null
              && (period.unit == GamePeriod.Unit.WEEK
                  ? i == 0 && period.contains(now)
                  : i == (period.unit == GamePeriod.Unit.NIGHT ? 5 : 3));
      pill(
          edges[i] + width / 2f,
          207,
          width,
          66,
          GameTimeline.ICONS[i],
          d.timeline.label(i),
          selected || i == 6 && d.timeline.followingOnly,
          !d.navigation && d.timeline.bar == i);
    }
    if (period != null) {
      boolean night = period.unit == GamePeriod.Unit.NIGHT;
      if (night) new GuideCues(this).night(period, 1236, 207, 454, 26);
      left(period.label(en), night ? 1236 : 1210, 207, night ? 454 : 480, 26, ink);
    }
  }

  void hints() {
    footer(
        Icon.CLOCK,
        t("当地时间", "Local time"),
        hint(Icon.LEFTRIGHT, "选择", "Select"),
        hint(Icon.CALENDAR, "频道键切换日期", "CH ± Dates"),
        hint(Icon.OK, "打开", "Open"),
        hint(Icon.DOWN, "进入列表", "Browse"),
        hint(Icon.RETURN, "页签", "Tabs"));
  }
}
