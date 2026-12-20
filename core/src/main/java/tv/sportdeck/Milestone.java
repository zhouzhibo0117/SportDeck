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

  static String gap(Match.Player player, String option, boolean nba, boolean en) {
    if (player == null) return "—";
    int n = progress(nba, player, option);
    if (n < 0) return "—";
    if (n >= required(option)) return en ? "Reached" : "已达成";
    if (!option.equals("TD")) return n + " / " + required(option);
    StringBuilder out = new StringBuilder();
    int i = 0;
    for (int j : new int[] {0, 1, 2, 7, 8}) {
      int gap = 10 - Integer.parseInt(player.stats[j]);
      if (gap > 0)
        out.append(
                (en
                        ? new String[] {"P", "R", "A", "S", "B"}
                        : new String[] {"分", "板", "助", "断", "帽"})
                    [i])
            .append(gap)
            .append(" ");
      i++;
    }
    return (en ? "Need " : "差 ") + out;
  }
}
