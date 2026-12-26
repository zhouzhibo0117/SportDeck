package tv.sportdeck;

import android.media.MediaPlayer;
import android.os.Handler;
import android.os.SystemClock;

/** A decoder's rendering callback alone doesn't prove that its media clock is advancing. */
final class PlaybackWarmup implements Runnable {
  private final Handler ui;
  private final Runnable compare;
  private MediaPlayer player;
  private long started, deadline;
  private int position;
  private boolean sampled;

  PlaybackWarmup(Handler ui, Runnable compare) {
    this.ui = ui;
    this.compare = compare;
  }

  void start(MediaPlayer current, long until) {
    stop();
    if (until - SystemClock.elapsedRealtime() < VideoSelection.SETTLE_MS + 800) return;
    // Some native HLS decoders report zero at first frame, then jump to a segment timestamp.
    // Sample after the initial clock anchor. Never include this offset in the playback delta.
    player = current;
    sampled = false;
    deadline = until;
    ui.postDelayed(this, 800);
  }

  public void run() {
    long now = SystemClock.elapsedRealtime();
    MediaPlayer current = player;
    player = null;
    if (current == null || now >= deadline) return;
    if (!sampled) {
      try {
        position = current.getCurrentPosition();
      } catch (RuntimeException unavailable) {
        return;
      }
      started = now;
      sampled = true;
      player = current;
      ui.postDelayed(this, VideoSelection.SETTLE_MS);
      return;
    }
    boolean ready;
    try {
      ready =
          current.isPlaying()
              && VideoSelection.steady(
                  now - started, (long) current.getCurrentPosition() - position);
    } catch (RuntimeException unavailable) {
      return;
    }
    // A stalled feed gets the whole connection. Manual switching remains immediately available.
    if (ready) compare.run();
  }

  void stop() {
    ui.removeCallbacks(this);
    player = null;
  }
}
