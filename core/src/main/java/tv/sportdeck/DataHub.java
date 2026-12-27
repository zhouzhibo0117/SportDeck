package tv.sportdeck;

import static tv.sportdeck.Browse.Focus.*;
import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** The data landing page, season picker and profile lists share the active Browse query. */
final class DataHub {
  static final int TABLE = 0, HUB = 1, TEAMS = 2, PLAYERS = 3, CHAMPIONS = 4, BOOK = 5, AWARDS = 6;
  static final int SEARCH = 0,
      SEASON = 1,
      CALENDAR = 2,
      CONTEXT = 3,
      CLUBS = 4,
      PEOPLE = 5,
      DRAW = 6,
      TITLES = 8,
      TEAM_BOOK = 9,
      PLAYER_BOOK = 10;
  static final int LIST_X = 100, LIST_WIDTH = 1720;
  final Deck d;
  final Browse b;
  final DataIndex index;
  final SquadBook book;
  final SeasonAwards awards;
  final RankActions ranks;
  final EditionGuide guide;
  final PlayerCompare comparison;
  int view = TABLE, cursor, header = -1;
  private boolean railFromTable;
  private int previousMetric;

  DataHub(Deck d) {
    this.d = d;
    b = d.browse;
    index = new DataIndex(d);
    book = new SquadBook(this);
    awards = new SeasonAwards(this);
    ranks = new RankActions(this);
    guide = new EditionGuide(this);
    comparison = new PlayerCompare(d);
  }

  String t(String zh, String en) {
    return d.tr(zh, en);
  }

  void enter() {
    view = HUB;
    header = -1;
    cursor = SEARCH;
    b.focus = LEAGUE;
    d.pick = -1;
    d.pickTeam = false;
  }

  String transitionKey() {
    if (view == AWARDS && awards.archive != null)
      return "/honoree/" + awards.archive.selected().player + "/" + awards.archive.first();
    if (view == AWARDS && awards.lineup != null) return "/selections/" + awards.lineup.type();
    if (view == AWARDS) return "/awards/" + awards.year + "/" + awards.group + "/" + awards.first();
    return "/"
        + (view == HUB ? TABLE : view)
        + "/"
        + b.season
        + "/"
        + b.page
        + "/"
        + b.metric().name()
        + "/"
        + (view == BOOK ? book.pageKey() : view >= TEAMS ? index.page() : 0);
  }

  int pageSize() {
    return b.large ? 6 : Rankings.PER_PAGE;
  }

  int rowHeight() {
    return 600 / pageSize();
  }

  int rowTop(int row) {
    return 338 + (row - index.first()) * rowHeight();
  }

  boolean special() {
    return view != TABLE;
  }

  boolean draw() {
    return BracketSeason.supports(b.league)
        && (b.league != League.NBA || b.season == 0 || b.season >= NbaPlayoffs.FIRST);
  }

  boolean titles() {
    return !index.winners().isEmpty()
        || d.catalog != null && !d.catalog.awardYears(b.league).isEmpty();
  }

  boolean roundsFirst() {
    return BracketSeason.qualifiers(b.league) || b.league == League.WORLD && b.season == 1950;
  }

  String label(int item) {
    switch (item) {
      case SEARCH:
        return t("搜索球队、球员、赛事或日期", "Search teams, players or dates");
      case SEASON:
        if (view <= HUB && b.season == 0 && b.ranking != null && !b.ranking.season.isEmpty())
          return t("最新  ", "Latest  ") + b.ranking.season;
        return t("赛季  ", "Season  ") + b.seasonLabel(d.english);
      case CALENDAR:
        return t("按日期", "By date");
      case TEAM_BOOK:
      case CLUBS:
        return t("球队", "Teams");
      case PLAYER_BOOK:
      case PEOPLE:
        return t("球员", "Players");
      case DRAW:
        if (roundsFirst()) return t("按轮次", "Rounds");
        return b.league == League.NBA || b.league == League.MLS
            ? t("季后赛", "Playoffs")
            : t("淘汰赛", "Bracket");
      case TITLES:
        return t("赛季奖项", "Awards");
      case CONTEXT:
        if (b.nbaPlayers()) return b.basis(d.english);
        return b.hasGroups() ? b.ranking.pages.get(b.page).title(d.english) : t("分组", "Groups");
      default:
        throw new IllegalArgumentException("Unknown data action");
    }
  }

  String actionLabel(int item) {
    if (item == TEAM_BOOK) return t("选球队，看阵容，按号码找人", "Teams, squads and shirt numbers");
    if (item == PLAYER_BOOK)
      return t("按姓氏、位置或号码找球员", "Find players by surname, position or number");
    if (item == CLUBS || item == PEOPLE) return t("全屏", "Expand") + "  " + label(item);
    if (item == CONTEXT && b.nbaPlayers()) return label(item) + t("  确认切换", "  OK to switch");
    return label(item);
  }

  String focus() {
    if (view == AWARDS) return awards.focus();
    if (view == BOOK) return book.focus();
    if (header == 0) return label(SEASON);
    if (header == 1) return filter();
    if (header == 2) return b.basis(d.english);
    if (header == 3) return t("榜单工具", "Ranking tools");
    if (view == HUB) return cursor < 0 ? b.league.label(d.english) : actionLabel(cursor);
    List<DataIndex.Entry> list = index.list();
    if (!list.isEmpty()) return list.get(index.at).label(d);
    if (ranks.minimum() > 0 && b.hasRows())
      return t("未知场次不计入 · 确认调整筛选", "Unknown GP excluded · OK to change");
    if (b.ranking != null && !b.hasRows() && b.failed == 0 && b.pending == 0)
      return LeaderHistory.missing(b, d.english) + "   " + guide.next();
    return b.pending > 0 ? t("正在读取", "Loading") : t("暂无记录，确定重试", "No records, OK to retry");
  }

  private void change(int metric) {
    if (metric != b.metricIndex) {
      b.metricIndex = metric;
      b.reset();
    }
    if (b.failed > 0) b.retry = true;
  }

  void control(int item) {
    d.navigation = false;
    d.pick = -1;
    d.pickTeam = false;
    view = HUB;
    header = -1;
    b.focus = LEAGUE;
    if (item < 0) railFromTable = false;
    cursor = item;
  }

  void table(int metric) {
    d.navigation = false;
    d.pick = -1;
    d.pickTeam = false;
    view = TABLE;
    change(metric);
    b.focus = OPTIONS;
  }

  private void open(long now) {
    previousMetric = b.metricIndex;
    switch (cursor) {
      case TEAM_BOOK:
      case PLAYER_BOOK:
        view = BOOK;
        book.open(cursor == PLAYER_BOOK, now);
        break;
      case SEARCH:
        d.studio.wantsKeyboard = true;
        break;
      case SEASON:
        guide.seasons(now);
        break;
      case CALENDAR:
        new DatePicker(d, b.league, now).year();
        break;
      case DRAW:
        int year = b.season > 0 ? b.season : BracketSeason.latest(b.league, now);
        BracketView.open(
            d.studio, b.league, year, roundsFirst() ? BracketView.ROUNDS : BracketView.TREE, "");
        break;
      case TITLES:
        awards.open();
        break;
      case CLUBS:
      case PEOPLE:
        view = cursor == CLUBS ? TEAMS : PLAYERS;
        change(view == TEAMS ? 0 : Math.max(b.league.knockoutOnly() ? 0 : 1, b.metricIndex));
        index.reset();
        if (!d.rankingRows().isEmpty()) {
          Rankings.Row first = d.rankingRows().get(0);
          List<DataIndex.Entry> rows = index.list();
          for (int i = 0; i < rows.size(); i++)
            if (rows.get(i).record == first) {
              index.at = i;
              break;
            }
        }
        break;
      case CONTEXT:
        if (b.nbaPlayers()) ranks.toggle();
        else if (b.hasGroups()) d.shortcuts.groups();
        else table(b.metricIndex);
        break;
    }
  }

  private void back() {
    if (view == CHAMPIONS && awards.league == b.league) {
      view = AWARDS;
      return;
    }
    if ((view == TEAMS || view == PLAYERS) && ranks.collapse()) return;
    if (view == TEAMS && b.league.knockoutOnly()) change(previousMetric);
    else if (view == TEAMS || view == PLAYERS) {
      List<DataIndex.Entry> rows = index.list();
      if (!rows.isEmpty()) {
        Rankings.Row row = rows.get(index.at).record;
        for (int i = 0; i < b.pages(); i++)
          if (b.ranking.pages.get(i).rows.contains(row)) {
            b.page = i;
            break;
          }
      }
    }
    control(cursor);
  }

  private boolean rows() {
    if (!d.rankingRows().isEmpty()) {
      table(b.metricIndex);
      b.focus = RESULTS;
      d.pick = 0;
    } else if (b.pending == 0) b.retry = true;
    return true;
  }

  boolean emptyAction() {
    return view == TABLE
        && b.focus == OPTIONS
        && b.ranking != null
        && !b.hasRows()
        && (!b.nbaPlayers() || b.season > 0)
        && b.pending == 0
        && b.failed == 0;
  }

  private boolean tableInput(Deck.Key k, long now) {
    if (d.pick >= 0) {
      if (ranks.tableKey(k)) return true;
      if (k == BACK || k == UP && d.pick == 0 && b.page == 0) {
        ranks.remember();
        table(b.metricIndex);
        return true;
      }
      if (k == LEFT && !d.pickTeam && b.hasExtraColumns()) {
        b.more = !b.more;
        return true;
      }
      if (k == STAR) {
        Rankings.Row row = d.rankingRows().get(d.pick);
        Subject who = new Subject(b.league, row.team, d.pickTeam ? null : row.athlete);
        if (!LeaderHistory.open(d, who, row, true, now)) d.studio.toggle(who);
        return true;
      }
      return false;
    }
    if (b.focus == RESULTS) return false;
    if (b.focus == LEAGUE) {
      if (k == UP && b.league.position() == 0) {
        control(SEARCH);
        return true;
      }
      return false;
    }
    if (k == BACK || k == UP) {
      control(k == BACK ? SEARCH : SEASON);
      return true;
    }
    if (k == LEFT && b.metricIndex == 0) {
      control(-1);
      railFromTable = true;
      return true;
    }
    if (k == RIGHT && b.metricIndex == Rankings.Metric.forLeague(b.league).size() - 1) {
      control(new DataBar(this).tools[0]);
      return true;
    }
    if (k == OK && emptyAction()) {
      guide.resolve(now);
      return true;
    }
    if (k == OK && b.failed == 0 && b.hasGroups()) {
      d.shortcuts.groups();
      return true;
    }
    if (k == OK && b.failed == 0 && b.nbaPlayers()) {
      ranks.toggle();
      return true;
    }
    if (k == DOWN || k == OK && b.failed == 0) return rows();
    return false;
  }

  boolean input(Deck.Key k, long now) {
    if (k == MENU) return false;
    if (k == BACK && guide.back()) return true;
    if (view == AWARDS) return awards.input(k);
    if (view == BOOK) return book.input(k, now);
    if (view == TABLE) return tableInput(k, now);
    if (view != HUB) return directory(k, now);
    if (cursor < 0) {
      if (k == LEFT) return false;
      if (k == OK && b.failed > 0) {
        b.retry = true;
        return true;
      }
      if (k == RIGHT || k == OK || k == BACK) {
        if (k == BACK && !railFromTable) control(SEARCH);
        else table(b.metricIndex);
      } else if (k == UP && b.league.position() == 0) control(SEARCH);
      else if (k == DOWN || k == UP || k == PREV || k == NEXT) {
        int next =
            Deck.clamp(
                b.league.position() + (k == DOWN ? 1 : k == UP ? -1 : k == PREV ? -8 : 8),
                League.ALL.size());
        if (next != b.league.position()) b.enter(League.ALL.get(next));
      }
      return true;
    }
    DataBar bar = new DataBar(this);
    boolean main = DataBar.position(bar.top, cursor) >= 0;
    int[] row = main ? bar.top : bar.tools;
    int pos = DataBar.position(row, cursor);
    if (k == BACK || k == UP) {
      if (main) d.top(now);
      else if (k == UP) control(cursor == CONTEXT ? CALENDAR : bar.top[bar.top.length - 1]);
      else table(b.metricIndex);
    } else if (k == LEFT) {
      if (pos > 0) control(row[pos - 1]);
      else if (main) control(-1);
      else table(b.metricIndex);
    } else if (k == RIGHT) {
      if (pos + 1 < row.length) control(row[pos + 1]);
    } else if (k == DOWN) {
      if (!main) return rows();
      int below = bar.below(cursor);
      if (below >= 0) control(below);
      else table(b.metricIndex);
    } else if (k == OK) open(now);
    else if (k == NEXT || k == PREV) {
      table(b.metricIndex);
      return false;
    }
    return true;
  }

  void carrySeason(int year) {
    Directory.Entry e = d.directory.current;
    if (e == null || e.league != b.league) return;
    if (view != BOOK && view != AWARDS && e.person() && b.nbaPlayers()) {
      e.totals = b.totals;
      e.leader = PlayerLine.selected(b, e.athlete);
    } else if (!e.person()
        && b.league.basketball()
        && (view == TEAMS || view == TABLE && b.metricIndex == 0)) e.totals = b.totals;
    if (year > 0) e.forEdition(year);
  }

  String filter() {
    return view == PLAYERS
        ? b.metric().average().title(d.english, b.league)
        : t("搜索球队", "Search teams");
  }

  private void metrics() {
    QuickMenu m = d.menu;
    m.start(Icon.PODIUM, t("按统计项目浏览", "Browse by stat"));
    List<Rankings.Metric> items = Rankings.Metric.forLeague(b.league);
    for (int i = 0; i < items.size(); i++) {
      Rankings.Metric metric = items.get(i);
      if (metric == Rankings.Metric.TABLE) continue;
      if (i == b.metricIndex) m.cursor = m.items.size();
      int position = i;
      m.add(
              Icon.forMetric(metric),
              metric.title(d.english, b.league),
              () -> {
                change(position);
                index.reset();
                header = -1;
              })
          .current(i == b.metricIndex);
    }
  }

  private boolean directory(Deck.Key key, long now) {
    List<DataIndex.Entry> list = index.list();
    if (header >= 0) {
      if (key == LEFT) header = header == 3 && !basisControl() ? 1 : Math.max(0, header - 1);
      else if (key == RIGHT) header = header == 1 && !basisControl() ? 3 : Math.min(3, header + 1);
      else if (key == OK) {
        if (header == 0) guide.seasons(now);
        else if (header == 3) ranks.tools();
        else if (header == 2 && basisControl()) {
          if (view == TEAMS) b.totals = !b.totals;
          else ranks.toggle();
        } else if (view == PLAYERS) metrics();
        else d.studio.wantsKeyboard = true;
      } else if (key == DOWN || key == BACK) header = -1;
      return true;
    }
    if (key == UP && index.at == 0 && view != CHAMPIONS) {
      header = view == PLAYERS ? 1 : 0;
      return true;
    }
    if (key == BACK || (key == UP || key == LEFT) && index.at == 0) {
      back();
      return true;
    }
    if (list.isEmpty()) {
      if (key == OK && ranks.minimum() > 0) ranks.tools();
      else if (key == OK && b.ranking != null && b.failed == 0 && b.pending == 0 && !b.hasRows())
        guide.resolve(now);
      else if (key == OK) b.retry = true;
      if (key == RIGHT) d.studio.wantsKeyboard = true;
      return true;
    }
    if (key == OK || key == STAR) {
      DataIndex.Entry item = list.get(index.at);
      if (LeaderHistory.open(d, item.subject, item.record, key == STAR, now)) return true;
      if (key == STAR) {
        d.studio.toggle(item.subject);
        return true;
      }
      d.visit(item.subject);
      carrySeason(item.year.isEmpty() ? b.season : Integer.parseInt(item.year));
    } else {
      if (key == UP || key == DOWN)
        index.at = Deck.clamp(index.at + (key == UP ? -1 : 1), list.size());
      else if (key == NEXT || key == RIGHT) index.flip(1);
      else if (key == PREV || key == LEFT) index.flip(-1);
    }
    return true;
  }

  boolean basisControl() {
    if (view == PLAYERS) return b.nbaPlayers();
    return view == TEAMS && b.hasTeamScores();
  }

  void select(int control) {
    d.navigation = false;
    header = control;
  }
}
