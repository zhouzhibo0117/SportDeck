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
  private final RenderNode stadium = new RenderNode("SportDeck stadium");
  private String stadiumKey = "";
  private Bitmap stadiumImage;
  private boolean stadiumDark;
  private int leftColor, rightColor;

  Canvas beginStadium(Canvas output, Match m, boolean dark, Bitmap image) {
    if (stadium.hasDisplayList()
        && m.key.equals(stadiumKey)
        && image == stadiumImage
        && dark == stadiumDark
        && leftColor == m.home.color
        && rightColor == m.away.color) {
      output.drawRenderNode(stadium);
      return null;
    }
    stadiumKey = m.key;
    stadiumDark = dark;
    stadiumImage = image;
    leftColor = m.home.color;
    rightColor = m.away.color;
    return stadium.beginRecording();
  }

  void endStadium(Canvas output) {
    stadium.endRecording();
    output.drawRenderNode(stadium);
  }

  void clearStadium() {
    stadiumImage = null;
    stadium.discardDisplayList();
  }

  private final RenderNode content = new RenderNode("SportDeck content");
  private final DecelerateInterpolator ease = new DecelerateInterpolator(1.65f);
  private long last;

  SceneView(Context context) {
    super(context);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    stadium.setPosition(0, 0, 1920, 816);
    stadium.setClipToBounds(true);
    stadium.setUseCompositingLayer(true, null);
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
    setTranslationX(0);
    setTranslationY(0);
    setScaleX(1);
    setScaleY(1);
  }

  void enter(int dx, int dy, boolean large) {
    long now = SystemClock.uptimeMillis();
    boolean quick = now - last < 145;
    last = now;
    reset();
    float unit = Math.min(getWidth() / 1920f, getHeight() / 1080f);
    setTranslationX(dx * unit * (quick ? 12 : 32));
    setTranslationY(dy * unit * (quick ? 8 : 21));
    float scale = quick ? 1 : large ? .975f : .989f;
    setScaleX(scale);
    setScaleY(scale);
    animate()
        .translationX(0)
        .translationY(0)
        .scaleX(1)
        .scaleY(1)
        .setDuration(quick ? 90 : large ? 225 : 175)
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
    canvas.drawRenderNode(content);
    canvas.restore();
  }
}
