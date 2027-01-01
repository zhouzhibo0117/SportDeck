package tv.sportdeck;

/** One slow, shared beat for the live marks on the current screen. No per-frame allocations. */
final class LivePulse {
  static final int PERIOD_MS = 2800;
  static final int SPIN_MS = 1040;

  static void loading(Surface s, float x, float y, float size, int color, long now) {
    Icon ring = Icon.LOADING;
    s.vector(ring.path, x, y, size, ring.stroke, color, now % SPIN_MS * 360f / SPIN_MS);
  }

  private static final class Mark {
    Icon icon;
    float x, y, size;
    int color;
    boolean strong;
  }

  private final java.util.ArrayList<Mark> marks = new java.util.ArrayList<>();
  private int count;
  boolean primary = true;

  void begin() {
    count = 0;
    primary = true;
  }

  int count() {
    return count;
  }

  void add(Icon icon, float x, float y, float size, int color) {
    if (marks.size() == count) marks.add(new Mark());
    Mark m = marks.get(count++);
    m.icon = icon;
    m.strong = primary;
    m.x = x;
    m.y = y;
    m.size = size;
    m.color = color;
  }

  void focusRail(float left, float top, float width, float height) {
    for (int i = 0; i < count; i++) {
      Mark m = marks.get(i);
      if (m.y >= top && m.y <= top + height) m.strong = m.x >= left && m.x <= left + width;
    }
  }

  static float intensity(long now) {
    return .5f - .5f * (float) Math.cos(2 * Math.PI * (now % PERIOD_MS) / PERIOD_MS);
  }

  void draw(Surface s, long now) {
    float beat = intensity(now);
    for (int i = 0; i < count; i++) {
      Mark m = marks.get(i);
      if (m.icon == Icon.LOADING) {
        loading(s, m.x, m.y, m.size, m.color, now);
        continue;
      }
      float level = m.strong ? beat : beat * .19f;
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
