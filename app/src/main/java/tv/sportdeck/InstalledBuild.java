package tv.sportdeck;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

/** Installed app and Android versions. */
final class InstalledBuild {
  private InstalledBuild() {}

  static void read(Context context, About about) {
    about.update.isolated = context.getPackageName().startsWith("tv.sportdeck.live.beta");
    about.platform = "Android " + Build.VERSION.RELEASE + "  ·  API " + Build.VERSION.SDK_INT;
    try {
      PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
      about.installed(info.versionName);
    } catch (PackageManager.NameNotFoundException ignored) {
      // The version field defaults to an em dash.
    }
  }
}
