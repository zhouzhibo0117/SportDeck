package tv.sportdeck;

import android.graphics.*;
import java.util.HashMap;

/** A transparent, bounded layer in the badge's local coordinate system. */
final class CrestArt {
  private static final int[] NORMAL = {
    0, 800, 760, 800, 780, 660, 860, 700, 620, 840, 800, 620, 810, 650, 760, 740,
    850, 720, 640, 780, 850, 750, 780, 700, 600, 600, 820, 760, 640, 710, 740
  };
  private static final int[] SCORE = {
    0, 490, 480, 490, 480, 420, 520, 450, 410, 520, 500, 400, 500, 420, 470, 470,
    520, 460, 410, 490, 520, 470, 490, 440, 390, 400, 510, 470, 420, 440, 460
  };
  private static final int GOLD = 0xffffcd4d;
  private static final Xfermode DIM = new PorterDuffXfermode(PorterDuff.Mode.DST_IN);
  private static final Xfermode ADD = new PorterDuffXfermode(PorterDuff.Mode.ADD);
  private final Paint image = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF box = new RectF();
  private final HashMap<String, Path> strokes = new HashMap<>();
  private final Path oval = new Path();
  private final AndroidPaths icons = new AndroidPaths();
  Canvas c;
  Bitmap bitmap;
  float t;
  boolean hit, dark, small;

  CrestArt() {
    ink.setStrokeCap(Paint.Cap.ROUND);
    ink.setStrokeJoin(Paint.Join.ROUND);
  }

  static int duration(CrestTimeline.Play play, ClubFilm film, float height) {
    if (film != null) return play.duration(film.normal, film.score, height <= 75);
    int id = Integer.parseInt(play.id);
    return play.duration(NORMAL[id], SCORE[id], height <= 75);
  }

  void base() { layer(bitmap, 255); }

  void layer(Bitmap b, int alpha) {
    image.setAlpha(alpha);
    c.drawBitmap(b, null, box, image);
    image.setAlpha(255);
  }

  int sample(double x, double y) {
    int px = (int) ((x - box.left) * bitmap.getWidth() / box.width());
    int py = (int) ((y - box.top) * bitmap.getHeight() / box.height());
    return bitmap.getPixel(Math.max(0, Math.min(bitmap.getWidth() - 1, px)),
        Math.max(0, Math.min(bitmap.getHeight() - 1, py)));
  }

  Path path(String svg) {
    Path p = strokes.get(svg);
    if (p == null) {
      p = new Path();
      new VectorPath(svg).plot(AndroidPaths.sink(p));
      strokes.put(svg, p);
    }
    return p;
  }

  Path ellipse(double x, double y, double rx, double ry) {
    oval.rewind();
    oval.addOval((float) (x - rx), (float) (y - ry), (float) (x + rx), (float) (y + ry),
        Path.Direction.CW);
    return oval;
  }

  void fill(Path shape, int color, double alpha) { stroke(shape, color, 0, alpha); }

  void stroke(Path shape, int color, double width, double alpha) {
    if (alpha <= 0) return;
    ink.setColor(color);
    ink.setAlpha((int) Math.round(255 * Math.min(1, alpha)));
    ink.setStyle(width > 0 ? Paint.Style.STROKE : Paint.Style.FILL);
    ink.setStrokeWidth((float) width);
    c.drawPath(shape, ink);
  }

  void spot(double x, double y, double radius, int color, double alpha) {
    if (radius <= 0 || alpha <= 0) return;
    ink.setShader(new RadialGradient((float) x, (float) y, (float) radius, color,
        color & 0xffffff, Shader.TileMode.CLAMP));
    fill(ellipse(x, y, radius, radius), color, alpha);
    ink.setShader(null);
  }

  void flash(double x, double y, double r, int color, double alpha, double angle) {
    if (alpha < .002) return;
    spot(x, y, r * 1.8, color, .78 * alpha);
    c.save();
    c.translate((float) x, (float) y);
    c.rotate((float) Math.toDegrees(angle));
    c.scale((float) (r * alpha), (float) (r * alpha));
    fill(path("M0 -1.2Q.06 -.12 .91 0Q.08 .08 0 1.2Q-.08 .08 -.91 0Q-.08 -.08 0 -1.2Z"),
        Color.WHITE, alpha);
    c.restore();
  }

  // Nine bundled vectors have less transparent margin than the ESPN raster.
  // Fit the whole source by one scale; the resting silhouette never changes.
  private void align(String id, boolean vector) {
    float l = 0, top = 0, edge = 300;
    if (vector) {
      switch (id) {
        case "83": l = 3.99f; top = 3.03f; edge = 292; break;
        case "86": l = 3.07f; top = 3.75f; edge = 289.89f; break;
        case "104": l = 11.93f; top = 12.27f; edge = 276.14f; break;
        case "110": l = top = 12.27f; edge = 275.45f; break;
        case "111":
          if (!dark) { l = 12.62f; top = 12.27f; edge = 274.77f; }
          break;
        case "359": l = top = 6.82f; edge = 286.36f; break;
        case "363": l = 7.5f; top = 7.84f; edge = 285; break;
        case "382": l = top = 11.59f; edge = 276.82f; break;
        case "1068": l = 12.73f; top = 12.27f; edge = 275.45f; break;
      }
    }
    float unit = edge / Math.max(bitmap.getWidth(), bitmap.getHeight());
    float dx = (edge - bitmap.getWidth() * unit) / 2;
    float dy = (edge - bitmap.getHeight() * unit) / 2;
    box.set(l + dx, top + dy, l + edge - dx, top + edge - dy);
  }

  void render(Canvas output, Bitmap b, RectF dst, float width, float height, CrestTimeline.Play play,
      ClubFilm film, boolean night, float phase) {
    if (phase <= 0 || phase >= 1 || !play.nba && film == null) {
      output.drawBitmap(b, null, dst, image);
      return;
    }
    c = output;
    bitmap = b;
    t = phase;
    hit = play.cue == CrestTimeline.Cue.SCORE;
    small = height <= 75;
    dark = night;
    align(play.id, film != null && film.vector);
    int save = c.save();
    try {
      float scale = dst.width() / box.width();
      c.translate(dst.left - box.left * scale, dst.top - box.top * scale);
      c.scale(scale, scale);
      // The surface behind a cut-out may be a photograph. CLEAR must affect this crest only.
      c.saveLayer(-60, -60, 360, 360, null);
      if (film != null) film.draw(this);
      else if (!NbaCrestMotion.draw(this, play.id)) base();
      accent(play.cue);
      float blend = MotionTimeline.smooth(t / .10f) * MotionTimeline.smooth((1 - t) / .12f);
      if (blend < 1) {
        int a = Math.round(255 * blend);
        ink.setStyle(Paint.Style.FILL);
        ink.setAlpha(a);
        ink.setXfermode(DIM);
        c.drawRect(-60, -60, 360, 360, ink);
        ink.setXfermode(null);
        image.setXfermode(ADD);
        layer(bitmap, 255 - a);
        image.setXfermode(null);
      }
    } finally {
      c.restoreToCount(save);
      c = null;
      bitmap = null;
    }
  }

  private void accent(CrestTimeline.Cue cue) {
    boolean title = cue == CrestTimeline.Cue.TITLE;
    boolean follow = cue == CrestTimeline.Cue.FOLLOW;
    if (!title && !follow && cue != CrestTimeline.Cue.WIN && cue != CrestTimeline.Cue.ADVANCE)
      return;
    double u = MotionTimeline.smooth((t - .16f) / .77f);
    double amount = Math.sin(Math.PI * u);
    int color = dark ? GOLD : 0xffcb7800;
    if (title || follow) {
      c.save();
      c.translate(263, 44 - (float) amount * 18);
      c.scale(3, 3);
      c.translate(-12, -12);
      Path symbol = icons.get(title ? Icon.CUP.path : Icon.STAR.path);
      stroke(symbol, 0xff33250d, 4, amount * .8);
      stroke(symbol, GOLD, title ? 2.6 : 0, amount);
      c.restore();
    }
    if (follow) return;
    int count = title ? 14 : 6;
    for (int i = 0; i < count; i++) {
      float v = MotionTimeline.smooth((t - .08f - i % 4 * .055f) / .65f);
      float side = (i & 1) == 0 ? 1 : -1;
      float x = 150 + side * (65 + (86 + (i % 3) * 8) * v);
      float y = 112 - 90 * (float) Math.sin(Math.PI * v) + 126 * v * v + i % 5 * 12;
      c.save();
      c.translate(x, y);
      c.rotate(v * 370 + i * 42);
      fill(path("M-4 -9L4 -9L4 9L-4 9Z"), i % 3 == 0 ? Color.WHITE : color,
          Math.sin(Math.PI * v));
      c.restore();
    }
    if (cue == CrestTimeline.Cue.ADVANCE) {
      for (int i = 0; i <= 1; i++) {
        c.save();
        c.translate(236 + i * 23 + (float) u * 24, 65);
        stroke(path("M-9 -15L6 0L-9 15"), color, 9, amount);
        c.restore();
      }
    }
  }
}
