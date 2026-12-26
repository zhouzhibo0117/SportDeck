package tv.sportdeck;

import static tv.sportdeck.UpdateState.Phase.*;

import java.util.Locale;

/** One user request per generation. Leaving the page invalidates pending callbacks. */
final class UpdateState {
  enum Phase {
    IDLE("应用更新", "App updates"),
    CHECKING("正在检查更新…", "Checking for updates…"),
    CURRENT("已是最新版本", "Up to date"),
    AHEAD("本机版本较新", "Newer version installed"),
    AVAILABLE("发现新版本", "Update available"),
    PERMISSION("允许安装应用", "Allow app installs"),
    DOWNLOADING("正在下载", "Downloading"),
    VERIFYING("正在校验安装包…", "Verifying package…"),
    INSTALLING("请在系统中确认安装", "Confirm installation on TV"),
    CANCELLED("已取消", "Cancelled"),
    SYNCING("更新同步中", "Update syncing"),
    OFFLINE("无法连接更新服务", "Update service unavailable"),
    INVALID("更新校验失败", "Update verification failed"),
    INCOMPATIBLE("系统版本过低", "Android update required"),
    SPACE("存储空间不足", "Not enough storage"),
    BLOCKED("系统未允许安装", "Installation blocked"),
    FAILED("安装未完成", "Installation incomplete"),
    DONE("更新已安装", "Update installed");
    final String zh, en;

    Phase(String zh, String en) {
      this.zh = zh;
      this.en = en;
    }
  }

  boolean isolated;
  private Phase phase = IDLE;
  private int generation;
  private AppRelease release;
  private int progress;

  Phase phase() {
    return phase;
  }

  int generation() {
    return generation;
  }

  AppRelease release() {
    return release;
  }

  int progress() {
    return progress;
  }

  boolean busy() {
    return phase == CHECKING || phase == DOWNLOADING || phase == VERIFYING;
  }

  boolean active(int id) {
    return generation == id;
  }

  void leave() {
    generation++;
    phase = IDLE;
    release = null;
    progress = 0;
  }

  void cancel() {
    if (busy()) {
      leave();
      phase = CANCELLED;
    }
  }

  void press() {
    if (isolated) return;
    if (busy()) {
      cancel();
      return;
    }
    if (phase == INSTALLING || phase == PERMISSION || phase == DONE) return;
    if (phase == AVAILABLE) {
      generation++;
      progress = 0;
      phase = DOWNLOADING;
    } else {
      leave();
      phase = CHECKING;
    }
  }

  void checked(int id, AppRelease next, String pkg, long installed, int sdk) {
    if (!active(id) || phase != CHECKING) return;
    if (next == null || !next.packageName.equals(pkg) || installed < 1) {
      phase = INVALID;
      return;
    }
    release = next;
    if (next.code < installed) phase = AHEAD;
    else if (next.code == installed) phase = CURRENT;
    else phase = next.sdk > sdk ? INCOMPATIBLE : AVAILABLE;
  }

  void set(int id, Phase next) {
    if (active(id)) phase = next;
  }

  void percent(int id, int value) {
    if (active(id) && phase == DOWNLOADING && value > progress && value <= 100) progress = value;
  }

  String command(Deck d) {
    if (isolated) return "";
    if (busy()) return d.tr("取消", "Cancel");
    if (phase == AVAILABLE) return d.tr("下载并安装", "Download & install");
    if (phase == INSTALLING || phase == PERMISSION || phase == DONE) return "";
    return d.tr("检查应用更新", "Check for updates");
  }

  boolean error() {
    switch (phase) {
      case INVALID:
      case OFFLINE:
      case BLOCKED:
      case FAILED:
      case SPACE:
      case INCOMPATIBLE:
        return true;
      default:
        return false;
    }
  }

  Icon icon() {
    if (error()) return Icon.WARNING;
    if (phase == CURRENT || phase == DONE) return Icon.CHECK;
    if (phase == VERIFYING || phase == PERMISSION) return Icon.SHIELD;
    return Icon.PACKAGE;
  }

  String title(Deck d) {
    if (isolated) return "SportDeck Beta  " + d.about.version();
    String title = d.tr(phase.zh, phase.en);
    if (phase == DOWNLOADING) return title + "   " + progress + "%";
    if (phase == AVAILABLE) return title + "   " + release.name;
    return title;
  }

  String detail(Deck d) {
    if (isolated) return d.tr("测试版独立安装，保留正式版及其数据。", "Beta and the stable app keep separate data.");
    switch (phase) {
      case AVAILABLE:
        return size() + "   ·   " + d.tr("系统确认后安装", "Confirm on TV to install");
      case CURRENT:
      case AHEAD:
        return d.tr("公开版 ", "Public release ") + release.name;
      case INCOMPATIBLE:
        return d.tr("最低要求 ", "Requires ") + "Android API " + release.sdk;
      case SPACE:
        return d.tr("清理存储空间后重试", "Free up space and try again");
      case INVALID:
        return d.tr("请重新检查更新", "Check again before installing");
      case SYNCING:
        return d.tr("请稍后重试", "Try again shortly");
      case OFFLINE:
        return d.tr("检查网络后重试", "Check the connection and try again");
      case FAILED:
        return d.tr("请重试或手动安装 APK", "Retry or install the APK manually");
      case BLOCKED:
        return d.tr("请检查系统安装权限", "Check app install permissions");
      case PERMISSION:
        return d.tr("在系统设置中允许 SportDeck 安装应用", "Allow SportDeck in system settings");
      case DOWNLOADING:
      case VERIFYING:
      case INSTALLING:
        return "SportDeck " + release.name + "   ·   " + size();
      case DONE:
        return d.tr("重新打开 SportDeck", "Reopen SportDeck");
      default:
        return d.tr("正式版   ·   手动检查", "Stable releases   ·   Manual check");
    }
  }

  String note(Deck d) {
    if (isolated) return d.tr("仅通过 Beta 安装包更新", "Update using a Beta APK");
    if (phase == AVAILABLE) return d.tr(release.zh, release.en);
    if (phase == DOWNLOADING) return "";
    return d.tr("应用版本  ", "Installed  ") + d.about.version();
  }

  private String size() {
    return release.bytes < 1048576
        ? (release.bytes + 1023) / 1024 + " KiB"
        : String.format(Locale.ROOT, "%.1f MiB", release.bytes / 1048576.0);
  }
}
