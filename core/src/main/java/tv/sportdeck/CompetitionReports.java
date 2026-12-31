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
          ui.t("不在当前积分榜中", "Outside current standings"),
          ui.t("历史赛季与本季分开", "This table is for the current season"),
          "");
      return;
    }
    League l = table.league;
    String rank = chosen.rank > 0 ? "#" + chosen.rank : "–";
    boolean modern = StandingsVisuals.playIn(table);
    if (l.basketball()) {
      ui.info(
          Icon.PODIUM,
          s.subject.name(d.english),
          ui.t("当前东部或西部排名", "Current conference rank"),
          rank);
      if (modern) ui.info(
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
            ui.t("同分和跨组比较以官方排名为准", "Official rankings decide ties and cross-group comparisons"),
            "");
      if (base < 0) return;
      for (Match game : d.boards.games(l)) {
        if (game.state == Match.State.PRE && (game.home.id.equals(id) || game.away.id.equals(id))) {
          ui.row(Icon.CALENDAR,
              ui.t("本队赛后积分", "Points after this game"),
              ui.t("若胜 / 平 / 负", "Win / draw / loss"),
              (base + 3) + " / " + (base + 1) + " / " + base, null).visual =
              StandingsVisuals.own(chosen.team, base);
          break;
        }
      }
      StandingsVisuals.fixtures(ui, table, group, id, base, d.boards.games(l));
    }
    for (Rankings.Page page : table.pages)
      if (page.group.equals(group))
        for (Rankings.Row r : page.rows) {
          if (r.rank > 0 && chosen.rank > 0 && Math.abs(r.rank - chosen.rank) > 3
              && !(modern && StandingsVisuals.boundary(r.rank))) continue;
          String line = StandingsVisuals.line(d, r, modern);
          String value = l.basketball() ? r.value(0, false) + " – " + r.value(1, false)
              : r.value(7, false) + ui.t(" 分", " pts");
          String gap = StandingLines.distance(d, chosen, r, l.basketball());
          String context = r == chosen ? ui.t("所选球队", "Selected") : gap;
          Studio.Row row = ui.row(Icon.TABLE,
              (r.rank <= 0 ? "–" : "#" + r.rank) + "   " + r.team.name(d.english),
              page.title(d.english) + " " + line + " " + context, value, null);
          row.visual = StandingsVisuals.team(r, r == chosen, line, context, value, false);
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
    int year =
        m == null ? BracketSeason.latest(l, System.currentTimeMillis()) : BracketSeason.forGame(m);
    BracketView.open(ui, l, year, BracketView.TREE, m == null ? "" : m.key);
  }
}
