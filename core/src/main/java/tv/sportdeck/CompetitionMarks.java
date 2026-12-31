package tv.sportdeck;

/** Competition artwork uses CDN image IDs, which are independent of the feed's league IDs. */
final class CompetitionMarks {
  private static final String BASE = "https://a.espncdn.com/i/leaguelogos/soccer/500";
  private static final String INSECURE = "http://a.espncdn.com/i/leaguelogos/soccer/500";
  private static final String[] IDS = {"24", "107", "99", "97", "96"};

  private CompetitionMarks() {}

  static String secure(String url) {
    if (!url.startsWith(INSECURE)) return url;
    String path = url.substring(INSECURE.length());
    return path.matches("(?:-dark)?/[0-9]{1,16}[.]png") ? BASE + path : "";
  }

  static String fallback(League l, boolean dark) {
    switch (l) {
      case CHAMPIONSHIP:
        return BASE + "/24.png";
      case SEGUNDA:
        return BASE + "/107.png";
      case SERIE_B:
        return BASE + "/99.png";
      case BUNDESLIGA_2:
        return BASE + "/97.png";
      case LIGUE_2:
        return BASE + (dark ? "-dark/96.png" : "/96.png");
      default:
        return "";
    }
  }

  static String select(League l, Match game, Surface s, boolean dark) {
    String url = game == null ? "" : game.competitionLogo(dark);
    if (url.isEmpty() || s.failed(url)) url = CompetitionMarks.fallback(l, dark);
    if ((url.isEmpty() || s.failed(url)) && dark) {
      url = game == null ? "" : game.logo;
      if (url.isEmpty() || s.failed(url)) url = CompetitionMarks.fallback(l, false);
    }
    return url;
  }

  // Some scoreboards provide only the monochrome purple Premier League wordmark.
  static Surface.ImageFit fit(League league, String url, boolean dark) {
    return dark && league == League.PREMIER && url.equals(BASE + "/23.png")
        ? Surface.ImageFit.WHITE_CREST
        : Surface.ImageFit.CONTAIN;
  }

  static String resource(String url) {
    if (url == null || !url.startsWith(BASE)) return null;
    if (url.equals(BASE + "-dark/96.png")) return "league_96_dark";
    for (String id : IDS) if (url.equals(BASE + "/" + id + ".png")) return "league_" + id;
    return null;
  }
}
