package tv.sportdeck;

import static tv.sportdeck.NbaCrestMotion.*;

import android.graphics.Path;

/** Hand-drawn joints link rigid faces to parts of the crest that must stay still. */
final class NbaCrestFaces {
  private NbaCrestFaces() {}

  private static final double[] REAR = {0, 0, .19, -.132, .49, 1, .58, .98, .91, -.014, 1, 0};
  private static final double[] RISE = {0, 0, .19, 4.6, .49, -6, .61, -4, .91, 1, 1, 0};
  private static final double[] HOWL = {
    0, 0, .105, .015, .37, .94, .475, 1, .635, .94, .865, 0, 1, 0
  };
  private static final double[] DIVE = {
    0, 0, .21, -.38, .26, -.37, .475, 1, .54, .965, .88, -.04, 1, 0
  };

  // Use precisely the same pivot for the drawn contours and the clipped original artwork.
  private static final class Joint {
    double cx, cy, dx, dy, co, si, angle;

    void set(double x, double y, double tx, double ty, double radians) {
      cx = x;
      cy = y;
      dx = tx;
      dy = ty;
      co = Math.cos(radians);
      si = Math.sin(radians);
      angle = radians;
    }

    void apply(CrestArt a) {
      move(a, dx, dy);
      rotate(a, cx, cy, angle);
    }

    float x(double x, double y) {
      return (float) (cx + dx + (x - cx) * co - (y - cy) * si);
    }

    float y(double x, double y) {
      return (float) (cy + dy + (x - cx) * si + (y - cy) * co);
    }

    void line(Path p, double x, double y) {
      p.lineTo(x(x, y), y(x, y));
    }

    void quad(Path p, double ax, double ay, double bx, double by) {
      p.quadTo(x(ax, ay), y(ax, ay), x(bx, by), y(bx, by));
    }

    void cubic(Path p, double ax, double ay, double bx, double by, double ex, double ey) {
      p.cubicTo(x(ax, ay), y(ax, ay), x(bx, by), y(bx, by), x(ex, ey), y(ex, ey));
    }
  }

  private static final ThreadLocal<Joint> JOINT =
      new ThreadLocal<Joint>() {
        @Override
        protected Joint initialValue() {
          return new Joint();
        }
      };

  static void mavericks(CrestArt a) {
    double lean = at(a.t, REAR) * power(a);
    Joint head = JOINT.get();
    head.set(172, 126, -5 * lean, at(a.t, RISE) * power(a), -.525 * lean);

    // The Dallas contours were traced at 500 units. The two conversions cancel for each bitmap.
    int blue = a.sample(193, 212);
    a.c.save();
    a.c.scale(.6f, .6f);
    Path p = pen();
    p.setFillType(Path.FillType.EVEN_ODD);
    p.addRect(-50, -50, 550, 550, Path.Direction.CW);
    p.addPath(a.path("M126 86L126 26L219 -8L276 -8L276 80Z"));
    dallasLayer(a, p);
    p.setFillType(Path.FillType.WINDING);

    a.c.save();
    a.c.clipPath(a.path("M123 87L123 24L218 -9L278 -9L278 85Z"));
    float high = (float) (36 - 45 * Math.min(0, lean));
    for (int i = 0; i < 2; i++) {
      p.rewind();
      p.moveTo(123, 72 + 5 * i);
      p.quadTo(196, high + 5 * i, 284, 38 + 4 * i);
      p.lineTo(284, 108);
      p.lineTo(120, 108);
      p.close();
      a.fill(p, i == 0 ? WHITE : BLACK, 1);
    }
    dallasLayer(a, a.path("M240 47L284 48L284 88L250 88Z"));
    a.c.restore();

    a.fill(a.path("M120 81L145 73L151 90L120 89Z"), BLACK, 1);
    a.fill(
        a.path(
            "M149 88L172 70L245 53L276 85L284 130L298 164L302 209L277 259"
                + "L277 312L295 373L251 402L201 388L161 348L139 246Z"),
        BLACK,
        1);
    // The basketball appears in the gap between the rising jaw and stationary neck.
    a.fill(a.path("M140 223L238 198L280 307L254 407Q197 397 130 346Z"), BLACK, 1);
    a.fill(a.path("M199 233L285 268L307 378L264 400C208 382 175 308 199 233Z"), blue, 1);
    a.c.save();
    head.apply(a);
    a.fill(a.path("M107 207C125 275 125 350 169 387Q201 411 263 400L282 352L227 235Z"), BLACK, 1);
    a.c.restore();

    // Leave the white outside stroke on the neck. Only its short inside edge meets the jaw.
    p.rewind();
    p.addPath(
        a.path(
            "M163 89Q70 189 145 253Q120 249 106 232Q113 263 124 280Q110 275 99 257"
                + "Q113 301 152 342Q113 336 98 323Q164 459 317 422C248 427 198 408 177.5 373.5"
                + "C190 377 201 376 210 370Q155 322 133 264"));
    p.cubicTo(145, 271, head.x(139, 273), head.y(139, 273), head.x(155, 269), head.y(155, 269));
    head.line(p, 155, 221);
    p.lineTo(180, 123);
    p.close();
    a.fill(p, WHITE, 1);
    a.c.save();
    a.c.clipPath(a.path("M0 0L500 0L500 500L321 500L317 422C248 427 198 408 177.5 373.5L0 373.5Z"));
    head.apply(a);
    dallasLayer(
        a,
        a.path(
            "M143 140L149 75L146 62L199 15L250 12L228 35L230 57L281 86"
                + "L286 137L299 163L301 213L285 266L280 310L297 373L262 400Q204 406 177 373"
                + "Q153 337 140 270L141 214Z"));
    a.fill(a.path("M142 221L132.5 254Q136 325 178 374L197 365L179 245Z"), WHITE, 1);
    a.fill(a.path("M136 265Q144 270 154 269L189 346Q147 308 136 265Z"), BLACK, 1);
    a.c.restore();

    float ex = head.x(225, 39), ey = head.y(225, 39);
    p.rewind();
    p.moveTo(ex, ey);
    p.quadTo((ex + 286) / 2, Math.min(ey + 1, 33), 286, 39);
    p.lineTo(289, 50);
    head.line(p, 240, 70);
    head.line(p, 215, 58);
    p.close();
    a.fill(p, BLACK, 1);
    p.rewind();
    p.moveTo(head.x(241, 22), head.y(241, 22));
    p.lineTo(ex, ey);
    p.quadTo((ex + 286) / 2, Math.min(ey + 1, 33), 286, 39);
    a.stroke(p, WHITE, 4.5, 1);
    a.c.restore();
  }

  private static void dallasLayer(CrestArt a, Path mask) {
    a.c.save();
    a.c.clipPath(mask);
    a.c.scale(5f / 3, 5f / 3);
    a.base();
    a.c.restore();
  }

  static void timberwolves(CrestArt a) {
    a.base();
    double open = at(a.t, HOWL);
    if (open > .0001) {
      Joint jaw = JOINT.get();
      jaw.set(183, 130, 6.2 * open, 1.8 * open, open * (a.hit ? .72 : .84));
      drawJaw(a, jaw, open);
    }
    for (int i = 0; i < (a.small ? 1 : 2); i++) {
      double v = ease(a.t, .29 + i * .15, .78 + i * .15);
      float r = (float) (11 + v * (a.small ? 29 : 33));
      Path p = pen();
      p.addArc(212 - r, 118 - r, 212 + r, 118 + r, -65.3f, 81.9f);
      a.stroke(p, WHITE, a.small ? 6.2 : 3.3, .97 * Math.sin(v * Math.PI));
    }
    a.flash(111, 76, a.small ? 18 : 13, 0xffa2ff8e, pulse(a.t, .51, .69, .94) * power(a), .4);
  }

  private static void drawJaw(CrestArt a, Joint jaw, double open) {
    double opacity = ease(open, 0, .065);
    int blue = 0xff1a428a;
    // Uncover the grey panel, stopping at the seam below the chin and at the upper canine.
    a.fill(
        a.path("M209.7 104L215 104L221 116L222 131L218.7 141.6L201 141.4L186 130L189 115Z"),
        0xffbbc4c7,
        opacity);
    Path p = pen();
    p.moveTo(195, 105);
    p.lineTo(209.7f, 104);
    p.quadTo(205.3f, 116.5f, 191.4f, 122.6f);
    jaw.cubic(p, 193, 121.5, 196, 117.2, 194.7, 109.3);
    jaw.quad(p, 200, 110.5, 203.6, 114.2);
    jaw.line(p, 204.4, 109.5);
    jaw.quad(p, 221.9, 117.1, 217, 132);
    jaw.quad(p, 216, 136, 214, 138.1);
    p.cubicTo(jaw.x(202, 137.5), jaw.y(202, 137.5), 188, 155, 183, 174);
    p.lineTo(171, 175);
    p.lineTo(173, 143);
    p.lineTo(185, 121);
    p.close();
    a.fill(p, blue, opacity);
    p.rewind();
    p.moveTo(187, 122);
    p.lineTo(202, 112);
    jaw.line(p, 198.5, 113);
    jaw.line(p, 196, 125);
    p.lineTo(186, 128);
    p.close();
    a.fill(p, blue, opacity * (1 - ease(open, .35, .51)));
    p.rewind();
    p.moveTo(174, 115);
    p.lineTo(193.6f, 105);
    p.cubicTo(186, 116, 181, 125, jaw.x(187, 128.3), jaw.y(187, 128.3));
    jaw.cubic(p, 192, 131.4, 201, 119, 208.7, 120.8);
    jaw.quad(p, 215.4, 121, 211.4, 132.1);
    p.cubicTo(jaw.x(203, 129), jaw.y(203, 129), 182, 151, 169.6f, 175.5f);
    p.lineTo(159, 158);
    p.close();
    a.fill(p, WHITE, opacity);
    // Both incisors and their blue outline travel together. The upper muzzle never moves.
    a.c.save();
    jaw.apply(a);
    a.fill(
        a.path(
            "M197 120.4Q197.5 116.5 196.3 111.8Q200.5 114.2 202.7 118.3Z"
                + "M205.3 117.6L205.7 111.8Q209 113.1 210.6 117.4Z"),
        WHITE,
        opacity);
    a.c.restore();
  }

  static void hawks(CrestArt a) {
    double f = at(a.t, DIVE) * power(a);
    Joint head = JOINT.get();
    head.set(130, 119, 52 * f, 35 * f, .33 * f);
    int red = 0xffe9072b;
    a.base();
    a.fill(
        a.path(
            "M53 78L61 67L92 59L101 63Q148 45 200 92C264 149 231 230 153 238"
                + "L78 220L54 214L29 196L42 129Z"),
        WHITE,
        1);
    Path p = pen();
    p.moveTo(101, 62);
    p.cubicTo(
        blend(190, head.x(190, 84), .67),
        blend(84, head.y(190, 84), .67),
        head.x(170, 91),
        head.y(170, 91),
        head.x(187, 101),
        head.y(187, 101));
    head.cubic(p, 249, 136, 241, 211, 154.5, 224);
    head.cubic(p, 161, 214, 165, 206, 161, 204);
    p.cubicTo(
        head.x(149, 196),
        head.y(149, 196),
        blend(109, head.x(109, 205), .38),
        blend(205, head.y(109, 205), .38),
        77,
        221);
    // Paint a white outline only where the bill passes in front of the fixed ring.
    a.c.save();
    a.c.clipRect(117, 52, 310, 308);
    a.stroke(p, WHITE, 18, 1);
    a.fill(p, WHITE, 1);
    a.c.restore();
    p.lineTo(55, 221);
    p.lineTo(31.9f, 202.1f);
    p.quadTo(
        blend(91, head.x(91, 176), .57),
        blend(176, head.y(91, 176), .57),
        blend(108, head.x(108, 173.5), .69),
        blend(173.5, head.y(108, 173.5), .69));
    p.quadTo(
        blend(95, head.x(95, 181), .66),
        blend(181, head.y(95, 181), .66),
        blend(84.5, head.x(84.5, 195), .5),
        blend(195, head.y(84.5, 195), .5));
    p.cubicTo(
        blend(130, head.x(130, 172), .77),
        blend(172, head.y(130, 172), .77),
        head.x(197, 160),
        head.y(197, 160),
        head.x(187.5, 186.5),
        head.y(187.5, 186.5));
    head.cubic(p, 204, 174, 210, 151, 188, 136);
    head.quad(p, 171, 124, 159, 111);
    p.cubicTo(
        head.x(149, 102),
        head.y(149, 102),
        blend(125, head.x(125, 97), .62),
        blend(97, head.y(125, 97), .62),
        46.8f,
        73.7f);
    p.lineTo(66, 57);
    p.lineTo(95, 58);
    p.close();
    a.fill(p, red, 1);
    piece(
        a,
        a.path("M101 104L123 102L151 112L151 139L101 139Z"),
        130,
        119,
        head.angle - .04 * Math.max(0, f),
        head.dx,
        head.dy);
    double wind = pulse(a.t, .29, .445, .68);
    a.c.save();
    move(a, 12 * (1 - wind), 0);
    a.fill(
        a.path("M6 96Q63 106 118 138Q52 119 6 96ZM22 135Q67 138 96 156Q57 151 22 135Z"), red, wind);
    a.c.restore();
  }

  private static float blend(double start, float end, double amount) {
    return (float) (start + (end - start) * amount);
  }
}
