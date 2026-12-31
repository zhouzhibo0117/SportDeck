package tv.sportdeck;

import static tv.sportdeck.Rankings.*;

import java.util.*;

/** Regular-season totals, before the provider has reliable player AND team coverage. */
final class EarlyBasketball {
  private EarlyBasketball() {}

  private static final int LIMIT = 100;

  static int since(Metric metric) {
    switch (metric.average()) {
      case REB:
        return 1951;
      case STL:
      case BLK:
        return 1974;
      default:
        return 1947;
    }
  }

  static Match.Team team(Catalog names, String id, int year) {
    String key = "nba." + id;
    if (names.get(key, 2, "").isEmpty()) key = "retired." + id;
    Match.Team team =
        Subject.team(
            id,
            names.get(key, 2, ""),
            names.get(key, 1, ""),
            names.get(key, 3, "").toUpperCase(Locale.US),
            "");
    return HistoricalTeams.season(team, year);
  }

  private static String rate(int points, int games, int decimals) {
    if (points < 0) return "–";
    String value =
        String.format(Locale.US, decimals == 1 ? "%.1f" : "%.3f", (double) points / games);
    return decimals == 3 && value.startsWith("0.") ? value.substring(1) : value;
  }

  private static void standings(Catalog names, int year, List<Page> pages) {
    Map<String, List<Row>> groups = new LinkedHashMap<>();
    for (String line : names.get("early.table." + year, 1, "").split(";")) {
      String[] a = line.split("~");
      if (a.length != 10) continue;
      String group =
          a[0].equals("E")
              ? "Eastern Conference"
              : a[0].equals("W") ? "Western Conference" : "Central Division";
      int wins = Integer.parseInt(a[3]), games = wins + Integer.parseInt(a[4]);
      String[] cells = {
        a[3],
        a[4],
        rate(wins, games, 3),
        a[5],
        rate(Integer.parseInt(a[6]), games, 1),
        rate(Integer.parseInt(a[7]), games, 1),
        a[8],
        a[9]
      };
      Row row = new Row(Integer.parseInt(a[2]), team(names, a[1], year), "", cells);
      row.scoring = new String[] {a[6], a[7]};
      if (!groups.containsKey(group)) groups.put(group, new ArrayList<>());
      groups.get(group).add(row);
    }
    for (String group : groups.keySet()) paginate(pages, group, groups.get(group));
  }

  // Historical per-game minima. Before 1974/75 only games played qualify a player.
  private static int minimum(int y) {
    if (y == 1948) return 32;
    if (y <= 1949) return 40;
    if (y <= 1951) return 46;
    if (y == 1952) return 44;
    if (y <= 1957) return 48;
    if (y == 1960) return 60;
    if (y <= 1961) return 55;
    return y <= 1969 ? 65 : 70;
  }

  private static final int[] ALTERNATE = {0, 1400, 800, 400, 125, 100};

  private static final class Candidate {
    final String[] fields;
    final int count, games;

    Candidate(String[] fields, int col) {
      this.fields = fields;
      games = Integer.parseInt(fields[3]);
      count = Integer.parseInt(fields[col + 3]);
    }

    int compare(Candidate other, boolean total) {
      // Sort by exact fractions. Ties at the cutoff belong on the same leaderboard.
      return total
          ? Integer.compare(other.count, count)
          : Long.compare((long) other.count * games, (long) count * other.games);
    }

    String[] display(boolean total) {
      String[] cells = new String[6];
      cells[0] = fields[3];
      for (int i = 1; i < cells.length; i++) {
        int value = Integer.parseInt(fields[3 + i]);
        cells[i] = value < 0 ? "–" : total ? fields[3 + i] : rate(value, games, 1);
      }
      return cells;
    }
  }

  // Columns per season: player key, clubs, provider ID, GP, PTS, REB, AST, STL, BLK, position.
  // Separating repeated IDs, positions and empty historical stats keeps the bundled archive small.
  // Reuse the same numeric totals for every sort, the team roster and the archive card.
  static List<String[]> records(Catalog c, int year) {
    List<String[]> rows = new ArrayList<>();
    String[] columns = c.get("early.nba." + year, 1, "").split(";", -1);
    if (columns.length != 10) return rows;
    String[][] data = new String[columns.length][];
    for (int i = 0; i < columns.length; i++) {
      data[i] = columns[i].split("~", -1);
      if (data[i].length != data[0].length) return rows;
    }
    for (int row = 0; row < data[0].length; row++) {
      String[] a = new String[columns.length];
      for (int i = 0; i < columns.length; i++) a[i] = data[i][row];
      int key = Integer.parseInt(a[0], 36);
      if (a[2].isEmpty()) a[2] = "@nba" + a[0];
      a[0] = c.get("early.names." + key / 100, key % 100 + 1, "");
      for (int i = 4; i <= 8; i++) if (a[i].isEmpty()) a[i] = "-1";
      rows.add(a);
    }
    return rows;
  }

  static boolean stints(Catalog c, int year, SquadFeed.Stints out) {
    if (year < 1947 || year >= 1990 || c == null || c.get("early.nba." + year, 1, "").isEmpty())
      return false;
    for (String[] a : records(c, year)) {
      out.ids.add(a[2]);
      for (String club : a[1].split("[+]")) {
        List<Match.Player> players = out.byTeam.get(club);
        if (players == null) continue;
        Match.Player p =
            a[2].startsWith("@")
                ? new Match.Player(a[2], a[0], PlayerNames.tail(a[0]), "", a[9], "", new String[0])
                : c.player(League.NBA, a[2], a[0], a[0], "", a[9], "", new String[0]);
        players.add(PlayerNames.at(League.NBA, p, year, 0));
      }
    }
    out.total = out.ids.size();
    return true;
  }

  static boolean card(Deck d, Match.Player p, int year, boolean star, long now) {
    if (p == null || !p.id.startsWith("@nba")) return false;
    if (star) {
      d.message(d.tr("本地档案暂不支持关注", "Following unavailable for archive entries"), now);
      return true;
    }
    for (String[] a : records(d.catalog, year)) {
      if (!p.id.equals(a[2])) continue;
      String season = RankingSeason.label(League.NBA, year);
      d.menu.start(Icon.HISTORY, p.en + " · " + season);
      Candidate player = new Candidate(a, 1);
      String[] totals = player.display(true), rates = player.display(false);
      String[] labels =
          d.tr("出场|得分|篮板|助攻|抢断|盖帽", "Games|Points|Rebounds|Assists|Steals|Blocks").split("[|]");
      d.menu.readOnly = true;
      Match.Team team = LeaderHistory.club(d.catalog, League.NBA, year, a[1]);
      d.menu.add(Icon.JERSEY, team.name(d.english), () -> {})
          .detail(labels[0] + " · " + totals[0]).value(a[9]).visual =
          PlayerVisuals.archiveTeam(team, totals[0], a[9], year);
      for (int i = 1; i < 6; i++) {
        boolean missing = totals[i].equals("–");
        d.menu.add(Icon.INSIGHTS, labels[i], () -> {})
            .detail(missing ? d.tr("该赛季未记录", "Not recorded for this season")
                : d.tr("场均  ", "Per game  ") + rates[i])
            .value(missing ? "" : d.tr("累计  ", "Totals  ") + totals[i]).visual =
            PlayerVisuals.archiveStat(labels[i], rates[i], totals[i]);
      }
      break;
    }
    return true;
  }

  static Rankings load(Catalog names, Metric metric, int year) {
    List<Page> pages = new ArrayList<>();
    boolean total = metric.isTotal();
    if (metric == Metric.TABLE) standings(names, year, pages);
    else if (year >= since(metric)) {
      int col = Metric.forLeague(League.NBA).indexOf(metric.average());
      List<Candidate> candidates = new ArrayList<>();
      for (String[] a : records(names, year)) {
        Candidate c = new Candidate(a, col);
        if (c.count < 0 || c.games <= 0) continue;
        if (total || c.games >= minimum(year) || year >= 1975 && c.count >= ALTERNATE[col])
          candidates.add(c);
      }
      Collections.sort(
          candidates,
          (a, b) -> {
            int order = a.compare(b, total);
            return order == 0 ? a.fields[0].compareTo(b.fields[0]) : order;
          });
      List<Row> rows = new ArrayList<>();
      Candidate previous = null;
      int rank = 0;
      for (Candidate c : candidates) {
        if (previous == null || previous.compare(c, total) != 0) rank = rows.size() + 1;
        if (rank > LIMIT) break;
        String[] a = c.fields;
        rows.add(
            LeaderHistory.entry(names, League.NBA, year, rank, a[0], a[1], a[2], c.display(total)));
        if (!total) {
          Row row = rows.get(rows.size() - 1);
          row.required = minimum(year);
          if (year >= 1975) row.alternate = ALTERNATE[col];
        }
        previous = c;
      }
      paginate(pages, "", rows);
    }
    return new Rankings(League.NBA, metric, RankingSeason.label(League.NBA, year), pages, year);
  }
}
