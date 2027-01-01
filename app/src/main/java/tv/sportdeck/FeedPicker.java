package tv.sportdeck;

import static tv.sportdeck.CueInk.*;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.text.Layout;
import android.view.View;
import android.widget.*;

/**
 * Paint inside the picker's measured bounds. Shifting the view itself over SurfaceView loses
 * either edge on some TVs. The status, cursor and actual decoder selection stay independent.
 */
final class FeedPicker extends LinearLayout {
  private final Rect bounds = new Rect();
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path path = new Path();
  private TextView from, to, label, retry;
  private String size;
  private View row;
  private float sheet, selected, part;
  private long deadline;

  FeedPicker(Context owner) {
    super(owner);
    setOrientation(VERTICAL);
    paint.setStrokeCap(Paint.Cap.ROUND);
    paint.setStrokeJoin(Paint.Join.ROUND);
  }

  void focus(View line, TextView mark, long until) {
    row = line;
    retry = mark;
    deadline = until;
    invalidate();
  }

  void received(TextView previous, TextView current, TextView title, String dimensions) {
    from = previous;
    to = current;
    label = title;
    size = dimensions;
    part = 0;
    if (from != null) from.setText("");
    to.setText("");
  }

  void advance(float value) {
    part = value;
    invalidate();
  }

  void reset() {
    retry = label = from = to = null;
    deadline = 0;
    dock(0, 0);
  }

  // #75. The focus row is drawn a little ahead of the sheet on the receiving side.
  void dock(float offset, float lead) {
    sheet = offset;
    selected = lead;
    invalidate();
  }

  private void locate(View v) {
    bounds.set(0,0,v.getWidth(),v.getHeight());
    offsetDescendantRectToMyCoords(v,bounds);
  }

  private void piece(Canvas c, int top, int bottom, float x) {
    if (bottom <= top || Math.abs(x) >= 1) return;
    c.save();
    if (c.clipRect(0,top,getWidth(),bottom)) {
      c.translate(x*getWidth(), 0);
      super.draw(c);
    }
    c.restore();
  }

  @Override
  public void draw(Canvas c) {
    if (sheet!=0 || selected!=0) {
      if (row==null || sheet==selected) piece(c,0,getHeight(),sheet);
      else {
        locate(row);
        piece(c,0,bounds.top,sheet);
        piece(c,bounds.top,bounds.bottom,selected);
        piece(c,bounds.bottom,getHeight(),sheet);
      }
      return;
    }
    super.draw(c);
    if (to != null) {
      cursor(c);
      corners(c);
    } else if (retry != null && deadline>0) retry(c);
  }

  // #37 follows the actual first-frame callback. An off-screen source never borrows another row.
  private void cursor(Canvas c) {
    locate(to);
    float x = bounds.exactCenterX(), y=bounds.exactCenterY(), r=to.getTextSize()*.4f;
    float t=part(part,0,.722f);
    float origin=y;
    if (from!=null) {
      locate(from);
      origin=bounds.exactCenterY();
    }
    float cy=lerp(origin,y,t);
    int color=Math.abs(y-cy)<to.getHeight()*.49f?to.getCurrentTextColor()
        :from!=null?from.getCurrentTextColor():to.getCurrentTextColor();
    paint.setColor(color);
    paint.setStyle(Paint.Style.FILL);
    path.rewind();
    path.moveTo(x-r*.7f,cy-r);
    path.lineTo(x+r,cy);
    path.lineTo(x-r*.7f,cy+r);
    path.close();
    c.drawPath(path,paint);
  }

  // #17. Resolve the digits on the actual localized line, including fallback TV typefaces.
  private void corners(Canvas c) {
    if (size.isEmpty()) return;
    Layout layout=label.getLayout();
    if (layout==null || layout.getLineCount()==0) return;
    int start=layout.getText().toString().indexOf(size);
    if (start<0) return;
    int end=start+size.length(), line=layout.getLineForOffset(start);
    if (layout.getLineForOffset(end-1)!=line || layout.getEllipsisCount(line)!=0) return;
    locate(label);
    float a=part(part,0,.18f)*(1-part(part,.62f,1));
    float k=part(part,.03f,.61f);
    float em=label.getTextSize(), pad=em*lerp(.69f,.23f,k);
    float left=bounds.left+label.getTotalPaddingLeft()+layout.getPrimaryHorizontal(start);
    float right=left+label.getPaint().measureText(size);
    float top=bounds.top+label.getTotalPaddingTop()+layout.getLineTop(line);
    float bottom=top+layout.getLineBottom(line)-layout.getLineTop(line);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(Math.max(1.5f,em*.105f));
    paint.setColor(fade(label.getCurrentTextColor(),a));
    for(int xSign=-1;xSign<=1;xSign+=2) for(int ySign=-1;ySign<=1;ySign+=2) {
      float x=xSign<0?left-pad:right+pad;
      float y=ySign<0?top-pad*.48f:bottom+pad*.48f;
      path.rewind();
      path.moveTo(x-xSign*em*.38f,y);
      path.lineTo(x,y);
      path.lineTo(x,y-ySign*em*.27f);
      c.drawPath(path,paint);
    }
  }

  // #76. Use the selection's real eligibility deadline, not a separate countdown.
  private void retry(Canvas c) {
    long ms=deadline-SystemClock.elapsedRealtime();
    if (ms>2000 || ms<=-310) return;
    locate(retry);
    float x=bounds.exactCenterX(), y=bounds.exactCenterY(), r=retry.getTextSize()*.51f;
    float u=unit(1-ms/2000f);
    int ink=fade(retry.getCurrentTextColor(),part(u,0,.15f)*part(ms,-310,-80));
    paint.setStrokeWidth(Math.max(1.5f,r*.2f));
    paint.setStyle(Paint.Style.STROKE);
    paint.setColor(fade(ink,.25f));
    c.drawCircle(x,y,r,paint);
    paint.setColor(ink);
    c.drawArc(x-r,y-r,x+r,y+r,-43,325*u,false,paint);
    if (ms<=0) {
      c.save();
      c.rotate(12,x,y);
      c.drawLine(x-r*.29f,y-r*1.28f,x+r*.12f,y-r,paint);
      c.drawLine(x-r*.22f,y-r*.63f,x+r*.12f,y-r,paint);
      c.restore();
    }
    postInvalidateOnAnimation();
  }
}
