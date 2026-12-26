package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.io.*;
import java.util.*;
import org.json.*;

/** An unordered sample cannot establish a top 100. Require every page of the same season. */
final class NbaPages {
  static final class Unordered extends IOException {
    Unordered() {
      super("Unexpected NBA sort order");
    }
  }

  // Use the original, validated request, never the link supplied in the payload.
  static JSONObject complete(JSONObject first, String url, RankingArchive.Source source)
      throws IOException {
    try {
      JSONObject info = first.getJSONObject("pagination");
      int count = info.getInt("count"), limit = info.getInt("limit"), pages = info.getInt("pages");
      int year = first.getJSONObject("requestedSeason").getInt("year");
      if (limit < 1
          || limit > 180
          || count <= limit
          || count > 800
          || pages != (count + limit - 1) / limit
          || pages > 8) throw new IOException("Invalid NBA pagination");
      Set<String> seen = new HashSet<>();
      JSONArray rows = new JSONArray();
      Map<String, String> layout = columns(first);
      for (int page = 1; page <= pages; page++) {
        JSONObject part = page == 1 ? first : source.read(url + "&page=" + page);
        JSONObject meta = obj(part, "pagination"), season = obj(part, "requestedSeason");
        JSONArray data = part.getJSONArray("athletes");
        if (!"nba".equals(obj(part, "league").optString("slug"))
            || season.optInt("year") != year
            || obj(season, "type").optInt("type") != 2
            || meta.optInt("page") != page
            || meta.optInt("pages") != pages
            || meta.optInt("count") != count
            || meta.optInt("limit") != limit
            || data.length() != Math.min(limit, count - rows.length())
            || !layout.equals(columns(part))) throw new IOException("NBA pages disagree");
        for (int i = 0; i < data.length(); i++) {
          JSONObject item = data.getJSONObject(i), player = item.getJSONObject("athlete");
          String id = player.optString("id");
          if (!id.matches("[0-9]{1,16}") || !seen.add(id))
            throw new IOException("Unverified NBA page boundary");
          // Drop per-player links, splits and detailed formatting between requests.
          JSONArray stats = new JSONArray();
          for (JSONObject category : list(item, "categories")) {
            stats.put(
                new JSONObject()
                    .put("name", category.optString("name"))
                    .put("values", category.optJSONArray("values"))
                    .put("totals", category.optJSONArray("totals")));
          }
          rows.put(new JSONObject().put("athlete", player).put("categories", stats));
        }
      }
      if (rows.length() != count) throw new IOException("Incomplete NBA season");
      return new JSONObject()
          .put("categories", first.getJSONArray("categories"))
          .put("athletes", rows)
          .put("requestedSeason", first.getJSONObject("requestedSeason"))
          .put("league", first.getJSONObject("league"));
    } catch (JSONException e) {
      throw new IOException("Malformed NBA page", e);
    }
  }

  private static Map<String, String> columns(JSONObject response) throws JSONException {
    Map<String, String> result = new HashMap<>();
    for (JSONObject item : list(response, "categories"))
      result.put(item.getString("name"), item.getJSONArray("names").toString());
    return result;
  }

  private NbaPages() {}
}
