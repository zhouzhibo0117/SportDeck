package tv.sportdeck;

/** Select the same season and contrast variants on the board and in the video player. */
final class BadgePainter {
  private BadgePainter() {}

  static boolean crest(
      Surface s,
      Catalog names,
      boolean dark,
      Match.Team team,
      float x,
      float y,
      float widthLimit,
      float size) {
    String url = dark ? ClubMarks.forDark(team.id, team.logo) : team.logo;
    if (!url.equals(team.logo) && s.failed(url)) url = team.logo;
    if (url.contains("/teamlogos/soccer/") && names != null && s.failed(url)) {
      String alternate = names.footballBadge(team.id);
      if (!alternate.isEmpty()) url = alternate;
    }
    // The 2017–20 Juventus artwork is solid black with a wordmark. Retain the period
    // silhouette on dark surfaces as well, without borrowing today's standalone J.
    Surface.ImageFit fit =
        dark && team.id.equals("111") && url.equals(ClubMarks.season("111", 2018))
            ? Surface.ImageFit.WHITE_CREST
            : dark ? Surface.ImageFit.DARK_CREST : Surface.ImageFit.CREST;
    return !url.isEmpty() && s.image(url, x - widthLimit / 2, y - size / 2, widthLimit, size, fit);
  }

  static boolean leagueImage(
      Surface s, boolean dark, League l, Match game, float x, float y, float size) {
    String url = CompetitionMarks.select(l, game, s, dark);
    return !url.isEmpty()
        && s.image(
            url,
            x - size * .45f,
            y - size * .45f,
            size * .9f,
            size * .9f,
            CompetitionMarks.fit(l, url, dark));
  }
}
