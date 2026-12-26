package tv.sportdeck;

import static tv.sportdeck.League.*;
import static tv.sportdeck.Rankings.Metric.*;

import java.io.*;
import java.util.*;
import org.json.*;

final class NbaTotalsScenarios {
  private int checks;
  private Catalog names;
  private final JSONObject sample =
      new JSONObject(
          "{league:{slug:'nba'},requestedSeason:{year:2024,type:{type:2}},currentSeason:{year:2027},"
              + "categories:[{name:offensive,names:[assists,avgPoints,points]},"
              + "{name:defensive,names:[steals,blocks]},{name:general,names:[rebounds,gamesPlayed]}]}");

  private void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
    checks++;
  }

  private JSONObject player(int id, int games, int points, int steals, int blocks) {
    return new JSONObject(
        "{athlete:{teamId:'6',id:'"
            + id
            + "',displayName:'Player "
            + id
            + "'},categories:[{name:general,values:[647,"
            + games
            + "]},"
            + "{name:offensive,values:[686,33.9,"
            + points
            + "]},"
            + "{name:defensive,values:["
            + steals
            + ","
            + blocks
            + "]}]}");
  }

  private List<Rankings.Row> rows(Rankings.Metric metric, int year, JSONObject... players)
      throws Exception {
    sample.put("athletes", new JSONArray(Arrays.asList(players)));
    Rankings data = new RankingParser(names).parse(NBA, metric, sample, year, null);
    List<Rankings.Row> all = new ArrayList<>();
    for (Rankings.Page page : data.pages) all.addAll(page.rows);
    return all;
  }

  int run(Catalog catalog) throws Exception {
    names = catalog;
    check(
        Rankings.Metric.forLeague(NBA).size() == 6
            && ASSISTS.total() == ASSISTS
            && TABLE.total() == TABLE
            && !GOALS.isTotal(),
        "No additional tabs");
    JSONObject a = player(11, 70, 2370, 150, 38),
        b = player(12, 75, 2254, 150, 41),
        c = player(13, 39, 1353, 87, 54);
    for (Rankings.Metric metric : Arrays.asList(PTS, REB, AST, STL, BLK)) {
      Rankings.Metric total = metric.total();
      check(
          total.isTotal() && total.average() == metric && total.total() == total,
          "Metric pairing " + metric);
      check(
          NbaLeaders.url(total, 2024).contains("isqualified=false&sort=" + total.field + ":desc"),
          "Sort by the exact cumulative field");
      check(
          Arrays.equals(
              rows(total, 2024, a).get(0).cells,
              new String[] {"70", "2370", "647", "686", "150", "38"}),
          "No rounded reconstruction");
    }
    List<Rankings.Row> tied = rows(STL_TOTAL, 2024, c, a, b, a);
    check(
        tied.size() == 3 && tied.get(0).rank == 1 && tied.get(1).rank == 1 && tied.get(2).rank == 3,
        "Cumulative ties skip occupied positions and repeated IDs count once");
    check(
        rows(PTS_TOTAL, 2024, c, a, b).size() == 3 && rows(PTS, 2024, c, a, b).size() == 2,
        "Only the per-game list requires a minimum number of games");
    List<Rankings.Row> rates =
        rows(
            PTS,
            2024,
            player(1, 80, 800, 1, 1),
            player(2, 60, 601, 1, 1),
            player(3, 70, 700, 1, 1));
    check(
        rates.get(0).athlete.id.equals("2")
            && rates.get(0).cells[1].equals("10.0")
            && rates.get(1).rank == 2
            && rates.get(2).rank == 2,
        "Equal rounded figures do not imply equal rates");
    check(
        rows(BLK, 2021, player(1, 71, 500, 1, 190), player(2, 47, 500, 1, 159))
            .get(0)
            .athlete
            .id
            .equals("2"),
        "League-leading exception at 51 games");
    check(
        rows(PTS, 1990, player(1, 60, 1400, 1, 1), player(2, 69, 1399, 1, 1)).size() == 1,
        "Old minimum can be met through points");
    check(
        rows(PTS, 1999, player(1, 43, 840, 1, 1), player(2, 42, 853, 1, 1)).size() == 1,
        "1999 shortened season");
    check(
        rows(PTS, 2012, player(1, 55, 1127, 1, 1), player(2, 55, 1126, 1, 1)).size() == 1,
        "2012 shortened season");
    JSONObject missing = player(17, 50, 1, 1, 1);
    missing
        .getJSONArray("categories")
        .getJSONObject(1)
        .getJSONArray("values")
        .put(2, JSONObject.NULL);
    check(
        rows(PTS_TOTAL, 2024, missing, a).size() == 1,
        "Absent count cannot come from display averages");
    JSONObject unnamed = player(18, 62, 800, 10, 20);
    unnamed.getJSONObject("athlete").remove("id");
    unnamed
        .getJSONObject("athlete")
        .put("headshot", new JSONObject("{href:'https://a.espncdn.com/i/other.png'}"));
    Match.Player unlinked = rows(PTS_TOTAL, 2024, unnamed).get(0).athlete;
    check(
        unlinked.id.isEmpty() && unlinked.photo.isEmpty() && !unlinked.en.isEmpty(),
        "Unlinked row keeps the name only");
    sample.put("pagination", new JSONObject("{count:501}"));
    List<Rankings.Row> safe =
        rows(
            PTS,
            2024,
            player(11, 80, 1600, 1, 1),
            player(12, 80, 900, 1, 1),
            player(13, 65, 696, 1, 1));
    check(
        safe.size() == 1 && safe.get(0).rank == 1,
        "The unsampled tail cannot outrank a displayed per-game row");
    sample.remove("pagination");
    sample.put("athletes", new JSONArray().put(a));
    RankingArchive feed = new RankingArchive(names, url -> sample);
    for (int year : new int[] {0, 2025}) {
      try {
        feed.load(NBA, PTS_TOTAL, year);
        throw new AssertionError("Wrong year accepted");
      } catch (IOException expected) {
        checks++;
      }
    }
    sample.getJSONObject("requestedSeason").getJSONObject("type").put("type", 3);
    try {
      feed.load(NBA, PTS_TOTAL, 2024);
      throw new AssertionError("Postseason accepted");
    } catch (IOException expected) {
      checks++;
    }
    pagination();
    return checks;
  }

  private void pagination() throws Exception {
    JSONObject first = new JSONObject(sample.toString());
    first.getJSONObject("requestedSeason").getJSONObject("type").put("type", 2);
    first.put("pagination", new JSONObject("{count:3,limit:2,pages:2,page:1}"));
    first.put(
        "athletes", new JSONArray().put(player(1, 2, 2, 0, 0)).put(player(2, 70, 1750, 100, 60)));
    JSONObject last = new JSONObject(first.toString());
    last.getJSONObject("pagination").put("page", 2);
    last.put("athletes", new JSONArray().put(player(3, 75, 2100, 102, 60)));
    RankingArchive archive =
        new RankingArchive(names, url -> url.endsWith("&page=2") ? last : first);
    for (Rankings.Metric metric : Arrays.asList(PTS, PTS_TOTAL)) {
      Rankings ranks = archive.load(NBA, metric, 2024);
      List<Rankings.Row> rows = ranks.pages.get(0).rows;
      check(
          rows.size() == (metric.isTotal() ? 3 : 2) && rows.get(0).athlete.id.equals("3"),
          "rank across all pages");
      check(
          rows.get(0).cells[1].equals(metric.isTotal() ? "2100" : "28.0"),
          "preserve exact totals and qualification");
    }
    for (String bad : Arrays.asList("league", "page", "count", "year", "id", "columns")) {
      JSONObject wrong = new JSONObject(last.toString());
      if (bad.equals("league")) wrong.getJSONObject("league").put("slug", "other");
      if (bad.equals("page")) wrong.getJSONObject("pagination").put("page", 1);
      if (bad.equals("count")) wrong.getJSONObject("pagination").put("count", 4);
      if (bad.equals("year")) wrong.getJSONObject("requestedSeason").put("year", 2023);
      if (bad.equals("id")) wrong.getJSONArray("athletes").put(0, player(2, 70, 1750, 100, 60));
      if (bad.equals("columns"))
        wrong.getJSONArray("categories").getJSONObject(0).getJSONArray("names").put(0, "other");
      try {
        new RankingArchive(names, url -> url.endsWith("&page=2") ? wrong : first)
            .load(NBA, PTS_TOTAL, 2024);
        throw new AssertionError("Unverified NBA page " + bad);
      } catch (IOException expected) {
        checks++;
      }
    }
  }

  // Only the offline standings-join scenarios replace an in-progress player's games and points.
  static void seasonLine(JSONObject item, int games, int points) throws JSONException {
    JSONArray categories = item.getJSONArray("categories");
    for (String key : Arrays.asList("values", "totals")) {
      categories.getJSONObject(0).getJSONArray(key).put(0, games);
      categories.getJSONObject(1).getJSONArray(key).put(12, points).put(0, (double) points / games);
    }
  }
}
