package tv.sportdeck;

/** Targets describe the current game only. Never combine live totals and season snapshots. */
final class Milestone {
  private Milestone() {}

  static String[] options(boolean nba) {
    return nba
        ? new String[] {"PTS 20", "PTS 30", "PTS 40", "AST 10", "REB 10", "TD"}
        : new String[] {"G 1", "G 2", "G 3", "A 1", "SOG 3"};
  }

  static int required(String goal) {
    return "TD".equals(goal) ? 3 : Integer.parseInt(goal.substring(goal.indexOf(' ') + 1));
  }

  static int progress(boolean nba, Match.Player player, String goal) {
    try {
      if ("TD".equals(goal)) {
        int count = 0;
        for (int index : new int[] {0, 1, 2, 7, 8})
          if (Integer.parseInt(player.stats[index]) >= 10) count++;
        return count;
      }
      int i =
          goal.startsWith("REB") || goal.startsWith("A ")
              ? 1
              : goal.startsWith("AST") ? 2 : goal.startsWith("SOG") ? 3 : 0;
      return Integer.parseInt(player.stats[i]);
    } catch (IndexOutOfBoundsException | NumberFormatException ignored) {
      return -1;
    }
  }

  static String label(String target, boolean en) {
    if (target.equals("TD")) return en ? "Triple-double" : "三双";
    if (en) return target;
    String[] words = target.split(" ");
    switch (words[0]) {
      case "PTS":
        return words[1] + " 分";
      case "AST":
      case "A":
        return words[1] + " 助攻";
      case "REB":
        return words[1] + " 篮板";
      case "SOG":
        return words[1] + " 射正";
      default:
        return words[1] + " 球";
    }
  }
}
