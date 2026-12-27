package tv.sportdeck;

import java.util.*;
import org.json.*;

/** Small local preferences. Scores and image bytes stay in the existing caches. */
final class Library {
  final ExtraPreferences extras = new ExtraPreferences();
  final ViewerPlayback playback = new ViewerPlayback();
  final Map<String, Subject> following = new LinkedHashMap<>();
  final Map<String, Subject> recent = new LinkedHashMap<>();
  final Map<String, String> goals = new LinkedHashMap<>();
  final Map<String, String> nextGames = new HashMap<>();
  final Set<String> muted = new LinkedHashSet<>();

  boolean hasTarget(Boards boards, Match game) {
    Match.Detail detail = boards.details(game);
    if (detail == null || goals.isEmpty()) return false;
    for (Match.Side side : detail.sides)
      for (Match.Player p : side.players)
        if (goals.containsKey(game.league.sport() + "/p/" + p.id)) return true;
    return false;
  }

  void mute(Match m) {
    if (muted.remove(m.key)) return;
    if (muted.size() >= 128) muted.remove(muted.iterator().next());
    muted.add(m.key);
  }

  final List<String> pins = new ArrayList<>();
  int layout; // Six, two, or a large game plus two secondary games.
  boolean smart = true, alerts = true;

  void remember(Subject item) {
    if (!item.valid()) return;
    recent.remove(item.key);
    recent.put(item.key, item);
    while (recent.size() > 32) recent.remove(recent.keySet().iterator().next());
  }

  boolean has(Subject item) {
    return following.containsKey(item.key);
  }

  void toggle(Subject item) {
    if (!item.valid()) return;
    if (following.remove(item.key) == null) following.put(item.key, item);
    else nextGames.remove(item.key);
  }

  boolean team(League l, String id) {
    return following.containsKey(l.sport() + "/t/" + id);
  }

  boolean match(Match game) {
    if (game == null) return false;
    if (nextGames.containsValue(game.key) || extras.matches(ViewerPlayback.original(game)))
      return true;
    if (following.containsKey("l/" + game.league.key)
        || team(game.league, game.home.id)
        || team(game.league, game.away.id)) return true;
    for (Subject s : following.values())
      if (s.player != null
          && s.league.sport().equals(game.league.sport())
          && s.team != null
          && !s.team.id.isEmpty()
          && (game.home.id.equals(s.team.id) || game.away.id.equals(s.team.id))) return true;
    return false;
  }

  int capacity() {
    return layout == 1 ? 2 : layout == 2 ? 3 : 6;
  }

  void assign(int slot, String key) {
    if (slot < 0 || slot >= 6) return;
    while (pins.size() <= slot) pins.add("");
    int old = pins.indexOf(key);
    if (!key.isEmpty() && old >= 0 && old != slot) pins.set(old, pins.get(slot));
    pins.set(slot, key);
  }

  private List<Match> previous, ordered;
  private int previousLayout;
  private final List<String> previousPins = new ArrayList<>(6);

  List<Match> wall(List<Match> games) {
    if (previous == games && layout == previousLayout && previousPins.equals(pins)) return ordered;
    previous = games;
    previousLayout = layout;
    previousPins.clear();
    previousPins.addAll(pins);
    List<Match> result = new ArrayList<>(games);
    for (int i = 0; i < pins.size() && i < games.size() && i < capacity(); i++) {
      String key = pins.get(i);
      if (key.isEmpty()) continue;
      for (int j = 0; j < result.size(); j++)
        if (result.get(j).key.equals(key)) {
          Collections.swap(result, i, j);
          break;
        }
    }
    return ordered = Collections.unmodifiableList(result);
  }

  String save() {
    JSONArray items = new JSONArray(),
        seen = new JSONArray(),
        slots = new JSONArray(),
        targets = new JSONArray();
    for (Subject s : following.values()) items.put(s.encode());
    for (Subject s : recent.values()) seen.put(s.encode());
    for (String k : pins) slots.put(k);
    for (Map.Entry<String, String> e : goals.entrySet())
      targets.put(new JSONArray().put(e.getKey()).put(e.getValue()));
    JSONArray result =
        new JSONArray()
            .put(items)
            .put(seen)
            .put(slots)
            .put(layout)
            .put(smart)
            .put(alerts)
            .put(targets)
            .put(new JSONArray(muted))
            .put(playback.save())
            .put(extras.save());
    return result.toString();
  }

  void restore(String raw) {
    restore(raw, null);
  }

  void restore(String raw, Catalog names) {
    if (raw == null || raw.isEmpty() || raw.length() > 400000) return;
    try {
      JSONArray root = new JSONArray(raw);
      extras.restore(root.optJSONArray(9));
      for (int i = 0; i < 2; i++) {
        JSONArray rows = root.optJSONArray(i);
        if (rows == null) continue;
        for (int j = 0; j < Math.min(rows.length(), i == 0 ? 128 : 32); j++) {
          Subject s = Subject.decode(rows.optJSONArray(j), names);
          if (s != null) (i == 0 ? following : recent).put(s.key, s);
        }
      }
      JSONArray slots = root.optJSONArray(2);
      if (slots != null)
        for (int i = 0; i < Math.min(slots.length(), 6); i++) {
          String key = slots.optString(i);
          assign(i, key.matches("[a-z0-9._]+:[0-9]{1,16}") ? key : "");
        }
      layout = Math.max(0, Math.min(2, root.optInt(3)));
      smart = root.optBoolean(4, true);
      alerts = root.optBoolean(5, true);
      playback.restore(root.optJSONArray(8));
      JSONArray quiet = root.optJSONArray(7);
      if (quiet != null)
        for (int i = 0; i < Math.min(128, quiet.length()); i++) {
          String id = quiet.optString(i);
          if (id.matches("[a-z0-9._]+:[0-9]{1,16}")) muted.add(id);
        }
      JSONArray targets = root.optJSONArray(6);
      if (targets != null)
        for (int i = 0; i < Math.min(96, targets.length()); i++) {
          JSONArray pair = targets.optJSONArray(i);
          if (pair == null) continue;
          String key = pair.optString(0), goal = pair.optString(1);
          if (key.matches("(nba|soccer)/p/[0-9]{1,16}")
              && Arrays.asList(Milestone.options(key.startsWith("nba/"))).contains(goal))
            goals.put(key, goal);
        }
    } catch (JSONException ignored) {
      /* Ignore a truncated preferences record. */
    }
  }
}
