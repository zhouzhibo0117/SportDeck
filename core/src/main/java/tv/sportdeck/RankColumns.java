package tv.sportdeck;

import java.util.*;

/** Immutable display order for a whole response. A filter or page turn cannot resize a name. */
final class RankColumns {
  private final int[] fields;
  final int primary;

  RankColumns(Rankings data, boolean expanded) {
    boolean nba = data.league.basketball();
    boolean teams = data.metric == Rankings.Metric.TABLE;
    int sorted =
        teams
            ? (nba ? 2 : 7)
            : nba ? Rankings.Metric.forLeague(data.league).indexOf(data.metric.average()) : 1;
    int n = teams ? 8 : nba ? 6 : 2;
    // Standings can arrive as name-only directory rows before their table schema is available.
    boolean schema = !teams;
    if (teams)
      for (Rankings.Page page : data.pages)
        for (Rankings.Row row : page.rows) if (row.cells.length == n) schema = true;
    int[] active = new int[n];
    int count = 0;
    int at = -1;
    for (int i = 0; i < n; i++) {
      if (expanded && teams && nba && i == 6) continue; // Full standings omit the streak.
      if (schema && !data.hasColumn(i)) continue;
      if (i == sorted) at = count;
      active[count++] = i;
    }
    if (count == 0) active[count++] = Math.max(0, sorted);
    fields = Arrays.copyOf(active, count);
    primary = at;
  }

  int index(int i) {
    return fields[i];
  }

  int count() {
    return fields.length;
  }

  // Use the same statistical terms in the side-by-side and full-width tables.
  static String[] headings(Deck d, boolean standings, boolean totals) {
    Browse b = d.browse;
    if (standings) {
      if (!b.league.basketball())
        return d.tr("场次|胜|平|负|进球|失球|净胜|积分", "GP|W|D|L|GF|GA|GD|PTS").split("[|]");
      return (totals
              ? d.tr("胜|负|胜率|胜差|总得分|总失分|连胜/连败|近十场", "W|L|PCT|GB|PF|PA|STRK|L10")
              : d.tr("胜|负|胜率|胜差|场均得分|场均失分|连胜/连败|近十场", "W|L|PCT|GB|PPG|OPP|STRK|L10"))
          .split("[|]");
    }
    if (b.league.basketball())
      return (totals
              ? d.tr("场次|总得分|总篮板|总助攻|总抢断|总盖帽", "GP|PTS|REB|AST|STL|BLK")
              : d.tr("场次|场均分|篮板|助攻|抢断|盖帽", "GP|PPG|RPG|APG|SPG|BPG"))
          .split("[|]");
    return new String[] {
      d.tr("出场", "GP"),
      b.metric() == Rankings.Metric.GOALS ? d.tr("进球", "Goals") : d.tr("助攻", "Assists")
    };
  }

  String[] labels(String[] all, RankActions ranks) {
    String[] labels = new String[fields.length];
    for (int i = 0; i < labels.length; i++) labels[i] = all[fields[i]];
    if (primary >= 0 && ranks.mode() != 0) labels[primary] = ranks.gapTitle(ranks.mode());
    return labels;
  }

  int shift(boolean nba) {
    return nba ? Math.max(0, 6 - count()) * 61 : count() == 1 ? 140 : 0;
  }

  /** The painted shortcut and the Android accessibility target share the exact same bounds. */
  static final class Header {
    final int teamX, first, x, width;
    static final int Y = 363, HEIGHT = 43;

    Header(Deck d) {
      Browse b = d.browse;
      RankColumns fields = b.ranking.compact;
      boolean nba = b.league.basketball();
      teamX = (nba ? 976 : 1116) + fields.shift(nba);
      int teamWidth = nba ? (b.large && fields.count() > 4 ? 410 : 370) : 395;
      first = b.metric() == Rankings.Metric.TABLE
          ? 1014 + (8 - fields.count()) * 60 : teamX + teamWidth;
      // Archive qualifiers occupy the player header. Keep the shortcut in the team column.
      boolean archive = b.ranking.pages.get(b.page).group.startsWith("archive.");
      width = d.english ? 175 : 152;
      x = (d.pickTeam || archive ? first - 22 : teamX - 26) - width;
    }
  }
}
