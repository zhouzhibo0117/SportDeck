package tv.sportdeck;

import static tv.sportdeck.Surface.CENTER;

/** Both players share labels and baselines. An absent value never receives a bar. */
final class ComparisonPanel extends Painter {
  ComparisonPanel(Surface surface, Deck deck, long now) {
    super(surface, deck, now);
  }

  private void head(Subject who, Rankings.Row row, int x, int accent) {
    disc(x, 432, 63, blend(card, accent, .13f));
    ViewerType.player(this, who.league, who.player, x, 432, 122);
    if (row != null && row.team != null && !row.team.id.isEmpty())
      badgeBesidePortrait(row.team, x, 432, 63, 45);
    playerLabel(who.player.en, x, 531, 282, 27, CENTER);
  }

  private static float number(String value) {
    try {
      float n = Float.parseFloat(value);
      if (!Float.isNaN(n) && !Float.isInfinite(n) && n >= 0) return n;
    } catch (NumberFormatException ignored) {
    }
    return -1;
  }

  private void measure(String name, String a, String b, float y) {
    float left = number(a), right = number(b);
    boolean valid = left >= 0 && right >= 0;
    if (valid && Math.max(left, right) > 0) {
      float unit = 178 / Math.max(left, right);
      if (left > 0) s.box(321 - left * unit, y + 17, left * unit, 5, 2, GameChart.team(this, 0));
      if (right > 0) s.box(505, y + 17, right * unit, 5, 2, GameChart.team(this, 1));
    }
    mid(name, 413, y, 171, 24, muted);
    mid(a, 230, y - 3, 195, 29, valid && left > right ? GameChart.team(this, 0) : ink);
    mid(b, 596, y - 3, 195, 29, valid && right > left ? GameChart.team(this, 1) : ink);
  }

  void draw(Studio.Screen screen) {
    PlayerCompare.Pair p = (PlayerCompare.Pair) screen.query;
    Rankings table = screen.data == null ? null : screen.data.table;
    Rankings.Row a = p.row(table, p.a), b = p.row(table, p.b);
    head(p.a, a, 244, GameChart.team(this, 0));
    head(p.b, b, 582, GameChart.team(this, 1));
    mid("VS", 413, 433, 77, 28, muted);
    s.line(123, 578, 703, 578, 2, soft);
    String[] labels =
        p.a.league.basketball()
            ? t("出场|得分|篮板|助攻|抢断|盖帽", "GP|PTS|REB|AST|STL|BLK").split("[|]")
            : new String[] {t("出场", "GP"), p.metric.title(en, p.a.league)};
    for (int i = 0; i < labels.length; i++) {
      String l = a == null ? "–" : a.value(i, false), r = b == null ? "–" : b.value(i, false);
      measure(labels[i], l, r, labels.length == 6 ? 614 + i * 52 : 667 + i * 101);
    }
    if (labels.length < 6)
      mid(t("同一赛事 · 赛季累计", "Same competition · Season totals"), 413, 864, 554, 24, muted);
  }
}
