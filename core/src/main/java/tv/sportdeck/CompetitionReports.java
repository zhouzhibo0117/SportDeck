package tv.sportdeck;

import static tv.sportdeck.Studio.*;
import static tv.sportdeck.Studio.View.*;

import java.util.*;

/** Standings projections and knockout rounds, separate from match statistics. */
final class CompetitionReports {
  private final Studio ui;
  private final Deck d;

  CompetitionReports(Studio ui) {
    this.ui = ui;
    d = ui.d;
  }

  void race(Subject subject) {
    League l = subject.league;
    if (l.knockoutOnly()) {
      bracket(l, null);
      return;
    }
    ui.read(
        RACE,
        f -> {
          Explorer.Data data = new Explorer.Data();
          data.table = f.rankings(l, Rankings.Metric.TABLE);
          return data;
        });
    ui.screen.subject = subject;
    ui.screen.league = l;
    ui.screen.refresh = 60000;
    ui.rebuild();
  }

  void impact(Screen s) {
    ui.title = ui.t("晋级形势", "Standings impact");
    if (s.subject == null || s.data == null || s.data.table == null) return;
    Rankings table = s.data.table;
    String id = s.subject.team.id;
    Rankings.Row chosen = null;
    String group = null;
    for (Rankings.Page page : table.pages)
      for (Rankings.Row r : page.rows)
        if (r.team.id.equals(id)) {
          chosen = r;
          group = page.group;
        }
    ui.caption = s.subject.name(d.english) + "   ·   " + table.season;
    if (chosen == null) {
      ui.info(
          Icon.INFO,
          ui.t("当前积分榜未收录", "Outside current standings"),
          ui.t("历史赛季与本季分开", "This table is for the current season"),
          "");
      return;
    }
    League l = table.league;
    String rank = chosen.rank > 0 ? "#" + chosen.rank : "–";
    if (l.basketball()) {
      ui.info(
          Icon.PODIUM,
          s.subject.name(d.english),
          ui.t("当前东部或西部排名", "Current conference rank"),
          rank);
      ui.info(
          Icon.INFO,
          ui.t("前六直接晋级，第 7–10 名参加附加赛", "Top six qualify · 7–10 enter the Play-In"),
          ui.t("当前排名", "Current standings"),
          "");
    } else {
      int base = points(chosen);
      ui.info(
          Icon.PODIUM,
          s.subject.name(d.english),
          ui.t("当前排名与积分", "Current rank and points"),
          rank + "   " + (base < 0 ? "–" : base));
      if (l == League.CHAMPIONS || l == League.EUROPA || l == League.CONFERENCE)
        ui.info(
            Icon.INFO,
            ui.t("前八直通，第 9–24 名进入附加赛", "Top eight advance · 9–24 enter play-offs"),
            ui.t("排名随赛果变化", "Positions may change"),
            "");
      else if (l.groups() && l != League.NATIONS && l != League.WORLD_QUAL && l != League.EURO_QUAL)
        ui.info(
            Icon.INFO,
            ui.t("小组前两名直接晋级", "Top two advance"),
            ui.t("同分和跨组比较以官方排名为准", "Ties and third-place comparisons require official results"),
            "");
      if (base < 0) return;
      for (Match game : d.boards.games(l)) {
        if (game.state == Match.State.PRE && (game.home.id.equals(id) || game.away.id.equals(id))) {
          ui.info(
              Icon.CALENDAR,
              ui.t("本队赛后积分", "Points after this game"),
              ui.t("若胜 / 平 / 负", "Win / draw / loss"),
              (base + 3) + " / " + (base + 1) + " / " + base);
          break;
        }
      }
      for (Match game : d.boards.games(l)) {
        if (game.state != Match.State.PRE && !game.live()) continue;
        if (id.equals(game.home.id) || id.equals(game.away.id)) continue;
        for (Rankings.Page page : table.pages)
          if (page.group.equals(group))
            for (Rankings.Row other : page.rows) {
              int value = points(other);
              if (value < 0
                  || Math.abs(base - value) > 3
                  || !other.team.id.equals(game.home.id) && !other.team.id.equals(game.away.id))
                continue;
              String math =
                  game.live()
                      ? ui.t("进行中，积分榜可能已更新", "Live · table may include this game")
                      : ui.t("对手胜 / 平 / 负", "Rival W / D / L")
                          + "   "
                          + (value + 3)
                          + " / "
                          + (value + 1)
                          + " / "
                          + value
                          + "    ·    "
                          + (value + 3 == base
                              ? ui.t("若胜追平本队当前积分", "A win matches current points")
                              : value <= base
                                  ? ui.t("若胜超过本队当前积分", "A win passes current points")
                                  : ui.t("目前领先", "Currently ahead"));
              ui.action(
                          Icon.PULSE,
                          other.team.name(d.english) + "   ·   " + ui.pair(game),
                          math,
                          () -> d.visit(game))
                      .game =
                  game;
            }
      }
    }
    for (Rankings.Page page : table.pages)
      if (page.group.equals(group))
        for (Rankings.Row r : page.rows) {
          if (r.rank > 0 && chosen.rank > 0 && Math.abs(r.rank - chosen.rank) > 3) continue;
          ui.info(
              Icon.TABLE,
              (r.rank <= 0 ? "–" : "#" + r.rank) + "   " + r.team.name(d.english),
              page.title(d.english),
              l.basketball() ? r.cells[0] + " – " + r.cells[1] : r.cells[7] + ui.t(" 分", " pts"));
        }
  }

  static int points(Rankings.Row r) {
    if (r.cells.length <= 7) return -1;
    try {
      return Integer.parseInt(r.cells[7]);
    } catch (NumberFormatException ex) {
      return -1;
    }
  }

  void bracket(League l, Match m) {
    Calendar now = Calendar.getInstance();
    int year = now.get(Calendar.YEAR);
    if (m != null) year = Integer.parseInt(Dates.format(m.start, "yyyy"));
    else if (l == League.ASIAN) year = year >= 2027 ? 2027 : 2024;
    else if (l == League.AMERICAS || l == League.EURO) year = 2024;
    else if (l == League.CLUB_WORLD) year = 2025;
    else if (l == League.WORLD) year = year >= 2026 ? 2026 : 2022;
    bracket(l, year);
  }

  void bracket(League l, int year) {
    ui.read(BRACKET, f -> f.explorer().rounds(l, year));
    ui.screen.league = l;
    ui.screen.year = year;
    ui.screen.refresh = 180000;
    ui.rebuild();
  }

  static List<Match> ties(List<Match> games) {
    Map<String, Match> matched = new LinkedHashMap<>();
    for (Match m : games) {
      String stage = m.context.stage;
      if (!m.nba()
          && !stage.matches(".*(final|playoff|round|leg|cup|place).*")
          && m.context.leg == 0) continue;
      if (stage.contains("regular-season") || stage.contains("group-stage")) continue;
      String key =
          m.home.id.compareTo(m.away.id) < 0
              ? m.home.id + ":" + m.away.id
              : m.away.id + ":" + m.home.id;
      key = stage + "/" + key;
      Match last = matched.get(key);
      if (last != null && last.state != Match.State.PRE && m.state == Match.State.PRE) continue;
      if (last == null || last.state != Match.State.LIVE) matched.put(key, m);
    }
    return new ArrayList<>(matched.values());
  }

  void drawBracket(Screen s) {
    ui.title = ui.t("淘汰赛对阵", "Knockout bracket");
    ui.caption = s.league.label(d.english) + "   ·   " + s.year;
    ui.tip = ui.t("左右换年份", "Left / right · Year");
    if (s.data == null) return;
    if (s.data.partial) ui.info(Icon.WARNING, ui.t("部分赛果缺失", "Some results missing"), "ESPN", "");
    for (Match m : ties(s.data.games)) {
      String label = m.context.seriesLabel(m, d.english);
      ui.row(
                  Icon.CUP,
                  ui.pair(m),
                  m.context.label(d.english)
                      + "    "
                      + Dates.shortDate(m.start, d.english)
                      + "   "
                      + m.status(d.english),
                  label.isEmpty() ? m.displayScore() : label,
                  () -> d.visit(m))
              .game =
          m;
    }
  }

  static Match next(Match g, List<Match> games) {
    if (!g.context.confirmed(g)) return null;
    String[] order = {
      "round-of-64", "round-of-32", "round-of-16", "quarterfinals", "semifinals", "final"
    };
    int index = Arrays.asList(order).indexOf(g.context.stage);
    if (index < 0 || index + 1 >= order.length) return null;
    Match first = null;
    for (Match n : games)
      if (n.start > g.start
          && g.league == n.league
          && g.context.year == n.context.year
          && order[index + 1].equals(n.context.stage)
          && (n.home.id.equals(g.context.advancing) || n.away.id.equals(g.context.advancing))
          && (first == null || first.start > n.start)) first = n;
    return first;
  }
}
