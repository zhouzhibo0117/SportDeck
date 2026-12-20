package tv.sportdeck;

/** Live TV preferences. Each playback session snapshots the active rules. */
final class LiveSettings {
  enum Action {
    NONE,
    ENABLE,
    DISABLE,
    CHECK,
    RESET
  }

  RuleState state = new RuleState();
  boolean open, confirm, checking, loading;
  Action action = Action.NONE;

  boolean back(Deck d) {
    if (!open) return false;
    if (confirm) confirm = false;
    else {
      open = false;
      d.row = java.util.Arrays.asList(ViewerOptions.rows(d)).indexOf(ViewerOptions.SERVICE);
      d.col = 0;
    }
    return true;
  }

  String version(Deck d) {
    if (loading) return d.tr("读取中…", "Loading…");
    long version = state.active().version;
    return version == 0 ? d.tr("内置规则", "Built-in rules") : d.tr("规则版本 ", "Rules ") + "v" + version;
  }

  String status(Deck d) {
    if (loading) return d.tr("正在读取本地规则", "Loading saved rules");
    if (checking) return d.tr("正在检查规则…", "Checking rules…");
    switch (state.result) {
      case CURRENT:
        return d.tr("规则已是最新", "Rules up to date");
      case UPDATED:
        return d.tr("已更新", "Updated");
      case OFFLINE:
        return d.tr("连接失败", "Connection failed");
      case REJECTED:
        return d.tr("更新未通过验证", "Update rejected");
      case FALLBACK:
        return d.tr("已回退到可用规则", "Using fallback rules");
      case RESET:
        return d.tr("已恢复内置规则", "Built-in rules restored");
      default:
        return d.tr("等待首次检查", "Awaiting first check");
    }
  }

  String lastCheck(Deck d) {
    return state.checked == 0
        ? d.tr("尚未检查", "Not yet checked")
        : d.tr("上次尝试  ", "Last attempt  ") + Dates.format(state.checked, "yyyy-MM-dd HH:mm");
  }
}
