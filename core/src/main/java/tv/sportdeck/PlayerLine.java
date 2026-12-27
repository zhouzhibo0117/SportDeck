package tv.sportdeck;

/** Keep the selected leaderboard snapshot separate from the athlete's current biography. */
final class PlayerLine {
  private final Rankings.Row row;
  private final String season;
  private final boolean totals;
  private final int primary;

  private PlayerLine(Browse b, Rankings.Row row) {
    this.row = row;
    season = b.ranking.season;
    totals = b.totals;
    primary = b.metricIndex;
  }

  static PlayerLine selected(Browse b, Match.Player player) {
    if (!b.nbaPlayers()
        || b.ranking == null
        || player == null
        || player.id.isEmpty()
        || b.ranking.league != b.league
        || b.ranking.edition != b.season
        || b.ranking.metric != b.metric()) return null;
    for (Rankings.Page page : b.ranking.pages)
      for (Rankings.Row r : page.rows)
        if (r.athlete != null && player.id.equals(r.athlete.id) && r.cells.length == 6)
          return new PlayerLine(b, r);
    return null;
  }

  void draw(Painter p, Directory.Entry e, Profile bio) {
    String title =
        season
            + "  ·  "
            + (totals
                ? p.t("常规赛累计", "Regular season totals")
                : p.t("常规赛场均", "Regular season per game"));
    String[] labels = p.t("出场|得分|篮板|助攻|抢断|盖帽", "GP|PTS|REB|AST|STL|BLK").split("[|]");
    int n = e.count();
    if (n > 0) {
      p.heading(Icon.HISTORY, p.t("效力经历", "Team history"), 853, 459, 876, 31, p.ink);
      new CareerPainter(p.s, p.d, p.now, e).basketball(n > 2);
    }
    if (n > 2) {
      p.s.line(851, 788, 1792, 788, 1.5f, p.soft);
      p.heading(Icon.INSIGHTS, title, 853, 817, 932, 24, p.ink);
      for (int i = 0; i < 6; i++) {
        float x = 925 + i * 158;
        if (i > 0) p.s.line(x - 79, 851, x - 79, 922, 1.5f, p.soft);
        p.mid(row.cells[i], x, 868, 144, 37, i == primary ? p.blue : p.ink);
        p.mid(labels[i], x, 911, 144, 23, i == primary ? p.blue : p.muted);
      }
      return;
    }
    int y = n > 0 ? 709 : 567;
    p.heading(Icon.INSIGHTS, title, 853, y, 914, 28, p.ink);
    for (int i = 0; i < 6; i++) {
      float x = 925 + 158 * i;
      p.mid(row.cells[i], x, y + 78, 147, 39, i == primary ? p.blue : p.ink);
      p.mid(labels[i], x, y + 128, 147, 24, p.muted);
    }
    if (bio != null && !bio.draft.isEmpty())
      p.heading(Icon.JERSEY, p.t("选秀   ", "Draft   ") + bio.draft, 853, 899, 916, 24, p.muted);
  }
}
