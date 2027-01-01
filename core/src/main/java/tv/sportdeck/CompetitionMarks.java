package tv.sportdeck;

import java.util.*;

/** Competition artwork uses CDN image IDs, which are independent of the feed's league IDs. */
final class CompetitionMarks {
  private static final String BASE = "https://a.espncdn.com/i/leaguelogos/soccer/500";
  private static final String INSECURE = "http://a.espncdn.com/i/leaguelogos/soccer/500";
  private static final String CDN = "https://a.espncdn.com/i/";
  private static final String RESIZER = "https://a.espncdn.com/combiner/i?img=/i/";
  private static final String SIZE = "&w=500&h=500&transparent=true";
  private static final Map<League, String> normal = new EnumMap<>(League.class);
  private static final Map<League, String> night = new EnumMap<>(League.class);
  private static final Map<String, String> resources = new HashMap<>();
  private static final Map<String, League> owners = new HashMap<>();

  // SAME is a verified dark address whose decoded pixels equal the normal artwork.
  private enum Variant {
    NONE,
    SAME,
    DISTINCT
  }

  static {
    add(League.BUNDESLIGA, "10", Variant.DISTINCT);
    add(League.NBA, "nba", Variant.DISTINCT);
    add(League.PREMIER, "23", Variant.DISTINCT);
    add(League.SERIE_A, "12", Variant.SAME);
    add(League.LIGA, "15", Variant.SAME);
    add(League.LIGUE_1, "9", Variant.DISTINCT);
    add(League.CHAMPIONS, "2", Variant.DISTINCT);
    add(League.WORLD, "4", Variant.DISTINCT);
    add(League.EURO, "74", Variant.SAME);
    add(League.EUROPA, "2310", Variant.DISTINCT);
    add(League.CONFERENCE, "20296", Variant.DISTINCT);
    add(League.NATIONS, "2395", Variant.SAME);
    add(League.FA_CUP, "40", Variant.SAME);
    add(League.EFL_CUP, "41", Variant.SAME);
    add(League.COPA, "80", Variant.DISTINCT);
    add(League.POKAL, "2061", Variant.SAME);
    add(League.COPPA, "2192", Variant.NONE);
    add(League.COUPE, "182", Variant.SAME);
    add(League.EURO_QUAL, "56", Variant.DISTINCT);
    add(League.WORLD_QUAL, "67", Variant.SAME);
    add(League.ASIAN, "2243", Variant.SAME);
    add(League.CLUB_WORLD, "1932", Variant.SAME);
    add(League.AMERICAS, "83", Variant.SAME);
    add(League.MLS, "19", Variant.SAME);
    add(League.CHAMPIONSHIP, "24", Variant.NONE);
    add(League.SEGUNDA, "107", Variant.NONE);
    add(League.SERIE_B, "99", Variant.NONE);
    add(League.BUNDESLIGA_2, "97", Variant.NONE);
    add(League.LIGUE_2, "96", Variant.DISTINCT);
  }

  private static void add(League league, String id, Variant variant) {
    String path =
        (league == League.NBA ? "teamlogos/leagues/500" : "leaguelogos/soccer/500");
    String file = "/" + id + ".png";
    String key = "league_" + id;
    String base = register(league, path + file, key);
    normal.put(league, base);
    night.put(
        league,
        variant == Variant.NONE
            ? base
            : register(league, path + "-dark" + file, variant == Variant.SAME ? key : key + "_dark"));
  }

  private static String register(League league, String path, String key) {
    for (String url : new String[] {CDN + path, RESIZER + path, RESIZER + path + SIZE}) {
      resources.put(url, key);
      owners.put(url, league);
    }
    if (league == League.ASIAN) return RESIZER + path;
    if (league == League.NBA && path.contains("-dark/")) return RESIZER + path + SIZE;
    return CDN + path;
  }

  private CompetitionMarks() {}

  static String secure(String url) {
    if (!url.startsWith(INSECURE)) return url;
    String path = url.substring(INSECURE.length());
    return path.matches("(?:-dark)?/[0-9]{1,16}[.]png") ? BASE + path : "";
  }

  static String fallback(League l, boolean dark) {
    return (dark ? night : normal).get(l);
  }

  private static boolean usable(String url, League league, Surface surface) {
    League owner = owners.get(url);
    return !url.isEmpty() && (owner == null || owner == league) && !surface.failed(url);
  }

  static String select(League l, Match game, Surface s, boolean dark) {
    if (game != null && game.league == l) {
      if (dark && usable(game.darkLogo, l, s)) return game.darkLogo;
      // Keep an edition-specific mark, even when there is no corresponding dark version.
      if (usable(game.logo, l, s)) {
        String themed = fallback(l, true);
        if (dark && owners.get(game.logo) == l && !s.failed(themed)) return themed;
        return game.logo;
      }
    }
    String url = fallback(l, dark);
    return dark && s.failed(url) ? fallback(l, false) : url;
  }

  // Some scoreboards provide only the monochrome purple Premier League wordmark.
  static Surface.ImageFit fit(League league, String url, boolean dark) {
    return dark && league == League.PREMIER && url.equals(BASE + "/23.png")
        ? Surface.ImageFit.WHITE_CREST
        : Surface.ImageFit.CONTAIN;
  }

  static String resource(String url) {
    return resources.get(url);
  }
}
