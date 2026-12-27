package tv.sportdeck;

/** Tournament artwork is requested only for visible honours. The outline also works offline. */
enum Trophy {
  BUNDESLIGA(League.BUNDESLIGA),
  NBA(League.NBA),
  PREMIER(League.PREMIER),
  SERIE_A(League.SERIE_A),
  LIGA(League.LIGA),
  LIGUE_1(League.LIGUE_1),
  CHAMPIONS(League.CHAMPIONS),
  WORLD(League.WORLD),
  EURO(League.EURO),
  EUROPA(League.EUROPA),
  CONFERENCE(League.CONFERENCE),
  NATIONS(League.NATIONS),
  FA_CUP(League.FA_CUP),
  EFL_CUP(League.EFL_CUP),
  COPA(League.COPA),
  POKAL(League.POKAL),
  COPPA(League.COPPA),
  ASIAN(League.ASIAN),
  CLUB_WORLD(League.CLUB_WORLD),
  AMERICAS(League.AMERICAS),
  MLS(League.MLS),
  CHAMPIONSHIP(League.CHAMPIONSHIP),
  SEGUNDA(League.SEGUNDA),
  SERIE_B(League.SERIE_B),
  BUNDESLIGA_2(League.BUNDESLIGA_2),
  LIGUE_2(League.LIGUE_2),
  COUPE(League.COUPE);

  final League league;
  final String url;

  Trophy(League league) {
    this.league = league;
    // Only the undated competition directory shows the current trophy.
    this.url = PrizeArt.image(league, AwardType.TITLE, 2026);
  }

  static boolean modernFrench(String competition, String year) {
    return League.LIGUE_1.key.equals(competition) && PrizeArt.edition(year) >= 2025;
  }

  void drawForYear(Surface s, float x, float y, float size, boolean dark, String year) {
    HonourArt.draw(s, league, AwardType.TITLE, PrizeArt.edition(year), x, y, size, dark);
  }

  static Trophy find(String competition) {
    for (Trophy t : ALL) if (t.league.key.equals(competition)) return t;
    return null;
  }

  private static final Trophy[] ALL = values();

  String historyTitle(boolean en) {
    if (this == PREMIER) return en ? "English top flight" : "英格兰顶级联赛";
    if (this == CHAMPIONS) return en ? "European Cup / Champions League" : "欧洲冠军杯 / 欧冠";
    if (this == EUROPA) return en ? "UEFA Cup / Europa League" : "欧洲联盟杯 / 欧联杯";
    return title(en);
  }

  String title(boolean en, String year) {
    if (year.length() == 4) {
      if (this == PREMIER && year.compareTo("1993") < 0)
        return en ? "Football League First Division" : "英格兰甲级联赛（旧制）";
      if (this == CHAMPIONS && year.compareTo("1993") < 0) return en ? "European Cup" : "欧洲冠军杯";
      if (this == EUROPA && year.compareTo("2010") < 0) return en ? "UEFA Cup" : "欧洲联盟杯";
    }
    return title(en);
  }

  String title(boolean en) {
    return this == NBA ? (en ? "NBA championship" : "NBA 总冠军") : league.label(en);
  }

  void draw(Surface s, float x, float y, float size, boolean dark) {
    HonourArt.paint(s, url, Icon.CUP, x, y, size, dark);
  }

  void outline(Surface s, float x, float y, float size, boolean dark) {
    HonourArt.paint(s, "", Icon.CUP, x, y, size, dark);
  }
}
