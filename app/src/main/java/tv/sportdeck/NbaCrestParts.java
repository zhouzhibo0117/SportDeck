package tv.sportdeck;

import static tv.sportdeck.NbaCrestMotion.*;

import android.graphics.Path;

/** Moving marks and ball panels, composed in front of their own fixed backgrounds. */
final class NbaCrestParts {
  private NbaCrestParts() {}

  private static final double[] SWING = {0, 0, .25, 1, .44, -.29, .55, .12, .68, 0, 1, 0};
  private static final double[] PRESS = {0, 0, .19, .31, .34, 1, .52, -.28, .74, .13, 1, 0};
  private static final double[] RUN = {0, 0, .25, -.27, .52, 1, .72, .8, .92, -.035, 1, 0};
  private static final double[] PITCH = {0, 0, .22, -.52, .46, 1, .77, -.2, 1, 0};
  private static final double[] TOSS = {0, 0, .19, -.43, .51, 1, .66, .86, .89, -.09, 1, 0};
  private static final double[] TWIRL = {0, 0, .13, -.042, .55, .32, .68, .31, .93, -.012, 1, 0};
  private static final double[] BALL = {0, 0, .2, 7, .43, -14, .68, 3, .82, -1, 1, 0};
  private static final double[] BUMP = {0, 0, .24, 0, .47, -11, .74, 2, 1, 0};
  private static final double[] DROP = {0, 0, .24, -14, .48, 5, .65, -2, .84, .8, 1, 0};
  private static final double[] CLICK = {0, 0, .11, -.09, .62, .976, .83, .866, 1, TURN / 7};
  private static final double[] BASS = {0, 0, .24, 20, .43, -9, .59, 7, .8, -1, 1, 0};
  private static final double[] ECHO = {0, 0, .17, -4, .39, 13, .55, -6, .74, 5, 1, 0};

  static void nuggets(CrestArt a) {
    double swing = at(a.t, SWING) * power(a);
    a.base();
    // Two complete pickaxes, layered behind the snow and the ball.
    dot(a, 150, 150, 115, a.sample(150, 175), 1);
    a.c.save();
    rotate(a, 150, 150, .14 * swing);
    a.fill(
        a.path(
            "M47 176Q39 146 58 101L56 99L64 86L67 88Q94 53 131 46Q100 62 79 92L93 102L91 104L235"
                + " 198L245 201Q245 210 235 216L228 207L84 116L82 119L68 110Q51 137 47 176Z"),
        0xffffc600,
        1);
    a.c.restore();
    a.c.save();
    rotate(a, 150, 150, -.14 * swing);
    strip(a, 149, 162, 169, 149, 0xff001d3f, 4, 1);
    a.fill(
        a.path(
            "M254 176Q262 146 243 101L245 99L237 86L234 88Q207 53 170 46Q201 62 222 92L208 102L210"
                + " 104L66 198L56 201Q56 210 66 216L73 207L217 116L219 119L233 110Q250 137 254"
                + " 176Z"),
        0xffffc600,
        1);
    a.c.restore();
    keep(a, a.path("M103 102L150 38L172 56L202 104L169 107L150 131L132 108Z"));
    keep(a, a.ellipse(150, 217, 38, 38));
    a.flash(150, 150, a.small ? 29 : 22, GOLD, pulse(a.t, .31, .46, .75), 0);
    if (!a.small)
      for (int j = 0; j < 6; j++) {
        double angle = j * TURN / 6 + .35, v = ease(a.t, .4, .94), r = 8 + 37 * v;
        double dx = Math.cos(angle), dy = Math.sin(angle);
        strip(
            a,
            150 + dx * r,
            150 + dy * r,
            150 + dx * (r + 8),
            150 + dy * (r + 8),
            GOLD,
            3,
            pulse(a.t, .38, .55, .94));
      }
  }

  static void pistons(CrestArt a) {
    a.base();
    double press = at(a.t, PRESS) * power(a);
    double hot = pulse(a.t, .16, .355, .64);
    int crimson = 0xffe9072b;
    for (int j = 0; j < 2; j++) {
      a.c.save();
      if (j == 1) rotate(a, 150, 150, Math.PI);
      a.c.clipPath(a.ellipse(150, 150, 107.5, 107.5));
      a.fill(a.path("M36 32L264 32L264 129L232 129L232 106L68 106L68 129L36 129Z"), crimson, 1);
      Path p = pen();
      float y = (float) (69.5 + press * 14);
      p.moveTo(41, 138);
      p.cubicTo(51, 86, 113, y, 150, y);
      p.cubicTo(187, y, 249, 86, 259, 138);
      a.stroke(p, WHITE, 5.8, 1);
      a.spot(150, y, 46, 0xffffac7e, hot * .91);
      a.c.restore();
    }
  }

  static void pacers(CrestArt a) {
    double run = at(a.t, RUN) * power(a);
    a.base();
    // The three inlets feed into the rotating panel. A short bridge keeps each yellow
    // stripe continuous where it meets the ball, even while the seam moves.
    double angle = run * .158;
    int navy = 0xff0c243f, yellow = 0xfffed51f;
    dot(a, 190, 118.5, 73.5, navy, 1);
    piece(a, a.ellipse(190, 118.5, 73.5, 73.5), 190, 118.5, angle, 0, 0);
    for (int j = 0; j < 3; j++) {
      float y = j == 0 ? 80 : j == 1 ? 124 : 169.5f;
      float x = j == 1 ? 132 : 147;
      float xx = (float) (190 + (x - 190) * Math.cos(angle) - (y - 118.5) * Math.sin(angle));
      float yy = (float) (118.5 + (x - 190) * Math.sin(angle) + (y - 118.5) * Math.cos(angle));
      Path p = pen();
      p.moveTo(99, y);
      p.cubicTo(117, y, xx - 12, yy, xx, yy);
      a.stroke(p, yellow, j == 1 ? 6.4 : 5.9, 1);
      p.rewind();
      p.moveTo(72 - .23f * y, y);
      p.lineTo(99, y);
      p.cubicTo(117, y, xx - 12, yy, xx, yy);
      glint(a, p, ease(a.t, j * .08, .64 + j * .071) * 1.35, a.small ? 9 : 5.5, 0xfffff8b8);
    }
    a.spot(228, 119, 41, 0xffffe268, pulse(a.t, .27, .55, .86) * .64);
  }

  static void clippers(CrestArt a) {
    double pitch = at(a.t, PITCH) * power(a);
    a.base();
    // Clear the ship inside the compass, retaining the outer C.
    Path deck =
        a.path(
            "M111 61L189 61Q194 109 219 135L219 147L204 149L221 163"
                + "L201 201L180 234L150 237L120 234L99 201L79 163L96 149L81 147L81 135"
                + "Q106 109 111 61Z");
    dot(a, 150, 150, 100, WHITE, 1);
    a.c.save();
    a.c.clipPath(a.ellipse(150, 150, 100, 100));
    move(a, 0, -8 * pitch);
    rotate(a, 150, 144, -.034 * pitch);
    keep(a, deck);
    a.c.restore();
    int navy = 0xff07103e;
    a.fill(
        a.path(
            "M137 42L150 42L150 93ZM150 196L137 199L141 250L150 258Z"
                + "M36 150L110 150L94 164L36 157Z"
                + "M264 150L190 150L206 164L264 157Z"),
        navy,
        1);
    a.fill(a.path("M150 43L161 53L150 93ZM150 130L161 249L150 249Z"), WHITE, 1);
    double v = ease(a.t, .22, .96), lift = pulse(a.t, .18, .48, 1);
    a.c.save();
    move(a, 150, 215 - 5 * pitch);
    for (int side = -1; side <= 1; side += 2) {
      Path wave = a.path(side < 0 ? "M-3 -9Q-38 -30 -107 -8" : "M3 -9Q38 -30 107 -8");
      trail(a, wave, v * 1.5, .58, a.small ? 9 : 6, 0xff48c1eb, lift);
      if (!a.small) {
        Path foam = a.path(side < 0 ? "M-3 1Q-38 -17 -105 2" : "M3 1Q38 -17 105 2");
        trail(a, foam, v * 1.48, .48, 3, 0xff98ebff, lift);
      }
    }
    a.c.restore();
  }

  static void heat(CrestArt a) {
    double toss = power(a) * at(a.t, TOSS), heat = pulse(a.t, .17, .53, 1) * power(a);
    Path ball = a.path("M66 118L234 118L234 300L25 300L25 156L66 156Z");
    Path fire = a.path("M137 -6L235 -6L235 79Q182 67 137 70Z");
    except(a, ball, fire);
    // Extend both rim colours beyond the cut along their original curves. Two adjacent
    // anti-aliased clip edges would show a hairline of stadium through the white paint.
    a.fill(a.path("M60 129Q150 157 240 129L240 149.6Q150 172 60 149.6Z"), BLACK, 1);
    a.fill(a.path("M55 131Q150 162.2 245 131L245 143.3Q150 168.4 55 143.3Z"), WHITE, 1);
    float dx = (float) (-7 * toss), dy = (float) (16 * toss);
    // The upper flame tips stay behind the hoop while the lower fireball drops.
    flameLink(a, 121, 208, 117, 206, dx, dy, BLACK);
    flameLink(a, 123.5f, 128.5f, 120.5f, 129.5f, dx, dy, 0xffb3002b);
    flameLink(a, 132, 163, 132, 163, dx, dy, 0xffb3002b);
    flameLink(a, 167, 177, 167, 175, dx, dy, 0xffb3002b);
    flameLink(a, 181, 206, 180, 203, dx, dy, 0xffb3002b);
    a.c.save();
    move(a, dx, dy);
    a.c.clipRect(0, 130, 300, 300);
    a.c.clipPath(
        a.path(
            "M113 130L209 130L198 137L190 140L182.5 145L181.8 148.7Q191 148 201 151"
                + "L194 159L202 300L25 300L29 163L73 154L94 146Q109 139 113 130Z"));
    a.base();
    a.c.restore();
    a.c.save();
    a.c.clipPath(a.path("M121 -15L250 -15L250 80Q192 67 121 71Z"));
    a.fill(a.path("M151 63L210 67L207 85L146 85Z"), BLACK, 1);
    a.fill(a.path("M155 62L182 56L176 82L150 82ZM188 61L206 64L203 83L181 83Z"), 0xffffa200, 1);
    rotate(a, 180, 70, .18 * heat * Math.sin(a.t * 18));
    keep(a, a.path("M138 -10L236 -10L236 75Q176 65 138 69Z"));
    a.c.restore();
    a.spot(191, 51, 29, 0xffffab26, heat * .74);
    if (!a.small)
      for (int i = 0; i < 2; i++) {
        double p = ease(a.t, .22 + .14 * i, 1);
        a.fill(
            a.ellipse(196 + 26 * i + 6 * Math.sin(6 * a.t), 53 - p * 48, 2.7, 5.3),
            0xffffb826,
            Math.sin(Math.PI * p));
      }
  }

  private static void flameLink(
      CrestArt a, float x1, float x2, float u1, float u2, float dx, float dy, int color) {
    Path p = pen();
    p.moveTo(x1, color == BLACK ? 117 : 115);
    p.lineTo(x2, color == BLACK ? 117 : 115);
    p.cubicTo(x2, 121, u2 + dx + 1, 126 + dy, u2 + dx, 131 + dy);
    p.lineTo(u1 + dx, 131 + dy);
    p.cubicTo(u1 + dx + 1, 126 + dy, x1, 121, x1, 117);
    p.close();
    a.fill(p, color, 1);
  }

  static void nets(CrestArt a) {
    double spin = at(a.t, TWIRL) * power(a);
    Path letter = a.path("M111 55L191 55L191 125L188 142L196 157L196 219Q196 242 171 246L111 246Z");
    a.c.save();
    rotate(a, 150, 150, spin);
    a.base();
    a.fill(letter, WHITE, 1);
    a.stroke(a.path("M103 94Q151 116 196 142M103 201Q152 212 206 198"), BLACK, 7.6, 1);
    a.c.restore();
    a.fill(a.path("M108 54L189 54L188 142L198 163L198 218Q196 244 172 246L108 246Z"), WHITE, 1);
    keep(a, letter);
  }

  static void knicks(CrestArt a) {
    double ball = at(a.t, BALL) * power(a), title = at(a.t, BUMP) * power(a);
    a.c.save();
    move(a, 0, title);
    a.base();
    // A dark backing inside the triangle keeps the circular rim intact on the rebound.
    int blue = 0xff00408d;
    dot(a, 150, 181.5, 52.6, blue, 1);
    move(a, 0, ball - title);
    dot(a, 150, 181.5, 54.4, blue, 1);
    keep(a, a.ellipse(150, 181.5, 51, 51));
    a.c.restore();
    double v = ease(a.t, .31, .78);
    for (int side = -1; side <= 1; side += 2) {
      Path p = pen();
      p.moveTo(150 + 95 * side, 68);
      p.lineTo(150 + 114 * side, 45);
      trail(a, p, 1.65 * v, .73, a.small ? 7 : 5, 0xffff8c10, pulse(a.t, .25, .42, .88));
    }
  }

  static void kings(CrestArt a) {
    double drop = at(a.t, DROP) * power(a);
    Path crown = a.path("M20 0L280 0L280 90L20 90Z");
    except(a, crown, null);
    a.fill(a.path("M29.5 73L270.5 73L270.5 92L29.5 92Z"), WHITE, 1);
    a.fill(a.path("M39.6 73L260.4 73L260.4 92L39.6 92Z"), a.sample(64, 91), 1);
    piece(a, crown, 150, 86, 0, 0, drop);
    double side = pulse(a.t, .34, .51, .78);
    for (int x = 92; x <= 208; x += 116)
      a.flash(x, 24 + drop, a.small ? 21 : 13, 0xffffce61, side, 0);
    a.flash(150, 24 + drop, a.small ? 21 : 13, 0xffffce61, pulse(a.t, .47, .67, .88), 0);
  }

  static void spurs(CrestArt a) {
    double angle = at(a.t, CLICK), alpha = visible(a);
    a.base();
    int metal = a.sample(99, 212);
    Path hub =
        a.path(
            "M90.6 192.8L103.5 207.3L106.7 209L133.4 207.6L116 221.7L130.4 237.6"
                + "L108.6 231.9L102.6 253L94.5 233.4L75.1 240.4L87 222.2L70.4 210.6L91.5 209.7Z");
    a.fill(hub, BLACK, alpha);
    a.stroke(hub, BLACK, 1.8, alpha);
    Path p = pen();
    for (int j = 0; j < 14; j++) {
      double b = -1.86 + j * Math.PI / 7 + angle, r = j % 2 == 1 ? 15.45 : 32.8;
      float x = (float) (98.2 + r * Math.cos(b)), y = (float) (220.4 + r * Math.sin(b));
      if (j == 0) p.moveTo(x, y);
      else p.lineTo(x, y);
    }
    p.close();
    a.fill(p, metal, alpha);
    a.fill(a.path("M113 188L119 189L101 218L97 216Z"), metal, alpha);
    dot(a, 98.2, 220.4, 6.6, BLACK, alpha);
    a.flash(128, 207, a.small ? 22 : 15, WHITE, pulse(a.t, .47, .63, .88), -.16);
  }

  static void jazz(CrestArt a) {
    double beat = at(a.t, BASS) * power(a), echo = at(a.t, ECHO) * power(a);
    Path ball = a.path("M0 135L99 135L111 165L123 172L124 257L0 257Z");
    Path flag = a.path("M132 30L300 30L300 114L132 114Z");
    // A straight parallelogram connects the two rigid note pieces through both beats.
    Path stem = pen();
    stem.moveTo(134.6f, (float) (113 + echo));
    stem.lineTo(150, (float) (113 + echo));
    stem.lineTo(123, (float) (172 + beat));
    stem.lineTo(105, (float) (172 + beat));
    stem.close();
    a.fill(stem, a.sample(181, 88), 1);
    piece(a, flag, 160, 108, 0, 0, echo);
    piece(a, ball, 65, 190, 0, 0, beat);
    int ink = a.dark ? 0xffc3afff : 0xff613ca1;
    for (int i = 0; i < 2; i++) {
      double v = ease(a.t, .13 + i * .35, .59 + i * .35), r = (18 + 24 * v) * (i == 1 ? .71 : 1);
      a.stroke(
          a.ellipse(68, 265 - 11 * i, r, 5 * v + .3),
          ink,
          a.small ? 5 : 3,
          Math.sin(Math.PI * v) * .92);
    }
  }
}
