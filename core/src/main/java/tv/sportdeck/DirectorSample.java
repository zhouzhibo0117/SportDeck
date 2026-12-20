package tv.sportdeck;

/** One exchange on entry. Both cards stay legible with motion disabled. */
final class DirectorSample {
  static final int DURATION = 520;

  private DirectorSample() {}

  static void draw(Surface s, float x, float y, boolean dark, float t) {
    float progress = t * t * (3 - 2 * t);
    for (int n = 0; n < 2; n++) {
      boolean first = (n == 1) == (progress < .5f);
      float pos = first ? progress : 1 - progress;
      float l = x - 232 + 208 * pos, top = y - 35 - 24 * pos;
      int bg = n == 0 ? (dark ? 0xff37465c : 0xffcad7e6) : (dark ? 0xff172133 : 0xfffafcff);
      int fg = dark ? 0xffe2efff : 0xff213249;
      s.box(l, top, 256, 95, 19, bg);
      s.border(l, top, 256, 95, 19, 2, Painter.alpha(fg, 55));
      (first ? Icon.BALL : Icon.BASKETBALL).draw(s, l + 35, top + 47, 34, fg);
      s.label(first ? "2 – 1" : "91 – 87", l + 130, top + 47, 29, true, Surface.CENTER, fg);
      Icon.DIRECTOR.draw(s, l + 224, top + 47, 30, fg);
    }
  }
}
