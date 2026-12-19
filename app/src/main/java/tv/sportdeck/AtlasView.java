package tv.sportdeck;

import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.View;

/** Camera animation never invalidates the board, image queue or focus ring. */
final class AtlasView extends View {
  private final MainActivity owner;
  private final AndroidSurface surface;

  private final MapMotion motion = new MapMotion();
  private AtlasPainter plan;

  AtlasView(MainActivity owner, AndroidSurface surface) {
    super(owner);
    this.owner = owner;
    this.surface = surface;
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  void clear() {
    if (plan != null) {
      plan = null;
      invalidate();
    }
  }

  void update(AtlasPainter next, boolean animate) {
    if (next == null) {
      clear();
      return;
    }
    boolean moving = motion.move(next.camera, SystemClock.uptimeMillis(), animate && plan != null);
    if (!moving && next.same(plan)) return;
    plan = next;
    invalidate();
  }

  @Override
  protected void onDraw(Canvas canvas) {
    if (!owner.inForeground() || plan == null) return;
    long now = SystemClock.uptimeMillis();
    float scale = Math.min(getWidth() / 1920f, getHeight() / 1080f);
    canvas.save();
    canvas.translate((getWidth() - 1920 * scale) / 2, (getHeight() - 1080 * scale) / 2);
    canvas.scale(scale, scale);
    canvas.clipRect(0, 0, 1920, 1080);
    surface.attach(canvas);
    try {
      plan.draw(motion.sample(now));
    } finally {
      surface.attach(null);
      canvas.restore();
    }
    if (motion.moving(now)) postInvalidateOnAnimation();
  }
}
