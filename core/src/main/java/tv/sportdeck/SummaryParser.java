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
    return parse(m, data, System.currentTimeMillis());
  }

  Detail parse(Match m, byte[] data, long fetched) throws IOException {
    try {
      JSONObject root = new JSONObject(new String(data, "UTF-8"));
      JSONObject header = obj(root, "header"), box = obj(root, "boxscore");
      if (!m.id.equals(header.optString("id", first(header, "competitions").optString("id"))))
        throw new IOException("Mismatched event");
      Detail result = new Detail(m.key, fetched, m.state);
      for (int i = 0; i < 2; i++) {
        String id = m.team(i).id;
        Side s = result.sides[i];
        s.honors = names.get("honors." + m.league.sport() + "." + id, 1, "");
        s.stats = stats(find(box, "teams", id), "statistics");
        if (m.state == State.PRE) {
          preview(root, m, s, id);
          JSONObject entries = find(root, "rosters", id);
          if (!m.nba()) s.formation = entries.optString("formation");
          for (JSONObject row : list(entries, "roster"))
            if (row.optBoolean("starter"))
              s.starters.add(player(m, row, values(stats(row, "stats"), m.nba() ? NBA : FOOT)));
        } else if (m.nba()) basketballPlayers(find(box, "players", id), m, s);
        else {
          lineup(find(root, "rosters", id), m, s);
        }
        if (!m.nba() && s.starters.size() == 11) s.lineup = new Formation.Layout(s);
      }
      if (m.nba()) plays(root, m, result);
      else {
        events(root, m, result);
        if (m.live() || m.state == State.FINAL) {
          List<JSONObject> log = list(root, "keyEvents");
          for (int i = 0; i < 2; i++) {
            String id = m.team(i).id;
            FieldList.read(find(root, "rosters", id), log, id, result.sides[i]);
            result.sides[i].appearances.incidents(log, id);
          }
        }
      }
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
    return PlayerNames.at(
        m.league,
        names.player(
            m.league,
            a,
            p.optString("jersey", a.optString("jersey", "")),
            obj(p, "position")
                .optString("abbreviation", obj(a, "position").optString("abbreviation")),
            stats),
        m.context.year,
        m.start);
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
      boolean played = starter || num(metrics.get("appearances")) > 0 || row.optBoolean("subbedIn");
      String minutes = metrics.get("minutesPlayed");
      s.appearances.record(
          row,
          played,
          row.optBoolean("didNotPlay") || row.has("subbedIn") && row.has("starter") && !played,
          minutes == null ? metrics.get("minutes") : minutes);
      if (!played) continue;
      Player p = player(m, row, values(metrics, FOOT));
      if (starter) s.starters.add(p);
      s.players.add(p);
    }
    s.appearances.complete(roster, s.starters.size(), 11);
    Collections.sort(s.players, (a, b) -> Integer.compare(impact(b), impact(a)));
  }

  private void basketballPlayers(JSONObject roster, Match m, Side s) {
    for (JSONObject group : list(roster, "statistics")) {
      JSONArray keys = group.optJSONArray("keys");
      if (keys == null) continue;
      for (JSONObject row : list(group, "athletes")) {
        JSONArray line = row.optJSONArray("stats");
        if (line == null || line.length() == 0 || row.optBoolean("didNotPlay")) {
          s.appearances.record(row, false, row.optBoolean("didNotPlay"), null);
          continue;
        }
        Map<String, String> stats = new HashMap<>();
        for (int j = 0; j < keys.length(); j++)
          stats.put(keys.optString(j), line.optString(j, "–"));
        String minutes = stats.get("minutes");
        s.appearances.record(
            row,
            row.optBoolean("starter")
                || minutes != null
                    && minutes.matches("[0-9]{1,3}(:[0-5][0-9])?")
                    && !minutes.matches("[0:]+"),
            false,
            minutes);
        Player p = player(m, row, values(stats, NBA));
        s.players.add(p);
        if (row.optBoolean("starter")) s.starters.add(p);
      }
    }
    s.appearances.complete(roster, s.starters.size(), 5);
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
      if (row.optBoolean("shootout") || obj(row, "period").optInt("number") == 5) continue;
      int side = side(m, row);
      if (side < 0) continue;
      boolean goal =
          row.has("scoringPlay")
              ? row.optBoolean("scoringPlay")
              : kind.equals("Goal")
                  || kind.startsWith("Goal - ")
                  || kind.equals("Own Goal")
                  || kind.equals("Penalty - Scored");
      if (!goal
          && !kind.contains("Card")
          && !kind.startsWith("Penalty")
          && !kind.equals("Substitution")
          && !kind.startsWith("Shot ")) continue;
      JSONObject athlete = obj(first(row, "participants"), "athlete");
      String name = PlayerNames.full(athlete);
      String time = obj(row, "clock").optString("displayValue").replace("'", "′");
      d.events.add(
          new Moment(
              ADDED_TIME.matcher(time).replaceFirst("$1+$2′"),
              side,
              kind,
              name,
              row.optString("id"),
              goal,
              clockOrder(row)));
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
      if (side < 0 || !p.optBoolean("shootingPlay") || (attempt != 2 && attempt != 3)) continue;
      if ("Heave Jump Shot".equals(obj(p, "type").optString("text"))) {
        d.sides[side].heaves++;
        continue;
      }
      JSONObject xy = obj(p, "coordinate");
      double x = xy.optDouble("x", Double.NaN), y = xy.optDouble("y", Double.NaN);
      if (x >= 0 && x <= 50 && y >= -6 && y <= 90)
        d.sides[side].shots.add(
            new Shot(x, y, made, obj(first(p, "participants"), "athlete").optString("id"), period));
      else d.sides[side].missingLocations++;
    }
    for (Side team : d.sides) verifyShots(team);
    Collections.sort(d.lead, (a, b) -> Integer.compare(a[0], b[0]));
  }

  // Keep every located attempt on the team chart. A player breakdown needs corroboration.
  static void verifyShots(Side team) {
    Map<String, int[]> room = new HashMap<>();
    for (Player player : team.players) {
      if (player.id.isEmpty() || player.stats.length <= 3) continue;
      String fg = player.stats[3];
      if (fg == null || !fg.matches("[0-9]{1,3}[-–/][0-9]{1,3}")) continue;
      String[] pair = fg.split("[-–/]");
      int made = Integer.parseInt(pair[0]), total = Integer.parseInt(pair[1]);
      if (total >= made) room.put(player.id, new int[] {total - made, made});
    }
    for (Shot shot : team.shots) {
      int[] fg = room.get(shot.player);
      if (fg != null && shot.period > 0) fg[shot.made ? 1 : 0]--;
    }
    for (int i = 0; i < team.shots.size(); i++) {
      Shot shot = team.shots.get(i);
      int[] fg = room.get(shot.player);
      if (fg == null || shot.period <= 0 || fg[0] < 0 || fg[1] < 0)
        team.shots.set(i, new Shot(shot.x, shot.y, shot.made, "", shot.period));
    }
  }
}
