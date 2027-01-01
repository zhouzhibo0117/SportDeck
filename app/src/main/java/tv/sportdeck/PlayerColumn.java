package tv.sportdeck;

import android.app.Activity;
import android.graphics.Canvas;
import android.os.*;
import android.view.*;
import android.widget.FrameLayout;
import java.util.concurrent.*;

/** One measured column beside the decoder. A closed column owns no polling or visible images. */
abstract class PlayerColumn extends View {
  final WatchSession session;
  final Handler main = new Handler(Looper.getMainLooper());
  final ExecutorService worker = Executors.newSingleThreadExecutor();
  final Runnable refresh = this::update;
  private final Runnable advance = this::bind;
  private final boolean animated, left;
  private Pictures pictures;
  private AndroidSurface surface;
  Future<?> task;
  int generation;
  boolean open;

  PlayerColumn(
      Activity owner, FrameLayout screen, WatchSession session, boolean animated, boolean left) {
    super(owner);
    this.session = session;
    this.animated = animated;
    this.left = left;
    setVisibility(GONE);
    int edge = left ? Gravity.LEFT : Gravity.RIGHT;
    screen.addView(this, new FrameLayout.LayoutParams(-2, -2, edge | Gravity.CENTER_VERTICAL));
  }

  void fit(PlayerLayout layout) {
    FrameLayout.LayoutParams box = (FrameLayout.LayoutParams) getLayoutParams();
    box.width = layout.panelWidth;
    box.height = layout.panelHeight;
    if (left) box.leftMargin = layout.inset;
    else box.rightMargin = layout.inset;
  }

  void toggle() {
    generation++;
    open = !open;
    animate().cancel();
    if (open) {
      if (pictures == null) {
        pictures = new Pictures(getContext(), this::invalidate);
        surface = new AndroidSurface(pictures, BoardFonts.get(getContext().getAssets()));
      }
      pictures.resume();
      setVisibility(VISIBLE);
      setAlpha(animated ? 0 : 1);
      if (animated) animate().alpha(1).setDuration(PlayerMotion.PANEL).start();
      visibility(true);
      bind();
      update();
    } else {
      setVisibility(GONE);
      pictures.stop();
      main.removeCallbacks(refresh);
      main.removeCallbacks(advance);
      if (task != null) task.cancel(true);
      task = null;
      visibility(false);
    }
  }

  abstract void visibility(boolean visible);

  abstract String describe(long now);

  abstract void drawPanel(Surface s);

  abstract void update();

  final void bind() {
    main.removeCallbacks(advance);
    if (!open) return;
    if (session.delay > 0 && (!left || !session.viewer.protectedScore(session.current.match)))
      main.postDelayed(advance, 1000);
    setContentDescription(describe(System.currentTimeMillis()));
    invalidate();
  }

  @Override
  protected void onDraw(Canvas canvas) {
    if (!open) return;
    canvas.save();
    float scale =
        Math.min(
            getWidth() / (float) PlayerLayout.PANEL_W, getHeight() / (float) PlayerLayout.PANEL_H);
    canvas.scale(scale, scale);
    surface.attach(canvas);
    pictures.begin();
    try {
      drawPanel(surface);
    } finally {
      pictures.end();
      surface.attach(null);
      canvas.restore();
    }
  }

  void stop() {
    if (open) toggle();
    if (pictures != null) pictures.destroy();
    worker.shutdownNow();
  }
}
