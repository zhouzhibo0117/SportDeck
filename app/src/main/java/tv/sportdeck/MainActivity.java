package tv.sportdeck;

import static tv.sportdeck.Deck.Key;

import android.app.Activity;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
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
  private SharedPreferences prefs;
  private boolean foreground;
  private long lastPoll;
  private MotionView motion;
  private SceneView content;
  private int horizontal, vertical;
  private final Runnable publish =
      () -> {
        if (foreground) stage.update();
      };

  private void dataChanged() {
    // Batch bursts of cold-launch results. Never debounce user input or an in-game update.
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
          if (now >= nextPaint || nextPaint > now + 60000 || before != deck.rotatedAt)
            stage.update();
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
    prefs = getSharedPreferences("viewer", MODE_PRIVATE);
    deck.mode = setting("home", 0);
    deck.defaultTab = setting("detail", 0);
    if (!prefs.contains("fiveTabs") && deck.defaultTab == 3) deck.defaultTab = 4;
    deck.effects = setting("effects", 0);
    deck.appearance = setting("theme", 0);
    deck.pace = setting("pace", 1);
    deck.english = prefs.getBoolean("english", !Locale.getDefault().getLanguage().equals("zh"));
    deck.favorites.addAll(prefs.getStringSet("stars", Collections.emptySet()));
    deck.home.restore(prefs.getStringSet("homeCompetitions", null));
    deck.library.restore(prefs.getString("library", ""));
    appearance();
    deck.paused = deck.reduceMotion;
    Catalog names;
    try {
      names = new Catalog(getAssets().open("names.tsv"));
    } catch (IOException e) {
      throw new IllegalStateException("Missing localization resources", e);
    }
    deck.catalog = names;
    pictures = new Pictures(getCacheDir(), getFilesDir(), () -> stage.invalidate());
    deck.directory.images = pictures::failed;
    stage = new BoardView(this, pictures);
    motion = new MotionView(this);
    FrameLayout screen = new FrameLayout(this);
    screen.setBackgroundColor(Color.BLACK);
    atlas = new AtlasView(this);
    screen.addView(atlas);
    screen.addView(stage);
    if (Build.VERSION.SDK_INT >= 29) {
      content = new SceneView(this);
      screen.addView(content);
    }
    screen.addView(motion);
    setContentView(screen);
    Disk scores = new Disk(new File(getCacheDir(), "scores-v1"), 8L * 1024 * 1024);
    video = new WatchDiscovery(this, deck, stage::update);
    live = new LiveEngine(new EspnFeed(names, scores), deck, main::post, this::dataChanged);
  }

  private int setting(String key, int def) {
    return Math.max(0, Math.min(key.equals("detail") ? 4 : 2, prefs.getInt(key, def)));
  }

  private void appearance() {
    int mode = getResources().getConfiguration().uiMode;
    deck.systemDark = (mode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    deck.reduceMotion =
        Settings.Global.getFloat(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1)
            == 0;
  }

  private void save() {
    prefs
        .edit()
        .putInt("home", deck.mode)
        .putInt("detail", deck.defaultTab)
        .putBoolean("fiveTabs", true)
        .putInt("effects", deck.effects)
        .putInt("theme", deck.appearance)
        .putInt("pace", deck.pace)
        .putBoolean("english", deck.english)
        .putStringSet("homeCompetitions", deck.home.save())
        .putString("library", deck.library.save())
        .putStringSet("stars", new HashSet<>(deck.favorites))
        .apply();
    deck.changed = false;
  }

  @Override
  protected void onResume() {
    super.onResume();
    foreground = true;
    appearance();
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
    pictures.destroy();
    super.onDestroy();
  }

  @Override
  public void onTrimMemory(int level) {
    super.onTrimMemory(level);
    if (pictures != null && level >= TRIM_MEMORY_RUNNING_LOW) {
      pictures.trim();
      stage.releaseCharts();
      if (content != null) content.clearStadium();
    }
  }

  @Override
  public void onConfigurationChanged(Configuration config) {
    super.onConfigurationChanged(config);
    appearance();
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

  private static Key map(int code) {
    switch (code) {
      case KeyEvent.KEYCODE_DPAD_UP:
        return Key.UP;
      case KeyEvent.KEYCODE_DPAD_DOWN:
        return Key.DOWN;
      case KeyEvent.KEYCODE_DPAD_LEFT:
        return Key.LEFT;
      case KeyEvent.KEYCODE_DPAD_RIGHT:
        return Key.RIGHT;
      case KeyEvent.KEYCODE_DPAD_CENTER:
      case KeyEvent.KEYCODE_BUTTON_A:
      case KeyEvent.KEYCODE_NUMPAD_ENTER:
      case KeyEvent.KEYCODE_ENTER:
        return Key.OK;
      case KeyEvent.KEYCODE_BACK:
      case KeyEvent.KEYCODE_BUTTON_B:
      case KeyEvent.KEYCODE_ESCAPE:
        return Key.BACK;
      case KeyEvent.KEYCODE_MENU:
      case KeyEvent.KEYCODE_S:
        return Key.MENU;
      case KeyEvent.KEYCODE_F:
      case KeyEvent.KEYCODE_STAR:
      case KeyEvent.KEYCODE_PROG_YELLOW:
        return Key.STAR;
      case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
      case KeyEvent.KEYCODE_SPACE:
        return Key.PAUSE;
      case KeyEvent.KEYCODE_PAGE_UP:
      case KeyEvent.KEYCODE_CHANNEL_UP:
        return Key.PREV;
      case KeyEvent.KEYCODE_PAGE_DOWN:
      case KeyEvent.KEYCODE_CHANNEL_DOWN:
        return Key.NEXT;
      default:
        return null;
    }
  }

  @Override
  public boolean dispatchKeyEvent(KeyEvent event) {
    Key key = map(event.getKeyCode());
    if (key == null || stage == null) return super.dispatchKeyEvent(event);
    if (event.getAction() != KeyEvent.ACTION_DOWN) return true;
    if (event.getRepeatCount() != 0
        && key != Key.UP
        && key != Key.DOWN
        && key != Key.LEFT
        && key != Key.RIGHT) return true;
    handle(key);
    return true;
  }

  @Override
  public void onBackPressed() {
    handle(Key.BACK);
  }

  private void keyboard() {
    deck.studio.wantsKeyboard = false;
    android.widget.EditText field = new android.widget.EditText(this);
    field.setSingleLine(true);
    field.setHint(deck.tr("英文姓名、球队或日期 20261218", "Player name, team or date (20261218)"));
    field.setFilters(
        new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(64)});
    field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
    android.app.AlertDialog dialog =
        new android.app.AlertDialog.Builder(this)
            .setTitle(deck.tr("搜索", "Search"))
            .setView(field)
            .setPositiveButton(
                deck.tr("搜索", "Search"),
                (a, b) -> {
                  if (!foreground || deck.studio.screen == null) return;
                  deck.search(field.getText().toString());
                  live.checkDetail(System.currentTimeMillis());
                  stage.update();
                })
            .setNegativeButton(android.R.string.cancel, null)
            .create();
    field.setOnEditorActionListener(
        (v, action, event) -> {
          if (action != android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
              && action != android.view.inputmethod.EditorInfo.IME_ACTION_DONE) return false;
          dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick();
          return true;
        });
    dialog.setOnDismissListener(
        i -> {
          stage.requestFocus();
          immersive();
        });
    dialog.show();
    field.requestFocus();
    dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
  }

  private void handle(Key k) {
    long now = System.currentTimeMillis();
    horizontal = k == Key.LEFT || k == Key.PREV ? -1 : k == Key.RIGHT || k == Key.NEXT ? 1 : 0;
    vertical = k == Key.UP ? -1 : k == Key.DOWN ? 1 : 0;
    if (k == Key.OK && deck.animated()) stage.surface.cursor.press(SystemClock.uptimeMillis());
    boolean navOnly =
        (deck.studio.screen == null || deck.studio.atRoot())
            && deck.directory.current == null
            && horizontal != 0
            && deck.navigation
            && (k == Key.RIGHT || k == Key.LEFT);
    boolean railMove =
        deck.studio.screen == null
            && deck.directory.current == null
            && horizontal != 0
            && deck.page == Deck.Page.HOME
            && deck.inRail()
            && !deck.navigation;
    int oldRail = railMove ? deck.railIndex(deck.others()) : -1;
    if (!deck.input(k, now)) {
      finish();
      return;
    }
    if (k == Key.OK && video.open()) return;
    // A navigation-only step changes neither content nor the set of visible images.
    if ((navOnly && deck.navigation)
        || (railMove && deck.inRail() && oldRail / 4 == deck.railIndex(deck.others()) / 4)) {
      DeckPainter painter = new DeckPainter(stage.surface, deck, now, true);
      if (navOnly) painter.moveNavigationFocus();
      else painter.moveRailFocus(deck.railIndex(deck.others()));
      stage.updateDescription(deck.current());
      motion.invalidate();
      horizontal = vertical = 0;
      return;
    }
    if (deck.studio.wantsKeyboard) keyboard();
    if (deck.changed) save();
    if (deck.retry) {
      deck.retry = false;
      live.retry();
    }
    if (deck.clearImages) {
      if (content != null) content.clearStadium();
      deck.clearImages = false;
      pictures.clear(
          () -> {
            deck.message(deck.tr("图片缓存已清理", "Image cache cleared"), System.currentTimeMillis());
            stage.invalidate();
          });
    }
    live.checkDetail(now);
    stage.update();
    horizontal = vertical = 0;
  }

  /** Camera animation never invalidates the board, image queue or focus ring. */
  private final class AtlasView extends View {
    private final MapMotion motion = new MapMotion();
    private AtlasPainter plan;

    AtlasView(Context context) {
      super(context);
      setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void clear() {
      if (plan != null) {
        plan = null;
        invalidate();
      }
    }

    void update(AtlasPainter next, boolean animate) {
      if (next == null) {
        clear();
        return;
      }
      boolean moving =
          motion.move(next.camera, SystemClock.uptimeMillis(), animate && plan != null);
      if (!moving && next.same(plan)) return;
      plan = next;
      invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
      if (!foreground || plan == null) return;
      long now = SystemClock.uptimeMillis();
      float scale = Math.min(getWidth() / 1920f, getHeight() / 1080f);
      canvas.save();
      canvas.translate((getWidth() - 1920 * scale) / 2, (getHeight() - 1080 * scale) / 2);
      canvas.scale(scale, scale);
      canvas.clipRect(0, 0, 1920, 1080);
      stage.surface.attach(canvas);
      try {
        plan.draw(motion.sample(now));
      } finally {
        stage.surface.attach(null);
        canvas.restore();
      }
      if (motion.moving(now)) postInvalidateOnAnimation();
    }
  }

  private final class BoardView extends View {
    private final AndroidSurface surface;
    private String frame = "", score = "", lastGame = "";

    BoardView(Context context, Pictures images) {
      super(context);
      surface = new AndroidSurface(images);
      setFocusable(true);
      setFocusableInTouchMode(true);
    }

    private final Runnable prepareCharts = this::prepareShots;

    void releaseCharts() {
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
      if (foreground) {
        video.update();
        atlas.update(
            AtlasPainter.forScreen(surface, deck, System.currentTimeMillis()), deck.animated());
      }
      Match m = deck.current();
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
      else if (deck.page == Deck.Page.RANKINGS)
        next += "/" + deck.browse.page + "/" + deck.browse.metricIndex;
      else if (deck.page == Deck.Page.HISTORY) next += "/" + deck.browse.weeksAgo;
      Directory.Entry entry = deck.directory.current;
      if (entry != null) next = "directory/" + entry.key + "/" + entry.tab + "/" + entry.offset();
      String section = deck.page.name() + "/";
      if (entry != null) section = "directory/" + entry.key + "/";
      if (deck.studio.screen != null) {
        section = "center/" + deck.studio.screen.view + "/";
        next = section + deck.studio.screen.cursor / 7;
      }
      boolean pageChange = !frame.startsWith(section);
      if (!deck.animated() && content != null) content.reset();
      if (!frame.equals(next)) {
        if (isLaidOut()
            && deck.animated()
            && (deck.interacted || deck.auto())
            && !frame.isEmpty()) {
          int x = pageChange ? 0 : horizontal, y = pageChange ? 1 : vertical;
          if (x == 0 && y == 0) {
            if (deck.page == Deck.Page.HOME) x = 1;
            else y = 1;
          }
          if (content != null) content.enter(x, y, pageChange);
          else {
            animate().cancel();
            setTranslationY(getHeight() / 100f);
            animate().translationY(0).setDuration(155).start();
          }
        }
        frame = next;
      }
      if (entry == null
          && deck.studio.screen == null
          && m != null
          && lastGame.equals(id)
          && !score.equals(m.score())
          && m.scored()) motion.scoreAt = SystemClock.uptimeMillis();
      if (entry != null || deck.studio.screen != null || !lastGame.equals(id)) motion.scoreAt = 0;
      motion.invalidate();
      score = m == null ? "" : m.score();
      lastGame = id;
      updateDescription(m);
      invalidate();
    }

    void updateDescription(Match m) {
      String label =
          m == null
              ? "SportDeck"
              : "SportDeck  "
                  + m.home.name(deck.english)
                  + "  "
                  + (m.scored() ? m.score() : Dates.format(m.start, "MM/dd HH:mm"))
                  + "  "
                  + m.away.name(deck.english)
                  + "  "
                  + m.status(deck.english);
      String action = DeckPainter.focusLabel(deck);
      if (!action.isEmpty()) label = action + "  ·  " + label;
      if (!label.contentEquals(getContentDescription() == null ? "" : getContentDescription()))
        setContentDescription(label);
    }

    @Override
    protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      float scale = Math.min(getWidth() / 1920f, getHeight() / 1080f);
      long now = System.currentTimeMillis();
      nextPaint = Refresh.nextPaint(deck, now);
      canvas.save();
      canvas.translate((getWidth() - 1920 * scale) / 2, (getHeight() - 1080 * scale) / 2);
      canvas.scale(scale, scale);
      canvas.clipRect(0, 0, 1920, 1080);
      surface.start(canvas, content, deck.animated());
      pictures.begin();
      try {
        new DeckPainter(surface, deck, now, true).draw();
      } finally {
        pictures.end();
        canvas.restore();
        surface.attach(null);
        motion.setNote(foreground ? surface.note : null);
        motion.invalidate();
      }
    }
  }

  /** Keep time-driven strokes independent from image loading, layout and text measurement. */
  private final class MotionView extends View {
    private final FooterNote.Timeline notice = new FooterNote.Timeline();
    private final Runnable fadeNote = this::invalidate;

    void setNote(FooterNote next) {
      if (!notice.bind(next, SystemClock.uptimeMillis())) return;
      removeCallbacks(fadeNote);
      if (next != null) postDelayed(fadeNote, FooterNote.HOLD_MS);
    }

    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    long scoreAt;

    MotionView(Context context) {
      super(context);
      setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(Canvas canvas) {
      if (!foreground) return;
      long age = SystemClock.uptimeMillis() - scoreAt;
      boolean highlight = scoreAt > 0 && age < 1150;
      boolean director = deck.auto() && deck.hero() != null;
      FocusMotion cursor = stage.surface.cursor;
      long uptime = SystemClock.uptimeMillis();
      boolean moving = cursor.sample(uptime);
      LivePulse pulses = stage.surface.pulses;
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
        stage.surface.attach(canvas);
        try {
          if (live) {
            canvas.save();
            if (content != null && deck.page != Deck.Page.DETAIL) {
              canvas.translate(
                  content.getTranslationX() / scale, content.getTranslationY() / scale);
              canvas.scale(content.getScaleX(), content.getScaleY(), 960, 540);
            }
            pulses.draw(stage.surface, uptime);
            canvas.restore();
          }
          if (noteOpacity > 0) notice.draw(stage.surface, noteOpacity);
          glow = cursor.draw(stage.surface, uptime, deck.glass(), deck.animated());
        } finally {
          stage.surface.attach(null);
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
}
