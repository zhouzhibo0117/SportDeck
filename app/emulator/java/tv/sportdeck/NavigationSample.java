package tv.sportdeck;

import android.os.*;
import android.view.*;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.ScheduledThreadPoolExecutor;

/** Dedicated emulator only. A synchronous D-pad action includes waiting for the UI thread. */
final class NavigationSample {
  private final List<Long> response = new ArrayList<>(), frames = new ArrayList<>();
  private final List<Long> drawing = new ArrayList<>(), commands = new ArrayList<>();
  private final List<Long> gpu = new ArrayList<>(), swap = new ArrayList<>();
  private int lost;

  void press(long start) {
    response.add(System.nanoTime() - start);
  }

  private static Object read(Object target, String key) throws Exception {
    Field f = target.getClass().getDeclaredField(key);
    f.setAccessible(true);
    return f.get(target);
  }

  private long tasks(MainActivity view) throws Exception {
    Object worker = read(read(view, "live"), "browser");
    ScheduledThreadPoolExecutor pool = (ScheduledThreadPoolExecutor) read(worker, "pool");
    return pool == null ? 0 : pool.getCompletedTaskCount();
  }

  private static long p95(List<Long> list) {
    Collections.sort(list);
    return list.get((int) Math.ceil(list.size() * .95) - 1) / 1000;
  }

  void run(RemoteWalk w, MainActivity activity) throws Exception {
    if (Build.VERSION.SDK_INT < 24) throw new AssertionError("Frame metrics require API 24");
    w.await("games", d -> d.hero() != null);
    boolean less = w.suite.route.equals("SpeedLess");
    if (less) {
      w.key(RemoteWalk.MENU, RemoteWalk.D, RemoteWalk.D, RemoteWalk.R, RemoteWalk.OK, RemoteWalk.BACK);
      w.expect("less motion saved", d -> d.page == Deck.Page.HOME && d.effects == 1);
    }
    SystemClock.sleep(1500);
    w.key(RemoteWalk.U);
    SystemClock.sleep(400);
    w.expect("Games tab", d -> d.tabs.focused() && d.nav == 0);
    w.suite.report.append(w.<String>read(d -> "effects " + d.effects + ", system reduced " + d.reduceMotion
        + ", animated " + d.animated() + ", game " + d.hero().key + "\n"));
    long start = tasks(activity);
    Window win = activity.getWindow();
    Window.OnFrameMetricsAvailableListener listener =
        (view, metrics, skipped) -> {
          long took = metrics.getMetric(FrameMetrics.TOTAL_DURATION);
          if (took > 0) {
            frames.add(took);
            drawing.add(metrics.getMetric(FrameMetrics.DRAW_DURATION));
            commands.add(metrics.getMetric(FrameMetrics.COMMAND_ISSUE_DURATION));
            swap.add(metrics.getMetric(FrameMetrics.SWAP_BUFFERS_DURATION));
            if (Build.VERSION.SDK_INT >= 31) gpu.add(metrics.getMetric(FrameMetrics.GPU_DURATION));
          }
          lost += skipped;
        };
    w.suite.runOnMainSync(
        () ->
            win.addOnFrameMetricsAvailableListener(listener, new Handler(Looper.getMainLooper())));
    w.sample = this;
    try {
      for (int i = 0; i < 6; i++) {
        w.hold(RemoteWalk.R, 5, 68);
        w.expect("arrive at Settings", d -> d.navigation && d.nav == 6 && !d.studio.atRoot());
        w.hold(RemoteWalk.L, 5, 68);
        w.expect("back on Home", d -> d.navigation && d.nav == 0 && d.page == Deck.Page.HOME);
      }
      SystemClock.sleep(500);
    } finally {
      w.sample = null;
      w.suite.runOnMainSync(() -> win.removeOnFrameMetricsAvailableListener(listener));
    }
    w.suite.waitForIdleSync();
    if (frames.isEmpty() || response.size() != 60)
      throw new AssertionError("Incomplete frame sample");
    int slow = 0;
    for (long n : frames) if (n > 16666667) slow++;
    w.suite
        .report
        .append("60 keys, dispatch p95 us ")
        .append(p95(response))
        .append(", frames over 16.67ms ")
        .append(slow)
        .append("/")
        .append(frames.size())
        .append(", frame p95 us ")
        .append(p95(frames))
        .append(", missed callback reports ")
        .append(lost)
        .append(", completed browse worker tasks ")
        .append(tasks(activity) - start)
        .append("\nphase p95 us draw ").append(p95(drawing))
        .append(", issue ").append(p95(commands))
        .append(", swap ").append(p95(swap))
        .append(", gpu ").append(gpu.isEmpty() ? -1 : p95(gpu))
        .append("\n");
    w.expect("settled on Home", d -> !activity.changingTab() && d.tabs.focused() && d.nav == 0);
    w.key(RemoteWalk.R, RemoteWalk.R, RemoteWalk.OK);
    w.expect("confirm during move", d -> !d.navigation && d.page == Deck.Page.RANKINGS);
  }
}
