package tv.sportdeck;

/** One slow, shared beat for the live marks on the current screen. No per-frame allocations. */
final class LivePulse {
  static final int PERIOD_MS = 2800;

  private static final class Mark {
    Icon icon;
    float x, y, size;
    int color;
  }

  private final java.util.ArrayList<Mark> marks = new java.util.ArrayList<>();
  private int count;

  void begin() {
    count = 0;
  }

  int count() {
    return count;
  }

  void add(Icon icon, float x, float y, float size, int color) {
    if (marks.size() == count) marks.add(new Mark());
    Mark m = marks.get(count++);
    m.icon = icon;
    m.x = x;
    m.y = y;
    m.size = size;
    m.color = color;
  }

  static float intensity(long now) {
    return .5f - .5f * (float) Math.cos(2 * Math.PI * (now % PERIOD_MS) / PERIOD_MS);
  }

  void draw(Surface s, long now) {
    float level = intensity(now);
    for (int i = 0; i < count; i++) {
      Mark m = marks.get(i);
      float r = m.size * (.48f + .19f * level);
      s.box(m.x - r, m.y - r, r * 2, r * 2, r, Painter.alpha(m.color, (int) (38 * level)));
      s.border(m.x - r, m.y - r, r * 2, r * 2, r, 1.7f, Painter.alpha(m.color, (int) (80 * level)));
      m.icon.draw(
          s,
          m.x,
          m.y,
          m.size * (.97f + .11f * level),
          Painter.alpha(m.color, 185 + (int) (70 * level)));
    }
  }
}
