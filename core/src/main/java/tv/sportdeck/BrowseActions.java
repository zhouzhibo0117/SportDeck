package tv.sportdeck;

import static tv.sportdeck.Browse.Focus.*;
import static tv.sportdeck.Deck.*;
import static tv.sportdeck.Deck.Page.*;

import java.util.*;

final class BrowseActions {
  final Deck d;
  final Browse b;
  final QuickMenu menu;

  BrowseActions(Deck d) {
    this.d = d;
    b = d.browse;
    menu = d.menu;
  }

  String t(String zh, String en) {
    return d.tr(zh, en);
  }

  boolean input(Key key, long now) {
    if (d.navigation || d.directory.current != null || d.studio.screen != null) return false;
    boolean schedule = d.page == SCHEDULE, results = d.page == HISTORY, table = d.page == RANKINGS;
    if ((results || table)
        && b.focus == OPTIONS
        && BracketSeason.supports(b.league)
        && shortcut(key, results, now)) return true;
    if (results && key == Key.BACK && !b.day.isEmpty() && b.focus == OPTIONS) {
      b.changeWeek(0, now);
      return true;
    }
    if (key == Key.LEFT
        && ((schedule && d.filterFocus) || ((results || table) && b.focus == LEAGUE))) {
      menu.start(Icon.GRID, t("赛事分类", "Competition groups"));
      if (schedule)
        menu.add(
            Icon.GRID,
            t("全部", "All"),
            () -> {
              d.filter = 0;
              d.reconcile(now);
            });
      League[] marks = {League.NBA, League.PREMIER, League.CHAMPIONS, League.FA_CUP, League.WORLD};
      String[] names = {
        t("篮球", "Basketball"),
        t("足球联赛", "Domestic leagues"),
        t("洲际俱乐部", "Club tournaments"),
        t("国内杯赛", "Domestic cups"),
        t("国家队", "National teams")
      };
      for (int i = 0; i < marks.length; i++) {
        League target = marks[i];
        int selected = schedule ? d.filter - 1 : b.league.position();
        if (selected >= target.position()) menu.cursor = i + (schedule ? 1 : 0);
        menu.add(
                Icon.SHIELD,
                names[i],
                () -> {
                  if (schedule) d.filter = target.position() + 1;
                  else {
                    b.enter(target, now, results);
                    if (results) b.suggestWeek(d.boards.games(), now);
                  }
                  d.reconcile(now);
                })
            .league(target)
            .value(target.label(d.english));
      }
      return true;
    }
    if (table
        && key == Key.RIGHT
        && d.pick < 0
        && b.focus == RESULTS
        && b.large
        && b.pages() > 0
        && b.ranking.metric == Rankings.Metric.TABLE
        && b.hasGroups()) {
      menu.start(Icon.PODIUM, t("排行榜", "Rankings"));
      menu.add(
          Icon.TABLE,
          b.more ? t("主要数据", "Main columns") : t("更多数据", "More columns"),
          () -> b.more = !b.more);
      menu.add(Icon.PEOPLE, t("切换分区或小组", "Groups and conferences"), this::groups);
      return true;
    }
    if (results
        && ((b.focus == RESULTS && key == Key.RIGHT)
            || (b.focus == OPTIONS && key == Key.OK && b.datesOnOk()))) {
      menu.start(Icon.HISTORY, t("历史赛果", "Results"));
      menu.add(Icon.HISTORY, t("最近七天", "Latest seven days"), () -> b.changeWeek(-b.weeksAgo, now));
      menu.add(Icon.CALENDAR, t("选择日期", "Choose date"), () -> new DatePicker(d, true, now).year());
      if (b.weeksAgo == 0) menu.cursor = 1;
      if (b.day.isEmpty()) {
        if (!b.results.isEmpty())
          menu.add(Icon.PLAY, t("查看本周", "This week"), () -> b.focus = RESULTS);
      } else {
        if (!b.results.isEmpty())
          menu.add(Icon.PLAY, t("查看当天", "View day"), () -> b.focus = RESULTS);
        menu.add(Icon.CALENDAR, t("查看整周", "Whole week"), () -> b.changeWeek(0, now));
      }
      if (BracketSeason.supports(b.league))
        for (int i = 1; i <= 3; i++) {
          int choice = i;
          menu.add(
              i == Browse.DRAW ? Icon.BRACKET : Icon.CUP,
              Browse.shortcutLabel(i, d.english),
              () -> openSeason(choice, now));
        }
      return true;
    }
    if (table
        && key == Key.RIGHT
        && b.focus == RESULTS
        && b.pages() > 0
        && b.ranking.metric == Rankings.Metric.TABLE) {
      if (d.pick >= 0) {
        neighbors();
        return true;
      }
      if (b.hasGroups()) {
        groups();
        return menu.active();
      }
    }
    return false;
  }

  private void openSeason(int choice, long now) {
    Match game = d.page == HISTORY ? b.current() : null;
    int year =
        choice == Browse.DRAW
            ? BracketSeason.latest(b.league, now)
            : BracketSeason.newest(b.league, now);
    if (game != null
        && (BracketSeason.knockout(game)
            || !b.league.basketball() && b.league != League.MLS && choice != Browse.DRAW))
      year = BracketSeason.forGame(game);
    else if (d.page == HISTORY && b.week != null && b.weeksAgo > 0)
      year = BracketSeason.latest(b.league, b.week.end - 1);
    int mode =
        choice == Browse.DRAW
            ? BracketView.TREE
            : choice == Browse.SEASON ? BracketView.SEASON : BracketView.ROUNDS;
    BracketView.open(d.studio, b.league, year, mode, game == null ? "" : game.key);
  }

  private boolean shortcut(Key key, boolean history, long now) {
    if (b.shortcut > 0) {
      if (key == Key.OK || key == Key.DOWN) openSeason(b.shortcut, now);
      else if (key == Key.RIGHT || key == Key.LEFT) {
        if (history)
          b.shortcut =
              Math.max(0, Math.min(Browse.ROUNDS, b.shortcut + (key == Key.RIGHT ? 1 : -1)));
        else {
          int next = key == Key.RIGHT ? 1 : 0;
          b.shortcut = 0;
          if (next != b.metricIndex) {
            b.metricIndex = next;
            b.reset();
          }
        }
      } else {
        b.shortcut = 0;
        return false;
      }
      return true;
    }
    if (key == Key.RIGHT && (history ? b.weeksAgo == 0 : b.metricIndex == 0)
        || !history && key == Key.LEFT && b.metricIndex == 1) {
      b.shortcut = Browse.DRAW;
      return true;
    }
    return false;
  }

  void groups() {
    if (!b.hasGroups()) return;
    String here = b.ranking.pages.get(b.page).group;
    b.positions.put(here, b.page);
    menu.start(Icon.PEOPLE, t("选择小组或分区", "Groups and conferences"));
    Set<String> used = new HashSet<>();
    for (int i = 0; i < b.pages(); i++) {
      Rankings.Page p = b.ranking.pages.get(i);
      if (!used.add(p.group)) continue;
      if (p.group.equals(here)) menu.cursor = menu.items.size();
      int dest = b.positions.containsKey(p.group) ? b.positions.get(p.group) : i;
      menu.add(
              Icon.PEOPLE,
              p.title(d.english),
              () -> {
                if (dest < b.pages() && b.ranking.pages.get(dest).group.equals(p.group))
                  b.page = dest;
              })
          .current(p.group.equals(here))
          .value(groupCount(p.group));
    }
    if (menu.items.size() == 1) menu.close();
  }

  private String groupCount(String group) {
    int count = 0;
    for (Rankings.Page p : b.ranking.pages) if (p.group.equals(group)) count += p.rows.size();
    return count + t(" 队", " teams");
  }

  private String zone(String code) {
    switch (code) {
      case "UCL":
        return t("欧冠区", "Champions League");
      case "UEL":
        return t("欧联区", "Europa League");
      case "UECL":
        return t("欧协联区", "Conference League");
      case "REL":
        return t("降级区", "Relegation");
      default:
        return "";
    }
  }

  void neighbors() {
    if (d.pick >= d.rankingRows().size()) return;
    Rankings.Row ref = d.rankingRows().get(d.pick);
    String group = b.ranking.pages.get(b.page).group;
    menu.start(
        Icon.PODIUM, t("相邻球队与资格线", "Neighbors and cutoffs") + "   ·   " + ref.team.name(d.english));
    List<Rankings.Row> all = new ArrayList<>();
    for (Rankings.Page page : b.ranking.pages) if (page.group.equals(group)) all.addAll(page.rows);
    int at = all.indexOf(ref);
    for (int j = 0; j < all.size(); j++) {
      Rankings.Row row = all.get(j);
      if (Math.abs(j - at) > 1
          && (row.zone.isEmpty() || j > 0 && row.zone.equals(all.get(j - 1).zone))) continue;
      String diff = "";
      try {
        if (b.league.basketball()) diff = t("胜差  ", "GB  ") + row.cells[3];
        else {
          int gap = Integer.parseInt(row.cells[7]) - Integer.parseInt(ref.cells[7]),
              games = Integer.parseInt(ref.cells[0]) - Integer.parseInt(row.cells[0]);
          diff =
              String.format(Locale.US, "  %+d", gap)
                  + t(" 分", " pts")
                  + (games > 0 ? "  " + games + t(" 场少赛", " in hand") : "");
        }
      } catch (NumberFormatException ignored) {
      }
      if (row == ref) menu.cursor = menu.items.size();
      menu.add(
              Icon.SHIELD,
              row.team.name(d.english),
              () -> {
                for (int i = 0; i < b.pages(); i++) {
                  Rankings.Page page = b.ranking.pages.get(i);
                  if (!page.group.equals(group)) continue;
                  for (int k = 0; k < page.rows.size(); k++)
                    if (row.team.id.equals(page.rows.get(k).team.id)) {
                      b.page = i;
                      d.pick = k;
                      return;
                    }
                }
              })
          .team(row.team)
          .rank(row.rank)
          .current(row == ref)
          .detail(zone(row.zone))
          .value(diff.trim());
    }
  }

  void move(int dx, int dy, int pg, boolean ok, long now) {
    if (d.page == Page.RANKINGS && b.hasExtraColumns() && b.focus == RESULTS && dx != 0) {
      if (dx > 0 || d.browse.more) {
        d.browse.more = !d.browse.more;
        return;
      }
    }
    League previous = d.browse.league;
    if (d.page == Page.HISTORY
        && d.browse.focus == Browse.Focus.RESULTS
        && ok
        && d.current() != null) d.openMatch(d.current());
    else if (d.page == Page.RANKINGS
        && d.browse.focus == Browse.Focus.RESULTS
        && ok
        && !d.rankingRows().isEmpty()) {
      d.pick = 0;
      d.pickTeam = false;
    } else if (d.browse.move(d.page == Page.HISTORY, dx, dy, pg, ok, now)) d.top(now);
    if (d.page == Page.HISTORY && previous != d.browse.league)
      d.browse.suggestWeek(d.boards.games(), now);
  }

  public void largeRankings(boolean value) {
    if (value == d.browse.large) return;
    d.browse.large = value;
    d.browse.more = false;
    if (d.browse.ranking == null || d.rankingRows().isEmpty()) return;
    Rankings.Row anchor =
        d.rankingRows().get(Math.max(0, Math.min(d.pick, d.rankingRows().size() - 1)));
    d.browse.ranking = d.browse.ranking.resize(value ? 6 : 8);
    for (int i = 0; i < d.browse.pages(); i++) {
      int index = d.browse.ranking.pages.get(i).rows.indexOf(anchor);
      if (index >= 0) {
        d.browse.page = i;
        if (d.pick >= 0) d.pick = index;
        return;
      }
    }
  }
}
