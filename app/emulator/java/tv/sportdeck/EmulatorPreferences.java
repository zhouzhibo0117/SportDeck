package tv.sportdeck;

import android.content.*;
import java.util.*;

/** Make the route preconditions independent of a previous test. Only touches viewer settings. */
final class EmulatorPreferences implements AutoCloseable {
  private final SharedPreferences prefs;
  private final Map<String, ?> before;
  private static final List<String> KEYS =
      Arrays.asList(
          "home",
          "detail",
          "fiveTabs",
          "largeRankings",
          "effects",
          "logoMotion",
          "theme",
          "pace",
          "english",
          "homeCompetitions",
          "library",
          "compactTabs",
          "lastGame",
          "lastStart",
          "stars");

  EmulatorPreferences(Context context) {
    prefs = context.getSharedPreferences("viewer", Context.MODE_PRIVATE);
    before = new HashMap<>(prefs.getAll());
  }

  void defaults() {
    SharedPreferences.Editor edit = prefs.edit();
    for (String key : KEYS) edit.remove(key);
    if (!edit.putInt("theme", 2).putBoolean("english", false).putBoolean("fiveTabs", true).commit())
      throw new AssertionError("Emulator settings not saved");
  }

  boolean logoMotionSaved(boolean enabled) {
    return prefs.getBoolean("logoMotion", !enabled) == enabled;
  }

  @Override
  @SuppressWarnings("unchecked")
  public void close() {
    SharedPreferences.Editor edit = prefs.edit();
    for (String key : KEYS) {
      Object value = before.get(key);
      if (value == null) edit.remove(key);
      else if (value instanceof Long) edit.putLong(key, (Long) value);
      else if (value instanceof Integer) edit.putInt(key, (Integer) value);
      else if (value instanceof Boolean) edit.putBoolean(key, (Boolean) value);
      else if (value instanceof String) edit.putString(key, (String) value);
      else if (value instanceof Set) edit.putStringSet(key, (Set<String>) value);
      else throw new AssertionError("Viewer preference " + key);
    }
    if (!edit.commit()) throw new AssertionError("Viewer preference commit failed");
    Map<String, ?> after = prefs.getAll();
    if (!after.equals(before)) {
      Set<String> changed = new HashSet<>(after.keySet());
      changed.addAll(before.keySet());
      changed.removeIf(key -> Objects.equals(before.get(key), after.get(key)));
      throw new AssertionError("Viewer preferences changed: " + changed);
    }
  }
}
