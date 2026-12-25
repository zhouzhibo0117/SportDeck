package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.util.*;
import org.json.JSONObject;

/**
 * Some old cup records still say scheduled after both the scoring log and the next draw were
 * published.
 */
final class ArchiveScore {
  private final Map<String, JSONObject> stale = new HashMap<>();

  void collect(League league, JSONObject root, int year) {
    if (!league.knockoutOnly()) return;
    long cutoff = System.currentTimeMillis() - 7 * 86400000L;
    for (JSONObject e : list(root, "events")) {
      if (obj(e, "season").optInt("year") != year - 1) continue;
      JSONObject c = first(e, "competitions");
      if (!"STATUS_SCHEDULED".equals(obj(obj(c, "status"), "type").optString("name"))
          || c.has("leg")
          || c.has("series")
          || Dates.parse(e.optString("date")) >= cutoff) continue;
      if (c.optJSONArray("details") != null) stale.put(e.optString("id"), c);
    }
  }

  void reconcile(EspnFeed feed, Explorer.Data data) {
    if (stale.isEmpty()) return;
    for (int i = 0; i < data.games.size(); i++) {
      Match m = data.games.get(i);
      JSONObject c = stale.get(m.id);
      if (c == null || m.state != Match.State.PRE) continue;
      Match result = confirmed(feed, m, c, data.games);
      if (result == null) data.partial = true;
      else data.games.set(i, result);
    }
  }

  private static Match confirmed(EspnFeed feed, Match m, JSONObject c, List<Match> games) {
    Match.Team home = null, away = null;
    String winner = m.context.advancing;
    if (winner.isEmpty()) return null;
    for (JSONObject team : list(c, "competitors")) {
      String id = obj(team, "team").optString("id");
      if (!team.has("winner") || team.optBoolean("winner") != winner.equals(id)) return null;
      if (id.equals(m.home.id)) home = feed.team(m.league, team, Match.State.FINAL);
      if (id.equals(m.away.id)) away = feed.team(m.league, team, Match.State.FINAL);
    }
    if (home == null
        || away == null
        || home.score < 0
        || away.score < 0
        || home.score == away.score
        || !(home.score > away.score ? home : away).id.equals(winner)) return null;
    int a = 0, b = 0;
    for (String goal : m.context.goals) {
      if (goal.startsWith(home.id + "/")) a++;
      if (goal.startsWith(away.id + "/")) b++;
    }
    if (a != home.score || b != away.score) return null;
    String loser = winner.equals(home.id) ? away.id : home.id;
    boolean present = false;
    for (Match later : games) {
      if (later.start <= m.start
          || later.league != m.league
          || later.context.year != m.context.year
          || later.context.stage.equals(m.context.stage)) continue;
      if (later.home.id.equals(loser) || later.away.id.equals(loser)) return null;
      if (later.home.id.equals(winner) || later.away.id.equals(winner)) present = true;
    }
    if (!present) return null;
    return new Match(
        m.league,
        m.id,
        m.start,
        Match.State.FINAL,
        "STATUS_FULL_TIME",
        "",
        m.period,
        home,
        away,
        m.venue,
        m.background,
        m.logo,
        m.darkLogo,
        m.context);
  }
}
