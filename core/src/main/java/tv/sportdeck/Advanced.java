package tv.sportdeck;

import static tv.sportdeck.Match.*;

import java.util.*;

/** Derived from the selected box score. NaN propagates missing or undefined input. */
final class Advanced {
  final double[][] values = new double[2][];
  final boolean nba;

  Advanced(Match match, Detail detail) {
    nba = match.nba();
    for (int i = 0; i < 2; i++) {
      Map<String, String> team = detail.sides[i].stats;
      if (nba) {
        double made = part(team, "fieldGoals", 0),
            attempts = part(team, "fieldGoals", 1),
            three = part(team, "threePointFieldGoals", 0),
            ft = part(team, "freeThrows", 1);
        double points = match.team(i).score,
            reb = count(team, "offensiveRebounds"),
            defensive = count(detail.sides[1 - i].stats, "defensiveRebounds");
        double lost =
            count(team, team.containsKey("totalTurnovers") ? "totalTurnovers" : "turnovers");
        samples[i][2] = fraction(reb, reb + defensive);
        samples[i][3] = fraction(ft, attempts);
        double possessions = attempts + .44 * ft - reb + lost;
        values[i] =
            new double[] {
              percent(made + .5 * three, attempts),
              percent(points, 2 * (attempts + .44 * ft)),
              percent(reb, reb + defensive),
              percent(ft, attempts),
              possessions,
              percent(points, possessions)
            };
      } else {
        double shots = count(team, "totalShots");
        samples[i][0] = fraction(count(team, "shotsOnTarget"), shots);
        samples[i][1] = fraction(match.team(i).score, shots);
        String[] fields = {"Passes", "LongBalls", "Crosses", "Tackles"};
        for (int j = 0; j < 4; j++)
          samples[i][j + 2] =
              fraction(
                  count(team, (j == 3 ? "effective" : "accurate") + fields[j]),
                  count(team, "total" + fields[j]));
        values[i] =
            new double[] {
              percent(count(team, "shotsOnTarget"), shots),
              percent(match.team(i).score, shots),
              rate(team, "accuratePasses", "totalPasses"),
              rate(team, "accurateLongBalls", "totalLongBalls"),
              rate(team, "accurateCrosses", "totalCrosses"),
              rate(team, "effectiveTackles", "totalTackles")
            };
      }
    }
  }

  /** Scoring components, in display order. Never draw a partial or unreconciled split. */
  static int[][] breakdown(Match m, Detail detail) {
    if (!m.nba() || !m.scored() || !m.key.equals(detail.key) || m.state == State.PRE) return null;
    int[][] out = new int[2][3];
    for (int i = 0; i < 2; i++) {
      Map<String, String> stats = detail.sides[m.sideAt(i)].stats;
      double fg = part(stats, "fieldGoals", 0),
          three = part(stats, "threePointFieldGoals", 0),
          ft = part(stats, "freeThrows", 0);
      if (!(fg >= three && three >= 0 && ft >= 0 && 2 * fg + three + ft == m.teamAt(i).score))
        return null;
      out[i] = new int[] {(int) (fg - three) * 2, (int) three * 3, (int) ft};
    }
    return out;
  }

  private static double percent(double n, double denominator) {
    return denominator > 0 && n >= 0 ? n * 100 / denominator : Double.NaN;
  }

  private static double rate(Map<String, String> stats, String a, String b) {
    return percent(count(stats, a), count(stats, b));
  }

  private static double count(Map<String, String> stats, String key) {
    return number(stats.get(key));
  }

  private static double number(String v) {
    if (v == null) return Double.NaN;
    try {
      int n = Integer.parseInt(v.trim());
      return n >= 0 ? n : Double.NaN;
    } catch (NumberFormatException ex) {
      return Double.NaN;
    }
  }

  private static double part(Map<String, String> stats, String category, int i) {
    String text = stats.get(category + "Made-" + category + "Attempted");
    if (text == null) return Double.NaN;
    String[] parts = text.split("[-/]");
    if (parts.length != 2 || !(number(parts[0]) <= number(parts[1]))) return Double.NaN;
    return number(parts[i]);
  }

  String display(int side, int metric) {
    double v = values[side][metric];
    return Double.isNaN(v) || v < 0
        ? "–"
        : String.format(Locale.US, "%.1f", v) + (nba && metric >= 4 ? "" : "%");
  }

  static String fraction(double a, double b) {
    return b > 0 && a >= 0 && a == (int) a && b == (int) b ? (int) a + "/" + (int) b : "";
  }

  final String[][] samples = new String[2][6];

  static String locations(Side s, boolean en) {
    int n = 0;
    for (Shot shot : s.shots) if (shot.visible()) n++;
    double total = part(s.stats, "fieldGoals", 1);
    return (en ? "Mapped shots " : "有坐标的投篮 ")
        + (total >= n && total > 0 ? fraction(n, total) : "" + n);
  }
}
