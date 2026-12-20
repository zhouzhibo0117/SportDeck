package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.util.*;
import org.json.JSONObject;

/** Publish a live XI only when both the roster and the substitution log agree. */
final class FieldList {
  private FieldList() {}

  static void read(JSONObject roster, List<JSONObject> log, String teamId, Match.Side side) {
    if (side.starters.size() != 11 || log.isEmpty()) return;
    Map<String, Match.Player> known = new LinkedHashMap<>();
    Set<String> playing = new LinkedHashSet<>(), entered = new HashSet<>(), left = new HashSet<>();
    Map<String, String> changes = new LinkedHashMap<>();
    for (Match.Player p : side.players) if (p.id.isEmpty() || known.put(p.id, p) != null) return;
    for (Match.Player p : side.starters) if (!playing.add(p.id)) return;
    for (JSONObject p : list(roster, "roster")) {
      String id = obj(p, "athlete").optString("id");
      if (p.optBoolean("subbedIn")) entered.add(id);
      if (p.optBoolean("subbedOut")) left.add(id);
    }
    if (entered.isEmpty() || entered.size() != left.size()) return;
    int reds = 0;
    List<JSONObject> ordered = new ArrayList<>(log);
    Collections.sort(
        ordered,
        (a, b) ->
            Integer.compare(obj(a, "clock").optInt("value"), obj(b, "clock").optInt("value")));
    for (JSONObject event : ordered) {
      String kind = obj(event, "type").optString("text");
      boolean card = kind.contains("Red Card") || kind.contains("Second Yellow");
      if (!card && !kind.equals("Substitution")) continue;
      String team = obj(event, "team").optString("id");
      if (team.isEmpty()) return;
      if (!team.equals(teamId)) continue;
      String time = obj(event, "clock").optString("displayValue");
      if (time.isEmpty()) return;
      List<JSONObject> ids = list(event, "participants");
      if (ids.size() != (card ? 1 : 2)) return;
      String a = obj(ids.get(0), "athlete").optString("id");
      if (card) {
        if (!playing.remove(a)) return;
        reds++;
        continue;
      }
      String b = obj(ids.get(1), "athlete").optString("id");
      if (!playing.contains(a)) {
        String temp = a;
        a = b;
        b = temp;
      }
      if (!known.containsKey(b)
          || !left.remove(a)
          || !entered.remove(b)
          || !playing.remove(a)
          || !playing.add(b)) return;
      changes.put(b, time + "   ↑ " + known.get(b).en + "   ↓ " + known.get(a).en);
    }
    if (!left.isEmpty()
        || !entered.isEmpty()
        || playing.size() != 11 - reds
        || !Integer.toString(reds).equals(side.stats.get("redCards"))) return;
    for (String id : playing)
      side.verifiedLineup.add(changes.containsKey(id) ? changes.get(id) : known.get(id).en);
  }
}
