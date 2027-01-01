package tv.sportdeck;

import static tv.sportdeck.Browse.Focus.*;
import static tv.sportdeck.DataHub.HUB;
import static tv.sportdeck.Surface.*;

/** League and season controls for the active rankings table. */
final class BrowsePainter extends Painter {
  private final Browse b;
  private final boolean active;

  BrowsePainter(Surface s, Deck d, long now) {
    super(s, d, now);
    b = d.browse;
    active = !d.navigation && d.data.view != HUB;
  }

  void draw() {
    DataBar bar = new DataBar(d.data);
    new DataPainter(s, d, now).toolbar(bar);
    new CompetitionRail(s, d, now).draw(d.data.view == HUB ? d.data.cursor < 0 : b.focus == LEAGUE);
    if (b.hasRows()) rankings();
    else {
      String title =
          b.pending > 0
              ? t("正在读取数据", "Loading…")
              : b.failed > 0
                  ? t("数据暂时不可用", "Data unavailable")
                  : (b.ranking == null ? "" : b.ranking.season + "   ")
                      + LeaderHistory.missing(b, en);
      String sub =
          b.pending > 0
              ? b.league.label(en)
              : b.failed > 0
                  ? d.data.view == HUB && d.data.cursor >= 0
                      ? t("切换赛季，或进入榜单重试", "Change season or reopen rankings to retry")
                      : t("按确认键重试", "Press OK to retry")
                  : d.data.emptyAction()
                      ? d.data.guide.next()
                      : t("可切换赛季、赛事或榜单", "Try another season, competition or category");
      empty(b.pending > 0 ? Icon.LOADING : b.failed > 0 ? Icon.WARNING : Icon.TABLE,
          title, sub, 1166, 566, 1220);
    }
    if (d.data.view == HUB && d.data.cursor >= 0) {
      int item = d.data.cursor;
      boolean top = DataBar.position(bar.top, item) >= 0;
      int below = bar.below(item);
      String next =
          !top
              ? t("进入列表", "Rows")
              : below < 0
                  ? t("选榜单", "Category")
                  : below == DataHub.CONTEXT
                      ? (b.nbaPlayers() ? t("场均 / 累计", "Per game / Totals") : bar.groupAction())
                      : t("全屏", "Expand");
      footer(
          Icon.INFO,
          b.league.label(en),
          item == DataHub.SEARCH
              ? hint(Icon.RIGHT, "球队 → 阵容 → 按号码", "Teams → Squad → Shirt number")
              : hint(Icon.LEFTRIGHT, "选择", "Select"),
          item == DataHub.TEAM_BOOK
              ? hint(Icon.OK, "阵容 → 按号码", "Squad → Shirt number")
              : item == DataHub.PLAYER_BOOK
                  ? hint(Icon.OK, "按姓氏、位置或号码", "Surname, position or number")
                  : item == DataHub.CONTEXT && b.nbaPlayers()
                      ? hint(Icon.OK, "切换", "Switch")
                      : hint(Icon.OK, "打开", "Open"),
          new Hint(Icon.DOWN, next),
          item == DataHub.SEARCH ? hint(Icon.LEFT, "赛事", "Competitions") : null,
          top ? hint(Icon.RETURN, "页签", "Tabs") : hint(Icon.RETURN, "榜单", "Rankings"));
      return;
    }
    boolean loading = b.pending > 0 && !b.hasRows();
    Icon symbol =
        b.failed > 0
            ? Icon.WARNING
            : loading
                ? Icon.LOADING
                : b.metric() == Rankings.Metric.TABLE ? Icon.TABLE : Icon.forMetric(b.metric());
    String note =
        b.failed > 0
            ? b.focus == RESULTS ? t("部分数据未更新", "Partial update") : t("确认重试", "OK to retry")
            : loading
                ? t("正在更新…", "Updating…")
                : b.metric() == Rankings.Metric.TABLE
                    ? (b.league.basketball()
                        ? t("胜差按分区榜首计算", "GB from conference leader")
                        : b.league.groups()
                            ? t("每页显示一个小组", "One group per page")
                            : t("净胜球", "Goal difference"))
                    : b.league.basketball()
                        ? (b.season > 0 ? t("常规赛 · ", "Regular season · ") : "") + b.basis(en)
                        : t("赛季累计", "Season totals");
    if (b.focus == LEAGUE)
      footer(
          symbol,
          note,
          hint(Icon.UPDOWN, "选赛事", "League"),
          hint(Icon.LEFT, "分类", "Groups"),
          hint(Icon.RIGHT, "选榜单", "Category"),
          b.failed > 0 ? hint(Icon.OK, "重试", "Retry") : hint(Icon.OK, "查看", "Open"));
    else if (b.focus == OPTIONS)
      footer(
          symbol,
          note,
          hint(Icon.LEFTRIGHT, "换榜单", "Category"),
          hint(Icon.UP, "赛季", "Season"),
          b.failed > 0
              ? null
              : d.data.guide.early() && d.data.emptyAction()
                  ? hint(Icon.OK, "最早记录", "First record")
                  : d.data.emptyAction()
                      ? b.noGroups()
                          ? hint(Icon.OK, "对阵", "Bracket")
                          : b.season > 0
                              ? hint(Icon.OK, "其他数据", "More stats")
                              : hint(Icon.OK, "选择赛季", "Select season")
                      : b.nbaPlayers()
                          ? hint(Icon.OK, "场均 / 累计", "Per game / Totals")
                          : b.hasGroups() ? new Hint(Icon.OK, bar.groupAction()) : null,
          b.failed > 0
              ? hint(Icon.OK, "重试", "Retry")
              : b.pages() > 0 ? hint(Icon.DOWN, "查看排名", "View ranking") : null,
          hint(Icon.RETURN, "搜索", "Search"));
    else if (d.pick >= 0)
      footer(
          symbol,
          note,
          b.metric() != Rankings.Metric.TABLE && d.pick == d.rankingRows().size() - 1
              ? hint(Icon.DOWN, "查看完整榜单", "Full ranking")
              : hint(Icon.UPDOWN, "选行", "Row"),
          b.hasExtraColumns() && !d.pickTeam
              ? hint(Icon.LEFT, "数据列", "Columns")
              : b.metric() == Rankings.Metric.TABLE && b.pages() > 1
                  ? hint(Icon.GRID, "频道键翻页", "CH ± Page")
                  : null,
          b.metric() != Rankings.Metric.TABLE
              ? d.pickTeam ? hint(Icon.LEFT, "球员", "Player") : hint(Icon.RIGHT, "球队", "Team")
              : hint(Icon.RIGHT, "相邻球队", "Neighbors"),
          d.data.ranks.canCompare()
              ? new Hint(Icon.RIGHT, t("对比菜单", "Compare menu"), d.pickTeam ? 1 : 2)
              : null,
          hint(Icon.OK, "档案", "Details"),
          hint(Icon.RETURN, "榜单", "Rankings"));
    else
      footer(
          symbol,
          note,
          hint(Icon.UPDOWN, "翻页", "Page"),
          b.hasGroups()
              ? (b.hasExtraColumns()
                  ? hint(Icon.RIGHT, "分组与数据列", "Groups & columns")
                  : hint(Icon.RIGHT, "切换分组", "Groups"))
              : b.hasExtraColumns() ? hint(Icon.RIGHT, "数据列", "Columns") : null,
          hint(Icon.OK, "选择条目", "Select row"),
          hint(Icon.RETURN, "榜单", "Rankings"));
  }

  private void rankings() {
    Rankings r = b.ranking;
    Rankings.Page page = r.pages.get(b.page);
    boolean table = b.metric() == Rankings.Metric.TABLE, nba = b.league.basketball();
    boolean teamTotals = b.totals && b.hasTeamScores();
    String[] labels = RankColumns.headings(d, table, table ? teamTotals : b.totals);
    RankColumns fields = r.compact;
    int primary = fields.primary;
    labels = fields.labels(labels, d.data.ranks);
    RankColumns.Header header = new RankColumns.Header(d);
    float teamX = header.teamX;
    boolean sliding = b.large && labels.length > 4;
    float first = header.first;
    TableEffects fx = new TableEffects(s, d, now, page, labels, primary, first);
    boolean grouped = table && !nba && !b.large && labels.length == 8;
    float rowH = b.rowHeight();
    boolean small = rowH == 107;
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
    if (page.group.startsWith("archive.")) right(page.title(en), 1085, 385, 340, 22, muted);
    if (table && sliding) {
      String scope = b.more
          ? nba && fields.count() == 8 ? t("攻防与近况", "Scoring & form") : t("攻防", "Scoring")
          : t("战绩", "Record");
      right(scope + (b.more ? "   2/2" : "   1/2"), first - 24, 385, first - 739, 23, blue);
    }
    if (!table) {
      String set = !sliding ? "" : b.more ? "  2/2" : "  1/2";
      heading(Icon.JERSEY, t("球队", "Team") + set, teamX + 4, 385, 178, 24, muted);
    }
    if (active && d.data.ranks.canCompare()) {
      s.box(header.x, RankColumns.Header.Y, header.width, RankColumns.Header.HEIGHT, 20,
          blend(card, blue, dark ? .22f : .10f));
      mid((d.pickTeam ? "→  " : "→ →  ") + t("对比", "Compare"),
          header.x + header.width / 2f, 385, header.width - 7, 23, blue);
      RankCues.shortcut(this, header);
    }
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
      if (active && d.pick == j) {
        s.box(502, y - rowH / 2 + 2, 1321, rowH - 4, 16, alpha(blue, 32));
        float x = table ? 592 : d.pickTeam ? teamX - 10 : 584;
        float end = table ? first - 10 : d.pickTeam ? first - 10 : teamX - 22;
        int half = b.large ? 38 : 29;
        s.box(x, y - half, end - x, 2 * half, 15, blend(card, blue, .14f));
        ring(x, y - half + 1, end - x, 2 * half - 2, 15);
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
        CrestBadges.team(this, b.league, row.team, b.season, active && d.pick == j, 617, y, 44, 44);
        left(row.team.name(en), 658, y, first - 671, b.large ? 34 : 27, ink);
      } else {
        playerPortrait(b.league, row.athlete, 619, y, b.large ? 64 : 50);
        playerLabel(row.player, 662, y, teamX - 692, b.large ? 33 : 27, LEFT);
        if (!RankVisuals.shared(this, row.team, teamX, y, first - teamX - 13)) {
          boolean single = !row.team.id.startsWith("@");
          if (single)
            CrestBadges.team(this, b.league, row.team, b.season,
                active && d.pick == j && d.pickTeam, teamX + 20, y, 40, 40);
          float start = teamX + (single ? 54 : 8);
          left(row.team.name(en), start, y, first - start - 13, b.large ? 29 : 24, muted);
        }
      }
      if (sliding) fx.data(row, y, h);
      else
        for (int i = 0; i < labels.length; i++)
          text(
              i == primary && d.data.ranks.mode() > 0
                  ? d.data.ranks.gap(row, fields.index(i))
                  : row.value(fields.index(i), teamTotals),
              first + (i + .5f) * stepCell + (grouped ? (i >= 7 ? 66 : i >= 4 ? 32 : 0) : 0),
              y,
              stepCell - 8,
              b.large ? 33 : i == primary ? 29 : 25,
              i == primary,
              CENTER,
              i == primary ? blue : ink);
      fx.shade(j, y, rowH);
    }
    if (active && d.pick >= 0 && d.pick < page.rows.size())
      new RankCues(fx, page, stepCell, rowH, 416 + (d.pick + .5f) * rowH).draw();
  }
}
