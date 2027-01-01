package tv.sportdeck;

import java.util.*;
import java.util.regex.*;

/** UI-thread lookup of optional local artwork. The reference saved with the team never changes. */
final class CrestIndex {
  interface Lookup {
    int find(String name);
  }

  // Restrict fallback resources to exact provider paths. A club, an NBA team and a
  // country can share a code. Neither a year nor a different provider is inferred.
  private static final String ESPN = "https://a.espncdn.com/i/teamlogos/";
  private static final Pattern TEAM =
      Pattern.compile("(nba|soccer|countries)/500(-dark)?/([a-z0-9]{1,16}|fifa[.]armenia)[.]png");
  private static final Pattern FOTMOB = Pattern.compile("([0-9]{1,16})[.]png");

  static String provider(String url) {
    if (url == null) return null;
    if (url.startsWith(ESPN)) {
      Matcher m = TEAM.matcher(url).region(ESPN.length(), url.length());
      if (m.matches())
        return m.group(1)
            + "_"
            + m.group(3).replace('.', '_')
            + (m.group(2) == null ? "" : "_dark");
    } else if (url.startsWith(LogoCache.TEAM_BASE)) {
      Matcher m = FOTMOB.matcher(url).region(LogoCache.TEAM_BASE.length(), url.length());
      if (m.matches()) return "fotmob_" + m.group(1);
    }
    return null;
  }

  private final Lookup drawables;
  private final Map<String, Integer> standard = new HashMap<>(), night = new HashMap<>();

  CrestIndex(Lookup drawables) {
    this.drawables = drawables;
  }

  int id(String url, boolean dark) {
    PrizeArt prize = PrizeArt.lookup(url);
    if (prize != null) {
      Integer cached = standard.get(url);
      if (cached != null) return cached;
      int id = drawables.find(prize.resource);
      standard.put(url, id);
      return id;
    }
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
    int id = key == null ? 0 : drawables.find("crest_" + key + suffix);
    if (id == 0) {
      String snapshot = provider(url);
      if (snapshot != null) id = drawables.find("snapshot_" + snapshot + suffix);
      else if (key == null) return 0;
    }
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
