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
  Graphics2D g = frame.createGraphics();
  final ListBounds textBounds = new ListBounds();
  final java.util.List<Rectangle2D.Float> portraits = new ArrayList<>();
  final java.util.List<Rect> crests = new ArrayList<>();
  private final java.util.Deque<Graphics2D> clips = new java.util.ArrayDeque<>();

  @Override
  public void clip(float x, float y, float w, float h) {
    clips.push(g);
    g = (Graphics2D) g.create();
    g.clip(new Rectangle2D.Float(x, y, w, h));
  }

  @Override
  public void restoreClip() {
    g.dispose();
    g = clips.pop();
  }

  boolean balanced() {
    return clips.isEmpty();
  }

  int focusCount;
  final Rectangle2D.Float focusBounds = new Rectangle2D.Float();

  /** Check foreground text in a single, unobscured band of the current frame. */
  static final class Rect extends Rectangle2D.Float {
    Rect(float x, float y, float w, float h) {
      super(x, y, w, h);
    }
  }

  static final class ListBounds {
    final java.util.List<Rect> boxes = new ArrayList<>();
    final java.util.List<String> text = new ArrayList<>();

    void clear() {
      boxes.clear();
      text.clear();
    }

    void check(float top, float bottom) {
      for (int i = 0; i < boxes.size(); i++) {
        Rectangle2D a = boxes.get(i);
        if (a.getCenterY() < top || a.getCenterY() > bottom) continue;
        for (int j = 0; j < i; j++) {
          Rectangle2D b = boxes.get(j);
          if (b.getCenterY() >= top && b.getCenterY() <= bottom && a.intersects(b))
            throw new AssertionError("Text overlap: " + text.get(j) + " / " + text.get(i));
        }
      }
    }
  }

  boolean measureOnly;
  final Set<String> labels = new HashSet<>();
  final Set<String> unavailable = new HashSet<>();

  final EnumSet<Chart> prepared = EnumSet.noneOf(Chart.class);

  @Override
  public void prepareChart(
      Chart chart, Match.Detail data, int period, boolean dark, Runnable draw) {
    prepared.add(chart);
  }

  private boolean menuOpen;

  @Override
  public void beginFrame(boolean menuOpen) {
    this.menuOpen = menuOpen;
    textBounds.clear();
    portraits.clear();
    crests.clear();
    focusCount = 0;
    pulses.begin();
    note = null;
    noteGlyphAlpha = noteTextAlpha = centerMarks = 0;
  }

  final LivePulse pulses = new LivePulse();
  FooterNote note;
  int noteAlpha = 255;
  boolean compact;

  @Override
  public boolean compactDisplay() {
    return compact;
  }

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
    if (!menuOpen) pulses.add(icon, x, y, size, tint);
    Surface.super.live(icon, x, y, size, tint);
  }

  FocusMotion overlay;
  int vectors;
  boolean checkMatchPanel;
  int centeredTeams;

  @Override
  public void movable(Icon icon, float x, float y, float size, int tint) {
    if (overlay == null || menuOpen) Surface.super.movable(icon, x, y, size, tint);
    else overlay.addIcon(icon, x, y, size, tint);
  }

  public boolean failed(String url) {
    return unavailable.contains(url);
  }

  final Set<String> requested = new HashSet<>();
  private final Map<String, String> media = new HashMap<>();
  private float light;

  @Override
  public float stadiumLight() {
    return light;
  }

  @Override
  public boolean beginStadium(Match game, boolean dark) {
    light = .5f;
    return true;
  }

  private final Map<String, Artwork> measurements = new HashMap<>();
  private final Map<String, BufferedImage> decoded = new HashMap<>();
  private final DesktopText type = new DesktopText();

  DesktopSurface() throws Exception {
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
  public void focus(float x, float y, float w, float h, float r, int color) {
    focusCount++;
    focusBounds.setRect(x, y, w, h);
    Surface.super.focus(x, y, w, h, r, color);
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

  private BufferedImage header;
  private int left, baseColor, right;

  @Override
  public void matchBackdrop(int home, int base, int away) {
    if (header == null || left != home || baseColor != base || right != away) {
      left = home;
      baseColor = base;
      right = away;
      Surface.super.matchBackdrop(home, base, away);
      if (header == null) header = new BufferedImage(1920, 512, BufferedImage.TYPE_INT_RGB);
      Graphics2D copy = header.createGraphics();
      copy.drawImage(frame, 0, 0, null);
      copy.dispose();
    } else g.drawImage(header, 0, 0, null);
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

  @Override
  public float measure(String text, float size, boolean strong) {
    return text.isEmpty()
        ? 0
        : type.layout(text, size, strong, g.getFontRenderContext()).getAdvance();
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
    if (recording != null) recording.add(text);
    paint(c, 0);
    if (text.isEmpty()) return;
    java.awt.font.TextLayout layout = type.layout(text, size, strong, g.getFontRenderContext());
    float width = layout.getAdvance();
    float pos = x - width * (align + 1) * .5f;
    if (pos < -.1 || pos + width > 1920.1 || y < 0 || y > 1080)
      throw new AssertionError("Out of frame: " + text);
    if (!text.trim().isEmpty() && (c >>> 24) > 70) {
      textBounds.boxes.add(new Rect(pos, y - .38f * size, width, .76f * size));
      textBounds.text.add(text);
    }
    if (!measureOnly) layout.draw(g, pos, y + (layout.getAscent() - layout.getDescent()) / 2f);
  }

  void supply(String url, BufferedImage image) {
    if (HistoricalTeams.allowed(url)) image = seasonCrest(image);
    decoded.put(url, image);
    measurements.remove(url);
  }

  private static BufferedImage seasonCrest(BufferedImage src) {
    int w = src.getWidth(), h = src.getHeight();
    int[] pixels = CrestMatte.extract(w, h, data -> src.getRGB(0, 0, w, h, data, 0, w));
    if (pixels == null) return src;
    BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    out.setRGB(0, 0, w, h, pixels, 0, w);
    return out;
  }

  @Override
  public boolean image(String url, float x, float y, float w, float h, ImageFit fit) {
    boolean round = fit.portrait(), cover = round || fit == ImageFit.BACKDROP;
    if (url.isEmpty()) return false;
    if (round) portraits.add(new Rectangle2D.Float(x, y, w, h));
    if (fit.crest()) crests.add(new Rect(x, y, w, h));
    if (fit == ImageFit.DARK_CREST) {
      String key = SeasonMarks.resource(url);
      String local = "crest_" + key + "_night";
      if (key != null
          && (decoded.containsKey(local) || media.containsKey(local))
          && image(local, x, y, w, h, ImageFit.CREST)) return true;
    }
    String hd = SeasonMarks.source(url, fit == ImageFit.DARK_CREST, this::failed);
    if (!url.equals(hd) && (decoded.containsKey(hd) || media.containsKey(hd)))
      return image(hd, x, y, w, h, fit);
    requested.add(url);
    if (failed(url)) return false;
    BufferedImage image = decoded.get(url);
    if (image == null) {
      String path = media.get(url);
      if (path == null) return false;
      try {
        if (fit == ImageFit.BACKDROP) {
          VenuePhoto photo = VenuePhoto.find(url);
          byte[] bytes = Files.readAllBytes(Paths.get(path));
          if (photo == null || !photo.matches(bytes)) return false;
          image = ImageIO.read(new ByteArrayInputStream(bytes));
        } else image = ImageIO.read(new File(path));
      } catch (IOException ex) {
        return false;
      }
      if (image == null) return false;
      supply(url, image);
      image = decoded.get(url);
    }
    if (fit == ImageFit.BACKDROP) {
      VenuePhoto frame = VenuePhoto.find(url);
      if (frame == null || image.getWidth() != frame.width || image.getHeight() != frame.height)
        return false;
      image = image.getSubimage(frame.left, frame.top, frame.span, frame.rows);
    }
    float sx = w / image.getWidth(),
        sy = h / image.getHeight(),
        scale = cover ? Math.max(sx, sy) : Math.min(sx, sy);
    Artwork sample = null;
    if (fit.crest() || fit == ImageFit.BACKDROP) {
      BufferedImage src = image;
      sample =
          measurements.computeIfAbsent(
              url,
              ignored ->
                  fit.crest()
                      ? Artwork.crest(
                          src.getWidth(),
                          src.getHeight(),
                          (yy, row) -> src.getRGB(0, yy, row.length, 1, row, 0, row.length))
                      : Artwork.backdrop(src.getWidth(), src.getHeight(), src::getRGB));
    }
    if (sample != null) {
      if (fit == ImageFit.BACKDROP) light = sample.light;
      if (fit.crest()) {
        scale = sample.scale(w, h);
        x += sample.offsetX * scale;
        y += sample.offsetY * scale;
      }
    }
    if (fit == ImageFit.WHITE_CREST) {
      BufferedImage white =
          new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
      for (int row = 0; row < image.getHeight(); row++)
        for (int col = 0; col < image.getWidth(); col++)
          white.setRGB(col, row, image.getRGB(col, row) | 0x00ffffff);
      image = white;
    }
    scale *= fit.zoom();
    float dw = image.getWidth() * scale, dh = image.getHeight() * scale;
    Shape old = g.getClip();
    if (round) g.clip(new Ellipse2D.Float(x, y, w, h));
    else if (cover) g.clip(new Rectangle2D.Float(x, y, w, h));
    g.drawImage(
        image,
        Math.round(x + (w - dw) / 2),
        Math.round(y + fit.top(h, dh)),
        Math.round(dw),
        Math.round(dh),
        null);
    g.setClip(old);
    return true;
  }

  private static final class Tile {
    PanelStamp stamp;
    BufferedImage pixels;
    final Set<String> labels = new HashSet<>();
  }

  private Set<String> recording;
  private final EnumMap<PanelStamp.Slot, Tile> tiles = new EnumMap<>(PanelStamp.Slot.class);

  public void panel(PanelStamp stamp, Runnable draw) {
    if (stamp.slot == PanelStamp.Slot.BRACKET) {
      draw.run();
      return;
    }
    Tile tile = tiles.computeIfAbsent(stamp.slot, k -> new Tile());
    int x = stamp.slot == PanelStamp.Slot.PERIODS ? 960 : 72;
    int w =
        stamp.slot == PanelStamp.Slot.PERIODS || stamp.slot == PanelStamp.Slot.LEAD ? 888 : 1776;
    if (!stamp.same(tile.stamp)) {
      Graphics2D prior = g;
      tile.labels.clear();
      recording = tile.labels;
      if (tile.pixels == null)
        tile.pixels = new BufferedImage(w, 544, BufferedImage.TYPE_INT_ARGB_PRE);
      g = tile.pixels.createGraphics();
      try {
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, w, 544);
        g.setComposite(AlphaComposite.SrcOver);
        g.setRenderingHints(prior.getRenderingHints());
        g.translate(-x, -432);
        draw.run();
        tile.stamp = stamp;
      } finally {
        g.dispose();
        g = prior;
        recording = null;
      }
    } else labels.addAll(tile.labels);
    g.drawImage(tile.pixels, x, 432, null);
  }

  private AtlasPainter previousMap;
  private BufferedImage map;

  public void map(AtlasPainter atlas) {
    if (!atlas.same(previousMap)) {
      if (map == null) map = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_RGB);
      Graphics2D prior = g;
      g = map.createGraphics();
      try {
        g.setRenderingHints(prior.getRenderingHints());
        atlas.draw();
        previousMap = atlas;
      } finally {
        g.dispose();
        g = prior;
      }
    }
    g.drawImage(map, 0, 0, null);
  }
}
