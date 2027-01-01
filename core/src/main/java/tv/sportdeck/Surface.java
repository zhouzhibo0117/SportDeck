package tv.sportdeck;

/** Device-independent drawing in the approved 1920 x 1080 coordinate space. */
public interface Surface {
  default void watchControl(String game, boolean focused, Runnable paint) {
    paint.run();
  }

  default void brand(int ink, boolean full) {
    Brand.draw(this, ink, full);
  }

  int LEFT = -1, CENTER = 0, RIGHT = 1;

  default void panel(PanelStamp stamp, Runnable draw) {
    draw.run();
  }

  default void map(AtlasPainter atlas) {
    atlas.draw();
  }

  /** Balanced local clipping in design coordinates. */
  default void clip(float x, float y, float w, float h) {}

  default void restoreClip() {}

  default void lockFocus() {}

  void box(float x, float y, float w, float h, float radius, int color);

  void border(float x, float y, float w, float h, float radius, float thickness, int color);

  void line(float x, float y, float toX, float toY, float width, int color);

  /** Fixed bounds for shape-only plots in the shared 1920 x 1080 layout. */
  enum Chart {
    LEAD(124, 559, 780, 254),
    HOME_SHOTS(1178, 524, 452, 424),
    AWAY_SHOTS(289, 524, 452, 424);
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

  default void chart(Chart chart, Match.Detail data, long style, boolean dark, Runnable draw) {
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
  default void liveEmphasis(boolean primary) {}

  default void focusRail(float x, float y, float width, float height) {}

  default void live(Icon icon, float x, float y, float size, int tint) {
    icon.draw(this, x, y, size, tint);
  }

  /** A control may move its glyph into the animation layer while it owns focus. */
  default void movable(Icon icon, float x, float y, float size, int tint) {
    icon.draw(this, x, y, size, tint);
  }

  void polygon(float[] points, int color);

  /** A single team-color backdrop stays fixed while the viewer changes detail tabs. */
  default void matchBackdrop(int home, int base, int away) {
    gradient(0, 0, 1920, 512, true, new int[] {home, base, away}, new float[] {0, .5f, 1});
    gradient(0, 0, 1920, 512, false, new int[] {base & 0xffffff, base}, new float[] {0, 1});
  }

  void gradient(
      float x, float y, float w, float h, boolean horizontal, int[] colors, float[] stops);

  /** The device paints focus in an independent layer. Static renderers draw it in place. */
  default void focus(float x, float y, float w, float h, float radius, int color) {
    border(x, y, w, h, radius, 4, color);
  }

  default void crestMotion(CrestTimeline.Play play) {}

  default void scoreSource(LiveMoments.Change change, boolean en) {}

  default void scoreboard(Match game, float y, float size, float width, int tint) {
    scoreboard(game, y, size, width, tint, true);
  }

  default void scoreboard(Match game, float y, float size, float width, int tint, boolean dash) {
    new ScoreMotion().bind(this, game, y, size, width, tint, 0, dash);
  }

  default void directorPreview(float x, float y, boolean dark, boolean animate) {
    DirectorSample.draw(this, x, y, dark, 0);
  }

  default float stadiumLight() {
    return .5f;
  }

  default boolean compactDisplay() {
    return false;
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

  /** Background symbols remain below the menu. */
  default void beginFrame(boolean menuOpen) {}

  default void beginMatch(Match game) {}

  default void endMatch() {}

  default void beginContent() {}

  default void endContent() {}

  default void frost(float x, float y, float w, float h, float radius) {}

  default void tint(float x, float y, float w, float h, float radius, int top, int bottom) {
    box(x, y, w, h, radius, top);
  }

  float measure(String text, float size, boolean bold);

  void label(String text, float x, float centerY, float size, boolean bold, int align, int color);

  /** Wait for the active request before trying a fallback. */
  default boolean failed(String url) {
    return false;
  }

  enum ImageFit {
    CONTAIN,
    PORTRAIT,
    HEADSHOT,
    BACKDROP,
    CREST,
    DARK_CREST,
    WHITE_CREST;

    boolean portrait() {
      return this == PORTRAIT || this == HEADSHOT;
    }

    // The team badge supplies historical context. Frame generic NBA portraits above the jersey.
    float zoom() {
      return this == HEADSHOT ? 1.24f : 1;
    }

    float top(float height, float drawn) {
      return this == HEADSHOT ? (height - drawn / zoom()) / 2 : (height - drawn) / 2;
    }

    public boolean crest() {
      return this == CREST || this == DARK_CREST || this == WHITE_CREST;
    }
  }

  /** Non-blocking image lookup during drawing. */
  boolean image(String url, float x, float y, float w, float h, ImageFit fit);
}
