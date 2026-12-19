package tv.sportdeck;

import android.graphics.*;

final class AndroidSurface implements Surface {
  private final Paint p =
      new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
  private final Paint.FontMetrics metrics = new Paint.FontMetrics();
  private final Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
  private final Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);
  private final RectF rect = new RectF();
  private final Path path = new Path();
  private final Pictures images;
  private Canvas canvas, base;
  private SceneView scene;
  private final RectF backdropRect = new RectF();
  private Bitmap backdrop;
  final LivePulse pulses = new LivePulse();
  final FocusMotion cursor = new FocusMotion();
  private boolean focused, animated;
  private final java.util.LinkedHashMap<String, Float> measures =
      new java.util.LinkedHashMap<String, Float>(256, .75f, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<String, Float> item) {
          return size() > 640;
        }
      };

  void start(Canvas c, SceneView layer, boolean animate) {
    canvas = c;
    scene = c.isHardwareAccelerated() ? layer : null;
    focused = false;
    cursor.begin();
    animated = animate;
    backdrop = null;
  }

  @Override
  public boolean beginStadium(Match m, boolean dark) {
    if (scene == null) return true;
    Bitmap image = images.get(m.background, 1920);
    Canvas recording = scene.beginStadium(canvas, m, dark, image);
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
  public void atlas(String region, boolean dark, Runnable draw) {
    if (scene == null) {
      draw.run();
      return;
    }
    Canvas output = canvas;
    Canvas recording = scene.beginBackground(output, region, dark, null, 0, 0, 1080);
    if (recording == null) return;
    canvas = recording;
    try {
      draw.run();
    } finally {
      canvas = output;
      scene.endStadium(output);
    }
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
    if (!focused) cursor.hide();
  }

  @Override
  public void focus(float x, float y, float w, float h, float radius, int color) {
    focused = true;
    cursor.move(x, y, w, h, radius, color, android.os.SystemClock.uptimeMillis(), animated);
  }

  @Override
  public void frost(float x, float y, float w, float h, float r) {
    if (backdrop == null) return;
    canvas.save();
    path.rewind();
    rect.set(x, y, x + w, y + h);
    path.addRoundRect(rect, r, r, Path.Direction.CW);
    canvas.clipPath(path);
    paint(Color.WHITE, 0);
    canvas.drawBitmap(backdrop, null, backdropRect, p);
    canvas.restore();
  }

  @Override
  public void tint(float x, float y, float w, float h, float r, int top, int bottom) {
    paint(Color.WHITE, 0);
    p.setShader(new LinearGradient(x, y, x, y + h, top, bottom, Shader.TileMode.CLAMP));
    canvas.drawRoundRect(x, y, x + w, y + h, r, r, p);
    p.setShader(null);
  }

  AndroidSurface(Pictures images) {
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
    int period;
    boolean dark;

    ChartImage(Chart chart) {
      bitmap = Bitmap.createBitmap(chart.width, chart.height, Bitmap.Config.ARGB_8888);
      bitmap.setDensity(Bitmap.DENSITY_NONE);
    }
  }

  private final java.util.EnumMap<Chart, ChartImage> charts = new java.util.EnumMap<>(Chart.class);

  void clearCharts() {
    charts.clear();
  }

  @Override
  public void chart(Chart chart, Match.Detail data, int period, boolean dark, Runnable draw) {
    prepareChart(chart, data, period, dark, draw);
    paint(Color.WHITE, 0);
    canvas.drawBitmap(charts.get(chart).bitmap, chart.x, chart.y, p);
  }

  @Override
  public void prepareChart(
      Chart chart, Match.Detail data, int period, boolean dark, Runnable draw) {
    ChartImage tile = charts.get(chart);
    if (tile == null) {
      tile = new ChartImage(chart);
      charts.put(chart, tile);
    }
    if (tile.data != data || tile.period != period || tile.dark != dark) {
      Canvas output = canvas;
      try {
        tile.bitmap.eraseColor(Color.TRANSPARENT);
        canvas = new Canvas(tile.bitmap);
        canvas.translate(-chart.x, -chart.y);
        draw.run();
        tile.bitmap.prepareToDraw();
        tile.data = data;
        tile.period = period;
        tile.dark = dark;
      } finally {
        canvas = output;
      }
    }
  }

  private final java.util.Map<VectorPath, Path> paths = new java.util.IdentityHashMap<>();

  private static Path compile(VectorPath shape) {
    Path output = new Path();
    shape.plot(
        new VectorPath.Sink() {
          public void move(float x, float y) {
            output.moveTo(x, y);
          }

          public void line(float x, float y) {
            output.lineTo(x, y);
          }

          public void quad(float a, float b, float x, float y) {
            output.quadTo(a, b, x, y);
          }

          public void cubic(float a, float b, float c, float d, float x, float y) {
            output.cubicTo(a, b, c, d, x, y);
          }

          public void close() {
            output.close();
          }
        });
    return output;
  }

  @Override
  public void vector(
      VectorPath shape, float x, float y, float size, float width, int color, float degrees) {
    Path cached = paths.get(shape);
    if (cached == null) {
      cached = compile(shape);
      paths.put(shape, cached);
    }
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
  public void beginFrame() {
    pulses.begin();
  }

  @Override
  public void live(Icon icon, float x, float y, float size, int tint) {
    pulses.add(icon, x, y, size, tint);
  }

  @Override
  public void movable(Icon icon, float x, float y, float size, int tint) {
    if (animated) cursor.addIcon(icon, x, y, size, tint);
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

  private void font(float size, boolean strong) {
    p.setTextSize(size);
    p.setTypeface(strong ? bold : regular);
  }

  @Override
  public float measure(String text, float size, boolean strong) {
    if (size == (int) size && text.length() > 2) {
      String key = (char) (((int) size << 1) + (strong ? 1 : 0)) + text;
      Float cached = measures.get(key);
      if (cached != null) return cached;
      font(size, strong);
      float result = p.measureText(text);
      measures.put(key, result);
      return result;
    }
    font(size, strong);
    return p.measureText(text);
  }

  @Override
  public void label(
      String text, float x, float y, float size, boolean strong, int align, int color) {
    paint(color, 0);
    font(size, strong);
    p.getFontMetrics(metrics);
    p.setTextAlign(
        align == CENTER
            ? Paint.Align.CENTER
            : align == LEFT ? Paint.Align.LEFT : Paint.Align.RIGHT);
    canvas.drawText(text, x, y - (metrics.ascent + metrics.descent) / 2, p);
  }

  @Override
  public boolean failed(String url) {
    return images.failed(url);
  }

  @Override
  public boolean image(
      String url, float x, float y, float w, float h, boolean cover, boolean round) {
    Bitmap b = images.get(url, w);
    if (b == null) return false;
    float sx = w / b.getWidth(),
        sy = h / b.getHeight(),
        scale = cover ? Math.max(sx, sy) : Math.min(sx, sy);
    float dw = b.getWidth() * scale, dh = b.getHeight() * scale;
    canvas.save();
    if (round) {
      path.rewind();
      path.addOval(x, y, x + w, y + h, Path.Direction.CW);
      canvas.clipPath(path);
    } else if (cover) canvas.clipRect(x, y, x + w, y + h);
    rect.set(x + (w - dw) / 2, y + (h - dh) / 2, x + (w + dw) / 2, y + (h + dh) / 2);
    paint(Color.WHITE, 0);
    if (cover && w > 1000) {
      backdrop = images.backdrop(b);
      backdropRect.set(rect);
    }
    canvas.drawBitmap(b, null, rect, p);
    canvas.restore();
    return true;
  }
}
