package tv.sportdeck;

/** Only comparable snapshots of the same game can produce a scoring cue. */
final class ScoreMotion {
  static final int HOLD = 1150;
  private String key = "", host = "", visitor = "";
  private int home = -1, away = -1;
  private long at;
  final int[] delta = new int[2];
  private final String[] numbers = new String[2], signs = new String[2];
  private int ink;
  private float y, font, gap;
  private boolean attached;
  private boolean detail;

  void reset() {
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
    return visible() ? Math.max(0, HOLD - (time - at)) : 0;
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
        int diff = same ? value - (m.sideAt(side) == 0 ? home : away) : 0;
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
    long age = Math.max(0, time - at);
    for (int i = 0; i < 2; i++) {
      if (delta[i] == 0) continue;
      float shift =
          delta[i] > 0 && animate && age < 280 ? (float) (-10 * Math.sin(Math.PI * age / 280)) : 0;
      number(s, i, shift);
      if (age >= HOLD) continue;
      int tint = delta[i] < 0 ? ink : ink == Painter.BLACK ? 0xff145b9b : 0xff93d5ff;
      if (animate) tint = Painter.alpha(tint, (int) Math.min(255, (HOLD - age) * 1.4));
      float x = 960 + (i == 0 ? -1 : 1) * (gap + s.measure(numbers[i], font, true) * .5f);
      s.label(signs[i], x, detail ? 143 : 449, detail ? 22 : 27, true, Surface.CENTER, tint);
    }
  }
}
