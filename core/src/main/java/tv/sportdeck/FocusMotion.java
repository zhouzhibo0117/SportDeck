package tv.sportdeck;

import java.util.ArrayList;

/** A retargetable focus outline. No queued animation can run after the user's last key. */
final class FocusMotion {
  private final float[] from = new float[5], to = new float[5];
  final float[] bounds = new float[5];
  int color;
  boolean visible, locked;
  private boolean continuous, handoff;
  private long started, duration;
  private long pressed = -1000;

  // Reuse the largest visible set across frames, including new sections and Settings.
  private static final class Glyph {
    Icon icon;
    float x, y, size;
    int tint;
  }

  private final ArrayList<Glyph> glyphs = new ArrayList<>();
  private int count;
  static final long PULSE_MS = 680;

  void begin() {
    count = 0;
    locked = false;
  }

  void addIcon(Icon icon, float x, float y, float size, int tint) {
    if (count == glyphs.size()) glyphs.add(new Glyph());
    Glyph glyph = glyphs.get(count++);
    glyph.icon = icon;
    glyph.x = x;
    glyph.y = y;
    glyph.size = size;
    glyph.tint = tint;
  }

  void hide() {
    begin();
    visible = false;
    duration = 0;
    pressed = -1000;
  }

  void press(long now) {
    pressed = now;
  }

  void move(float x, float y, float w, float h, float radius, int ink, long now, boolean animate) {
    color = ink;
    if (visible
        && x == to[0]
        && y == to[1]
        && w == to[2]
        && h == to[3]
        && radius == to[4]
        && animate
        && !locked) return;
    boolean moving = sample(now);
    boolean near =
        visible
            && Math.abs(to[0] - x) < 700
            && Math.abs(to[1] - y) < 385
            && Math.abs(to[2] - w) < 450
            && Math.abs(to[3] - h) < 250;
    handoff = animate && !locked && visible && to[1] < 145 && y >= 150;
    System.arraycopy(bounds, 0, from, 0, 5);
    to[0] = x;
    to[1] = y;
    to[2] = w;
    to[3] = h;
    to[4] = radius;
    visible = true;
    boolean rapid = now - started < 125;
    continuous = animate && rapid && near;
    started = now;
    duration =
        !animate || locked ? 0 : handoff ? 160 : rapid ? 58 : near ? (moving ? 78 : 112) : 112;
    if (!near || handoff) {
      System.arraycopy(to, 0, from, 0, 5);
      from[0] += 4;
      from[1] += 4;
      from[2] -= 8;
      from[3] -= 8;
    }
    if (!animate) pressed = -1000;
    sample(now);
  }

  boolean sample(long now) {
    if (!visible) return false;
    float t = duration == 0 ? 1 : Math.max(0, Math.min(1, (now - started) / (float) duration));
    float ease = 1 - (1 - t) * (1 - t) * (1 - t);
    for (int i = 0; i < 5; i++) bounds[i] = t == 1 ? to[i] : from[i] + (to[i] - from[i]) * ease;
    return t < 1 || now - pressed < 145;
  }

  private long age(long now) {
    return Math.max(0, now - Math.max(started, pressed));
  }

  boolean settling(long now) {
    // Only the glyph tilt needs display-rate redraws after the outline arrives.
    return visible && !continuous && count > 0 && duration > 0 && age(now) < 360;
  }

  // One short emphasis per target. Identical repaints do not restart the clock.
  float pulse(long now) {
    long age = age(now);
    if (!visible || duration == 0 || age >= PULSE_MS) return 0;
    if (continuous)
      return age <= 125 || age >= 345 ? 0 : .55f * (float) Math.sin(Math.PI * (age - 125) / 220);
    double wave = Math.sin(Math.PI * age / PULSE_MS);
    return (float) (wave * wave * (1 - .45 * age / PULSE_MS));
  }

  boolean draw(Surface s, long now, boolean glass, boolean animate) {
    boolean glow = outline(s, now, glass, animate);
    icons(s, now, animate);
    return glow;
  }

  boolean outline(Surface s, long now, boolean glass, boolean animate) {
    if (!visible) return false;
    float a = animate ? pulse(now) : 0;
    float x = bounds[0], y = bounds[1], w = bounds[2], h = bounds[3], r = bounds[4];
    if (to[2] > 480 && to[3] <= 140 && to[1] > 150)
      s.box(to[0] + 9, to[1] + to[3] * .25f, 5, to[3] * .5f, 2, color);
    boolean reveal = handoff && now - started < 160;
    if (reveal) {
      float span = w * MotionTimeline.smooth((now - started) / 160f);
      s.clip(x + (w - span) / 2 - 4, y - 12, span + 8, h + 24);
    }
    if (glass && (!continuous || a > 0)) {
      if (a > 0) s.border(x, y, w, h, r, 14 + 8 * a, Painter.alpha(color, (int) (23 * a)));
      s.border(x, y, w, h, r, 9 + 3 * a, Painter.alpha(color, 28 + (int) (37 * a)));
    }
    s.border(x, y, w, h, r, glass ? 3.5f + .8f * a : 5, color);
    if (reveal) s.restoreClip();
    return animate && glass && duration > 0 && age(now) < (continuous ? 345 : PULSE_MS);
  }

  void icons(Surface s, long now, boolean animate) {
    if (!visible) return;
    float glyphPress = animate ? pressInset(now) : 0;
    for (int i = 0; i < count; i++) {
      Glyph glyph = glyphs.get(i);
      boolean hot =
          glyph.x >= to[0]
              && glyph.x <= to[0] + to[2]
              && glyph.y >= to[1]
              && glyph.y <= to[1] + to[3];
      Icon icon = glyph.icon;
      float q = 0;
      if (hot && animate && !continuous && settling(now)) {
        double p = age(now) / 360.0;
        q = (float) (Math.sin(p * Math.PI * 1.7) * (1 - p) * (1 - p) * 1.7);
      }
      float angle =
          icon == Icon.GEAR
              ? 38
              : icon == Icon.STAR || icon == Icon.STARRED ? -15 : icon == Icon.HISTORY ? -24 : 0;
      s.vector(
          icon.path,
          glyph.x,
          glyph.y - q * 1.8f,
          glyph.size * (1 + .17f * q - (hot ? Math.min(.16f, glyphPress * .043f) : 0)),
          icon.stroke,
          glyph.tint,
          angle * q);
    }
  }

  float pressInset(long now) {
    float age = (now - pressed) / 145f;
    return age < 0 || age >= 1 ? 0 : 3.5f * (float) Math.sin(Math.PI * age);
  }
}
