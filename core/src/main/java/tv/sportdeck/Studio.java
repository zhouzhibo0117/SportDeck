package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.io.*;
import java.util.*;

/** TV navigation for on-demand tools. All writes and row actions run on the UI thread. */
final class Studio {
  interface Load {
    Explorer.Data load(Feed feed) throws IOException;
  }

  enum View {
    ROOT,
    FIND,
    TONIGHT,
    PERSON,
    FOLLOW,
    LEAGUES,
    SEARCH,
    TEAM,
    MONTH,
    RECENT,
    TARGET,
    WALL,
    SLOT,
    UPDATES,
    MATCH,
    PREVIEW,
    STARTERS,
    FOOT,
    NBA,
    UNITS,
    BRACKET,
    RACE,
    REPLAY,
    PLAY
  }

  static final class Screen {
    final View view;
    Screen parent;
    Match game;
    Subject subject;
    League league;
    int cursor, option, year;
    String text = "";
    Explorer.Data data;
    Load query;
    long due, refresh;
    boolean error;

    Screen(View view) {
      this.view = view;
    }
  }

  static final class Row {
    final Icon icon;
    final String name, note, value;
    final Runnable select;
    Match game;
    Subject subject;
    int bucket = -1;

    Row(Icon icon, String name, String note, String value, Runnable select) {
      this.icon = icon;
      this.name = name;
      this.note = note;
      this.value = value;
      this.select = select;
    }
  }

  final Deck d;
  final ParallelDay replay = new ParallelDay();
  final List<Row> rows = new ArrayList<>();
  final MatchReports reports;
  Screen screen;
  boolean wantsKeyboard;
  String title = "", caption = "", tip = "";

  Studio(Deck d) {
    this.d = d;
    reports = new MatchReports(this);
  }

  String t(String cn, String en) {
    return d.tr(cn, en);
  }

  boolean replaying() {
    return screen != null && screen.view == View.PLAY;
  }

  Row row(Icon icon, String name, String note, String value, Runnable run) {
    Row item = new Row(icon, name, note, value, run);
    rows.add(item);
    return item;
  }

  Row action(Icon icon, String name, String note, Runnable run) {
    return row(icon, name, note, "", run);
  }

  void info(Icon icon, String name, String note, String value) {
    row(icon, name, note, value, null);
  }

  String on(boolean state) {
    return state ? t("开启", "On") : t("关闭", "Off");
  }

  String pair(Match m) {
    return m.home.name(d.english) + "   ·   " + m.away.name(d.english);
  }

  String focus() {
    Row r = selected();
    return title + "  " + (r == null ? caption : r.name + "  " + r.value);
  }

  Row selected() {
    return screen == null || screen.cursor >= rows.size() ? null : rows.get(screen.cursor);
  }

  void open(View view) {
    Screen s = new Screen(view);
    s.parent = screen;
    s.game = screen != null ? screen.game : d.current();
    s.league =
        s.game != null
            ? s.game.league
            : d.page == Deck.Page.RANKINGS || d.page == Deck.Page.HISTORY
                ? d.browse.league
                : League.PREMIER;
    if (screen != null) s.subject = screen.subject;
    screen = s;
    rebuild();
  }

  static final int TOOLS = 6, COLUMNS = 3;

  boolean atRoot() {
    return screen != null && screen.view == View.ROOT;
  }

  void root() {
    if (d.directory.current != null) {
      Directory.Entry e = d.directory.current;
      person(new Subject(e.league, e.team, e.athlete));
      return;
    }
    if (d.page == Deck.Page.DETAIL) {
      match(d.current());
      return;
    }
    open(View.ROOT);
  }

  void close() {
    screen = null;
    rows.clear();
    replay.playing = false;
    wantsKeyboard = false;
  }

  void back() {
    if (replaying()) replay.playing = false;
    screen = screen.parent;
    if (screen == null) {
      close();
      d.rotatedAt = System.currentTimeMillis();
    } else rebuild();
  }

  void toggle(Subject s) {
    if (!s.valid()) return;
    if (!d.library.has(s) && d.library.following.size() >= 128) {
      d.message(t("关注列表已满", "Following list full"), System.currentTimeMillis());
      return;
    }
    d.library.toggle(s);
    d.changed = true;
    rebuild();
  }

  void person(Subject s) {
    d.library.remember(s);
    d.changed = true;
    open(View.PERSON);
    screen.subject = s;
    screen.league = s.league;
    rebuild();
  }

  void match(Match game) {
    if (game == null) return;
    open(View.MATCH);
    screen.game = game;
    screen.league = game.league;
    rebuild();
  }

  void game(Match m) {
    Row r =
        row(
            m.nba() ? Icon.BASKETBALL : Icon.BALL,
            pair(m),
            Dates.format(m.start, "yyyy/MM/dd  HH:mm")
                + "   ·   "
                + m.league.label(d.english)
                + "   ·   "
                + m.status(d.english),
            m.scored() ? m.score() : t("赛前", "Upcoming"),
            () -> d.visit(m));
    r.game = m;
  }

  void entity(Subject s) {
    Row r =
        action(
            s.player != null
                ? Icon.JERSEY
                : s.team != null
                    ? Icon.SHIELD
                    : Trophy.find(s.league.key) == null ? Icon.BALL : Icon.CUP,
            s.name(d.english),
            s.meta(d.english),
            () -> person(s));
    r.subject = s;
  }

  void read(View v, Load query) {
    open(v);
    screen.query = query;
    rebuild();
  }

  void results(String text) {
    wantsKeyboard = false;
    text = text.trim();
    if (text.isEmpty()) return;
    if (text.length() > 64) text = text.substring(0, 64);
    String q = text;
    if (screen != null && screen.view == View.SEARCH) {
      screen = screen.parent;
      rebuild();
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
          d.message(t("日期无效", "Invalid date"), System.currentTimeMillis());
          return;
        }
      }
      open(View.LEAGUES);
      screen.text = q;
    } else {
      read(View.SEARCH, f -> f.explorer().search(q));
      screen.text = q;
    }
    rebuild();
  }

  void input(Deck.Key key, long now) {
    if (key == BACK || key == MENU) {
      back();
      return;
    }
    if (atRoot() && moveOnHome(key)) return;
    if (replaying()) {
      if (key == LEFT || key == RIGHT) replay.step(key == LEFT ? -1 : 1);
      if (key == OK || key == PAUSE) replay.play(now);
      if (key == UP) replay.reset();
      if (key == DOWN && replay.canRank()) replay.showPoints = !replay.showPoints;
      return;
    }
    int dx = key == RIGHT ? 1 : key == LEFT ? -1 : 0;
    if (dx != 0 && reports.change(screen, dx)) return;
    int delta =
        key == DOWN
            ? 1
            : key == UP ? -1 : key == NEXT || dx == 1 ? 7 : key == PREV || dx == -1 ? -7 : 0;
    if (delta != 0) {
      screen.cursor = Math.max(0, Math.min(rows.size() - 1, screen.cursor + delta));
      return;
    }
    Row r = selected();
    if (key == STAR && r != null && r.subject != null) {
      toggle(r.subject);
      return;
    }
    if (key == OK && r != null && r.select != null) r.select.run();
  }

  private boolean moveOnHome(Deck.Key key) {
    int i = screen.cursor;
    if (key == UP) {
      if (i == TOOLS || i < COLUMNS && screen.game == null) {
        d.nav = Deck.SECTIONS.indexOf(Deck.Page.STUDIO);
        d.navigation = true;
      } else if (i < COLUMNS) {
        screen.option = i;
        screen.cursor = TOOLS;
      } else screen.cursor = i - COLUMNS;
    } else if (key == DOWN) {
      if (i == TOOLS) screen.cursor = screen.option;
      else if (i < COLUMNS) screen.cursor = i + COLUMNS;
    } else if (key == LEFT || key == RIGHT) {
      int step = key == RIGHT ? 1 : -1;
      if (i < TOOLS && i % COLUMNS + step >= 0 && i % COLUMNS + step < COLUMNS)
        screen.cursor += step;
    } else if (key == NEXT || key == PREV) {
      screen.cursor = key == NEXT ? TOOLS - 1 : 0;
    } else return false;
    return true;
  }

  void rebuild() {
    Screen s = screen;
    if (s == null) return;
    Row prior = selected();
    rows.clear();
    tip = "";
    caption = "SportDeck";
    if (s.view == View.ROOT) {
      s.game = d.current();
      if (s.game != null) s.league = s.game.league;
      if (s.game == null && s.cursor == TOOLS) s.cursor = s.option;
    } else if (s.game != null) {
      Match live = d.boards.match(s.game.key);
      if (live != null && s.game.state != Match.State.FINAL) s.game = live;
    }
    switch (s.view) {
      case ROOT:
        home();
        break;
      case FIND:
        title = t("查找", "Search");
        caption = t("最近浏览", "Recently viewed");
        action(
            Icon.SEARCH,
            t("输入名称或比赛日期", "Find a name or date"),
            t("球员英文名、球队、赛事或日期 20261218", "Player, team, competition, YYYYMM or YYYYMMDD"),
            () -> wantsKeyboard = true);
        action(
            Icon.CALENDAR,
            t("今晚至明早", "Tonight"),
            t("已加载赛程 · 当地时间 18:00 至次日 12:00", "Loaded schedule · 6 pm to noon, local time"),
            () -> open(View.TONIGHT));
        action(
            Icon.CUP,
            t("所有赛事", "All competitions"),
            t("选择赛事查看赛程、对阵或关注", "Browse, follow or open a bracket"),
            () -> open(View.LEAGUES));
        List<Subject> recent = new ArrayList<>(d.library.recent.values());
        Collections.reverse(recent);
        for (Subject h : recent) entity(h);
        break;
      case TONIGHT:
        title = t("今晚至明早", "Tonight");
        long[] range = evening(System.currentTimeMillis());
        caption =
            Dates.format(range[0], "MM/dd HH:mm")
                + "   –   "
                + Dates.format(range[1], "MM/dd HH:mm");
        List<Match> slate = new ArrayList<>(d.boards.games());
        Collections.sort(slate, (a, b) -> Long.compare(a.start, b.start));
        for (Match m : slate) if (m.start >= range[0] && m.start < range[1]) game(m);
        break;
      case SEARCH:
        search(s);
        break;
      case LEAGUES:
        title = t("选择赛事", "Competitions");
        caption = s.text.isEmpty() ? t("全部赛事", "All competitions") : s.text;
        for (League l : League.ALL) {
          if (s.text.isEmpty()) entity(new Subject(l, null, null));
          else action(Icon.CALENDAR, l.label(d.english), s.text, () -> month(l, s.text));
        }
        break;
      case FOLLOW:
        title = t("长期关注", "Following");
        caption = t("球队、球员与赛事", "Teams, players and competitions");
        action(
            Icon.SEARCH,
            t("添加关注", "Find more"),
            t("搜索或浏览赛事", "Search or browse competitions"),
            () -> open(View.FIND));
        for (Subject h : d.library.following.values()) entity(h);
        break;
      case PERSON:
        if (s.subject != null) subject(s);
        break;
      case MONTH:
      case TEAM:
        calendar(s);
        break;
      case RECENT:
      case TARGET:
        if (s.subject != null) player(s);
        break;
      case WALL:
      case SLOT:
        wall(s);
        break;
      case UPDATES:
        title = t("赛场动态", "Updates");
        caption = t("仅前台更新", "While the app is open");
        row(
            Icon.PULSE,
            t("关注场次提醒", "Alerts for followed games"),
            t("关注、固定的比赛可弹出提示", "Pop-ups for followed or pinned games"),
            on(d.library.alerts),
            () -> {
              d.library.alerts = !d.library.alerts;
              d.changed = true;
              rebuild();
            });
        for (LiveMoments.Notice n : d.moments.entries) {
          Match m = n.game;
          row(
                      Icon.LIVE,
                      n.title(d.english) + "   ·   " + pair(m),
                      Dates.format(n.at, "HH:mm:ss") + "    " + m.status(d.english),
                      m.score(),
                      () -> d.visit(m))
                  .game =
              m;
        }
        break;
      case REPLAY:
        replay(s);
        break;
      case PLAY:
        title = t("平行比赛日", "Parallel matchday");
        break;
      default:
        reports.populate(s);
    }
    if (s.query != null && s.error)
      action(
          Icon.SYNC,
          t("未能更新，确认重试", "Update failed · OK to retry"),
          s.data == null ? "" : t("保留上次结果", "Showing previous results"),
          () -> {
            s.error = false;
            s.due = 0;
            rebuild();
          });
    else if (s.query != null && s.data == null) info(Icon.SYNC, t("正在读取", "Loading"), "ESPN", "");
    if (rows.isEmpty() && !replaying())
      info(
          Icon.INFO,
          t("暂无可用记录", "No records available"),
          t("返回选择其他内容", "Go back to choose another view"),
          "");
    if (prior != null && s.view == View.UPDATES && prior.game != null) {
      for (int i = 0; i < rows.size(); i++) {
        Row r = rows.get(i);
        if (prior.game == r.game && prior.name.equals(r.name) && prior.note.equals(r.note)) {
          s.cursor = i;
          break;
        }
      }
    }
    s.cursor = Math.max(0, Math.min(s.cursor, rows.size() - 1));
  }

  static long[] evening(long now) {
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis(now);
    if (c.get(Calendar.HOUR_OF_DAY) < 12) c.add(Calendar.DATE, -1);
    c.set(Calendar.HOUR_OF_DAY, 18);
    c.set(Calendar.MINUTE, 0);
    c.set(Calendar.SECOND, 0);
    c.set(Calendar.MILLISECOND, 0);
    long start = c.getTimeInMillis();
    c.add(Calendar.DATE, 1);
    c.set(Calendar.HOUR_OF_DAY, 12);
    return new long[] {start, c.getTimeInMillis()};
  }

  private void home() {
    title = t("观赛中心", "Game Center");
    caption = t("我的赛场", "My games");
    action(
        Icon.SEARCH,
        t("搜索", "Search"),
        t("球队、球员、赛事和历史比赛", "Teams, players, leagues and results"),
        () -> open(View.FIND));
    row(
        Icon.STAR,
        t("管理关注", "Following"),
        t("跨赛事跟队，追踪喜欢的球员", "Manage teams and players"),
        "" + d.library.following.size(),
        () -> open(View.FOLLOW));
    action(
        Icon.GRID,
        t("编辑同屏", "Customize multiview"),
        t("固定场次，选择双场、主副屏或六格", "Pin games and choose a layout"),
        () -> open(View.WALL));
    row(
        Icon.PULSE,
        t("赛场动态", "Game alerts"),
        t("反超、决胜时刻、红牌与比分变化", "Scores, lead changes and red cards"),
        "" + d.moments.entries.size(),
        () -> open(View.UPDATES));
    row(
        Icon.DIRECTOR,
        t("智能导播", "Smart rotation"),
        t("自动导播模式下优先直播，决胜时停留", "Stay with close finishes"),
        on(d.library.smart),
        () -> {
          d.library.smart = !d.library.smart;
          d.changed = true;
          rebuild();
        });
    action(
        Icon.HISTORY,
        t("平行比赛日", "Parallel matchday"),
        t("按比赛分钟同步回看 2–4 场", "Replay 2–4 games in sync"),
        () -> open(View.REPLAY));
    if (screen.game != null) {
      Match m = screen.game;
      action(Icon.INSIGHTS, t("比赛分析", "Match center"), pair(m), () -> match(m));
    }
  }

  void replay(Screen s) {
    title = t("平行比赛日", "Parallel matchday");
    caption = t("按比赛分钟对齐", "Aligned by elapsed game time");
    action(
        Icon.PLAY,
        t("同步开始", "Start together"),
        t("从历史比赛详情的观赛中心添加场次", "Add games from the Game Center in a past match"),
        () -> {
          if (replay.games.size() < 2) {
            d.message(
                t("请至少添加两场已完赛比赛", "Add at least two finished games"), System.currentTimeMillis());
            return;
          }
          replay.reset();
          open(View.PLAY);
        });
    for (ParallelDay.Track tr : replay.games)
      action(
          Icon.DELETE,
          pair(tr.game),
          t("确认移除", "OK to remove"),
          () -> {
            replay.toggle(tr.game, null);
            rebuild();
          });
    if (s.game != null && s.game.state == Match.State.FINAL && replay.index(s.game.key) < 0)
      action(Icon.HISTORY, t("添加当前比赛", "Add this game"), pair(s.game), () -> addReplay(s.game));
  }

  void addReplay(Match m) {
    boolean removed = replay.index(m.key) >= 0;
    boolean success = replay.toggle(m, d.boards.details(m));
    d.message(
        success
            ? (removed ? t("已移除", "Removed") : t("已加入平行比赛日", "Added to parallel matchday"))
            : replay.games.size() == 4
                ? t("最多四场", "Four-game limit")
                : t("需要与完场比分一致的事件记录", "A verified scoring timeline is required"),
        System.currentTimeMillis());
    rebuild();
  }

  private void search(Screen s) {
    title = t("搜索", "Search");
    caption = s.text;
    action(Icon.SEARCH, t("重新搜索", "New search"), s.text, () -> wantsKeyboard = true);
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
        entity(item);
        shown.add(item.key);
      }
    if (s.data != null) for (Subject item : s.data.people) if (shown.add(item.key)) entity(item);
    Set<String> matches = new HashSet<>();
    for (List<Match> group : Arrays.asList(d.boards.games(), d.browse.results))
      for (Match m : group)
        if (matches.add(m.key)
            && Subject.fold(pair(m) + " " + m.home.en + " " + m.away.en).contains(q)) game(m);
    if (s.data != null && rows.size() == 1)
      info(
          Icon.INFO,
          t("未找到匹配项", "No results"),
          t("试试球员英文名、球队简称或比赛日期", "Try a player name, club or date"),
          "");
  }

  private static void put(Map<String, Subject> items, Subject s) {
    if (s.valid() && !items.containsKey(s.key)) items.put(s.key, s);
  }

  private void subject(Screen s) {
    Subject item = s.subject;
    title = item.name(d.english);
    caption = item.meta(d.english);
    boolean follows = d.library.has(item);
    row(
                follows ? Icon.STARRED : Icon.STAR,
                follows ? t("取消关注", "Unfollow") : t("长期关注", "Follow"),
                item.meta(d.english),
                "",
                () -> toggle(item))
            .subject =
        item;
    if (item.team != null) {
      Directory.Entry current = d.directory.current;
      boolean same =
          current != null
              && new Subject(current.league, current.team, current.athlete).key.equals(item.key);
      if (same && !current.errors.isEmpty())
        action(
            Icon.SYNC,
            t("重新加载档案", "Reload profile"),
            "",
            () -> {
              current.loaded.removeAll(current.errors);
              current.errors.clear();
              back();
            });
      if (!same)
        action(
            item.player == null ? Icon.SHIELD : Icon.JERSEY,
            t("打开档案", "Open profile"),
            t("资料、历年表现与荣誉", "Bio, seasons and honours"),
            () -> d.visit(item));
      if (item.player != null) {
        action(
            Icon.PULSE,
            t("球员专注", "Player focus"),
            t("本场表现、近五场、下一战", "This game, recent form and next game"),
            () -> read(View.RECENT, f -> f.explorer().recent(item)));
        action(
            Icon.TARGET,
            t("本场里程碑", "Game targets"),
            t("选择要追踪的指标", "Choose a target to track"),
            () -> open(View.TARGET));
      } else {
        action(
            Icon.CALENDAR,
            t("球队赛程和赛果", "Team schedule and results"),
            item.league.label(d.english),
            () -> team(item, 0));
        action(
            Icon.PODIUM,
            t("晋级形势", "Standings impact"),
            item.league.label(d.english),
            () -> reports.race(item));
      }
    } else {
      action(
          Icon.CUP,
          t("淘汰赛对阵", "Knockout bracket"),
          item.league.label(d.english),
          () -> reports.bracket(item.league, null));
      action(
          Icon.CALENDAR,
          t("按月查看比赛", "Browse by month"),
          t("左右键换月", "Left or right changes month"),
          () -> month(item.league, Dates.format(System.currentTimeMillis(), "yyyyMM")));
    }
    if (item.player != null) {
      Match next = d.boards.match(d.library.nextGames.get(item.key));
      if (next != null) game(next);
    }
    for (Match m : d.boards.games())
      if (item.player == null
          && (item.team == null
              ? item.league == m.league
              : item.league.sport().equals(m.league.sport())
                  && (item.team.id.equals(m.home.id) || item.team.id.equals(m.away.id)))) game(m);
  }

  void month(League l, String date) {
    read(
        View.MONTH,
        f -> date.length() == 8 ? Explorer.day(f, l, date) : f.explorer().month(l, date));
    screen.text = date;
    screen.league = l;
    rebuild();
  }

  void team(Subject item, int year) {
    read(View.TEAM, f -> f.explorer().team(item, year));
    screen.subject = item;
    screen.year = year;
    rebuild();
  }

  private void calendar(Screen s) {
    title =
        s.view == View.MONTH
            ? s.league.label(d.english)
            : s.subject == null ? "" : s.subject.name(d.english);
    caption =
        s.view == View.MONTH ? s.text : s.year == 0 ? t("当前赛季", "Current season") : "" + s.year;
    tip =
        s.view == View.MONTH
            ? t("左右换月", "Left / right · Month")
            : t("左右换赛季", "Left / right · Season");
    if (s.data != null) {
      for (Match m : s.data.games) game(m);
      if (s.view == View.MONTH && s.data.partial && !s.error)
        action(
            Icon.SYNC,
            t("部分比赛未加载", "Some games unavailable"),
            t("按确认键重试", "Press OK to retry"),
            () -> s.due = 0);
    }
  }

  void player(Screen s) {
    Subject who = s.subject;
    title = who.player.en;
    boolean nba = who.league.basketball();
    String target = d.library.goals.get(who.key);
    if (s.view == View.TARGET) {
      caption = t("本场目标", "Game targets");
      for (String option : Milestone.options(nba)) {
        boolean set = option.equals(target);
        row(
            set ? Icon.CHECK : Icon.TARGET,
            Milestone.label(option, d.english),
            set ? t("确认取消追踪", "OK to stop tracking") : t("确认追踪", "OK to track"),
            set ? "✓" : "",
            () -> {
              if (set) d.library.goals.remove(who.key);
              else {
                if (d.library.goals.size() >= 96)
                  d.library.goals.remove(d.library.goals.keySet().iterator().next());
                d.library.goals.put(who.key, option);
              }
              d.changed = true;
              rebuild();
            });
      }
      return;
    }
    caption = t("球员专注", "Player focus");
    action(
        Icon.TARGET,
        target == null ? t("选择本场目标", "Set game target") : Milestone.label(target, d.english),
        t("跟踪单场数据", "Track game stats"),
        () -> open(View.TARGET));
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
                        ? t("已达成", "Reached")
                        : left + t(target.equals("TD") ? " 项待达标" : " 待完成", " to go");
              }
              info(Icon.LIVE, stats, pair(s.game), remaining);
              for (Analysis.Play play : detail.analysis.plays)
                if (play.athlete.equals(p.id) && play.points > 0) involved.add(play);
            }
      }
    }
    if (s.data != null) {
      if (!s.data.next.isEmpty()) {
        Match next = d.boards.match(s.data.nextKey);
        row(
                    Icon.CALENDAR,
                    t("下一战", "Next game"),
                    s.data.nextName,
                    s.data.next,
                    next == null ? null : () -> d.visit(next))
                .game =
            next;
      }
      if (s.data.logs.isEmpty()) info(Icon.INFO, t("暂无近况", "No game log"), "ESPN", "");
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
            row(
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
      info(
          Icon.PULSE,
          (nba ? (play.period > 4 ? "OT" + (play.period - 4) : "Q" + play.period) + "   " : "")
              + play.clock
              + "   "
              + play.label,
          t("参与得分", "Scoring play"),
          play.score());
  }

  private void locate(League league, String id, long at) {
    Match known = d.boards.match(league.key + ":" + id);
    if (known != null) {
      d.visit(known);
      return;
    }
    read(
        View.MONTH,
        f -> {
          Explorer.Data data = new Explorer.Data();
          for (Match m : f.board(league, Dates.eventDate(at, 0)))
            if (m.id.equals(id)) data.games.add(m);
          return data;
        });
    screen.league = league;
    screen.text = Dates.format(at, "yyyyMMdd");
    rebuild();
  }

  private void wall(Screen s) {
    if (s.view == View.SLOT) {
      title = t("选择场次", "Pick a game");
      caption = t("位置 ", "Slot ") + (s.option + 1);
      action(
          Icon.DELETE,
          t("释放位置", "Unpin this slot"),
          t("按赛程自动填充", "Fill automatically"),
          () -> {
            d.library.assign(s.option, "");
            d.changed = true;
            back();
          });
      for (Match m : d.homeGames()) {
        row(
                    Icon.ARENA,
                    pair(m),
                    m.league.label(d.english) + "   " + Dates.format(m.start, "MM/dd HH:mm"),
                    m.score(),
                    () -> {
                      d.library.assign(s.option, m.key);
                      d.changed = true;
                      back();
                    })
                .game =
            m;
      }
      return;
    }
    title = t("编辑同屏", "Multiview");
    caption = t("选中位置更换比赛", "Choose a slot to pin a game");
    String[] layouts = {t("六场", "Six games"), t("双场", "Side by side"), t("一大两小", "One + two")};
    row(
        Icon.GRID,
        t("更换布局", "Switch layout"),
        t("切换布局保留已固定比赛", "Keep pins when changing layouts"),
        layouts[d.library.layout],
        () -> {
          d.library.layout = (d.library.layout + 1) % 3;
          d.changed = true;
          rebuild();
        });
    action(
        Icon.SCREEN,
        t("打开同屏", "Show multiview"),
        t("设为默认首页", "Set as home layout"),
        () -> {
          close();
          d.showWall();
        });
    for (int i = 0; i < d.library.capacity(); i++) {
      final int slot = i;
      Match m = i < d.library.pins.size() ? d.boards.match(d.library.pins.get(i)) : null;
      action(
                  Icon.STAR,
                  (i + 1) + "   " + (m == null ? t("自动填充", "Auto") : pair(m)),
                  m == null ? t("确认固定比赛", "OK to choose a game") : m.league.label(d.english),
                  () -> {
                    open(View.SLOT);
                    screen.option = slot;
                    rebuild();
                  })
              .game =
          m;
    }
  }
}
