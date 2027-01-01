package tv.sportdeck;

import android.graphics.*;
import java.util.*;

/**
 * Android implementation of the desktop scenarios' recording contract. Selected only by
 * emulator_suite.py. Use Android's font metrics, vector paths and canvas, with no network media.
 */
final class DesktopSurface implements Surface {
  static BoardFonts fonts;
  static int frames, labelsDrawn;
  final AndroidSurface out = new AndroidSurface(null, fonts);
  private final Picture picture = new Picture();
  final java.util.List<Rect> crests = new ArrayList<>();
  final Set<String> labels = new HashSet<>(),
      requested = new HashSet<>(),
      unavailable = new HashSet<>();
  final EnumSet<Chart> prepared = EnumSet.noneOf(Chart.class);
  final Bounds textBounds = new Bounds();
  final Rect focusBounds = new Rect();
  final LivePulse pulses = new LivePulse();
  FocusMotion overlay;
  int vectors, centeredTeams, focusCount, depth;
  boolean checkMatchPanel, menuOpen;

  static final class Rect {
    float x, y, width, height;

    Rect() {}

    Rect(float x, float y, float w, float h) {
      this.x = x;
      this.y = y;
      width = w;
      height = h;
    }

    float getMinX() { return x; }

    float getMinY() { return y; }

    float getMaxX() { return x + width; }

    float getMaxY() { return y + height; }

    float getCenterX() {
      return x + width / 2;
    }

    float getCenterY() {
      return y + height / 2;
    }

    boolean contains(float l, float t, float w, float h) {
      return l >= x && t >= y && l + w <= x + width && t + h <= y + height;
    }
  }

  static final class Bounds {
    void clear() {
      boxes.clear();
      text.clear();
    }

    final List<Rect> boxes = new ArrayList<>();
    final List<String> text = new ArrayList<>();

    void check(float top, float bottom) {
      for (int i = 0; i < boxes.size(); i++) {
        Rect a = boxes.get(i);
        if (a.getCenterY() < top || a.getCenterY() > bottom) continue;
        for (int j = 0; j < i; j++) {
          Rect b = boxes.get(j);
          if (b.getCenterY() >= top
              && b.getCenterY() <= bottom
              && a.x < b.x + b.width
              && b.x < a.x + a.width
              && a.y < b.y + b.height
              && b.y < a.y + a.height)
            throw new AssertionError("Overlap " + text.get(j) + " / " + text.get(i));
        }
      }
    }
  }

  DesktopSurface() {
    out.start(picture.beginRecording(1920, 1080), null, false);
  }

  public void beginFrame(boolean menu) {
    if (!balanced()) throw new AssertionError("Unbalanced clipping");
    picture.endRecording();
    out.start(picture.beginRecording(1920, 1080), null, false);
    textBounds.text.clear();
    crests.clear();
    textBounds.boxes.clear();
    menuOpen = menu;
    focusCount = 0;
    pulses.begin();
    frames++;
  }

  boolean balanced() {
    return depth == 0;
  }

  public void clip(float x, float y, float w, float h) {
    out.clip(x, y, w, h);
    depth++;
  }

  public void restoreClip() {
    out.restoreClip();
    depth--;
  }

  public void prepareChart(Chart c, Match.Detail data, int period, boolean dark, Runnable draw) {
    prepared.add(c);
  }

  public void live(Icon i, float x, float y, float size, int tint) {
    if (!menuOpen) pulses.add(i, x, y, size, tint);
    Surface.super.live(i, x, y, size, tint);
  }

  public void movable(Icon i, float x, float y, float size, int tint) {
    if (overlay == null || menuOpen) Surface.super.movable(i, x, y, size, tint);
    else overlay.addIcon(i, x, y, size, tint);
  }

  public void focus(float x, float y, float w, float h, float radius, int color) {
    focusCount++;
    focusBounds.x = x;
    focusBounds.y = y;
    focusBounds.width = w;
    focusBounds.height = h;
    Surface.super.focus(x, y, w, h, radius, color);
  }

  public void box(float x, float y, float w, float h, float r, int c) {
    out.box(x, y, w, h, r, c);
  }

  public void border(float x, float y, float w, float h, float r, float t, int c) {
    out.border(x, y, w, h, r, t, c);
  }

  public void line(float x, float y, float a, float b, float w, int c) {
    out.line(x, y, a, b, w, c);
  }

  public void vector(
      VectorPath p, float x, float y, float size, float stroke, int color, float rotation) {
    vectors++;
    out.vector(p, x, y, size, stroke, color, rotation);
  }

  public void polygon(float[] pts, int color) {
    out.polygon(pts, color);
  }

  public void gradient(
      float x, float y, float w, float h, boolean horiz, int[] colors, float[] stops) {
    out.gradient(x, y, w, h, horiz, colors, stops);
  }

  public float measure(String s, float size, boolean strong) {
    return out.measure(s, size, strong);
  }

  public void label(String s, float x, float y, float size, boolean strong, int align, int color) {
    labelsDrawn++;
    labels.add(s);
    if (s.isEmpty()) return;
    float width = measure(s, size, strong), left = x - width * (align + 1) / 2;
    if (!Float.isFinite(width) || left < -.1f || left + width > 1920.1f || y < 0 || y > 1080)
      throw new AssertionError(
          "Outside display " + s + " at " + left + "," + y + " width " + width);
    if (checkMatchPanel && x < 740 && y >= 655 && y <= 706) {
      if (align != CENTER || left < 88 || left + width > 738)
        throw new AssertionError("Match panel " + s);
      centeredTeams++;
    }
    if ((color >>> 24) > 70 && !s.trim().isEmpty()) {
      textBounds.boxes.add(new Rect(left, y - size * .38f, width, size * .76f));
      textBounds.text.add(s);
    }
    out.label(s, x, y, size, strong, align, color);
  }

  public boolean failed(String url) {
    return unavailable.contains(url);
  }

  public boolean image(String url, float x, float y, float w, float h, ImageFit fit) {
    if (fit.crest()) crests.add(new Rect(x, y, w, h));
    if (!url.isEmpty()) requested.add(url);
    return false;
  }
}
