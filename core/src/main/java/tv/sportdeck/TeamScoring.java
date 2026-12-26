package tv.sportdeck;

import static tv.sportdeck.EspnFeed.list;

import java.util.*;
import org.json.JSONObject;

/**
 * Exact NBA scoring totals. Check against any published per-game figures without reconstructing
 * them.
 */
final class TeamScoring {
  private TeamScoring() {}

  static String[] counts(JSONObject entry, String[] cells) {
    if (cells.length < 6) return null;
    try {
      int games = Integer.parseInt(cells[0]) + Integer.parseInt(cells[1]);
      Map<String, Double> stats = new HashMap<>();
      for (JSONObject value : list(entry, "stats"))
        stats.put(value.optString("name"), value.optDouble("value", Double.NaN));
      return counts(stats, games);
    } catch (NumberFormatException missing) {
      return null;
    }
  }

  static String[] counts(Map<String, Double> stats, int games) {
    if (games <= 0) return null;
    String[] pair = new String[2];
    for (int i = 0; i < pair.length; i++) {
      Double n = stats.get(i == 0 ? "pointsFor" : "pointsAgainst");
      Double rate = stats.get(i == 0 ? "avgPointsFor" : "avgPointsAgainst");
      if (n == null
          || !(n > 0 && n < 100000 && n == Math.rint(n))
          || rate != null && rate > 0 && Math.abs(n / games - rate) > .051) return null;
      pair[i] = Integer.toString(n.intValue());
    }
    return pair;
  }

  static Archive.Season view(Archive.Season row) {
    if (row.cumulative != null) return row.cumulative;
    String[] cells = row.values.clone();
    if (cells.length > 4) cells[3] = cells[4] = "–";
    Archive.Season missing =
        new Archive.Season(
            row.year,
            row.label,
            row.team,
            row.zh,
            row.competition,
            cells,
            row.complete,
            row.active,
            row.side);
    missing.total = row.total;
    return missing;
  }

  static Archive.Season attach(Archive.Season row, String[] scores) {
    if (scores != null) {
      String[] cells = row.values.clone();
      cells[3] = scores[0];
      cells[4] = scores[1];
      row.cumulative =
          new Archive.Season(
              row.year,
              row.label,
              row.team,
              row.zh,
              row.competition,
              cells,
              row.complete,
              row.active,
              row.side);
      row.cumulative.total = row.total;
    }
    return row;
  }
}
