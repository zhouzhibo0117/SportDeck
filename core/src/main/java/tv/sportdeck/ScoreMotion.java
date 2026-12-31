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
    if (now - at < (delta[0] < 0 || delta[1] < 0 ? 260 : 180)) return 0;
    return Math.max(0, left - 185);
  }

  void bind(Surface s, Match m, float cy, float size, float width, int color, long time) {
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
    s.label("–", 960, y, font, true, Surface.CENTER, ink);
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
      if (!correction && animate && age < 180) roll(s, i, MotionTimeline.smooth(age / 180f));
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
