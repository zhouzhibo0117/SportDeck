package tv.sportdeck;

import android.app.Activity;
import android.content.Intent;
import android.media.*;
import android.os.*;
import android.view.*;
import tv.sportdeck.Deck.Key;

/** One visible native player. Quality checks never pause the playing feed. */
public final class WatchActivity extends Activity implements SurfaceHolder.Callback {
  // One main-thread handoff. Transient provider URLs never enter an intent or saved state.
  private static WatchDiscovery.Offer handoff;

  static void open(
      Activity from, WatchDiscovery.Offer offer, String title, boolean english, boolean dark) {
    handoff = offer;
    from.startActivity(
        new Intent(from, WatchActivity.class)
            .putExtra("title", title)
            .putExtra("english", english)
            .putExtra("dark", dark));
  }

  private final Handler ui = new Handler(Looper.getMainLooper());
  private PlayerHud hud;
  private String title;
  private VideoSelection selection;
  private LiveSources.Game game;
  private LiveTuning tuning;
  private ListingPage reader;
  private MediaPlayer player;
  private AudioManager audio;
  private boolean english, dead, prepared, rendered, paused, hasFocus;
  private int current = -1, selected, pending = -1;
  private long deadline;
  private final StreamCheck check = new StreamCheck(ui::post);
  private final VideoProbe probe = new VideoProbe(ui);
  private int comparing = -1;
  private boolean primed;
  private final Runnable hover =
      () -> {
        if (!dead && hud.choosing() && selected != current && pending < 0) lookup(selected);
      };
  private int restore = -1;
  private final AudioManager.OnAudioFocusChangeListener audioListener =
      v -> {
        if (v < 0 && !dead && hasFocus) interruptPlayback();
      };

  private String tr(String zh, String en) {
    return english ? en : zh;
  }

  private String label(int i) {
    return LiveSources.display(selection.labels.get(i), english);
  }

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    WatchDiscovery.Offer offer = handoff;
    handoff = null;
    if (offer == null || !offer.fresh()) {
      finish();
      return;
    }
    title = getIntent().getStringExtra("title");
    english = getIntent().getBooleanExtra("english", false);
    game = offer.game;
    selection = new VideoSelection(offer.labels);
    tuning = new LiveTuning(offer.labels.size());
    tuning.remember(0, offer.address, offer.found);
    getWindow()
        .addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SECURE);
    getWindow()
        .getDecorView()
        .setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    audio = (AudioManager) getSystemService(AUDIO_SERVICE);
    hud = new PlayerHud(this, selection, english, getIntent().getBooleanExtra("dark", true));
    setContentView(hud.screen);
    hud.surface.getHolder().addCallback(this);
  }

  @Override
  public void surfaceCreated(SurfaceHolder holder) {
    if (dead || current >= 0 || pending >= 0) return;
    deadline = SystemClock.elapsedRealtime() + 16000;
    request(0);
  }

  @Override
  public void surfaceChanged(SurfaceHolder h, int format, int w, int height) {}

  @Override
  public void surfaceDestroyed(SurfaceHolder h) {
    if (!dead) {
      stop();
      finish();
    }
  }

  private void request(int index) {
    if (dead || pending >= 0 || index < 0 || index >= tuning.size()) return;
    ui.removeCallbacks(hover);
    hud.close();
    if (index == current && prepared) {
      cancel();
      status();
      return;
    }
    pending = index;
    hud.info(
        title,
        label(index) + tr("     正在连接…     返回取消", "     Connecting…     Back to cancel"),
        false);
    String cached = tuning.get(index, SystemClock.elapsedRealtime());
    if (cached != null) {
      cancel();
      prepare(index, cached);
    } else lookup(index);
  }

  // Speculative and confirmed requests share the same single lookup. Only OK changes playback.
  private void lookup(int index) {
    if (dead
        || index < 0
        || tuning.loading(index)
        || tuning.get(index, SystemClock.elapsedRealtime()) != null) return;
    cancelLookup();
    int ticket = tuning.begin(index);
    reader =
        new ListingPage(
            game,
            selection.labels.get(index),
            (labels, address, denied) -> {
              if (dead || !tuning.active(ticket)) return;
              reader = null;
              if (address == null) {
                if (denied) selection.manual();
                tuning.finish(ticket);
                if (pending == index) unavailable(index);
                return;
              }
              check.check(
                  address,
                  status -> {
                    if (dead || !tuning.finish(ticket)) return;
                    if (status == StreamCheck.Status.DENIED) selection.manual();
                    boolean ok = status == StreamCheck.Status.READY;
                    if (ok) tuning.remember(index, address, SystemClock.elapsedRealtime());
                    if (pending == index) {
                      if (ok) prepare(index, address);
                      else unavailable(index);
                    } else if (ok && comparing == index) compare(index, address);
                  });
            });
    reader.start(this);
  }

  private void afterFirstFrame() {
    if (dead || pending >= 0 || current < 0 || hud.choosing() || paused) return;
    if (comparing >= 0) {
      String candidate = tuning.get(comparing, SystemClock.elapsedRealtime());
      if (candidate == null) lookup(comparing);
      else compare(comparing, candidate);
    } else if (!primed) {
      primed = true;
      lookup(tuning.neighbour(current, SystemClock.elapsedRealtime()));
    }
  }

  private void compare(int index, String address) {
    if (dead
        || !rendered
        || paused
        || pending >= 0
        || index != comparing
        || SystemClock.elapsedRealtime() >= deadline) return;
    probe.measure(
        address,
        (width, height) -> {
          if (dead || !rendered || paused || pending >= 0 || index != comparing || hud.choosing())
            return;
          selection.measured(index, width, height);
          int choice = selection.prepared(index, SystemClock.elapsedRealtime() < deadline);
          comparing = -1;
          if (choice == current) return;
          if (selection.better(choice, current)) {
            request(choice);
          } else if (choice != index && SystemClock.elapsedRealtime() < deadline) {
            comparing = choice;
            afterFirstFrame();
          }
        });
  }

  private void keepCurrent() {
    comparing = -1;
    probe.close();
    selection.manual();
  }

  private void unavailable(int index) {
    pending = -1;
    if (prepared) {
      hud.info(
          tr("切换未完成", "Feed unavailable"), tr("保留当前信号   ", "Keeping   ") + label(current), true);
    } else fail(index);
  }

  private void prepare(int index, String address) {
    if (dead || !hud.surface.getHolder().getSurface().isValid()) return;
    pending = -1;
    probe.close();
    comparing = -1;
    restore = prepared && rendered ? current : -1;
    releasePlayer();
    current = index;
    try {
      MediaPlayer p = new MediaPlayer();
      player = p;
      p.setAudioAttributes(
          new AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
              .build());
      p.setDisplay(hud.surface.getHolder());
      p.setScreenOnWhilePlaying(true);
      if (Build.VERSION.SDK_INT >= 26)
        p.setOnDrmInfoListener(
            (mp, info) -> {
              if (mp == player && info != null) {
                selection.manual();
                fail(index);
              }
            });
      p.setOnVideoSizeChangedListener(
          (mp, w, h) -> {
            if (mp == player) {
              hud.size(w, h);
              selection.measured(index, w, h);
            }
          });
      p.setOnErrorListener(
          (mp, what, extra) -> {
            if (mp == player) fail(index);
            return true;
          });
      p.setOnCompletionListener(
          mp -> {
            if (mp == player) {
              selection.manual();
              fail(index);
            }
          });
      p.setOnInfoListener(
          (mp, what, extra) -> {
            if (mp != player || dead) return true;
            if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
              rendered = true;
              restore = -1;
              selection.measured(index, mp.getVideoWidth(), mp.getVideoHeight());
              status();
              ui.postDelayed(
                  () -> {
                    if (player == mp) afterFirstFrame();
                  },
                  250);
            } else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START && pending < 0)
              hud.info(title, tr("正在缓冲…", "Buffering…"), false);
            else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_END
                && rendered
                && !paused
                && pending < 0) status();
            return true;
          });
      p.setOnPreparedListener(
          mp -> {
            if (mp == player && !dead) ready(mp, index);
          });
      ui.postDelayed(
          () -> {
            if (player == p && !dead && !rendered) fail(index);
          },
          22000);
      p.setDataSource(address);
      p.prepareAsync();
    } catch (Exception failure) {
      fail(index);
    }
  }

  private void ready(MediaPlayer mp, int index) {
    try {
      selection.measured(index, mp.getVideoWidth(), mp.getVideoHeight());
      int chosen = selection.prepared(index, SystemClock.elapsedRealtime() < deadline);
      comparing = chosen == index ? -1 : chosen;
      if (!focus()) {
        selection.manual();
        restore = -1;
        fail(index);
        return;
      }
      prepared = true;
      mp.start();
    } catch (RuntimeException error) {
      fail(index);
    }
  }

  private boolean focus() {
    hasFocus =
        audio.requestAudioFocus(
                audioListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    return hasFocus;
  }

  private void status() {
    if (!prepared || current < 0) return;
    String text = label(current) + "    " + selection.quality(current);
    hud.info(
        paused ? tr("直播已暂停", "Paused") : title,
        text
            + tr(
                "     ↑ 切换信号     确定 暂停 / 继续     返回 比分",
                "     ↑ Feeds     OK Pause / resume     Back Scores"),
        !paused);
  }

  private void abandonFocus() {
    if (!hasFocus) return;
    hasFocus = false;
    audio.abandonAudioFocus(audioListener);
  }

  private void interruptPlayback() {
    // The old channel can still be audible while the next one is being checked.
    cancel();
    keepCurrent();
    restore = -1;
    abandonFocus();
    hud.close();
    if (prepared && player != null) pausePlayback();
  }

  private void pausePlayback() {
    try {
      if (!paused) player.pause();
      paused = true;
      status();
    } catch (RuntimeException failure) {
      fail(current);
    }
  }

  private void toggle() {
    if (!prepared || player == null || pending >= 0) return;
    if (!paused) {
      keepCurrent();
      pausePlayback();
      return;
    }
    try {
      if (focus()) {
        player.start();
        paused = false;
      }
      status();
    } catch (RuntimeException failure) {
      fail(current);
    }
  }

  private void fail(int index) {
    if (dead) return;
    cancel();
    probe.close();
    comparing = -1;
    releasePlayer();
    tuning.invalidate(index);
    int next =
        restore >= 0 ? restore : selection.failed(index, SystemClock.elapsedRealtime() < deadline);
    restore = -1;
    if (next >= 0) {
      request(next);
      return;
    }
    hud.close();
    hud.info(
        tr("信号暂不可用", "Feed unavailable"), tr("↑ 切换信号     返回 比分", "↑ Feeds     Back Scores"), false);
  }

  private void releasePlayer() {
    MediaPlayer old = player;
    player = null;
    current = -1;
    prepared = rendered = paused = false;
    if (old != null) old.release();
    abandonFocus();
  }

  private void cancelLookup() {
    check.cancel();
    if (tuning != null) tuning.cancel();
    if (reader != null) reader.close();
    reader = null;
  }

  private void cancel() {
    ui.removeCallbacks(hover);
    cancelLookup();
    pending = -1;
  }

  @Override
  public boolean dispatchKeyEvent(KeyEvent event) {
    if (dead || hud == null) return super.dispatchKeyEvent(event);
    int code = event.getKeyCode();
    Key key = RemoteKeys.map(code);
    boolean ok = key == Key.OK;
    boolean arrow = key == Key.UP || key == Key.DOWN || key == Key.LEFT || key == Key.RIGHT;
    boolean back = key == Key.BACK;
    if (!ok && !arrow && !back && code != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
      return super.dispatchKeyEvent(event);
    if (event.getAction() != KeyEvent.ACTION_DOWN || !arrow && event.getRepeatCount() > 0)
      return true;
    if (hud.choosing()) {
      if (back) {
        cancel();
        hud.close();
        if (prepared) status();
        else hud.info(title, tr("↑ 切换信号     返回 比分", "↑ Feeds     Back Scores"), false);
      } else if (ok) {
        selection.manual();
        request(selected);
      } else if (arrow) {
        int by = key == Key.UP || key == Key.LEFT ? -1 : 1;
        selected = Math.max(0, Math.min(tuning.size() - 1, selected + by));
        hud.choose(selected, current);
        ui.removeCallbacks(hover);
        if (selected != current) ui.postDelayed(hover, 180);
      }
    } else if (back) {
      if (pending >= 0 && prepared) {
        cancel();
        status();
      } else {
        stop();
        finish();
      }
    } else if (key == Key.UP && (prepared || player == null) && pending < 0) {
      keepCurrent();
      selected = Math.max(0, current);
      hud.choose(selected, current);
      if (current >= 0) lookup(tuning.neighbour(current, SystemClock.elapsedRealtime()));
    } else if (arrow) status();
    else toggle();
    return true;
  }

  private void stop() {
    if (dead) return;
    dead = true;
    probe.close();
    cancel();
    releasePlayer();
    if (tuning != null) tuning.clear();
    if (hud != null) hud.hide();
    ui.removeCallbacksAndMessages(null);
  }

  @Override
  protected void onPause() {
    stop();
    super.onPause();
    if (!isFinishing()) finish();
  }

  @Override
  protected void onDestroy() {
    stop();
    super.onDestroy();
  }
}
