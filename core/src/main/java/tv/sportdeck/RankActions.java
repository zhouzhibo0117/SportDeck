package tv.sportdeck;

import static tv.sportdeck.DataHub.*;
import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Rankings.*;

import java.math.BigDecimal;
import java.util.*;

/** Row actions retain a source identity. Row offsets and display names are never join keys. */
final class RankActions {
  private final DataHub hub;
  private final Deck d;
  private final Browse b;
  private Row source, returning;
  private int sourceRevision, switchRevision = -1, returnRevision;
  private boolean returnTeam;
  private int min, columnMode, filterRevision = -1;
  private Rankings previous;

  RankActions(DataHub hub) {
    this.hub = hub;
    d = hub.d;
    b = hub.b;
  }

  private String t(String zh, String en) {
    return d.tr(zh, en);
  }

  int minimum() {
    return filterRevision == b.revision ? min : 0;
  }

  int mode() {
    return filterRevision == b.revision ? columnMode : 0;
  }

  void remember() {
    if (!b.nbaPlayers() || d.pick < 0 || d.pick >= d.rankingRows().size()) return;
    source = d.rankingRows().get(d.pick);
    sourceRevision = b.revision;
  }

  void toggle() {
    if (hub.view == PLAYERS) {
      List<DataIndex.Entry> all = hub.index.list();
      if (!all.isEmpty()) {
        source = all.get(hub.index.at).record;
        sourceRevision = b.revision;
      }
    } else remember();
    if (sourceRevision != b.revision) source = null;
    int threshold = minimum(), display = mode();
    b.toggleBasis();
    if (source != null) {
      if (returning != null) returnRevision = b.revision;
      switchRevision = b.revision;
      filterRevision = switchRevision;
      min = threshold;
      columnMode = display;
      d.pick = -1;
      d.pickTeam = false;
      if (hub.view == TABLE) b.focus = Browse.Focus.OPTIONS;
    }
    hub.index.reset();
  }

  void capture(Rankings old, Rankings fresh) {
    if (fresh.metric != Metric.TABLE
        || old == null
        || old.metric != fresh.metric
        || old.league != fresh.league
        || old.edition != fresh.edition
        || !old.season.equals(fresh.season)) previous = null;
    else if (old != fresh && !old.pages.isEmpty()) previous = old;
  }

  Row previous(Row current, String group) {
    if (previous != null
        && previous.league == b.league
        && previous.edition == b.season
        && previous.season.equals(b.ranking.season))
      for (Page page : previous.pages)
        if (page.group.equals(group))
          for (Row row : page.rows) if (row.team.id.equals(current.team.id)) return row;
    return null;
  }

  private boolean focus(Row target, boolean team) {
    if (target == null || b.ranking == null) return false;
    for (int i = 0; i < b.pages(); i++) {
      List<Row> rows = b.ranking.pages.get(i).rows;
      for (int j = 0; j < rows.size(); j++) {
        Row row = rows.get(j);
        if (row != target
            && (target.athlete != null
                ? row.athlete == null
                    || target.athlete.id.isEmpty()
                    || !target.athlete.id.equals(row.athlete.id)
                : target.team.id.isEmpty() || !target.team.id.equals(row.team.id))) continue;
        b.page = i;
        d.pick = j;
        d.pickTeam = team;
        b.focus = Browse.Focus.RESULTS;
        return true;
      }
    }
    return false;
  }

  boolean follow(long at) {
    if (switchRevision != b.revision || source == null) return false;
    switchRevision = -1;
    Row old = source;
    source = null;
    if (d.page != Deck.Page.RANKINGS
        || d.navigation
        || d.directory.current != null
        || d.studio.screen != null
        || !b.nbaPlayers()
        || b.ranking.league != b.league
        || b.ranking.metric != b.metric()
        || b.ranking.edition != b.season
        || hub.view != TABLE && hub.view != PLAYERS) return false;
    Row found = null;
    if (hub.view == PLAYERS) {
      List<DataIndex.Entry> list = hub.index.list();
      for (int i = 0; i < list.size(); i++) {
        Row row = list.get(i).record;
        if (old.athlete != null
            && !old.athlete.id.isEmpty()
            && old.athlete.id.equals(row.athlete.id)) {
          hub.index.at = i;
          found = row;
          if (hub.header == 3) hub.header = -1;
          break;
        }
      }
      if (found == null) hub.header = 2;
    } else if (focus(old, false)) found = d.rankingRows().get(d.pick);
    String before = b.totals ? t("场均", "Per game") : t("累计", "Totals");
    String label = before + " #" + old.rank + " → " + b.basis(d.english) + " ";
    d.message(
        found != null
            ? label + "#" + found.rank
            : old.player + t(" · 未进入当前榜单", " · Not in this list"),
        at);
    return true;
  }

  void expand(Row row) {
    returnRevision = b.revision;
    returning = row;
    returnTeam = d.pickTeam;
    d.pick = -1;
    d.pickTeam = false;
    hub.cursor = b.metric() == Metric.TABLE ? CLUBS : PEOPLE;
    hub.view = hub.cursor == CLUBS ? TEAMS : PLAYERS;
    hub.header = -1;
    hub.index.reset();
    List<DataIndex.Entry> entries = hub.index.list();
    for (int i = 0; i < entries.size(); i++) if (entries.get(i).record == row) hub.index.at = i;
    if (entries.isEmpty()) hub.header = 3;
  }

  boolean collapse() {
    Row row = returning;
    returning = null;
    min = 0;
    if (row == null || returnRevision != b.revision) return false;
    hub.index.reset();
    hub.table(b.metricIndex);
    focus(row, returnTeam);
    return true;
  }

  boolean canCompare() {
    if (d.pick < 0) return false;
    List<Row> rows = d.rankingRows();
    return d.pick < rows.size() && canCompare(rows.get(d.pick));
  }

  private boolean canCompare(Row row) {
    return b.metric() != Metric.TABLE && row.athlete != null && !row.athlete.id.isEmpty();
  }

  boolean tableKey(Deck.Key key) {
    if (d.pick < 0 || d.pick >= d.rankingRows().size()) return false;
    Row row = d.rankingRows().get(d.pick);
    if (key == DOWN && d.pick == d.rankingRows().size() - 1 && row.athlete != null) {
      expand(row);
      return true;
    }
    if (row.athlete != null
        && (key == LEFT && !d.pickTeam && !b.hasExtraColumns() || key == RIGHT && d.pickTeam)) {
      menu(row, key == RIGHT);
      return true;
    }
    return false;
  }

  String gapTitle(int mode) {
    if (mode == 1) return t("距榜首", "To first");
    if (mode == 2) return t("距上位", "To prior");
    return t("原始数值", "Values");
  }

  void tools() {
    List<DataIndex.Entry> all = hub.index.list();
    menu(all.isEmpty() ? null : all.get(hub.index.at).record);
  }

  void menu(Row row) {
    menu(row, false);
  }

  private void menu(Row row, boolean compare) {
    QuickMenu m = d.menu;
    boolean players = b.metric() != Metric.TABLE;
    m.start(
        Icon.TABLE,
        row == null ? t("榜单", "Rankings") : players ? row.player : row.team.name(d.english));
    if (b.nbaPlayers() && row != null)
      m.add(
              Icon.SWAP,
              b.totals ? t("切换到场均", "Show per game") : t("切换到累计", "Show totals"),
              this::toggle)
          .detail(t("跟随所选球员", "Keep this player selected"));
    if (row != null && canCompare(row)) {
      Subject who = new Subject(b.league, row.team, row.athlete);
      // Only the advertised Right shortcut starts on comparison. Keep the general tools order.
      if (compare) m.cursor = m.items.size();
      m.add(
              Icon.PEOPLE,
              hub.comparison.action(b.league, row.athlete),
              () -> hub.comparison.add(who, b.season, b.metric()))
          .detail(hub.comparison.detail(b.league, row.athlete));
    }
    if (hub.comparison.pending())
      m.add(Icon.RETURN, hub.comparison.cancelLabel(), hub.comparison::clear)
          .detail(t("清空首选，保留当前位置", "Clear first pick and stay here"));
    if (hub.view == TABLE && row != null)
      m.add(Icon.EXPAND, t("查看完整榜单", "Full ranking"), () -> expand(row));
    if (players)
      m.add(Icon.FILTER, t("最少出场数 · 保留原排名", "Minimum games · keep ranks"), () -> filter(row))
          .detail(qualification(row))
          .value(minimum() > 0 ? "≥ " + minimum() : t("全部", "All"));
    int next = (mode() + 1) % 3;
    m.add(
            Icon.INSIGHTS,
            gapTitle(next),
            () -> {
              min = minimum();
              filterRevision = b.revision;
              columnMode = next;
              hub.header = -1;
              if (hub.view == TABLE && b.large) b.more = b.startOnExtraColumns();
            })
        .detail(t("按显示数值计算差距", "Based on displayed values"));
    m.add(
        Icon.UP,
        t("回到榜首", "Top of list"),
        () -> {
          b.page = hub.index.at = 0;
          if (hub.view == TABLE && b.hasRows()) d.pick = 0;
          if (hub.view != TABLE && !hub.index.list().isEmpty()) hub.header = -1;
        });
  }

  String qualification(Row row) {
    if (!b.nbaPlayers()) return "";
    if (b.totals) return t("常规赛累计 · 不限出场数", "Regular season totals · no minimum");
    if (row == null || row.required <= 0) return t("常规赛", "Regular season");
    return t("常规赛 · 至少 ", "Regular season · ≥ ")
        + row.required
        + t(" 场", " GP")
        + (row.alternate > 0
            ? t(" 或累计 ", " or total ≥ ") + row.alternate
            : b.season > 2013 ? t(" · 含折算后仍居首者", " · adjusted leader exception") : "");
  }

  private void filter(Row row) {
    d.menu.start(Icon.FILTER, t("自定筛选 · 场次未知的球员暂不列入", "Custom minimum · excludes unknown GP"));
    for (int count : new int[] {0, 1, 5, 10, 20, 30, 40, 50, 58, 70}) {
      if (minimum() == count) d.menu.cursor = d.menu.items.size();
      d.menu
          .add(
              count == 0 ? t("清除筛选", "Clear filter") : "≥ " + count + t(" 场", " GP"),
              () -> {
                columnMode = mode();
                filterRevision = b.revision;
                min = count;
                if (hub.view == TABLE) expand(row);
                else {
                  hub.index.reset();
                  List<DataIndex.Entry> all = hub.index.list();
                  hub.header = all.isEmpty() ? 3 : -1;
                  for (int i = 0; i < all.size(); i++)
                    if (all.get(i).record == row) hub.index.at = i;
                }
              })
          .current(minimum() == count);
    }
  }

  static boolean present(String cell) {
    return cell != null && !cell.isEmpty() && !cell.equals("–") && !cell.equals("-");
  }

  String gap(Row row, int column) {
    if (mode() == 0) return row.value(column, false);
    Row leader = null, prior = null;
    String section = null;
    for (Page page : b.ranking.pages) {
      if (!page.group.equals(section)) {
        leader = prior = null;
        section = page.group;
      }
      for (Row item : page.rows) {
        if (leader == null) leader = item;
        if (row == item) {
          Row ref = mode() == 1 || prior == null ? leader : prior;
          return difference(ref, row, column, b.league.basketball() && b.metric() == Metric.TABLE);
        }
        prior = item;
      }
    }
    return "–";
  }

  static String difference(Row ref, Row row, int column, boolean percent) {
    try {
      BigDecimal value =
          new BigDecimal(ref.value(column, false))
              .subtract(new BigDecimal(row.value(column, false)));
      if (percent) value = value.movePointRight(2);
      if (value.signum() == 0 && row.rank != ref.rank) return "≈0";
      return value.stripTrailingZeros().toPlainString() + (percent ? " pp" : "");
    } catch (NumberFormatException invalid) {
      return "–";
    }
  }
}
