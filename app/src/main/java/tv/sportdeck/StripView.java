package tv.sportdeck;

import android.app.Activity;
import android.graphics.Canvas;
import android.view.View;

/**
 * Lazily loads the competition and two visible teams, using the same pipeline as the companion
 * panel.
 */
final class StripView extends View {
  private Pictures images;
  private AndroidSurface surface;
  private ScoreStrip strip;
  private float exposure = 1;
  private int previous;
  private long changedAt = -1;

  void expose(float amount) {
    exposure = amount;
    invalidate();
  }

  void adjust(int before) {
    previous = before;
    changedAt = android.os.SystemClock.uptimeMillis();
    invalidate();
  }

  StripView(Activity owner) {
    super(owner);
    setVisibility(GONE);
  }

  void show(ScoreStrip row) {
    if (images == null) {
      images = new Pictures((Activity) getContext(), this::invalidate);
      surface = new AndroidSurface(images, BoardFonts.get(getResources().getAssets()));
    }
    images.resume();
    if (strip == null || strip.height() != row.height()) requestLayout();
    strip = row;
    setContentDescription(strip.spoken());
    setVisibility(VISIBLE);
    invalidate();
  }

  void hide() {
    if (strip != null) images.stop();
    strip = null;
    exposure = 1;
    changedAt = -1;
    setVisibility(GONE);
  }

  void release() {
    if (images != null) images.destroy();
  }

  @Override
  protected void onMeasure(int width, int height) {
    int w =
        Math.min(
            MeasureSpec.getSize(width),
            Math.round(getResources().getDisplayMetrics().heightPixels * ScoreStrip.WIDTH / 1080f));
    setMeasuredDimension(
        w, strip == null ? 0 : Math.round(w * strip.height() / (float) ScoreStrip.WIDTH));
  }

  @Override
  protected void onDraw(Canvas canvas) {
    if (strip == null) return;
    canvas.save();
    float ratio = getWidth() / (float) ScoreStrip.WIDTH;
    canvas.scale(ratio, ratio);
    surface.attach(canvas);
    images.begin();
    try {
      float t = changedAt < 0 ? 1 : (android.os.SystemClock.uptimeMillis() - changedAt) / 405f;
      strip.draw(surface, exposure, previous, t);
      if (t < 1) postInvalidateOnAnimation();
      else changedAt = -1;
    } finally {
      images.end();
      surface.attach(null);
      canvas.restore();
    }
  }
}
