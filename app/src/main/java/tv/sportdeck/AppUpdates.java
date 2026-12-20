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
    if (state.phase() == CHECKING) start(generation, null);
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
    } else if (visible() && installer.prompted()) {
      // Some TV installers return without a terminal broadcast after Back.
      int id = generation;
      main.postDelayed(
          () -> {
            if (visible(id) && state.phase() == INSTALLING && installer.prompted()) {
              installer.close();
              finish(CANCELLED);
            }
          },
          5000);
    }
  }

  void pause() {
    resumed = false;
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

  private void stop() {
    if (request != null) request.cancel();
    request = null;
    waiting = false;
    installer.close();
  }

  private void start(int id, AppRelease item) {
    UpdateFeed task = new UpdateFeed();
    request = task;
    worker.execute(
        () -> {
          try {
            if (item == null) check(id, task);
            else download(id, task, item);
          } catch (UpdateFeed.Invalid | PackageManager.NameNotFoundException invalid) {
            post(id, INVALID);
          } catch (UpdateChannel.Pending syncing) {
            post(id, SYNCING);
          } catch (IOException error) {
            post(id, OFFLINE);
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
    AppRelease item = task.latest();
    main.post(
        () -> {
          if (!visible(id)) return;
          state.checked(id, item, pkg, code, Build.VERSION.SDK_INT);
          refresh.run();
        });
  }

  private void post(int id, UpdateState.Phase phase) {
    main.post(
        () -> {
          if (visible(id)) finish(phase);
        });
  }

  private void download(int id, UpdateFeed task, AppRelease item)
      throws IOException, PackageManager.NameNotFoundException {
    File dir = activity.getCacheDir();
    if (dir == null || dir.getUsableSpace() < item.bytes * 2L + 2097152) {
      post(id, SPACE);
      return;
    }
    File cache = new File(dir, "app-updates");
    if (!cache.isDirectory() && !cache.mkdir()) {
      post(id, SPACE);
      return;
    }
    File[] old = cache.listFiles();
    if (old != null)
      for (File stale : old)
        if (stale.getName().endsWith(".apk")
            && stale.lastModified() < System.currentTimeMillis() - 600000) stale.delete();
    File file = File.createTempFile("sportdeck-", ".apk", cache);
    try {
      task.download(
          item,
          file,
          value ->
              main.post(
                  () -> {
                    if (visible(id) && state.phase() == DOWNLOADING) {
                      state.percent(id, value);
                      refresh.run();
                    }
                  }));
      task.check();
      post(id, VERIFYING);
      if (!installer.verify(item, file)) throw new UpdateFeed.Invalid();
      task.check();
      int session;
      try {
        session = installer.stage(file, item, task);
      } catch (UpdateFeed.Invalid bad) {
        throw bad;
      } catch (IOException problem) {
        post(id, dir.getUsableSpace() < item.bytes ? SPACE : FAILED);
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
            main.postDelayed(
                () -> {
                  if (visible(id) && state.phase() == INSTALLING && !installer.prompted()) {
                    installer.close();
                    finish(FAILED);
                  }
                },
                30000);
          });
    } finally {
      file.delete();
    }
  }
}
