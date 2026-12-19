package tv.sportdeck;

import static tv.sportdeck.Studio.*;
import static tv.sportdeck.Studio.View.*;

import java.util.*;

/** Match-specific pages. Each number is either supplied, counted or explicitly hypothetical. */
final class MatchReports {
  private final Studio ui;
  private final Deck d;

  MatchReports(Studio ui) {
    this.ui = ui;
    d = ui.d;
  }

  private String t(String cn, String en) {
    return d.tr(cn, en);
  }

  private void info(Icon icon, String name, String note, String value) {
    ui.info(icon, name, note, value);
  }

  private void action(Icon icon, String name, String note, Runnable run) {
    ui.action(icon, name, note, run);
  }

  void populate(Screen s) {
    if (s.view == BRACKET) {
      drawBracket(s);
      return;
    }
    if (s.view == RACE) {
      impact(s);
      return;
    }
    Match m = s.game;
    if (m == null) return;
    Match.Detail detail = d.boards.details(m);
    if (detail == null && s.data != null) detail = s.data.detail;
    ui.caption = ui.pair(m);
    if (s.view == MATCH) {
      ui.title = t("比赛中心", "Match center");
      action(
          Icon.INSIGHTS,
          m.nba() ? t("关键回合与节次", "Scoring by period") : t("射门分布与时段", "Shots by interval"),
          m.nba()
              ? t("逐球、末段和加时", "Play-by-play, clutch and OT")
              : t("按五分钟查看射门和角球", "Shots and corners in five-minute intervals"),
          () -> analysis(m.nba() ? NBA : FOOT, m));
      if (m.nba())
        action(
            Icon.PEOPLE,
            t("五人组与在场表现", "Lineups and on/off"),
            t("同场时间与净胜分", "Time together and plus/minus"),
            () -> analysis(UNITS, m));
      Match.Detail cached = detail;
      action(
          Icon.CALENDAR,
          t("赛前情报", "Match preview"),
          t("交手、赛程间隔和缺阵报告", "Meetings, rest days and availability"),
          () ->
              ui.read(
                  PREVIEW,
                  f -> {
                    Explorer.Data v = f.explorer().preview(m);
                    v.detail = cached == null ? f.detail(m) : cached;
                    return v;
                  }));
      action(
          Icon.CUP,
          t("淘汰赛对阵", "Knockout bracket"),
          m.context.label(d.english) + "   " + m.context.seriesLabel(m, d.english),
          () -> bracket(m.league, m));
      if (!m.league.knockoutOnly())
        for (int i = 0; i < 2; i++) {
          Subject club = new Subject(m.league, m.team(i), null);
          action(
              Icon.PODIUM,
              t("晋级形势  ·  ", "Standings  ·  ") + club.name(d.english),
              t("当前赛季 · 关联场次", "Current season · Related games"),
              () -> race(club));
        }
      if (m.state == Match.State.FINAL)
        action(
            Icon.HISTORY,
            ui.replay.index(m.key) >= 0
                ? t("移出平行比赛日", "Remove from parallel day")
                : t("加入平行比赛日", "Add to parallel day"),
            t("最多四场，按比赛分钟对齐", "Up to four games, aligned by minute"),
            () -> ui.addReplay(m));
      action(
          Icon.PULSE,
          t("赛场动态", "Game alerts"),
          t("查看其他场次的变化", "Updates from other games"),
          () -> ui.open(UPDATES));
      if (m.state != Match.State.FINAL) {
        boolean muted = d.library.muted.contains(m.key);
        action(
            Icon.PULSE,
            muted ? t("恢复本场提醒", "Unmute this game") : t("本场静音", "Mute this game"),
            t("动态记录仍会保留", "Events stay in the activity log"),
            () -> {
              d.library.mute(m);
              d.changed = true;
              ui.rebuild();
            });
      }
      action(
          Icon.GRID,
          t("编辑同屏", "Edit multiview"),
          t("把这场比赛固定到同屏视图", "Choose games to pin"),
          () -> ui.open(WALL));
      for (int i = 0; i < 2; i++) ui.entity(new Subject(m.league, m.team(i), null));
      ui.entity(new Subject(m.league, null, null));
      if (m.state == Match.State.FINAL)
        action(Icon.PLAY, t("打开平行比赛日", "Parallel matchday"), "", () -> ui.open(REPLAY));
      return;
    }
    if (detail == null) {
      ui.title = t("比赛数据", "Match data");
      return;
    }
    Analysis a = detail.analysis;
    switch (s.view) {
      case PREVIEW:
        ui.title = t("赛前情报", "Match preview");
        if (s.data != null)
          for (int i = 0; i < 2; i++) {
            Match.Team team = m.team(i);
            Integer rest = s.data.rest.get(team.id);
            info(
                Icon.CALENDAR,
                team.name(d.english),
                t("同赛事前一场后的完整休息日", "Full days off in this competition"),
                rest == null
                    ? "–"
                    : m.nba() && rest == 0 ? t("背靠背", "Back-to-back") : rest + t(" 天", " days"));
          }
        for (int i = 0; i < 2; i++) {
          List<Match.Player> starters = detail.sides[i].starters;
          if (starters.size() != (m.nba() ? 5 : 11)) continue;
          int side = i;
          action(
              Icon.JERSEY,
              m.team(i).name(d.english) + t("  ·  首发", "  ·  Starters"),
              t("查看已公布的首发名单", "View listed starters"),
              () -> {
                ui.open(View.STARTERS);
                ui.screen.option = side;
                ui.rebuild();
              });
        }
        for (Analysis.Record r : a.meetings)
          info(Icon.HISTORY, r.title, Dates.format(r.date, "yyyy/MM/dd"), r.detail);
        if (a.meetings.isEmpty())
          info(Icon.INFO, t("暂无此前交手", "No prior meetings supplied"), "ESPN", "");
        for (Analysis.Record r : a.availability) {
          info(
              Icon.WARNING,
              r.title,
              m.team(r.side).name(d.english)
                  + "  ·  "
                  + (r.date == 0
                      ? t("未注明日期", "Undated")
                      : Dates.format(r.date, "yyyy/MM/dd  HH:mm")),
              status(r.detail));
        }
        if (a.availability.isEmpty())
          info(
              Icon.INFO,
              t("未提供伤停报告", "Availability not supplied"),
              t("未出场不等于受伤", "Absence alone does not indicate injury"),
              "");
        break;
      case STARTERS:
        ui.title = t("首发阵容", "Starters");
        ui.caption = m.team(s.option).name(d.english);
        for (Match.Player p : detail.sides[s.option].starters)
          ui.entity(new Subject(m.league, m.team(s.option), p));
        break;
      case FOOT:
        football(s, m, a);
        break;
      case NBA:
        basketball(s, m, a);
        break;
      case UNITS:
        ui.title = t("五人组", "Five-player lineups");
        ui.caption = t("按共同上场时间排序", "Sorted by time together");
        ui.tip = t("左右切换五人组和个人", "Left / right · Units or players");
        if (!a.units.isEmpty() && s.option == 1) {
          ui.title = t("个人在场表现", "On / off court");
          ui.caption = t("左为在场净胜分，右为离场净胜分", "Point differential · On / off court");
          for (int side = 0; side < 2; side++) {
            Match.Team team = m.team(side);
            for (Match.Player player : detail.sides[side].players) {
              int millis = 0, net = 0;
              for (Rotation.Unit unit : a.units)
                if (unit.side == side && Arrays.asList(unit.ids).contains(player.id)) {
                  millis += unit.millis;
                  net += unit.net;
                }
              if (millis <= 0) continue;
              Subject subject = new Subject(m.league, team, player);
              String minutes =
                  String.format(Locale.US, "%d:%02d", millis / 60000, millis / 1000 % 60);
              String values =
                  String.format(
                      Locale.US, "%+d   /   %+d", net, team.score - m.team(1 - side).score - net);
              ui.row(
                          Icon.JERSEY,
                          player.en,
                          team.name(d.english) + "   ·   " + minutes,
                          values,
                          () -> ui.person(subject))
                      .subject =
                  subject;
            }
          }
          break;
        }
        if (a.units.isEmpty())
          info(
              Icon.INFO,
              t("无法核实完整轮换", "Lineups unavailable"),
              t("需要完整的首发、换人和出场时间", "Requires verified starters, substitutions and minutes"),
              "");
        for (Rotation.Unit u : a.units) {
          StringBuilder first = new StringBuilder(), last = new StringBuilder();
          for (int i = 0; i < 5; i++) {
            StringBuilder line = i < 2 ? first : last;
            if (line.length() > 0) line.append("  ·  ");
            line.append(a.names.get(u.ids[i]));
          }
          info(
              Icon.PEOPLE,
              m.team(u.side).abbr + "   " + first,
              last.toString(),
              String.format(
                  Locale.US, "%d:%02d   %+d", u.millis / 60000, u.millis / 1000 % 60, u.net));
        }
        break;
      default:
        break;
    }
  }

  private String status(String value) {
    if (d.english) return value;
    switch (value) {
      case "Day-To-Day":
        return "每日观察";
      case "Out":
        return "缺阵";
      case "Doubtful":
        return "出战存疑";
      case "Questionable":
        return "出战未定";
      case "Probable":
        return "有望出场";
      default:
        return value;
    }
  }

  private void analysis(View v, Match m) {
    if (d.boards.details(m) != null) ui.open(v);
    else
      ui.read(
          v,
          f -> {
            Explorer.Data data = new Explorer.Data();
            data.detail = f.detail(m);
            return data;
          });
  }

  private void football(Screen s, Match m, Analysis a) {
    ui.title = t("射门与角球", "Shots & corners");
    ui.tip = t("左右切换时段和点球", "Left / right · Intervals or penalties");
    if (s.option == 1) {
      ui.caption = t("点球大战", "Shootout");
      for (Analysis.Play p : a.shootout)
        info(
            Icon.BALL,
            p.player.isEmpty() ? m.team(p.side).name(d.english) : p.player,
            m.team(p.side).name(d.english)
                + "  ·  "
                + (p.points > 0 ? t("命中", "Scored") : t("未进", "Missed")),
            p.score());
      return;
    }
    ui.caption = t("左为主队   ·   右为客队", "Home left   ·   Away right");
    if (a.totalShots[0] + a.totalShots[1] > 0) {
      info(
          Icon.TARGET,
          t("射正 / 射门", "On target / shots"),
          t("按已记录的射门事件计算", "From recorded attempts"),
          a.onTarget[0]
              + "/"
              + a.totalShots[0]
              + "   ·   "
              + a.onTarget[1]
              + "/"
              + a.totalShots[1]);
    }
    for (int i = 0; i < a.shots.length; i++) {
      int[] sh = a.shots[i], co = a.corners[i];
      if (sh[0] + sh[1] + co[0] + co[1] == 0) continue;
      ui.row(
                  Icon.CLOCK,
                  (i * 5)
                      + "′ – "
                      + (i * 5 + 5)
                      + "′"
                      + (i == 8 || i == 17 || i == 20 || i == 23 ? "+" : ""),
                  t("角球  ", "Corners  ") + co[0] + " – " + co[1],
                  t("射门  ", "Shots  ") + sh[0] + " – " + sh[1],
                  null)
              .bucket =
          i;
    }
  }

  private void basketball(Screen s, Match m, Analysis a) {
    ui.title = t("关键回合", "Scoring plays");
    ui.tip = t("左右切换节次和攻势", "Left / right · Period or run");
    if (s.option == Math.max(4, m.period) + 2) {
      ui.caption = t("单节内连续得分  ·  至少 6 分", "Unanswered runs of 6+ in one period");
      for (int end = a.plays.size() - 1; end >= 0; ) {
        int begin = end;
        Analysis.Play last = a.plays.get(end);
        int points = last.points;
        while (points > 0 && begin > 0) {
          Analysis.Play prev = a.plays.get(begin - 1);
          if (prev.period != last.period || prev.side != last.side || prev.points == 0) break;
          points += prev.points;
          begin--;
        }
        if (points >= 6) {
          Analysis.Play first = a.plays.get(begin);
          String period = last.period <= 4 ? "Q" + last.period : "OT" + (last.period - 4);
          info(
              Icon.PULSE,
              m.team(last.side).name(d.english) + "   " + points + "–0",
              period + "   " + first.clock + "  –  " + last.clock,
              last.score());
        }
        end = begin - 1;
      }
      return;
    }
    ui.caption =
        s.option == 0
            ? t("全部得分", "All scoring plays")
            : s.option == 1
                ? t("末节和加时 · 最后五分钟内分差不超过 5", "Last 5 min of Q4 / OT · within 5 before play")
                : s.option <= 5 ? "Q" + (s.option - 1) : "OT" + (s.option - 5);
    for (int i = a.plays.size() - 1; i >= 0; i--) {
      Analysis.Play p = a.plays.get(i);
      if (s.option == 1 && !p.clutch || s.option >= 2 && s.option - 1 != p.period) continue;
      String who = p.player.isEmpty() ? m.team(p.side).abbr : p.player;
      String clock = (p.period <= 4 ? "Q" + p.period : "OT" + (p.period - 4)) + "   " + p.clock;
      info(
          Icon.BASKETBALL,
          clock + "    " + who,
          m.team(p.side).name(d.english)
              + "  ·  "
              + (p.points == 0 ? t("比分调整", "Correction") : "+" + p.points),
          p.score());
    }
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

  private void impact(Screen s) {
    ui.title = t("晋级形势", "Standings impact");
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
      info(
          Icon.INFO,
          t("当前积分榜未收录", "Outside current standings"),
          t("历史赛季与本季分开", "This table is for the current season"),
          "");
      return;
    }
    League l = table.league;
    String rank = chosen.rank > 0 ? "#" + chosen.rank : "–";
    if (l.basketball()) {
      info(Icon.PODIUM, s.subject.name(d.english), t("当前东部或西部排名", "Current conference rank"), rank);
      info(
          Icon.INFO,
          t("前六直接晋级，第 7–10 名参加附加赛", "Top six qualify · 7–10 enter the Play-In"),
          t("按当前排名展示，非锁定席位", "Current position, no clinch implied"),
          "");
    } else {
      int base = points(chosen);
      info(
          Icon.PODIUM,
          s.subject.name(d.english),
          t("当前排名与积分", "Current rank and points"),
          rank + "   " + (base < 0 ? "–" : base));
      if (l == League.CHAMPIONS || l == League.EUROPA || l == League.CONFERENCE)
        info(
            Icon.INFO,
            t("前八直通，第 9–24 名进入附加赛", "Top eight advance · 9–24 enter play-offs"),
            t("排名随赛果变化", "Positions may change"),
            "");
      else if (l.groups() && l != League.NATIONS && l != League.WORLD_QUAL && l != League.EURO_QUAL)
        info(
            Icon.INFO,
            t("小组前两名直接晋级", "Top two advance"),
            t("同分和跨组比较以官方排名为准", "Ties and third-place comparisons require official results"),
            "");
      if (base < 0) return;
      for (Match game : d.boards.games(l)) {
        if (game.state == Match.State.PRE && (game.home.id.equals(id) || game.away.id.equals(id))) {
          info(
              Icon.CALENDAR,
              t("本队赛后积分", "Points after this game"),
              t("若胜 / 平 / 负", "Win / draw / loss"),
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
                      ? t("进行中，积分榜可能已更新", "Live · table may include this game")
                      : t("对手胜 / 平 / 负", "Rival W / D / L")
                          + "   "
                          + (value + 3)
                          + " / "
                          + (value + 1)
                          + " / "
                          + value
                          + "    ·    "
                          + (value + 3 == base
                              ? t("若胜追平本队当前积分", "A win matches current points")
                              : value <= base
                                  ? t("若胜超过本队当前积分", "A win passes current points")
                                  : t("目前领先", "Currently ahead"));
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
          info(
              Icon.TABLE,
              (r.rank <= 0 ? "–" : "#" + r.rank) + "   " + r.team.name(d.english),
              page.title(d.english),
              l.basketball() ? r.cells[0] + " – " + r.cells[1] : r.cells[7] + t(" 分", " pts"));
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

  private void bracket(League l, int year) {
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

  private void drawBracket(Screen s) {
    ui.title = t("淘汰赛对阵", "Knockout bracket");
    ui.caption = s.league.label(d.english) + "   ·   " + s.year;
    ui.tip = t("左右换年份", "Left / right · Year");
    if (s.data == null) return;
    if (s.data.partial) info(Icon.WARNING, t("仅显示已返回的场次", "Some results are missing"), "ESPN", "");
    for (Match m : ties(s.data.games)) {
      String label = m.context.seriesLabel(m, d.english);
      ui.row(
                  Icon.CUP,
                  ui.pair(m),
                  m.context.label(d.english)
                      + "    "
                      + Dates.format(m.start, "MM/dd")
                      + "   "
                      + m.status(d.english),
                  label.isEmpty() ? m.score() : label,
                  () -> d.visit(m))
              .game =
          m;
    }
  }

  boolean change(Screen s, int dx) {
    if (s.view == NBA || s.view == FOOT || s.view == UNITS) {
      int size = s.view == NBA ? Math.max(4, s.game.period) + 3 : 2;
      s.option = (s.option + dx + size) % size;
      s.cursor = 0;
      ui.rebuild();
      return true;
    }
    if (s.view == MONTH && s.text.length() >= 6) {
      Calendar c = Calendar.getInstance();
      c.set(
          Integer.parseInt(s.text.substring(0, 4)),
          Integer.parseInt(s.text.substring(4, 6)) - 1,
          1);
      c.add(Calendar.MONTH, dx);
      ui.screen = s.parent;
      ui.month(s.league, Dates.format(c.getTimeInMillis(), "yyyyMM"));
      return true;
    }
    if (s.view == TEAM || s.view == BRACKET) {
      int year =
          s.year == 0 ? DirectoryEngine.seasons(s.league, Calendar.getInstance())[0] : s.year;
      year = Math.max(1900, Math.min(Calendar.getInstance().get(Calendar.YEAR) + 1, year + dx));
      ui.screen = s.parent;
      if (s.view == TEAM) ui.team(s.subject, year);
      else bracket(s.league, year);
      return true;
    }
    return false;
  }
}
