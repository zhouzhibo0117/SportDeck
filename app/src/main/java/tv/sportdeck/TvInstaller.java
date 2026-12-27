package tv.sportdeck;

import static tv.sportdeck.UpdateState.Phase.*;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import java.io.*;
import java.util.UUID;

/** Only a verified, higher version of this installed package may enter a session. */
final class TvInstaller extends BroadcastReceiver {
  interface Result {
    boolean visible();

    void finish(UpdateState.Phase result);
  }

  private final Activity activity;
  private final Result callback;
  private int pending = -1;
  private boolean listening, prompted, committed;
  private PendingIntent token;

  TvInstaller(Activity activity, Result callback) {
    this.activity = activity;
    this.callback = callback;
  }

  private PackageInstaller manager() {
    return activity.getPackageManager().getPackageInstaller();
  }

  boolean permitted() {
    return Build.VERSION.SDK_INT < 26 || activity.getPackageManager().canRequestPackageInstalls();
  }

  void settings() {
    activity.startActivity(
        new Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:" + activity.getPackageName())));
  }

  private static byte[][] signers(PackageInfo info) {
    Signature[] signatures =
        Build.VERSION.SDK_INT >= 28
            ? (info.signingInfo == null ? null : info.signingInfo.getApkContentsSigners())
            : info.signatures;
    if (signatures == null || signatures.length != 1 || signatures[0] == null) return null;
    return new byte[][] {signatures[0].toByteArray()};
  }

  private static long version(PackageInfo info) {
    return Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
  }

  boolean verify(AppRelease item, File apk) throws PackageManager.NameNotFoundException {
    int flags =
        Build.VERSION.SDK_INT >= 28
            ? PackageManager.GET_SIGNING_CERTIFICATES
            : PackageManager.GET_SIGNATURES;
    PackageManager pm = activity.getPackageManager();
    PackageInfo current = pm.getPackageInfo(activity.getPackageName(), flags);
    PackageInfo next = pm.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
    return next != null
        && current.packageName.equals(next.packageName)
        && (Build.VERSION.SDK_INT < 24
            || (next.applicationInfo != null && next.applicationInfo.minSdkVersion == item.sdk))
        && item.matches(
            next.packageName,
            version(current),
            next.versionName,
            version(next),
            signers(current),
            signers(next));
  }

  int stage(File apk, AppRelease release, UpdateFeed request) throws IOException {
    PackageInstaller.SessionParams params =
        new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
    params.setAppPackageName(activity.getPackageName());
    params.setSize(release.bytes);
    if (Build.VERSION.SDK_INT >= 31)
      params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
    int id = manager().createSession(params);
    try (PackageInstaller.Session session = manager().openSession(id);
        InputStream in = new FileInputStream(apk);
        OutputStream out = session.openWrite("base.apk", 0, release.bytes)) {
      request.copy(in, out, release.bytes, release.sha256, null);
      session.fsync(out);
      return id;
    } catch (IOException | RuntimeException failed) {
      discard(id);
      throw failed;
    }
  }

  void discard(int id) {
    if (id >= 0)
      try {
        manager().abandonSession(id);
      } catch (RuntimeException ignored) {
      }
  }

  void install(int id) {
    pending = id;
    String action = activity.getPackageName() + ".UPDATE." + UUID.randomUUID();
    IntentFilter filter = new IntentFilter(action);
    try (PackageInstaller.Session session = manager().openSession(id)) {
      if (Build.VERSION.SDK_INT >= 33)
        activity.registerReceiver(this, filter, Context.RECEIVER_NOT_EXPORTED);
      else activity.registerReceiver(this, filter);
      listening = true;
      int flags = PendingIntent.FLAG_CANCEL_CURRENT;
      if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
      token =
          PendingIntent.getBroadcast(
              activity, id, new Intent(action).setPackage(activity.getPackageName()), flags);
      session.commit(token.getIntentSender());
      committed = true;
    } catch (IOException | RuntimeException error) {
      finish(BLOCKED);
    }
  }

  boolean prompted() {
    return prompted;
  }

  boolean pendingInSystem() {
    if (pending < 0) return false;
    try {
      return manager().getSessionInfo(pending) != null;
    } catch (RuntimeException unknown) {
      return true;
    }
  }

  void close() {
    if (listening) activity.unregisterReceiver(this);
    if (token != null) token.cancel();
    token = null;
    listening = false;
    prompted = false;
    // A committed session belongs to Android, even when its confirmation activity
    // has closed. It may still be verifying the package after we regain focus.
    if (!committed) discard(pending);
    committed = false;
    pending = -1;
  }

  private void finish(UpdateState.Phase phase) {
    if (phase == DONE) pending = -1;
    close();
    callback.finish(phase);
  }

  @Override
  public void onReceive(Context context, Intent intent) {
    if (!listening || intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1) != pending) return;
    int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
    switch (status) {
      case PackageInstaller.STATUS_PENDING_USER_ACTION:
        if (prompted) return;
        if (!callback.visible()) {
          finish(CANCELLED);
          return;
        }
        try {
          Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
          if (confirm == null) {
            finish(FAILED);
            return;
          }
          prompted = true;
          activity.startActivity(confirm);
        } catch (RuntimeException unsupported) {
          finish(BLOCKED);
        }
        return;
      case PackageInstaller.STATUS_SUCCESS:
        finish(DONE);
        return;
      case PackageInstaller.STATUS_FAILURE_ABORTED:
        finish(CANCELLED);
        return;
      case PackageInstaller.STATUS_FAILURE_STORAGE:
        finish(SPACE);
        return;
      case PackageInstaller.STATUS_FAILURE_BLOCKED:
        finish(BLOCKED);
        return;
      case PackageInstaller.STATUS_FAILURE_INCOMPATIBLE:
        finish(INCOMPATIBLE);
        return;
      default:
        finish(FAILED);
    }
  }
}
