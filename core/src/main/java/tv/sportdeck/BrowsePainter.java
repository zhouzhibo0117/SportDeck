package tv.sportdeck;

import static tv.sportdeck.Browse.Focus.*;
import static tv.sportdeck.Surface.*;

import java.util.List;

/** League selection, time/category controls, and one readable page of results. */
final class BrowsePainter extends Painter {
  private final Browse b;
  private final boolean history;
  private final boolean active;

  BrowsePainter(Surface s, Deck d, long now) {
    super(s, d, now);
    b = d.browse;
    history = d.page == Deck.Page.HISTORY;
    active = !d.navigation;
  }

  void draw(AtlasPainter map) {
    heading(
        history ? Icon.HISTORY : Icon.PODIUM,
        history ? t("历史赛果", "Results") : t("排行榜", "Rankings"),
        88,
        207,
        256,
        43,
        ink);
    int firstLeague = leagueWindow(b.league.position(), League.ALL.size(), 8, 278, 680);
    for (int i = 0; i < 8; i++) {
      League l = League.ALL.get(firstLeague + i);
      float y = 278 + i * 85;
      if (i > 0 && l.startsGroup()) s.line(102, y - 6, 433, y - 6, 1.5f, alpha(muted, 48));
      boolean selected = l == b.league;
      if (selected) s.box(88, y, 362, 72, 21, soft);
      if (selected && active && b.focus == LEAGUE) ring(88, y, 362, 72, 21);
      Match sample = d.boards.games(l).isEmpty() ? null : d.boards.games(l).get(0);
      if (sample != null) league(sample, 128, y + 36, 41);
      else
        (l.basketball() ? Icon.BASKETBALL : Icon.BALL)
            .draw(s, 128, y + 36, 34, selected ? blue : muted);
      left(l.label(en), 167, y + 36, 251, 28, selected ? ink : muted);
    }
    if (history) history(map.regionLabel());
    else rankings(map.regionLabel());
    if (!b.hasRows(history)) {
      String title =
          b.pending > 0
              ? t("正在读取数据", "Loading…")
              : b.failed > 0
                  ? t("数据暂时不可用", "Data unavailable")
                  : history
                      ? t("本周没有已完场的比赛", "No results this week")
                      : (b.ranking == null ? "" : b.ranking.season + "   ")
                          + t("暂无排名数据", "No rankings available");
      String sub =
          b.pending > 0
              ? b.league.label(en)
              : b.failed > 0
                  ? t("按确认键重试", "Press OK to retry")
                  : history
                      ? t("在日期栏按左键查看前一周", "Press left on the dates to see the previous week")
                      : t("可切换赛事或榜单", "Try a different league or category");
      empty(title, sub, 1166, 566, 1220);
    }
    boolean loading = b.pending > 0 && !b.hasRows(history);
    Icon symbol =
        b.failed > 0
            ? Icon.WARNING
            : loading
                ? Icon.SYNC
                : history
                    ? Icon.CLOCK
                    : b.metric() == Rankings.Metric.TABLE ? Icon.TABLE : Icon.forMetric(b.metric());
    String note =
        b.failed > 0
            ? t("部分数据未加载  ·  确认重试", "Partial data  ·  OK to retry")
            : loading
                ? t("正在更新…", "Updating…")
                : history
                    ? t("按电视当地时间显示", "Local kickoff times")
                    : b.metric() == Rankings.Metric.TABLE
                        ? (b.league.basketball()
                            ? t("胜差按分区榜首计算", "GB from conference leader")
                            : b.league.groups()
                                ? t("每页显示一个小组", "One group per page")
                                : t("净胜球 = 进球 − 失球", "GD = goals scored − goals conceded"))
                        : b.league.basketball()
                            ? t("场均数据   ·   前 20 名", "Per game   ·   Top 20")
                            : t("赛季累计", "Season totals");
    if (b.focus == LEAGUE)
      footer(
          symbol,
          note,
          hint(Icon.UPDOWN, "选赛事", "League"),
          history ? hint(Icon.RIGHT, "选日期", "Dates") : hint(Icon.RIGHT, "选榜单", "Category"),
          hint(Icon.OK, "查看", "Open"));
    else if (b.focus == OPTIONS) {
      if (history)
        footer(
            symbol,
            note,
            hint(Icon.LEFTRIGHT, "换周", "Week"),
            hint(Icon.CALENDAR, "频道键跨四周", "CH ±  Four weeks"),
            hint(Icon.DOWN, "选比赛", "Games"),
            hint(Icon.RETURN, "赛事", "Leagues"));
      else
        footer(
            symbol,
            note,
            hint(Icon.LEFTRIGHT, "换榜单", "Category"),
            hint(Icon.DOWN, "查看排名", "View ranking"),
            hint(Icon.RETURN, "赛事", "Leagues"));
    } else if (history)
      footer(
          symbol,
          note,
          hint(Icon.UPDOWN, "选比赛", "Select game"),
          hint(Icon.OK, "详情", "Details"),
          hint(Icon.RETURN, "日期", "Dates"));
    else if (d.pick >= 0)
      footer(
          symbol,
          note,
          hint(Icon.UPDOWN, "选行", "Row"),
          b.metric() != Rankings.Metric.TABLE
              ? hint(Icon.LEFTRIGHT, "球员 / 球队", "Player / team")
              : null,
          hint(Icon.OK, "档案", "Details"),
          hint(Icon.RETURN, "翻页", "Pages"));
    else
      footer(
          symbol,
          note,
          hint(Icon.UPDOWN, "翻页", "Change page"),
          hint(Icon.OK, "选择条目", "Select row"),
          hint(Icon.RETURN, "榜单", "Categories"));
  }

  private void history(String area) {
    if (b.week == null) return;
    boolean hot = active && b.focus == OPTIONS;
    s.box(493, 173, 578, 69, 35, hot ? ink : card);
    if (hot) ring(493, 173, 578, 69, 35);
    arrow(533, 207, -1, .86f, hot ? bg : ink);
    centered(Icon.CALENDAR, b.week.label(), 780, 207, 449, 29, hot ? bg : ink);
    if (b.weeksAgo > 0) arrow(1030, 207, 1, .86f, hot ? bg : ink);
    if (!area.isEmpty() && b.focus == RESULTS && !b.results.isEmpty())
      heading(Icon.LOCATION, area, 1104, 207, 325, 27, muted);
    else
      left(
          b.weeksAgo == 0
              ? t("最近 7 天", "Last 7 days")
              : t(b.weeksAgo + " 周前", b.weeksAgo + (b.weeksAgo == 1 ? " week ago" : " weeks ago")),
          1104,
          207,
          304,
          27,
          muted);
    int total = b.results.size(), i = b.index(), start = i / 6 * 6;
    if (total > 0)
      right(
          t(total + " 场", total + (total == 1 ? " game" : " games"))
              + "     "
              + (start / 6 + 1)
              + " / "
              + ((total + 5) / 6),
          1824,
          207,
          346,
          26,
          muted);
    for (int j = start; j < Math.min(start + 6, total); j++) {
      float y = 276 + (j - start) * 115;
      Match m = b.results.get(j);
      boolean chosen = active && b.focus == RESULTS && i == j;
      mapRow(493, y, 1339, 102, 24, chosen);
      if (chosen) ring(493, y, 1339, 102, 24);
      left(Dates.format(m.start, "MM/dd"), 523, y + 34, 114, 27, ink);
      text(Dates.format(m.start, "HH:mm"), 523, y + 69, 114, 22, false, LEFT, muted);
      right(m.home.name(en), 1018, y + 51, 358, 29, ink);
      badge(m.home, 1067, y + 51, 59);
      mid(m.score(), 1210, y + 38, 201, 38, ink);
      centered(statusIcon(m), m.status(en), 1210, y + 76, 189, 21, muted);
      badge(m.away, 1353, y + 51, 59);
      left(m.away.name(en), 1402, y + 51, 341, 29, ink);
      if (d.favorite(m)) star(1786, y + 51, 16, true, orange);
      else arrow(1786, y + 51, 1, .82f, muted);
    }
  }

  private void rankings(String area) {
    List<Rankings.Metric> tabs = Rankings.Metric.forLeague(b.league);
    float step = b.league.basketball() ? 215 : 240;
    control(493, 167, step * tabs.size() + 16, 80, 40, false);
    for (int i = 0; i < tabs.size(); i++) {
      boolean selected = b.metricIndex == i;
      pill(
          501 + (i + .5f) * step,
          207,
          step - 6,
          64,
          Icon.forMetric(tabs.get(i)),
          tabs.get(i).title(en, b.league),
          selected,
          active && b.focus == OPTIONS && selected);
    }
    if (!area.isEmpty() && !b.league.basketball())
      caption(Icon.LOCATION, area, 1824, 207, 544, 27, muted, RIGHT, false, false);
    if (b.pages() == 0) return;
    Rankings r = b.ranking;
    Rankings.Page page = r.pages.get(b.page);
    String caption = page.title(en);
    String title = b.league.label(en) + (caption.isEmpty() ? "" : "   ·   " + caption);
    heading(Icon.forMetric(b.metric()), title, 500, 304, 889, 32, ink);
    String count = (b.page + 1) + " / " + b.pages();
    right((r.season.isEmpty() ? "" : r.season + "      ") + count, 1824, 304, 376, 25, muted);
    boolean table = b.metric() == Rankings.Metric.TABLE, nba = b.league.basketball();
    String[] labels =
        (table
                ? (nba
                    ? t("胜|负|胜率|胜差|得分|失分|近况|近十场", "W|L|PCT|GB|PPG|OPP|STRK|L10")
                    : t("场|胜|平|负|进球|失球|净胜|积分", "GP|W|D|L|GF|GA|GD|PTS"))
                : (nba
                    ? t("场|得分|篮板|助攻|抢断|盖帽", "GP|PTS|REB|AST|STL|BLK")
                    : t(
                        "出场|" + (b.metric() == Rankings.Metric.GOALS ? "进球" : "助攻"),
                        "GP|" + (b.metric() == Rankings.Metric.GOALS ? "Goals" : "Assists"))))
            .split("[|]");
    int primary = table ? (nba ? 2 : 7) : nba ? b.metricIndex : 1;
    // Keep the player column wide enough for compound names and reserve a full NBA team name.
    float first = table ? 1014 : nba ? 1306 : 1460;
    float stepCell = (1808 - first) / labels.length;
    float h = 68 * page.rows.size() + 70;
    mapRow(493, 350, 1339, h, 29, false);
    if (active && b.focus == RESULTS && d.pick < 0) ring(493, 350, 1339, h, 29);
    s.box(
        first + primary * stepCell + 2,
        360,
        stepCell - 4,
        h - 20,
        16,
        blend(card, blue, dark ? .12f : .08f));
    mid("#", 540, 385, 55, 23, muted);
    heading(
        table ? Icon.JERSEY : Icon.PEOPLE,
        table ? t("球队", "Team") : t("球员", "Player"),
        599,
        385,
        234,
        24,
        muted);
    if (!table) heading(Icon.JERSEY, t("球队", "Team"), nba ? 980 : 1118, 385, 178, 24, muted);
    for (int i = 0; i < labels.length; i++)
      mid(
          labels[i],
          first + (i + .5f) * stepCell,
          385,
          stepCell - 7,
          23,
          i == primary ? blue : muted);
    for (int j = 0; j < page.rows.size(); j++) {
      Rankings.Row row = page.rows.get(j);
      float y = 450 + 68 * j;
      if (d.pick == j) {
        float teamX = nba ? 976 : 1116;
        float x = table ? 512 : d.pickTeam ? teamX - 10 : 584;
        float end = table ? 1812 : d.pickTeam ? first - 10 : teamX - 22;
        s.box(x, y - 29, end - x, 58, 15, blend(card, blue, .14f));
        ring(x, y - 28, end - x, 56, 15);
      }
      s.line(518, y - 34, 1802, y - 34, 1.35f, alpha(muted, dark ? 42 : 56));
      mid(
          row.rank == 0 ? "–" : String.valueOf(row.rank),
          540,
          y,
          63,
          25,
          row.rank == 1 ? orange : muted);
      if (table) {
        badge(row.team, 617, y, 44);
        teamLabel(row.team.name(en), 658, y, first - 671, 27, ink);
      } else {
        float teamX = nba ? 976 : 1116;
        playerLabel(row.player, 598, y, teamX - 614, 27, LEFT);
        badge(row.team, teamX + 20, y, 40);
        teamLabel(row.team.name(en), teamX + 54, y, first - teamX - 67, 24, muted);
      }
      for (int i = 0; i < labels.length; i++)
        text(
            row.cells[i],
            first + (i + .5f) * stepCell,
            y,
            stepCell - 8,
            i == primary ? 29 : 25,
            i == primary,
            CENTER,
            i == primary ? blue : ink);
    }
  }
}
