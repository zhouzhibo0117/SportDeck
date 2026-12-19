package tv.sportdeck;

import java.io.*;
import java.util.*;

/** Small locale and source index. Unknown names stay in the provider's original spelling. */
public final class Catalog {
  private final Map<String, String[]> rows = new HashMap<>();
  private final Map<String, Geography.City> bases = new HashMap<>();

  Geography.City base(League league, Match.Team team) {
    return team == null || league == null || (league.groups() && league != League.CLUB_WORLD)
        ? null
        : bases.get(league.sport() + "." + team.id);
  }

  public Catalog(InputStream source) throws IOException {
    try (BufferedReader r = new BufferedReader(new InputStreamReader(source, "UTF-8"))) {
      String line;
      while ((line = r.readLine()) != null) {
        String[] fields = line.split("\\t", -1);
        if (fields.length > 1) rows.put(fields[0], fields);
        if (fields[0].startsWith("base.")) {
          Geography.City city = Geography.City.lookup(this, fields[0]);
          if (city != null) bases.put(fields[0].substring(5), city);
          rows.remove(fields[0]);
        }
      }
    }
  }

  /** Only provider identifiers ship in the UEFA index. Fetch the JPEG when it becomes visible. */
  String portrait(League league, String id) {
    if (!id.matches("[0-9]{1,16}")) return "";
    if (league.basketball())
      return "https://a.espncdn.com/i/headshots/nba/players/full/" + id + ".png";
    String[] row = rows.get("u." + id);
    return row == null || row.length != 3
        ? ""
        : "https://img.uefa.com/imgml/TP/players/" + row[1] + "/2027/324x324/" + row[2] + ".jpg";
  }

  Match.Player player(
      League l, org.json.JSONObject a, String number, String position, String[] stats) {
    String id = a.optString("id"), name = PlayerNames.full(a);
    if (name.isEmpty()) name = "–";
    String supplied = EspnFeed.obj(a, "headshot").optString("href");
    return player(l, id, name, PlayerNames.compact(a, name), number, position, supplied, stats);
  }

  Match.Player player(
      League l,
      String id,
      String name,
      String shortName,
      String number,
      String position,
      String supplied,
      String[] stats) {
    String indexed = portrait(l, id), legacy = get("p." + l.sport() + "." + id, 2, "");
    String first = !supplied.isEmpty() ? supplied : !legacy.isEmpty() ? legacy : indexed;
    String second =
        !indexed.isEmpty() && !first.equals(indexed)
            ? indexed
            : !first.equals(legacy) ? legacy : "";
    return new Match.Player(id, name, shortName, number, position, first, second, stats);
  }

  String searchText(String text) {
    String query = Subject.fold(text);
    if (query.length() < 2) return text;
    String found = "";
    for (String[] row : rows.values()) {
      if (row.length < 3 || (!row[0].startsWith("nba.") && !row[0].startsWith("soccer."))) continue;
      if (!query.equals(Subject.fold(row[1]))) continue;
      if (!found.isEmpty() && !found.equals(row[2])) return text;
      found = row[2];
    }
    return found.isEmpty() ? text : found;
  }

  public String get(String key, int column, String fallback) {
    String[] row = rows.get(key);
    return row == null || column >= row.length || row[column].isEmpty() || row[column].equals("-")
        ? fallback
        : row[column];
  }
}
