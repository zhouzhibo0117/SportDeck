package tv.sportdeck;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

/** Foreground owner. Disk reads and signed package verification run on the metadata worker. */
final class RuleUpdates {
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final LiveRead<RuleState> cache = new LiveRead<>(ui::post);
  private final LiveRead<RuleFeed> network = new LiveRead<>(ui::post);
  private final SharedPreferences store;
  private final LiveSettings view;
  private final Runnable refresh;
  private final Runnable timer = this::tick;
  // All instances and delivery callbacks are confined to the main looper.
  private static long storageEpoch;
  private long snapshot;
  private boolean loaded, running;

  RuleUpdates(Activity activity, LiveSettings view, Runnable refresh) {
    this.view = view;
    this.refresh = refresh;
    store = activity.getSharedPreferences("liveRulesV1", Activity.MODE_PRIVATE);
  }

  private void save() {
    if (snapshot != storageEpoch) {
      start();
      return;
    }
    snapshot = ++storageEpoch;
    RuleState s = view.state;
    store
        .edit()
        .putBoolean("auto", s.automatic)
        .putLong("checked", s.checked)
        .putLong("verified", s.verified)
        .putLong("version", s.floor)
        .putString("digest", s.digest)
        .putString("result", s.result.name())
        .putString("current", s.current == null ? null : s.current.encoded)
        .putString("previous", s.previous == null ? null : s.previous.encoded)
        .apply();
  }

  void start() {
    running = true;
    if (snapshot != storageEpoch) {
      cancel();
      loaded = false;
      view.state = new RuleState();
      snapshot = storageEpoch;
    }
    if (loaded) {
      tick();
      return;
    }
    view.loading = true;
    cache.start(
        request -> RuleState.load(store.getAll(), System.currentTimeMillis()),
        restored -> {
          if (snapshot != storageEpoch) {
            start();
            return;
          }
          if (restored == null) {
            ui.postDelayed(this::start, 5000);
            return;
          }
          view.state = restored;
          view.loading = false;
          loaded = true;
          tick();
          refresh.run();
        });
  }

  void stop() {
    running = false;
    ui.removeCallbacksAndMessages(null);
    cache.cancel();
    cancel();
    view.confirm = false;
  }

  // Platform DNS and multiple connection attempts can outlive a socket timeout.
  private final Runnable deadline = this::timeout;

  private void timeout() {
    if (!view.checking) return;
    network.cancel();
    complete(null);
  }

  private void cancel() {
    ui.removeCallbacks(deadline);
    network.cancel();
    view.checking = false;
  }

  private void tick() {
    if (!running || !loaded) return;
    long now = System.currentTimeMillis();
    RuleState state = view.state;
    LiveRules before = state.active();
    state.expire(now);
    boolean changed = before != state.active();
    if (changed) save();
    if (state.due(now) && !view.checking) {
      check();
      changed = true;
    }
    ui.removeCallbacks(timer);
    ui.postDelayed(timer, Math.min(60000, Math.max(1, state.active().expires - now)));
    if (changed) refresh.run();
  }

  void discovery(boolean success) {
    view.state.discovery(success);
    if (!success) tick();
  }

  void input() {
    LiveSettings.Action action = view.action;
    view.action = LiveSettings.Action.NONE;
    if (!running || !loaded) return;
    switch (action) {
      case CHECK:
        if (!view.checking) check();
        return;
      case RESET:
        cancel();
        view.state.reset();
        break;
      case DISABLE:
        cancel();
        view.state.automatic = false;
        break;
      case ENABLE:
        if (view.state.automatic) return;
        view.state.automatic = true;
        if (!view.checking) check();
        break;
      default:
        return;
    }
    save();
  }

  private void check() {
    long floor = view.state.floor;
    String digest = view.state.digest;
    view.checking = true;
    ui.postDelayed(deadline, 12000);
    network.start(request -> RuleFeed.fetch(request, floor, digest), this::complete);
  }

  private void complete(RuleFeed response) {
    ui.removeCallbacks(deadline);
    view.checking = false;
    view.state.finish(
        response == null ? null : response.file,
        response != null && response.rejected,
        System.currentTimeMillis());
    save();
    tick();
    refresh.run();
  }
}
