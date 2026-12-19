package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;
import static tv.sportdeck.Match.*;

import java.io.IOException;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** Join by team ID, never by response order. The NBA box score is often away-first. */
public final class SummaryParser {
  private final Catalog names;
  private static final String[] FOOT = {
    "totalGoals",
    "goalAssists",
    "totalShots",
    "shotsOnTarget",
    "foulsSuffered",
    "foulsCommitted",
    "yellowCards",
    "redCards",
    "saves"
  };
  private static final String[] NBA = {
    "points",
    "rebounds",
    "assists",
    "fieldGoalsMade-fieldGoalsAttempted",
    "threePointFieldGoalsMade-threePointFieldGoalsAttempted",
    "plusMinus",
    "minutes",
    "steals",
    "blocks",
    "turnovers",
    "freeThrowsMade-freeThrowsAttempted",
    "fouls"
  };

  public SummaryParser(Catalog names) {
    this.names = names;
  }

  public Detail parse(Match m, byte[] data) throws IOException {
    try {
      JSONObject root = new JSONObject(new String(data, "UTF-8"));
      JSONObject header = obj(root, "header"), box = obj(root, "boxscore");
      if (!m.id.equals(header.optString("id", first(header, "competitions").optString("id"))))
        throw new IOException("Mismatched event");
      Detail result = new Detail(m.key, System.currentTimeMillis());
      for (int i = 0; i < 2; i++) {
        String id = m.team(i).id;
        Side s = result.sides[i];
        s.honors = names.get("honors." + m.league.sport() + "." + id, 1, "");
        s.stats = stats(find(box, "teams", id), "statistics");
        if (m.state == State.PRE) {
          preview(root, m, s, id);
          JSONObject entries = find(root, "rosters", id);
          for (JSONObject row : list(entries, "roster"))
            if (row.optBoolean("starter"))
              s.starters.add(player(m, row, values(stats(row, "stats"), m.nba() ? NBA : FOOT)));
        } else if (m.nba()) basketballPlayers(find(box, "players", id), m, s);
        else lineup(find(root, "rosters", id), m, s);
      }
      if (m.nba()) plays(root, m, result);
      else events(root, m, result);
      result.analysis.parse(root, m, result);
      return result;
    } catch (JSONException e) {
      throw new IOException("Invalid game summary", e);
    }
  }

  private static JSONObject find(JSONObject root, String array, String id) {
    for (JSONObject row : list(root, array))
      if (id.equals(obj(row, "team").optString("id"))) return row;
    return new JSONObject();
  }

  private Player player(Match m, JSONObject p, String[] stats) {
    JSONObject a = obj(p, "athlete");
    return names.player(
        m.league,
        a,
        p.optString("jersey", a.optString("jersey", "")),
        obj(p, "position").optString("abbreviation", obj(a, "position").optString("abbreviation")),
        stats);
  }

  private void preview(JSONObject root, Match m, Side side, String id) {
    for (JSONObject g : list(find(root, "lastFiveGames", id), "events")) {
      String a = g.optString("homeTeamScore", "–"), b = g.optString("awayTeamScore", "–");
      side.recent.add(
          new String[] {
            g.optString("gameResult"),
            obj(g, "opponent").optString("abbreviation"),
            id.equals(g.optString("homeTeamId")) ? a + "–" + b : b + "–" + a
          });
      if (side.recent.size() == 5) break;
    }
    for (JSONObject metric : list(find(root, "leaders", id), "leaders")) {
      if (!metric.optString("name").equals(m.nba() ? "pointsPerGame" : "goalsLeaders")) continue;
      JSONObject lead = first(metric, "leaders");
      if (!lead.has("athlete")) continue;
      String value = lead.optString("displayValue", "–");
      side.players.add(
          player(m, lead, new String[] {value.substring(value.lastIndexOf(':') + 1).trim()}));
      break;
    }
  }

  private static String[] values(Map<String, String> stats, String[] keys) {
    String[] out = new String[keys.length];
    for (int i = 0; i < out.length; i++) {
      String v = stats.get(keys[i]);
      out[i] = v == null || v.isEmpty() ? "–" : v;
    }
    return out;
  }

  private static int num(String n) {
    try {
      return Integer.parseInt(n);
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  private static int impact(Player p) {
    return num(p.stats[0]) * 10000 + num(p.stats[1]) * 1000 + num(p.stats[2]) * 10;
  }

  private void lineup(JSONObject roster, Match m, Side s) {
    s.formation = roster.optString("formation");
    for (JSONObject row : list(roster, "roster")) {
      Map<String, String> metrics = stats(row, "stats");
      boolean starter = row.optBoolean("starter");
      if (!starter && num(metrics.get("appearances")) == 0 && !row.optBoolean("subbedIn")) continue;
      Player p = player(m, row, values(metrics, FOOT));
      if (starter) s.starters.add(p);
      s.players.add(p);
    }
    Collections.sort(s.players, (a, b) -> Integer.compare(impact(b), impact(a)));
  }

  private void basketballPlayers(JSONObject roster, Match m, Side s) {
    for (JSONObject group : list(roster, "statistics")) {
      JSONArray keys = group.optJSONArray("keys");
      if (keys == null) continue;
      for (JSONObject row : list(group, "athletes")) {
        JSONArray line = row.optJSONArray("stats");
        if (line == null || line.length() == 0 || row.optBoolean("didNotPlay")) continue;
        Map<String, String> stats = new HashMap<>();
        for (int j = 0; j < keys.length(); j++)
          stats.put(keys.optString(j), line.optString(j, "–"));
        Player p = player(m, row, values(stats, NBA));
        s.players.add(p);
        if (row.optBoolean("starter")) s.starters.add(p);
      }
    }
    Collections.sort(s.players, (a, b) -> Integer.compare(num(b.stats[0]), num(a.stats[0])));
  }

  static int side(Match m, JSONObject event) {
    JSONObject team = obj(event, "team");
    String id = team.optString("id"), name = team.optString("displayName");
    if (!id.isEmpty()) return id.equals(m.home.id) ? 0 : id.equals(m.away.id) ? 1 : -1;
    return name.equals(m.home.en) ? 0 : name.equals(m.away.en) ? 1 : -1;
  }

  private static final Pattern ADDED_TIME =
      Pattern.compile("(\\d{1,3})['′]?\\s*\\+\\s*(\\d{1,3})['′]?");

  // ESPN freezes the seconds at the end of each period. Added minutes belong to that
  // period, so even 45+10 must precede the first event of the second half.
  static long clockOrder(JSONObject row) {
    JSONObject clock = obj(row, "clock");
    String label = clock.optString("displayValue");
    Matcher added = ADDED_TIME.matcher(label);
    if (added.matches())
      return Long.parseLong(added.group(1)) * 60_000L + Long.parseLong(added.group(2));
    return clock.optLong("value", 0) * 1000L;
  }

  private void events(JSONObject root, Match m, Detail d) {
    // Commentary has shot events which the summary feed omits. Merge without duplicating goals.
    List<JSONObject> rows = list(root, "keyEvents");
    Set<String> seen = new HashSet<>();
    for (JSONObject row : rows) seen.add(row.optString("id"));
    for (JSONObject entry : list(root, "commentary")) {
      JSONObject play = obj(entry, "play");
      if (obj(play, "type").optString("text").startsWith("Shot ") && seen.add(play.optString("id")))
        rows.add(play);
    }
    Collections.sort(rows, (a, b) -> Long.compare(clockOrder(b), clockOrder(a)));
    for (JSONObject row : rows) {
      String kind = obj(row, "type").optString("text");
      if (row.optBoolean("shootout")) continue;
      int side = side(m, row);
      if (side < 0) continue;
      if (!row.optBoolean("scoringPlay")
          && !kind.contains("Card")
          && !kind.startsWith("Penalty")
          && !kind.equals("Substitution")
          && !kind.equals("Goal")
          && !kind.startsWith("Shot ")) continue;
      JSONObject athlete = obj(first(row, "participants"), "athlete");
      String name = PlayerNames.full(athlete);
      String time = obj(row, "clock").optString("displayValue").replace("'", "′");
      d.events.add(new Moment(ADDED_TIME.matcher(time).replaceFirst("$1+$2′"), side, kind, name));
    }
  }

  private static void plays(JSONObject root, Match m, Detail d) {
    Set<String> seen = new HashSet<>();
    for (JSONObject p : list(root, "plays")) {
      String id = p.optString("id");
      if (!id.isEmpty() && !seen.add(id)) continue;
      int period = obj(p, "period").optInt("number");
      boolean made = p.optBoolean("scoringPlay");
      if (made && period > 0 && p.has("homeScore") && p.has("awayScore")) {
        String time = obj(p, "clock").optString("displayValue");
        int remaining = GameClock.remaining(time, period);
        if (remaining >= 0 && p.optInt("homeScore", -1) >= 0 && p.optInt("awayScore", -1) >= 0)
          d.lead.add(
              new int[] {
                GameClock.end(period) - remaining, p.optInt("homeScore") - p.optInt("awayScore")
              });
      }
      int side = side(m, p), attempt = p.optInt("pointsAttempted");
      if (side < 0
          || !p.optBoolean("shootingPlay")
          || (attempt != 2 && attempt != 3)
          || "Heave Jump Shot".equals(obj(p, "type").optString("text"))) continue;
      JSONObject xy = obj(p, "coordinate");
      double x = xy.optDouble("x", Double.NaN), y = xy.optDouble("y", Double.NaN);
      if (x >= 0 && x <= 50 && y >= -6 && y <= 90) d.sides[side].shots.add(new Shot(x, y, made));
    }
    Collections.sort(d.lead, (a, b) -> Integer.compare(a[0], b[0]));
  }
}
