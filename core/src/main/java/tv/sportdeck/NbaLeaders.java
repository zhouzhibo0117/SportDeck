package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;
import static tv.sportdeck.Rankings.*;

import java.io.IOException;
import java.util.*;
import org.json.*;

/** Reads exact ESPN counts. A display average is never an input to a season total. */
final class NbaLeaders {
  private NbaLeaders() {}

  private static final int SHOW = 100;
  static final String URL =
      "https://site.api.espn.com/apis/common/v3/sports/basketball/nba/statistics/byathlete";
  private static final String[] COUNT = {
    "general.gamesPlayed",
    "offensive.points",
    "general.rebounds",
    "offensive.assists",
    "defensive.steals",
    "defensive.blocks"
  };
  private static final String[] RATE = {
    "",
    "offensive.avgPoints",
    "general.avgRebounds",
    "offensive.avgAssists",
    "defensive.avgSteals",
    "defensive.avgBlocks"
  };

  // Historical rate minima from basketball-reference.com/about/rate_stat_req.html.
  // Index 0 is the games threshold. A player can also qualify by the relevant total.
  private static final int[] FULL = {70, 1400, 800, 400, 125, 100};
  private static final int[] LOCKOUT_1999 = {43, 854, 488, 244, 76, 61};
  private static final int[] LOCKOUT_2012 = {56, 1127, 644, 321, 100, 80};

  private static boolean completed(int year) {
    if (year == 0) return false;
    Calendar now = Calendar.getInstance();
    return year < now.get(Calendar.YEAR) + (now.get(Calendar.MONTH) >= Calendar.JULY ? 1 : 0);
  }

  static String url(Metric metric, int edition) {
    // ESPN's default totals exclude low-appearance players. The historical rate endpoint can
    // omit whole seasons. Request an unfiltered, total-sorted sample for finished seasons.
    boolean totals = metric.isTotal() || completed(edition);
    int limit = totals && !metric.isTotal() ? 180 : SHOW;
    return URL
        + "?limit="
        + limit
        + (totals ? "&isqualified=false" : "")
        + "&sort="
        + (totals ? metric.total() : metric).field
        + ":desc"
        + (edition > 0 ? "&season=" + edition : "")
        + "&seasontype=2";
  }

  static final class Line {
    final JSONObject athlete;
    final String[] cells = new String[6];
    final double score;
    final int count, games, required, alternate;
    final boolean qualifies;
    final double adjusted;
    int rank;

    Line(
        JSONObject athlete,
        int column,
        boolean total,
        int[] counts,
        double[] rates,
        int[] minimum,
        int required) {
      this.athlete = athlete;
      this.required = required;
      alternate = minimum == null ? 0 : minimum[column];
      count = counts[column];
      games = counts[0];
      for (int i = 0; i < cells.length; i++) {
        if (total || i == 0) cells[i] = counts[i] < 0 ? "–" : Integer.toString(counts[i]);
        else {
          if (counts[i] >= 0 && games > 0) rates[i] = (double) counts[i] / games;
          cells[i] = rates[i] < 0 ? "–" : String.format(Locale.US, "%.1f", rates[i]);
        }
      }
      score = total ? count : rates[column];
      qualifies = games >= required || minimum != null && count >= minimum[column];
      adjusted = minimum == null && required > 0 ? (double) count / required : -1;
    }
  }

  private static double number(JSONArray raw, JSONArray shown, int index) {
    String token = raw == null ? "" : raw.optString(index, "");
    if (token.isEmpty() && shown != null) token = shown.optString(index, "");
    if (token.isEmpty() || token.equals("–") || token.equals("-")) return -1;
    if (token.indexOf(',') >= 0 && token.matches("[0-9]{1,3}(,[0-9]{3})+"))
      token = token.replace(",", "");
    try {
      double value = Double.parseDouble(token);
      return value >= 0 && value <= 99999 ? value : -1;
    } catch (NumberFormatException invalid) {
      return -1;
    }
  }

  private static int required(int season, int[] old, Map<String, Row> clubs, String id) {
    if (old != null) return old[0];
    if (season == 2021) return 51;
    if (season != 2020) return 58;
    // Teams completed unequal schedules in 2019/20. Use the supplied team's actual games.
    Row club = clubs == null ? null : clubs.get(id);
    if (club == null || club.cells.length < 2) return 0;
    try {
      int games = Integer.parseInt(club.cells[0]) + Integer.parseInt(club.cells[1]);
      return (games * 7 + 9) / 10;
    } catch (NumberFormatException missing) {
      return 0;
    }
  }

  static List<Line> parse(JSONObject root, Metric metric, int edition, Map<String, Row> clubs)
      throws JSONException, IOException {
    boolean qualify = !metric.isTotal() && completed(edition);
    int[] minimum =
        !qualify || edition > 2013
            ? null
            : edition == 1999 ? LOCKOUT_1999 : edition == 2012 ? LOCKOUT_2012 : FULL;
    int column = Metric.forLeague(League.NBA).indexOf(metric.average());
    Map<String, int[]> columns = new HashMap<>();
    for (JSONObject group : list(root, "categories")) {
      JSONArray keys = group.optJSONArray("names");
      if (keys == null) continue;
      String category = group.optString("name");
      int[] projection = new int[keys.length()];
      for (int i = 0; i < keys.length(); i++) {
        String key = category + "." + keys.optString(i);
        for (int j = 0; j < COUNT.length; j++) {
          if (key.equals(COUNT[j])) projection[i] = j + 1;
          if (key.equals(RATE[j])) projection[i] = -j;
        }
      }
      columns.put(category, projection);
    }
    List<Line> result = new ArrayList<>();
    JSONArray athletes = root.getJSONArray("athletes");
    Set<String> seen = new HashSet<>();
    double previous = Double.POSITIVE_INFINITY, best = -1;
    Line exception = null;
    boolean partial = obj(root, "pagination").optInt("count") > athletes.length();
    int fewest = required(edition, minimum, null, "");
    if (qualify && edition == 2020) {
      if (clubs == null || clubs.isEmpty()) throw new IOException("Missing team game counts");
      fewest = Integer.MAX_VALUE;
      for (String id : clubs.keySet())
        fewest = Math.min(fewest, required(edition, null, clubs, id));
      if (fewest <= 0) throw new IOException("Missing 2020 team schedule");
    }
    boolean measured = false;
    for (JSONObject item : list(root, "athletes")) {
      JSONObject a = obj(item, "athlete");
      String id = a.optString("id");
      String club = a.optString("teamId"), nested = obj(a, "team").optString("id");
      if (club.isEmpty()) club = nested;
      if (PlayerNames.full(a).isEmpty()
          || !nested.isEmpty() && !nested.equals(club)
          || clubs != null && !clubs.containsKey(club)) continue;
      int[] counts = new int[COUNT.length];
      double[] rates = new double[RATE.length];
      Arrays.fill(counts, -1);
      Arrays.fill(rates, -1);
      for (JSONObject category : list(item, "categories")) {
        int[] projection = columns.get(category.optString("name"));
        if (projection == null) continue;
        JSONArray raw = category.optJSONArray("values"), shown = category.optJSONArray("totals");
        for (int i = 0; i < projection.length; i++) {
          int pos = projection[i];
          if (pos == 0) continue;
          double value = number(raw, shown, i);
          if (pos < 0) rates[-pos] = value;
          else if (value == Math.rint(value)) counts[pos - 1] = (int) value;
        }
      }
      int required = qualify ? required(edition, minimum, clubs, club) : 0;
      if (qualify && required == 0 || counts[0] == 0 || !metric.isTotal() && counts[0] < 0)
        continue;
      Line line = new Line(a, column, metric.isTotal(), counts, rates, minimum, required);
      double order = qualify ? line.count : line.score;
      if (order < 0 || line.score < 0 || id.matches("[0-9]{1,16}") && !seen.add(id)) continue;
      measured = true;
      if (partial && order > previous + .00001) throw new NbaPages.Unordered();
      previous = order;
      if (qualify && !line.qualifies) {
        // NBA.com/stats/help/statminimums permits the category leader at the required denominator.
        if (line.adjusted > 0 && (exception == null || exception.adjusted < line.adjusted))
          exception = line;
        continue;
      }
      best = Math.max(best, line.score);
      result.add(line);
    }
    if (athletes.length() > 0 && !measured) throw new IOException("Missing NBA player columns");
    if (exception != null && best >= 0 && exception.adjusted > best) result.add(exception);
    Collections.sort(result, (a, b) -> Double.compare(b.score, a.score));
    // Only publish rates known to outrank every unsampled player. For the old games-or-total
    // rule, no unseen player may still qualify through the total alone.
    double floor = qualify && partial ? previous / fewest : -1;
    if (qualify && partial && minimum != null && previous >= minimum[column])
      throw new IOException("Incomplete historical NBA qualification");
    int n = 0, rank = 0;
    for (Line row : result) {
      if (n == SHOW || row.score <= floor) break;
      if (n == 0 || row.score != result.get(n - 1).score) rank = n + 1;
      row.rank = rank;
      n++;
    }
    return result.subList(0, n);
  }
}
