package tv.sportdeck;

import android.app.Activity;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

/** Score overlay with the provider clock. */
final class WatchScore {
  private final StripView strip;
  private boolean adjusting;
  private Runnable observer;
  private final Activity owner;
  private final boolean en;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private boolean stopped, busy;
  private Match match;
  private final WatchSession session;
  private int generation;
  private final Runnable refresh = this::paint, collect = this::poll;
  private long fetched, until, lastRequest;
  private final Runnable hide = this::hide, frame = this::frame;
  private final boolean animate;
  private long start;
  private static final int OPEN = 436;

  private void frame() {
    long at = SystemClock.elapsedRealtime();
    if (stopped || at >= until) {
      hide();
      return;
    }
    float part = PlayerMotion.strip(at - start, animate);
    strip.setAlpha(part);
    if (!animate) return;
    strip.expose(CueInk.unit(Math.min(at - start, until - at)/(float)OPEN));
    if (at - start < OPEN || until - at <= OPEN)
      strip.postOnAnimation(frame);
    else ui.postDelayed(frame, until - at - OPEN);
  }

  WatchScore(Activity context, FrameLayout root, WatchSession session, boolean english) {
    this.session = session;
    match = session.current.match;
    animate = context.getIntent().getBooleanExtra("motion", false);
    fetched = session.current.at;
    owner = context;
    en = english;
    strip = new StripView(context);
    int h = context.getResources().getDisplayMetrics().heightPixels;
    FrameLayout.LayoutParams box =
        new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
    box.topMargin = h / 14;
    root.addView(strip, box);
    schedule();
  }

  void moved() {
    generation++;
    hide();
    match = session.current.match;
    fetched = session.current.at;
    busy = false;
    lastRequest = 0;
    schedule();
  }

  boolean shown() {
    return !stopped && SystemClock.elapsedRealtime() < until;
  }

  void adjust(int step) {
    int previous = session.delay;
    session.adjust(step, System.currentTimeMillis());
    if (previous != session.delay && animate) strip.adjust(previous);
    open(true);
  }

  void show() {
    open(false);
  }

  private void open(boolean editing) {
    adjusting = editing;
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
      strip.expose(1);
      if (animate) ui.postDelayed(frame, PlayerMotion.STRIP - OPEN);
    } else frame();
    poll();
  }

  // The strip and left column must agree without starting two scoreboard requests.
  void observe(Runnable observer) {
    this.observer = observer;
    if (observer == null) schedule();
    else poll();
  }

  private void schedule() {
    ui.removeCallbacks(collect);
    if (!stopped
        && (observer != null || session.delay > 0)
        && (match.live() || match.state == Match.State.PAUSED)
        && !session.viewer.protectedScore(match)) ui.postDelayed(collect, 11000);
  }

  private void poll() {
    if (stopped) return;
    schedule();
    long now = SystemClock.elapsedRealtime();
    if (session.viewer.protectedScore(match)
        || busy
        || lastRequest > 0 && now - lastRequest < 10000
        || System.currentTimeMillis() - fetched < 10000) return;
    lastRequest = now;
    busy = true;
    int token = generation;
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
                if (token != generation || stopped) return;
                busy = false;
                if (result != null && at >= fetched && session.current.accepts(result)) {
                  session.current = new PlayerMotion.Score(result, at);
                  session.history.remember(result, at);
                  match = result;
                  fetched = at;
                  if (observer != null) observer.run();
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
    ui.removeCallbacks(refresh);
    strip.show(new ScoreStrip(session, en, System.currentTimeMillis(), adjusting));
    if (session.delay > 0 && !session.viewer.protectedScore(match)) ui.postDelayed(refresh, 500);
  }

  void hide() {
    until = 0;
    ui.removeCallbacks(refresh);
    ui.removeCallbacks(hide);
    ui.removeCallbacks(frame);
    strip.removeCallbacks(frame);
    strip.hide();
  }

  void stop() {
    stopped = true;
    observer = null;
    ui.removeCallbacks(collect);
    ui.removeCallbacks(hide);
    worker.shutdownNow();
    hide();
    strip.release();
  }
}
