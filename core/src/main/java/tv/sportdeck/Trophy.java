package tv.sportdeck;

/** Tournament artwork is requested only for visible honours. The outline also works offline. */
enum Trophy {
  BUNDESLIGA(
      League.BUNDESLIGA,
      "0o56hs1684416407",
      false,
      "M22 12 C22 25.3 2 25.3 2 12 C2 -1.3 22 -1.3 22 12 Z M19 12 C19 21.3 5 21.3 5 12 C5 2.7 19"
          + " 2.7 19 12 Z M16 12 C16 17.3 8 17.3 8 12 C8 6.7 16 6.7 16 12 Z M10 12 L14 12 M12 10"
          + " L12 14"),
  NBA(
      League.NBA,
      "797rbc1696441106",
      true,
      "M17.5 6 C17.5 12.7 7.5 12.7 7.5 6 C7.5 -0.7 17.5 -0.7 17.5 6 Z M8 5 Q12 5 16 9 M11 1 Q10 6"
          + " 15 10 M8 11 L15 11 12 20 8 20 Z M6 20 L18 20 18 22 6 22 Z M10 13 L13 17"),
  PREMIER(
      League.PREMIER,
      "9a6kw51689108793",
      false,
      "M8 6 L6.5 2 10 4 12 1 14 4 17.5 2 16 6 Z M7 7 L17 7 16 13 Q15 16 12 16 Q9 16 8 13 Z M7 8 L4"
          + " 7 Q3 14 9 14 M17 8 L20 7 Q21 14 15 14 M12 16 L12 19 M8 19 L16 19 17 22 7 22 Z"),
  SERIE_A(
      League.SERIE_A,
      "83l94y1684416466",
      true,
      "M5 2 L19 2 14 8 13 16 16 18 16 22 8 22 8 18 11 16 10 8 Z M10 10 L14 10 M10 14 L14 14 M8 19"
          + " L16 19"),
  LIGA(
      League.LIGA,
      "vc2z6q1684416521",
      false,
      "M7 2 L17 2 16 11 Q12 16 8 11 Z M7 4 L3 4 Q4 11 10 12 M17 4 L21 4 Q20 11 14 12 M12 13 L12 16"
          + " M9 16 L15 16 18 22 6 22 Z M8 19 L16 19"),
  LIGUE_1(
      League.LIGUE_1,
      "ygfgeq1684416349",
      false,
      "M21 10 C21 22 -1 22 3 8 Q5 0 13 1 Q21 2 21 10 Z M9 5 L15 5 18 10 15 15 9 15 6 10 Z M9 13 L15"
          + " 13 15 21 9 21 Z M6 22 L18 22"),
  CHAMPIONS(
      League.CHAMPIONS,
      "31y13d1747884950",
      false,
      "M7 6 L17 6 16 14 Q15 18 12 18 Q9 18 8 14 Z M8 7 C12 3 6 -2 4 4 Q2 9 9 16 M16 7 C12 3 18 -2"
          + " 20 4 Q22 9 15 16 M7 8 L17 8 M12 18 L12 20 M9 21 L15 21 16 22 8 22 Z"),
  WORLD(
      League.WORLD,
      "mmyv4f1724782185",
      true,
      "M16.5 6 C16.5 12 7.5 12 7.5 6 C7.5 0 16.5 0 16.5 6 Z M8 7 Q13 15 8.5 22 L15.5 22 Q11 15 16 7"
          + " M9 9 L14 16 M9 20 L15 20 M10 3 L11 6 14 7"),
  EURO(
      League.EURO,
      "zaomgo1549535961",
      false,
      "M9 2 L15 2 14 6 C20 7 16 15 13 17 L13 19 16 22 8 22 11 19 11 17 C8 15 4 7 10 6 Z M9 4 Q6 4 7"
          + " 9 M15 4 Q18 4 17 9 M8 8 L16 8 M10 18 L14 18"),
  EUROPA(
      League.EUROPA,
      "czo8tz1747884321",
      false,
      "M7 2 L17 2 13.5 16 16 22 8 22 10.5 16 Z M10 16 L14 16 M10 20 L14 20 M10 5 L11 12"),
  CONFERENCE(
      League.CONFERENCE,
      "qukw571747885494",
      false,
      "M7 2 Q10 12 9.5 16 L8 22 16 22 14.5 16 Q14 12 17 2 Z M10 2 Q12 13 11 22 M14 2 Q12 13 13 22"),
  NATIONS(
      League.NATIONS,
      "df61si1702273359",
      false,
      "M9 7 L10 2 14 4 14 7 16 8 Q15 14 13 17 L15 22 9 22 11 17 Q9 14 8 9 L15 10 M11 6 L15 8"),
  FA_CUP(
      League.FA_CUP,
      "a7r8r71777395539",
      false,
      "M7 7 L17 7 C14 13 20 14 12 16 C4 14 10 13 7 7 Z M7 7 L12 3 17 7 M12 1 L12 4 M7 8 Q2 7 7 13"
          + " M17 8 Q22 7 17 13 M7 22 L8 17 16 17 17 22 Z M8 20 L16 20"),
  EFL_CUP(
      League.EFL_CUP,
      "e7m3po1709025137",
      false,
      "M7 4 L17 4 Q19 13 12 15 Q5 13 7 4 Z M7 6 C0 0 3 11 9 12 M17 6 C24 0 21 11 15 12 M12 15 L12"
          + " 17 M8 17 L16 17 17 21 7 21 Z M6 22 L18 22"),
  COPA(
      League.COPA,
      "skezda1544978155",
      true,
      "M8 3 L16 3 16 10 Q12 14 8 10 Z M8 4 L8 2 5 2 Q5 9 8 9 M16 4 L16 2 19 2 Q19 9 16 9 M12 12 L12"
          + " 16 M8 18 L12 15 16 18 17 22 7 22 Z M8 8 L16 8"),
  POKAL(
      League.POKAL,
      "ndkh4l1689575720",
      true,
      "M7 2 L17 2 16 12 Q12 16 8 12 Z M7 4 L17 4 M8 11 L16 11 M12 14 L12 17 M9 17 L15 17 16 22 8 22"
          + " Z M14 8 C14 10.6 10 10.6 10 8 C10 5.4 14 5.4 14 8 Z"),
  COPPA(
      League.COPPA,
      "6pewpq1701383911",
      true,
      "M7 2 L17 2 Q14 7 15 10 Q17 13 12 14 Q7 13 9 10 Q10 7 7 2 Z M9 10 L15 10 M12 14 L12 17 M8 18"
          + " L16 18 16 22 8 22 Z"),
  ASIAN(
      League.ASIAN,
      "9zysg71701099946",
      false,
      "M6 3 L12 1 18 3 16 11 13 16 15 21 9 21 11 16 8 11 Z M5 5 Q5 12 11 15 M19 5 Q19 12 13 15 M9 5"
          + " L12 13 15 5"),
  CLUB_WORLD(
      League.CLUB_WORLD,
      "j4j1kb1750014290",
      true,
      "M21 10 C21 22 3 22 3 10 C3 -2 21 -2 21 10 Z M18 10 C18 18 6 18 6 10 C6 2 18 2 18 10 Z M6 16"
          + " L18 4 M8 19 L16 19 17 22 7 22 Z"),
  AMERICAS(
      League.AMERICAS,
      "",
      false,
      "M7 2 L17 2 16 4 Q19 12 13 14 L15 17 17 17 18 22 6 22 7 17 9 17 11 14 Q5 12 8 4 Z M7 6 L17 6"
          + " M8 12 L16 12 M7 19 L17 19"),
  MLS(
      League.MLS,
      "k50lm81684415987",
      false,
      "M7 3 Q12 0 17 3 L14 15 10 15 Z M8 5 L4 2 10 16 12 19 14 16 20 2 16 5 M9 19 L15 19 17 22 7 22"
          + " Z"),
  CHAMPIONSHIP(League.CHAMPIONSHIP),
  SEGUNDA(League.SEGUNDA),
  SERIE_B(League.SERIE_B),
  BUNDESLIGA_2(League.BUNDESLIGA_2),
  LIGUE_2(League.LIGUE_2),
  COUPE(
      League.COUPE,
      "ge50231779493990",
      false,
      "M7 7 L17 7 Q17 16 12 17 Q7 16 7 7 Z M8 7 C1 0 3 13 9 15 M16 7 C23 0 21 13 15 15 M8 6 L12 3"
          + " 16 6 M12 1 L12 4 M12 17 L12 20 M8 22 L12 20 16 22");

  // Ligue 1 replaced the silver Hexagoal for 2024/25. Its gold successor is drawn locally.
  private static final VectorPath SHAFT =
      new VectorPath("M6 8 L11 11 12 16 13 11 18 8 15 20 9 20 Z");
  private static final VectorPath FACETS =
      new VectorPath("M7 9 L10 20 M9 10 L11 20 M17 9 L14 20 M15 10 L13 20 M12 14 L12 20");
  private static final VectorPath LIP = new VectorPath("M7 19 L17 19 18 21 16 22 8 22 6 21 Z");

  static boolean modernFrench(String competition, String year) {
    return competition.equals(League.LIGUE_1.key) && year.compareTo("2025") >= 0;
  }

  static void modernCup(Surface s, float cx, float cy, float size, boolean dark) {
    float u = size / 24f;
    s.vector(SHAFT, cx, cy, size, 0, 0xffad691d, 0);
    s.vector(FACETS, cx, cy, size, .68f, 0xffffde8e, 0);
    s.vector(LIP, cx, cy, size, 0, 0xffba7f26, 0);
    s.line(cx - u * 5, cy + u * 8.6f, cx + 5 * u, cy + 8.6f * u, .62f * u, 0xffffdd87);
    s.tint(cx - u * 4.65f, cy - u * 10.6f, u * 9.3f, u * 9.3f, u * 4.65f, 0xffffedac, 0xffa66117);
    s.border(
        cx - u * 4.65f,
        cy - u * 10.6f,
        u * 9.3f,
        u * 9.3f,
        u * 4.65f,
        .55f * u,
        dark ? 0xffffd679 : 0xff9e640e);
    s.box(cx - u * 2.9f, cy - u * 9, u * 2.35f, u * 1.55f, u * .78f, 0xfffff6d5);
  }

  private static final VectorPath CLASSIC_CLUB_CUP =
      new VectorPath(
          "M16 6 C16 11 8 11 8 6 C8 1 16 1 16 6 Z M6 4 Q6 12 13 15 L16 21 8 21 11 15 Q18 12 18 4 M8"
              + " 18 L16 18");

  void drawForYear(Surface s, float x, float y, float size, boolean dark, String year) {
    if (this == LIGUE_1 && (year.isEmpty() || modernFrench(league.key, year))) {
      modernCup(s, x, y, size, dark);
    } else if (this == PREMIER && !year.isEmpty() && year.compareTo("1993") < 0) {
      HonourArt.medallion(s, x, y, size, Icon.CUP, 0xff394e74);
    } else if (this == CLUB_WORLD && !year.isEmpty() && year.compareTo("2025") < 0) {
      if (!s.image(
          HonourArt.CLUB_CLASSIC, x - size / 2, y - size / 2, size, size, Surface.ImageFit.CONTAIN))
        s.vector(CLASSIC_CLUB_CUP, x, y, size, 1.1f, dark ? 0xffffd17c : 0xff945206, 0);
    } else draw(s, x, y, size, dark);
  }

  private final League league;
  private final VectorPath outline;
  private final boolean gold;
  final String url;

  // A neutral local cup avoids misrepresenting a top-flight trophy.
  Trophy(League league) {
    this(
        league,
        "",
        true,
        "M6 3 L18 3 Q18 15 12 15 Q6 15 6 3 M6 5 L2 5 Q3 12 9 12 M18 5 L22 5 Q21 12 15 12 M12 15 L12"
            + " 20 M7 21 L17 21");
  }

  Trophy(League league, String key, boolean gold, String path) {
    this.league = league;
    this.gold = gold;
    url =
        league == League.AMERICAS
            ? Web.COPA_TROPHY
            : key.isEmpty()
                ? ""
                : "https://r2.thesportsdb.com/images/media/league/trophy/" + key + ".png/small";
    outline = new VectorPath(path);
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

  void draw(Surface s, float cx, float cy, float size, boolean dark) {
    if (url.isEmpty()
        || !s.image(url, cx - size / 2, cy - size / 2, size, size, Surface.ImageFit.CONTAIN))
      outline(s, cx, cy, size, dark);
  }

  void outline(Surface s, float cx, float cy, float size, boolean dark) {
    s.vector(
        outline,
        cx,
        cy,
        size * .92f,
        1.05f,
        gold ? (dark ? 0xffffd17c : 0xff945206) : (dark ? 0xffcdd9ed : 0xff455873),
        0);
  }
}
