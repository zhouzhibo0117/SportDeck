package tv.sportdeck;

final class EventNames {
  static String event(String type, boolean en) {
    if (en) return type;
    switch (type) {
      case "Goal":
        return "进球";
      case "Goal - Header":
        return "头球破门";
      case "Goal - Free-kick":
      case "Goal - Free Kick":
        return "任意球破门";
      case "Goal - Volley":
        return "凌空破门";
      case "Goal - Penalty":
        return "点球命中";
      case "Shot On Target":
        return "射正";
      case "Shot Off Target":
        return "射偏";
      case "Shot Blocked":
        return "射门被挡";
      case "Shot Hit Woodwork":
        return "击中门框";
      case "Yellow Card":
        return "黄牌";
      case "Red Card":
        return "红牌";
      case "Second Yellow Card":
        return "两黄变红";
      case "Penalty - Scored":
        return "点球命中";
      case "Own Goal":
        return "乌龙球";
      case "Penalty - Missed":
        return "点球射失";
      case "Penalty - Saved":
        return "点球被扑";
      case "Substitution":
        return "换人";
      default:
        return type.startsWith("Goal - ") ? "进球" : type;
    }
  }
}
