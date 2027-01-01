package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;
import static tv.sportdeck.Rankings.*;

import java.io.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** ESPN column order varies by endpoint. Match cells by key. */
final class RankingParser {
  private final Catalog names;
  private static final String[] FOOT_KEYS = {
    "gamesPlayed",
    "wins",
    "ties",
    "losses",
    "pointsFor",
    "pointsAgainst",
    "pointDifferential",
    "points"
  };
  private static final String[] NBA_KEYS = {
    "wins",
    "losses",
    "winPercent",
    "gamesBehind",
    "avgPointsFor",
    "avgPointsAgainst",
    "streak",
    "Last Ten Games"
  };
  private static final Pattern GAMES = Pattern.compile("(?i)(?:matches|games|M)\\s*:\\s*(\\d+)");
  private static final Pattern SEASON = Pattern.compile("(?<![0-9])[0-9]{4}(?:-[0-9]{2,4})?");

  RankingParser(Catalog names) {
    this.names = names;
  }

  Rankings parse(League league, Metric metric, byte[] data) throws IOException {
    return parse(league, metric, Archive.json(data), 0, null);
  }

  Rankings parse(League league, Metric metric, JSONObject root, int edition, Map<String, Row> clubs)
      throws IOException {
    if (!Metric.forLeague(league).contains(metric.average()))
      throw new IOException("Wrong ranking category");
    try {
      String slug = obj(root, "league").optString("slug");
      if (!slug.isEmpty() && !league.key.equals(slug)) throw new IOException("Mismatched league");
      List<Page> pages = new ArrayList<>();
      boolean nbaPlayers = league.basketball() && metric != Metric.TABLE;
      JSONObject season = obj(root, nbaPlayers ? "requestedSeason" : "season");
      Matcher name = SEASON.matcher(season.optString("displayName"));
      String label = name.find() ? name.group() : season.optString("year");
      if (edition != 0) label = RankingSeason.label(league, edition);
      if (metric == Metric.TABLE) {
        int actual = tables(league, root, pages, edition);
        // The current-season header can roll over before the last completed table does.
        int header = season.optInt("year");
        if (edition == 0 && actual > 0 && (actual != header || label.isEmpty()))
          label = RankingSeason.label(league, RankingSeason.edition(league, actual));
      } else if (nbaPlayers) basketball(root, metric, pages, clubs, edition);
      else football(root, league, metric, pages, edition);
      return new Rankings(league, metric, label, pages, edition);
    } catch (JSONException ex) {
      throw new IOException("Invalid ranking payload", ex);
    }
  }

  Match.Team team(League league, JSONObject t, String teamId, int year) {
    String id = t.optString("id", teamId);
    String fallback = names.get(league.sport() + "." + id, 2, "–");
    String en = Catalog.full(league, id, t.optString("displayName", t.optString("name", fallback)));
    String code = league.basketball() ? names.get("nba." + id, 3, "") : "";
    String abbreviation = t.optString("abbreviation");
    String logo = names.badge(league, id, t);
    if (abbreviation.isEmpty()) abbreviation = code.isEmpty() ? "–" : code.toUpperCase(Locale.US);
    Match.Team record =
        new Match.Team(
            id,
            en,
            names.get(league.sport() + "." + id, 1, en),
            t.optString("shortDisplayName", en),
            names.code(league, id, abbreviation),
            logo,
            "",
            color(t.optString("color")),
            -1,
            -1,
            Collections.emptyList(),
            Collections.emptyMap(),
            false,
            color(t.optString("alternateColor")));
    if (league.basketball()) return HistoricalTeams.season(record, year);
    return league.nationalTeams()
        ? FootballCrests.national(record, year)
        : FootballCrests.competition(league, record, year);
  }

  private static String[] cells(Map<String, String> source, String[] keys) {
    String[] line = new String[keys.length];
    for (int i = 0; i < keys.length; i++) {
      String value = source.get(keys[i]);
      line[i] = value == null || value.isEmpty() || value.equals("null") ? "–" : value;
    }
    return line;
  }

  private int tables(League league, JSONObject root, List<Page> pages, int edition)
      throws JSONException, IOException {
    if (root.optJSONObject("standings") == null) root.getJSONArray("children");
    int actual = 0;
    boolean unknown = false;
    List<JSONObject> groups = list(root, "children");
    if (groups.isEmpty() && root.has("standings")) groups.add(root);
    for (JSONObject group : groups) {
      JSONObject table = obj(group, "standings");
      if (!list(table, "entries").isEmpty()) {
        int year = table.optInt("season");
        if (year < 1900 || year > 9999) unknown = true;
        else if (actual != 0 && actual != year) throw new IOException("Mixed standings years");
        else actual = year;
      }
      List<Row> rows = new ArrayList<>();
      Set<String> seen = new HashSet<>();
      for (JSONObject entry : list(table, "entries")) {
        Match.Team team = team(league, obj(entry, "team"), "", edition);
        if (team.id.isEmpty() || !seen.add(team.id)) continue;
        Map<String, String> values = stats(entry, "stats");
        String order = values.get(league.basketball() ? "playoffSeed" : "rank");
        int rank = order != null && order.matches("[1-9][0-9]{0,3}") ? Integer.parseInt(order) : 0;
        Row line =
            new Row(rank, team, "", cells(values, league.basketball() ? NBA_KEYS : FOOT_KEYS));
        // Earlier NBA tables can encode missing scoring averages as a pair of zeroes.
        if (league.basketball() && line.cells[4].equals("0.0") && line.cells[5].equals("0.0"))
          line.cells[4] = line.cells[5] = "–";
        if (league.basketball()) line.scoring = TeamScoring.counts(entry, line.cells);
        line.note = obj(entry, "note").optString("description", "");
        String source = line.note.toLowerCase(Locale.US);
        if (source.contains("relegation")) line.zone = "REL";
        else if (source.contains("champions league")) line.zone = "UCL";
        else if (source.contains("europa league")) line.zone = "UEL";
        else if (source.contains("conference league")) line.zone = "UECL";
        rows.add(line);
      }
      // A second, winless Manchester United appears below the four Group D teams.
      // Only discard the provider's empty fifth slot with the complete real entry present.
      if (league == League.CHAMPIONS && edition == 2005 && rows.size() == 5) {
        boolean played = false;
        Row empty = null;
        for (Row r : rows) {
          if (!"Manchester United".equals(r.team.en)) continue;
          if ("360".equals(r.team.id) && "6".equals(r.cells[0])) played = true;
          if ("1071".equals(r.team.id) && "0".equals(r.cells[0]) && r.rank == 5) empty = r;
        }
        if (played && empty != null) rows.remove(empty);
      }
      if (!list(table, "entries").isEmpty() && rows.isEmpty())
        throw new IOException("Malformed standings");
      Collections.sort(
          rows,
          (a, b) -> {
            if (league.basketball() && a.rank == 0 && b.rank == 0)
              return Double.compare(winRate(b), winRate(a));
            return Integer.compare(
                a.rank == 0 ? Integer.MAX_VALUE : a.rank, b.rank == 0 ? Integer.MAX_VALUE : b.rank);
          });
      String title = TextFit.clean(group.optString("name")).trim();
      if (!league.groups()
          && league != League.MLS
          && !league.basketball()
          && !StandingLanguage.group(title, true).startsWith("Group ")
          && !title.equals("League Phase")) title = "";
      paginate(pages, title, rows);
    }
    if (unknown && actual > 0 && obj(root, "season").optInt("year", actual) != actual)
      throw new IOException("Ambiguous standings year");
    return actual;
  }

  private static double winRate(Row team) {
    try {
      return Double.parseDouble(team.cells[2]);
    } catch (NumberFormatException ignored) {
      return -1;
    }
  }

  private Match.Team leaderTeam(League league, JSONObject athlete, int year) {
    JSONObject item = obj(athlete, "team");
    // The archived 2012/13 leaderboard attached Vrančić to Ahlen. DFB lists
    // Paderborn for 2012–15. Other records with the same team ID stay intact.
    if (league == League.BUNDESLIGA_2
        && year == 2013
        && athlete.optString("id").equals("161459")
        && item.optString("id").equals("7028"))
      return FootballAward.team(names, league, "3307", year);
    return team(league, item, "", year);
  }

  private void football(
      JSONObject root, League league, Metric metric, List<Page> pages, int edition)
      throws JSONException {
    // A successful but not yet populated competition has no stats array.
    if (!root.has("stats")
        && "success".equals(root.optString("status"))
        && league.key.equals(obj(root, "league").optString("slug"))) return;
    root.getJSONArray("stats");
    for (JSONObject group : list(root, "stats")) {
      if (!metric.field.equals(group.optString("name"))) continue;
      List<Row> rows = new ArrayList<>();
      double last = Double.NaN;
      int rank = 0;
      for (JSONObject record : list(group, "leaders")) {
        JSONObject a = obj(record, "athlete");
        String name = PlayerNames.full(a);
        double score = record.optDouble("value", Double.NaN);
        if (name.isEmpty() || Double.isNaN(score)) continue;
        if (score != last) rank = rows.size() + 1;
        last = score;
        Matcher matches = GAMES.matcher(record.optString("displayValue"));
        String[] cells = {matches.find() ? matches.group(1) : "–", Integer.toString((int) score)};
        Match.Player person = names.player(league, a, "", "", new String[0]);
        rows.add(new Row(rank, leaderTeam(league, a, edition), person.en, cells, person));
      }
      paginate(pages, "", rows);
      break;
    }
  }

  private void basketball(
      JSONObject root, Metric metric, List<Page> pages, Map<String, Row> clubs, int edition)
      throws JSONException, IOException {
    List<Row> rows = new ArrayList<>();
    for (NbaLeaders.Line line : NbaLeaders.parse(root, metric, edition, clubs)) {
      JSONObject athlete = line.athlete;
      String id = athlete.optString("teamId");
      if (id.isEmpty()) id = obj(athlete, "team").optString("id");
      Row matched = clubs == null ? null : clubs.get(id);
      if (clubs != null && matched == null) continue;
      Match.Team club =
          matched != null ? matched.team : team(League.NBA, obj(athlete, "team"), id, edition);
      String name = PlayerNames.full(athlete);
      Match.Player player =
          athlete.optString("id").matches("[0-9]{1,16}")
              ? names.player(League.NBA, athlete, "", "", new String[0])
              : new Match.Player(
                  "", name, PlayerNames.compact(athlete, name), "", "", "", new String[0]);
      player = PlayerNames.at(League.NBA, player, edition, 0);
      Row row = new Row(line.rank, club, player.en, line.cells, player);
      row.required = line.required;
      row.alternate = line.alternate;
      rows.add(row);
    }
    if (root.getJSONArray("athletes").length() > 0 && rows.isEmpty())
      throw new IOException("No verified NBA player rows");
    paginate(pages, "", rows);
  }
}
