package tv.sportdeck;

import android.graphics.*;

final class AndroidSurface implements Surface {
  private static final ColorFilter WHITE_INK =
      new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
  private final Paint p =
      new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
  private final Paint.FontMetrics metrics = new Paint.FontMetrics();
  private final BoardFonts fonts;
  private final RectF rect = new RectF();
  private final Path path = new Path();
  private final Pictures images;
  private Canvas canvas, base;
  private SceneView scene;
  private final RectF backdropRect = new RectF();
  private Bitmap backdrop;
  private final ImageBrush glass = new ImageBrush();
  private float light;
  long previewAt = -1;
  private boolean preview;
  float previewX, previewY;
  boolean sampleDark;

  @Override
  public void directorPreview(float x, float y, boolean dark, boolean animate) {
    if (!animate || menuOpen) {
      Surface.super.directorPreview(x, y, dark, false);
      return;
    }
    preview = true;
    previewX = x;
    previewY = y;
    sampleDark = dark;
    if (previewAt < 0) previewAt = android.os.SystemClock.uptimeMillis();
  }

  private boolean compact;
  final Wordmark mark = new Wordmark();

  @Override
  public void brand(int ink, boolean full) {
    mark.draw(this, canvas, ink, full, animated && !menuOpen);
  }

  @Override
  public float stadiumLight() {
    return light;
  }

  @Override
  public boolean compactDisplay() {
    return compact;
  }

  final LivePulse pulses = new LivePulse();
  FooterNote note;
  final FocusMotion cursor = new FocusMotion();
  final ScoreMotion scores = new ScoreMotion();

  @Override
  public void scoreSource(LiveMoments.Change change, boolean en) {
    scores.english = en;
    scores.source(change);
  }

  @Override
  public void scoreboard(Match game, float y, float size, float width, int tint) {
    if (menuOpen) scores.reset();
    scores.bind(this, game, y, size, width, tint, android.os.SystemClock.uptimeMillis());
  }

  @Override
  public void clip(float x, float y, float w, float h) {
    canvas.save();
    canvas.clipRect(x, y, x + w, y + h);
  }

  @Override
  public void restoreClip() {
    canvas.restore();
  }

  @Override
  public void lockFocus() {
    cursor.locked = true;
  }

  private boolean focused, animated, menuOpen;
  private final java.util.LinkedHashMap<String, Float> measures =
      new java.util.LinkedHashMap<String, Float>(256, .75f, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<String, Float> item) {
          return size() > 1024;
        }
      };

  void start(Canvas c, SceneView layer, boolean animate) {
    compact = c.getWidth() <= 1280 || c.getHeight() <= 720;
    canvas = c;
    scene = c.isHardwareAccelerated() ? layer : null;
    mark.begin();
    if (scene != null) {
      scene.matchVisible = false;
      scene.watch.begin();
    }
    focused = false;
    preview = false;
    cursor.begin();
    scores.begin();
    animated = animate;
    backdrop = null;
    light = .5f;
  }

  @Override
  public boolean beginStadium(Match m, boolean dark) {
    if (scene == null) return true;
    Bitmap image = VenuePhoto.find(m.background) == null ? null : images.get(m.background, 1920, false);
    Canvas recording = scene.beginStadium(canvas, m, dark, image, animated);
    if (recording == null) {
      if (image != null) backdrop = images.backdrop(image);
      return false;
    }
    base = canvas;
    canvas = recording;
    return true;
  }

  @Override
  public void endStadium() {
    if (base == null) return;
    canvas = base;
    base = null;
    scene.endStadium(canvas);
  }

  @Override
  public boolean separateAtlas() {
    return true;
  }

  @Override
  public void beginContent() {
    if (scene != null) {
      base = canvas;
      canvas = scene.begin();
    }
  }

  @Override
  public void endContent() {
    if (base != null) {
      scene.finish();
      canvas = base;
      base = null;
    }
    if (scene != null) scene.watch.end();
    if (!preview) previewAt = -1;
    scores.end();
    if (!focused) cursor.hide();
  }

  @Override
  public void focus(float x, float y, float w, float h, float radius, int color) {
    focused = true;
    long now = android.os.SystemClock.uptimeMillis();
    cursor.move(x, y, w, h, radius, color, now, animated && !images.cacheOnly);
  }

  @Override
  public void frost(float x, float y, float w, float h, float r) {
    if (backdrop == null) return;
    canvas.drawRoundRect(x, y, x + w, y + h, r, r, glass.at(backdrop, backdropRect));
  }

  @Override
  public void tint(float x, float y, float w, float h, float r, int top, int bottom) {
    paint(Color.WHITE, 0);
    p.setShader(new LinearGradient(x, y, x, y + h, top, bottom, Shader.TileMode.CLAMP));
    canvas.drawRoundRect(x, y, x + w, y + h, r, r, p);
    p.setShader(null);
  }

  AndroidSurface(Pictures images, BoardFonts fonts) {
    this.fonts = fonts;
    this.images = images;
  }

  void attach(Canvas c) {
    canvas = c;
  }

  private void paint(int color, float width) {
    p.setColor(color);
    p.setStrokeWidth(width);
    p.setStyle(width > 0 ? Paint.Style.STROKE : Paint.Style.FILL);
    p.setStrokeCap(Paint.Cap.ROUND);
  }

  @Override
  public void box(float x, float y, float w, float h, float r, int color) {
    paint(color, 0);
    canvas.drawRoundRect(x, y, x + w, y + h, r, r, p);
  }

  @Override
  public void border(float x, float y, float w, float h, float r, float t, int color) {
    paint(color, t);
    canvas.drawRoundRect(x, y, x + w, y + h, r, r, p);
  }

  @Override
  public void line(float x, float y, float ex, float ey, float t, int color) {
    paint(color, t);
    canvas.drawLine(x, y, ex, ey, p);
  }

  // Three small tiles (~2.2 MiB total) avoid replaying hundreds of strokes per animation frame.
  // Published details are replaced atomically. Labels and scores remain outside the cache.
  private static final class ChartImage {
    final Bitmap bitmap;
    Match.Detail data;
    long style;
    boolean dark;

    ChartImage(Chart chart) {
      bitmap = Bitmap.createBitmap(chart.width, chart.height, Bitmap.Config.ARGB_8888);
      bitmap.setDensity(Bitmap.DENSITY_NONE);
    }
  }

  private final java.util.EnumMap<Chart, ChartImage> charts = new java.util.EnumMap<>(Chart.class);

  @Override
  public void panel(PanelStamp key, Runnable draw) {
    if (android.os.Build.VERSION.SDK_INT >= 29 && scene != null && canvas.isHardwareAccelerated())
      scene.panels.draw(this, canvas, key, draw);
    else draw.run();
  }

  void clearCharts() {
    if (scene != null) scene.panels.clear();
    charts.clear();
  }

  @Override
  public void chart(Chart chart, Match.Detail data, long style, boolean dark, Runnable draw) {
    renderChart(chart, data, style, dark, draw);
    paint(Color.WHITE, 0);
    canvas.drawBitmap(charts.get(chart).bitmap, chart.x, chart.y, p);
  }

  @Override
  public void prepareChart(Chart chart, Match.Detail data, int period, boolean dark, Runnable draw) {
    renderChart(chart, data, period, dark, draw);
  }

  private void renderChart(Chart chart, Match.Detail data, long style, boolean dark, Runnable draw) {
    ChartImage tile = charts.get(chart);
    if (tile == null) charts.put(chart, tile = new ChartImage(chart));
    if (tile.data != data || tile.style != style || tile.dark != dark) {
      Canvas output = canvas;
      try {
        tile.bitmap.eraseColor(Color.TRANSPARENT);
        canvas = new Canvas(tile.bitmap);
        canvas.translate(-chart.x, -chart.y);
        draw.run();
        tile.bitmap.prepareToDraw();
        tile.data = data;
        tile.style = style;
        tile.dark = dark;
      } finally {
        canvas = output;
      }
    }
  }

  final AndroidPaths paths = new AndroidPaths();

  @Override
  public void vector(
      VectorPath shape, float x, float y, float size, float width, int color, float degrees) {
    Path cached = paths.get(shape);
    paint(color, width);
    p.setStrokeJoin(Paint.Join.ROUND);
    canvas.save();
    canvas.translate(x, y);
    if (degrees != 0) canvas.rotate(degrees);
    canvas.scale(size / 24f, size / 24f);
    canvas.translate(-12, -12);
    canvas.drawPath(cached, p);
    canvas.restore();
  }

  @Override
  public void footerNote(FooterNote value) {
    if (!menuOpen) note = value;
  }

  @Override
  public void beginFrame(boolean menuOpen) {
    this.menuOpen = menuOpen;
    note = null;
    pulses.begin();
  }

  @Override
  public void focusRail(float x, float y, float width, float height) {
    pulses.focusRail(x, y, width, height);
  }

  @Override
  public void liveEmphasis(boolean primary) {
    pulses.primary = primary;
  }

  @Override
  public void live(Icon icon, float x, float y, float size, int tint) {
    if (menuOpen) Surface.super.live(icon, x, y, size, tint);
    else pulses.add(icon, x, y, size, tint);
  }

  @Override
  public void movable(Icon icon, float x, float y, float size, int tint) {
    if (animated && !menuOpen) cursor.addIcon(icon, x, y, size, tint);
    else icon.draw(this, x, y, size, tint);
  }

  @Override
  public void polygon(float[] points, int color) {
    path.rewind();
    path.moveTo(points[0], points[1]);
    for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i + 1]);
    path.close();
    paint(color, 0);
    canvas.drawPath(path, p);
  }

  private Shader matchShader;
  private int left, baseColor, right;

  @Override
  public void matchBackdrop(int home, int base, int away) {
    if (android.os.Build.VERSION.SDK_INT < 28) {
      Surface.super.matchBackdrop(home, base, away);
      return;
    }
    if (matchShader == null || left != home || baseColor != base || right != away) {
      left = home;
      baseColor = base;
      right = away;
      Shader tint =
          new LinearGradient(
              0, 0, 1920, 0, new int[] {home, base, away}, null, Shader.TileMode.CLAMP);
      Shader fade = new LinearGradient(0, 0, 0, 512, base & 0xffffff, base, Shader.TileMode.CLAMP);
      matchShader = new ComposeShader(tint, fade, PorterDuff.Mode.SRC_OVER);
    }
    paint(Color.WHITE, 0);
    p.setShader(matchShader);
    canvas.drawRect(0, 0, 1920, 512, p);
    p.setShader(null);
  }

  @Override
  public void gradient(
      float x, float y, float w, float h, boolean horizontal, int[] colors, float[] stops) {
    paint(Color.WHITE, 0);
    p.setShader(
        new LinearGradient(
            x,
            y,
            horizontal ? x + w : x,
            horizontal ? y : y + h,
            colors,
            stops,
            Shader.TileMode.CLAMP));
    canvas.drawRect(x, y, x + w, y + h, p);
    p.setShader(null);
  }

  private float previousSize;
  private Paint previousBrush;
  private final Paint[] brushes = new Paint[TypeStyle.values().length * 2];

  /** Retain one paint per face and number style. Mixed tables alternate them on every cell. */
  private Paint font(String text, float size, boolean strong) {
    TypeStyle role = TypeStyle.of(text, size, strong);
    boolean tabular = role.tabular(text);
    int key = role.ordinal() * 2 + (tabular ? 1 : 0);
    Paint brush = brushes[key];
    if (brush == null) {
      brush = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
      brush.setTypeface(fonts.face(role));
      if (tabular) brush.setFontFeatureSettings(BoardFonts.TABULAR);
      brushes[key] = brush;
    }
    brush.setTextSize(size);
    return brush;
  }

  @Override
  public float measure(String text, float size, boolean strong) {
    if (size == (int) size) {
      String key = (char) (((int) size << 1) + (strong ? 1 : 0)) + text;
      Float cached = measures.get(key);
      if (cached != null) return cached;
      float result = font(text, size, strong).measureText(text);
      measures.put(key, result);
      return result;
    }
    return font(text, size, strong).measureText(text);
  }

  @Override
  public void label(
      String text, float x, float y, float size, boolean strong, int align, int color) {
    Paint brush = font(text, size, strong);
    brush.setColor(color);
    if (size != previousSize || brush != previousBrush) {
      brush.getFontMetrics(metrics);
      previousSize = size;
      previousBrush = brush;
    }
    brush.setTextAlign(
        align == CENTER
            ? Paint.Align.CENTER
            : align == LEFT ? Paint.Align.LEFT : Paint.Align.RIGHT);
    canvas.drawText(text, x, y - (metrics.ascent + metrics.descent) / 2, brush);
  }

  @Override
  public boolean failed(String url) {
    return images.failed(url);
  }

  @Override
  public boolean image(String url, float x, float y, float w, float h, ImageFit fit) {
    boolean round = fit.portrait(), cover = round || fit == ImageFit.BACKDROP;
    Bitmap b = images.get(url, fit.crest() ? h : w, fit == ImageFit.DARK_CREST);
    if (b == null) return false;
    float sx = w / b.getWidth(),
        sy = h / b.getHeight(),
        scale = cover ? Math.max(sx, sy) : Math.min(sx, sy);
    Artwork sample = images.art.get(b);
    if (sample != null) {
      if (fit == ImageFit.BACKDROP) light = sample.light;
      if (fit.crest()) {
        scale = sample.scale(w, h);
        x += sample.offsetX * scale;
        y += sample.offsetY * scale;
      }
    }
    scale *= fit.zoom();
    float dw = b.getWidth() * scale, dh = b.getHeight() * scale;
    rect.set(x + (w - dw) / 2, y + fit.top(h, dh), x + (w + dw) / 2, y + fit.top(h, dh) + dh);
    if (round) {
      canvas.drawOval(x, y, x + w, y + h, images.portrait(b, rect));
      return true;
    }
    if (cover) {
      canvas.save();
      canvas.clipRect(x, y, x + w, y + h);
    }
    paint(Color.WHITE, 0);
    if (cover && w > 1000) {
      backdrop = images.backdrop(b);
      backdropRect.set(rect);
    }
    if (fit == ImageFit.WHITE_CREST) p.setColorFilter(WHITE_INK);
    canvas.drawBitmap(b, null, rect, p);
    if (fit == ImageFit.WHITE_CREST) p.setColorFilter(null);
    if (cover) canvas.restore();
    return true;
  }

  @Override
  public void beginMatch(Match game) {
    if (scene != null && animated && scene.lifting()) {
      base = canvas;
      canvas = scene.beginMatch();
    }
  }

  @Override
  public void endMatch() {
    if (base != null) {
      scene.finishMatch();
      canvas = base;
      base = null;
    }
  }

  @Override
  public void watchControl(String key, boolean hot, Runnable draw) {
    if (scene == null) draw.run();
    else scene.watch.record(this, canvas, key, animated && !hot, draw);
  }
}
