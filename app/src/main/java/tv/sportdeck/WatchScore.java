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
  private final WatchSession session;
  private int generation;
  private final Runnable refresh = this::paint, collect = this::poll;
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

  WatchScore(Activity context, FrameLayout root, WatchSession session, boolean english) {
    this.session = session;
    match = session.current.match;
    animate = context.getIntent().getBooleanExtra("motion", false);
    fetched = session.current.at;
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
    session.adjust(step, System.currentTimeMillis());
    show();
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
    poll();
  }

  // Only an active delayed feed needs observations between deliberate presses of Down.
  private void schedule() {
    ui.removeCallbacks(collect);
    if (!stopped && session.delay > 0 && match.live() && !session.viewer.protectedScore(match))
      ui.postDelayed(collect, 11000);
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
    PlayerMotion.Score sample = session.display(session.current, System.currentTimeMillis());
    boolean hidden = session.viewer.protectedScore(match);
    Match visible = sample == null ? null : sample.match;
    String prefix = match.teamAt(0).abbr + "   ";
    String score =
        hidden
            ? (en ? "Score hidden" : "防剧透")
            : visible == null ? (en ? "Waiting for delay" : "等待延迟比分") : visible.displayScore();
    String detail =
        visible == null
            ? ""
            : "    "
                + visible.status(en)
                + "    "
                + (en ? "Data  " : "数据  ")
                + (sample.at > 0 ? Dates.format(sample.at, "HH:mm:ss") : "—");
    String calibration =
        hidden
            ? ""
            : "\n"
                + (en ? "Delay  " : "比分延迟  ")
                + session.delay
                + " s    ← −1 s    → +1 s"
                + (en ? "    ·    Check sync" : "    ·    请核对画面");
    SpannableString text =
        new SpannableString(prefix + score + "   " + match.teamAt(1).abbr + detail + calibration);
    if (visible != null && visible.scored())
      text.setSpan(
          scoreFace,
          prefix.length(),
          prefix.length() + score.length(),
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    if (session.delay > 0 && !hidden) ui.postDelayed(refresh, 500);
    strip.setText(text);
    strip.setVisibility(View.VISIBLE);
  }

  void hide() {
    until = 0;
    ui.removeCallbacks(refresh);
    ui.removeCallbacks(hide);
    ui.removeCallbacks(frame);
    strip.removeCallbacks(frame);
    strip.setVisibility(View.GONE);
  }

  void stop() {
    stopped = true;
    ui.removeCallbacks(collect);
    ui.removeCallbacks(hide);
    worker.shutdownNow();
    hide();
  }
}
