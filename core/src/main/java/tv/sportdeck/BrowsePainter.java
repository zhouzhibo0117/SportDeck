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
        360,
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
                      ? b.day.isEmpty()
                          ? t("本周没有已完场的比赛", "No results this week")
                          : t("当天没有已完场的比赛", "No results on this date")
                      : (b.ranking == null ? "" : b.ranking.season + "   ")
                          + t("暂无排名数据", "No rankings available");
      String sub =
          b.pending > 0
              ? b.league.label(en)
              : b.failed > 0
                  ? t("按确认键重试", "Press OK to retry")
                  : history
                      ? b.day.isEmpty()
                          ? t("在日期栏按左键查看前一周", "Press left on the dates to see the previous week")
                          : t("按返回查看整周", "Press Back for the whole week")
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
            ? b.focus == RESULTS ? t("部分数据未更新", "Partial update") : t("确认重试", "OK to retry")
            : loading
                ? t("正在更新…", "Updating…")
                : history
                    ? t("按电视当地时间显示", "Local kickoff times")
                    : b.metric() == Rankings.Metric.TABLE
                        ? (b.league.basketball()
                            ? t("胜差按分区榜首计算", "GB from conference leader")
                            : b.league.groups()
                                ? t("每页显示一个小组", "One group per page")
                                : t("净胜球", "Goal difference"))
                        : b.league.basketball()
                            ? t("场均数据", "Per game")
                            : t("赛季累计", "Season totals");
    if (b.focus == OPTIONS && b.shortcut > 0) {
      footer(
          Icon.BRACKET,
          b.league.label(en),
          hint(Icon.LEFTRIGHT, "切换", "Switch"),
          hint(Icon.OK, "打开", "Open"),
          hint(Icon.RETURN, "赛事", "Leagues"));
    } else if (b.focus == LEAGUE)
      footer(
          symbol,
          note,
          hint(Icon.UPDOWN, "选赛事", "League"),
          hint(Icon.LEFT, "分类", "Groups"),
          history ? hint(Icon.RIGHT, "选日期", "Dates") : hint(Icon.RIGHT, "选榜单", "Category"),
          b.failed > 0 ? hint(Icon.OK, "重试", "Retry") : hint(Icon.OK, "查看", "Open"));
    else if (b.focus == OPTIONS) {
      if (history)
        footer(
            symbol,
            note,
            BracketSeason.supports(b.league) && b.weeksAgo == 0
                ? hint(Icon.LEFTRIGHT, "上周 · 对阵图", "Previous week · Bracket")
                : hint(Icon.LEFTRIGHT, "换周", "Week"),
            hint(Icon.CALENDAR, "频道键跨四周", "CH ±  Four weeks"),
            b.failed > 0 ? hint(Icon.OK, "重试", "Retry") : hint(Icon.OK, "选日期", "Dates"),
            !b.results.isEmpty() ? hint(Icon.DOWN, "选比赛", "Games") : null,
            b.day.isEmpty() ? hint(Icon.RETURN, "赛事", "Leagues") : hint(Icon.RETURN, "整周", "Week"));
      else
        footer(
            symbol,
            note,
            hint(Icon.LEFTRIGHT, "换榜单", "Category"),
            b.failed > 0
                ? hint(Icon.OK, "重试", "Retry")
                : b.pages() > 0 ? hint(Icon.DOWN, "查看排名", "View ranking") : null,
            hint(Icon.RETURN, "赛事", "Leagues"));
    } else if (history)
      footer(
          symbol,
          note,
          hint(Icon.UPDOWN, "选比赛", "Select game"),
          hint(Icon.RIGHT, "选日期", "Dates"),
          hint(Icon.OK, "详情", "Details"),
          hint(Icon.RETURN, "日期", "Dates"));
    else if (d.pick >= 0)
      footer(
          symbol,
          note,
          hint(Icon.UPDOWN, "选行", "Row"),
          b.pages() > 1 ? hint(Icon.GRID, "频道键翻页", "CH ± Pages") : null,
          b.metric() != Rankings.Metric.TABLE
              ? hint(Icon.LEFTRIGHT, "球员 / 球队", "Player / team")
              : hint(Icon.RIGHT, "相邻球队", "Neighbors"),
          hint(Icon.OK, "档案", "Details"),
          hint(Icon.RETURN, "翻页", "Pages"));
    else
      footer(
          symbol,
          note,
          hint(Icon.UPDOWN, "翻页", "Change page"),
          b.hasGroups()
              ? (b.hasExtraColumns()
                  ? hint(Icon.RIGHT, "分组与数据列", "Groups & columns")
                  : hint(Icon.RIGHT, "切换分组", "Groups"))
              : b.hasExtraColumns() ? hint(Icon.RIGHT, "数据列", "Columns") : null,
          hint(Icon.OK, "选择条目", "Select row"),
          hint(Icon.RETURN, "榜单", "Categories"));
  }

  private void history(String area) {
    if (b.week == null) return;
    boolean hot = active && b.focus == OPTIONS && b.shortcut == 0;
    s.box(493, 173, 578, 69, 35, hot ? ink : card);
    if (hot) ring(493, 173, 578, 69, 35);
    arrow(533, 207, -1, .86f, hot ? bg : ink);
    centered(
        Icon.CALENDAR,
        b.day.isEmpty() ? b.week.label(en) : Dates.pretty(b.day, en),
        780,
        207,
        449,
        29,
        hot ? bg : ink);
    if (b.weeksAgo > 0) arrow(1030, 207, 1, .86f, hot ? bg : ink);
    if (BracketSeason.supports(b.league)) {
      for (int k = 1; k <= 3; k++) {
        boolean current = active && b.focus == OPTIONS && b.shortcut == k;
        float x = 1168 + 174 * (k - 1);
        s.box(x - 82, 174, 164, 66, 33, card);
        pill(
            x,
            207,
            164,
            66,
            k == Browse.DRAW ? Icon.BRACKET : k == Browse.SEASON ? Icon.CALENDAR : Icon.TABLE,
            Browse.shortcutLabel(k, en),
            current,
            current);
      }
    } else if (!area.isEmpty() && b.focus == RESULTS && !b.results.isEmpty())
      heading(Icon.LOCATION, area, 1104, 207, 325, 27, muted);
    else
      left(
          !b.day.isEmpty()
              ? t("单日赛果", "One day")
              : b.weeksAgo == 0
                  ? t("最近 7 天", "Last 7 days")
                  : t(
                      b.weeksAgo + " 周前",
                      b.weeksAgo + (b.weeksAgo == 1 ? " week ago" : " weeks ago")),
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
          BracketSeason.supports(b.league) ? 204 : 346,
          26,
          muted);
    for (int j = start; j < Math.min(start + 6, total); j++) {
      float y = 276 + (j - start) * 115;
      Match m = b.results.get(j);
      boolean chosen = active && b.focus == RESULTS && i == j;
      mapRow(493, y, 1339, 102, 24, chosen);
      if (chosen) ring(493, y, 1339, 102, 24);
      if (chosen) new BoardEffects(s, d, now).restore(m, 506, y + 99, 1313);
      String day = Dates.format(m.start, "yyyyMMdd");
      if (j == start || !day.equals(Dates.format(b.results.get(j - 1).start, "yyyyMMdd"))) {
        s.box(523, y + 12, 78, 78, 16, dark ? 0xff25344b : 0xffe4eefb);
        mid(Dates.format(m.start, en ? "MMM" : "M月"), 562, y + 33, 75, 22, blue);
        mid(Dates.format(m.start, "d"), 562, y + 65, 72, 34, ink);
      } else s.line(562, y + 19, 562, y + 83, 3, alpha(blue, 95));
      mid(Dates.format(m.start, "HH:mm"), 669, y + 51, 105, 31, ink);
      boolean advanced = m.context.confirmed(m);
      int inset = advanced && m.teamAt(0).id.equals(m.context.advancing) ? 30 : 0;
      teamLabel(m.teamAt(0).name(en), 1018 - inset, y + 51, 280 - inset, 29, RIGHT, ink);
      badge(m.teamAt(0), 1067, y + 51, 70, 59);
      mid(m.displayScore(), 1210, y + 38, 201, 38, ink);
      mid(
          m.context.series() && !m.nba()
              ? (m.context.seriesLabel(m, en) + (m.teamAt(0).pens >= 0 ? " · " + m.status(en) : ""))
              : m.status(en),
          1210,
          y + 76,
          213,
          21,
          muted);
      if (advanced) Icon.UP.draw(s, inset > 0 ? 1018 : 1402, y + 51, 22, blue);
      badge(m.teamAt(1), 1353, y + 51, 70, 59);
      int other = advanced && inset == 0 ? 30 : 0;
      teamLabel(m.teamAt(1).name(en), 1402 + other, y + 51, 341 - other, 29, ink);
      favoriteMark(m, 1786, y + 51, 16);
      if (!d.favorite(m)) arrow(1786, y + 51, 1, .82f, muted);
    }
  }

  private void rankings(String area) {
    List<Rankings.Metric> tabs = Rankings.Metric.forLeague(b.league);
    float step = b.league.basketball() ? 184 : 240;
    boolean tree = BracketSeason.supports(b.league);
    control(493, 167, step * tabs.size() + 16 + (tree ? 202 : 0), 80, 40, false);
    for (int i = 0; i < tabs.size(); i++) {
      boolean selected = b.metricIndex == i && b.shortcut == 0;
      pill(
          501 + (i + .5f) * step + (tree && i > 0 ? 202 : 0),
          207,
          step - 6,
          64,
          Icon.forMetric(tabs.get(i)),
          tabs.get(i).title(en, b.league),
          selected,
          active && b.focus == OPTIONS && selected);
    }
    if (tree) {
      boolean current = b.shortcut == Browse.DRAW;
      pill(
          602 + step,
          207,
          198,
          64,
          Icon.BRACKET,
          Browse.shortcutLabel(Browse.DRAW, en),
          current,
          current && active && b.focus == OPTIONS);
    }
    if (!area.isEmpty() && !b.league.basketball())
      caption(Icon.LOCATION, area, 1824, 207, 333, 27, muted, RIGHT, false, false);
    if (b.pages() == 0) return;
    Rankings r = b.ranking;
    Rankings.Page page = r.pages.get(b.page);
    String caption = page.title(en);
    boolean conference =
        b.hasGroups()
            && b.league.basketball()
            && (page.group.startsWith("Eastern") || page.group.startsWith("Western"));
    String title =
        b.league.label(en) + (caption.isEmpty() || conference ? "" : "   ·   " + caption);
    if (conference) {
      boolean east = page.group.startsWith("Eastern");
      for (int j = 0; j < 2; j++) {
        boolean current = (j == 0) == east;
        float x = 792 + j * 231;
        s.box(x - 109, 279, 218, 50, 25, current ? blend(card, blue, .19f) : card);
        mid(j == 0 ? t("东部", "East") : t("西部", "West"), x, 304, 197, 25, current ? blue : muted);
      }
    }
    boolean selected = b.focus == RESULTS;
    heading(
        Icon.forMetric(b.metric()),
        title,
        500,
        304,
        conference ? 168 : selected ? 624 : 889,
        32,
        ink);
    String count = (b.page + 1) + " / " + b.pages();
    right(count, 1824, 304, 147, 26, muted);
    right(r.season, 1640, 304, 236, 25, muted);
    boolean table = b.metric() == Rankings.Metric.TABLE, nba = b.league.basketball();
    String[] labels =
        (table
                ? (nba
                    ? t("胜|负|胜率|胜差|得分|失分|近况|近十场", "W|L|PCT|GB|PPG|OPP|STRK|L10")
                    : t("场|胜|平|负|进球|失球|净胜|积分", "GP|W|D|L|GF|GA|GD|PTS"))
                : (nba
                    ? t("场|场均分|板/场|助/场|断/场|帽/场", "GP|PPG|RPG|APG|SPG|BPG")
                    : t(
                        "出场|" + (b.metric() == Rankings.Metric.GOALS ? "总进球" : "总助攻"),
                        "GP|"
                            + (b.metric() == Rankings.Metric.GOALS
                                ? "Total goals"
                                : "Total assists"))))
            .split("[|]");
    int primary = table ? (nba ? 2 : 7) : nba ? b.metricIndex : 1;
    // Keep the player column wide enough for compound names and reserve a full NBA team name.
    float first = table ? 1014 : nba ? 1306 : 1460;
    boolean sliding = b.large && labels.length > 4;
    TableEffects fx = new TableEffects(s, d, now, page, labels, primary, first);
    boolean grouped = table && !nba && !b.large;
    boolean small = grouped && b.league.groups() && page.rows.size() <= 4;
    float rowH = small ? 107 : b.large ? 90 : 68;
    float stepCell = (1808 - first - (grouped ? 66 : 0)) / labels.length;
    float h = rowH * page.rows.size() + 70;
    if (small) {
      if (b.page > 0) heading(Icon.UP, r.pages.get(b.page - 1).title(en), 505, 909, 612, 25, muted);
      if (b.page + 1 < b.pages())
        caption(
            Icon.DOWN,
            r.pages.get(b.page + 1).title(en),
            1812,
            909,
            612,
            25,
            muted,
            RIGHT,
            true,
            false);
    }
    mapRow(493, 350, 1339, h, 29, false);
    if (active && b.focus == RESULTS && d.pick < 0) ring(493, 350, 1339, h, 29);
    if (!sliding && primary >= 0 && primary < labels.length)
      s.box(
          first + primary * stepCell + 2 + (grouped ? 66 : 0),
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
    if (sliding) fx.data(null, 385, h);
    else
      for (int i = 0; i < labels.length; i++)
        mid(
            labels[i],
            first + (i + .5f) * stepCell + (grouped ? (i >= 7 ? 66 : i >= 4 ? 32 : 0) : 0),
            385,
            stepCell - 7,
            23,
            i == primary ? blue : muted);
    for (int k = 0; k < page.rows.size(); k++) {
      int j = fx.row(k);
      Rankings.Row row = page.rows.get(j);
      float y = fx.center(j, rowH);
      if (d.pick == j) {
        float teamX = nba ? 976 : 1116;
        s.box(502, y - rowH / 2 + 2, 1321, rowH - 4, 16, alpha(blue, 32));
        float x = table ? 592 : d.pickTeam ? teamX - 10 : 584;
        float end = table ? first - 10 : d.pickTeam ? first - 10 : teamX - 22;
        s.box(x, y - 29, end - x, 58, 15, blend(card, blue, .14f));
        ring(x, y - 28, end - x, 56, 15);
      }
      s.line(518, y - rowH / 2, 1802, y - rowH / 2, 1.35f, alpha(muted, dark ? 42 : 56));
      mid(
          row.rank == 0 ? "–" : String.valueOf(row.rank),
          540,
          y,
          63,
          25,
          row.rank == 1 ? orange : muted);
      if (!row.zone.isEmpty()) {
        if (j == 0 || !row.zone.equals(page.rows.get(j - 1).zone))
          s.line(510, y - rowH / 2, 1804, y - rowH / 2, 2, blue);
        mid(row.zone, 540, y + 20, 64, 16, blue);
      }
      if (table) {
        badge(row.team, 617, y, 44);
        teamLabel(row.team.name(en), 658, y, first - 671, b.large ? 34 : 27, ink);
      } else {
        float teamX = nba ? 976 : 1116;
        playerLabel(row.player, 598, y, teamX - 614, b.large ? 33 : 27, LEFT);
        badge(row.team, teamX + 20, y, 40);
        teamLabel(row.team.name(en), teamX + 54, y, first - teamX - 67, b.large ? 29 : 24, muted);
      }
      if (sliding) fx.data(row, y, h);
      else
        for (int i = 0; i < labels.length; i++)
          text(
              i < row.cells.length ? row.cells[i] : "–",
              first + (i + .5f) * stepCell + (grouped ? (i >= 7 ? 66 : i >= 4 ? 32 : 0) : 0),
              y,
              stepCell - 8,
              b.large ? 33 : i == primary ? 29 : 25,
              i == primary,
              CENTER,
              i == primary ? blue : ink);
      fx.shade(j, y, rowH);
    }
  }
}
