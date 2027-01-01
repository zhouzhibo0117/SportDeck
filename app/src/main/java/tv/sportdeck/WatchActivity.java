package tv.sportdeck;

import android.app.Activity;
import android.media.*;
import android.os.*;
import android.view.*;

/** Native player. Automatic quality checks wait for sustained playback. */
public final class WatchActivity extends Activity implements SurfaceHolder.Callback {
  private WatchSession session;
  private WatchRemote remote;
  WatchScore scoreboard;
  final Handler ui = new Handler(Looper.getMainLooper());
  PlayerHud hud;
  private String title;
  VideoSelection selection;
  LiveSources.Game game;
  LiveTuning tuning;
  private final ChannelLookup channels = new ChannelLookup();
  MediaPlayer player;
  private MediaFocus audio;
  boolean english, dead, prepared, rendered, paused, hold;
  int current = -1, selected, pending = -1;
  private long deadline;
  private final PlaybackWarmup warmup = new PlaybackWarmup(ui, this::afterFirstFrame);
  private final VideoProbe probe = new VideoProbe(ui);
  int comparing = -1, restore = -1, recovering = -1;

  final Runnable hover =
      () -> {
        if (!dead && hud.choosing() && selected != current && pending < 0) lookup(selected);
      };

  private final FirstFrameTimer timer = new FirstFrameTimer(ui);

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    WatchDiscovery.Offer offer = PlaybackWindow.take();
    session = PlaybackWindow.takeSession();
    if (session == null
        || offer == null
        || !offer.fresh()
        || !offer.game.key.equals(session.current.match.key)) {
      finish();
      return;
    }
    english = getIntent().getBooleanExtra("english", false);
    bind(offer);
    PlaybackWindow.configure(this);
    audio = new MediaFocus((AudioManager) getSystemService(AUDIO_SERVICE), this::interruptPlayback);
    hud =
        new PlayerHud(
            this, selection, tuning, english, getIntent().getBooleanExtra("dark", true), session);
    setContentView(hud.screen);
    scoreboard = new WatchScore(this, hud.screen, session, english);
    hud.stats.scoreboard = scoreboard;
    remote = new WatchRemote(this, session);
    hud.surface.getHolder().addCallback(this);
  }

  private void bind(WatchDiscovery.Offer offer) {
    Match m = session.current.match;
    title = m.teamAt(0).name(english) + "  ·  " + m.teamAt(1).name(english);
    game = offer.game;
    selection = new VideoSelection(offer.labels, game.rules, offer.missing);
    tuning = new LiveTuning(offer.labels.size());
    tuning.remember(0, offer.address, offer.found);
  }

  void switchTo(WatchDiscovery.Offer offer) {
    if (dead) return;
    cancel();
    probe.close();
    releasePlayer();
    tuning.clear();
    hud.scores.switched();
    if (hud.stats.open) hud.stats.toggle();
    bind(offer);
    hud.bind(selection, tuning);
    scoreboard.moved();
    comparing = restore = recovering = -1;
    selected = 0;
    hold = false;
    surfaceCreated(hud.surface.getHolder());
  }

  @Override
  public void surfaceCreated(SurfaceHolder holder) {
    if (dead || current >= 0 || pending >= 0) return;
    deadline = SystemClock.elapsedRealtime() + 16000;
    request(remote.first());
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

  void request(int index) {
    if (dead || pending >= 0 || index < 0 || index >= tuning.size()) return;
    ui.removeCallbacks(hover);
    if (hud.motion.target != index) hud.close();
    if (index == current && prepared) {
      cancel();
      status();
      return;
    }
    remote.waiting(index);
    pending = index;
    hud.progress(rendered ? current : -1, index, false, recovering == index);
    String cached = tuning.get(index, SystemClock.elapsedRealtime());
    if (cached != null) {
      cancel();
      prepare(index, cached);
    } else lookup(index);
  }

  // Speculative and confirmed requests share the same single lookup. Only OK changes playback.
  void lookup(int index) {
    if (dead || channels.skip(index, tuning, selection, pending, this::unavailable)) return;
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
          remote.slower();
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

  void keepCurrent() {
    selection.manual();
    stopComparing();
  }

  void stopComparing() {
    warmup.stop();
    comparing = -1;
    probe.close();
  }

  private void unavailable(int index) {
    pending = -1;
    if (prepared) remote.failed(index);
    if (prepared && rendered && hud.motion.target == index) {
      hud.motion.finish(true, paused);
      return;
    }
    if (prepared && paused) {
      status();
      return;
    }
    if (prepared) hud.kept(index, current);
    else fail(index);
  }

  private void prepare(int index, String address) {
    if (dead || !hud.surface.getHolder().getSurface().isValid()) return;
    pending = -1;
    probe.close();
    comparing = -1;
    if (prepared && rendered) restore = current;
    releasePlayer();
    current = index;
    hud.progress(restore, index, true, recovering == index);
    remote.slower();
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
              if (rendered) {
                selection.rendered(index, w, h);
                remote.size(index, w, h);
              } else selection.measured(index, w, h);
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
      p.setOnInfoListener((mp, what, extra) -> info(mp, index, what));
      p.setOnPreparedListener(mp -> ready(mp, index));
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

  private boolean info(MediaPlayer mp, int index, int what) {
    if (mp != player || dead) return true;
    if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
      timer.stop();
      boolean first = !rendered && hud.motion.target == index;
      boolean recalibrate = !rendered && (restore >= 0 || !session.previous.isEmpty());
      if (!rendered) remote.frame(index, mp.getVideoWidth(), mp.getVideoHeight());
      rendered = true;
      restore = -1;
      selection.rendered(index, mp.getVideoWidth(), mp.getVideoHeight());
      if (first) hud.motion.finish(false, false);
      if (recovering == index && !hold)
        hud.info(
            hud.tr("切换失败 · 已恢复原线路", "Switch failed · Previous feed restored"),
            selection.name(index, english),
            true);
      else if (recalibrate && !hold)
        hud.info(title, hud.tr("已切换 · 按 ↓ 核对比分延迟", "Switched · ↓ Recheck score delay"), true);
      else status();
      recovering = -1;
      if (comparing >= 0 && mp.getVideoHeight() < 1080) warmup.start(mp, deadline);
    } else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START
        && pending < 0
        && rendered
        && !paused) {
      if (comparing >= 0) {
        cancelLookup();
        keepCurrent();
      }
      if (!remote.stall(index)) hud.info(title, hud.tr("正在缓冲…", "Buffering…"), false);
    } else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_END && rendered && !paused && pending < 0)
      status();
    return true;
  }

  private void ready(MediaPlayer mp, int index) {
    if (mp != player || dead) return;
    try {
      selection.measured(index, mp.getVideoWidth(), mp.getVideoHeight());
      int chosen =
          session.viewer.mode == ViewerPlayback.QUALITY
              ? selection.prepared(index, SystemClock.elapsedRealtime() < deadline)
              : index;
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

  void status() {
    if (prepared && current >= 0 && pending < 0 && rendered) hud.playing(title, current, paused);
  }

  private void interruptPlayback() {
    if (dead) return;
    remote.interrupted();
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
    warmup.stop();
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

  void toggle() {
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
    hud.close();
    if (dead) return;
    if (hud.stats.open) hud.stats.toggle();
    if (pending >= 0 && pending != index) {
      // Losing the old decoder while the newly requested feed is being verified cannot veto OK.
      session.viewer.feeds.fail(
          game.key, selection.labels.get(index), SystemClock.elapsedRealtime());
      tuning.invalidate(index);
      releasePlayer();
      hud.progress(-1, pending, false, false);
      remote.slower();
      return;
    }
    cancel();
    probe.close();
    comparing = -1;
    releasePlayer();
    remote.failed(index);
    tuning.invalidate(index);
    long now = SystemClock.elapsedRealtime();
    int next = restore;
    if (next < 0
        && selection.automatic()
        && (session.viewer.mode != ViewerPlayback.QUALITY || index != 0))
      next = WatchSession.verified(tuning, selection, index, -1, now);
    if (next < 0) next = selection.failed(index, now < deadline);
    recovering = restore;
    restore = -1;
    if (next >= 0) {
      request(next);
      return;
    }
    hud.close();
    remote.unavailable();
  }

  void releasePlayer() {
    warmup.stop();
    timer.stop();
    MediaPlayer old = player;
    player = null;
    current = -1;
    prepared = rendered = paused = false;
    if (hud != null) hud.paused(false);
    if (old != null) old.release();
    if (audio != null) audio.abandonFocus();
  }

  void cancelLookup() {
    channels.cancel();
    if (tuning != null) tuning.cancel();
  }

  void cancel() {
    ui.removeCallbacks(hover);
    cancelLookup();
    pending = -1;
  }

  @Override
  public boolean dispatchKeyEvent(KeyEvent event) {
    return !dead && remote != null && remote.input(event) || super.dispatchKeyEvent(event);
  }

  void stop() {
    if (scoreboard != null) scoreboard.stop();
    if (dead) return;
    dead = true;
    if (remote != null) remote.stop();
    probe.close();
    cancel();
    releasePlayer();
    if (tuning != null) tuning.clear();
    if (hud != null) hud.stop();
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
