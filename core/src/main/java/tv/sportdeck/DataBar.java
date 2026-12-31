package tv.sportdeck;

import static tv.sportdeck.DataHub.*;

import java.util.*;

/** Shared geometry for the query controls, the competition's actions and its actual metrics. */
final class DataBar {
  static final int TOP = 169, HEIGHT = 76, LINE = 268, TAB = 66;
  final DataHub hub;
  final Browse b;
  final List<Rankings.Metric> metrics;
  final int[] top;
  final int[] tools;

  DataBar(DataHub hub) {
    this.hub = hub;
    b = hub.b;
    metrics = Rankings.Metric.forLeague(b.league);
    boolean draw = hub.draw(), titles = hub.titles();
    top =
        draw && titles
            ? new int[] {SEARCH, TEAM_BOOK, PLAYER_BOOK, SEASON, CALENDAR, DRAW, TITLES}
            : draw
                ? new int[] {SEARCH, TEAM_BOOK, PLAYER_BOOK, SEASON, CALENDAR, DRAW}
                : titles
                    ? new int[] {SEARCH, TEAM_BOOK, PLAYER_BOOK, SEASON, CALENDAR, TITLES}
                    : new int[] {SEARCH, TEAM_BOOK, PLAYER_BOOK, SEASON, CALENDAR};
    int expand = b.metric() == Rankings.Metric.TABLE ? CLUBS : PEOPLE;
    if (b.hasGroups() || b.nbaPlayers()) tools = new int[] {CONTEXT, expand};
    else tools = new int[] {expand};
  }

  static int position(int[] row, int item) {
    for (int i = 0; i < row.length; i++) if (row[i] == item) return i;
    return -1;
  }

  /** The last competition action provides a short path to expand any selected metric. */
  int below(int item) {
    if (item == top[top.length - 1]) return tools[tools.length - 1];
    return item == DRAW || item == CALENDAR ? tools[0] : -1;
  }

  String groupAction() {
    return b.league == League.NBA || b.league == League.MLS
        ? hub.t("切换分区", "Conference")
        : hub.t("切换小组", "Group");
  }

  int width(int item) {
    switch (item) {
      case SEARCH:
        return 369;
      case TEAM_BOOK:
      case PLAYER_BOOK:
        int width = 1339 - 16;
        for (int i = 3; i < top.length; i++) width -= width(top[i]) + 16;
        return item == TEAM_BOOK ? (width + 1) / 2 : width / 2;
      case SEASON:
        return 273;
      case CALENDAR:
        return 180;
      case DRAW:
        return 205;
      case TITLES:
        return 214;
      case CONTEXT:
        return 228;
      default:
        return 138;
    }
  }

  int x(int item) {
    boolean main = position(top, item) >= 0;
    int[] row = main ? top : tools;
    int x = main ? 1832 : 1706;
    for (int j = row.length - 1; j >= 0; j--) {
      x -= width(row[j]);
      if (row[j] == item) return x;
      x -= 16;
    }
    throw new IllegalArgumentException("Invisible data action");
  }

  int metricWidth(int i) {
    if (!b.league.basketball()) return 219;
    if (i == 0) return 166;
    return i == 2 ? 156 : 117;
  }

  int metricX(int i) {
    int x = 499;
    for (int j = 0; j < i; j++) x += metricWidth(j) + 2;
    return x;
  }

  String metricLabel(int i) {
    if (metrics.get(i) == Rankings.Metric.TABLE && b.league == League.MLS)
      return hub.t("分区排名", "Standings");
    return metrics.get(i).title(hub.d.english, b.league);
  }

  boolean readingPlayers() {
    return hub.view == TABLE && !hub.d.navigation && hub.d.pick >= 0
        && b.metric() != Rankings.Metric.TABLE && b.hasRows();
  }

  void controls(SpokenControls c) {
    Deck d = hub.d;
    if (readingPlayers()) {
      c.button(hub.t("返回榜单筛选", "Back to ranking controls"), 1470, TOP, 360, HEIGHT,
          false, SpokenControls.BACK);
      c.identify("ranking-filters");
      return;
    }
    for (int item : top) action(c, item, true);
    for (int i = 0; i < metrics.size(); i++) {
      int n = i;
      String name = metricLabel(i);
      if (b.league.basketball() && i > 0)
        name += "  " + b.basis(d.english) + hub.t("  确认切换", "  OK to switch");
      if (i == 0 && b.hasGroups()) name += "  " + groupAction();
      c.button(
          name,
          metricX(i),
          LINE + 4,
          metricWidth(i),
          TAB - 8,
          !d.navigation
              && hub.view == TABLE
              && b.focus == Browse.Focus.OPTIONS
              && b.metricIndex == i,
          () -> hub.table(n));
      c.identify("metric/" + b.league.key + "/" + i);
    }
    for (int item : tools) action(c, item, false);
  }

  private void action(SpokenControls c, int item, boolean main) {
    c.button(
        hub.actionLabel(item),
        x(item),
        main ? TOP : LINE,
        width(item),
        main ? HEIGHT : TAB,
        !hub.d.navigation && hub.view == HUB && hub.cursor == item,
        () -> hub.control(item));
    c.identify("data/" + b.league.key + "/" + item);
  }
}
