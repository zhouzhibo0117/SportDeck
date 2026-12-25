package tv.sportdeck;

import static tv.sportdeck.Deck.Key;

import android.app.Activity;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.FrameLayout;
import java.io.*;
import java.util.*;

/** Native launcher for Android television sets. Score updates stop when playback takes focus. */
public final class MainActivity extends Activity {
  private final Handler main = new Handler(Looper.getMainLooper());
  private final Deck deck = new Deck(new Boards());
  private LiveEngine live;
  private WatchDiscovery video;
  private Pictures pictures;
  private BoardView stage;
  private AtlasView atlas;
  private ViewerPreferences settings;
  private AppUpdates updates;
  private boolean foreground;
  private long lastPoll;
  private MotionView motion;
  private SceneView content;
  private int horizontal, vertical;
  private final Runnable publish =
      () -> {
        if (foreground) stage.update();
      };

  boolean inForeground() {
    return foreground;
  }

  private void dataChanged() {
    if (deck.page == Deck.Page.SETTINGS
        && !deck.about.showingStatus()
        && deck.studio.screen == null
        && stage.isLaidOut()) return;
    // Coalesce startup responses only. Input and score changes draw immediately.
    if (deck.page == Deck.Page.HOME
        && !deck.interacted
        && deck.boards.pending()
        && stage.isLaidOut()
        && deck.hero() != null
        && !deck.hero().live()) {
      if (!queued) {
        queued = true;
        main.postDelayed(publish, 75);
      }
    } else stage.update();
  }

  private boolean queued;
  private long nextPaint;
  private final Runnable tick =
      new Runnable() {
        @Override
        public void run() {
          if (!foreground) return;
          long now = System.currentTimeMillis();
          if (now - lastPoll >= 1000 || now < lastPoll) {
            lastPoll = now;
            live.tick(now);
          }
          long before = deck.rotatedAt;
          deck.tick(now);
          if (deck.page == Deck.Page.HOME_FILTER && deck.home.undoUntil > 0
              || now >= nextPaint
              || nextPaint > now + 60000
              || before != deck.rotatedAt) stage.update();
          long delay = 1000;
          if (nextPaint > now) delay = Math.min(delay, nextPaint - now);
          if (deck.auto() && !deck.paused && !deck.navigation && deck.hero() != null) {
            long remaining = deck.rotatedAt + deck.seconds() * 1000L - now;
            if (remaining > 0) delay = Math.min(delay, remaining);
          }
          main.postDelayed(this, Math.max(16, delay));
        }
      };

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    Catalog names;
    try {
      names = new Catalog(getAssets().open("names.tsv"));
    } catch (IOException e) {
      throw new IllegalStateException("Missing localization resources", e);
    }
    deck.catalog = names;
    InstalledBuild.read(this, deck.about);
    settings =
        new ViewerPreferences(
            getSharedPreferences("viewer", MODE_PRIVATE),
            deck,
            () -> {
              if (foreground) stage.update();
            });
    settings.appearance(this);
    deck.paused = deck.reduceMotion;
    pictures = new Pictures(getCacheDir(), getFilesDir(), () -> stage.invalidate());
    deck.directory.images = pictures::failed;
    stage = new BoardView(this, pictures);
    updates = new AppUpdates(this, deck.about, stage::update);
    FrameLayout screen = new FrameLayout(this);
    screen.setBackgroundColor(Color.BLACK);
    atlas = new AtlasView(this, stage.surface);
    screen.addView(atlas);
    screen.addView(stage);
    if (Build.VERSION.SDK_INT >= 29) {
      content = new SceneView(this);
      screen.addView(content);
    }
    motion = new MotionView(this, stage.surface, deck, content);
    screen.addView(motion);
    setContentView(screen);
    stage.surface.paths.prepareWorld(main);
    Disk scores = new Disk(new File(getCacheDir(), "scores-v1"), 8L * 1024 * 1024);
    video = new WatchDiscovery(this, deck, stage::update);
    live = new LiveEngine(new EspnFeed(names, scores), deck, main::post, this::dataChanged);
  }

  @Override
  protected void onResume() {
    super.onResume();
    foreground = true;
    updates.resume();
    video.start();
    settings.appearance(this);
    if (deck.reduceMotion) deck.paused = true;
    immersive();
    pictures.resume();
    deck.rotatedAt = System.currentTimeMillis();
    live.resume();
    stage.update();
    main.post(tick);
    stage.requestFocus();
  }

  @Override
  protected void onPause() {
    foreground = false;
    updates.pause();
    main.removeCallbacks(tick);
    main.removeCallbacks(publish);
    queued = false;
    if (content != null) {
      content.reset();
      content.clearStadium();
    }
    atlas.clear();
    motion.setNote(null);
    stage.releaseCharts();
    stage.surface.cursor.hide();
    stage.surface.scores.reset();
    deck.motion.reset();
    stage.animate().cancel();
    stage.setTranslationY(0);
    stage.setAlpha(1);
    video.stop();
    live.stop();
    pictures.stop();
    super.onPause();
  }

  @Override
  protected void onDestroy() {
    updates.destroy();
    pictures.destroy();
    super.onDestroy();
  }

  @Override
  public void onTrimMemory(int level) {
    super.onTrimMemory(level);
    if (pictures != null && level >= TRIM_MEMORY_RUNNING_LOW) {
      pictures.trim(level == TRIM_MEMORY_UI_HIDDEN);
      stage.releaseCharts();
      if (content != null) content.clearStadium();
    }
  }

  @Override
  public void onConfigurationChanged(Configuration config) {
    super.onConfigurationChanged(config);
    settings.appearance(this);
    stage.update();
  }

  @SuppressWarnings("deprecation")
  private void immersive() {
    getWindow()
        .getDecorView()
        .setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
  }

  @Override
  public void onWindowFocusChanged(boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);
    if (hasFocus) immersive();
  }

  @Override
  public boolean dispatchKeyEvent(KeyEvent event) {
    Key key = RemoteKeys.map(event.getKeyCode());
    if (key == null || stage == null) return super.dispatchKeyEvent(event);
    if (event.getAction() != KeyEvent.ACTION_DOWN) return true;
    if (event.getRepeatCount() != 0
        && key != Key.UP
        && key != Key.DOWN
        && key != Key.LEFT
        && key != Key.RIGHT) return true;
    long at = SystemClock.uptimeMillis();
    stage.rapid = (at - stage.inputAt < 105 || event.getRepeatCount() > 0);
    stage.inputAt = at;
    motion.inputAt = at;
    Trace.beginSection("SportDeck.input");
    try {
      handle(key);
    } finally {
      Trace.endSection();
    }
    return true;
  }

  @Override
  public void onBackPressed() {
    handle(Key.BACK);
  }

  private void handle(Key k) {
    long now = System.currentTimeMillis();
    horizontal = k == Key.LEFT || k == Key.PREV ? -1 : k == Key.RIGHT || k == Key.NEXT ? 1 : 0;
    vertical = k == Key.UP ? -1 : k == Key.DOWN ? 1 : 0;
    if (k == Key.OK && deck.animated()) stage.surface.cursor.press(SystemClock.uptimeMillis());
    boolean wasCenter = deck.studio.atRoot();
    Deck.Page beforePage = deck.page;
    boolean overlay = deck.menu.active();
    if (!deck.input(k, now)) {
      finish();
      return;
    }
    updates.input();
    if (deck.page == Deck.Page.SETTINGS && beforePage != deck.page)
      pictures.measure(deck, stage::invalidate);
    if (k == Key.OK && video.open()) return;
    if (!overlay
        && !deck.menu.active()
        && deck.page == Deck.Page.SETTINGS
        && !deck.about.isOpen()
        && !deck.video.service.open
        && deck.studio.screen == null
        && (k == Key.UP || k == Key.DOWN || k == Key.LEFT || k == Key.RIGHT)) {
      motion.setNote(new OptionsPainter(stage.surface, deck, now).focusOnly());
      stage.updateDescription(deck.current());
      motion.invalidate();
      horizontal = vertical = 0;
      return;
    }
    // Tabs select content immediately. Use a horizontal transition for adjacent sections.
    if (deck.navigation && (deck.page != beforePage || wasCenter != deck.studio.atRoot())) {
      vertical = 0;
    }
    if (deck.studio.wantsKeyboard)
      SearchDialog.open(
          this,
          deck,
          stage,
          this::immersive,
          () -> {
            if (foreground) {
              live.checkDetail(System.currentTimeMillis());
              stage.update();
            }
          });
    if (deck.changed) settings.save();
    if (deck.retry) {
      deck.retry = false;
      live.retry();
    }
    if (deck.directory.retryPhoto) {
      deck.directory.retryPhoto = false;
      pictures.retryPortrait(deck);
    }
    if (deck.clearImages) {
      if (content != null) content.clearStadium();
      deck.clearImages = false;
      pictures.clear(
          deck.cache.all,
          success -> {
            pictures.measure(deck, stage::invalidate);
            deck.message(
                success
                    ? deck.tr("图片缓存已清理", "Image cache cleared")
                    : deck.tr("部分文件未能清理", "Some images could not be cleared"),
                System.currentTimeMillis());
            stage.invalidate();
          });
    }
    live.checkDetail(now);
    stage.update();
    horizontal = vertical = 0;
  }

  private final class BoardView extends View {
    private final AndroidSurface surface;
    private BoardNodes nodes;

    @Override
    public BoardNodes getAccessibilityNodeProvider() {
      return nodes;
    }

    private String frame = "";
    private long lastSwitch, slowUntil, inputAt;
    private boolean rapid;
    private boolean deadlinesChanged = true;

    BoardView(Context context, Pictures images) {
      super(context);
      surface = new AndroidSurface(images, BoardFonts.get(context.getAssets()));
      nodes = new BoardNodes(this, deck, MainActivity.this::handle);
      setFocusable(true);
      setFocusableInTouchMode(true);
    }

    private final Runnable prepareCharts = this::prepareShots;
    private final Runnable reveal = this::invalidate;

    void releaseCharts() {
      main.removeCallbacks(reveal);
      main.removeCallbacks(prepareCharts);
      surface.clearCharts();
    }

    private boolean showingOverview() {
      return foreground
          && deck.page == Deck.Page.DETAIL
          && deck.tab == 0
          && deck.directory.current == null
          && deck.studio.screen == null;
    }

    private void prepareShots() {
      if (!showingOverview()) return;
      Match m = deck.current();
      Match.Detail data = deck.boards.details(m);
      if (m != null && m.nba() && data != null)
        new DetailPainter(surface, deck, System.currentTimeMillis()).prepareShots(m, data);
    }

    void update() {
      deadlinesChanged = true;
      if (foreground) {
        video.update();
        atlas.update(
            AtlasPainter.forScreen(surface, deck, System.currentTimeMillis()), deck.animated());
      }
      Match m = deck.current();
      main.removeCallbacks(reveal);
      long delay = deck.detailControls.revealAt - System.currentTimeMillis();
      if (deck.inRail() && deck.railReveal > System.currentTimeMillis())
        main.postDelayed(reveal, Math.min(200, deck.railReveal - System.currentTimeMillis()));
      if (deck.page == Deck.Page.DETAIL && deck.pick >= 0 && deck.tab == 1 && delay > 0)
        main.postDelayed(reveal, Math.min(160, delay));
      // Wait for the entry transition and cancel on a new selection, pause or memory pressure.
      main.removeCallbacks(prepareCharts);
      if (showingOverview() && m != null && m.nba() && deck.boards.details(m) != null)
        main.postDelayed(prepareCharts, 320);
      String id = m == null ? "" : m.key;
      if (queued) {
        main.removeCallbacks(publish);
        queued = false;
      }
      String next = deck.page.name() + "/" + deck.mode;
      if (deck.page == Deck.Page.DETAIL)
        next += "/" + deck.tab + "/" + deck.extra + "/" + deck.profiles;
      else if (deck.page == Deck.Page.HOME && deck.mode != 1 && deck.hero() != null)
        next += "/" + deck.hero().key;
      else if (deck.about.isOpen())
        next += "/about/" + deck.about.topic() + "/" + deck.about.page();
      else if (deck.page == Deck.Page.RANKINGS)
        next += "/" + deck.browse.page + "/" + deck.browse.metricIndex;
      else if (deck.page == Deck.Page.HISTORY) next += "/" + deck.browse.weeksAgo;
      Directory.Entry entry = deck.directory.current;
      if (entry != null) next = "directory/" + entry.key + "/" + entry.tab + "/" + entry.offset();
      String section = deck.page.name() + "/";
      if (entry != null) section = "directory/" + entry.key + "/";
      if (deck.studio.screen != null) {
        section = "center/" + deck.studio.screen.view + "/";
        BracketView draw = deck.studio.screen.bracket;
        if (draw != null) section += draw.mode + "/";
        next = section + (draw == null ? deck.studio.screen.cursor / 7 : draw.frame());
      }
      boolean pageChange = !frame.startsWith(section);
      if (!deck.animated() && content != null) content.reset();
      if (!frame.equals(next)) {
        if (isLaidOut()
            && deck.animated()
            && (deck.interacted || deck.auto())
            && !frame.isEmpty()) {
          boolean tabChange = pageChange && deck.navigation && horizontal != 0;
          int x = pageChange && !tabChange ? 0 : horizontal,
              y = pageChange && !tabChange ? 1 : vertical;
          if (x == 0 && y == 0) {
            if (deck.page == Deck.Page.HOME) x = 1;
            else y = 1;
          }
          boolean home =
              !pageChange
                  && deck.page == Deck.Page.HOME
                  && deck.mode != 1
                  && deck.studio.screen == null;
          boolean lift =
              deck.page == Deck.Page.DETAIL
                  && deck.studio.screen == null
                  && deck.directory.current == null
                  && deck.current() != null
                  && pictures.hasBadge(deck.current().home.logo)
                  && pictures.hasBadge(deck.current().away.logo)
                  && (frame.startsWith("SCHEDULE/")
                      || frame.startsWith("HISTORY/")
                      || frame.startsWith("FOLLOWING/"));
          long at = SystemClock.uptimeMillis();
          boolean quick = at - lastSwitch < 135 || at < slowUntil || rapid && at - inputAt < 120;
          lastSwitch = at;
          if (content != null) {
            if (home || lift || quick) content.transition(home, lift, quick);
            else content.enter(x, y, pageChange);
          } else {
            animate().cancel();
            setTranslationY(getHeight() / 100f);
            animate().translationY(0).setDuration(155).start();
          }
        }
        frame = next;
      }
      updateDescription(m);
      invalidate();
    }

    void updateDescription(Match m) {
      String label =
          m == null || deck.about.isOpen() ? "SportDeck" : "SportDeck  " + m.spoken(deck.english);
      String action = FocusLabels.focusLabel(deck);
      if (!action.isEmpty()) label = action + "  ·  " + label;
      if (!label.contentEquals(getContentDescription() == null ? "" : getContentDescription()))
        setContentDescription(label);
    }

    @Override
    protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      float scale = Math.min(getWidth() / 1920f, getHeight() / 1080f);
      long now = System.currentTimeMillis();
      // An animation or a decoded picture cannot change a competition's next refresh deadline.
      if (deadlinesChanged || now >= nextPaint || nextPaint > now + 60000) {
        nextPaint = Refresh.nextPaint(deck, now);
        deadlinesChanged = false;
      }
      canvas.save();
      canvas.translate((getWidth() - 1920 * scale) / 2, (getHeight() - 1080 * scale) / 2);
      canvas.scale(scale, scale);
      canvas.clipRect(0, 0, 1920, 1080);
      surface.start(canvas, content, deck.animated());
      long paintStart = SystemClock.uptimeMillis();
      motion.trace(paintStart);
      Trace.beginSection("SportDeck.paint");
      pictures.begin();
      try {
        new DeckPainter(surface, deck, now, true).draw();
        if (foreground && deck.motion.running) postInvalidateOnAnimation();
      } finally {
        Trace.endSection();
        pictures.end();
        if (SystemClock.uptimeMillis() - paintStart > 26)
          slowUntil = SystemClock.uptimeMillis() + 500;
        canvas.restore();
        surface.attach(null);
        motion.setNote(foreground ? surface.note : null);
        motion.invalidate();
      }
    }
  }
}
