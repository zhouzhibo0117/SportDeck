package tv.sportdeck;

import static tv.sportdeck.NbaCrestMotion.*;

import android.graphics.Path;

/** Paths run along cables, ball seams and letter strokes. All coordinates are logo-local. */
final class NbaCrestTrails {
  private NbaCrestTrails() {}

  private static final double[] LIFT = {0, 0, .13, -3.2, .55, 21, .66, 20, .95, -.9, 1, 0};
  private static final double[] BREAK = {0, 0, .17, -3, .44, 11, .6, 9, .86, -1.4, 1, 0};
  private static final double[] SPIN = {0, 0, .14, -.084, .51, .204, .67, .167, .86, -.022, 1, 0};

  static void rockets(CrestArt a) {
    double lift = power(a) * at(a.t, LIFT);
    double fire = ease(a.t, .05, .22) * ease(a.t, .81, .42) * power(a);
    a.c.save();
    move(a, 0, -lift);
    if (fire > .001) {
      jet(a, 124, 195, 90, 0, fire);
      jet(a, 174, 214, 100, 2.5, fire);
    }
    // The long red nozzle strokes always occlude the exhaust at the top.
    a.base();
    if (!a.small && !a.hit) {
      double hot = pulse(a.t, .36, .54, .8);
      a.spot(125, 237, 17, 0xffffb436, hot);
      a.spot(175, 254, 19, 0xffffb436, hot);
    }
    a.c.restore();
  }

  private static void jet(CrestArt a, int x, int y, int length, double phase, double fire) {
    double flutter = Math.sin(32 * a.t + phase);
    float h = (float) ((length + flutter * 5) * fire);
    float w = (float) (7.5 + 5.5 * fire);
    float drift = (float) (flutter * 2.5);
    a.c.save();
    move(a, x, y);
    a.spot(0, h * .39, 39, 0xffff620f, fire);
    a.spot(0, h * .67, 27, 0xffffae24, .65 * fire);
    Path p = pen();
    p.moveTo(-9, 0);
    p.quadTo(-w, h * .28f, -w, h * .65f);
    p.lineTo(-7, h * .54f);
    p.lineTo(-3 + drift, h * .95f);
    p.lineTo(1, h * .79f);
    p.lineTo(6 + drift, h);
    p.lineTo(10, h * .49f);
    p.lineTo(w, h * .60f);
    p.lineTo(9, 0);
    p.close();
    a.fill(p, 0xffff450f, fire);
    p.rewind();
    p.moveTo(-7, h * .06f);
    p.quadTo(-12, h * .31f, -7, h * .66f);
    p.lineTo(-4, h * .56f);
    p.lineTo(drift, h * .89f);
    p.lineTo(5, h * .63f);
    p.lineTo(7, h * .71f);
    p.lineTo(7, h * .06f);
    p.close();
    a.fill(p, 0xffffab17, fire);
    p.rewind();
    p.moveTo(-5, h * .11f);
    p.lineTo(-3, h * .53f);
    p.lineTo(0, h * .68f);
    p.lineTo(4, h * .46f);
    p.lineTo(5, h * .11f);
    p.close();
    a.fill(p, 0xfffffbd0, fire);
    if (!a.small) {
      strip(a, -18, h * .27, -19, h * .58, 0xffff9656, 2, fire * .68);
      strip(a, 18, h * .47, 18, h * .70, 0xffff9656, 2, fire * .68);
    }
    a.c.restore();
  }

  private static final int[][] CABLES = {
    {45, 68, 140},
    {59, 79, 119},
    {76, 84, 119},
    {96, 96, 97},
    {115, 103, 115},
    {131, 119, 133},
    {148, 140, 148},
    {164, 154, 157},
    {181, 172, 169},
    {197, 189, 177},
    {214, 207, 185},
    {231, 223, 193},
    {246, 240, 200}
  };

  static void warriors(CrestArt a) {
    a.base();
    double v = ease(a.t, .04, .85), x = 47 + 207 * v, y = 219 - 6 * v;
    for (int[] cable : CABLES) {
      double on = ease(Math.abs(x - cable[0]), 42, 0) * visible(a) * power(a);
      strip(
          a,
          cable[0],
          219 - .03 * (cable[0] - 47),
          cable[1],
          cable[2],
          0xfffff9b3,
          a.small ? 5.6 : 3.5,
          on);
    }
    glint(a, a.path("M46 219Q132 217 256 213"), v * 1.2, a.small ? 10 : 6, 0xfffff59a);
    a.spot(x, y, a.small ? 32 : 21, 0xfffff6b4, visible(a));
    dot(a, x, y, a.small ? 8 : 4.6, WHITE, visible(a));
    a.flash(91, 91, a.small ? 17 : 12, WHITE, pulse(a.t, .09, .28, .6) * power(a), 0);
  }

  static void cavaliers(CrestArt a) {
    a.base();
    Path blade = a.path("M199 112C263 7 120 75 67 172C15 265 157 212 248 161");
    glint(a, blade, ease(a.t, .04, .93) * 1.30, a.small ? 13 : 8, 0xffffdc7b);
    a.flash(245, 161, a.small ? 31 : 24, 0xffffecae, pulse(a.t, .57, .74, 1), -.56);
  }

  private static final int[][] SPEED = {
    {67, 113}, {58, 126}, {53, 140}, {43, 153}, {35, 168}, {30, 181}
  };

  static void lakers(CrestArt a) {
    double run = power(a) * at(a.t, BREAK);
    a.c.save();
    move(a, run, 0);
    a.base();
    a.c.restore();
    for (int j = 0; j < SPEED.length; j++) {
      int x = SPEED[j][0], y = SPEED[j][1];
      double v = ease(a.t, .05 + .023 * j, .78 + .024 * j);
      int color =
          a.dark ? (j % 2 == 1 ? 0xfff5edff : 0xffffbe12) : (j % 2 == 1 ? 0xff55238f : 0xffffad04);
      double end = v * 1.74;
      strip(
          a,
          x - 38 + 82 * Math.max(0, end - .74),
          y,
          x - 38 + 82 * Math.min(1, end),
          y,
          color,
          a.small ? 5 : 3.2,
          Math.sin(v * Math.PI));
    }
  }

  static void thunder(CrestArt a) {
    a.base();
    double z = ease(a.t, .02, .91);
    glint(
        a,
        a.path("M15 221L51 182L44 199L72 181L52 166L73 148"),
        z * 2.08,
        a.small ? 9 : 5,
        0xff53d6ff);
    glint(
        a, a.path("M221 104L258 86L242 103L287 80"), (z - .39) * 2.18, a.small ? 9 : 5, 0xffff923b);
    a.stroke(
        a.path("M67 100Q146 61 232 97Q215 169 151 209"),
        0xffc7eaff,
        a.small ? 7 : 3,
        pulse(a.t, .12, .43, .91) * .8);
    a.flash(236, 102, a.small ? 20 : 15, 0xff9ceafa, pulse(a.t, .35, .54, .78), 0);
  }

  private static final int[][] STARS = {
    {100, 22}, {125, 27}, {143, 46}, {149, 68}, {146, 93}, {133, 112}, {112, 124}, {86, 122},
    {65, 110}, {51, 90}, {49, 66}, {58, 44}, {75, 27}
  };

  static void sixers(CrestArt a) {
    a.base();
    int ink = a.dark ? WHITE : 0xff00428b;
    for (int i = 0; i < STARS.length; i++) {
      double v = pulse(a.t, .054 * i, .096 + .054 * i, .335 + .054 * i) * power(a);
      if (v <= .001) continue;
      int x = STARS[i][0], y = STARS[i][1];
      a.spot(x, y, a.small ? 26 : 18, a.dark ? 0xff68cbff : 0xff2478ff, v);
      Path star = pen();
      for (int j = 0; j < 10; j++) {
        double b = j * Math.PI / 5 - Math.PI / 2 + .14 * v;
        double r = (j % 2 == 1 ? .385 : 1) * (9.7 + 6 * v);
        float px = (float) (x + r * Math.cos(b)), py = (float) (y + r * Math.sin(b));
        if (j == 0) star.moveTo(px, py);
        else star.lineTo(px, py);
      }
      star.close();
      a.fill(star, ink, v);
      dot(a, x, y, 4 * v, a.dark ? 0xffcceeff : 0xffff4251, v);
    }
  }

  // Two valleys and the tip of each ray. The disc stays fixed while the outer tips flare.
  private static final int[][] RAYS = {
    {114, 120, 97, 116, 118, 105}, {118, 105, 97, 90, 135, 81}, {135, 81, 144, 38, 187, 60},
    {187, 60, 215, 34, 231, 70}, {231, 70, 263, 55, 254, 95}, {254, 95, 287, 112, 262, 134},
    {262, 134, 274, 172, 246, 177}, {246, 177, 225, 242, 183, 205}, {183, 205, 164, 214, 164, 202}
  };
  private static final int[][] TAIL = {{31, 184}, {24, 209}, {18, 234}, {13, 259}, {57, 265}};

  static void suns(CrestArt a) {
    double v = pulse(a.t, .02, .41, .98) * power(a);
    Path rays = pen();
    for (int[] r : RAYS) {
      rays.moveTo(r[0] + (191 - r[0]) * .06f, r[1] + (132 - r[1]) * .06f);
      rays.lineTo(
          (float) (r[2] + (r[2] - 191) * .155 * v), (float) (r[3] + (r[3] - 132) * .155 * v));
      rays.lineTo(r[4] + (191 - r[4]) * .06f, r[5] + (132 - r[5]) * .06f);
      rays.close();
    }
    a.fill(rays, 0xffffa200, visible(a));
    a.base();
    double z = 1.5 * ease(a.t, .13, .86);
    for (int[] ray : TAIL) {
      double from = Math.max(0, z - .5), to = Math.min(1, z);
      if (z <= 0 || z >= 1.5) continue;
      strip(
          a,
          ray[0] + 97 * from,
          ray[1] - 60 * from,
          ray[0] + 97 * to,
          ray[1] - 60 * to,
          0xfffff17e,
          a.small ? 6 : 4,
          v);
    }
    a.spot(202, 101, 77, 0xffffcd49, .52 * v);
  }

  static void blazers(CrestArt a) {
    a.c.save();
    rotate(a, 150, 150, at(a.t, SPIN) * power(a));
    a.base();
    for (int j = 0; j < 5; j++) {
      float r = 23.8f + j * 19.2f, x = 150 - r * .7071068f;
      Path p = pen();
      p.moveTo(2 * x - 21, 21);
      p.lineTo(x, x);
      p.arcTo(150 - r, 150 - r, 150 + r, 150 + r, -135, -90, false);
      double v = ease(a.t, .035 * j, .76 + .035 * j);
      double alpha = Math.sin(v * Math.PI) * power(a) * .94;
      trail(a, p, 1.34 * v, .34, a.small ? 9 : 8, 0xffff9589, alpha);
      a.c.save();
      rotate(a, 150, 150, Math.PI);
      trail(a, p, 1.34 * v, .34, a.small ? 9 : 8, 0xfffff6e9, alpha);
      a.c.restore();
    }
    a.c.restore();
  }

  static void wizards(CrestArt a) {
    a.base();
    double v = ease(a.t, .02, .66);
    a.spot(150, 274 - v * 161, a.small ? 35 : 25, 0xff94dfff, visible(a));
    glint(a, a.path("M150 279L150 110"), v * 1.23, a.small ? 13 : 9, 0xff7dcaff);
    a.flash(150, 70, a.small ? 38 : 32, 0xffffeab1, pulse(a.t, .36, .66, 1) * power(a), 0);
  }

  private static final String[] CLAWS = {
    "M224 76Q146 36 53 65", "M225 114Q110 122 24 194", "M221 164Q145 205 111 263"
  };

  static void raptors(CrestArt a) {
    a.base();
    for (int i = 0; i < CLAWS.length; i++) {
      Path scratch = a.path(CLAWS[i]);
      double v = ease(a.t, .04 + .085 * i, .75 + .08 * i);
      double alpha = Math.sin(v * Math.PI);
      // Split the two rims of a scratch, leaving the printed basketball contour intact.
      for (int side = -1; side <= 1; side += 2) {
        a.c.save();
        move(a, 0, side * 4 * alpha * power(a));
        trail(a, scratch, v * 1.54, .57, a.small ? 7 : 4, a.dark ? 0xffff375e : 0xff690c24, alpha);
        a.c.restore();
      }
      trail(a, scratch, v * 1.54, .23, a.small ? 5 : 2.6, a.dark ? 0xffffc6bf : 0xffffbc68, alpha);
    }
  }
}
