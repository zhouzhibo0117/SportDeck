package tv.sportdeck;

/** Local strokes in design units. These draw only into the active scene. */
class CueInk extends Painter {
  CueInk(Painter source) {
    super(source.s, source.d, source.now);
  }

  static float unit(float t) {
    return Math.max(0, Math.min(1, t));
  }

  static float ease(float t) {
    return MotionTimeline.smooth(t);
  }

  static float part(float t, float lo, float hi) {
    return ease((t - lo) / (hi - lo));
  }

  static float lerp(float a, float b, float f) {
    return a + (b - a) * f;
  }

  static int fade(int color, float fraction) {
    return alpha(color, Math.round((color >>> 24) * unit(fraction)));
  }

  void arc(float x, float y, float r, float start, float sweep, float width, int color) {
    if (r <= 0 || sweep == 0 || width <= 0 || color >>> 24 == 0) return;
    int count = Math.max(1, (int) Math.ceil(Math.abs(sweep) / 12));
    double a = Math.toRadians(start), step = Math.toRadians(sweep) / count;
    float u = x + r * (float) Math.cos(a), v = y + r * (float) Math.sin(a);
    for (int i = 1; i <= count; i++) {
      double angle = a + step * i;
      float nx = x + r * (float) Math.cos(angle), ny = y + r * (float) Math.sin(angle);
      s.line(u, v, nx, ny, width, color);
      u = nx;
      v = ny;
    }
  }

  void path(float[] xy, float progress, float width, int color) {
    if (progress <= 0 || width <= 0 || color >>> 24 == 0) return;
    float total = 0;
    for (int i = 2; i < xy.length; i += 2)
      total += Math.hypot(xy[i] - xy[i - 2], xy[i + 1] - xy[i - 1]);
    float left = unit(progress) * total;
    for (int i = 2; i < xy.length && left > 0; i += 2) {
      float x = xy[i - 2], y = xy[i - 1], dx = xy[i] - x, dy = xy[i + 1] - y;
      float length = (float) Math.hypot(dx, dy);
      if (length == 0) continue;
      float u = Math.min(1, left / length);
      s.line(x, y, x + dx * u, y + dy * u, width, color);
      left -= length;
    }
  }
}
