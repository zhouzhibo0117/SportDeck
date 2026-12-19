package tv.sportdeck;

import java.util.*;

/** ESPN roles in pitch order, facing right. A roster can be re-ordered by substitutions. */
final class Formation {
  private Formation() {}

  private static String formation(String name) {
    switch (name) {
      case "4-2-3-1":
        return "G|LB CD-L CD-R RB|LM RM|AM-L AM AM-R|F";
      case "4-3-3":
        return "G|LB CD-L CD-R RB|LM CM RM|LF F RF";
      case "4-4-2":
        return "G|LB CD-L CD-R RB|LM CM-L CM-R RM|CF-L CF-R";
      case "5-3-2":
        return "G|LB CD-L CD CD-R RB|CM-L CM CM-R|CF-L CF-R";
      case "3-5-2":
        return "G|CD-L CD CD-R|LM CM-L AM CM-R RM|CF-L CF-R";
      case "3-1-4-2":
        return "G|CD-L CD CD-R|SW|LM CM-L CM-R RM|CF-L CF-R";
      case "3-5-1-1":
        return "G|CD-L CD CD-R|LM CM-L AM CM-R RM|RCF|F";
      case "3-4-2-1":
        return "G|CD-L CD CD-R|LM CM-L CM-R RM|CF-L CF-R|F";
      default:
        return null;
    }
  }

  /** Return null if there is no unambiguous mapping. The UI then shows the actual roster. */
  static int[][] positions(Match.Side side) {
    String spec = formation(side.formation);
    if (spec == null || side.starters.size() != 11) return null;
    Map<String, Integer> byRole = new HashMap<>();
    for (int i = 0; i < side.starters.size(); i++) {
      if (byRole.put(side.starters.get(i).position, i) != null) return null;
    }
    String[] lines = spec.split("[|]");
    int[][] result = new int[lines.length][];
    for (int i = 0; i < lines.length; i++) {
      String[] roles = lines[i].split(" ");
      result[i] = new int[roles.length];
      for (int j = 0; j < roles.length; j++) {
        Integer index = byRole.remove(roles[j]);
        if (index == null) return null;
        result[i][j] = index;
      }
    }
    return byRole.isEmpty() ? result : null;
  }
}
