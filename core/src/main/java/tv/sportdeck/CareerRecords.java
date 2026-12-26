package tv.sportdeck;

import static tv.sportdeck.Archive.*;
import static tv.sportdeck.EspnFeed.*;

import java.util.*;
import org.json.*;

/**
 * ESPN supplies two separate regular-season tables. A traded player can have multiple stints plus a
 * combined row. Never join by array position or sum the rows to get a career total.
 */
final class CareerRecords {
  static List<Season> parse(JSONObject root, League league, Catalog names) {
    List<Season> out = new ArrayList<>();
    boolean nba = league.basketball();
    CareerRecords statsBySeason = nba ? new CareerRecords(root) : null;
    if (nba && !statsBySeason.regular()) return out;
    String[] keys =
        nba
            ? new String[] {"GP", "MIN", "PTS", "REB", "AST", "STL", "BLK", "FG%"}
            : new String[] {"STRT", "G", "A", "SHOT", "SOG", "FC", "YC", "RC"};
    for (JSONObject category : list(root, "categories")) {
      if (nba && !"averages".equals(field(category, "name"))) continue;
      JSONArray labels = category.optJSONArray("labels");
      if (labels == null) continue;
      Map<String, Integer> positions = new HashMap<>();
      for (int i = 0; i < labels.length(); i++) positions.put(labels.optString(i), i);
      if (!positions.containsKey(nba ? "GP" : "STRT")) continue;
      for (JSONObject row : list(category, "statistics")) {
        JSONObject season = obj(row, "season");
        int year = season.optInt("year", 0);
        JSONArray stats = row.optJSONArray("stats");
        if (year < 1850 || stats == null || stats.length() == 0) continue;
        JSONObject side = obj(obj(root, "teams"), field(row, "teamSlug"));
        String team = field(side, "displayName");
        String teamId = field(row, "teamId");
        String nested = field(side, "id");
        if (teamId.isEmpty()) teamId = nested;
        else if (!nested.isEmpty() && !nested.equals(teamId)) continue;
        if (team.isEmpty()) team = field(row, "teamSlug").replace('_', ' ');
        String zh = names.get(league.sport() + "." + teamId, 1, team);
        if (nba) {
          Match.Team club = HistoricalTeams.season(Subject.team(teamId, team, zh, "", ""), year);
          team = club.en;
          zh = club.zh;
        }
        String[] cells = new String[keys.length];
        for (int i = 0; i < cells.length; i++) {
          Integer n = positions.get(keys[i]);
          String v = n == null || stats.isNull(n) ? "" : stats.optString(n);
          cells[i] = v.isEmpty() ? "–" : v;
        }
        String label = field(season, "displayName");
        if (label.isEmpty()) label = String.valueOf(year);
        String competition = nba ? "nba" : field(row, "leagueSlug");
        out.add(
            new Season(
                year,
                label,
                team,
                zh,
                competition,
                cells,
                false,
                false,
                nba ? Side.CLUB : side(names, teamId, field(side, "logo"), competition)));
        if (nba) statsBySeason.attach(row, out.get(out.size() - 1));
      }
      break;
    }
    Collections.sort(out, (a, b) -> Integer.compare(b.year, a.year));
    if (nba) statsBySeason.finish(out);
    return out;
  }

  private static final String[] COLUMNS = {"GP", "MIN", "PTS", "REB", "AST", "STL", "BLK", "FG%"};
  private final Map<String, JSONArray> totals = new HashMap<>();
  private final Map<String, Integer> avg = new HashMap<>(), sum = new HashMap<>();
  private JSONArray careerAvg, careerTotal;
  private boolean regular = true;

  private CareerRecords(JSONObject root) {
    for (JSONObject filter : list(root, "filters")) {
      String key = field(filter, "name"), value = field(filter, "value");
      if (key.equals("league") && !value.equals("nba")
          || key.equals("seasontype") && !value.equals("2")) regular = false;
    }
    for (JSONObject group : list(root, "categories")) {
      String name = field(group, "name");
      boolean cumulative = name.equals("totals");
      if (!cumulative && !name.equals("averages")) continue;
      JSONArray header = group.optJSONArray("labels");
      if (header == null) continue;
      Map<String, Integer> columns = cumulative ? sum : avg;
      for (int i = 0; i < header.length(); i++) columns.put(header.optString(i), i);
      if (cumulative) {
        careerTotal = group.optJSONArray("totals");
        for (JSONObject row : list(group, "statistics")) {
          String key = key(row);
          if (!key.isEmpty())
            totals.put(key, totals.containsKey(key) ? null : row.optJSONArray("stats"));
        }
      } else careerAvg = group.optJSONArray("totals");
    }
  }

  private static boolean combined(JSONObject row) {
    return field(row, "teamId").isEmpty()
        && field(row, "teamSlug").matches("[0-9]{4}-[0-9]{2,4} +Totals");
  }

  private static String key(JSONObject row) {
    String id = field(row, "teamId");
    if (id.isEmpty() && !combined(row)) return "";
    return obj(row, "season").optInt("year") + "/" + id + "/" + field(row, "teamSlug");
  }

  private static String get(JSONArray cells, Map<String, Integer> columns, String key) {
    Integer i = columns.get(key);
    if (cells == null || i == null || cells.isNull(i)) return "–";
    String n = cells.optString(i).trim().replaceFirst("^([0-9]{1,3}),([0-9]{3})$", "$1$2");
    boolean ratio = key.equals("FG%");
    if (!n.matches("[0-9]{1,6}([.][0-9]{1,4})?") || ratio && Double.parseDouble(n) > 100)
      return "–";
    return n;
  }

  private String[] values(JSONArray averages, JSONArray counts, boolean cumulative) {
    String[] result = new String[COLUMNS.length];
    boolean any = false;
    for (int i = 0; i < result.length; i++) {
      String column = cumulative && i == 1 ? "GS" : COLUMNS[i];
      String value = cumulative && i >= 2 ? get(counts, sum, column) : get(averages, avg, column);
      if (cumulative && i >= 2 && i < 7) {
        if (!value.matches("[0-9]+")) value = "–";
        else any = true;
      }
      result[i] = value;
    }
    return cumulative && !any ? null : result;
  }

  boolean regular() {
    return regular;
  }

  void attach(JSONObject source, Season row) {
    String[] result = values(source.optJSONArray("stats"), totals.get(key(source)), true);
    if (result != null) row.cumulative = copy(row, result);
  }

  private Season copy(Season row, String[] cells) {
    return new Season(
        row.year,
        row.label,
        row.team,
        row.zh,
        row.competition,
        cells,
        row.complete,
        row.active,
        row.side);
  }

  void finish(List<Season> rows) {
    Set<Integer> merged = new HashSet<>();
    for (Season row : rows)
      if (row.team.matches("[0-9]{4}-[0-9]{2,4} +Totals")) merged.add(row.year);
    if (!merged.isEmpty()) {
      for (ListIterator<Season> it = rows.listIterator(); it.hasNext(); ) {
        Season row = it.next();
        if (!merged.contains(row.year)) continue;
        if (!row.team.matches("[0-9]{4}-[0-9]{2,4} +Totals")) {
          it.remove();
          continue;
        }
        Season full =
            new Season(
                row.year,
                row.label,
                "Multiple teams",
                "多队合计",
                "nba",
                row.values,
                false,
                false,
                Side.CLUB);
        full.cumulative = row.cumulative == null ? null : copy(full, row.cumulative.values);
        it.set(full);
      }
    }
    if (careerAvg == null || rows.isEmpty()) return;
    Season first = rows.get(0);
    first.career = values(careerAvg, careerTotal, false);
    first.careerTotals = values(careerAvg, careerTotal, true);
  }
}
