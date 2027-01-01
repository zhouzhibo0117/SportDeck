package tv.sportdeck;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** On Android 10+ the incoming content can move on the render thread while chrome stays still. */
@TargetApi(29)
final class SceneView extends View {
  final CrestNodes crests = new CrestNodes();
  final PanelNodes panels = new PanelNodes();

  private static RenderNode photoLayer() {
    RenderNode node = new RenderNode("SportDeck stadium");
    node.setPosition(0, 0, VenuePhoto.WIDTH, VenuePhoto.HEIGHT);
    node.setClipToBounds(true);
    return node;
  }

  private RenderNode stadium = photoLayer();
  private String stadiumKey = "";
  private Bitmap stadiumImage;
  private boolean stadiumDark, arriving;
  private int leftColor, rightColor;

  Canvas beginStadium(Canvas output, Match m, boolean dark, Bitmap image, boolean animated) {
    boolean ready = stadium.hasDisplayList() && stadiumDark == dark;
    boolean same = ready && m.key.equals(stadiumKey)
        && leftColor == m.teamAt(0).color
        && rightColor == m.teamAt(1).color;
    if (same && image == stadiumImage) {
      if (!animated) releasePrior();
      drawStadium(output);
      return null;
    }
    boolean arrival = same && stadiumImage == null;
    boolean change = ready && crossing && stadiumImage != null && !m.key.equals(stadiumKey);
    if (animated && image != null && (arrival || change)) {
      RenderNode prior = old;
      old = stadium;
      old.setAlpha(1);
      stadium = prior != null ? prior : photoLayer();
      stadium.setAlpha(1);
      arriving = arrival;
      switched = SystemClock.uptimeMillis();
    } else releasePrior();
    crossing = false;
    stadiumKey = m.key;
    stadiumDark = dark;
    stadiumImage = image;
    leftColor = m.teamAt(0).color;
    rightColor = m.teamAt(1).color;
    return stadium.beginRecording();
  }

  void endStadium(Canvas output) {
    stadium.endRecording();
    drawStadium(output);
  }

  // Keep a late photograph behind all labels, including the top strip and score.
  private void drawStadium(Canvas output) {
    output.drawRenderNode(stadium);
    if (arriving) output.drawRenderNode(old);
  }

  final WatchReveal watch = new WatchReveal();

  void clearStadium() {
    crests.clear();
    watch.clear();
    panels.clear();
    stadiumImage = null;
    releasePrior();
    match.discardDisplayList();
    matchVisible = false;
    stadium.discardDisplayList();
  }

  private final RenderNode content = new RenderNode("SportDeck content");
  private final DecelerateInterpolator ease = new DecelerateInterpolator(1.65f);
  private long last;

  SceneView(Context context) {
    super(context);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    content.setPosition(0, 0, 1920, 1080);
  }

  // While the D-pad is held only the focus strip changes. Reuse the recorded panel on the GPU.
  void holdPanel() {
    if (content.hasDisplayList()) content.setUseCompositingLayer(true, null);
  }

  Canvas begin() {
    content.setUseCompositingLayer(false, null);
    return content.beginRecording();
  }

  void finish() {
    content.endRecording();
    invalidate();
  }

  void reset() {
    animate().cancel();
    setAlpha(1);
    crossing = false;
    switched = lifted = 0;
    releasePrior();
    setTranslationX(0);
    setTranslationY(0);
  }

  void enter(int dx, int dy, boolean large) {
    long now = SystemClock.uptimeMillis();
    boolean quick = now - last < 160;
    last = now;
    reset();
    if (quick) return;
    float unit = Math.min(getWidth() / 1920f, getHeight() / 1080f);
    boolean tab = large && dy == 0;
    setTranslationX(dx * unit * (tab ? 18 : 32));
    setTranslationY(dy * unit * 21);
    // Keep glyphs at a fixed size. A fractional zoom rerasterizes dense text on low-end TVs.
    animate()
        .translationX(0)
        .translationY(0)
        .setDuration(tab ? 145 : large ? 225 : 175)
        .setInterpolator(ease)
        .start();
  }

  @Override
  protected void onDraw(Canvas canvas) {
    if (!canvas.isHardwareAccelerated() || !content.hasDisplayList()) return;
    float unit = Math.min(getWidth() / 1920f, getHeight() / 1080f);
    canvas.save();
    canvas.translate((getWidth() - 1920 * unit) * .5f, (getHeight() - 1080 * unit) * .5f);
    canvas.scale(unit, unit);
    long now = SystemClock.uptimeMillis();
    crests.update(this, now);
    if (watch.update(now)) postInvalidateOnAnimation();
    if (arriving) {
      float t = (now - switched) / 190f;
      if (t >= 1) releasePrior();
      else {
        old.setAlpha(1 - MotionTimeline.smooth(t));
        postInvalidateOnAnimation();
      }
    } else if (old != null && old.hasDisplayList()) {
      float fraction = (now - switched) / 300f;
      if (fraction < 1) {
        canvas.save();
        canvas.clipRect(0, 137, 1920, 711);
        float x = -170 + 2260 * MotionTimeline.smooth(fraction);
        cut.reset();
        cut.moveTo(x + 126, 137);
        cut.lineTo(2100, 137);
        cut.lineTo(2100, 711);
        cut.lineTo(x - 126, 711);
        cut.close();
        canvas.save();
        canvas.clipPath(cut);
        old.setAlpha(1 - fraction);
        canvas.drawRenderNode(old);
        canvas.restore();
        sweep.setColor(stadiumDark ? 0x85b9e6ff : 0x88476591);
        sweep.setStrokeWidth(5);
        canvas.drawLine(x + 126, 137, x - 126, 711, sweep);
        canvas.restore();
        postInvalidateOnAnimation();
      } else releasePrior();
    }
    if (matchVisible && match.hasDisplayList()) {
      float t = Math.min(1, (now - lifted) / 150f);
      float u = (1 - t) * (1 - t);
      canvas.save();
      canvas.translate(0, 32 * u);
      canvas.scale(1 - .08f * u, 1 - .08f * u, 960, 230);
      canvas.drawRenderNode(match);
      canvas.restore();
      if (t < 1) postInvalidateOnAnimation();
    }
    canvas.drawRenderNode(content);
    canvas.restore();
  }

  private final Path cut = new Path();
  private final Paint sweep = new Paint(Paint.ANTI_ALIAS_FLAG);
  private RenderNode old;
  private final RenderNode match = new RenderNode("SportDeck selected game");
  boolean matchVisible;
  private long lifted, switched;
  private boolean crossing;

  void releasePrior() {
    arriving = false;
    if (old != null && old.hasDisplayList()) {
      old.setAlpha(0);
      old.discardDisplayList();
    }
  }

  boolean lifting() {
    return lifted > 0 && SystemClock.uptimeMillis() - lifted < 150;
  }

  Canvas beginMatch() {
    match.setPosition(0, 0, 1920, 1080);
    return match.beginRecording();
  }

  void finishMatch() {
    match.endRecording();
    matchVisible = true;
  }

  void transition(boolean home, boolean row, boolean quick) {
    reset();
    if (quick) return;
    if (row) {
      lifted = SystemClock.uptimeMillis();
      return;
    }
    // The diagonal reveal already animates the photo. Avoid a second full-screen alpha pass.
    crossing = home;
  }
}
