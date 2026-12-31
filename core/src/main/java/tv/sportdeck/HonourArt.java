package tv.sportdeck;

/** Edition-specific art, shared by the season list, profiles and their detail sheets. */
final class HonourArt {
  static final String BALLON = PrizeArt.BALLON.url;
  static final String CLUB_CLASSIC = PrizeArt.CLUB_WORLD_CLASSIC.url;
  static final String SUPER = PrizeArt.SUPER.url;
  static final String SHIELD = PrizeArt.SHIELD.url;
  static final String UCL = PrizeArt.CHAMPIONS_BEST.url;
  static final String EURO = PrizeArt.EURO_BEST.url;

  private HonourArt() {}

  static boolean allowed(String url) {
    return PrizeArt.lookup(url) != null;
  }

  static String image(Archive.Award item) {
    int year = PrizeArt.edition(item.years);
    if (year == 0) return "";
    if (item.type != null) return PrizeArt.image(item.league, item.type, year);
    Trophy cup = Trophy.find(item.competition);
    if (cup != null) return PrizeArt.image(cup.league, AwardType.TITLE, year);
    switch (item.competition) {
      case "eng.shield":
        return SHIELD;
      case "uefa.super":
        return SUPER;
      case "":
        switch (item.title) {
          case "Naismith Award":
          case "Naismith College Player of the Year":
            return year >= 1969 ? PrizeArt.NAISMITH.url : "";
          case "Ballon d'Or":
          case "Ballon d’Or":
            return BALLON;
          case "EURO Player of the Tournament":
            return PrizeArt.image(League.EURO, AwardType.BEST, year);
          case "Champions League Player of the Season":
            return PrizeArt.image(League.CHAMPIONS, AwardType.BEST, year);
          default:
            return "";
        }
      default:
        return "";
    }
  }

  private static Icon symbol(AwardType type) {
    if (type == AwardType.TITLE) return Icon.CUP;
    return type != null && type.group == 2 ? Icon.JERSEY : Icon.STAR;
  }

  static void draw(Surface s, Archive.Award item, float x, float y, float side, boolean dark) {
    Icon icon =
        item.competition.isEmpty()
            ? symbol(item.type)
            : "eng.shield".equals(item.competition) ? Icon.SHIELD : Icon.CUP;
    paint(s, image(item), icon, x, y, side, dark);
  }

  static void draw(
      Surface s,
      League league,
      AwardType type,
      int year,
      float x,
      float y,
      float side,
      boolean dark) {
    paint(s, PrizeArt.image(league, type, year), symbol(type), x, y, side, dark);
  }

  // A flat category symbol for unknown periods and offline failures, without an imitation medal.
  static void paint(
      Surface s, String url, Icon symbol, float x, float y, float side, boolean dark) {
    boolean compact = side <= 68;
    if (compact) {
      // Same optical slot for a narrow trophy, a jersey, and a missing image.
      s.box(x - side / 2, y - side / 2, side, side, side * .26f, dark ? 0xff29364a : 0xffe4ecf6);
      side *= .82f;
    }
    if (!url.isEmpty()) {
      // Keep the classic bronze trophy and plinth, excluding a recipient-specific plate.
      boolean plate = url.equals(PrizeArt.NBA_MVP_CLASSIC.url);
      float top = y - side / 2 + (plate ? side * .05f : 0);
      if (plate) s.clip(x - side / 2, top, side, side * .90f);
      try {
        if (s.image(url, x - side / 2, top, side, side, Surface.ImageFit.CONTAIN)) return;
      } finally {
        if (plate) s.restoreClip();
      }
    }
    symbol.draw(s, x, y, side * (compact ? .84f : .62f), dark ? 0xffcee1f5 : 0xff405773);
  }
}
