package tv.sportdeck;

import android.app.Activity;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

final class SideScores {
  private final SurfaceView video;
  private final Activity owner;
  private final LinearLayout panel;
  private final TextView[] cards = new TextView[2];
  private final List<PlayerMotion.Score> games;
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private final Handler main = new Handler(Looper.getMainLooper());
  private final boolean en, animate;
  private final int w;
  private final Runnable tick = this::draw, refresh = this::update;
  private Future<?> task;
  private float position, from;
  private long start, lastRequest;
  private int generation;
  boolean open;

  SideScores(
      Activity owner,
      FrameLayout screen,
      SurfaceView video,
      boolean en,
      boolean dark,
      boolean animate) {
    this.video = video;
    this.owner = owner;
    this.en = en;
    this.animate = animate;
    games = PlaybackWindow.companions();
    w = owner.getResources().getDisplayMetrics().widthPixels;
    int h = owner.getResources().getDisplayMetrics().heightPixels;
    panel = new LinearLayout(owner);
    panel.setOrientation(LinearLayout.VERTICAL);
    panel.setGravity(Gravity.CENTER);
    for (int i = 0; i < 2; i++) {
      TextView card = cards[i] = new TextView(owner);
      BoardFonts.get(owner.getAssets()).apply(card, TypeStyle.LABEL);
      card.setTextSize(TypedValue.COMPLEX_UNIT_PX, h * .027f);
      card.setTextColor(dark ? Color.WHITE : 0xff14233a);
      card.setGravity(Gravity.CENTER);
      card.setEllipsize(TextUtils.TruncateAt.END);
      card.setMaxLines(7);
      card.setLineSpacing(0, 1.27f);
      card.setPadding(w / 128, 0, w / 128, 0);
      GradientDrawable bg = new GradientDrawable();
      bg.setColor(dark ? 0xff162437 : 0xffeaf1fa);
      bg.setCornerRadius(h * .027f);
      card.setBackground(bg);
      LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(-1, (int) (h * .32f));
      box.setMargins(0, h / 95, 0, h / 95);
      panel.addView(card, box);
    }
    FrameLayout.LayoutParams zone =
        new FrameLayout.LayoutParams((int) (w * .26f), -1, Gravity.RIGHT);
    zone.rightMargin = w / 40;
    panel.setVisibility(View.GONE);
    screen.addView(panel, zone);
  }

  void toggle() {
    generation++;
    open = !open;
    if (open) {
      panel.setVisibility(View.VISIBLE);
      bind();
      update();
    } else cancel();
    from = position;
    start = SystemClock.uptimeMillis();
    video.removeCallbacks(tick);
    draw();
  }

  private void draw() {
    // Older surface compositors cannot guarantee synchronized transforms.
    float p =
        animate && Build.VERSION.SDK_INT >= 29
            ? PlayerMotion.fraction(SystemClock.uptimeMillis(), start, PlayerMotion.PANEL)
            : 1;
    position = MotionTimeline.mix(from, open ? 1 : 0, p);
    if (Build.VERSION.SDK_INT >= 29) {
      float scale = PlayerMotion.scale(position);
      video.setScaleX(scale);
      video.setScaleY(scale);
      video.setTranslationX(-w * (1 - scale) / 2);
    }
    panel.setAlpha(position);
    panel.setTranslationX(w * .10f * (1 - position));
    if (p < 1) video.postOnAnimation(tick);
    else if (!open) panel.setVisibility(View.GONE);
  }

  private void bind() {
    for (int i = 0; i < cards.length; i++) {
      if (i >= games.size()) {
        cards[i].setText(en ? "No other game" : "暂无其他场次");
        continue;
      }
      PlayerMotion.Score item = games.get(i);
      Match m = item.match;
      String score = m.scored() ? m.displayScore() : Dates.format(m.start, "HH:mm");
      cards[i].setText(
          m.league.label(en)
              + "    "
              + m.status(en)
              + "\n\n"
              + m.teamAt(0).abbr
              + "   "
              + score
              + "   "
              + m.teamAt(1).abbr
              + "\n\n"
              + (en ? "Data  " : "数据  ")
              + (item.at > 0 ? Dates.format(item.at, "HH:mm:ss") : "—"));
    }
  }

  private void update() {
    if (!open || games.isEmpty()) return;
    long now = SystemClock.elapsedRealtime();
    if (lastRequest > 0 && now - lastRequest < 20000) {
      main.postDelayed(refresh, 20000 - (now - lastRequest));
      return;
    }
    lastRequest = now;
    int token = generation;
    List<PlayerMotion.Score> visible = new ArrayList<>(games);
    task =
        worker.submit(
            () -> {
              Map<String, List<Match>> boards = new HashMap<>();
              try (InputStream file = owner.getAssets().open("names.tsv")) {
                EspnFeed feed = new EspnFeed(new Catalog(file), null);
                for (int i = 0;
                    i < visible.size() && !Thread.currentThread().isInterrupted();
                    i++) {
                  PlayerMotion.Score item = visible.get(i);
                  if (item.match.state == Match.State.FINAL) continue;
                  String day = Dates.eventDate(item.match.start, 0),
                      key = item.match.league.key + "/" + day;
                  try {
                    if (!boards.containsKey(key))
                      boards.put(key, feed.board(item.match.league, day));
                    for (Match m : boards.get(key))
                      if (item.accepts(m)) {
                        visible.set(i, new PlayerMotion.Score(m, System.currentTimeMillis()));
                        break;
                      }
                  } catch (IOException | RuntimeException ignored) {
                  }
                }
              } catch (IOException | RuntimeException ignored) {
              }
              main.post(
                  () -> {
                    if (!open || token != generation) return;
                    games.clear();
                    games.addAll(visible);
                    bind();
                    main.postDelayed(refresh, 20000);
                  });
            });
  }

  private void cancel() {
    main.removeCallbacks(refresh);
    if (task != null) task.cancel(true);
  }

  void stop() {
    generation++;
    open = false;
    video.removeCallbacks(tick);
    cancel();
    worker.shutdownNow();
  }
}
