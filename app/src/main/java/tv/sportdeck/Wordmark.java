package tv.sportdeck;

import android.graphics.Canvas;

final class Wordmark {
  private boolean expanded, visible;

  void begin() {
    visible = false;
  }

  private long expandAt;
  private int color;

  boolean expanded() {
    return expanded && visible;
  }

  void draw(Surface surface, Canvas canvas, int ink, boolean full, boolean animated) {
    visible = true;
    Brand.draw(surface, ink, false);
    long now = android.os.SystemClock.uptimeMillis();
    if (full && !expanded) expandAt = animated ? now : now - 165;
    expanded = full;
    color = ink;
  }

  boolean overlay(Surface surface, Canvas canvas, long now) {
    boolean animating = now - expandAt < 165;
    if (animating) {
      canvas.save();
      canvas.clipRect(161, 20, 161 + 248 * (now - expandAt) / 165f, 154);
    }
    Brand.letters(surface, color);
    if (animating) canvas.restore();
    return animating;
  }
}
