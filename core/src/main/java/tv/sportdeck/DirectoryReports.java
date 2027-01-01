package tv.sportdeck;

import static tv.sportdeck.Studio.*;

import java.util.*;

/** Search results, calendars and player reports in Game Center. */
final class DirectoryReports {
  private final Studio ui;
  private final ArchiveSearch archive;
  private final Deck d;

  DirectoryReports(Studio ui) {
    this.ui = ui;
    archive = new ArchiveSearch(ui);
    d = ui.d;
  }

  void restore(Row prior) {
    ui.screen.cursor = 0;
    for (int i = 0; i < ui.rows.size(); i++) {
      Row r = ui.rows.get(i);
      if (prior.game != null && r.game != null && prior.game.key.equals(r.game.key)
          || prior.subject != null
              && r.subject != null
              && prior.subject.key.equals(r.subject.key)
              && (prior.subject.team != null
                  || prior.subject.player != null
                  || prior.name.equals(r.name))
          || prior.subject == null && prior.game == null && prior.name.equals(r.name)) {
        ui.screen.cursor = i;
        return;
      }
    }
  }

  void results(String text) {
    ui.wantsKeyboard = false;
    text = text.trim();
    if (text.isEmpty()) return;
    if (text.length() > 64) text = text.substring(0, 64);
    String q =
        !ArchiveSearch.season(text) && text.matches("[0-9]{4}[-/.][0-9]{2}([-/.][0-9]{2})?")
            ? text.replaceAll("[^0-9]", "")
            : text;
    boolean date = q.matches("(19|20)[0-9]{2}([0-9]{2}){1,2}");
    if (date && Dates.pretty(q, d.english).isEmpty()) {
      d.message(ui.t("日期无效", "Invalid date"), System.currentTimeMillis());
      return;
    }
    if (ui.screen != null && ui.screen.view == View.SEARCH) {
      ui.screen = ui.screen.parent;
      ui.rebuild();
    }
    if (date) {
      League league =
          ui.screen != null
              ? null
              : d.page == Deck.Page.RANKINGS
                  ? d.browse.league
                  : d.page == Deck.Page.SCHEDULE && d.filter > 0 ? d.timeline.league() : null;
      d.timeline.jump(league, q, System.currentTimeMillis());
      return;
    } else {
      if (ArchiveSearch.year(q) > 0) ui.open(View.SEARCH);
      else ui.read(View.SEARCH, f -> f.explorer().search(SearchChoices.phrase(q)));
      ui.screen.text = q;
    }
    ui.rebuild();
  }

  void search(Screen s) {
    ui.title = ui.t("搜索", "Search");
    Arrays.fill(ui.personal.searchCounts, 0);
    ui.caption = s.text;
    ui.action(
        s.waiting() ? Icon.LOADING : Icon.SEARCH,
        ui.t("编辑原词", "Edit search") + "   ·   " + s.text,
        s.error
            ? ui.t("当前可查本机内容", "Offline · device results")
            : s.query == null
                ? ui.t("本地历史索引", "Archive index")
                : s.data == null
                    ? ui.t("正在补充网络结果", "Searching online")
                    : ui.t("网络检索完成", "Online results included"),
        () -> ui.wantsKeyboard = true);
    String term = SearchChoices.phrase(s.text);
    String q = Subject.fold(term);
    if (q.isEmpty()) return;
    boolean edition = ArchiveSearch.year(s.text) > 0;
    Set<String> shown = new HashSet<>();
    if (!edition) localSubjects(q, shown);
    SearchChoices.historic(ui, term);
    if (s.data != null) for (Subject item : s.data.people) if (shown.add(item.key)) ui.entity(item);
    Set<String> matches = new HashSet<>();
    if (!edition)
      for (List<Match> group :
          Arrays.asList(
              d.boards.games(),
              d.page == Deck.Page.SCHEDULE ? d.list() : Collections.<Match>emptyList()))
        for (Match m : group)
          if (!matches.contains(m.key)
              && Subject.fold(ui.pair(m) + " " + m.home.en + " " + m.away.en).contains(q)
              && matches.add(m.key)) ui.game(m);
    archive.find(s, matches);
    SearchChoices.arrange(ui, s);
    if ((s.data != null || s.query == null) && ui.rows.size() == 1)
      ui.info(
          Icon.INFO,
          ui.t("未找到匹配项", "No results"),
          ui.t("试试球队、球员英文名或比赛日期", "Try a player name, club or date"),
          "");
  }

  private void localSubjects(String q, Set<String> shown) {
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
    if (d.browse.ranking != null) {
      Rankings r = d.browse.ranking;
      for (Rankings.Page page : r.pages)
        for (Rankings.Row row : page.rows) {
          put(pool, new Subject(r.league, row.team, null));
          if (row.athlete != null) put(pool, new Subject(r.league, row.team, row.athlete));
        }
    }
    archive.addSubjects(pool);
    for (Subject item : pool.values())
      if (ArchiveSearch.matches(item, q)) {
        ui.entity(item);
        shown.add(item.key);
      }
  }

  private static void put(Map<String, Subject> items, Subject s) {
    if (s.valid() && !items.containsKey(s.key)) items.put(s.key, s);
  }

  void subject(Screen s) {
    Subject item = s.subject;
    ui.title = item.name(d.english);
    ui.caption = item.meta(d.english);
    boolean follows = d.library.has(item);
    if (d.desk.atOrigin())
      ui.action(
          Icon.RETURN,
          ui.t("回到原比赛", "Back to original game"),
          "",
          () -> d.desk.origin(System.currentTimeMillis()));
    Directory.Entry shown = d.directory.current;
    if (shown != null
        && (shown.careerYear > 0 || shown.squadEdition > 0)
        && new Subject(shown.league, shown.team, shown.athlete).key.equals(item.key)) {
      s.year = shown.squadEdition;
      ProfilePeriod.actions(d, shown, item);
      return;
    }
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
      if (same && item.player != null)
        ui.action(
            Icon.PEOPLE,
            d.data.comparison.action(current.league, current.athlete),
            d.data.comparison.detail(current.league, current.athlete),
            () -> d.data.comparison.fromProfile(current));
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
      } else if (!item.team.former) {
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
      if (BracketSeason.supports(item.league))
        ui.action(
            Icon.BRACKET,
            ui.t("淘汰赛对阵", "Knockout bracket"),
            item.league.label(d.english),
            () -> ui.competitions.bracket(item.league, null));
      ui.action(
          Icon.CALENDAR,
          ui.t("按月查看比赛", "Browse by month"),
          ui.t("在比赛页按月切换", "Change months in Games"),
          () ->
              d.timeline.jump(
                  item.league,
                  Dates.format(System.currentTimeMillis(), "yyyyMM"),
                  System.currentTimeMillis()));
    }
    if (item.team == null && ui.rows.size() > 1) Collections.swap(ui.rows, 0, 1);
    if (item.player != null) {
      Match next = d.boards.match(d.library.nextGames.get(item.key));
      if (next != null) ui.game(next);
    }
    for (Match m : d.boards.games())
      if (item.player == null
          && (item.team == null || !item.team.former)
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
    boolean match = s.view == View.APPEARANCE;
    ui.title =
        match ? s.league.label(d.english) : s.subject == null ? "" : s.subject.name(d.english);
    ui.caption =
        match
            ? Dates.pretty(s.text, d.english)
            : s.year == 0 ? ui.t("当前赛季", "Current season") : "" + s.year;
    if (!match) ui.tip = ui.t("左右换赛季", "Left / right · Season");
    if (!match && !s.league.basketball()) {
      int year = s.year;
      if (year == 0 && s.data != null && !s.data.games.isEmpty())
        year = s.data.games.get(0).context.year;
      if (year > 0) {
        ui.caption = RankingSeason.label(s.league, RankingSeason.edition(s.league, year));
      }
      ui.caption = s.league.label(d.english) + "   ·   " + ui.caption;
      if (!s.error && s.data != null && s.data.games.isEmpty())
        ui.info(
            Icon.INFO,
            ui.t("本赛季无球队赛程记录", "No team fixtures on file"),
            ui.t("左右切换其他赛季", "Left or right to change season"),
            "");
    }
    if (s.data == null) return;
    for (Match m : s.data.games) {
      if (!match && BracketView.scoreOnly(m) && !ViewerPlayback.hidden(d, m)) {
        String note =
            BracketView.date(m, d.english, false)
                + m.context.suffix(d.english)
                + "   ·   "
                + BracketView.resultLabel(m, d.english);
        ui.row(Icon.BALL, ui.pair(m), note, m.displayScore(), null).game = m;
      } else ui.game(m);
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
          && s.game.state != Match.State.PRE && !ViewerPlayback.hidden(d, s.game)
          && s.game.league.sport().equals(who.league.sport())) {
        Match.Detail data = d.boards.details(s.game);
        if (data != null)
          for (Match.Side side : data.sides)
            for (Match.Player p : side.players) if (p.id.equals(who.player.id)) actual = p;
      }
      String previous = "";
      for (String option : Milestone.options(nba)) {
        boolean set = option.equals(target);
        Row item = ui.row(
            set ? Icon.CHECK : Icon.TARGET,
            Milestone.label(option, d.english),
            set
                ? ui.t("正在追踪，确定取消", "Tracking · OK to stop")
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
        String category = PlayerVisuals.category(option, d.english);
        int progress = actual == null ? -1 : Milestone.progress(nba, actual, option);
        item.visual = PlayerVisuals.target(option, !previous.equals(category), set, target != null, progress);
        item.aside = PlayerVisuals.targetAside(who, option, progress);
        previous = category;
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
              int v = target == null ? -1 : Milestone.progress(nba, p, target);
              String remaining = "";
              if (v >= 0) {
                int left = Milestone.required(target) - v;
                remaining =
                    left <= 0
                        ? ui.t("已达成", "Reached")
                        : left + ui.t(target.equals("TD") ? " 项待达标" : " 待完成", " to go");
              }
              ui.row(Icon.LIVE, ui.t("本场表现", "This game"), ui.pair(s.game), remaining, null)
                      .metrics =
                  ProfileLabels.box(nba, p);
              for (Analysis.Play play : detail.analysis.plays)
                if (play.athlete.equals(p.id) && play.points > 0) involved.add(play);
            }
      }
    }
    if (s.data != null) {
      if (s.data.nextStart > 0) {
        Match next = d.boards.match(s.data.nextKey);
        ui.row(
                    Icon.CALENDAR,
                    ui.t("下一战", "Next game"),
                    s.data.nextName,
                    Dates.stamp(s.data.nextStart, d.english),
                    next == null ? null : () -> d.visit(next))
                .game =
            next;
      }
      if (s.data.logs.isEmpty()) ui.info(Icon.INFO, ui.t("暂无近况", "No game log"), "ESPN", "");
      for (Explorer.Appearance item : s.data.logs) {
        String id = item.league == null ? "" : item.league.key + ":" + item.id;
        if (d.library.playback.protectedScore(id, item.start)
            || d.library.playback.delayed(d.boards.match(id))) {
          ui.info(
              Icon.SHIELD, Dates.full(item.start, d.english), ui.t("已隐藏赛果", "Result hidden"), "");
          continue;
        }
        String competition =
            item.league == null ? item.competition : item.league.compact(d.english);
        String label =
            Dates.full(item.start, d.english)
                + "   "
                + item.team
                + "  ·  "
                + (d.english ? item.en : item.zh);
        Row r =
            ui.row(
                Icon.HISTORY,
                label,
                competition,
                item.result,
                item.league == null ? null : () -> locate(item.league, item.id, item.start));
        r.metrics = item.metrics;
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
        View.APPEARANCE,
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
