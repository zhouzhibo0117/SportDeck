package tv.sportdeck;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

/** Keep time-driven strokes independent from image loading, layout and text measurement. */
final class MotionView extends View {
  private final MainActivity owner;
  private final AndroidSurface surface;
  private final Deck deck;
  private final View content;

  private final FooterNote.Timeline notice = new FooterNote.Timeline();
  private final Runnable fadeNote = this::invalidate;

  void setNote(FooterNote next) {
    if (!notice.bind(next, SystemClock.uptimeMillis())) return;
    removeCallbacks(fadeNote);
    if (next != null) postDelayed(fadeNote, FooterNote.HOLD_MS);
  }

  private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
  long scoreAt;

  MotionView(MainActivity owner, AndroidSurface surface, Deck deck, View content) {
    super(owner);
    this.owner = owner;
    this.surface = surface;
    this.deck = deck;
    this.content = content;
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  @Override
  protected void onDraw(Canvas canvas) {
    if (!owner.inForeground()) return;
    long age = SystemClock.uptimeMillis() - scoreAt;
    boolean highlight = scoreAt > 0 && age < 1150;
    boolean director = deck.auto() && deck.hero() != null;
    FocusMotion cursor = surface.cursor;
    long uptime = SystemClock.uptimeMillis();
    boolean moving = cursor.sample(uptime);
    LivePulse pulses = surface.pulses;
    boolean live = deck.animated() && pulses.count() > 0;
    int noteOpacity = notice.opacity(uptime, deck.animated());
    if (!highlight && !director && !cursor.visible && !live && noteOpacity == 0) return;
    float scale = Math.min(getWidth() / 1920f, getHeight() / 1080f);
    canvas.save();
    canvas.translate((getWidth() - 1920 * scale) / 2, (getHeight() - 1080 * scale) / 2);
    canvas.scale(scale, scale);
    long now = System.currentTimeMillis();
    boolean glow = false;
    if (cursor.visible || live || noteOpacity > 0) {
      surface.attach(canvas);
      try {
        if (live) {
          canvas.save();
          if (content != null && deck.page != Deck.Page.DETAIL) {
            canvas.translate(content.getTranslationX() / scale, content.getTranslationY() / scale);
            canvas.scale(content.getScaleX(), content.getScaleY(), 960, 540);
          }
          pulses.draw(surface, uptime);
          canvas.restore();
        }
        if (noteOpacity > 0) notice.draw(surface, noteOpacity);
        glow = cursor.draw(surface, uptime, deck.glass(), deck.animated());
      } finally {
        surface.attach(null);
      }
    }
    if (director && deck.toastUntil <= now) {
      stroke.setColor(deck.dark() ? 0xfff7f9fc : 0xff1a548e);
      canvas.drawRoundRect(90, 996, 90 + (float) (1740 * deck.progress(now)), 1004, 4, 4, stroke);
    }
    if (highlight) {
      stroke.setColor(0xfffe345d);
      if (deck.animated()) stroke.setAlpha((int) (255 * (1 - age / 1150f)));
      float width = deck.animated() ? 135 + 115 * Math.min(1, age / 450f) : 135;
      float y =
          deck.page == Deck.Page.DETAIL
              ? 310
              : deck.page == Deck.Page.HOME && deck.mode != 1 ? 446 : 1018;
      canvas.drawRoundRect(960 - width, y, 960 + width, y + 6, 3, 3, stroke);
    }
    canvas.restore();
    if (moving
        || notice.fading(uptime, deck.animated())
        || deck.animated() && cursor.settling(uptime)
        || highlight
        || director && !deck.paused && !deck.navigation) {
      if (!deck.animated()) postInvalidateDelayed(highlight ? 1150 - age : 1000);
      else postInvalidateOnAnimation();
    } else if (glow || live) postInvalidateDelayed(42);
  }
}
