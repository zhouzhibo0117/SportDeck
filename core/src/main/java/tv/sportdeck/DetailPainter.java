package tv.sportdeck;

import static tv.sportdeck.Match.*;
import static tv.sportdeck.Surface.*;

/** Detail panels retain the scoreboard while the heavier event payload is in flight. */
final class DetailPainter extends Painter {
  DetailPainter(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void draw(Match m) {
    draw(m, null);
  }

  void draw(Match m, AtlasPainter map) {
    if (m == null) return;
    Detail detail = d.boards.details(m);
    if (map == null)
      s.gradient(
          0,
          0,
          1920,
          512,
          true,
          new int[] {blend(bg, m.home.color, .16f), bg, blend(bg, m.away.color, .16f)},
          new float[] {0, .5f, 1});
    if (map == null)
      s.gradient(0, 0, 1920, 512, false, new int[] {alpha(bg, 0), bg}, new float[] {0, 1});
    else
      s.gradient(
          0,
          0,
          1920,
          1080,
          false,
          new int[] {alpha(bg, 0), alpha(bg, 60), bg},
          new float[] {0, .38f, 1});
    symbol(122, 87, Icon.BACK, d.tools && d.col == 0, false);
    league(m, 205, 87, 45);
    left(m.league.label(en), 244, 87, 480, 28, ink);
    boolean liveVideo = d.video.watchable(m, now);
    if (liveVideo) watchButton(1258, 87, 242, d.tools && d.col == Deck.WATCH_TOOL);
    String where = en ? m.venue : m.venueZh;
    caption(
        where.isEmpty() ? Icon.CALENDAR : Icon.LOCATION,
        Dates.format(m.start, "MM/dd") + (where.isEmpty() ? "" : "   ·   " + where),
        liveVideo ? 1115 : 1385,
        87,
        liveVideo ? 378 : 648,
        25,
        muted,
        RIGHT,
        false,
        false);
    boolean defaultTab = d.defaultTab == d.tab;
    control(1588, 53, 244, 68, 34, false);
    pill(
        1710,
        87,
        244,
        68,
        defaultTab ? Icon.CHECK : Icon.PIN,
        defaultTab ? t("默认页", "Default tab") : t("设为默认", "Set default"),
        defaultTab,
        d.tools && d.col == Deck.DEFAULT_TOOL);
    symbol(1534, 87, Icon.CENTER_HUB, d.tools && d.col == 4, false);
    symbol(1440, 87, d.favorite(m) ? Icon.STARRED : Icon.STAR, d.tools && d.col == 3, false);
    if (d.tools && (d.col == 1 || d.col == 2)) {
      float x = d.col == 1 ? 84 : 1194;
      control(x, 151, 642, 158, 39, false);
      ring(x, 151, 642, 158, 39);
    }
    right(m.home.name(en), 565, 230, 473, 42, ink);
    badge(m.home, 646, 230, 126);
    mid(m.state == State.PRE ? Dates.format(m.start, "HH:mm") : m.score(), 960, 208, 446, 88, ink);
    centered(
        statusIcon(m),
        m.state == State.PRE ? m.status(en) : phase(m, false),
        960,
        282,
        460,
        26,
        m.live() ? red : muted);
    badge(m.away, 1274, 230, 126);
    left(m.away.name(en), 1355, 230, 475, 42, ink);
    control(389, 327, 1142, 78, 39, false);
    for (int i = 0; i < Deck.DETAIL_TABS; i++)
      pill(
          960 + (i - 2f) * 225,
          366,
          205,
          62,
          TABS[i],
          tab(i),
          i == d.tab,
          i == d.tab && !d.tools && !d.profiles && d.pick < 0);
    boolean statsDelayed =
        detail != null
            && (d.boards.detailError.equals(m.key) || m.live() && now - detail.fetched > 60000);
    if (statsDelayed) heading(Icon.WARNING, t("统计延迟", "Stats delayed"), 1558, 366, 274, 24, orange);
    s.beginContent();
    String foot = sync(m);
    Icon footIcon = syncIcon(m);
    Hint more = null, select = null;
    if (detail == null) {
      empty(
          d.boards.detailError.equals(m.key)
              ? t("暂时无法读取详情", "Details unavailable")
              : t("正在读取比赛数据", "Loading game details"),
          t("比分照常更新，详情会自动重试", "Scores update independently. Details retry automatically."),
          960,
          661,
          1450);
    } else {
      DetailPanels panels = new DetailPanels(s, d, now, m, detail);
      int total = d.infoCount(m), index = d.extra % total;
      if (total > 1) more = new Hint(Icon.DOWN, t("换一组  ", "Next  ") + (index + 1) + " / " + total);
      if (d.tab == 4) {
        new BoxScore(s, d, now, m, detail).draw(index);
        if (index >= 2) select = hint(Icon.OK, "选择球员", "Pick player");
        if (total > 1)
          more = new Hint(Icon.UPDOWN, t("翻页  ", "Page  ") + (index + 1) + " / " + total);
        if (m.state != State.PRE) {
          footIcon = index < 2 ? Icon.TABLE : Icon.PEOPLE;
          foot =
              index < 2
                  ? t("球队统计   ·   向下查看球员明细", "Team stats   ·   Down for player lines")
                  : t("已出场球员   ·   按本场表现排序", "Players who appeared   ·   Game stats");
        }
      } else if (d.tab == 3) {
        InsightsPainter insights = new InsightsPainter(s, d, now, m, detail);
        if (index == 0 && m.scored()) {
          footIcon = Icon.INSIGHTS;
          insights.rates();
          more = hint(Icon.DOWN, "球队荣誉", "Team honours");
          foot = t("按本场数据计算   ·   左为主队，右为客队", "Game calculations   ·   Home left, away right");
        } else {
          footIcon = Icon.CUP;
          insights.honors();
          more = total > 1 ? hint(Icon.UP, "高阶数据", "Advanced stats") : null;
          foot =
              m.nba()
                  ? t("近十季 NBA 总冠军", "NBA champions over ten seasons")
                  : t(
                      "收录主要联赛及杯赛冠军   ·   按赛季结束年或届次",
                      "Selected titles   ·   Season ending year or edition");
        }
      } else if (d.tab == 2) {
        if (d.profiles) new InsightsPainter(s, d, now, m, detail).profiles(index);
        else panels.players(index);
        if (detail.pairs() > 0) {
          more =
              total > 1
                  ? new Hint(Icon.DOWN, t("换人  ", "Next player  ") + (index + 1) + " / " + total)
                  : null;
          select =
              d.profiles ? hint(Icon.OK, "个人档案", "Open player") : hint(Icon.OK, "球员资料", "Profiles");
          if (d.profiles) {
            footIcon = Icon.PEOPLE;
            foot = t("当前球员资料", "Current profiles");
          }
        }
      } else if (d.tab == 1) {
        if (m.state == State.PRE)
          empty(
              m.nba() ? t("等待开赛", "Waiting for tipoff") : t("首发尚未公布", "Lineups pending"),
              m.nba()
                  ? t("开赛后显示实际出手位置", "Shot locations appear after tipoff")
                  : t("球队公布首发后显示阵型", "Formations appear when confirmed"),
              960,
              660,
              1400);
        else {
          for (int i = 0; i < 2; i++)
            if (m.nba()) panels.court(i);
            else panels.pitch(i, index > 0);
          if (!m.nba()
              && (!detail.sides[0].starters.isEmpty() || !detail.sides[1].starters.isEmpty()))
            select = hint(Icon.OK, "选择球员", "Pick player");
          if (!m.nba() && total > 1)
            more =
                index == 0
                    ? hint(Icon.DOWN, "首发全名", "Full names")
                    : hint(Icon.DOWN, "阵型", "Formation");
          footIcon = m.nba() ? Icon.RIM : index > 0 || total == 1 ? Icon.JERSEY : Icon.TACTICS;
          foot =
              m.nba()
                  ? t(
                      "● 命中    × 未中    ·    不含罚球和超远压哨球",
                      "● Made   × Missed   ·   Excludes free throws and heaves")
                  : index > 0 || total == 1
                      ? t("首发名单   ·   球衣号码", "Starting lineups   ·   Shirt numbers")
                      : t(
                          "首发阵型示意   ·   两队均向右进攻",
                          "Starting formations   ·   Both teams attack right");
        }
      } else if (m.state == State.PRE) {
        panels.recent(0);
        panels.recent(1);
      } else if (m.nba()) {
        panels.lead();
        if (index == 0) panels.periods();
        else panels.stats();
      } else {
        panels.moments(index);
        panels.stats();
      }
      if (statsDelayed) {
        footIcon = Icon.WARNING;
        foot = t("详情上次更新  ", "Stats last updated  ") + Dates.format(detail.fetched, "HH:mm:ss");
      }
    }
    if (d.tools)
      footer(
          footIcon,
          foot,
          hint(Icon.LEFTRIGHT, "选择", "Select"),
          (d.col == 1 || d.col == 2)
              ? hint(Icon.OK, "球队档案", "Open team")
              : hint(Icon.OK, "确认", "Confirm"),
          hint(Icon.DOWN, "切换视图", "Tabs"));
    else if (d.pick >= 0 && d.tab == 1)
      footer(
          footIcon,
          foot,
          hint(Icon.DPAD, "选择首发", "Select player"),
          hint(Icon.OK, "个人档案", "Open player"),
          hint(Icon.RETURN, "名单", "Lineup"));
    else if (d.pick >= 0)
      footer(
          footIcon,
          foot,
          hint(Icon.UPDOWN, "选择球员", "Pick player"),
          hint(Icon.OK, "个人档案", "Open player"),
          hint(Icon.RETURN, "统计", "Stats"));
    else if (d.profiles)
      footer(
          footIcon,
          foot,
          hint(Icon.LEFTRIGHT, "选择球员", "Choose player"),
          select,
          more,
          hint(Icon.RETURN, "对比", "Compare"));
    else
      footer(
          footIcon,
          foot,
          hint(Icon.LEFTRIGHT, "切换视图", "Tabs"),
          d.extra == 0 ? hint(Icon.UP, "选球队", "Teams") : null,
          more,
          select == null ? hint(Icon.RETURN, "上一页", "Return") : select);
  }

  void prepareShots(Match m, Detail data) {
    new DetailPanels(s, d, now, m, data).prepareShots();
  }
}
