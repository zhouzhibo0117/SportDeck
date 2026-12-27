package tv.sportdeck;

import java.util.*;

/** UI-thread lookup of optional local artwork. The reference saved with the team never changes. */
final class CrestIndex {
  interface Lookup {
    int find(String name);
  }

  private final Lookup drawables;
  private final Map<String, Integer> standard = new HashMap<>(), night = new HashMap<>();

  CrestIndex(Lookup drawables) {
    this.drawables = drawables;
  }

  int id(String url, boolean dark) {
    PrizeArt prize = PrizeArt.lookup(url);
    if (prize != null) return standard.computeIfAbsent(url, u -> drawables.find(prize.resource));
    if (dark) {
      int value = find(url, night, "_night");
      if (value != 0) return value;
    }
    return find(url, standard, "");
  }

  private int find(String url, Map<String, Integer> cache, String suffix) {
    Integer value = cache.get(url);
    if (value != null) return value;
    String key = SeasonMarks.resource(url);
    if (key == null) return 0;
    int id = drawables.find("crest_" + key + suffix);
    cache.put(url, id);
    return id;
  }

  // Use the actual drawable, including when a dark request falls back to the ordinary edition.
  String key(String url, int resource, int edge) {
    String base = isNight(url, resource) ? url + "#night" : url;
    return edge == 128 ? base + "#small" : base;
  }

  private boolean isNight(String url, int resource) {
    Integer alternative = night.get(url);
    return alternative != null && alternative == resource;
  }

  void unavailable(String url, int resource) {
    (isNight(url, resource) ? night : standard).put(url, 0);
  }
}
