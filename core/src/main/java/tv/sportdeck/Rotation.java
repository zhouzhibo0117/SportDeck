package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.util.*;
import org.json.JSONObject;

/** Reconstruct a lineup only when all ten slots and the official player minutes reconcile. */
final class Rotation {
  static final class Unit {
    final String[] ids;
    final int side;
    int millis, net;

    Unit(Set<String> active, int side) {
      ids = active.toArray(new String[0]);
      this.side = side;
    }
  }

  private final List<Set<String>> active = Arrays.asList(new TreeSet<>(), new TreeSet<>());
  private final Map<String, Integer> team = new HashMap<>(),
      minutes = new HashMap<>(),
      seconds = new HashMap<>();
  private final Map<String, Unit> groups = new LinkedHashMap<>();
  private int previous;
  private boolean valid = true;

  Rotation(Match.Detail d, Map<String, String> names) {
    for (int i = 0; i < 2; i++) {
      for (Match.Player p : d.sides[i].players) {
        if (p.id.isEmpty() || !names.containsKey(p.id) || team.put(p.id, i) != null) {
          valid = false;
          return;
        }
        if (p.stats.length > 6 && p.stats[6].matches("[0-9]+"))
          minutes.put(p.id, Integer.parseInt(p.stats[6]));
      }
      for (Match.Player p : d.sides[i].starters) active.get(i).add(p.id);
      if (active.get(i).size() != 5) valid = false;
    }
  }

  void invalidate() {
    valid = false;
  }

  void accept(JSONObject p, int time, int period, int home, int away) {
    if (!valid) return;
    if (time < previous || home < 0 || away < 0) {
      valid = false;
      return;
    }
    if (time > previous || home != away) {
      for (int i = 0; i < 2; i++) {
        Set<String> side = active.get(i);
        String key = side.toString();
        Unit u = groups.get(key);
        if (u == null) groups.put(key, u = new Unit(side, i));
        u.millis += time - previous;
        u.net += (i == 0 ? home - away : away - home);
        for (String id : side)
          seconds.put(id, (seconds.containsKey(id) ? seconds.get(id) : 0) + time - previous);
      }
    }
    previous = time;
    if (!obj(p, "type").optString("text").equals("Substitution")) return;
    List<JSONObject> people = list(p, "participants");
    if (people.size() != 2) {
      valid = false;
      return;
    }
    String in = obj(people.get(0), "athlete").optString("id"),
        out = obj(people.get(1), "athlete").optString("id");
    Integer side = team.get(in);
    if (side == null
        || !side.equals(team.get(out))
        || !active.get(side).remove(out)
        || !active.get(side).add(in)) valid = false;
  }

  void finish(int duration, List<Unit> out) {
    if (!valid || previous != duration || minutes.size() != team.size()) return;
    for (String id : minutes.keySet())
      if (Math.abs((seconds.containsKey(id) ? seconds.get(id) : 0) - minutes.get(id) * 60000)
          > 65000) return;
    for (Unit u : groups.values()) if (u.millis > 0 || u.net != 0) out.add(u);
    Collections.sort(out, (a, b) -> Integer.compare(b.millis, a.millis));
  }
}
