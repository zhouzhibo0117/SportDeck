package tv.sportdeck;

import android.os.Handler;
import android.os.SystemClock;

/** Coalesce D-pad repeats. Releasing the current key may shorten, never extend, the wait. */
final class TabCommit implements Runnable {
  private final Handler main;
  private final Runnable draw;
  private long due;
  private Deck.Key key;

  TabCommit(Handler main, Runnable draw) {
    this.main = main;
    this.draw = draw;
  }

  void move(Deck.Key next, boolean repeated) {
    cancel();
    key = next;
    schedule(SystemClock.uptimeMillis() + (repeated ? 132 : 92));
  }

  void release(Deck.Key released) {
    if (released != key) return;
    long sooner = SystemClock.uptimeMillis() + 96;
    if (sooner < due) schedule(sooner);
  }

  private void schedule(long when) {
    main.removeCallbacks(this);
    due = when;
    main.postAtTime(this, when);
  }

  void cancel() {
    main.removeCallbacks(this);
    key = null;
  }

  @Override
  public void run() {
    key = null;
    draw.run();
  }
}
