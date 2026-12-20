package tv.sportdeck;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

/** Score overlay with the provider clock. */
final class WatchScore {
  private final TextView strip;
  private final Activity owner;
  private final boolean en;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private boolean stopped, busy;
  private Match match;
  private long fetched, until, lastRequest;
  private final Runnable hide = () -> hide();

  WatchScore(Activity context, FrameLayout root, Match initial, long timestamp, boolean english) {
    match = initial;
    fetched = timestamp;
    owner = context;
    en = english;
    strip = new TextView(context);
    int h = context.getResources().getDisplayMetrics().heightPixels;
    int w = context.getResources().getDisplayMetrics().widthPixels;
    strip.setTextColor(Color.WHITE);
    strip.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, h * .026f);
    strip.setGravity(Gravity.CENTER);
    strip.setMaxLines(2);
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
    until = now + 3000;
    ui.removeCallbacks(hide);
    ui.postDelayed(hide, 3000);
    paint();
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
    strip.setText(
        match.teamAt(0).abbr
            + "   "
            + match.displayScore()
            + "   "
            + match.teamAt(1).abbr
            + "      "
            + match.status(en)
            + "\n"
            + (en ? "Data  " : "数据  ")
            + (fetched > 0 ? Dates.format(fetched, "HH:mm:ss") : "—")
            + (en ? "    ·    May be ahead of video" : "    ·    比分可能领先画面"));
    strip.setVisibility(View.VISIBLE);
  }

  void hide() {
    until = 0;
    strip.setVisibility(View.GONE);
  }

  void stop() {
    stopped = true;
    ui.removeCallbacks(hide);
    worker.shutdownNow();
    hide();
  }
}
