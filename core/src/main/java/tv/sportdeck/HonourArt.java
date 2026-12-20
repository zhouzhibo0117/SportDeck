package tv.sportdeck;

import java.util.*;

/** Award artwork with an explicit distinction between individual prizes and team trophies. */
final class HonourArt {
  private static final String ICONS = "https://www.thesportsdb.com/images/icons/honours/";
  private static final String SMALL = "https://r2.thesportsdb.com/images/media/honour/trophy/";
  static final String BALLON = ICONS + "FIFA_Ballon_d_Or-trophy.png";
  static final String CLUB_CLASSIC = ICONS + "FIFA_Club_World_Cup-trophy.png";
  static final String SUPER = ICONS + "UEFA_Super_Cup-trophy.png";
  static final String SHIELD = SMALL + "b8dncd1650834238.png/small";
  static final String UCL = SMALL + "nfhhj61660745943.png/small";
  static final String EURO = SMALL + "daghme1721053720.png/small";
  private static final Set<String> IMAGES =
      new HashSet<>(Arrays.asList(BALLON, CLUB_CLASSIC, SUPER, SHIELD, UCL, EURO, Web.COPA_TROPHY));

  private HonourArt() {}

  static boolean allowed(String url) {
    return IMAGES.contains(url);
  }

  static String image(Archive.Award item) {
    switch (item.competition) {
      case "eng.shield":
        return SHIELD;
      case "uefa.super":
        return SUPER;
      case "":
        switch (item.title) {
          case "Ballon d'Or":
          case "Ballon d’Or":
            return BALLON;
          case "EURO Player of the Tournament":
            return "2024".equals(item.years) ? EURO : "";
          case "Champions League Player of the Season":
            return UCL;
          default:
            return "";
        }
      default:
        return "";
    }
  }

  static void draw(Surface s, Archive.Award item, float x, float y, float side, boolean dark) {
    Trophy cup = Trophy.find(item.competition);
    if (cup != null) {
      cup.drawForYear(s, x, y, side, dark, item.years);
      return;
    }
    String url = image(item);
    if (!url.isEmpty()
        && s.image(url, x - side / 2, y - side / 2, side, side, Surface.ImageFit.CONTAIN)) return;
    Icon mark = Icon.MEDAL;
    int accent = 0xff85501b;
    if (!item.competition.isEmpty()) {
      mark = "eng.shield".equals(item.competition) ? Icon.SHIELD : Icon.CUP;
      accent = 0xff344764;
    } else if (item.title.endsWith("Golden Ball") || BALLON.equals(url)) {
      mark = Icon.BALL;
    } else if (item.title.contains("Final Player") || item.title.contains("Player of the Finals")) {
      mark = Icon.STARRED;
      accent = 0xff224a86;
    }
    medallion(s, x, y, side, mark, accent);
  }

  // A local marker represents the award category when the actual artwork is unavailable.
  static void medallion(Surface s, float x, float y, float size, Icon mark, int accent) {
    float r = size * .405f;
    s.tint(x - r, y - r, r * 2, r * 2, r, 0xffffe7a5, 0xffa56128);
    s.border(x - r, y - r, r * 2, r * 2, r, size * .022f, 0xffffdc91);
    r *= .83f;
    s.tint(x - r, y - r, 2 * r, 2 * r, r, Painter.blend(accent, 0xffffffff, .22f), accent);
    mark.draw(s, x, y, size * .48f, 0xffffedc6);
  }
}
