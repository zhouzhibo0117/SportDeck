package tv.sportdeck;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.text.style.MetricAffectingSpan;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

/** Score overlay with the provider clock. */
final class WatchScore {
  private final TextView strip;
  private final MetricAffectingSpan scoreFace;
  private final Activity owner;
  private final boolean en;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private boolean stopped, busy;
  private Match match;
  private long fetched, until, lastRequest;
  private final Runnable hide = this::hide, frame = this::frame;
  private final boolean animate;
  private long start;

  private void frame() {
    long at = SystemClock.elapsedRealtime();
    if (stopped || at >= until) {
      hide();
      return;
    }
    float part = PlayerMotion.strip(at - start, animate);
    strip.setAlpha(part);
    strip.setScaleX(.90f + .10f * part);
    strip.setTranslationY(-strip.getHeight() * .22f * (1 - part));
    if (!animate) return;
    if (at - start < PlayerMotion.EDGE || until - at <= PlayerMotion.EDGE)
      strip.postOnAnimation(frame);
    else ui.postDelayed(frame, until - at - PlayerMotion.EDGE);
  }

  WatchScore(Activity context, FrameLayout root, Match initial, long timestamp, boolean english) {
    match = initial;
    animate = context.getIntent().getBooleanExtra("motion", false);
    fetched = timestamp;
    owner = context;
    en = english;
    strip = new TextView(context);
    BoardFonts fonts = BoardFonts.get(context.getAssets());
    fonts.apply(strip, TypeStyle.BODY);
    scoreFace = fonts.span(TypeStyle.STAT);
    int h = context.getResources().getDisplayMetrics().heightPixels;
    int w = context.getResources().getDisplayMetrics().widthPixels;
    strip.setTextColor(Color.WHITE);
    strip.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, h * .026f);
    strip.setGravity(Gravity.CENTER);
    strip.setMaxLines(3);
    strip.setEllipsize(TextUtils.TruncateAt.END);
    strip.setPadding(h / 24, h / 60, h / 24, h / 60);
    strip.setMaxWidth((int) (w * .82f));
    GradientDrawable background = new GradientDrawable();
    background.setColor(0xe6172436);
    background.setCornerRadius(h / 44);
    strip.setBackground(background);
    FrameLayout.LayoutParams box =
        new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
    box.topMargin = h / 14;
    strip.setVisibility(View.GONE);
    root.addView(strip, box);
  }

  void show() {
    if (match == null || stopped) return;
    long now = SystemClock.elapsedRealtime();
    boolean repeat = until > now;
    start = now;
    until = now + PlayerMotion.STRIP;
    ui.removeCallbacks(frame);
    strip.removeCallbacks(frame);
    ui.removeCallbacks(hide);
    ui.postDelayed(hide, PlayerMotion.STRIP);
    paint();
    if (repeat) {
      strip.setAlpha(1);
      strip.setScaleX(1);
      strip.setTranslationY(0);
      if (animate) ui.postDelayed(frame, PlayerMotion.STRIP - PlayerMotion.EDGE);
    } else frame();
    if (busy
        || lastRequest > 0 && now - lastRequest < 10000
        || System.currentTimeMillis() - fetched < 10000) return;
    lastRequest = now;
    busy = true;
    Match target = match;
    worker.execute(
        () -> {
          Match update = null;
          try (InputStream file = owner.getAssets().open("names.tsv")) {
            EspnFeed source = new EspnFeed(new Catalog(file), null);
            for (Match m : source.board(target.league, Dates.eventDate(target.start, 0)))
              if (matches(target, m)) {
                update = m;
                break;
              }
          } catch (IOException | RuntimeException unavailable) {
            /* Retain the timestamped board snapshot. */
          }
          Match result = update;
          long at = System.currentTimeMillis();
          ui.post(
              () -> {
                busy = false;
                if (!stopped && result != null) {
                  match = result;
                  fetched = at;
                  paint();
                }
              });
        });
  }

  static boolean matches(Match a, Match b) {
    return a.key.equals(b.key) && a.home.id.equals(b.home.id) && a.away.id.equals(b.away.id);
  }

  void paint() {
    if (stopped || SystemClock.elapsedRealtime() >= until) return;
    String prefix = match.teamAt(0).abbr + "   ";
    String score = match.displayScore();
    SpannableString text =
        new SpannableString(
            prefix
                + score
                + "   "
                + match.teamAt(1).abbr
                + "      "
                + match.status(en)
                + "\n"
                + (en ? "Data  " : "数据  ")
                + (fetched > 0 ? Dates.format(fetched, "HH:mm:ss") : "—")
                + (en ? "    ·    May be ahead of video" : "    ·    比分可能领先画面"));
    text.setSpan(
        scoreFace,
        prefix.length(),
        prefix.length() + score.length(),
        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    strip.setText(text);
    strip.setVisibility(View.VISIBLE);
  }

  void hide() {
    until = 0;
    ui.removeCallbacks(hide);
    ui.removeCallbacks(frame);
    strip.removeCallbacks(frame);
    strip.setVisibility(View.GONE);
  }

  void stop() {
    stopped = true;
    ui.removeCallbacks(hide);
    worker.shutdownNow();
    hide();
  }
}
