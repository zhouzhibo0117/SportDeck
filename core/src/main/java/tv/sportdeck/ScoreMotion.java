package tv.sportdeck;

/** Only comparable snapshots of the same game can produce a scoring cue. */
final class ScoreMotion {
  static final int HOLD = 1150, CORRECTION = 2500;

  static int duration(int left, int right) {
    return left < 0 || right < 0 ? CORRECTION : HOLD;
  }

  private String key = "", host = "", visitor = "";
  private int home = -1, away = -1;
  private long at;
  final int[] delta = new int[2];
  private final String[] numbers = new String[2], signs = new String[2];
  private int ink;
  private float y, font, gap;
  private boolean attached;
  private boolean detail;
  boolean english;
  private boolean checked, allowed;
  private final String[] previous = new String[2];

  void source(LiveMoments.Change change) {
    checked = true;
    allowed = change != null && home == change.from.home.score && away == change.from.away.score;
    if (change == null) delta[0] = delta[1] = 0;
  }

  void reset() {
    delta[0] = delta[1] = 0;
    key = "";
    attached = false;
    at = 0;
  }

  void begin() {
    attached = false;
  }

  void end() {
    if (!attached) reset();
  }

  boolean visible() {
    return attached && (delta[0] != 0 || delta[1] != 0);
  }

  long remaining(long time) {
    return visible() ? Math.max(0, duration(delta[0], delta[1]) - (time - at)) : 0;
  }

  // No frame-by-frame redraw during the steady part of a correction.
  long nextFrame(long now, boolean animate) {
    long left = remaining(now);
    if (!animate || left == 0) return left;
    if (now - at < (delta[0] < 0 || delta[1] < 0 ? 260 : (detail ? 180 : 375))) return 0;
    return Math.max(0, left - 185);
  }

  void bind(Surface s, Match m, float cy, float size, float width, int color, long time) {
    bind(s, m, cy, size, width, color, time, true);
  }

  void bind(Surface s, Match m, float cy, float size, float width, int color, long time, boolean dash) {
    attached = true;
    boolean same =
        m.key.equals(key)
            && host.equals(m.home.id)
            && visitor.equals(m.away.id)
            && detail == (cy < 300);
    if (!same || home != m.home.score || away != m.away.score) {
      at = time;
      for (int side = 0; side < 2; side++) {
        int value = m.teamAt(side).score;
        previous[side] = numbers[side];
        int diff = same && (!checked || allowed) ? value - (m.sideAt(side) == 0 ? home : away) : 0;
        delta[side] = diff;
        numbers[side] = String.valueOf(value);
        signs[side] = (diff > 0 ? "+" : "") + diff;
      }
      key = m.key;
      host = m.home.id;
      visitor = m.away.id;
      home = m.home.score;
      away = m.away.score;
    }
    ink = color;
    y = cy;
    detail = cy < 300;
    float extent = Math.max(s.measure(numbers[0], size, true), s.measure(numbers[1], size, true));
    font = size * Math.min(1, width / (extent * 2 + size * .92f));
    gap = font * .46f;
    if (dash) s.label("–", 960, y, font, true, Surface.CENTER, ink);
    if (remaining(time) == 0) delta[0] = delta[1] = 0;
    for (int i = 0; i < 2; i++) if (delta[i] == 0) number(s, i, 0);
  }

  private void number(Surface s, int side, float offset) {
    s.label(
        numbers[side],
        960 + (side == 0 ? -gap : gap),
        y + offset,
        font,
        true,
        side == 0 ? Surface.RIGHT : Surface.LEFT,
        ink);
  }

  void draw(Surface s, long time, boolean animate) {
    if (!visible()) return;
    long age = Math.max(0, time - at);
    long left = remaining(time);
    for (int i = 0; i < 2; i++) {
      if (delta[i] == 0) continue;

      boolean correction = delta[0] < 0 || delta[1] < 0;
      float x = 960 + (i == 0 ? -1 : 1) * (gap + s.measure(numbers[i], font, true) * .5f);
      if (!detail && animate && age < (correction ? 260 : 375))
        flip(s, i, age / (correction ? 260f : 375f), delta[i] < 0);
      else if (!correction && animate && age < 180) roll(s, i, MotionTimeline.smooth(age / 180f));
      else number(s, i, 0);
      if (left == 0) continue;
      int tint =
          correction
              ? (ink == Painter.BLACK ? 0xff934500 : 0xffffbd65)
              : ink == Painter.BLACK ? 0xff145b9b : 0xff93d5ff;
      if (animate) tint = Painter.alpha(tint, (int) Math.min(255, left * 1.4));
      float cy = detail ? 143 : 449;
      s.label(signs[i], x, cy, detail ? 22 : 27, true, Surface.CENTER, tint);
      if (correction && delta[i] < 0) {
        float labelX = x + (i == 0 ? -1 : 1) * (detail ? 96 : 125);
        s.label(
            english ? "Correction" : "比分更正",
            labelX,
            cy,
            detail ? 19 : 23,
            true,
            Surface.CENTER,
            tint);
        if (animate && age < 260) {
          float half = (1 - MotionTimeline.smooth(age / 260f)) * 48;
          s.line(labelX - half, cy + 15, labelX + half, cy + 15, 3, tint);
        }
      } else if (!animate) s.line(x - 17, cy + 14, x + 17, cy + 14, 3, tint);
    }
  }

  // 02 / 87. Keep the outer edges of the number aligned. A correction runs backwards.
  private void flip(Surface s, int side, float p, boolean rewind) {
    String a = previous[side], b = numbers[side];
    if (a == null) { number(s, side, 0); return; }
    float edge = 960 + (side == 0 ? -gap : gap);
    float w = s.measure(b, font, true), old = s.measure(a, font, true);
    float left = side == 0 ? edge - w : edge;
    float prior = side == 0 ? edge - old : edge;
    int length = Math.max(a.length(), b.length());
    float height = font * .86f;
    for (int i = 0; i < length; i++) {
      int j = side == 0 ? i - length + a.length() : i;
      int k = side == 0 ? i - length + b.length() : i;
      String out = j < 0 || j >= a.length() ? "" : a.substring(j, j + 1);
      String in = k < 0 || k >= b.length() ? "" : b.substring(k, k + 1);
      float x0 = prior + (j > 0 ? s.measure(a.substring(0, j), font, true) : 0);
      float x = left + (k > 0 ? s.measure(b.substring(0, k), font, true) : 0);
      if (out.isEmpty()) x0 = x;
      if (in.isEmpty()) x = x0;
      if (out.equals(in) && Math.abs(x0 - x) < .1f) {
        s.label(in, x, y, font, true, Surface.LEFT, ink);
        continue;
      }
      float t = MotionTimeline.smooth((p - .055f * (length - 1 - i)) / .86f);
      float seam = rewind ? 1 - t : t;
      float start = y - height / 2;
      if (seam > 0) {
        s.clip(560, start, 800, height * seam);
        s.label(rewind ? out : in, rewind ? x0 : x, y, font, true, Surface.LEFT, ink);
        s.restoreClip();
      }
      if (seam < 1) {
        s.clip(560, start + seam * height, 800, height * (1 - seam));
        s.label(rewind ? in : out, rewind ? x : x0, y, font, true, Surface.LEFT, ink);
        s.restoreClip();
      }
      if (t > 0 && t < 1) {
        float a1 = Math.min(x0, x), a2 = Math.max(x + s.measure(in, font, true),
            x0 + s.measure(out, font, true));
        s.line(a1, start + height * seam, a2, start + height * seam, 3,
            Painter.alpha(ink == Painter.BLACK ? Painter.WHITE : Painter.BLACK, 223));
      }
    }
    if (rewind) {
      float h = height * .5f;
      int color = Painter.alpha(ink == Painter.BLACK ? 0xff934500 : 0xffffbd65,
          (int) (245 * Math.sin(Math.PI * p)));
      for (int i = 0; i < 2; i++) {
        float x = i == 0 ? left - 8 : left + w + 8;
        for (int dir = -1; dir <= 1; dir += 2) {
          s.line(x, y + dir*h, x + (i == 0 ? 14 : -14), y + dir*h, 3, color);
          s.line(x, y + dir*h, x, y + dir*(h-14), 3, color);
        }
        float u = left+w/2+i*15;
        s.polygon(new float[]{u-12,y-h-14,u,y-h-22,u,y-h-6},color);
      }
    }
  }

  private void roll(Surface s, int side, float p) {
    String a = previous[side], b = numbers[side];
    if (a == null || p >= 1) {
      number(s, side, 0);
      return;
    }
    int n = 0;
    if (a.length() == b.length()) while (n < b.length() && a.charAt(n) == b.charAt(n)) n++;
    float edge = 960 + (side == 0 ? -gap : gap);
    float left = side == 0 ? edge - s.measure(b, font, true) : edge;
    if (n > 0) {
      String fixed = b.substring(0, n);
      s.label(fixed, left, y, font, true, Surface.LEFT, ink);
      left += s.measure(fixed, font, true);
    }
    float height = font * (detail ? .99f : .87f);
    int align = side == 0 ? Surface.RIGHT : Surface.LEFT;
    float anchor = side == 0 ? edge : left;
    s.clip(960 + (side == 0 ? -400 : 0), y - height / 2, 400, height);
    s.label(a.substring(n), anchor, y - height * p, font, true, align, ink);
    s.label(b.substring(n), anchor, y + height * (1 - p), font, true, align, ink);
    s.restoreClip();
  }
}
