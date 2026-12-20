package tv.sportdeck;

import android.content.SharedPreferences;
import java.util.*;

final class ViewerPreferences {
  final SharedPreferences prefs;
  final Deck deck;

  ViewerPreferences(SharedPreferences prefs, Deck deck) {
    this.prefs = prefs;
    this.deck = deck;
    deck.mode = setting("home", 0);
    deck.defaultTab = setting("detail", 0);
    if (!prefs.contains("fiveTabs") && deck.defaultTab == 3) deck.defaultTab = 4;
    deck.largeRankings(setting("largeRankings", 0) == 1);
    deck.effects = setting("effects", 0);
    deck.appearance = setting("theme", 0);
    deck.pace = setting("pace", 1);
    deck.english = prefs.getBoolean("english", !Locale.getDefault().getLanguage().equals("zh"));
    deck.favorites.addAll(prefs.getStringSet("stars", Collections.emptySet()));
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
        .putInt("theme", deck.appearance)
        .putInt("pace", deck.pace)
        .putBoolean("english", deck.english)
        .putStringSet("homeCompetitions", deck.home.save())
        .putString("library", deck.library.save())
        .putStringSet("stars", new HashSet<>(deck.favorites))
        .apply();
    deck.changed = false;
  }
}
