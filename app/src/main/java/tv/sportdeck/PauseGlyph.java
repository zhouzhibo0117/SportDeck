package tv.sportdeck;

import static tv.sportdeck.CueInk.*;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.widget.TextView;

/** #36. Split the play triangle into two native paths; keep the status line stationary. */
final class PauseGlyph extends Drawable implements Runnable {
  private static final float[] TRIANGLE = {
      -7.5f,-10,.2f,-5.2f,.2f,5.2f,-7.5f,10, 0,-5.4f,8.5f,0,8.5f,0,0,5.4f
  };
  private static final float[] BARS = {
      -6,-10,-2,-10,-2,10,-6,10, 2,-10,6,-10,6,10,2,10
  };
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path path = new Path();
  private final long start = SystemClock.uptimeMillis();
  private final boolean paused;

  private PauseGlyph(TextView label,boolean paused) {
    this.paused = paused;
    int edge=Math.round(label.getTextSize());
    setBounds(0,0,edge,edge);
    paint.setColor(label.getCurrentTextColor());
  }

  static void set(TextView label, boolean paused, boolean animate) {
    Drawable d=label.getCompoundDrawables()[0];
    if (d instanceof PauseGlyph) {
      d.unscheduleSelf((PauseGlyph)d);
      label.setCompoundDrawables(null,null,null,null);
      label.setCompoundDrawablePadding(0);
    }
    if (!animate) return;
    label.setCompoundDrawablePadding(Math.round(label.getTextSize()*.23f));
    label.setCompoundDrawables(new PauseGlyph(label,paused),null,null,null);
  }

  @Override
  public void draw(Canvas c) {
    long now=SystemClock.uptimeMillis();
    float p=unit((now-start)/347f);
    float k=ease(paused?p:1-p);
    c.save();
    c.translate(getBounds().exactCenterX(),getBounds().exactCenterY());
    float scale=getBounds().height()/24f;
    c.scale(scale,scale);
    for (int i=0; i<16; i+=8) {
      path.rewind();
      for(int j=i; j<i+8; j+=2) {
        float x=lerp(TRIANGLE[j],BARS[j],k), y=lerp(TRIANGLE[j+1],BARS[j+1],k);
        if (j==i) path.moveTo(x,y);
        else path.lineTo(x,y);
      }
      path.close();
      c.drawPath(path,paint);
    }
    c.restore();
    if (p<1) {
      unscheduleSelf(this);
      scheduleSelf(this,now+16);
    }
  }

  @Override public void run() { invalidateSelf(); }
  @Override public void setAlpha(int value) { paint.setAlpha(value); }
  @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); }
  @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
