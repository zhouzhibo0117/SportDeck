package tv.sportdeck;

import static tv.sportdeck.NbaCrestMotion.*;

import android.graphics.Path;

/** Hinges and separate moving silhouettes, with fixed lettering and facial details. */
final class NbaCrestWings {
  private NbaCrestWings() {}

  private static final double[] FLUTTER = {
    0, 0, .10, -.19, .235, 1, .4, -.32, .56, .73, .74, -.14, 1, 0
  };
  private static final double[] BEAT = {0, 0, .12, -.14, .36, 1.07, .65, -.26, 1, 0};
  private static final double[] NOD = {0, 0, .18, -.3, .39, 1, .55, .78, .8, -.14, 1, 0};
  private static final double[] FOLD = {0, 0, .14, -.26, .44, 1, .65, .73, .85, -.08, 1, 0};
  private static final double[] SPREAD = {0, 0, .14, -.21, .46, 1, .64, .92, .83, -.09, 1, 0};

  static void hornets(CrestArt a) {
    double stroke = power(a) * at(a.t, a.hit ? BEAT : FLUTTER);
    // The gap between the upper wing edge and the antenna is transparent. Keep the antenna,
    // eyes and lower shoulder on the body while the white flight panels swing about the thorax.
    Path left = a.path("M-4 -6L94 -6L94 60L109 71L121 82L133 115L114 117L66 118L51 123L-4 123Z");
    Path right =
        a.path("M304 -6L206 -6L206 60L191 71L179 82L167 115L186 117L234 118L249 123L304 123Z");
    except(a, left, right);
    int navy = 0xff1b0962;
    a.fill(
        a.path(
            "M66 118Q97 113 120 98L140 114L130 125L75 121Z"
                + "M234 118Q203 113 180 98L160 114L170 125L225 121Z"),
        navy,
        1);
    double angle = .245 * stroke;
    for (int side = -1; side <= 1; side += 2) {
      // Extend the silver perimeter from the moving wing heel to the fixed shoulder.
      float x = (float) (150 + side * (25 + 64 * Math.cos(angle) + 6 * Math.sin(angle)));
      float y = (float) (111 - 64 * Math.sin(angle) + 6 * Math.cos(angle));
      Path joint = pen();
      joint.moveTo(x, y);
      joint.quadTo(150 + side * 75, (119 + y) * .5f, 150 + side * 86, 119);
      joint.lineTo(150 + side * 30, 118);
      joint.lineTo(150 + side * 30, 106);
      joint.close();
      a.fill(joint, navy, 1);
      joint.rewind();
      joint.moveTo(x, y);
      joint.quadTo(150 + side * 75, (119 + y) * .5f, 150 + side * 86, 119);
      a.stroke(joint, 0xffa5a5a9, 2.7, 1);
    }
    piece(a, left, 125, 111, .245 * stroke, 0, 0);
    piece(a, right, 175, 111, -.245 * stroke, 0, 0);
    // The coloured body overlaps the moving roots, exactly as in the resting silhouette.
    keep(a, a.path("M127 82L144 76L161 76L173 82L170 109L158 125L142 125L130 109Z"));
  }

  static void celtics(CrestArt a) {
    // Three individually hinged leaflets over the uninterrupted green field. The stalk is fixed.
    double l = pulse(a.t, 0, .32, .74) * power(a);
    double u = pulse(a.t, .11, .45, .85) * power(a);
    double r = pulse(a.t, .22, .56, 1) * power(a);
    a.base();
    int green = a.sample(136, 245);
    a.fill(
        a.path(
            "M105 96L148 92L188 94L203 123L194 152L232 155L248 186L228 231"
                + "L194 246L188 274L144 266L128 232L95 238L58 223L51 178L71 148L104 146Z"),
        green,
        1);
    a.fill(
        a.path("M143 188L155 188C152 215 159 238 174 249L170 262C148 248 141 228 143 188Z"),
        WHITE,
        1);
    a.c.save();
    rotate(a, 147, 185, .24 * l);
    keep(a, a.path("M58 151L111 147L131 163L148 178L143 198L132 224L118 235L66 235Z"));
    a.c.restore();
    a.c.save();
    rotate(a, 152, 185, -.24 * r);
    keep(a, a.path("M242 151L189 147L168 165L150 178L155 199L169 225L183 237L235 237Z"));
    a.c.restore();
    a.c.save();
    move(a, 0, -8 * u);
    rotate(a, 149, 178, .092 * u);
    keep(
        a,
        a.path(
            "M107 110L120 96L145 93L177 93L193 109L193 136L174 160L162 173L149 177L132 163L105"
                + " 137Z"));
    a.c.restore();
    dot(a, 149, 184, 20.5, WHITE, 1);
  }

  static void bulls(CrestArt a) {
    double nod = at(a.t, NOD) * power(a);
    a.c.save();
    move(a, 0, 8 * nod);
    rotate(a, 150, 222, -.021 * nod);
    a.base();
    double v = ease(a.t, .29, .91), air = pulse(a.t, .29, .52, 1) * power(a);
    int ink = a.dark ? 0xffd8f0ff : 0xff668194;
    for (int side = -1; side <= 1; side += 2) {
      a.c.save();
      move(a, 150 + side * 19, 240);
      Path first =
          a.path(
              side < 0
                  ? "M0 0C-2 17 -51 36 -65 19Q-68 13 -62 10"
                  : "M0 0C2 17 51 36 65 19Q68 13 62 10");
      trail(a, first, v * 1.48, .59, a.small ? 10 : 6, ink, air);
      if (!a.small) {
        Path second = a.path(side < 0 ? "M3 9Q-18 39 -54 36" : "M-3 9Q18 39 54 36");
        trail(a, second, v * 1.4, .5, 3.4, ink, .7 * air);
      }
      a.spot(side * (5 + 42 * v), 4 + 19 * v, 22, ink, air * .49);
      a.c.restore();
    }
    a.c.restore();
  }

  static void grizzlies(CrestArt a) {
    double left = power(a) * (pulse(a.t, 0, .2, .51) - .32 * pulse(a.t, .25, .42, .62));
    double right = power(a) * (pulse(a.t, .12, .32, .6) - .32 * pulse(a.t, .37, .54, .72));
    int navy = 0xff07103e, grey = 0xff707372;
    // The ears are rounded caps behind the forehead. The forehead covers both hinge lines.
    a.fill(
        a.path("M30 82Q55 42 100 34L100 58L45 86Z" + "M270 82Q245 42 200 34L200 58L255 86Z"),
        grey,
        1);
    a.fill(
        a.path("M36 86Q59 51 100 43L103 60L47 90Z" + "M264 86Q241 51 200 43L197 60L253 90Z"),
        navy,
        1);
    for (int side = -1; side <= 1; side += 2) {
      double twitch = side < 0 ? left : right;
      a.c.save();
      move(a, side * 5 * twitch, -7 * twitch);
      rotate(a, 150 + side * 79, 67, side * .24 * twitch);
      dot(a, 150 + side * 82, 60.5, 41, grey, 1);
      dot(a, 150 + side * 82, 60.5, 32.8, navy, 1);
      keep(a, a.ellipse(150 + side * 82, 60.5, 32.1, 32.1));
      a.c.restore();
    }
    a.fill(
        a.path(
            "M39 83L47 70L62 90ZM89 57L96 43L109 43L95 57Z"
                + "M261 83L253 70L238 90ZM211 57L204 43L191 43L205 57Z"),
        navy,
        1);
    keep(
        a,
        a.path(
            "M0 80L45 80Q72 66 95 57L100 41L100 33L200 33L200 41L205 57"
                + "Q228 66 255 80L300 80L300 300L0 300Z"));
    double gaze = pulse(a.t, .28, .52, 1);
    for (int side = -1; side <= 1; side += 2) {
      a.spot(150 + side * 34, 119, a.small ? 28 : 19, 0xffffab00, gaze);
      a.fill(a.ellipse(150 + side * 35, 119, a.small ? 7 : 4.2, 5), 0xfffff498, gaze);
    }
  }

  static void bucks(CrestArt a) {
    double spread = at(a.t, SPREAD) * power(a);
    Path left = a.path("M26 0L146 0L146 133L133 145L119 151L98 145L76 137L26 137Z");
    Path right = a.path("M274 0L154 0L154 133L167 145L181 151L202 145L224 137L274 137Z");
    except(a, left, right);
    a.fill(
        a.path(
            "M84 139L110 129L128 144L132 155L101 153Z"
                + "M216 139L190 129L172 144L168 155L199 153Z"),
        a.sample(110, 154),
        1);
    for (int side = -1; side <= 1; side += 2) {
      double angle = side * .174 * spread;
      int pivot = 150 + side * 42;
      a.c.save();
      rotate(a, pivot, 144, angle);
      keep(a, side < 0 ? left : right);
      a.flash(150 + side * 39, 18, a.small ? 17 : 12, 0xffffe9a6, pulse(a.t, .29, .52, .8), 0);
      a.c.restore();
    }
  }

  static void pelicans(CrestArt a) {
    double fold = at(a.t, FOLD) * power(a), tip = pulse(a.t, .30, .55, .89) * power(a);
    Path left = a.path("M0 78L138 78L138 104Q121 131 135 149Q124 162 120 185L0 191Z");
    Path right = a.path("M300 78L162 78L162 104Q179 131 165 149Q176 162 180 185L300 191Z");
    except(a, left, right);
    int blue = 0xff001e3f;
    a.fill(
        a.path(
            "M112 153L128 135L136 150L125 177L110 170Z"
                + "M188 153L172 135L164 150L175 177L190 170Z"),
        blue,
        1);
    for (int side = -1; side <= 1; side += 2) {
      a.c.save();
      rotate(a, 150 + side * 21, 151, side * .177 * fold);
      keep(a, side < 0 ? left : right);
      for (int j = 0; j < 4; j++) {
        double v = pulse(a.t, .1 + .095 * j, .25 + .093 * j, .52 + .1 * j) * power(a);
        int x = 150 + side * (60 - 11 * j), y = 132 + 8 * j;
        strip(a, x, y, x + side * (22 - 4 * j), y - 6, 0xffffe4a3, a.small ? 6 : 3.5, v);
      }
      a.c.restore();
    }
    if (tip > 0) {
      // Only the narrow red bill descends. Preserve the basketball seams on either side.
      piece(a, a.path("M143 137L157 137L152 187L148 187Z"), 150, 137, 0, 0, 6.5 * tip);
    }
  }

  static void magic(CrestArt a) {
    Path first =
        a.path(
            "M7 209L28 174L10 156L37 156L59 130L59 155L85 157L86 160" + "L60 179L59 202L43 190Z");
    Path second =
        a.path(
            "M37 145L60 108L41 90L72 90L94 56L94 90L120 90L123 93"
                + "L94 111L93 135L87 134L75 122Z");
    double v = pulse(a.t, .015, .39, .87) * power(a), w = pulse(a.t, .11, .56, 1) * power(a);
    except(a, first, second);
    piece(a, second, 77, 105, .30 * v, 6 * v, -22 * v);
    piece(a, first, 44, 171, .36 * w, -6 * w, -20 * w);
    a.flash(77 + 6 * v, 105 - 22 * v, a.small ? 24 : 18, 0xffa3dfff, pulse(a.t, .11, .34, .68), .3);
    a.flash(
        44 - 6 * w, 171 - 20 * w, a.small ? 24 : 17, 0xff93dfff, pulse(a.t, .31, .54, .89), -.28);
    if (!a.small) glint(a, a.path("M105 106Q172 30 251 96"), 1.4 * a.t - .15, 5, 0xff7fdbff);
  }
}
