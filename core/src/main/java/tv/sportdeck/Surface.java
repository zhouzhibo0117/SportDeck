package tv.sportdeck;

/** Device-independent drawing in the approved 1920 x 1080 coordinate space. */
public interface Surface {
  int LEFT = -1, CENTER = 0, RIGHT = 1;

  void box(float x, float y, float w, float h, float radius, int color);

  void border(float x, float y, float w, float h, float radius, float thickness, int color);

  void line(float x, float y, float toX, float toY, float width, int color);

  /** Fixed bounds for shape-only plots in the shared 1920 x 1080 layout. */
  enum Chart {
    LEAD(124, 559, 780, 254),
    HOME_SHOTS(289, 524, 452, 424),
    AWAY_SHOTS(1178, 524, 452, 424);
    final int x, y, width, height;

    Chart(int x, int y, int width, int height) {
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
    }
  }

  /**
   * Optional preparation of geometry from an already loaded game. No requests or visible pixels.
   */
  default void prepareChart(
      Chart chart, Match.Detail data, int period, boolean dark, Runnable draw) {}

  default void chart(Chart chart, Match.Detail data, int period, boolean dark, Runnable draw) {
    draw.run();
  }

  void vector(
      VectorPath shape,
      float centerX,
      float centerY,
      float size,
      float stroke,
      int color,
      float rotation);

  /** Live marks keep the same text layout even when the device animates them separately. */
  default void live(Icon icon, float x, float y, float size, int tint) {
    icon.draw(this, x, y, size, tint);
  }

  /** A control may move its glyph into the animation layer while it owns focus. */
  default void movable(Icon icon, float x, float y, float size, int tint) {
    icon.draw(this, x, y, size, tint);
  }

  void polygon(float[] points, int color);

  void gradient(
      float x, float y, float w, float h, boolean horizontal, int[] colors, float[] stops);

  /** The device paints focus in an independent layer. Static renderers draw it in place. */
  default void focus(float x, float y, float w, float h, float radius, int color) {
    border(x, y, w, h, radius, 4, color);
  }

  default boolean beginStadium(Match game, boolean dark) {
    return true;
  }

  default void endStadium() {}

  default boolean separateAtlas() {
    return false;
  }

  default void footerNote(FooterNote note) {
    note.draw(this, 255);
  }

  default void beginFrame() {}

  default void beginContent() {}

  default void endContent() {}

  default void frost(float x, float y, float w, float h, float radius) {}

  default void tint(float x, float y, float w, float h, float radius, int top, int bottom) {
    box(x, y, w, h, radius, top);
  }

  float measure(String text, float size, boolean bold);

  void label(String text, float x, float centerY, float size, boolean bold, int align, int color);

  /** The only image request boundary. Calls must not block the frame. */
  /** A pending image must not trigger parallel requests to other providers. */
  default boolean failed(String url) {
    return false;
  }

  boolean image(String url, float x, float y, float w, float h, boolean cover, boolean round);
}
