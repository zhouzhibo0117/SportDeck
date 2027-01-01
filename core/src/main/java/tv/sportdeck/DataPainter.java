package tv.sportdeck;

import static tv.sportdeck.DataHub.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

/** Query and archive controls shared by the main table and the expanded lists. */
final class DataPainter extends Painter {
  private final DataHub hub;
  private final Browse b;

  DataPainter(Surface s, Deck d, long now) {
    super(s, d, now);
    hub = d.data;
    b = d.browse;
  }

  void statBasis(float x, float y, float width, float height, boolean focus) {
    s.box(x, y - height / 2, width, height, height / 2, card);
    float half = width / 2;
    for (int i = 0; i < 2; i++) {
      boolean active = d.browse.totals == (i == 1);
      float left = x + i * half;
      if (active) selected(left + 5, y - height / 2 + 5, half - 10, height - 10);
      mid(
          i == 0 ? t("场均", "Per game") : t("累计", "Totals"),
          left + half / 2,
          y,
          half - 19,
          24,
          active ? ink : muted);
    }
    if (focus) ring(x, y - height / 2, width, height, height / 2);
  }

  private Icon icon(int item) {
    switch (item) {
      case SEARCH:
        return Icon.SEARCH;
      case SEASON:
        return Icon.HISTORY;
      case CALENDAR:
        return Icon.CALENDAR;
      case TEAM_BOOK:
      case CLUBS:
        return Icon.SHIELD;
      case PLAYER_BOOK:
      case PEOPLE:
        return Icon.JERSEY;
      case DRAW:
        return hub.roundsFirst() ? Icon.TABLE : Icon.BRACKET;
      case CONTEXT:
        return Icon.FILTER;
      default:
        return Icon.CUP;
    }
  }

  void draw() {
    directory();
  }

  private boolean hot(int item) {
    return !d.navigation && hub.view == HUB && hub.cursor == item;
  }

  /** Keep query controls, metrics and the focused table in one place. */
  void toolbar(DataBar bar) {
    if (bar.readingPlayers()) {
      // Preserve the name column and row baselines when the controls collapse.
      heading(Icon.TABLE, b.league.label(en), 90, 207, 385, 32, ink);
      left(hub.label(SEASON), 493, 207, 485, 29, muted);
      caption(Icon.RETURN, t("返回榜单筛选", "Ranking controls"), 1825, 207, 355, 25, muted,
          RIGHT, true, false);
      heading(Icon.PEOPLE, bar.metricLabel(b.metricIndex), 506, 300, 552, 32, ink);
      if (b.nbaPlayers()) right(b.basis(en), 1634, 300, 432, 26, blue);
      right((b.page + 1) + " / " + b.pages(), 1825, 300, 156, 25, muted);
      return;
    }
    for (int item : bar.top) {
      int x = bar.x(item), w = bar.width(item);
      boolean active = hot(item);
      if (item == SEASON) {
        seasonButton(x, w, active);
        continue;
      }
      boolean search = item == SEARCH;
      int color = item == TITLES ? orange : item == DRAW ? blue : ink;
      int fg = active ? bg : search ? muted : color;
      s.box(x, DataBar.TOP, w, DataBar.HEIGHT, 38, active ? ink : card);
      if (active) ring(x, DataBar.TOP, w, DataBar.HEIGHT, 38);
      String label = search ? t("搜索球队、球员或日期", "Search by name or date") : hub.label(item);
      caption(
          icon(item),
          label,
          search ? x + 25 : x + w / 2f,
          207,
          w - (search ? 46 : 27),
          search ? 27 : 26,
          fg,
          search ? LEFT : CENTER,
          true,
          active);
    }
    int n = bar.metrics.size();
    int end = bar.metricX(n - 1) + bar.metricWidth(n - 1) + 6;
    control(493, DataBar.LINE, end - 493, DataBar.TAB, 33, false);
    for (int i = 0; i < n; i++) {
      int x = bar.metricX(i), w = bar.metricWidth(i);
      boolean on = i == b.metricIndex;
      boolean focused = on && !d.navigation && hub.view == TABLE && b.focus == Browse.Focus.OPTIONS;
      if (on) selected(x, 272, w, 58);
      if (focused) ring(x, 272, w, 58, 29);
      String label = bar.metricLabel(i);
      if (!b.league.basketball())
        centered(
            Icon.forMetric(bar.metrics.get(i)),
            label,
            x + w / 2f,
            301,
            w - 20,
            26,
            on ? ink : muted);
      else mid(label, x + w / 2f, 301, w - 14, 26, on ? ink : muted);
    }
    for (int item : bar.tools) {
      int x = bar.x(item), w = bar.width(item);
      boolean focused = hot(item);
      if (item == CONTEXT && b.nbaPlayers()) {
        statBasis(x, 301, w, 66, focused);
        continue;
      }
      boolean group = item == CONTEXT;
      s.box(x, 268, w, 66, 33, focused ? ink : card);
      if (focused) ring(x, 268, w, 66, 33);
      if (group) {
        String name = hub.label(item);
        if (en && name.startsWith("Eastern Conference")) name = "East";
        if (en && name.startsWith("Western Conference")) name = "West";
        mid(name, x + w / 2f - 13, 301, w - 54, 26, focused ? bg : blue);
        Icon.DOWN.draw(s, x + w - 28, 301, 20, focused ? bg : blue);
      } else
        centered(Icon.EXPAND, t("全屏", "Expand"), x + w / 2f, 301, w - 14, 25, focused ? bg : ink);
    }
    if (b.pages() > 0) right((b.page + 1) + " / " + b.pages(), 1825, 301, 112, 25, muted);
  }

  void seasonButton(float x, float w, boolean focused) {
    boolean hot = focused && !d.navigation;
    s.box(x, 170, w, 76, 38, hot ? ink : blend(card, blue, dark ? .18f : .12f));
    if (hot) ring(x, 170, w, 76, 38);
    caption(
        Icon.HISTORY,
        hub.label(SEASON),
        x + w / 2 - 12,
        208,
        w - 64,
        27,
        hot ? bg : blue,
        CENTER,
        true,
        hot);
    Icon.DOWN.draw(s, x + w - 32, 208, 22, hot ? bg : blue);
  }

  private void directory() {
    List<DataIndex.Entry> list = hub.index.list();
    boolean titles = hub.view == CHAMPIONS, players = hub.view == PLAYERS;
    int first = hub.index.first();
    int i = titles ? TITLES : players ? PEOPLE : CLUBS;
    heading(
        icon(i),
        titles ? t("历届冠军", "Champions") : hub.label(i),
        88,
        205,
        hub.basisControl() ? 230 : 312,
        42,
        ink);
    String league =
        titles && Trophy.find(b.league.key) != null
            ? Trophy.find(b.league.key).historyTitle(en)
            : b.league.label(en);
    if (titles) {
      left(league, 420, 206, 690, 30, muted);
      right(
          t(list.size() + " 届    ·    由近到远", list.size() + " editions    ·    Newest first"),
          1644,
          206,
          510,
          27,
          muted);
    } else {
      String suffix =
          b.season == 0 && b.ranking != null && !b.ranking.season.isEmpty()
              ? "   ·   " + b.ranking.season
              : "";
      String count =
          players
              ? t(list.size() + " 名球员", list.size() == 1 ? "1 player" : list.size() + " players")
              : t(list.size() + " 支球队", list.size() == 1 ? "1 team" : list.size() + " teams");
      boolean mode = hub.basisControl();
      left(league + suffix + "   ·   " + count, mode ? 333 : 420, 206, mode ? 430 : 548, 28, muted);
      seasonButton(mode ? 782 : 990, mode ? 313 : 324, hub.header == 0);
      if (mode) statBasis(1371, 208, 273, 76, !d.navigation && hub.header == 2);
      pill(
          mode ? 1233 : 1489,
          208,
          mode ? 240 : 310,
          76,
          players ? Icon.forMetric(b.metric()) : Icon.SEARCH,
          hub.filter(),
          true,
          !d.navigation && hub.header == 1);
    }
    if (!titles)
      pill(
          1746,
          208,
          168,
          76,
          Icon.FILTER,
          t("工具", "Tools"),
          true,
          !d.navigation && hub.header == 3);
    if (!list.isEmpty()) {
      String pages = (hub.index.page() + 1) + " / " + hub.index.pages();
      if (titles) right(pages, 1826, 204, 151, 28, muted);
      else {
        String detail =
            hub.ranks.minimum() > 0
                ? t("自定 · 至少 ", "Custom · ≥ ")
                    + hub.ranks.minimum()
                    + t(" 场 · 保留原排名", " GP · source ranks")
                : RankVisuals.pageGroup(list, first, hub.index.limit());
        left(pages + "   " + detail, 99, 248, 646, 21, muted);
      }
    }
    if (!list.isEmpty()) new DataRows(s, d, now).draw(list, first);
    if (list.isEmpty()) {
      boolean filtered = hub.ranks.minimum() > 0 && b.hasRows();
      boolean resolved = b.ranking != null && b.failed == 0 && b.pending == 0 && !b.hasRows();
      empty(
          filtered ? Icon.FILTER : b.pending > 0 ? Icon.LOADING : b.failed > 0 ? Icon.WARNING : Icon.TABLE,
          filtered
              ? t("没有符合出场条件的记录", "No matches for the selected minimum")
              : resolved
                  ? LeaderHistory.missing(b, en)
                  : b.pending > 0
                      ? t("正在读取", "Loading")
                      : b.failed > 0 ? t("数据暂时不可用", "Data unavailable") : t("暂无记录", "No records"),
          filtered
              ? t("未知场次不计入 · 确认调整筛选", "Unknown GP excluded · OK to change")
              : resolved ? hub.guide.next() : t("向右搜索其他球队或球员", "Press Right to search by name"),
          960,
          525,
          1220);
      String action =
          filtered
              ? t("调整筛选", "Filters")
              : resolved
                  ? b.noGroups()
                      ? t("对阵", "Bracket")
                      : hub.guide.early()
                          ? t("最早记录", "First record")
                          : b.season > 0 ? t("其他数据", "More stats") : t("选择赛季", "Select season")
                  : t("重试", "Retry");
      pill(
          960,
          691,
          344,
          76,
          resolved ? Icon.HISTORY : Icon.SYNC,
          action,
          true,
          !d.navigation && hub.header < 0);
      footer(
          Icon.INFO,
          "",
          hint(Icon.UP, "筛选", "Filters"),
          new Hint(Icon.OK, action),
          hint(Icon.RIGHT, "搜索", "Search"),
          hint(Icon.RETURN, "数据", "Data"));
    } else if (hub.header >= 0)
      footer(
          Icon.INFO,
          hub.focus(),
          hint(Icon.LEFTRIGHT, "切换", "Switch"),
          hub.header == 2
              ? hint(Icon.OK, "场均 / 累计", "Per game / Totals")
              : hint(Icon.OK, "打开", "Open"),
          hint(Icon.DOWN, "列表", "List"));
    else
      footer(
          Icon.INFO,
          "",
          hint(Icon.UPDOWN, "选择", "Select"),
          titles ? null : hint(Icon.UP, "顶部筛选", "Filters above"),
          hint(Icon.OK, "档案", "Profile"),
          hub.index.pages() > 1 ? hint(Icon.LEFTRIGHT, "翻页或频道键", "Page or CH ±") : null,
          hint(Icon.STAR, "关注", "Follow"),
          hint(Icon.RETURN, "数据", "Data"));
  }
}
