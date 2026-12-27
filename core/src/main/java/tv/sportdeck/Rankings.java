package tv.sportdeck;

import java.util.*;

/** Each conference or group has its own page range. */
public final class Rankings {
  public enum Metric {
    TABLE("积分榜", "Table", ""),
    GOALS("射手榜", "Goals", "goalsLeaders"),
    ASSISTS("助攻榜", "Assists", "assistsLeaders"),
    PTS("得分", "Points", "offensive.avgPoints"),
    REB("篮板", "Rebounds", "general.avgRebounds"),
    AST("助攻", "Assists", "offensive.avgAssists"),
    STL("抢断", "Steals", "defensive.avgSteals"),
    BLK("盖帽", "Blocks", "defensive.avgBlocks"),
    PTS_TOTAL("总得分", "Total points", "offensive.points", PTS),
    REB_TOTAL("总篮板", "Total rebounds", "general.rebounds", REB),
    AST_TOTAL("总助攻", "Total assists", "offensive.assists", AST),
    STL_TOTAL("总抢断", "Total steals", "defensive.steals", STL),
    BLK_TOTAL("总盖帽", "Total blocks", "defensive.blocks", BLK);
    final String zh, en, field;
    private final Metric average;

    Metric(String zh, String en, String field) {
      this(zh, en, field, null);
    }

    Metric(String zh, String en, String field, Metric average) {
      this.zh = zh;
      this.en = en;
      this.field = field;
      this.average = average;
    }

    boolean isTotal() {
      return average != null;
    }

    Metric average() {
      return isTotal() ? average : this;
    }

    Metric total() {
      switch (this) {
        case PTS:
          return PTS_TOTAL;
        case REB:
          return REB_TOTAL;
        case AST:
          return AST_TOTAL;
        case STL:
          return STL_TOTAL;
        case BLK:
          return BLK_TOTAL;
        default:
          return this;
      }
    }

    String title(boolean english, League league) {
      if (this == TABLE && league.basketball()) return english ? "Standings" : "分区排名";
      if (this == TABLE && league.groups()) return english ? "Groups" : "小组积分";
      return english ? en : zh;
    }

    static List<Metric> forLeague(League league) {
      return league.basketball() ? BASKETBALL : league.knockoutOnly() ? KNOCKOUT : FOOTBALL;
    }

    private static final List<Metric> KNOCKOUT =
        Collections.unmodifiableList(Arrays.asList(GOALS, ASSISTS));
    private static final List<Metric> FOOTBALL =
        Collections.unmodifiableList(Arrays.asList(TABLE, GOALS, ASSISTS));
    private static final List<Metric> BASKETBALL =
        Collections.unmodifiableList(Arrays.asList(TABLE, PTS, REB, AST, STL, BLK));
  }

  static final int PER_PAGE = 8;

  static final class Row {
    String zone = "", note = "";
    int required, alternate;
    String[] scoring;
    final int rank;
    final Match.Team team;
    final String player;
    final Match.Player athlete;
    final String[] cells;

    String value(int column, boolean teamTotals) {
      if (teamTotals && (column == 4 || column == 5))
        return scoring == null ? "–" : scoring[column - 4];
      return column >= 0 && column < cells.length && RankActions.present(cells[column])
          ? cells[column]
          : "–";
    }

    Row(int rank, Match.Team team, String player, String[] cells) {
      this(rank, team, player, cells, null);
    }

    Row(int rank, Match.Team team, String player, String[] cells, Match.Player athlete) {
      this.athlete = athlete;
      this.rank = rank;
      this.team = team;
      this.player = player;
      this.cells = cells;
    }
  }

  static final class Page {
    final String group;
    final List<Row> rows;

    Page(String group, List<Row> rows) {
      this.group = group;
      this.rows = Collections.unmodifiableList(new ArrayList<>(rows));
    }

    String title(boolean en) {
      return StandingLanguage.group(group, en);
    }
  }

  boolean hasColumn(int column) {
    for (Page page : pages)
      for (Row r : page.rows)
        if (column < r.cells.length && RankActions.present(r.cells[column])
            || r.scoring != null
                && (column == 4 || column == 5)
                && RankActions.present(r.value(column, true))) return true;
    return false;
  }

  final RankColumns compact, expanded;
  final League league;
  final Metric metric;
  final String season;
  final int edition;
  final List<Page> pages;

  Rankings(League league, Metric metric, String season, List<Page> pages) {
    this(league, metric, season, pages, 0);
  }

  Rankings(League league, Metric metric, String season, List<Page> pages, int edition) {
    this.league = league;
    this.metric = metric;
    this.season = season;
    this.pages = Collections.unmodifiableList(new ArrayList<>(pages));
    this.edition = edition;
    compact = new RankColumns(this, false);
    expanded =
        league.basketball() && metric == Metric.TABLE ? new RankColumns(this, true) : compact;
  }

  static void paginate(List<Page> pages, String group, List<Row> rows) {
    for (int i = 0; i < rows.size(); i += PER_PAGE)
      pages.add(new Page(group, rows.subList(i, Math.min(i + PER_PAGE, rows.size()))));
  }

  Rankings resize(int limit) {
    List<Page> result = new ArrayList<>();
    for (int i = 0; i < pages.size(); ) {
      String group = pages.get(i).group;
      List<Row> lines = new ArrayList<>();
      while (i < pages.size() && pages.get(i).group.equals(group))
        lines.addAll(pages.get(i++).rows);
      for (int j = 0; j < lines.size(); j += limit)
        result.add(new Page(group, lines.subList(j, Math.min(j + limit, lines.size()))));
    }
    return new Rankings(league, metric, season, result, edition);
  }
}
