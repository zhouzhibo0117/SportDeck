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
  private static final String[] NBA_PLAYER = {
    "gamesPlayed", "avgPoints", "avgRebounds", "avgAssists", "avgSteals", "avgBlocks"
  };
  private static final Pattern GAMES = Pattern.compile("(?i)(?:matches|games|M)\\s*:\\s*(\\d+)");
  private static final Pattern SEASON = Pattern.compile("(?<![0-9])[0-9]{4}(?:-[0-9]{2,4})?");

  RankingParser(Catalog names) {
    this.names = names;
  }

  Rankings parse(League league, Metric metric, byte[] data) throws IOException {
    if (!Metric.forLeague(league).contains(metric)) throw new IOException("Wrong ranking category");
    try {
      JSONObject root = new JSONObject(new String(data, "UTF-8"));
      String slug = obj(root, "league").optString("slug");
      if (!slug.isEmpty() && !league.key.equals(slug)) throw new IOException("Mismatched league");
      List<Page> pages = new ArrayList<>();
      boolean nbaPlayers = league.basketball() && metric != Metric.TABLE;
      JSONObject season = obj(root, nbaPlayers ? "requestedSeason" : "season");
      Matcher name = SEASON.matcher(season.optString("displayName"));
      String label = name.find() ? name.group() : season.optString("year");
      if (metric == Metric.TABLE) tables(league, root, pages);
      else if (nbaPlayers) basketball(root, metric, pages);
      else football(root, league, metric, pages);
      return new Rankings(league, metric, label, pages);
    } catch (JSONException ex) {
      throw new IOException("Invalid ranking payload", ex);
    }
  }

  private Match.Team team(League league, JSONObject t, String teamId) {
    String id = t.optString("id", teamId);
    String fallback = league.basketball() ? names.get("nba." + id, 2, "–") : "–";
    String en = t.optString("displayName", t.optString("name", fallback));
    String logo = names.badge(league, id, t);
    String code = league.basketball() ? names.get("nba." + id, 3, "") : "";
    String abbreviation = t.optString("abbreviation");
    if (abbreviation.isEmpty()) abbreviation = code.isEmpty() ? "–" : code.toUpperCase(Locale.US);
    return new Match.Team(
        id,
        en,
        names.get(league.sport() + "." + id, 1, en),
        t.optString("shortDisplayName", en),
        abbreviation,
        logo,
        "",
        color(t.optString("color")),
        -1,
        -1,
        Collections.emptyList(),
        Collections.emptyMap());
  }

  private static String[] cells(Map<String, String> source, String[] keys) {
    String[] line = new String[keys.length];
    for (int i = 0; i < keys.length; i++) {
      String value = source.get(keys[i]);
      line[i] = value == null || value.isEmpty() || value.equals("null") ? "–" : value;
    }
    return line;
  }

  private void tables(League league, JSONObject root, List<Page> pages)
      throws JSONException, IOException {
    root.getJSONArray("children");
    for (JSONObject group : list(root, "children")) {
      JSONObject table = obj(group, "standings");
      List<Row> rows = new ArrayList<>();
      Set<String> seen = new HashSet<>();
      for (JSONObject entry : list(table, "entries")) {
        Match.Team team = team(league, obj(entry, "team"), "");
        if (team.id.isEmpty() || !seen.add(team.id)) continue;
        Map<String, String> values = stats(entry, "stats");
        String order = values.get(league.basketball() ? "playoffSeed" : "rank");
        int rank = order != null && order.matches("[1-9][0-9]{0,3}") ? Integer.parseInt(order) : 0;
        Row line =
            new Row(rank, team, "", cells(values, league.basketball() ? NBA_KEYS : FOOT_KEYS));
        String source = obj(entry, "note").optString("description", "").toLowerCase(Locale.US);
        if (source.contains("relegation")) line.zone = "REL";
        else if (source.contains("champions league")) line.zone = "UCL";
        else if (source.contains("europa league")) line.zone = "UEL";
        else if (source.contains("conference league")) line.zone = "UECL";
        rows.add(line);
      }
      if (!list(table, "entries").isEmpty() && rows.isEmpty())
        throw new IOException("Malformed standings");
      Collections.sort(
          rows,
          (a, b) ->
              Integer.compare(
                  a.rank == 0 ? Integer.MAX_VALUE : a.rank,
                  b.rank == 0 ? Integer.MAX_VALUE : b.rank));
      String title = group.optString("name");
      if (!league.groups()
          && league != League.MLS
          && !league.basketball()
          && !title.equals("League Phase")) title = "";
      paginate(pages, title, rows);
    }
  }

  private void football(JSONObject root, League league, Metric metric, List<Page> pages)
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
        rows.add(
            new Row(
                rank,
                team(league, obj(a, "team"), ""),
                name,
                cells,
                names.player(league, a, "", "", new String[0])));
      }
      paginate(pages, "", rows);
      break;
    }
  }

  private void basketball(JSONObject root, Metric metric, List<Page> pages)
      throws JSONException, IOException {
    root.getJSONArray("athletes");
    Map<String, JSONArray> columns = new HashMap<>();
    for (JSONObject col : list(root, "categories"))
      columns.put(col.optString("name"), col.optJSONArray("names"));
    List<Row> rows = new ArrayList<>();
    String sort = metric.field.substring(metric.field.indexOf('.') + 1);
    double previous = Double.POSITIVE_INFINITY;
    int rank = 0;
    for (JSONObject item : list(root, "athletes")) {
      JSONObject a = obj(item, "athlete");
      String name = PlayerNames.full(a);
      if (name.isEmpty()) continue;
      Map<String, String> values = new HashMap<>();
      double score = Double.NaN;
      for (JSONObject category : list(item, "categories")) {
        JSONArray keys = columns.get(category.optString("name")),
            totals = category.optJSONArray("totals"),
            raw = category.optJSONArray("values");
        if (keys == null || totals == null) continue;
        for (int i = 0; i < keys.length(); i++) {
          String key = keys.optString(i);
          values.put(key, totals.optString(i, "–"));
          if (sort.equals(key))
            score = raw == null ? totals.optDouble(i, Double.NaN) : raw.optDouble(i, Double.NaN);
        }
      }
      if (Double.isNaN(score)) continue;
      if (score > previous + 0.000001) throw new IOException("Unexpected player ranking order");
      if (score != previous) rank = rows.size() + 1;
      previous = score;
      rows.add(
          new Row(
              rank,
              team(League.NBA, obj(a, "team"), a.optString("teamId")),
              name,
              cells(values, NBA_PLAYER),
              names.player(League.NBA, a, "", "", new String[0])));
    }
    if (root.getJSONArray("athletes").length() > 0 && rows.isEmpty())
      throw new IOException("Missing player ranking columns");
    paginate(pages, "", rows);
  }
}
