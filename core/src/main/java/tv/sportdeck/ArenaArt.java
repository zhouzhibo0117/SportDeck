package tv.sportdeck;

import static tv.sportdeck.Painter.*;

/** Non-photographic cover while a venue photo is loading or unavailable. Coordinates are pixels. */
final class ArenaArt {
  private static final VectorPath BOWL =
      new VectorPath("M-10 120Q960 456 1930 120L1930 610Q960 454 -10 610Z");
  private static final VectorPath CANOPY =
      new VectorPath("M-10 6Q960 388 1930 6L1930 113Q960 477 -10 113Z");
  private static final VectorPath LIGHTS = new VectorPath("M-10 114Q960 478 1930 114");
  private static final VectorPath TIER = new VectorPath("M-10 344Q960 482 1930 344");
  private static final VectorPath BOARDS = new VectorPath("M-10 561Q960 455 1930 561");
  private static final VectorPath TURF =
      new VectorPath("M-10 583Q960 444 1930 583L1930 820 -10 820Z");
  private static final VectorPath LINES =
      new VectorPath(
          "M-10 764L525 536 1395 536 1930 764M960 536L960 816M755 611C755 574 1165 574 1165"
              + " 611C1165 652 755 652 755 611Z");
  private static final VectorPath GOAL =
      new VectorPath(
          "M824 536L824 465 1096 465 1096 536 M809 536L794 485 824 465 M1096 465L1126 485 1111 536"
              + " M790 569L822 536 1097 536 1130 569Z");
  private static final VectorPath RIM =
      new VectorPath(
          "M897 444L1023 444 1023 515 897 515Z M934 488L986 488 986 516 934 516Z M932 516L946 541"
              + " 974 541 988 516 M637 538C573 700 1347 700 1283 538");
  private static final VectorPath HOOPS =
      new VectorPath(
          "M514 537L514 565 695 565 695 537M1406 537L1406 565 1225 565 1225 537M657 536C1080 672 12"
              + " 672 435 536M1263 536C840 672 1908 672 1485 536");

  static void draw(Surface s, Match game) {
    boolean nba = game.nba();
    int night = 0xff101e35;
    int left = blend(0xff6597c9, game.teamAt(0).color, .48f),
        right = blend(0xff6494b5, game.teamAt(1).color, .48f);
    s.gradient(
        0,
        0,
        1920,
        816,
        false,
        new int[] {night, nba ? 0xff474a62 : 0xff81abc4, night},
        new float[] {0, .33f, 1});
    s.vector(BOWL, 12, 12, 24, 0, night, 0);
    s.vector(CANOPY, 12, 12, 24, 0, 0xff152439, 0);
    for (int i = 0; i < 5; i++) {
      s.vector(LIGHTS, 12, 12 - 18 * i, 24, 3, 0x95587595, 0);
      s.vector(TIER, 12, 12 + (i - 2) * 11, 24, 4, 0x6c6589b9, 0);
    }
    s.vector(LIGHTS, 12, 12, 24, 38, 0x675996c9, 0);
    s.vector(LIGHTS, 12, 12, 24, 8, 0xffddf7ff, 0);
    for (int i = 0; i < 40; i++) {
      float x = 24 + i * 48, offset = (x - 960) / 970, y = 296 - 182 * offset * offset;
      s.line(x - 28, y - 93, x, y, 3, 0x995e738c);
      s.box(x - 13, y - 6, 26, 13, 4, 0xfff6feff);
      if (i % 4 == 1) {
        s.polygon(new float[] {x - 14, y, x + 14, y, x + 185, 547, x - 185, 547}, 0x217ee6ff);
        s.box(x - 32, y - 20, 64, 40, 20, 0x6ad3eeff);
      }
    }
    for (int side = 0; side < 2; side++) {
      int color = side == 0 ? left : right;
      for (int tier = 0; tier < 3; tier++) {
        float x = side == 0 ? 0 : 1920, dir = side == 0 ? 1 : -1;
        s.line(x, 275 + tier * 96, x + dir * 944, 356 + tier * 55, 11, alpha(color, 212));
      }
    }
    s.vector(BOARDS, 12, 12, 24, 17, 0xffa2d2e4, 0);
    s.vector(TURF, 12, 12, 24, 0, nba ? 0xffdb9857 : 0xff4f9d62, 0);
    for (int i = -5; i <= 5; i += 2) {
      float x = 960 + i * 112;
      s.polygon(
          new float[] {x, 536, x + 112, 536, 960 + (i + 1) * 300, 816, 960 + i * 300, 816},
          0x1fffffff);
    }
    s.vector(LINES, 12, 12, 24, 4, 0xdcffffff, 0);
    s.vector(nba ? RIM : GOAL, 12, 12, 24, 4, 0xaaffffff, 0);
    if (nba) s.vector(HOOPS, 12, 12, 24, 4, 0xdfffffff, 0);
  }

  private ArenaArt() {}
}
