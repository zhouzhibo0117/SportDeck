package tv.sportdeck;

final class EventNames {
  static boolean scored(String type) {
    return type.equals("Goal") || type.startsWith("Goal - ") || type.equals("Penalty - Scored");
  }

  static Icon mark(String type) {
    if (type.contains("Card")) return Icon.CARD;
    if (type.equals("Substitution")) return Icon.SWAP;
    if (scored(type) || type.equals("Own Goal")) return Icon.BALL;
    if (type.contains("Blocked") || type.contains("Saved")) return Icon.SHIELD;
    if (type.contains("Off Target") || type.contains("Missed")) return Icon.PASS;
    return Icon.TARGET;
  }

  static int tint(Painter p, String type) {
    if (type.contains("Red") || type.contains("Second Yellow")) return p.red;
    if (type.contains("Yellow")) return p.dark ? 0xffffd666 : 0xff885709;
    // Outcome colours are independent of the team colours on the location map.
    if (mark(type) == Icon.BALL) return GameChart.result(p, true);
    switch (type) {
      case "Shot On Target": return p.blue;
      case "Shot Off Target":
      case "Penalty - Missed": return GameChart.result(p, false);
      case "Shot Blocked":
      case "Penalty - Saved": return p.dark ? 0xffceb4ff : 0xff6432a4;
      case "Shot Hit Woodwork": return p.orange;
      default: return p.muted;
    }
  }

  static String compact(String type, boolean en) {
    if (!en) return event(type, false);
    switch (type) {
      case "Shot Off Target": return "Off target";
      case "Shot On Target": return "On target";
      case "Shot Blocked": return "Blocked";
      case "Shot Hit Woodwork": return "Woodwork";
      case "Substitution": return "Sub";
      case "Penalty - Missed": return "PK missed";
      case "Penalty - Saved": return "PK saved";
      case "Second Yellow Card": return "2nd yellow";
      default: return type.startsWith("Goal - ") ? "Goal" : type;
    }
  }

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
