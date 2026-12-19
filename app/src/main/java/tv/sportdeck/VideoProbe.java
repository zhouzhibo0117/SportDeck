package tv.sportdeck;

import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;

/** Reads one candidate's native track size without a surface, audio focus or a playback start. */
final class VideoProbe {
  interface Result {
    void measured(int width, int height);
  }

  private final Handler ui;
  private MediaPlayer candidate;
  private final Runnable timeout = this::close;

  VideoProbe(Handler ui) {
    this.ui = ui;
  }

  void measure(String address, Result result) {
    close();
    try {
      MediaPlayer p = new MediaPlayer();
      candidate = p;
      p.setVolume(0, 0);
      p.setOnErrorListener(
          (mp, what, extra) -> {
            if (candidate == mp) close();
            return true;
          });
      if (Build.VERSION.SDK_INT >= 26)
        p.setOnDrmInfoListener(
            (mp, info) -> {
              if (candidate == mp && info != null) close();
            });
      p.setOnPreparedListener(
          mp -> {
            if (candidate != mp) return;
            int width = 0, height = 0;
            try {
              width = mp.getVideoWidth();
              height = mp.getVideoHeight();
            } catch (RuntimeException unavailable) {
              // A missing track cannot establish an improvement.
            }
            close();
            result.measured(width, height);
          });
      ui.postDelayed(timeout, 4500);
      p.setDataSource(address);
      p.prepareAsync();
    } catch (Exception unavailable) {
      close();
    }
  }

  void close() {
    ui.removeCallbacks(timeout);
    MediaPlayer old = candidate;
    candidate = null;
    if (old != null) old.release();
  }
}
