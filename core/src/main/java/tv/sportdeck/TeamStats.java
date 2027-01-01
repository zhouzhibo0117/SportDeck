package tv.sportdeck;

/** The match report and player share the same metrics, labels and scoreboard order. */
final class TeamStats {
  private static final TeamStats[] BASKETBALL = {
    new TeamStats("fieldGoalPct", "投篮命中率", "FG%"),
    new TeamStats("threePointFieldGoalPct", "三分命中率", "3PT%"),
    new TeamStats("totalRebounds", "篮板", "Rebounds"),
    new TeamStats("assists", "助攻", "Assists"),
    new TeamStats("turnovers", "失误", "Turnovers"),
    new TeamStats("pointsInPaint", "内线得分", "Points in paint")
  };
  private static final TeamStats[] FOOTBALL = {
    new TeamStats("possessionPct", "控球率", "Possession"),
    new TeamStats("totalShots", "射门", "Shots"),
    new TeamStats("shotsOnTarget", "射正", "On target"),
    new TeamStats("wonCorners", "角球", "Corners"),
    new TeamStats("foulsCommitted", "犯规", "Fouls"),
    new TeamStats("accuratePasses", "成功传球", "Passes completed")
  };

  static TeamStats[] forGame(Match game) {
    return game.nba() ? BASKETBALL : FOOTBALL;
  }

  private final String key, zh, en;

  private TeamStats(String key, String zh, String en) {
    this.key = key;
    this.zh = zh;
    this.en = en;
  }

  String label(boolean english) {
    return english ? en : zh;
  }

  String value(Match game, Match.Detail detail, int slot) {
    int side = game.sideAt(slot);
    String v = detail == null ? null : detail.sides[side].stats.get(key);
    if (v == null || v.isEmpty()) v = game.team(side).stats.get(key);
    return v == null || v.isEmpty() ? "–" : v;
  }

  private static float number(String value) {
    try {
      float n = Float.parseFloat(value.replace("%", ""));
      return n >= 0 && n < Float.POSITIVE_INFINITY ? n : -1;
    } catch (NumberFormatException ignored) {
      return -1;
    }
  }

  float fraction(String value, String other) {
    float n = number(value), peer = number(other);
    if (n <= 0) return 0;
    if (key.endsWith("Pct")) return Math.min(1, n / 100);
    return peer < 0 ? 0 : n / (n + peer);
  }
}
