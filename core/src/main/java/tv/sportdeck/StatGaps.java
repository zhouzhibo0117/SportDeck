package tv.sportdeck;

import static tv.sportdeck.Rankings.*;

import java.math.BigDecimal;

/** Differences between published values in the same table. */
final class StatGaps {
  private final Metric metric;
  private final BigDecimal[] deltas;
  private final int primary;

  private StatGaps(Metric metric, BigDecimal[] deltas, int primary) {
    this.metric = metric;
    this.deltas = deltas;
    this.primary = primary;
  }

  static StatGaps compare(PlayerCompare.Pair p, Rankings table) {
    if (!p.matches(table) || p.a.league != p.b.league || p.a.player.id.isEmpty() || p.b.player.id.isEmpty()
        || p.a.player.id.equals(p.b.player.id)
        || p.metric == Metric.TABLE) return null;
    Row a = p.row(table, p.a), b = p.row(table, p.b);
    if (a == null || b == null) return null;
    boolean nba = table.league.basketball();
    int index = nba ? Metric.forLeague(table.league).indexOf(p.metric.average()) : 1;
    if (index < 1 || (!nba && p.metric != Metric.GOALS && p.metric != Metric.ASSISTS)) return null;
    BigDecimal[] delta = new BigDecimal[nba ? 6 : 2];
    for (int i = 0; i < delta.length; i++) {
      String first = a.value(i, false), second = b.value(i, false);
      boolean integral = !nba || i == 0 || p.metric.isTotal();
      String format = integral ? "[0-9]{1,7}" : "[0-9]{1,5}(\\.[0-9]{1,3})?";
      if (!first.matches(format) || !second.matches(format)) return null;
      BigDecimal l = new BigDecimal(first), r = new BigDecimal(second);
      if (i == 0 && (l.signum() == 0 || r.signum() == 0)) return null;
      delta[i] = l.subtract(r);
    }
    return new StatGaps(p.metric, delta, index);
  }

  String delta(int index) {
    BigDecimal amount = deltas[index];
    if (amount.signum() == 0) return "=";
    return (amount.signum() > 0 ? "← " : "→ ") + amount.abs().stripTrailingZeros().toPlainString();
  }

  String note(boolean left, boolean en) {
    boolean nba = deltas.length == 6;
    String[] names =
        (nba ? en ? "|PTS|REB|AST|STL|BLK" : "|得分|篮板|助攻|抢断|盖帽"
             : metric == Metric.GOALS ? en ? "|Goals" : "|进球" : en ? "|Assists" : "|助攻")
            .split("\\|");
    StringBuilder result = new StringBuilder();
    // Lead with the chosen category, then up to two further advantages. Keep signs explicit.
    int shown = 0;
    for (int n = 0; n < deltas.length && shown < 3; n++) {
      if (n == primary) continue;
      int i = n == 0 ? primary : n;
      BigDecimal value = left ? deltas[i] : deltas[i].negate();
      if (n > 0 && value.signum() <= 0) continue;
      if (shown++ > 0) result.append("   ·   ");
      result.append(names[i]).append(' ');
      if (value.signum() == 0) result.append(en ? "tied" : "持平");
      else result.append(value.signum() > 0 ? "+" : "−")
          .append(value.abs().stripTrailingZeros().toPlainString());
    }
    return result.toString();
  }

  /** Only compare a complete two-sided field goal map. A filtered map has a different scope. */
  static String shots(Match m, Match.Detail detail, boolean en) {
    int[] makes = new int[2], attempts = new int[2];
    for (int i = 0; i < 2; i++) {
      Match.Side side = detail.sides[m.sideAt(i)];
      // Excluded heaves do not invalidate a map that reconciles exactly to the box score.
      if (side.missingLocations > 0) return "";
      for (Match.Shot shot : side.shots) {
        if (!shot.visible()) continue;
        attempts[i]++;
        if (shot.made) makes[i]++;
      }
      if (attempts[i] == 0 || attempts[i] != Advanced.part(side.stats, "fieldGoals", 1)
          || makes[i] != Advanced.part(side.stats, "fieldGoals", 0)) return "";
    }
    int diff = attempts[0] - attempts[1];
    if (makes[0] != makes[1] || diff == 0) return "";
    String team = m.teamAt(diff > 0 ? 0 : 1).name(en);
    if (team.isEmpty()) return "";
    return en
        ? "Both made " + makes[0] + "   ·   " + team + " attempted " + Math.abs(diff) + " more"
        : "两队均命中 " + makes[0] + " 球   ·   " + team + " 多出手 " + Math.abs(diff) + " 次";
  }
}
