package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Studio.*;

import java.util.*;

/**
 * Screen-local cursor. A detail visit keeps the season, branch, leg and focus on the visit stack.
 */
final class BracketView {
  static final int TREE = 0, SEASON = 1, ROUNDS = 2, GAMES = 3;
  final Studio ui;
  final Deck d;
  final Screen s;
  int mode;
  Bracket graph;
  Bracket.Tie selected, previous;
  int header = -1;
  private String focusKey = "";
  private List<Match> fixtures;
  private String stage = "";
  private Bracket.Tie series;
  private BracketLayout viewport;
  private final List<Row> cached = new ArrayList<>();
  private Explorer.Data rendered;
  private boolean english;
  private int savedMode = -1;

  // Highlighting an advancing team also gives away its result. Show a list until it is revealed.
  private boolean protectedDraw() {
    if (savedMode < 0 && !d.library.playback.filtering()) return false;
    Match hidden = null;
    for (Match m : s.data.games)
      if (ViewerPlayback.hidden(d, m)) {
        hidden = m;
        break;
      }
    if (hidden == null) {
      if (savedMode >= 0) {
        mode = savedMode;
        savedMode = -1;
        rendered = null;
      }
      return false;
    }
    if (savedMode < 0) savedMode = mode;
    mode = SEASON;
    Match target = hidden;
    ui.title = t("防剧透 · 比赛列表", "Spoiler-free fixtures");
    ui.action(
        Icon.SHIELD,
        t("隐藏晋级路线", "Advancement hidden"),
        ui.pair(target),
        () -> ViewerPlayback.menu(d, target));
    ui.action(Icon.CALENDAR, t("选择赛季", "Select season"), season(), this::years);
    List<Match> games = savedMode == GAMES && fixtures != null ? fixtures : s.data.games;
    for (Match m : games) {
      if (laterRound(m)) continue;
      Row row;
      if (scoreOnly(m)) {
        Match safe = ViewerPlayback.visible(d, m);
        row = ui.row(Icon.CUP, ui.pair(safe), date(safe, d.english, false), safe.displayScore(), null);
        row.game = safe;
      } else row = ui.game(m);
      // Bind the presentation copy only. Never pass a visible row its concealed series.
      row.visual = KnockoutVisuals.result(row.game, null, date(row.game, d.english, true),
          "", row.value, row.select != null);
    }
    return true;
  }

  private boolean laterRound(Match m) {
    for (Match prior : s.data.games)
      if (m.start > prior.start && ViewerPlayback.hidden(d, prior))
        for (int i = 0; i < 2; i++) {
          String id = m.team(i).id;
          if (!id.isEmpty() && (prior.home.id.equals(id) || prior.away.id.equals(id))) return true;
        }
    return false;
  }

  BracketView(Studio ui, Screen s) {
    this.ui = ui;
    this.d = ui.d;
    this.s = s;
  }

  static void open(Studio ui, League l, int year, int mode, String focus) {
    ui.read(View.BRACKET, f -> f.explorer().rounds(l, year));
    Screen s = ui.screen;
    s.league = l;
    s.year = year;
    s.refresh = 180000;
    s.bracket.mode = mode;
    s.bracket.focusKey = focus;
    s.bracket.invalidate();
  }

  private String t(String zh, String en) {
    return ui.t(zh, en);
  }

  private void invalidate() {
    rendered = null;
    s.cursor = 0;
    previous = null;
    header = -1;
    ui.rebuild();
  }

  private void games(List<Match> matches, String stage, String anchor) {
    ui.open(View.BRACKET);
    Screen child = ui.screen;
    child.league = s.league;
    child.year = s.year;
    child.data = s.data;
    BracketView detail = child.bracket;
    detail.mode = GAMES;
    detail.fixtures = matches;
    detail.stage = stage;
    detail.focusKey = anchor;
    detail.invalidate();
  }

  static void recorded(Studio ui, Screen s, List<Match> games, String round) {
    new BracketView(ui, s).games(games, round, "");
  }

  private void openTie(Bracket.Tie tie) {
    String anchor = graph.byGame.get(focusKey) == tie ? focusKey : tie.game.key;
    games(tie.games, tie.stage, anchor);
    ui.screen.bracket.series = tie;
  }

  String frame() {
    return s.year + "/" + (mode == TREE ? 0 : s.cursor / 7);
  }

  String season() {
    return BracketSeason.label(s.league, s.year);
  }

  private String title() {
    switch (mode) {
      case SEASON:
        return s.league.basketball() ? t("季后赛赛果", "Playoff results") : t("赛季赛果", "Season results");
      case ROUNDS:
        return t("按轮次", "Rounds");
      case GAMES:
        return t("全部场次", "Games");
      default:
        return t("淘汰赛对阵", "Bracket");
    }
  }

  void build() {
    ui.title = title();
    ui.caption = s.league.label(d.english) + "   ·   " + season();
    ui.tip = "";
    if (!incomplete() && header > 2) header = 2;
    if (s.data == null) return;
    if (protectedDraw()) return;
    ui.title = title();
    if (s.data.tree == null) s.data.tree = new Bracket(s.league, s.data.games, s.data.partial);
    if (rendered == s.data && english == d.english) {
      ui.rows.addAll(cached);
      return;
    }
    String anchor = selected == null ? focusKey : selected.game.key;
    graph = s.data.tree;
    english = d.english;
    rendered = s.data;
    cached.clear();
    if (mode == TREE) {
      selected = graph.initial(anchor);
      previous = null;
      if (selected != null) s.cursor = selected.index;
      for (Bracket.Tie tie : graph.ties) {
        Row r =
            ui.row(
                Icon.CUP,
                ui.pair(tie.game),
                RoundName.name(tie.stage, english),
                tie.result(english),
                () -> openTie(tie));
        r.game = tie.game;
      }
    } else {
      if (mode != GAMES) {
        ui.action(Icon.BRACKET, t("对阵图", "Bracket"), ui.caption, () -> switchMode(TREE));
        ui.action(Icon.CALENDAR, t("选择赛季", "Select season"), season(), this::years);
        if (s.data.partial && !s.error)
          ui.action(Icon.SYNC, t("部分赛果缺失", "Incomplete results"), t("重试", "Retry"), this::retry);
      }
      if (mode == ROUNDS) rounds();
      else {
        List<Match> list = mode == GAMES ? fixtures : s.data.games;
        for (int i = 0; i < list.size(); i++) {
          Match game = list.get(mode == GAMES ? i : list.size() - i - 1);
          if (mode == SEASON && game.state != Match.State.FINAL) continue;
          if (game.key.equals(focusKey)) s.cursor = ui.rows.size();
          String round = game.context.label(english);
          if (game.context.leg > 0)
            round = t("第 " + game.context.leg + " 回合", "Leg " + game.context.leg);
          else if (mode == GAMES) {
            Bracket.Tie pair = graph.byGame.get(game.key);
            if (pair != null && pair.games.size() > 1 && !pair.incomplete) {
              int number = pair.games.indexOf(game) + 1;
              round = t("第 " + number + " 场", "Game " + number);
            }
          }
          boolean only = scoreOnly(game);
          String date =
              civilDate(game) || game.nba() && NbaPlayoffs.archived(game.context.year)
                  ? date(game, english, false)
                  : Dates.shortDate(game.start, english);
          String detail =
              game.home.pens >= 0 && game.away.pens >= 0
                  ? game.status(english)
                  : game.state == Match.State.FINAL && game.context.series()
                      ? game.context.seriesLabel(game, english)
                      : game.status(english);
          if (only) detail = resultLabel(game, english);
          Row row = ui.row(
                      game.nba() ? Icon.BASKETBALL : Icon.BALL,
                      ui.pair(game),
                      round + "   ·   " + date + "   ·   " + detail,
                      game.scored() ? game.displayScore() : Dates.format(game.start, "HH:mm"),
                      only ? null : () -> d.visit(game));
          row.game = game;
          Bracket.Tie tie = graph.byGame.get(game.key);
          row.spokenNote = KnockoutVisuals.stage(game, round, english) + "   ·   " + date
              + "   ·   " + KnockoutVisuals.extra(game, tie, english);
          row.visual = KnockoutVisuals.result(game, tie, date, round, row.value, !only);
        }
      }
      if (ui.rows.size() == 2 && mode != GAMES && !incomplete())
        ui.info(Icon.INFO, t("暂无赛果", "No results"), ui.caption, "");
    }
    cached.addAll(ui.rows);
  }

  // These source keys identify real game records outside the ESPN detail service.
  static boolean scoreOnly(Match m) {
    return m.nba() && m.id.startsWith("br-") || m.league == League.EURO && m.id.startsWith("eu-");
  }

  static String resultLabel(Match m, boolean en) {
    if (!scoreOnly(m)) return m.status(en);
    String note = en ? "Score only" : "仅有赛果";
    // Preserve the actual tie-break (including historical rules) on results without details.
    return m.phase.contains("AET") || m.phase.contains("COIN_TOSS") || m.home.pens >= 0
        ? m.status(en) + "  ·  " + note
        : note;
  }

  private static boolean civilDate(Match m) {
    // ESPN lists a date with midnight ET for every game in these older seasons.
    return scoreOnly(m) || m.nba() && m.context.year > 0 && m.context.year < 1994;
  }

  static String date(Match m, boolean en, boolean time) {
    if (civilDate(m)) return Dates.civil(Dates.eventDate(m.start, 0), en, false);
    return time ? Dates.stamp(m.start, en) : Dates.full(m.start, en);
  }

  private void rounds() {
    Map<String, List<Match>> grouped = new LinkedHashMap<>();
    for (Match game : s.data.games) {
      if (game.state == Match.State.CANCELLED) continue;
      Bracket.Tie tie = graph.byGame.get(game.key);
      String key = tie != null ? tie.stage : game.context.stage;
      List<Match> list = grouped.get(key);
      if (list == null) {
        list = new ArrayList<>();
        grouped.put(key, list);
      }
      list.add(game);
    }
    for (Map.Entry<String, List<Match>> entry : grouped.entrySet()) {
      String stage = entry.getKey();
      List<Match> matches = entry.getValue();
      int count = matches.size();
      String first = date(matches.get(0), english, false);
      String last = date(matches.get(count - 1), english, false);
      ui.row(
          Icon.CUP,
          RoundName.name(stage, english),
          first.equals(last) ? first : first + "  –  " + last,
          t(count + " 场", count + (count == 1 ? " game" : " games")),
          () -> games(matches, stage, ""));
    }
  }

  String control(int index) {
    if (index == 0) return season();
    if (index == 1) return t("按轮次", "Rounds");
    if (index == 2) return t("赛季赛果", "Results");
    return t("重试", "Retry");
  }

  String subtitle(Match m) {
    return stage.isEmpty() ? m.context.label(d.english) : RoundName.name(stage, d.english);
  }

  String seriesScore(Match m) {
    return savedMode >= 0 || series == null || series.games.size() < 2
        ? ""
        : series.result(d.english, m);
  }

  boolean finalGroup() {
    return s.league == League.WORLD && s.year == 1950 && s.data != null && !s.data.games.isEmpty();
  }

  String emptyTitle() {
    if (s.year < BracketSeason.latest(s.league, System.currentTimeMillis()) && !finalGroup())
      return season() + t(" 暂无对阵记录", " · Draw unavailable");
    return finalGroup()
        ? t("本届采用决赛小组赛，请按轮次查看", "Final group format · See Rounds")
        : t("本赛季暂无淘汰赛对阵", "No knockout fixtures this season");
  }

  String emptyAction() {
    if (finalGroup() && !incomplete()) return control(1);
    return incomplete() ? t("重试", "Retry") : t("选择赛季", "Select season");
  }

  BracketLayout layout() {
    if (viewport == null || viewport.focus != selected)
      viewport = new BracketLayout(graph, selected);
    return viewport;
  }

  String focus() {
    if (mode == TREE && selected == null && header < 0)
      return ui.caption
          + "  "
          + (incomplete()
              ? t("读取失败，确定重试", "Unavailable, OK to retry")
              : s.data == null ? t("正在读取", "Loading") : emptyTitle());
    if (mode == TREE && header >= 0) return ui.caption + "  " + control(header);
    Row r = ui.selected();
    return ui.title
        + "  "
        + ui.caption
        + (r == null ? "" : "  " + r.name + "  " + r.note + "  " + r.value);
  }

  private void switchMode(int newMode) {
    if (s.parent != null
        && s.parent.bracket != null
        && s.parent.bracket.mode == newMode
        && s.parent.year == s.year) {
      ui.back();
      header = -1;
      ui.screen.bracket.header = -1;
      return;
    }
    String anchor = selected == null ? "" : selected.game.key;
    open(ui, s.league, s.year, newMode, anchor);
    Screen next = ui.screen;
    next.data = s.data;
    next.due = s.due;
    next.error = s.error;
    ui.rebuild();
  }

  private void changeYear(int year) {
    if (year == s.year) return;
    ui.screen = s.parent;
    open(ui, s.league, year, mode, "");
  }

  void years() {
    QuickMenu menu = d.menu;
    menu.start(Icon.CALENDAR, t("选择赛季", "Select season"));
    int last = Math.max(s.year, BracketSeason.newest(s.league, System.currentTimeMillis()));
    if (s.league == League.NBA) menu.columns = 4;
    for (int i = last;
        menu.items.size() < 25
            || i >= s.year - 8
            || s.league == League.NBA && i >= NbaPlayoffs.FIRST; ) {
      int y = i;
      if (s.year == y) menu.cursor = menu.items.size();
      menu.add(Icon.CALENDAR, BracketSeason.label(s.league, y), () -> changeYear(y))
          .current(y == s.year);
      i = BracketSeason.next(s.league, y, -1);
      if (i == y) break;
    }
  }

  boolean incomplete() {
    return s.error || s.data != null && s.data.partial;
  }

  int headerLeft() {
    return incomplete() ? 922 : 1138;
  }

  int controls() {
    return incomplete() ? 4 : 3;
  }

  void controls(SpokenControls controls) {
    for (int i = 0; i < controls(); i++) {
      int index = i;
      controls.button(
          control(i), headerLeft() + 231 * i + 2, 47, 218, 68, header == i, () -> header = index);
      controls.identify("bracket/" + s.league.key + "/" + s.year + "/control/" + i);
    }
    if (selected == null) {
      if (incomplete() || s.data != null) {
        controls.button(emptyAction(), 774, 610, 372, 72, header < 0, () -> header = -1);
        controls.identify("bracket/" + s.league.key + "/" + s.year + "/empty/" + incomplete());
      }
      return;
    }
    BracketLayout layout = layout();
    for (Bracket.Tie t : graph.ties)
      if (layout.visible(t)) {
        Row r = ui.rows.get(t.index);
        float h = layout.height(t.column);
        controls.button(
            r.note + " " + r.name + " " + r.value,
            Math.round(layout.x(t.column) - layout.width / 2),
            Math.round(layout.y(t) - h / 2),
            Math.round(layout.width),
            Math.round(h),
            selected == t && header < 0,
            () -> {
              header = -1;
              select(t);
            });
        controls.identify("bracket/" + s.league.key + "/" + s.year + "/" + t.key);
      }
  }

  private void retry() {
    s.error = false;
    s.due = 0;
    header = -1;
    ui.rebuild();
  }

  private void select(Bracket.Tie tie) {
    if (tie == null || tie == selected) return;
    previous = selected;
    selected = tie;
    s.cursor = tie.index;
  }

  boolean input(Deck.Key key) {
    if (mode == GAMES) return false;
    if (mode == TREE ? (key == NEXT || key == PREV) : (key == LEFT || key == RIGHT)) {
      changeYear(BracketSeason.next(s.league, s.year, key == NEXT || key == RIGHT ? 1 : -1));
      return true;
    }
    if (mode != TREE) return false;
    if (key == BACK || key == MENU) {
      if (header < 0) return false;
      header = -1;
      return true;
    }
    if (header >= 0) {
      if (key == DOWN) header = -1;
      if (key == LEFT || key == RIGHT)
        header = Deck.clamp(header + (key == RIGHT ? 1 : -1), controls());
      if (key == OK) {
        if (header == 0) years();
        else if (header == 3) retry();
        else switchMode(header == 1 ? ROUNDS : SEASON);
      }
      return true;
    }
    if (selected == null) {
      if (key == OK && incomplete()) retry();
      else if (key == OK && finalGroup()) switchMode(ROUNDS);
      else if (key == OK) years();
      else if (key == UP) header = 0;
      return true;
    }
    if (key == OK) openTie(selected);
    if (key == UP || key == DOWN) {
      int index = selected.row + (key == UP ? -1 : 1);
      List<Bracket.Tie> rows = graph.columns.get(selected.column).ties;
      if (index < 0) header = 0;
      else if (index < rows.size()) select(rows.get(index));
    }
    if (key == LEFT || key == RIGHT)
      select(graph.adjacent(selected, key == RIGHT ? 1 : -1, previous));
    return true;
  }
}
