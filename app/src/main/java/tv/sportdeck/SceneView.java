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
  private RenderNode stadium = new RenderNode("SportDeck stadium");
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
        && stadiumDark == dark
        && stadium.hasDisplayList()
        && !m.key.equals(stadiumKey)) {
      RenderNode prior = old;
      old = stadium;
      stadium = prior != null ? prior : new RenderNode("SportDeck next stadium");
      stadium.setPosition(0, 0, 1920, 816);
      stadium.setClipToBounds(true);
      stadium.setUseCompositingLayer(true, null);
      stadium.setAlpha(1);
      switched = SystemClock.uptimeMillis();
    }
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
    setAlpha(1);
    crossing = false;
    switched = lifted = 0;
    releasePrior();
    setTranslationX(0);
    setTranslationY(0);
    setScaleX(1);
    setScaleY(1);
  }

  void enter(int dx, int dy, boolean large) {
    long now = SystemClock.uptimeMillis();
    boolean quick = now - last < 160;
    last = now;
    if (quick) {
      reset();
      return;
    }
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
    long now = SystemClock.uptimeMillis();
    if (watch.update(now)) postInvalidateOnAnimation();
    if (old != null && old.hasDisplayList()) {
      float fraction = (now - switched) / 160f;
      if (fraction < 1) {
        canvas.save();
        canvas.clipRect(0, 137, 1920, 711);
        old.setAlpha(1 - fraction);
        canvas.drawRenderNode(old);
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
    crossing = home;
    if (home) {
      setAlpha(.52f);
      animate().alpha(1).setDuration(165).setInterpolator(ease).start();
    }
  }
}
