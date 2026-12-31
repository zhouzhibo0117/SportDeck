package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;
import static tv.sportdeck.Rankings.*;

import java.io.*;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** Reads one ranking on demand and checks the edition before publishing it to the browser. */
final class RankingArchive {
  interface Source {
    JSONObject read(String url) throws IOException;

    // Retry only the interrupted transfer, before parsing or joining any records.
    default JSONObject readPage(String url) throws IOException {
      if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
      try {
        return read(url);
      } catch (SocketTimeoutException | SocketException | EOFException transientFailure) {
        if (Thread.currentThread().isInterrupted()) throw transientFailure;
        return read(url);
      }
    }
  }

  private final Source source;
  private final Catalog names;
  private final RankingParser parser;
  private static final Pattern TOTALS = Pattern.compile("G:\\s*(\\d+)[:,]\\s*A:\\s*(\\d+)");
  // Older NBA athlete lists only include franchise IDs. Names and logos come from the same season.
  private final Map<Integer, Map<String, Row>> clubs =
      Collections.synchronizedMap(
          new LinkedHashMap<Integer, Map<String, Row>>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, Map<String, Row>> e) {
              return size() > 4;
            }
          });

  RankingArchive(Catalog names, Source source) {
    this.source = source;
    this.names = names;
    parser = new RankingParser(names);
  }

  Rankings load(League l, Metric metric, int edition) throws IOException {
    if (!Metric.forLeague(l).contains(metric.average())
        || (edition != 0 && (edition < 1900 || edition > 9999)))
      throw new IOException("Invalid ranking request");
    if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
    Rankings verified = LeaderHistory.get(names, l, metric, edition);
    if (verified != null) return verified;
    int year = RankingSeason.provider(l, edition);
    boolean table = metric == Metric.TABLE;
    String url;
    if (table) url = base(l).replace("/apis/site/v2/", "/apis/v2/") + "standings";
    else if (l.basketball()) url = NbaLeaders.url(metric, year);
    else url = base(l) + "statistics";
    if (edition != 0 && (table || !l.basketball())) url += "?season=" + year;

    JSONObject root = source.readPage(url);
    if (edition == 0 && (table || !l.basketball())) return parser.parse(l, metric, root, 0, null);
    if (table) {
      checkTable(l, root, year);
      // Older Club World Cup editions publish the correct competition and season without groups.
      if (l == League.CLUB_WORLD && !root.has("children") && !root.has("standings"))
        return new Rankings(
            l, metric, RankingSeason.label(l, edition), Collections.emptyList(), edition);
      Rankings ranks = parser.parse(l, metric, root, edition, null);
      if (legacyTeams(l, edition)) {
        Map<String, Row> teams = new HashMap<>();
        for (Page page : ranks.pages) for (Row row : page.rows) teams.put(row.team.id, row);
        if (!teams.isEmpty()) clubs.put(edition, teams);
      }
      return ranks;
    }
    if (!l.key.equals(obj(root, "league").optString("slug")))
      throw new IOException("Wrong league for historical leaders");
    Map<String, Row> teams = null;
    if (l.basketball()) {
      JSONObject selected = obj(root, "requestedSeason");
      int requested = selected.optInt("year");
      int expected = edition == 0 ? obj(root, "currentSeason").optInt("year", requested) : year;
      if (requested < 1947 || requested != expected || obj(selected, "type").optInt("type") != 2)
        throw new IOException("Wrong NBA season or stage");
      if (!root.has("athletes") && obj(root, "pagination").optInt("count", -1) == 0)
        return new Rankings(
            l, metric, RankingSeason.label(l, requested), Collections.emptyList(), edition);
      if (legacyTeams(l, edition)) {
        teams = clubs.get(edition);
        if (teams == null) {
          load(l, Metric.TABLE, edition);
          teams = clubs.get(edition);
        }
        if (teams == null) throw new IOException("No historical franchise list");
      }
    } else if (allZero(root, metric)) {
      return new Rankings(
          l, metric, RankingSeason.label(l, edition), Collections.emptyList(), edition);
    } else if (obj(root, "season").optInt("year") != year && hasLeaders(root, metric)) {
      checkFootball(l, metric, root, year);
    }
    try {
      return parser.parse(l, metric, root, edition, teams);
    } catch (NbaPages.Unordered e) {
      if (!l.basketball() || edition == 0) throw e;
      return parser.parse(l, metric, NbaPages.complete(root, url, source::readPage), edition, teams);
    }
  }

  // The archive sometimes supplies an entire list of tied zeroes for an untracked stat.
  private static boolean allZero(JSONObject root, Metric metric) {
    boolean found = false;
    for (JSONObject group : list(root, "stats")) {
      if (!metric.field.equals(group.optString("name"))) continue;
      for (JSONObject line : list(group, "leaders")) {
        if (line.optDouble("value", -1) != 0) return false;
        found = true;
      }
    }
    return found;
  }

  private static boolean legacyTeams(League l, int year) {
    return l.basketball() && year != 0 && (year <= 2014 || year == 2020);
  }

  // A successful football response can have no stats for this edition. Keep that empty state
  // distinct from a timeout or unverifiable, non-empty leaderboard.
  private static boolean hasLeaders(JSONObject root, Metric metric) {
    for (JSONObject group : list(root, "stats"))
      if (metric.field.equals(group.optString("name")) && !list(group, "leaders").isEmpty())
        return true;
    return false;
  }

  private static void checkTable(League l, JSONObject root, int year) throws IOException {
    String uid = root.optString("uid"), expected = RankingSeason.uid(l);
    if (expected.isEmpty() || (!uid.equals(expected) && !uid.startsWith(expected + "~g:")))
      throw new IOException("Wrong standings league");
    // Some early NBA seasons carry the year only on the individual conferences.
    if (root.has("season") && obj(root, "season").optInt("year") != year)
      throw new IOException("Mismatched schedule year");
    List<JSONObject> groups = list(root, "children");
    if (groups.isEmpty() && root.has("standings")) groups.add(root);
    for (JSONObject group : groups) {
      JSONObject standings = obj(group, "standings");
      if (standings.optInt("season") != year
          || (l.basketball() && standings.optInt("seasonType") != 2))
        throw new IOException("Wrong season in standings group");
    }
    if (groups.isEmpty() && !root.has("season")) throw new IOException("Missing standings year");
  }

  /**
   * Soccer statistics can carry today's season header even for past leaderboards. Require a
   * goals/assists pair unique to the requested edition in a leader's team and league records. Limit
   * the cross-check to two candidates. An ambiguous result leaves the archive unavailable.
   */
  private void checkFootball(League l, Metric metric, JSONObject root, int year)
      throws IOException {
    int attempts = 0;
    for (JSONObject group : list(root, "stats")) {
      if (!metric.field.equals(group.optString("name"))) continue;
      for (JSONObject record : list(group, "leaders")) {
        if (attempts == 2) break;
        JSONObject player = obj(record, "athlete");
        String aid = player.optString("id"), team = obj(player, "team").optString("id");
        Matcher summary = TOTALS.matcher(record.optString("shortDisplayValue"));
        if (!aid.matches("[0-9]{1,16}") || !team.matches("[0-9]{1,16}") || !summary.find())
          continue;
        int goals = Integer.parseInt(summary.group(1)),
            assists = Integer.parseInt(summary.group(2));
        if (record.optDouble("value", -1) != (metric == Metric.GOALS ? goals : assists))
          throw new IOException("Conflicting leader totals");
        attempts++;
        JSONObject history =
            source.readPage(EspnArchive.athlete(l, aid) + "/stats?league=" + l.key + "&team=" + team);
        int verified = verifiedYear(history, l, team, goals, assists);
        if (verified == year) return;
        if (verified > 0) throw new IOException("Wrong year for football leaders");
      }
    }
    throw new IOException("Could not verify football leaderboard");
  }

  private static int verifiedYear(
      JSONObject record, League l, String team, int goals, int assists) {
    int matched = 0;
    for (JSONObject category : list(record, "categories")) {
      JSONArray names = category.optJSONArray("names");
      int g = -1, a = -1;
      for (int i = 0; names != null && i < names.length(); i++) {
        if ("G".equals(names.optString(i))) g = i;
        if ("A".equals(names.optString(i))) a = i;
      }
      if (g < 0 || a < 0) continue;
      for (JSONObject row : list(category, "statistics")) {
        if (!team.equals(row.optString("teamId")) || !l.key.equals(row.optString("leagueSlug")))
          continue;
        JSONArray stats = row.optJSONArray("stats");
        if (stats == null || stats.optInt(g, -1) != goals || stats.optInt(a, -1) != assists)
          continue;
        int year = obj(row, "season").optInt("year");
        if (year == 0 || (matched != 0 && matched != year)) return 0;
        matched = year;
      }
    }
    return matched;
  }
}
