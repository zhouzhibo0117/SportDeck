package tv.sportdeck;

import java.util.*;
import org.json.JSONArray;

/** Only bounded identifiers, numeric choices and timestamps. No media, scores or playback data. */
final class ExtraPreferences {
  static final String GAME = "[a-z0-9._]{1,40}:[0-9]{1,16}";
  static final String TEAM = "(nba|soccer)/t/[0-9]{1,16}";
  static final String ENTITY = "(nba|soccer)/[pt]/[0-9]{1,16}";

  long left;
  final Set<String> pending = new LinkedHashSet<>();
  final Map<String, ShortFollow> follows = new LinkedHashMap<>();
  final Set<String> watched = new LinkedHashSet<>(), less = new LinkedHashSet<>();
  final Set<String> drawn = new LinkedHashSet<>();
  final Map<String, String> chapter = new LinkedHashMap<>();
  int decade, kind;
  boolean rare;

  boolean matches(Match m) {
    for (ShortFollow f : follows.values()) if (!f.expired && f.includes(m)) return true;
    return false;
  }

  void expire(Deck d) {
    for (ShortFollow f : follows.values())
      if (!f.expired && f.finished(d)) {
        f.expired = true;
        d.changed = true;
      }
  }

  JSONArray save() {
    JSONArray items = new JSONArray(), progress = new JSONArray();
    for (ShortFollow follow : follows.values()) items.put(follow.encode());
    for (Map.Entry<String, String> e : chapter.entrySet())
      progress.put(new JSONArray().put(e.getKey()).put(e.getValue()));
    return new JSONArray()
        .put(left)
        .put(new JSONArray(pending))
        .put(items)
        .put(new JSONArray(watched))
        .put(new JSONArray(less))
        .put(progress)
        .put(decade)
        .put(kind)
        .put(rare)
        .put(new JSONArray(drawn));
  }

  void restore(JSONArray data) {
    if (data == null) return;
    left = Math.max(0, data.optLong(0, 0));
    read(pending, data.optJSONArray(1), GAME);
    JSONArray items = data.optJSONArray(2);
    if (items != null)
      for (int i = 0; i < Math.min(32, items.length()); i++) {
        ShortFollow item = ShortFollow.decode(items.optJSONArray(i));
        if (item != null) follows.put(item.key(), item);
      }
    read(watched, data.optJSONArray(3), GAME);
    read(less, data.optJSONArray(4), TEAM);
    JSONArray progress = data.optJSONArray(5);
    if (progress != null)
      for (int i = 0; i < Math.min(32, progress.length()); i++) {
        JSONArray pair = progress.optJSONArray(i);
        if (pair != null && pair.optString(0).matches(ENTITY) && pair.optString(1).matches(GAME))
          chapter.put(pair.optString(0), pair.optString(1));
      }
    int value = data.optInt(6);
    decade = value >= 1900 && value <= 2100 && value % 10 == 0 ? value : 0;
    kind = Deck.clamp(data.optInt(7), 4);
    rare = data.optBoolean(8);
    read(drawn, data.optJSONArray(9), GAME);
  }

  private static void read(Set<String> out, JSONArray set, String pattern) {
    if (set != null)
      for (int i = 0; i < Math.min(96, set.length()); i++)
        if (set.optString(i).matches(pattern)) out.add(set.optString(i));
  }
}
