package tv.sportdeck;

import static tv.sportdeck.Studio.*;

import java.util.*;

/** Search results, calendars and player reports in Game Center. */
final class DirectoryReports {
  private final Studio ui;
  private final Deck d;

  DirectoryReports(Studio ui) {
    this.ui = ui;
    d = ui.d;
  }

  void results(String text) {
    ui.wantsKeyboard = false;
    text = text.trim();
    if (text.isEmpty()) return;
    if (text.length() > 64) text = text.substring(0, 64);
    String q = text;
    if (ui.screen != null && ui.screen.view == View.SEARCH) {
      ui.screen = ui.screen.parent;
      ui.rebuild();
    }
    if (q.matches("(19|20)[0-9]{2}(0[1-9]|1[012])(0[1-9]|[12][0-9]|3[01])?")) {
      if (q.length() == 8) {
        Calendar date = Calendar.getInstance();
        date.set(
            Integer.parseInt(q.substring(0, 4)),
            Integer.parseInt(q.substring(4, 6)) - 1,
            Integer.parseInt(q.substring(6)),
            12,
            0,
            0);
        if (!Dates.format(date.getTimeInMillis(), "yyyyMMdd").equals(q)) {
          d.message(ui.t("日期无效", "Invalid date"), System.currentTimeMillis());
          return;
        }
      }
      ui.open(View.LEAGUES);
      ui.screen.text = q;
    } else {
      ui.read(View.SEARCH, f -> f.explorer().search(q));
      ui.screen.text = q;
    }
    ui.rebuild();
  }

  void search(Screen s) {
    ui.title = ui.t("搜索", "Search");
    ui.caption = s.text;
    ui.action(Icon.SEARCH, ui.t("编辑原词", "Edit search"), "", () -> ui.wantsKeyboard = true);
    String q = Subject.fold(s.text);
    if (q.isEmpty()) return;
    Map<String, Subject> pool = new LinkedHashMap<>();
    for (League l : League.ALL) put(pool, new Subject(l, null, null));
    for (Subject item : d.library.following.values()) put(pool, item);
    for (Subject item : d.library.recent.values()) put(pool, item);
    for (Match m : d.boards.games()) {
      for (int i = 0; i < 2; i++) {
        put(pool, new Subject(m.league, m.team(i), null));
        Match.Detail detail = d.boards.details(m);
        if (detail != null)
          for (Match.Player p : detail.sides[i].players)
            put(pool, new Subject(m.league, m.team(i), p));
      }
    }
    Set<String> shown = new HashSet<>();
    for (Subject item : pool.values())
      if (Subject.fold(
              item.name(true)
                  + " "
                  + item.name(false)
                  + " "
                  + (item.player == null && item.team != null ? item.team.abbr : ""))
          .contains(q)) {
        ui.entity(item);
        shown.add(item.key);
      }
    int local = ui.rows.size();
    if (s.data != null) for (Subject item : s.data.people) if (shown.add(item.key)) ui.entity(item);
    int remote = ui.rows.size() - local;
    ui.caption =
        s.text
            + "   ·   "
            + ui.t("本机 ", "Device ")
            + (local - 1)
            + (s.data == null ? "" : "   " + ui.t("网络 +", "Online +") + remote);
    Set<String> matches = new HashSet<>();
    for (List<Match> group : Arrays.asList(d.boards.games(), d.browse.results))
      for (Match m : group)
        if (matches.add(m.key)
            && Subject.fold(ui.pair(m) + " " + m.home.en + " " + m.away.en).contains(q)) ui.game(m);
    if (s.data != null && ui.rows.size() == 1)
      ui.info(
          Icon.INFO,
          ui.t("未找到匹配项", "No results"),
          ui.t("试试球员英文名、球队简称或比赛日期", "Try a player name, club or date"),
          "");
  }

  private static void put(Map<String, Subject> items, Subject s) {
    if (s.valid() && !items.containsKey(s.key)) items.put(s.key, s);
  }

  void subject(Screen s) {
    Subject item = s.subject;
    ui.title = item.name(d.english);
    ui.caption = item.meta(d.english);
    boolean follows = d.library.has(item);
    if (item.player != null
        && d.directory.current != null
        && d.directory.current.athlete == item.player
        && d.directory.photoFailed) {
      ui.action(
          Icon.PHOTO,
          ui.t("重新加载头像", "Retry portrait"),
          item.name(d.english),
          () -> {
            d.directory.retryPhoto = true;
            ui.back();
          });
    }
    if (item.team != null) {
      Directory.Entry current = d.directory.current;
      boolean same =
          current != null
              && new Subject(current.league, current.team, current.athlete).key.equals(item.key);
      if (same && !current.errors.isEmpty())
        ui.action(
            Icon.SYNC,
            ui.t("重新加载档案", "Reload profile"),
            "",
            () -> {
              current.loaded.removeAll(current.errors);
              current.errors.clear();
              ui.back();
            });
      if (!same)
        ui.action(
            item.player == null ? Icon.SHIELD : Icon.JERSEY,
            ui.t("打开档案", "Open profile"),
            ui.t("资料、历年表现与荣誉", "Bio, seasons and honours"),
            () -> d.visit(item));
      if (item.player != null) {
        ui.action(
            Icon.PULSE,
            ui.t("球员专注", "Player focus"),
            ui.t("本场表现、近五场、下一战", "This game, recent form and next game"),
            () -> ui.read(View.RECENT, f -> f.explorer().recent(item)));
        ui.action(
            Icon.TARGET,
            ui.t("本场里程碑", "Game targets"),
            ui.t("选择要追踪的指标", "Choose a target to track"),
            () -> ui.open(View.TARGET));
      } else {
        ui.action(
            Icon.CALENDAR,
            ui.t("球队赛程和赛果", "Team schedule and results"),
            item.league.label(d.english),
            () -> ui.team(item, 0));
        ui.action(
            Icon.PODIUM,
            ui.t("晋级形势", "Standings impact"),
            item.league.label(d.english),
            () -> ui.competitions.race(item));
      }
    } else {
      ui.action(
          Icon.CUP,
          ui.t("淘汰赛对阵", "Knockout bracket"),
          item.league.label(d.english),
          () -> ui.competitions.bracket(item.league, null));
      ui.action(
          Icon.CALENDAR,
          ui.t("按月查看比赛", "Browse by month"),
          ui.t("左右键换月", "Left or right changes month"),
          () -> ui.month(item.league, Dates.format(System.currentTimeMillis(), "yyyyMM")));
    }
    if (item.team == null) Collections.swap(ui.rows, 0, 1);
    if (item.player != null) {
      Match next = d.boards.match(d.library.nextGames.get(item.key));
      if (next != null) ui.game(next);
    }
    for (Match m : d.boards.games())
      if (item.player == null
          && (item.team == null
              ? item.league == m.league
              : item.league.sport().equals(m.league.sport())
                  && (item.team.id.equals(m.home.id) || item.team.id.equals(m.away.id))))
        ui.game(m);
    ui.row(
                follows ? Icon.STARRED : Icon.STAR,
                follows ? ui.t("取消关注", "Unfollow") : ui.t("长期关注", "Follow"),
                item.meta(d.english),
                "",
                () -> ui.toggle(item))
            .subject =
        item;
  }

  void calendar(Screen s) {
    ui.title =
        s.view == View.MONTH
            ? s.league.label(d.english)
            : s.subject == null ? "" : s.subject.name(d.english);
    ui.caption =
        s.view == View.MONTH
            ? Dates.pretty(s.text, d.english)
            : s.year == 0 ? ui.t("当前赛季", "Current season") : "" + s.year;
    ui.tip =
        s.view == View.MONTH
            ? ui.t("左右换月", "Left / right · Month")
            : ui.t("左右换赛季", "Left / right · Season");
    if (s.data != null) {
      for (Match m : s.data.games) ui.game(m);
      if (s.view == View.MONTH && s.data.partial && !s.error)
        ui.action(
            Icon.SYNC,
            ui.t("部分比赛未加载", "Some games unavailable"),
            ui.t("按确认键重试", "Press OK to retry"),
            () -> s.due = 0);
    }
  }

  void player(Screen s) {
    Subject who = s.subject;
    ui.title = who.player.en;
    boolean nba = who.league.basketball();
    String target = d.library.goals.get(who.key);
    if (s.view == View.TARGET) {
      ui.caption =
          target == null
              ? ui.t("本场目标", "Game targets")
              : ui.t("当前目标  ", "Tracking  ") + Milestone.label(target, d.english);
      Match.Player actual = null;
      if (s.game != null
          && s.game.state != Match.State.PRE
          && s.game.league.sport().equals(who.league.sport())) {
        Match.Detail data = d.boards.details(s.game);
        if (data != null)
          for (Match.Side side : data.sides)
            for (Match.Player p : side.players) if (p.id.equals(who.player.id)) actual = p;
      }
      for (String option : Milestone.options(nba)) {
        boolean set = option.equals(target);
        ui.row(
            set ? Icon.CHECK : Icon.TARGET,
            Milestone.label(option, d.english),
            set
                ? ui.t("正在追踪", "Tracking")
                : target == null
                    ? ui.t("确认追踪", "OK to track")
                    : ui.t("确认更换目标", "OK to switch target"),
            Milestone.gap(actual, option, nba, d.english),
            () -> {
              if (set) d.library.goals.remove(who.key);
              else {
                if (d.library.goals.size() >= 96)
                  d.library.goals.remove(d.library.goals.keySet().iterator().next());
                d.library.goals.put(who.key, option);
              }
              d.changed = true;
              ui.rebuild();
            });
      }
      return;
    }
    ui.caption = ui.t("球员专注", "Player focus");
    ui.action(
        Icon.TARGET,
        target == null ? ui.t("选择本场目标", "Set game target") : Milestone.label(target, d.english),
        ui.t("跟踪单场数据", "Track game stats"),
        () -> ui.open(View.TARGET));
    List<Analysis.Play> involved = new ArrayList<>();
    if (s.game != null && s.game.league.sport().equals(who.league.sport())) {
      Match.Detail detail = d.boards.details(s.game);
      if (detail != null && s.game.state != Match.State.PRE) {
        for (Match.Side side : detail.sides)
          for (Match.Player p : side.players)
            if (p.id.equals(who.player.id) && p.stats.length >= 3) {
              String stats =
                  nba
                      ? "PTS " + p.stats[0] + "   REB " + p.stats[1] + "   AST " + p.stats[2]
                      : "G " + p.stats[0] + "   A " + p.stats[1] + "   SH " + p.stats[2];
              int v = target == null ? -1 : Milestone.progress(nba, p, target);
              String remaining = "";
              if (v >= 0) {
                int left = Milestone.required(target) - v;
                remaining =
                    left <= 0
                        ? ui.t("已达成", "Reached")
                        : left + ui.t(target.equals("TD") ? " 项待达标" : " 待完成", " to go");
              }
              ui.info(Icon.LIVE, stats, ui.pair(s.game), remaining);
              for (Analysis.Play play : detail.analysis.plays)
                if (play.athlete.equals(p.id) && play.points > 0) involved.add(play);
            }
      }
    }
    if (s.data != null) {
      if (!s.data.next.isEmpty()) {
        Match next = d.boards.match(s.data.nextKey);
        ui.row(
                    Icon.CALENDAR,
                    ui.t("下一战", "Next game"),
                    s.data.nextName,
                    s.data.next,
                    next == null ? null : () -> d.visit(next))
                .game =
            next;
      }
      if (s.data.logs.isEmpty()) ui.info(Icon.INFO, ui.t("暂无近况", "No game log"), "ESPN", "");
      for (Explorer.Appearance item : s.data.logs) {
        String competition =
            item.league == null ? item.competition : item.league.compact(d.english);
        String label =
            Dates.format(item.start, "yyyy/MM/dd")
                + "   "
                + item.team
                + "  ·  "
                + (d.english ? item.en : item.zh);
        Row r =
            ui.row(
                Icon.HISTORY,
                label,
                competition + "    " + item.statistics,
                item.result,
                item.league == null ? null : () -> locate(item.league, item.id, item.start));
        if (item.league != null) r.game = d.boards.match(item.league.key + ":" + item.id);
      }
    }
    Collections.reverse(involved);
    for (Analysis.Play play : involved)
      ui.info(
          Icon.PULSE,
          (nba ? (play.period > 4 ? "OT" + (play.period - 4) : "Q" + play.period) + "   " : "")
              + play.clock
              + "   "
              + play.label,
          ui.t("参与得分", "Scoring play"),
          s.game.displayScore(play));
  }

  private void locate(League league, String id, long at) {
    Match known = d.boards.match(league.key + ":" + id);
    if (known != null) {
      d.visit(known);
      return;
    }
    ui.read(
        View.MONTH,
        f -> {
          Explorer.Data data = new Explorer.Data();
          for (Match m : f.board(league, Dates.eventDate(at, 0)))
            if (m.id.equals(id)) data.games.add(m);
          return data;
        });
    ui.screen.league = league;
    ui.screen.text = Dates.format(at, "yyyyMMdd");
    ui.rebuild();
  }
}
