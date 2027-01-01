package tv.sportdeck;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.provider.Settings;
import java.util.*;

final class ViewerPreferences {
  final SharedPreferences prefs;
  final Deck deck;

  // Disk writes stay off the UI thread. Repeated star presses only acknowledge the newest set.
  private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
  private Set<String> requested, committed;
  private final Runnable refresh;

  void appearance(Context context) {
    int mode = context.getResources().getConfiguration().uiMode;
    deck.systemDark = (mode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    deck.reduceMotion =
        Settings.Global.getFloat(
                context.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1)
            == 0;
  }

  ViewerPreferences(SharedPreferences prefs, Deck deck, Runnable refresh) {
    this.refresh = refresh;
    this.prefs = prefs;
    this.deck = deck;
    deck.mode = setting("home", 0);
    deck.defaultTab = setting("detail", 0);
    if (!prefs.contains("fiveTabs") && deck.defaultTab == 3) deck.defaultTab = 4;
    deck.largeRankings(setting("largeRankings", 0) == 1);
    deck.effects = setting("effects", 0);
    deck.logoMotion = prefs.getBoolean("logoMotion", true);
    deck.appearance = setting("theme", 0);
    deck.pace = setting("pace", 1);
    deck.english = prefs.getBoolean("english", !Locale.getDefault().getLanguage().equals("zh"));
    deck.favorites.addAll(prefs.getStringSet("stars", Collections.emptySet()));
    committed = requested = new LinkedHashSet<>(deck.favorites);
    deck.desk.restore(prefs.getString("lastGame", ""), prefs.getLong("lastStart", 0));
    deck.home.restore(prefs.getStringSet("homeCompetitions", null));
    deck.library.restore(prefs.getString("library", ""), deck.catalog);
  }

  private int setting(String key, int def) {
    return Math.max(0, Math.min(key.equals("detail") ? 4 : 2, prefs.getInt(key, def)));
  }

  void save() {
    prefs
        .edit()
        .putInt("home", deck.homeMode())
        .putInt("detail", deck.defaultTab)
        .putBoolean("fiveTabs", true)
        .putInt("largeRankings", deck.largeRankings() ? 1 : 0)
        .putInt("effects", deck.effects)
        .putBoolean("logoMotion", deck.logoMotion)
        .putInt("theme", deck.appearance)
        .putInt("pace", deck.pace)
        .putBoolean("english", deck.english)
        .remove("compactTabs")
        .putString("lastGame", deck.desk.previous)
        .putLong("lastStart", deck.desk.start)
        .putStringSet("homeCompetitions", deck.home.save())
        .putString("library", deck.library.save())
        .apply();
    if (!requested.equals(deck.favorites)) saveStars();
    deck.changed = false;
  }

  private void saveStars() {
    Set<String> value = requested = new LinkedHashSet<>(deck.favorites);
    Set<String> additions = new HashSet<>(value);
    additions.removeAll(prefs.getStringSet("stars", Collections.emptySet()));
    deck.motion.pendingStars = additions;
    android.os.AsyncTask.SERIAL_EXECUTOR.execute(
        () -> {
          boolean saved = prefs.edit().putStringSet("stars", value).commit();
          if (saved) committed = value;
          else prefs.edit().putStringSet("stars", committed).apply();
          Set<String> confirmed = committed;
          main.post(
              () -> {
                if (value != requested) return;
                deck.motion.pendingStars = Collections.emptySet();
                if (!saved) {
                  requested = confirmed;
                  deck.favorites.clear();
                  deck.favorites.addAll(confirmed);
                  long now = System.currentTimeMillis();
                  deck.reconcile(now);
                  deck.message(
                      deck.tr("未能保存关注，已恢复", "Could not save. Restored previous follows"), now);
                }
                refresh.run();
              });
        });
  }
}
