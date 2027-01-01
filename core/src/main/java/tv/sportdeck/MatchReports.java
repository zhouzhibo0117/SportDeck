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
    Match m = s.game;
    if (m == null) return;
    if (m.original != null) {
      ui.title = t("比赛分析", "Match center");
      ui.caption = ui.pair(m);
      action(
          Icon.SHIELD,
          m.status(d.english),
          t("观赛设置", "Viewing options"),
          () -> ViewerPlayback.menu(d, m));
      return;
    }
    Match.Detail detail = d.boards.details(m);
    if (detail == null && s.data != null) detail = d.library.playback.detail(m, s.data.detail);
    if (detail == null && s.view == AVAILABILITY && s.parent != null && s.parent.data != null)
      detail = d.library.playback.detail(m, s.parent.data.detail);
    ui.caption = ui.pair(m);
    if (s.view == MATCH) {
      ui.title = t("比赛分析", "Match center");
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
      if (s.opening == null) s.opening = m.state;
      if (s.opening == Match.State.PRE) ui.rows.add(0, ui.rows.remove(ui.rows.size() - 1));
      String headline = MatchExtras.headline(d, m, detail);
      action(
          Icon.INSIGHTS,
          t("本场解读", "Game insights"),
          !headline.isEmpty()
              ? headline
              : m.nba()
                  ? t("比赛转折点、投篮区域与系列赛", "Turning points, shot zones and series")
                  : t("进球过程、场上名单与晋级形势", "Goals, lineups and qualification"),
          () -> MatchExtras.menu(d, m));
      int format = ui.rows.size();
      if (BracketSeason.supports(m.league))
        action(
            Icon.BRACKET,
            t("淘汰赛对阵", "Knockout bracket"),
            (m.context.label(d.english) + "   " + m.context.seriesLabel(m, d.english)).trim(),
            () -> ui.competitions.bracket(m.league, m));
      int standings = ui.rows.size();
      if (!m.league.knockoutOnly())
        for (int i = 0; i < 2; i++) {
          Subject club = new Subject(m.league, m.teamAt(i), null);
          ui.action(
              Icon.PODIUM,
              t("晋级形势  ·  ", "Standings  ·  ") + club.name(d.english),
              t("当前赛季 · 关联场次", "Current season · Related games"),
              () -> ui.competitions.race(club)).visual = MatchVisuals.race(m.teamAt(i));
        }
      int manage = ui.rows.size();
      if (s.opening == Match.State.FINAL && (ui.replay.index(m.key)>=0 || ui.replay.canAdd(d,m)))
        action(
            Icon.HISTORY,
            ui.replay.index(m.key) >= 0
                ? t("移出平行比赛日", "Remove from parallel matchday")
                : t("加入平行比赛日", "Add to parallel matchday"),
            t("最多四场，按比赛分钟对齐", "Up to four games, aligned by minute"),
            () -> ui.addReplay(m));
      action(
          Icon.PULSE,
          t("赛场动态", "Game alerts"),
          t("查看其他场次的变化", "Updates from other games"),
          () -> ui.open(UPDATES));
      if (s.opening != Match.State.FINAL) {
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
      for (int i = 0; i < 2; i++) ui.entity(new Subject(m.league, m.teamAt(i), null));
      ui.entity(new Subject(m.league, null, null));
      if (s.opening == Match.State.FINAL)
        action(Icon.PLAY, t("打开平行比赛日", "Parallel matchday"), "", () -> ui.open(REPLAY));
      action(
          Icon.SHIELD,
          t("防剧透与播放", "Spoilers and playback"),
          t("隐藏本场比分、调整延迟和线路偏好", "Hide this game, adjust delay and feeds"),
          () -> ViewerPlayback.menu(d, m));
      for (int j = 0; j < ui.rows.size(); j++)
        ui.rows.get(j).section =
            j < format
                ? (s.opening == Match.State.FINAL ? t("复盘", "Recap") : t("本场", "Game"))
                : j < manage ? t("赛制", "Format") : t("管理", "Manage");
      for (int j = standings; j < manage; j++)
        ui.rows.get(j).section = t("晋级形势", "Standings");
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
        for (int i = 0; i < 2; i++) {
          List<Match.Player> starters = detail.sides[m.sideAt(i)].starters;
          if (starters.size() != (m.nba() ? 5 : 11)) continue;
          int side = m.sideAt(i);
          action(
              Icon.JERSEY,
              m.teamAt(i).name(d.english) + t("  ·  首发", "  ·  Starters"),
              t("查看已公布的首发名单", "View listed starters"),
              () -> {
                ui.open(View.STARTERS);
                ui.screen.option = side;
                ui.rebuild();
              });
        }
        for (Analysis.Record r : a.meetings) MatchVisuals.meeting(ui, m, r);
        if (a.meetings.isEmpty())
          info(Icon.INFO, t("暂无交锋记录", "No head-to-head record"), "ESPN", "");
        if (!a.availability.isEmpty()) {
          int[] count = new int[2];
          for (Analysis.Record r : a.availability) count[r.side]++;
          action(
              Icon.WARNING,
              t("两队伤停报告", "Availability"),
              m.teamAt(0).scoreLabel(d.english)
                  + "   "
                  + count[m.sideAt(0)]
                  + "     ·     "
                  + m.teamAt(1).scoreLabel(d.english)
                  + "   "
                  + count[m.sideAt(1)],
              () -> ui.open(AVAILABILITY));
        }
        if (a.availability.isEmpty()) info(Icon.INFO, t("暂无伤停报告", "No injury report"), "", "");
        break;
      case AVAILABILITY:
        AvailabilityPanel.rows(ui, m, a);
        break;
      case STARTERS:
        ui.title = t("首发阵容", "Starters");
        ui.caption = m.team(s.option).name(d.english);
        for (Match.Player p : detail.sides[s.option].starters) {
          Subject starter = new Subject(m.league, m.team(s.option), p);
          ui.action(
                      Icon.JERSEY,
                      p.en,
                      Formation.role(p, d.english) + "    ·    " + t("球员档案", "Profile"),
                      () -> d.visit(starter))
                  .subject =
              starter;
        }
        break;
      case FOOT:
        football(s, m, a);
        break;
      case NBA:
        basketball(s, m, a);
        s.matches = ui.rows.size();
        if (s.matches == 0)
          info(
              Icon.INFO,
              a.plays.isEmpty()
                  ? t("暂无逐球数据", "No play-by-play data")
                  : t("没有符合条件的回合", "No plays match this filter"),
              t("左右切换筛选", "Left / right to change filter"),
              "");
        break;
      case UNITS:
        ui.title = t("五人组", "Five-player lineups");
        if (a.units.isEmpty()) {
          ui.tip = "";
          info(Icon.INFO, t("暂无轮换数据", "No rotation data"), "", "");
          break;
        }
        ui.caption = t("按共同时间排序 · 标出同队上一组的变化", "By time · Changes vs previous unit for team");
        ui.tip = t("左右切换五人组和个人", "Left / right · Units or players");
        if (s.option == 1) {
          ui.title = t("在场与离场", "On / off court");
          ui.caption = t("球员在场和离场时的球队净胜分", "Team point differential with and without player");
          int[] span = {1};
          for (int slot = 0; slot < 2; slot++) {
            int side = m.sideAt(slot);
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
              String values = String.format(
                  Locale.US, t("在 %+d   离 %+d", "On %+d  Off %+d"),
                  net, team.score - m.team(1 - side).score - net);
              Row row = ui.row(
                          Icon.JERSEY,
                          player.en,
                          team.name(d.english) + "   ·   " + minutes,
                          values,
                          () -> ui.person(subject));
              row.subject = subject;
              row.visual = MatchVisuals.onOff(m, player, side, minutes, net, span);
            }
          }
          break;
        }
        ReportEffects.Lineup[] prior = new ReportEffects.Lineup[2];
        for (Rotation.Unit u : a.units) {
          StringBuilder first = new StringBuilder(), last = new StringBuilder();
          for (int i = 0; i < 5; i++) {
            StringBuilder line = i < 2 ? first : last;
            if (line.length() > 0) line.append("  ·  ");
            line.append(a.names.get(u.ids[i]));
          }
          Row row = ui.row(
                      Icon.PEOPLE,
                      m.team(u.side).scoreLabel(d.english) + "   " + first,
                      last.toString(),
                      String.format(
                          Locale.US,
                          "%d:%02d   %+d",
                          u.millis / 60000,
                          u.millis / 1000 % 60,
                          u.net),
                      null);
          row.unit = u;
          prior[u.side] = new ReportEffects.Lineup(u, prior[u.side]);
          row.visual = MatchVisuals.unit(m, detail, prior[u.side]);
        }
        break;
      default:
        break;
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
    if (s.interval >= 0) {
      ui.caption = (s.interval * 5) + "′ – " + (s.interval * 5 + 5) + "′";
      ui.tip = "";
      for (Analysis.Attempt shot : a.recorded)
        if (shot.bucket == s.interval) {
          Row entry =
              ui.row(
                  EventNames.mark(shot.kind),
                  shot.player.isEmpty() ? m.team(shot.side).name(d.english) : shot.player,
                  shot.minute + "′   " + EventNames.event(shot.kind, d.english),
                  a.attempts.contains(shot)
                      ? m.team(shot.side).scoreLabel(d.english)
                      : t("无坐标", "Unmapped"),
                  null);
          entry.bucket = s.interval;
          entry.attempt = shot;
        }
      return;
    }
    if (s.option == 1) {
      ui.caption = t("点球大战", "Shootout");
      boolean steps = PlayPanel.ordered(a.shootout);
      if (a.shootout.isEmpty())
        info(Icon.BALL, t("暂无点球大战记录", "No shootout kicks recorded"), "", "");
      for (int k = 0; k < a.shootout.size(); k++) {
        Analysis.Play p = a.shootout.get(k);
        String team = m.team(p.side).name(d.english);
        if (steps && k > s.cursor) {
          info(Icon.BALL, team, t("第 " + (k + 1) + " 罚", "Kick " + (k + 1)), "—");
          MatchVisuals.kick(ui, m, p, k, true, false);
          continue;
        }
        info(
            Icon.BALL,
            p.player.isEmpty() ? team : p.player,
            team + "  ·  " + (p.points > 0 ? t("命中", "Scored") : t("未进", "Missed")),
            steps ? m.displayScore(p) : "");
        MatchVisuals.kick(ui, m, p, k, steps, true);
      }
      return;
    }
    ui.caption = t("左为主队   ·   右为客队", "Home left   ·   Away right");
    if (a.totalShots[0] + a.totalShots[1] > 0) {
      info(
          Icon.TARGET,
          t("射正 / 射门", "On target / shots"),
          t("射门统计", "Shots"),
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
      final int bucket = i;
      Row row = ui.row(
                  Icon.CLOCK,
                  (i * 5)
                      + "′ – "
                      + (i * 5 + 5)
                      + "′"
                      + (i == 8 || i == 17 || i == 20 || i == 23 ? "+" : ""),
                  t("角球  ", "Corners  ") + co[0] + " – " + co[1],
                  t("射门  ", "Shots  ") + sh[0] + " – " + sh[1],
                  sh[0] + sh[1] == 0
                      ? null
                      : () -> {
                        s.interval = bucket;
                        s.option = s.cursor;
                        s.cursor = 0;
                        ui.rebuild();
                      });
      row.bucket = i;
      row.visual = MatchVisuals.interval(m, a, row);
    }
  }

  private void basketball(Screen s, Match m, Analysis a) {
    ui.title = t("得分回合", "Scoring plays");
    ui.tip = t("左右切换节次和攻势", "Left / right · Period or run");
    if (s.option == Math.max(4, m.period) + 2) {
      ui.caption = t("单节内连续得分  ·  至少 6 分", "Unanswered runs of 6+ in one period");
      int[] peak = {1};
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
              m.displayScore(last));
          Row row = ui.rows.get(ui.rows.size() - 1);
          row.play = last;
          row.first = first;
          row.visual = MatchVisuals.run(m, row, points, peak);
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
      String who = p.player.isEmpty() ? m.team(p.side).scoreLabel(d.english) : p.player;
      String clock = (p.period <= 4 ? "Q" + p.period : "OT" + (p.period - 4)) + "   " + p.clock;
      info(
          Icon.BASKETBALL,
          clock + "    " + who,
          m.team(p.side).name(d.english)
              + "  ·  "
              + (p.points == 0 ? t("比分调整", "Correction") : "+" + p.points),
          m.displayScore(p));
      Analysis.Play prior = i + 1 < a.plays.size() ? a.plays.get(i + 1) : null;
      MatchVisuals.score(ui, m, p, prior, clock, false);
    }
  }

  boolean change(Screen s, int dx) {
    if (s.interval >= 0) return false;
    if (s.view == NBA || s.view == FOOT || s.view == UNITS) {
      int size = s.view == NBA ? Math.max(4, s.game.period) + 3 : 2;
      s.option = (s.option + dx + size) % size;
      s.cursor = 0;
      ui.rebuild();
      return true;
    }
    if (s.view == TEAM) {
      int year = s.year;
      if (!s.league.basketball()) {
        List<Integer> seasons = SeasonIndex.years(s.league, Calendar.getInstance());
        if (seasons.isEmpty()) return true;
        if (year == 0 && s.data != null && !s.data.games.isEmpty())
          year = s.data.games.get(0).context.year;
        int index = year == 0 ? 0 : seasons.indexOf(year);
        if (index < 0 || index - dx < 0 || index - dx >= seasons.size()) return true;
        year = seasons.get(index - dx);
      } else {
        if (year == 0) {
          int[] years = DirectoryEngine.seasons(s.league, Calendar.getInstance());
          if (years.length == 0) return false;
          year = years[0];
        }
        year = Math.max(1900, Math.min(Calendar.getInstance().get(Calendar.YEAR) + 1, year + dx));
      }
      ui.screen = s.parent;
      ui.team(s.subject, year);
      return true;
    }
    return false;
  }

  static int severity(String value) {
    switch (value) {
      case "Out":
      case "Suspended":
        return 0;
      case "Questionable":
      case "Doubtful":
      case "Day-To-Day":
        return 1;
      default:
        return 2;
    }
  }
}
