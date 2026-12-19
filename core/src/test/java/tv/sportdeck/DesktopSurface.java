package tv.sportdeck;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Headless counterpart of AndroidSurface. Uses the same layout, focus and image-request calls. */
final class DesktopSurface implements Surface {
  final BufferedImage frame = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_RGB);
  final Graphics2D g = frame.createGraphics();
  final Set<String> labels = new HashSet<>();
  final Set<String> unavailable = new HashSet<>();

  final EnumSet<Chart> prepared = EnumSet.noneOf(Chart.class);

  @Override
  public void prepareChart(
      Chart chart, Match.Detail data, int period, boolean dark, Runnable draw) {
    prepared.add(chart);
  }

  @Override
  public void beginFrame() {
    pulses.begin();
    note = null;
    noteGlyphAlpha = noteTextAlpha = centerMarks = 0;
  }

  final LivePulse pulses = new LivePulse();
  FooterNote note;
  int noteAlpha = 255;
  int noteGlyphAlpha, noteTextAlpha, centerMarks;
  boolean renderingNote;

  @Override
  public void footerNote(FooterNote value) {
    note = value;
    renderingNote = true;
    try {
      value.draw(this, noteAlpha);
    } finally {
      renderingNote = false;
    }
  }

  @Override
  public void live(Icon icon, float x, float y, float size, int tint) {
    pulses.add(icon, x, y, size, tint);
    Surface.super.live(icon, x, y, size, tint);
  }

  FocusMotion overlay;
  int vectors;
  boolean checkMatchPanel;
  int centeredTeams;

  @Override
  public void movable(Icon icon, float x, float y, float size, int tint) {
    if (overlay == null) Surface.super.movable(icon, x, y, size, tint);
    else overlay.addIcon(icon, x, y, size, tint);
  }

  public boolean failed(String url) {
    return unavailable.contains(url);
  }

  final Set<String> requested = new HashSet<>();
  private final Map<String, String> media = new HashMap<>();
  private final Map<String, BufferedImage> decoded = new HashMap<>();
  private final Font normal, bold;

  private static Font type(String key, int style) throws Exception {
    String path = System.getenv(key);
    return path == null
        ? new Font("SansSerif", style, 24)
        : Font.createFont(Font.TRUETYPE_FONT, new File(path));
  }

  DesktopSurface() throws Exception {
    normal = type("SD_FONT", Font.PLAIN);
    bold = type("SD_BOLD", Font.BOLD);
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(
        RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    g.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    String file = System.getenv("SD_MEDIA");
    if (file != null)
      for (String line : Files.readAllLines(Paths.get(file))) {
        String[] cols = line.split("\\t");
        media.put(cols[0], cols[1]);
      }
  }

  private void paint(int col, float size) {
    g.setColor(new Color(col, true));
    if (size > 0) g.setStroke(new BasicStroke(size, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
  }

  @Override
  public void box(float x, float y, float w, float h, float r, int c) {
    if (x + w / 2 == 960 && y + h / 2 == 540 && w == h && w < 60) centerMarks++;
    paint(c, 0);
    g.fill(new RoundRectangle2D.Float(x, y, w, h, r * 2, r * 2));
  }

  @Override
  public void border(float x, float y, float w, float h, float r, float t, int c) {
    if (x + w / 2 == 960 && y + h / 2 == 540 && w == h && w < 60) centerMarks++;
    paint(c, t);
    g.draw(new RoundRectangle2D.Float(x, y, w, h, r * 2, r * 2));
  }

  @Override
  public void line(float x, float y, float ex, float ey, float t, int c) {
    paint(c, t);
    g.draw(new Line2D.Float(x, y, ex, ey));
  }

  private final java.util.Map<VectorPath, Path2D.Float> paths = new java.util.IdentityHashMap<>();

  private static Path2D.Float compile(VectorPath shape) {
    Path2D.Float output = new Path2D.Float();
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
            output.curveTo(a, b, c, d, x, y);
          }

          public void close() {
            output.closePath();
          }
        });
    return output;
  }

  @Override
  public void vector(
      VectorPath shape, float x, float y, float size, float width, int color, float degrees) {
    if (renderingNote) noteGlyphAlpha = color >>> 24;
    vectors++;
    Path2D.Float cached = paths.get(shape);
    if (cached == null) {
      cached = compile(shape);
      paths.put(shape, cached);
    }
    paint(color, width);
    AffineTransform saved = g.getTransform();
    g.translate(x, y);
    if (degrees != 0) g.rotate(Math.toRadians(degrees));
    g.scale(size / 24f, size / 24f);
    g.translate(-12, -12);
    if (width > 0) g.draw(cached);
    else g.fill(cached);
    g.setTransform(saved);
  }

  @Override
  public void polygon(float[] p, int c) {
    Path2D path = new Path2D.Float();
    path.moveTo(p[0], p[1]);
    for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
    path.closePath();
    paint(c, 0);
    g.fill(path);
  }

  @Override
  public void gradient(
      float x, float y, float w, float h, boolean horizontal, int[] colors, float[] stops) {
    Color[] all = new Color[colors.length];
    for (int i = 0; i < all.length; i++) all[i] = new Color(colors[i], true);
    g.setPaint(
        new LinearGradientPaint(x, y, horizontal ? x + w : x, horizontal ? y : y + h, stops, all));
    g.fill(new Rectangle2D.Float(x, y, w, h));
  }

  @Override
  public void tint(float x, float y, float w, float h, float r, int a, int b) {
    g.setPaint(new GradientPaint(x, y, new Color(a, true), x, y + h, new Color(b, true)));
    g.fill(new RoundRectangle2D.Float(x, y, w, h, r * 2, r * 2));
  }

  private Font font(float size, boolean strong) {
    return (strong ? bold : normal).deriveFont(size);
  }

  @Override
  public float measure(String text, float size, boolean strong) {
    return (float) font(size, strong).getStringBounds(text, g.getFontRenderContext()).getWidth();
  }

  @Override
  public void label(String text, float x, float y, float size, boolean strong, int align, int c) {
    if (checkMatchPanel && x < 740 && y >= 655 && y <= 706) {
      float half = measure(text, size, strong) / 2;
      if (align != CENTER || x - half < 88 || x + half > 738)
        throw new AssertionError("Team label outside match panel: " + text);
      centeredTeams++;
    }
    if (renderingNote) noteTextAlpha = c >>> 24;
    labels.add(text);
    paint(c, 0);
    g.setFont(font(size, strong));
    FontMetrics fm = g.getFontMetrics();
    float pos = x - measure(text, size, strong) * (align + 1) * .5f;
    if (pos < -.1 || pos + measure(text, size, strong) > 1920.1 || y < 0 || y > 1080)
      throw new AssertionError("Out of frame: " + text);
    g.drawString(text, pos, y + (fm.getAscent() - fm.getDescent()) / 2f);
  }

  @Override
  public boolean image(
      String url, float x, float y, float w, float h, boolean cover, boolean round) {
    if (url.isEmpty()) return false;
    requested.add(url);
    if (failed(url)) return false;
    String path = media.get(url);
    if (path == null) return false;
    BufferedImage image = decoded.get(url);
    if (image == null) {
      try {
        image = ImageIO.read(new File(path));
      } catch (IOException ex) {
        return false;
      }
      if (image == null) return false;
      decoded.put(url, image);
    }
    float sx = w / image.getWidth(),
        sy = h / image.getHeight(),
        scale = cover ? Math.max(sx, sy) : Math.min(sx, sy);
    float dw = image.getWidth() * scale, dh = image.getHeight() * scale;
    Shape old = g.getClip();
    if (round) g.clip(new Ellipse2D.Float(x, y, w, h));
    else if (cover) g.clip(new Rectangle2D.Float(x, y, w, h));
    g.drawImage(
        image,
        Math.round(x + (w - dw) / 2),
        Math.round(y + (h - dh) / 2),
        Math.round(dw),
        Math.round(dh),
        null);
    g.setClip(old);
    return true;
  }
}
