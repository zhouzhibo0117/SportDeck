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
  private final MatchReports reports;
  private final DirectoryReports directory;
  private final CenterTools tools;
  final CompetitionReports competitions;
  Screen screen;
  boolean wantsKeyboard;
  String title = "", caption = "", tip = "";

  Studio(Deck d) {
    this.d = d;
    reports = new MatchReports(this);
    directory = new DirectoryReports(this);
    tools = new CenterTools(this);
    competitions = new CompetitionReports(this);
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
    directory.results(text);
  }

  void input(Deck.Key key, long now) {
    if (key == BACK || key == MENU) {
      back();
      return;
    }
    if (atRoot() && tools.moveOnHome(key)) return;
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
        tools.home();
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
        directory.search(s);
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
        if (s.subject != null) directory.subject(s);
        break;
      case MONTH:
      case TEAM:
        directory.calendar(s);
        break;
      case RECENT:
      case TARGET:
        if (s.subject != null) directory.player(s);
        break;
      case WALL:
      case SLOT:
        tools.wall(s);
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
        tools.replay(s);
        break;
      case PLAY:
        title = t("平行比赛日", "Parallel matchday");
        break;
      case RACE:
        competitions.impact(s);
        break;
      case BRACKET:
        competitions.drawBracket(s);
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
}
