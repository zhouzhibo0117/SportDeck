package tv.sportdeck;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.widget.TextView;

/**
 * Playback uses native labels. Animate only their small leading drawable, never the video layer.
 */
final class LoadingMark extends Drawable implements Runnable {
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final boolean animate;
  private final int edge;

  static void bind(TextView label, boolean pending, boolean animate) {
    Drawable before = label.getCompoundDrawables()[0];
    if (pending && before instanceof LoadingMark) {
      ((LoadingMark) before).paint.setColor(label.getCurrentTextColor());
      label.invalidate();
      return;
    }
    if (!pending && !(before instanceof LoadingMark)) return;
    if (before instanceof LoadingMark) before.unscheduleSelf((LoadingMark) before);
    LoadingMark mark = pending ? new LoadingMark(label, animate) : null;
    label.setCompoundDrawablePadding(pending ? mark.edge / 3 : 0);
    label.setCompoundDrawables(mark, null, null, null);
  }

  private LoadingMark(TextView label, boolean animate) {
    this.animate = animate;
    edge = Math.round(label.getTextSize());
    setBounds(0, 0, edge, edge);
    paint.setColor(label.getCurrentTextColor());
    paint.setStrokeCap(Paint.Cap.ROUND);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(Math.max(1.5f, edge * .11f));
  }

  @Override
  public void draw(Canvas canvas) {
    long now = SystemClock.uptimeMillis();
    float angle = animate ? now % LivePulse.SPIN_MS * 360f / LivePulse.SPIN_MS : 0;
    float pad = edge * .1f;
    canvas.drawArc(pad, pad, edge - pad, edge - pad, angle - 90, 270, false, paint);
    if (animate) {
      unscheduleSelf(this);
      scheduleSelf(this, now + 52);
    }
  }

  @Override
  public void run() {
    invalidateSelf();
  }

  @Override
  public void setAlpha(int alpha) {
    paint.setAlpha(alpha);
  }

  @Override
  public void setColorFilter(ColorFilter filter) {
    paint.setColorFilter(filter);
  }

  @Override
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
}
