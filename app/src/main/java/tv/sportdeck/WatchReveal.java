package tv.sportdeck;

import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.RenderNode;
import android.os.SystemClock;

/** Preserve the video controls' drawing order. */
@TargetApi(29)
final class WatchReveal {
  private final RenderNode button = new RenderNode("SportDeck watch");
  private String prior = "";
  private long since;
  private boolean visible;

  void begin() {
    visible = false;
  }

  void end() {
    if (!visible) {
      prior = "";
      since = 0;
    }
  }

  void clear() {
    visible = false;
    end();
    button.discardDisplayList();
  }

  void record(AndroidSurface s, Canvas base, String key, boolean animate, Runnable paint) {
    visible = true;
    if (!key.equals(prior)) {
      since = SystemClock.uptimeMillis();
      prior = key;
    }
    if (!animate) since = 0;
    button.setPosition(0, 0, 1920, 1080);
    Canvas nested = button.beginRecording();
    try {
      s.attach(nested);
      paint.run();
    } finally {
      button.endRecording();
      s.attach(base);
    }
    update(SystemClock.uptimeMillis());
    base.drawRenderNode(button);
  }

  boolean update(long now) {
    float alpha = visible && since > 0 ? Math.min(1f, .28f + .72f * (now - since) / 145f) : 1f;
    button.setAlpha(alpha);
    return alpha < 1;
  }
}
