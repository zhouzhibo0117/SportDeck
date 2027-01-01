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
    EXTRA,
    ROOT,
    FIND,
    TONIGHT,
    PERSON,
    COMPARE,
    TITLE_PATH,
    FOLLOW,
    LEAGUES,
    SEARCH,
    TEAM,
    APPEARANCE,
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
    MatchExtras.Page extra;
    Row anchor;
    Match game, source;
    boolean fromTab;
    Subject subject;
    League league;
    int cursor, option, year, matches = -1, interval = -1;
    Match.State opening;
    String text = "";
    GamePeriod window;
    Explorer.Data data;
    BracketView bracket;
    Load query;
    long due, refresh;
    boolean error;

    Screen(View view) { this.view = view; }

    boolean waiting() { return query != null && data == null && !error; }
  }
  static final class Row {
    final Icon icon;
    final String name, note, value;
    String spokenNote;
    SemanticRow visual;
    SemanticAside aside;
    final Runnable select;
    Match game;
    Subject subject;
    LiveMoments.Notice notice;
    Rotation.Unit unit;
    Analysis.Attempt attempt;
    Analysis.Record[] reports;
    List<ProfileLabels.Metric> metrics;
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
  ParallelDay replay = new ParallelDay(), savedDay;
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

  int pageSize() {
    return screen.view == View.RACE && screen.league != null && !screen.league.basketball() ? 5 : 7;
  }

  void open(View view) {
    Screen s = new Screen(view);
    s.parent = screen;
    s.game = screen != null ? screen.game : d.current();
    s.league =
        s.game != null
            ? s.game.league
            : d.page == Deck.Page.RANKINGS ? d.browse.league : League.PREMIER;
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

  private void restoreDay() {
    replay.playing = false;
    if (savedDay != null) {
      replay = savedDay;
      savedDay = null;
    }
  }

  void close() {
    screen = renderedScreen = null;
    rows.clear();
    restoreDay();
    wantsKeyboard = false;
  }

  void back() {
    personal.readVisible();
    if (replaying()) restoreDay();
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
    d.motion.crests.followed(s, d.library.has(s));
    d.timeline.changedFollows();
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

  Row game(Match source) {
    Match m = ViewerPlayback.visible(d, source);
    Row r =
        row(
            m.nba() ? Icon.BASKETBALL : Icon.BALL,
            pair(m),
            Dates.stamp(m.start, d.english)
                + "   ·   "
                + m.league.label(d.english)
                + "   ·   "
                + m.status(d.english),
            m.original != null ? "–" : m.scored() ? m.displayScore() : t("赛前", "Upcoming"),
            () -> d.visit(m));
    r.game = m;
    return r;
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
            s.meta(d.english)
                + (s.player == null || s.player.position.isEmpty()
                    ? ""
                    : "   ·   " + s.player.position)
                + (s.player == null || s.player.number.isEmpty() ? "" : "   #" + s.player.number),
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
      if (key == LEFT || key == RIGHT) replay.move(d, key == LEFT ? -1 : 1);
      if (key == OK || key == PAUSE) replay.play(now);
      if (key == UP) replay.reset();
      if (key == DOWN && replay.canRank() && !replay.masked(d)) replay.showPoints = !replay.showPoints;
      return;
    }
    int dx = key == RIGHT ? 1 : key == LEFT ? -1 : 0;
    if (dx != 0 && screen.view == View.TONIGHT) {
      screen.window = screen.window.next(dx);
      screen.cursor = 0;
      rebuild();
      return;
    }
    if (dx != 0 && screen.view == View.FIND && screen.cursor == 0 && !personal.shelf.isEmpty()) {
      if (personal.shelf.size() == 1) return;
      screen.option = Deck.wrap(screen.option + dx, personal.shelf.size());
      rebuild();
      return;
    }
    if (dx != 0 && screen.view == View.FOLLOW && screen.cursor == 0) {
      personal.tool = Deck.wrap(personal.tool + dx, 3);
      rebuild();
      return;
    }
    if (dx != 0 && screen.view == View.FOLLOW && d.library.following.size() > 6) {
      screen.option = Deck.wrap(screen.option + dx, 4);
      screen.cursor = 1;
      rebuild();
      return;
    }
    if (dx != 0 && screen.view == View.SEARCH) {
      screen.option = Deck.wrap(screen.option + dx, 5);
      screen.cursor = 0;
      rebuild();
      return;
    }
    if (dx != 0 && screen.extra != null && screen.extra.move(this, screen, dx)) return;
    if (dx != 0 && reports.change(screen, dx)) return;
    int size = pageSize();
    if (dx != 0 && (dx < 0 ? screen.cursor < size : (screen.cursor / size + 1) * size >= rows.size())) return;
    int delta =
        key == DOWN
            ? 1
            : key == UP ? -1 : key == NEXT || dx == 1 ? size : key == PREV || dx == -1 ? -size : 0;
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
    if (key == OK && r != null && r.select != null) {
      if (screen.view == View.SEARCH) screen.anchor = r;
      r.select.run();
    }
  }

  void rebuild() {
    Screen s = screen;
    if (s == null) return;
    Row prior = renderedScreen == screen ? selected() : s.anchor;
    s.anchor = null;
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
      if (s.game.state != Match.State.FINAL) s.game = GameTimeline.latest(d, s.game);
    }
    s.game = ViewerPlayback.visible(d, s.game);
    switch (s.view) {
      case EXTRA:
        s.extra.build(this, s);
        break;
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
        caption = t("全部赛事", "All competitions");
        for (League l : League.ALL) entity(new Subject(l, null, null));
        break;
      case FOLLOW:
        personal.follows(s);
        break;
      case TITLE_PATH:
        Championship.build(this, s);
        break;
      case COMPARE:
        d.data.comparison.build(s);
        break;
      case PERSON:
        if (s.subject != null) directory.subject(s);
        break;
      case APPEARANCE:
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
    else if (s.waiting()) info(Icon.LOADING, t("正在读取", "Loading"), "ESPN", "");
    if (rows.isEmpty() && !replaying())
      info(Icon.INFO, t("暂无记录", "No records"), t("返回选择其他内容", "Go back to choose another view"), "");
    if (s.view == View.SEARCH && s.error && s.query != null && rows.size() > 2) rows.add(1, rows.remove(rows.size() - 1));
    if (prior != null && s.view == View.SEARCH) directory.restore(prior);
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
    GamePeriod window = GamePeriod.night(now);
    return new long[] {window.start, window.end};
  }

  void addReplay(Match m) {
    tools.addReplay(m);
  }

  void team(Subject item, int year) {
    read(View.TEAM, f -> f.explorer().team(item, year));
    screen.league = item.league;
    screen.subject = item;
    screen.year = year;
    rebuild();
  }

  String coverage() {
    return PersonalTools.coverage(d);
  }
}
