package tv.sportdeck;

import android.graphics.Canvas;
import android.graphics.RenderNode;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

/** The map camera animates on a separate layer. */
final class AtlasView extends View {
  private final MainActivity owner;
  private final AndroidSurface surface;

  private final MapMotion motion = new MapMotion();
  private AtlasPainter plan, pending;
  private final Layer layer = Build.VERSION.SDK_INT >= 29 ? new Layer() : null;

  // A moving focus ring otherwise replays every coastline and full-screen gradient.
  // The background stays soft at half resolution. All foreground text stays native.
  @android.annotation.TargetApi(29)
  private static final class Layer {
    private final RenderNode map = new RenderNode("SportDeck map");

    Layer() {
      map.setUseCompositingLayer(true, null);
    }

    void clear() {
      map.discardDisplayList();
    }

    void draw(Canvas target, AtlasView view, long now) {
      // Only the travelling map uses the smaller texture. The resting frame restores full detail.
      int step = view.motion.moving(now) ? 3 : 2;
      map.setPosition(0, 0, 1920 / step, 1080 / step);
      Canvas recording = map.beginRecording();
      try {
        recording.scale(1f / step, 1f / step);
        view.paint(recording, now);
      } finally {
        map.endRecording();
      }
      target.scale(step, step);
      target.drawRenderNode(map);
    }
  }

  private final Runnable settle = this::settle;
  private long lastTarget;

  private void settle() {
    AtlasPainter next = pending;
    pending = null;
    if (next != null && owner.inForeground()) apply(next, true);
  }

  AtlasView(MainActivity owner, AndroidSurface surface) {
    super(owner);
    this.owner = owner;
    this.surface = surface;
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  void clear() {
    pending = null;
    lastTarget = 0;
    removeCallbacks(settle);
    if (plan != null) {
      plan = null;
      if (layer != null) layer.clear();
      invalidate();
    }
  }

  void update(AtlasPainter next, boolean animate) {
    if (next == null) {
      clear();
      return;
    }
    if (animate && next.same(pending)) return;
    removeCallbacks(settle);
    pending = null;
    if (animate && plan != null && next.dark == plan.dark && !next.same(plan)) {
      long now = SystemClock.uptimeMillis();
      motion.freeze(now);
      pending = next;
      // During key repeats, wait for the destination instead of starting a camera move per row.
      postDelayed(settle, now - lastTarget < 230 ? 200 : 100);
      lastTarget = now;
    } else apply(next, animate);
  }

  private void apply(AtlasPainter next, boolean animate) {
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
    try {
      if (layer != null && canvas.isHardwareAccelerated()) layer.draw(canvas, this, now);
      else paint(canvas, now);
    } finally {
      canvas.restore();
    }
    if (motion.moving(now)) postInvalidateOnAnimation();
  }

  private void paint(Canvas canvas, long now) {
    surface.attach(canvas);
    try {
      plan.draw(motion.sample(now));
    } finally {
      surface.attach(null);
    }
  }
}
