package tv.sportdeck;

import static tv.sportdeck.UpdateState.Phase.*;

import java.util.Locale;

/** One user request per generation. Leaving the page invalidates pending callbacks. */
final class UpdateState {
  enum Phase {
    IDLE("应用更新", "App updates"),
    CHECKING("正在检查更新…", "Checking for updates…"),
    CURRENT("已是最新版本", "Up to date"),
    SNAPSHOT("暂时无法确认最新版本", "Latest version unconfirmed"),
    LISTENING("从电脑接收", "Receive from computer"),
    LAN_RETRY("局域网接收已中断", "LAN transfer stopped"),
    RECEIVING("正在接收", "Receiving"),
    READY("安装包已就绪", "Ready to install"),
    PAUSED("下载已暂停", "Download paused"),
    AHEAD("本机版本较新", "Newer version installed"),
    AVAILABLE("发现新版本", "Update available"),
    PERMISSION("允许安装应用", "Allow app installs"),
    DOWNLOADING("正在下载", "Downloading"),
    VERIFYING("正在校验安装包…", "Verifying package…"),
    APPLYING("正在安装更新…", "Installing update…"),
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
  private int progress, transferSize;
  private long speed;
  private int eta;
  private boolean delta;
  private long expires;
  private String address = "", pin = "";

  boolean canReceive() {
    return !isolated
        && !busy()
        && phase != PERMISSION
        && !installing()
        && phase != DONE
        && phase != READY;
  }

  void listen() {
    if (!canReceive()) return;
    leave();
    phase = LISTENING;
  }

  void address(int id, String host, String key) {
    if (active(id) && phase == LISTENING) {
      expires = System.nanoTime() + UpdateLan.WINDOW_SECONDS * 1_000_000_000L;
      address = host;
      pin = key;
    }
  }

  int secondsLeft() {
    if (phase != LISTENING || pin.isEmpty()) return 0;
    return (int) Math.max(0, (expires - System.nanoTime() + 999_999_999L) / 1_000_000_000L);
  }

  String pairingCode() {
    return secondsLeft() > 0 ? pin : "";
  }

  void receiving(int id, AppRelease next) {
    if (active(id) && phase == LISTENING) {
      release = next;
      phase = RECEIVING;
      address = pin = "";
    }
  }

  void transfer(int id, int pct, long rate, int seconds, boolean compact, int total) {
    if (!active(id) || (phase != DOWNLOADING && phase != RECEIVING)) return;
    progress = Math.max(0, Math.min(100, pct));
    speed = rate;
    eta = seconds;
    delta = compact;
    transferSize = total;
  }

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

  boolean installing() {
    return phase == APPLYING || phase == INSTALLING;
  }

  boolean busy() {
    return phase == LISTENING
        || phase == RECEIVING
        || phase == CHECKING
        || phase == DOWNLOADING
        || phase == VERIFYING;
  }

  boolean active(int id) {
    return generation == id;
  }

  void leave() {
    generation++;
    phase = IDLE;
    release = null;
    speed = 0;
    eta = -1;
    delta = false;
    transferSize = 0;
    address = pin = "";
    progress = 0;
  }

  void cancel() {
    if (phase == DOWNLOADING) {
      generation++;
      phase = PAUSED;
      speed = 0;
      eta = -1;

    } else if (busy()) {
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
    if (installing() || phase == PERMISSION || phase == DONE) return;
    if (phase == LAN_RETRY) {
      listen();
      return;
    }
    if (phase == AVAILABLE
        || phase == PAUSED
        || phase == READY
        || (phase == OFFLINE && release != null)) {
      generation++;
      speed = 0;
      eta = -1;
      phase = DOWNLOADING;
    } else {
      leave();
      phase = CHECKING;
    }
  }

  void checked(int id, AppRelease next, String pkg, long installed, int sdk) {
    checked(id, next, pkg, installed, sdk, true);
  }

  void checked(int id, AppRelease next, String pkg, long installed, int sdk, boolean confirmed) {
    if (!active(id) || phase != CHECKING) return;
    if (next == null || !next.packageName.equals(pkg) || installed < 1) {
      phase = INVALID;
      return;
    }
    release = next;
    if (!confirmed && next.code <= installed) phase = SNAPSHOT;
    else if (next.code < installed) phase = AHEAD;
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
    if (phase == DOWNLOADING) return d.tr("暂停下载", "Pause download");
    if (phase == LAN_RETRY) return d.tr("重新接收", "Receive again");
    if (phase == READY) return d.tr("确认安装", "Install update");
    if (phase == PAUSED || (phase == OFFLINE && release != null))
      return d.tr("继续下载", "Resume download");
    if (busy()) return d.tr("取消", "Cancel");
    if (phase == AVAILABLE) return d.tr("下载并安装", "Download & install");
    if (installing() || phase == PERMISSION || phase == DONE) return "";
    return d.tr("检查应用更新", "Check for updates");
  }

  boolean error() {
    switch (phase) {
      case LAN_RETRY:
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
    if (phase == RECEIVING || phase == PAUSED || phase == DOWNLOADING)
      return title + "   " + progress + "%";
    if (phase == AVAILABLE) return title + "   " + release.name;
    return title;
  }

  String detail(Deck d) {
    if (isolated) return d.tr("测试版独立安装，保留正式版及其数据。", "Beta and the stable app keep separate data.");
    switch (phase) {
      case LAN_RETRY:
        return release == null
            ? d.tr("检查两台设备是否在同一局域网", "Connect both devices to the same LAN")
            : d.tr("重新配对可继续传输", "Pair again to resume");
      case SNAPSHOT:
        return d.tr("公开版 ", "Public release ") + release.name;
      case LISTENING:
        return address.isEmpty() ? d.tr("正在连接局域网…", "Connecting to LAN…") : address;
      case PAUSED:
      case DOWNLOADING:
        if (delta)
          return "SportDeck "
              + release.name
              + d.tr("   ·   增量更新  ", "   ·   Delta  ")
              + size(transferSize);
        return "SportDeck " + release.name + "   ·   " + size();
      case RECEIVING:
      case READY:
        return "SportDeck " + release.name + "   ·   " + size();
      case AVAILABLE:
        return d.tr("完整包 ", "Full APK ")
            + size()
            + d.tr("   ·   优先增量更新", "   ·   Delta if available");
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
      case VERIFYING:
      case APPLYING:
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
    if (phase == LISTENING)
      return pairingCode().isEmpty()
          ? ""
          : d.tr("配对码  ", "Code  ")
              + pin
              + d.tr("   ·   剩余 ", "   ·   ")
              + secondsLeft()
              + d.tr(" 秒", " s left");
    if (phase == LAN_RETRY) return d.tr("按返回键退出", "Press Back to exit");
    if (phase == PAUSED) return d.tr("可继续下载", "Resume when ready");
    if (phase == READY) return d.tr("请在电视上确认安装", "Confirm the installation on TV");
    if (phase == DOWNLOADING || phase == RECEIVING) {
      if (speed <= 0)
        return progress == 100 ? d.tr("正在校验…", "Verifying…") : d.tr("正在连接…", "Connecting…");
      String rate =
          speed < 1048576
              ? String.format(Locale.ROOT, "%.1f KiB/s", speed / 1024.0)
              : String.format(Locale.ROOT, "%.1f MiB/s", speed / 1048576.0);
      if (eta < 1) return rate;
      String duration = eta < 60 ? eta + d.tr(" 秒", " s") : ((eta + 59) / 60) + d.tr(" 分钟", " min");
      return rate + d.tr("   ·   约剩 ", "   ·   About ") + duration + d.tr("", " left");
    }
    return d.tr("应用版本  ", "Installed  ") + d.about.version();
  }

  private String size() {
    return size(release.bytes);
  }

  private static String size(int bytes) {
    return bytes < 1048576
        ? (bytes + 1023) / 1024 + " KiB"
        : String.format(Locale.ROOT, "%.1f MiB", bytes / 1048576.0);
  }
}
