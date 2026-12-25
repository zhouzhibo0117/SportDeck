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
    AVAILABILITY,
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
    Match game, source;
    boolean fromTab;
    Subject subject;
    League league;
    int cursor, option, year;
    int matches = -1, interval = -1;
    Match.State opening;
    String text = "";
    Explorer.Data data;
    BracketView bracket;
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
    LiveMoments.Notice notice;
    Rotation.Unit unit;
    Analysis.Attempt attempt;
    Analysis.Record[] reports;
    String section = "";
    Analysis.Play play, first;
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
  Screen screen, renderedScreen;
  final PersonalTools personal;
  boolean wantsKeyboard;
  String title = "", caption = "", tip = "";

  Studio(Deck d) {
    this.d = d;
    personal = new PersonalTools(this);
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
    return m.teamAt(0).name(d.english) + "   ·   " + m.teamAt(1).name(d.english);
  }

  String focus() {
    if (screen.bracket != null) return screen.bracket.focus();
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
    screen = renderedScreen = null;
    rows.clear();
    replay.playing = false;
    wantsKeyboard = false;
  }

  void back() {
    personal.readVisible();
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
    screen.opening = game.state;
    screen.league = game.league;
    rebuild();
  }

  void game(Match m) {
    Row r =
        row(
            m.nba() ? Icon.BASKETBALL : Icon.BALL,
            pair(m),
            Dates.stamp(m.start, d.english)
                + "   ·   "
                + m.league.label(d.english)
                + "   ·   "
                + m.status(d.english),
            m.scored() ? m.displayScore() : t("赛前", "Upcoming"),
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
    if (screen.bracket != null && screen.bracket.input(key)) return;
    if (key == BACK && screen.interval >= 0) {
      screen.interval = -1;
      screen.cursor = screen.option;
      screen.option = 0;
      rebuild();
      return;
    }
    if (key == BACK || key == MENU) {
      back();
      return;
    }
    if (atRoot() && tools.moveOnHome(key, now)) return;
    if (replaying()) {
      if (key == LEFT || key == RIGHT) replay.step(key == LEFT ? -1 : 1);
      if (key == OK || key == PAUSE) replay.play(now);
      if (key == UP) replay.reset();
      if (key == DOWN && replay.canRank()) replay.showPoints = !replay.showPoints;
      return;
    }
    int dx = key == RIGHT ? 1 : key == LEFT ? -1 : 0;
    if (dx != 0 && screen.view == View.FIND && screen.cursor == 0 && !personal.shelf.isEmpty()) {
      screen.option = Deck.wrap(screen.option + dx, personal.shelf.size());
      rebuild();
      return;
    }
    if (dx != 0 && screen.view == View.FOLLOW && d.library.following.size() > 6) {
      screen.option = Deck.wrap(screen.option + dx, 4);
      screen.cursor = 1;
      rebuild();
      return;
    }
    if (dx != 0 && reports.change(screen, dx)) return;
    int delta =
        key == DOWN
            ? 1
            : key == UP ? -1 : key == NEXT || dx == 1 ? 7 : key == PREV || dx == -1 ? -7 : 0;
    if (delta != 0) {
      personal.readVisible();
      screen.cursor = Math.max(0, Math.min(rows.size() - 1, screen.cursor + delta));
      if (screen.view == View.FOOT && screen.option == 1 && screen.interval < 0) rebuild();
      return;
    }
    if (key == STAR && screen.view == View.PERSON && screen.subject != null) {
      toggle(screen.subject);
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
    Row prior = renderedScreen == screen ? selected() : null;
    renderedScreen = screen;
    rows.clear();
    s.matches = -1;
    tip = "";
    caption = "SportDeck";
    if (s.view == View.ROOT) {
      s.game = d.tabs.centerMatch(s);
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
        personal.find();
        break;
      case TONIGHT:
        personal.tonight();
        break;
      case SEARCH:
        directory.search(s);
        break;
      case LEAGUES:
        title = t("选择赛事", "Competitions");
        caption =
            s.text.isEmpty() ? t("全部赛事", "All competitions") : Dates.pretty(s.text, d.english);
        for (League l : League.ALL) {
          if (s.text.isEmpty()) entity(new Subject(l, null, null));
          else
            action(
                Icon.CALENDAR,
                l.label(d.english),
                Dates.pretty(s.text, d.english),
                () -> month(l, s.text));
        }
        break;
      case FOLLOW:
        personal.follows(s);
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
        personal.updates(s);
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
        if (s.bracket == null) s.bracket = new BracketView(this, s);
        s.bracket.build();
        break;
      default:
        reports.populate(s);
    }
    if (s.query != null && s.error)
      action(
          Icon.SYNC,
          t("更新失败 · 确定重试", "Update failed · OK to retry"),
          s.data == null ? "" : t("保留上次结果", "Showing previous results"),
          () -> {
            s.error = false;
            s.due = 0;
            rebuild();
          });
    else if (s.query != null && s.data == null) info(Icon.SYNC, t("正在读取", "Loading"), "ESPN", "");
    if (rows.isEmpty() && !replaying())
      info(Icon.INFO, t("暂无记录", "No records"), t("返回选择其他内容", "Go back to choose another view"), "");
    if (prior != null && s.view == View.SEARCH) {
      s.cursor = 0;
      for (int i = 0; i < rows.size(); i++) {
        Row r = rows.get(i);
        if (prior.game != null && r.game != null && prior.game.key.equals(r.game.key)
            || prior.subject != null && r.subject != null && prior.subject.key.equals(r.subject.key)
            || prior.subject == null && prior.game == null && prior.name.equals(r.name)) {
          s.cursor = i;
          break;
        }
      }
    }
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
                : t("得分记录不完整", "Incomplete scoring record"),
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

  String coverage() {
    int ready = 0;
    for (League l : League.ALL) if (!d.boards.failed(l) && !d.boards.pending(l)) ready++;
    return ready
        + " / "
        + League.ALL.size()
        + "    "
        + (d.boards.pending()
            ? t("正在更新", "Updating")
            : ready < League.ALL.size()
                ? t("部分赛事不可用", "Partial coverage")
                : t("该时段暂无比赛", "No games in this window"));
  }
}
