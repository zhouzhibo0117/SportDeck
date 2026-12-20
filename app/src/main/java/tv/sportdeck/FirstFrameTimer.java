package tv.sportdeck;

import android.os.Handler;

/** A stopped or paused player cannot consume the next preparation deadline. */
final class FirstFrameTimer {
  private final Handler ui;
  private Runnable failure;

  FirstFrameTimer(Handler ui) {
    this.ui = ui;
  }

  void start(Runnable failure) {
    stop();
    this.failure = failure;
    ui.postDelayed(failure, 22000);
  }

  void stop() {
    if (failure != null) ui.removeCallbacks(failure);
    failure = null;
  }
}
