package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.util.*;
import java.util.regex.*;
import org.json.JSONObject;

/** A verified player list at each change. No position is assigned to a replacement. */
final class FieldList {
  private static final Pattern MINUTE =
      Pattern.compile("(\\d{1,3})['′]?(?:\\s*\\+\\s*(\\d{1,2})['′]?)?");

  static int mark(String text) {
    Matcher m = MINUTE.matcher(text.trim());
    if (!m.matches()) return -1;
    int minute = Integer.parseInt(m.group(1));
    if (minute > 180) return -1;
    return minute * 100 + (m.group(2) == null ? 0 : Integer.parseInt(m.group(2)));
  }

  static String minute(int time) {
    return time / 100 + (time % 100 > 0 ? "+" + time % 100 : "") + "′";
  }

  final Set<String> dismissed = new HashSet<>();
  final Map<String, Match.Player[]> exchanges = new HashMap<>();
  final TreeMap<Integer, List<Match.Player>> at = new TreeMap<>();
  final Map<String, Integer> in = new HashMap<>(), out = new HashMap<>();
  private final Map<String, Match.Player> known = new LinkedHashMap<>();

  private void snapshot(int time, Set<String> active) {
    List<Match.Player> list = new ArrayList<>();
    for (String id : active) list.add(known.get(id));
    at.put(time, list);
  }

  static void read(JSONObject roster, List<JSONObject> log, String teamId, Match.Side side) {
    if (side.starters.size() != 11 || teamId.isEmpty()) return;
    FieldList f = new FieldList();
    if (!f.parse(roster, log, teamId, side)) return;
    side.field = f;
    for (Match.Player p : f.at.lastEntry().getValue()) side.verifiedLineup.add(p.en);
  }

  private boolean parse(JSONObject roster, List<JSONObject> log, String teamId, Match.Side side) {
    Set<String> playing = new LinkedHashSet<>(), entered = new HashSet<>(), left = new HashSet<>();
    for (Match.Player p : side.players)
      if (p.id.isEmpty() || known.put(p.id, p) != null) return false;
    for (Match.Player p : side.starters) {
      if (!playing.add(p.id) || !known.containsKey(p.id)) return false;
      in.put(p.id, 0);
    }
    snapshot(0, playing);
    boolean complete = true;
    for (JSONObject p : list(roster, "roster")) {
      String id = obj(p, "athlete").optString("id");
      if (p.optBoolean("subbedIn") && !entered.add(id)) return false;
      if (p.optBoolean("subbedOut") && !left.add(id)) return false;
      if (!p.has("subbedIn") || !p.has("subbedOut")) complete = false;
    }
    if (entered.size() != left.size() || known.size() != 11 + entered.size()) return false;
    if (entered.isEmpty() && !complete) return false;
    int reds = 0;
    List<JSONObject> ordered = new ArrayList<>(log);
    Collections.sort(
        ordered, (a, b) -> Long.compare(SummaryParser.clockOrder(a), SummaryParser.clockOrder(b)));
    Set<String> seen = new HashSet<>();
    for (JSONObject event : ordered) {
      String kind = obj(event, "type").optString("text");
      boolean card = kind.contains("Red Card") || kind.contains("Second Yellow");
      if (!card && !kind.equals("Substitution")) continue;
      String team = obj(event, "team").optString("id");
      if (team.isEmpty()) return false;
      if (!team.equals(teamId)) continue;
      String id = event.optString("id");
      if (!id.isEmpty() && !seen.add(id)) continue;
      JSONObject clock = obj(event, "clock");
      int time = mark(clock.optString("displayValue"));
      if (time <= 0 || time < at.lastKey() || clock.optInt("value", -1) < 0) return false;
      List<JSONObject> ids = list(event, "participants");
      if (ids.size() != (card ? 1 : 2)) return false;
      String a = obj(ids.get(0), "athlete").optString("id");
      if (card) {
        if (!playing.remove(a)) return false;
        dismissed.add(a);
        reds++;
      } else {
        String b = obj(ids.get(1), "athlete").optString("id");
        if (!playing.contains(a)) {
          String temp = a;
          a = b;
          b = temp;
        }
        if (!known.containsKey(b)
            || in.containsKey(b)
            || !left.remove(a)
            || !entered.remove(b)
            || !playing.remove(a)
            || !playing.add(b)) return false;
        in.put(b, time);
        if (!id.isEmpty()) exchanges.put(id, new Match.Player[] {known.get(a), known.get(b)});
      }
      out.put(a, time);
      snapshot(time, playing);
    }
    return left.isEmpty()
        && entered.isEmpty()
        && playing.size() == 11 - reds
        && Integer.toString(reds).equals(side.stats.get("redCards"));
  }
}
