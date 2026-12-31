package tv.sportdeck;

import android.app.Activity;
import android.graphics.Canvas;
import android.os.*;
import android.view.*;
import android.widget.FrameLayout;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** The companion column is a single measured overlay, independent of video decoding. */
final class SideScores extends View {
  private final Activity owner;
  private final List<PlayerMotion.Score> games;
  private final WatchSession session;
  private final CompanionPanel panel;
  private Pictures pictures;
  private AndroidSurface surface;
  private final Runnable advance = this::bind;
  private int cursor;
  private boolean unavailable;
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private final Handler main = new Handler(Looper.getMainLooper());
  private final boolean animated;
  private final Runnable refresh = this::update;
  private Future<?> task;
  private long lastRequest;
  private int generation;
  boolean open;

  SideScores(
      Activity owner,
      FrameLayout screen,
      boolean en,
      boolean dark,
      boolean animated,
      WatchSession session) {
    super(owner);
    this.owner = owner;
    this.animated = animated;
    this.session = session;
    this.panel = new CompanionPanel(session, en, dark);
    games = session.others;
    setVisibility(GONE);
    screen.addView(
        this, new FrameLayout.LayoutParams(-2, -2, Gravity.RIGHT | Gravity.CENTER_VERTICAL));
  }

  void fit(PlayerLayout layout) {
    FrameLayout.LayoutParams box = (FrameLayout.LayoutParams) getLayoutParams();
    box.width = layout.panelWidth;
    box.height = layout.panelHeight;
    box.rightMargin = layout.inset;
  }

  void toggle() {
    generation++;
    open = !open;
    animate().cancel();
    if (open) {
      cursor = 0;
      unavailable = false;
      if (pictures == null) {
        pictures = new Pictures(owner, this::invalidate);
        surface = new AndroidSurface(pictures, BoardFonts.get(owner.getAssets()));
      }
      pictures.resume();
      setVisibility(VISIBLE);
      setAlpha(animated ? 0 : 1);
      if (animated) animate().alpha(1).setDuration(PlayerMotion.PANEL).start();
      bind();
      update();
    } else {
      setVisibility(GONE);
      pictures.stop();
      cancel();
    }
  }

  @Override
  protected void onDraw(Canvas canvas) {
    if (!open) return;
    canvas.save();
    float scale =
        Math.min(
            getWidth() / (float) PlayerLayout.PANEL_W, getHeight() / (float) PlayerLayout.PANEL_H);
    canvas.scale(scale, scale);
    surface.attach(canvas);
    pictures.begin();
    try {
      panel.draw(surface);
    } finally {
      pictures.end();
      surface.attach(null);
      canvas.restore();
    }
  }

  void move(int by) {
    cursor = Deck.clamp(cursor + by, games.size());
    unavailable = false;
    bind();
  }

  PlayerMotion.Score selected() {
    return cursor >= games.size() ? null : games.get(cursor);
  }

  void result(boolean failed) {
    unavailable = failed;
    bind();
  }

  void switched() {
    if (open) toggle();
    lastRequest = 0;
  }

  private void bind() {
    main.removeCallbacks(advance);
    if (!open) return;
    if (session.delay > 0) main.postDelayed(advance, 1000);
    setContentDescription(panel.bind(cursor, unavailable, System.currentTimeMillis()));
    invalidate();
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
                    for (PlayerMotion.Score s : visible) session.history.remember(s.match, s.at);
                    bind();
                    main.postDelayed(refresh, 20000);
                  });
            });
  }

  private void cancel() {
    main.removeCallbacks(refresh);
    main.removeCallbacks(advance);
    if (task != null) task.cancel(true);
  }

  void stop() {
    generation++;
    open = false;
    animate().cancel();
    if (pictures != null) pictures.destroy();
    cancel();
    worker.shutdownNow();
  }
}
