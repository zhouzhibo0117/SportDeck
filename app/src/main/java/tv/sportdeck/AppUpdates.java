package tv.sportdeck;

import static tv.sportdeck.UpdateState.Phase.*;

import android.app.Activity;
import android.content.pm.*;
import android.os.*;
import java.io.*;
import java.util.concurrent.*;

/**
 * Activity owner of the manual update. Network, hashing and session writes run off the UI thread.
 */
final class AppUpdates implements TvInstaller.Result {
  private final Activity activity;
  private final About about;
  private final UpdateState state;
  private final Runnable refresh;
  private final Handler main = new Handler(Looper.getMainLooper());
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private final TvInstaller installer;
  private boolean resumed, waiting;
  private int generation;
  private UpdateFeed request;
  private UpdateLan receiver;

  AppUpdates(Activity activity, About about, Runnable refresh) {
    this.activity = activity;
    this.about = about;
    this.state = about.update;
    this.refresh = refresh;
    installer = new TvInstaller(activity, this);
  }

  @Override
  public boolean visible() {
    return resumed
        && !activity.isFinishing()
        && about.topic() == About.Topic.HELP
        && state.active(generation);
  }

  private boolean visible(int id) {
    return generation == id && visible();
  }

  @Override
  public void finish(UpdateState.Phase phase) {
    state.set(generation, phase);
    if (visible()) refresh.run();
  }

  void input() {
    if (state.active(generation)) return;
    stop();
    generation = state.generation();
    if (!visible()) return;
    if (state.phase() == CHECKING || state.phase() == LISTENING) start(generation, null);
    else if (state.phase() == DOWNLOADING) {
      try {
        if (installer.permitted()) start(generation, state.release());
        else {
          waiting = true;
          state.set(generation, PERMISSION);
          installer.settings();
        }
      } catch (RuntimeException unsupported) {
        waiting = false;
        finish(BLOCKED);
      }
    }
  }

  void resume() {
    resumed = true;
    if (waiting && visible()) {
      waiting = false;
      try {
        if (installer.permitted()) {
          state.set(generation, DOWNLOADING);
          start(generation, state.release());
        } else finish(BLOCKED);
      } catch (RuntimeException blocked) {
        finish(BLOCKED);
      }
    } else if (visible() && state.installing()) {
      observeInstallation(generation);
    }
  }

  private void observeInstallation(int id) {
    if (!visible(id) || !state.installing()) return;
    if (installer.prompted()) finish(APPLYING);
    main.removeCallbacks(watch);
    watched = id;
    main.postDelayed(watch, 4000);
  }

  private int watched;
  private final Runnable watch = this::checkSession;

  private void checkSession() {
    if (!visible(watched) || !state.installing()) return;
    // Some system installers return from Back without a terminal broadcast.
    // Time alone cannot distinguish this from a slow system verification.
    if (installer.pendingInSystem()) main.postDelayed(watch, 4000);
    else {
      boolean prompted = installer.prompted();
      installer.close();
      finish(prompted ? CANCELLED : FAILED);
    }
  }

  void pause() {
    resumed = false;
    main.removeCallbacks(watch);
    if (state.busy()) {
      state.cancel();
      stop();
    }
  }

  void destroy() {
    resumed = false;
    state.leave();
    stop();
    worker.shutdownNow();
  }

  private final Runnable pairingTick =
      new Runnable() {
        @Override
        public void run() {
          if (!visible() || state.phase() != LISTENING) return;
          refresh.run();
          if (state.secondsLeft() > 0) main.postDelayed(this, 1000);
        }
      };

  private void stop() {
    main.removeCallbacks(pairingTick);
    main.removeCallbacks(watch);
    if (request != null) request.cancel();
    request = null;
    if (receiver != null) {
      UpdateLan old = receiver;
      receiver = null;
      new Thread(old::close, "UpdateLanStop").start();
    }
    waiting = false;
    installer.close();
  }

  private void start(int id, AppRelease item) {
    UpdateFeed task = new UpdateFeed();
    request = task;
    UpdateLan local = state.phase() == LISTENING ? new UpdateLan() : null;
    receiver = local;
    worker.execute(
        () -> {
          try {
            if (local != null) receive(id, task, local);
            else if (item == null) check(id, task);
            else download(id, task, item);
          } catch (UpdateFeed.Invalid | PackageManager.NameNotFoundException invalid) {
            post(id, INVALID);
          } catch (UpdateChannel.Pending syncing) {
            post(id, SYNCING);
          } catch (NoSpace full) {
            post(id, SPACE);
          } catch (IOException error) {
            post(id, local == null ? OFFLINE : LAN_RETRY);
          } catch (SecurityException denied) {
            post(id, BLOCKED);
          } catch (RuntimeException failed) {
            post(id, FAILED);
          }
        });
  }

  private void check(int id, UpdateFeed task)
      throws IOException, PackageManager.NameNotFoundException {
    String pkg = activity.getPackageName();
    PackageInfo current = activity.getPackageManager().getPackageInfo(pkg, 0);
    long code = Build.VERSION.SDK_INT >= 28 ? current.getLongVersionCode() : current.versionCode;
    UpdateRoutes.Result answer = task.lookup();
    main.post(
        () -> {
          if (!visible(id)) return;
          state.checked(id, answer.release, pkg, code, Build.VERSION.SDK_INT, answer.confirmed);
          refresh.run();
        });
  }

  private void post(int id, UpdateState.Phase phase) {
    main.post(
        () -> {
          if (visible(id)) finish(phase);
        });
  }

  private static class NoSpace extends IOException {}

  private File cache(AppRelease item) throws IOException {
    File dir = activity.getCacheDir();
    if (dir == null) throw new NoSpace();
    File cache = new File(dir, "app-updates");
    if (!cache.isDirectory() && !cache.mkdir()) throw new NoSpace();
    File target = new File(cache, item.sha256 + ".apk");
    File[] files = cache.listFiles();
    if (files != null)
      for (File old : files) {
        if (!old.equals(target)
            && !old.equals(UpdateTransfer.patch(target))
            && (old.getName().endsWith(".apk") || old.getName().endsWith(".sdu"))) old.delete();
      }
    if (dir.getUsableSpace() + Math.min(item.bytes, target.length()) < 2L * item.bytes + 2097152)
      throw new NoSpace();
    return target;
  }

  private UpdateTransfer.Listener progress(int id) {
    return (pct, speed, left, delta, total) ->
        main.post(
            () -> {
              if (!visible(id)) return;
              state.transfer(id, pct, speed, left, delta, total);
              refresh.run();
            });
  }

  private void receive(int id, UpdateFeed task, UpdateLan local)
      throws IOException, PackageManager.NameNotFoundException {
    String pkg = activity.getPackageName();
    PackageInfo current = activity.getPackageManager().getPackageInfo(pkg, 0);
    long code = Build.VERSION.SDK_INT >= 28 ? current.getLongVersionCode() : current.versionCode;
    local.receive(
        task,
        new UpdateLan.Receiver() {
          @Override
          public void listening(String host, String key) {
            main.post(
                () -> {
                  if (visible(id)) {
                    state.address(id, host, key);
                    pairingTick.run();
                  }
                });
          }

          @Override
          public File accept(AppRelease item) throws IOException {
            if (!pkg.equals(item.packageName)
                || item.code <= code
                || item.sdk > Build.VERSION.SDK_INT) throw new UpdateFeed.Invalid();
            File file = cache(item);
            main.post(
                () -> {
                  if (visible(id)) {
                    state.receiving(id, item);
                    refresh.run();
                  }
                });
            return file;
          }
        },
        progress(id));
    post(id, READY);
  }

  private void download(int id, UpdateFeed task, AppRelease item)
      throws IOException, PackageManager.NameNotFoundException {
    File file = cache(item);
    boolean staged = false;
    try {
      new UpdateTransfer(task, task::open)
          .download(item, file, new File(activity.getApplicationInfo().sourceDir), progress(id));
      task.check();
      post(id, VERIFYING);
      if (!installer.verify(item, file)) throw new UpdateFeed.Invalid();
      task.check();
      int session;
      try {
        session = installer.stage(file, item, task);
        staged = true;
      } catch (UpdateFeed.Invalid bad) {
        throw bad;
      } catch (IOException problem) {
        post(id, file.getUsableSpace() < item.bytes ? SPACE : FAILED);
        return;
      }
      main.post(
          () -> {
            if (!visible(id)) {
              installer.discard(session);
              return;
            }
            finish(INSTALLING);
            installer.install(session);
            observeInstallation(id);
          });
    } catch (UpdateFeed.Invalid bad) {
      file.delete();
      throw bad;
    } finally {
      if (staged) file.delete();
    }
  }
}
