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
  // One reusable static stadium layer, clipped above the rail. A changed image, tint or
  // theme invalidates this recording. Moving the cursor does not repaint the gradients.
  final PanelNodes panels = new PanelNodes();
  // The photograph is already softened under a tint. Keep all text, crests and controls native.
  private static final float PHOTO_SCALE = .75f;

  private static RenderNode photoLayer() {
    RenderNode node = new RenderNode("SportDeck stadium");
    node.setPosition(0, 0, (int) (1920 * PHOTO_SCALE), (int) (816 * PHOTO_SCALE));
    node.setPivotX(0);
    node.setPivotY(0);
    node.setScaleX(1 / PHOTO_SCALE);
    node.setScaleY(1 / PHOTO_SCALE);
    node.setClipToBounds(true);
    node.setUseCompositingLayer(true, null);
    return node;
  }

  private RenderNode stadium = photoLayer();
  private String stadiumKey = "";
  private Bitmap stadiumImage;
  private boolean stadiumDark;
  private int leftColor, rightColor;

  Canvas beginStadium(Canvas output, Match m, boolean dark, Bitmap image, boolean animated) {
    if (stadium.hasDisplayList()
        && m.key.equals(stadiumKey)
        && image == stadiumImage
        && dark == stadiumDark
        && leftColor == m.teamAt(0).color
        && rightColor == m.teamAt(1).color) {
      output.drawRenderNode(stadium);
      return null;
    }
    if (animated
        && crossing
        && image != null
        && stadiumImage != null
        && stadiumDark == dark
        && stadium.hasDisplayList()
        && !m.key.equals(stadiumKey)) {
      RenderNode prior = old;
      old = stadium;
      stadium = prior != null ? prior : photoLayer();
      stadium.setAlpha(1);
      switched = SystemClock.uptimeMillis();
    } else if (animated && crossing && !m.key.equals(stadiumKey)) {
      // A missing photo still gets a short entry without blending two full screens.
      setTranslationX(getWidth() / 120f);
      animate().translationX(0).setDuration(165).setInterpolator(ease).start();
    }
    crossing = false;
    stadiumKey = m.key;
    stadiumDark = dark;
    stadiumImage = image;
    leftColor = m.teamAt(0).color;
    rightColor = m.teamAt(1).color;
    Canvas recording = stadium.beginRecording();
    recording.scale(PHOTO_SCALE, PHOTO_SCALE);
    return recording;
  }

  void endStadium(Canvas output) {
    stadium.endRecording();
    output.drawRenderNode(stadium);
  }

  final WatchReveal watch = new WatchReveal();

  void clearStadium() {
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

  Canvas begin() {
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
    setTranslationX(dx * unit * 32);
    setTranslationY(dy * unit * 21);
    // Keep glyphs at a fixed size. A fractional zoom rerasterizes dense text on low-end TVs.
    animate()
        .translationX(0)
        .translationY(0)
        .setDuration(large ? 225 : 175)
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
    if (watch.update(now)) postInvalidateOnAnimation();
    if (old != null && old.hasDisplayList()) {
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
    if (old != null) old.discardDisplayList();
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
