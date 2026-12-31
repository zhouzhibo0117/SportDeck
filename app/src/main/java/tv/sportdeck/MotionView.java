package tv.sportdeck;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

/** Timed strokes reuse the measured layout. */
final class MotionView extends View {
  private final MainActivity owner;
  private final AndroidSurface surface;
  private final Deck deck;
  private final View content;
  final View strip;
  private boolean sliding;

  // Android redraws the bounds of an invalidated View. Keep a held top-bar cursor in
  // its own narrow view instead of invalidating the 1080p score and caption overlay.
  private final class TabStrip extends View {
    TabStrip() {
      super(owner);
      setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onMeasure(int width, int height) {
      int w = MeasureSpec.getSize(width), h = MeasureSpec.getSize(height);
      float unit = Math.min(w / 1920f, h / 1080f);
      setMeasuredDimension(w, (int) Math.ceil((h - 1080 * unit) / 2 + 148 * unit));
    }

    @Override
    protected void onDraw(Canvas canvas) {
      if (!sliding || !owner.inForeground()) return;
      long at = SystemClock.uptimeMillis();
      trace(at);
      int h = MotionView.this.getHeight();
      float unit = Math.min(getWidth() / 1920f, h / 1080f);
      canvas.save();
      canvas.translate((getWidth() - 1920 * unit) / 2, (h - 1080 * unit) / 2);
      canvas.scale(unit, unit);
      surface.attach(canvas);
      try {
        surface.cursor.outline(surface, at, deck.glass(), false);
      } finally {
        surface.attach(null);
        canvas.restore();
      }
    }
  }

  void moveTab() {
    if (!sliding) invalidate();
    sliding = true;
    strip.invalidate();
  }

  void refreshBoard() {
    if (sliding) strip.invalidate();
    sliding = false;
    invalidate();
  }

  private final FooterNote.Timeline notice = new FooterNote.Timeline();
  private final Runnable fadeNote = this::invalidate;

  void setNote(FooterNote next) {
    if (!notice.bind(next, SystemClock.uptimeMillis())) return;
    removeCallbacks(fadeNote);
    if (next != null) postDelayed(fadeNote, FooterNote.HOLD_MS);
  }

  private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
  private DeckPainter overlay;
  private int seconds = -1;
  private boolean paused;
  long inputAt;
  private int prior = -1;
  private long sampleAt;

  void trace(long now) {
    if (android.os.Build.VERSION.SDK_INT >= 29
        && inputAt > 0
        && inputAt <= now
        && now - inputAt < 1000)
      android.os.Trace.setCounter("SportDeck.inputToDrawMs", now - inputAt);
    inputAt = 0;
  }

  private String timeLabel;

  MotionView(MainActivity owner, AndroidSurface surface, Deck deck, View content) {
    super(owner);
    this.owner = owner;
    this.surface = surface;
    this.deck = deck;
    this.content = content;
    strip = new TabStrip();
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  @Override
  protected void onDraw(Canvas canvas) {
    if (!owner.inForeground()) return;
    ScoreMotion scores = surface.scores;
    long uptime = SystemClock.uptimeMillis();
    long remaining = scores.remaining(uptime);
    boolean director = !deck.menu.active() && deck.auto() && deck.hero() != null;
    FocusMotion cursor = surface.cursor;
    trace(uptime);
    boolean moving = cursor.sample(uptime);
    boolean demo = OptionsPainter.sampling(deck);
    int key = demo ? deck.row * 10 + deck.col : -1;
    if (key != prior) {
      prior = key;
      sampleAt = uptime;
    }
    float part =
        demo && !deck.reduceMotion && deck.row == 2 && deck.col == 0
            ? Math.min(1f, (uptime - sampleAt) / 220f)
            : 1;
    boolean word = surface.mark.expanded();
    boolean preview = surface.previewAt >= 0;
    float sample =
        preview ? Math.min(1f, (float) (uptime - surface.previewAt) / DirectorSample.DURATION) : 1f;
    LivePulse pulses = surface.pulses;
    boolean live = deck.animated() && pulses.count() > 0;
    int noteOpacity = notice.opacity(uptime, deck.animated());
    if (!preview
        && !demo
        && !word
        && !scores.visible()
        && !director
        && !cursor.visible
        && !live
        && noteOpacity == 0) return;
    float scale = Math.min(getWidth() / 1920f, getHeight() / 1080f);
    canvas.save();
    canvas.translate((getWidth() - 1920 * scale) / 2, (getHeight() - 1080 * scale) / 2);
    canvas.scale(scale, scale);
    long now = System.currentTimeMillis();
    boolean glow = false;
    if (cursor.visible || live || demo || word || scores.visible() || preview || noteOpacity > 0) {
      surface.attach(canvas);
      try {
        if (word) moving |= surface.mark.overlay(surface, canvas, uptime);
        if (demo) new OptionsPainter(surface, deck, now).preview(part);
        if (preview)
          DirectorSample.draw(
              surface, surface.previewX, surface.previewY, surface.sampleDark, sample);
        if (live || scores.visible()) {
          canvas.save();
          if (content != null && deck.page != Deck.Page.DETAIL) {
            canvas.translate(content.getTranslationX() / scale, content.getTranslationY() / scale);
            canvas.scale(content.getScaleX(), content.getScaleY(), 960, 540);
          }
          if (live) pulses.draw(surface, uptime);
          scores.draw(surface, uptime, deck.animated());
          canvas.restore();
        }
        if (noteOpacity > 0) notice.draw(surface, noteOpacity);
        // Keep the outline and key response while a score update owns the emphasis.
        if (sliding) cursor.icons(surface, uptime, false);
        else glow = cursor.draw(surface, uptime, deck.glass() && remaining == 0, deck.animated());
      } finally {
        surface.attach(null);
      }
    }
    if (director && deck.toastUntil <= now) {
      surface.attach(canvas);
      try {
        int left = deck.motion.holding(deck, now) ? -1 : DeckPainter.remaining(deck, now);
        if (left != seconds
            || paused != deck.paused
            || overlay == null
            || overlay.dark != deck.dark()
            || overlay.en != deck.english) {
          overlay = new DeckPainter(surface, deck, now, true);
          seconds = left;
          paused = deck.paused;
          timeLabel = overlay.timerLabel(left);
        }
        overlay.countdown(timeLabel);
      } finally {
        surface.attach(null);
      }
      stroke.setColor(deck.dark() ? 0xfff7f9fc : 0xff1a548e);
      boolean hold = seconds == -1;
      float edge = 90 + (float) (1740 * (hold ? deck.motion.heldProgress : deck.progress(now)));
      canvas.drawRoundRect(90, 996, edge, 1004, 4, 4, stroke);
      if (hold) {
        float p = deck.animated() ? deck.motion.brake(now) : 1;
        for (int side = -1; side <= 1; side += 2) {
          float x = edge + side * 9 * p;
          canvas.drawRoundRect(x - 4, 996 - 12 * p, x + 4, 1004 + 12 * p, 4, 4, stroke);
        }
      }
    }
    canvas.restore();
    if (owner.changingTab()) return;
    boolean animate = deck.animated();
    long wait = remaining > 0 ? scores.nextFrame(uptime, animate) : Long.MAX_VALUE;
    if (part < 1
        || wait == 0
        || animate
            && (moving || sample < 1 || notice.fading(uptime, true) || cursor.settling(uptime))) {
      postInvalidateOnAnimation();
      return;
    }
    if (director
        && !deck.paused
        && !deck.navigation
        && deck.action == 0
        && deck.toastUntil <= now
        && (seconds != -1 || animate && deck.motion.brake(now) < 1))
      wait = Math.min(wait, animate ? 35 : 500);
    if (glow || live) wait = Math.min(wait, 52);
    if (wait != Long.MAX_VALUE) postInvalidateDelayed(wait);
  }
}
