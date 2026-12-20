package tv.sportdeck;

import android.app.Activity;
import android.media.*;
import android.os.*;
import android.view.*;
import tv.sportdeck.Deck.Key;

/** Native player with parallel quality checks. */
public final class WatchActivity extends Activity implements SurfaceHolder.Callback {
  private WatchScore scoreboard;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private PlayerHud hud;
  private String title;
  private VideoSelection selection;
  private LiveSources.Game game;
  private LiveTuning tuning;
  private final ChannelLookup channels = new ChannelLookup();
  private MediaPlayer player;
  private MediaFocus audio;
  private boolean english, dead, prepared, rendered, paused, hold;
  private int current = -1, selected, pending = -1;
  private long deadline;
  private final VideoProbe probe = new VideoProbe(ui);
  private int comparing = -1, restore = -1, recovering = -1;

  private final Runnable hover =
      () -> {
        if (!dead && hud.choosing() && selected != current && pending < 0) lookup(selected);
      };

  private final FirstFrameTimer timer = new FirstFrameTimer(ui);

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    WatchDiscovery.Offer offer = PlaybackWindow.take();
    Match board = PlaybackWindow.snapshot();
    if (offer == null || !offer.fresh()) {
      finish();
      return;
    }
    title = getIntent().getStringExtra("title");
    english = getIntent().getBooleanExtra("english", false);
    game = offer.game;
    selection = new VideoSelection(offer.labels, game.rules, offer.missing);
    tuning = new LiveTuning(offer.labels.size());
    tuning.remember(0, offer.address, offer.found);
    PlaybackWindow.configure(this);
    audio = new MediaFocus((AudioManager) getSystemService(AUDIO_SERVICE), this::interruptPlayback);
    hud =
        new PlayerHud(this, selection, tuning, english, getIntent().getBooleanExtra("dark", true));
    setContentView(hud.screen);
    scoreboard = new WatchScore(this, hud.screen, board, PlaybackWindow.timestamp(), english);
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
    hud.progress(rendered ? current : -1, index, false, recovering == index);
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
    if (selection.unavailable(index, SystemClock.elapsedRealtime())) {
      if (pending == index) unavailable(index);
      return;
    }
    cancelLookup();
    channels.start(
        this,
        game,
        selection,
        tuning,
        index,
        (address, status) -> {
          if (dead) return;
          if (status == StreamCheck.Status.DENIED) selection.manual();
          if (status == StreamCheck.Status.MISSING) {
            selection.missing(index, SystemClock.elapsedRealtime());
          }
          boolean ok = status == StreamCheck.Status.READY;
          if (ok) tuning.remember(index, address, SystemClock.elapsedRealtime());
          if (hud.choosing()) hud.choose(selected, rendered ? current : -1);
          if (pending == index) {
            if (ok) prepare(index, address);
            else unavailable(index);
          } else if (ok && comparing == index) compare(index, address);
        });
    if (hud.choosing()) hud.choose(selected, rendered ? current : -1);
  }

  private void afterFirstFrame() {
    if (dead || pending >= 0 || current < 0 || hud.choosing() || paused) return;
    if (comparing >= 0) {
      String candidate = tuning.get(comparing, SystemClock.elapsedRealtime());
      if (candidate == null) lookup(comparing);
      else compare(comparing, candidate);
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
    if (prepared && paused) {
      status();
      return;
    }
    if (prepared) {
      hud.info(
          selection.unavailable(index, SystemClock.elapsedRealtime())
              ? hud.tr("线路暂不可用", "Feed temporarily unavailable")
              : hud.tr("切换未完成", "Feed unavailable"),
          hud.tr("保留当前信号   ", "Keeping   ") + selection.display(current, english),
          true);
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
    hud.progress(restore, index, true, recovering == index);
    try {
      MediaPlayer p = new MediaPlayer();
      player = p;
      NativeVideo.configure(
          p,
          hud.surface.getHolder(),
          () -> {
            if (player == p) {
              selection.manual();
              fail(index);
            }
          });
      p.setOnVideoSizeChangedListener(
          (mp, w, h) -> {
            if (mp == player) {
              hud.size(w, h);
              if (rendered) selection.rendered(index, w, h);
              else selection.measured(index, w, h);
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
              timer.stop();
              rendered = true;
              restore = -1;
              selection.rendered(index, mp.getVideoWidth(), mp.getVideoHeight());
              if (recovering == index && !hold)
                hud.info(
                    hud.tr("切换失败 · 已恢复原线路", "Switch failed · Previous feed restored"),
                    selection.display(index, english),
                    true);
              else status();
              recovering = -1;
              ui.postDelayed(
                  () -> {
                    if (player == mp) afterFirstFrame();
                  },
                  250);
            } else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START
                && pending < 0
                && rendered
                && !paused) hud.info(title, hud.tr("正在缓冲…", "Buffering…"), false);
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
      timer.start(
          () -> {
            if (player == p && !dead && !rendered) fail(index);
          });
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
      if (hold) {
        prepared = true;
        paused = true;
        hud.paused(true);
        timer.stop();
        hud.holding(restore);
        return;
      }
      if (!audio.focus()) {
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

  private void status() {
    if (prepared && current >= 0 && pending < 0 && rendered) hud.playing(title, current, paused);
  }

  private void interruptPlayback() {
    if (dead) return;
    hold = true;
    // The old channel can still be audible while the next one is being checked.
    cancel();
    keepCurrent();
    restore = -1;
    if (audio != null) audio.abandonFocus();
    hud.close();
    if (prepared && player != null) pausePlayback();
  }

  private void pausePlayback() {
    try {
      hold = true;
      timer.stop();
      if (!paused) player.pause();
      hud.paused(true);
      paused = true;
      if (!rendered) hud.holding(restore);
      else status();
    } catch (RuntimeException failure) {
      fail(current);
    }
  }

  private void toggle() {
    if (pending >= 0 && prepared) {
      cancel();
      keepCurrent();
      pausePlayback();
      return;
    }
    if (!prepared || player == null) {
      if (player != null || pending >= 0) {
        hold = !hold;
        if (hold) hud.holding(restore);
        else
          hud.progress(
              restore, player == null ? pending : current, player != null, recovering >= 0);
      }
      return;
    }
    if (!paused) {
      keepCurrent();
      pausePlayback();
      return;
    }
    try {
      if (audio.focus()) {
        hold = false;
        player.start();
        if (!rendered) {
          timer.start(
              () -> {
                if (!dead && !rendered && !paused) fail(current);
              });
          hud.progress(restore, current, true, recovering == current);
        }
        paused = false;
        hud.paused(false);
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
    recovering = restore;
    restore = -1;
    if (next >= 0) {
      request(next);
      return;
    }
    hud.close();
    hud.info(
        hud.tr("信号暂不可用", "Feed unavailable"),
        hud.tr("↑ 切换信号     返回 比分", "↑ Feeds     Back Scores"),
        false);
  }

  private void releasePlayer() {
    timer.stop();
    MediaPlayer old = player;
    player = null;
    current = -1;
    prepared = rendered = paused = false;
    if (hud != null) hud.paused(false);
    if (old != null) old.release();
    if (audio != null) audio.abandonFocus();
  }

  private void cancelLookup() {
    channels.cancel();
    if (tuning != null) tuning.cancel();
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
    if (key != Key.DOWN) scoreboard.hide();
    if (hud.choosing()) {
      if (back) {
        cancel();
        hud.close();
        if (prepared) status();
        else hud.info(title, hud.tr("↑ 切换信号     返回 比分", "↑ Feeds     Back Scores"), false);
      } else if (ok) {
        if (!hud.confirmFeed(selected, rendered ? current : -1)) return true;
        selection.manual();
        recovering = -1;
        request(selected);
      } else if (key == Key.LEFT || key == Key.RIGHT) {
        hud.dock(key == Key.LEFT);
      } else if (arrow) {
        int by = key == Key.UP ? -1 : 1;
        selected = Math.max(0, Math.min(tuning.size() - 1, selected + by));
        if (!tuning.loading(selected)) cancelLookup();
        hud.choose(selected, rendered ? current : -1);
        ui.removeCallbacks(hover);
        if (selected != current) ui.postDelayed(hover, 180);
      }
    } else if (back) {
      if (pending >= 0 && prepared) {
        cancel();
        status();
      } else if (!rendered && restore >= 0) {
        int backup = restore;
        restore = -1;
        releasePlayer();
        request(backup);
      } else {
        stop();
        finish();
      }
    } else if (key == Key.UP && (rendered || player == null) && pending < 0) {
      keepCurrent();
      selected = Math.max(0, current);
      cancelLookup();
      hud.choose(selected, rendered ? current : -1);
      if (current < 0) ui.postDelayed(hover, 180);
    } else if (key == Key.DOWN && rendered && pending < 0) {
      scoreboard.show();
    } else if (arrow) status();
    else toggle();
    return true;
  }

  private void stop() {
    if (scoreboard != null) scoreboard.stop();
    if (dead) return;
    dead = true;
    probe.close();
    cancel();
    releasePlayer();
    if (tuning != null) tuning.clear();
    if (hud != null) {
      hud.close();
      hud.hide();
    }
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
