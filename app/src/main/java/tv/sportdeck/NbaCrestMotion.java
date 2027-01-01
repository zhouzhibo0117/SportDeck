package tv.sportdeck;

import android.graphics.Path;
import android.graphics.PathMeasure;

/** Current ESPN NBA crests only. All anchors use the original, uncropped 300-unit square. */
final class NbaCrestMotion {
  private NbaCrestMotion() {}

  static boolean draw(CrestArt art, String id) {
    if (id == null) return false;
    switch (id) {
      case "1":
        NbaCrestFaces.hawks(art);
        break;
      case "2":
        NbaCrestWings.celtics(art);
        break;
      case "3":
        NbaCrestWings.pelicans(art);
        break;
      case "4":
        NbaCrestWings.bulls(art);
        break;
      case "5":
        NbaCrestTrails.cavaliers(art);
        break;
      case "6":
        NbaCrestFaces.mavericks(art);
        break;
      case "7":
        NbaCrestParts.nuggets(art);
        break;
      case "8":
        NbaCrestParts.pistons(art);
        break;
      case "9":
        NbaCrestTrails.warriors(art);
        break;
      case "10":
        NbaCrestTrails.rockets(art);
        break;
      case "11":
        NbaCrestParts.pacers(art);
        break;
      case "12":
        NbaCrestParts.clippers(art);
        break;
      case "13":
        NbaCrestTrails.lakers(art);
        break;
      case "14":
        NbaCrestParts.heat(art);
        break;
      case "15":
        NbaCrestWings.bucks(art);
        break;
      case "16":
        NbaCrestFaces.timberwolves(art);
        break;
      case "17":
        NbaCrestParts.nets(art);
        break;
      case "18":
        NbaCrestParts.knicks(art);
        break;
      case "19":
        NbaCrestWings.magic(art);
        break;
      case "20":
        NbaCrestTrails.sixers(art);
        break;
      case "21":
        NbaCrestTrails.suns(art);
        break;
      case "22":
        NbaCrestTrails.blazers(art);
        break;
      case "23":
        NbaCrestParts.kings(art);
        break;
      case "24":
        NbaCrestParts.spurs(art);
        break;
      case "25":
        NbaCrestTrails.thunder(art);
        break;
      case "26":
        NbaCrestParts.jazz(art);
        break;
      case "27":
        NbaCrestTrails.wizards(art);
        break;
      case "28":
        NbaCrestTrails.raptors(art);
        break;
      case "29":
        NbaCrestWings.grizzlies(art);
        break;
      case "30":
        NbaCrestWings.hornets(art);
        break;
      default:
        return false;
    }
    return true;
  }

  static final int WHITE = 0xffffffff, BLACK = 0xff000000, GOLD = 0xffffce57;
  static final double TURN = Math.PI * 2;

  // Reuse geometry across frames, without retaining a card, its canvas or its bitmap.
  private static final class Tools {
    final Path drawing = new Path(), outside = new Path(), section = new Path();
    final PathMeasure measure = new PathMeasure();
  }

  private static final ThreadLocal<Tools> TOOLS =
      new ThreadLocal<Tools>() {
        @Override
        protected Tools initialValue() {
          return new Tools();
        }
      };

  static Path pen() {
    Path p = TOOLS.get().drawing;
    p.rewind();
    return p;
  }

  static double power(CrestArt a) {
    return a.hit ? .79 : 1;
  }

  static double ease(double t, double from, double to) {
    double f = Math.min(1, Math.max(0, (t - from) / (to - from)));
    return f * f * (3 - 2 * f);
  }

  static double pulse(double t, double from, double peak, double to) {
    return ease(t, from, peak) * ease(t, to, peak);
  }

  // Alternating normalized time and value. Each track is a fixed constant, never built per draw.
  static double at(double t, double[] track) {
    for (int i = 2; i < track.length; i += 2) {
      if (t <= track[i]) {
        return track[i - 1] + (track[i + 1] - track[i - 1]) * ease(t, track[i - 2], track[i]);
      }
    }
    return track[track.length - 1];
  }

  static double visible(CrestArt a) {
    return ease(a.t, 0, .12) * ease(a.t, 1, .82);
  }

  static void move(CrestArt a, double x, double y) {
    a.c.translate((float) x, (float) y);
  }

  static void rotate(CrestArt a, double x, double y, double angle) {
    a.c.rotate((float) Math.toDegrees(angle), (float) x, (float) y);
  }

  static void piece(CrestArt a, Path mask, double x, double y, double rad, double dx, double dy) {
    a.c.save();
    move(a, dx, dy);
    rotate(a, x, y, rad);
    a.c.clipPath(mask);
    a.base();
    a.c.restore();
  }

  static void keep(CrestArt a, Path mask) {
    a.c.save();
    a.c.clipPath(mask);
    a.base();
    a.c.restore();
  }

  // Non-overlapping cutouts. Unlike erasing, the outer clip never touches the card behind a crest.
  static void except(CrestArt a, Path first, Path second) {
    Path edge = TOOLS.get().outside;
    edge.rewind();
    edge.setFillType(Path.FillType.EVEN_ODD);
    edge.addRect(-64, -64, 364, 364, Path.Direction.CW);
    edge.addPath(first);
    if (second != null) edge.addPath(second);
    keep(a, edge);
  }

  static void strip(
      CrestArt a,
      double x0,
      double y0,
      double x1,
      double y1,
      int color,
      double width,
      double alpha) {
    if (alpha <= .001) return;
    Path p = pen();
    p.moveTo((float) x0, (float) y0);
    p.lineTo((float) x1, (float) y1);
    a.stroke(p, color, width, alpha);
  }

  static void dot(CrestArt a, double x, double y, double r, int color, double alpha) {
    if (alpha > 0) a.fill(a.ellipse(x, y, r, r), color, alpha);
  }

  // Draw the visible interval along the actual curve so light stays attached at turns.
  static void trail(
      CrestArt a, Path p, double position, double span, double width, int color, double alpha) {
    if (position <= 0 || position - span >= 1 || alpha < .001) return;
    Tools work = TOOLS.get();
    PathMeasure m = work.measure;
    m.setPath(p, false);
    float length = m.getLength();
    work.section.rewind();
    if (m.getSegment(
        (float) Math.max(0, position - span) * length,
        (float) Math.min(1, position) * length,
        work.section,
        true)) {
      a.stroke(work.section, color, width, alpha);
    }
  }

  static void glint(CrestArt a, Path p, double position, double width, int color) {
    double alpha = visible(a);
    trail(a, p, position, .28, width * 1.8, color, alpha * .36);
    trail(a, p, position, .18, width, color, alpha);
    trail(a, p, position, .08, width * .46, WHITE, alpha);
  }
}
