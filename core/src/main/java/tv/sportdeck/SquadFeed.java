package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.io.*;
import java.util.*;
import org.json.*;

/** Team membership and squad data do not depend on the visible leaderboard or its cutoffs. */
final class SquadFeed {
  private final Catalog names;
  private final RankingArchive.Source source;
  private final RankingParser parser;

  SquadFeed(Catalog names, RankingArchive.Source source) {
    this.names = names;
    this.source = source;
    parser = new RankingParser(names);
  }

  private JSONObject read(String url) throws IOException {
    if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
    return source.read(url);
  }

  static final class Clubs {
    final List<Match.Team> teams;
    final boolean partial;
    final int providerYear;

    Clubs(Collection<Match.Team> teams, boolean partial, int year) {
      this.teams = new ArrayList<>(teams);
      this.partial = partial;
      providerYear = year;
      Collections.sort(this.teams, (a, b) -> a.en.compareToIgnoreCase(b.en));
    }
  }

  static Clubs fromTable(League league, int season, Rankings table) {
    if (table == null
        || table.league != league
        || table.edition != season
        || table.metric != Rankings.Metric.TABLE) return null;
    Map<String, Match.Team> teams = new LinkedHashMap<>();
    for (Rankings.Page page : table.pages)
      for (Rankings.Row row : page.rows)
        if (row.team.id.matches("[0-9]{1,16}")) teams.put(row.team.id, row.team);
    return teams.isEmpty()
        ? null
        : new Clubs(teams.values(), false, RankingSeason.provider(league, season));
  }

  Clubs clubs(League l, int edition, Feed feed) throws IOException {
    if (edition > 0 && !l.knockoutOnly()) {
      Clubs table = fromTable(l, edition, feed.rankings(l, Rankings.Metric.TABLE, edition));
      if (table == null) throw new IOException("No standings for this edition");
      return table;
    }
    int year = RankingSeason.provider(l, edition);
    JSONObject root = read(base(l) + "teams?limit=500" + (year > 0 ? "&season=" + year : ""));
    JSONObject sport = first(root, "sports"), league = first(sport, "leagues");
    if (!(l.basketball() ? "basketball" : "soccer").equals(sport.optString("slug"))
        || !l.key.equals(league.optString("slug"))) throw new IOException("Wrong team directory");
    int returned = league.optInt("year", obj(league, "season").optInt("year"));
    // Some historical requests echo the present season, even with a plausible list of teams.
    if (year != 0 && returned != year) throw new IOException("Unconfirmed cup edition");
    Map<String, Match.Team> teams = new LinkedHashMap<>();
    for (JSONObject wrapper : list(league, "teams")) {
      JSONObject t = obj(wrapper, "team");
      String id = Archive.field(t, "id");
      if (!id.matches("[0-9]{1,16}")
          || t.optBoolean("isAllStar")
          || Archive.field(t, "displayName").isEmpty()) continue;
      teams.put(id, parser.team(l, t, id, edition));
    }
    if (teams.isEmpty()) throw new IOException("Empty directory");
    return new Clubs(teams.values(), false, returned);
  }

  List<Match.Player> roster(League l, String team, int edition, int expected) throws IOException {
    if (!team.matches("[0-9]{1,16}")) throw new IOException("Bad team id");
    String url = base(l) + "teams/" + team + "/roster";
    int year = RankingSeason.provider(l, edition);
    JSONObject root = read(url + (year == 0 ? "" : "?season=" + year));
    Archive.Roster r = Archive.roster(root, team, l, names);
    int check = year > 0 ? year : expected;
    if (check > 0 && r.year != check) throw new IOException("Wrong roster year");
    if (r.players.isEmpty()) throw new IOException("No roster");
    return r.players;
  }

  // Never substitute an unqualified current roster for a requested, missing historical squad.
  List<Match.Player> participants(League league, Match.Team team, int edition) throws IOException {
    if (edition <= 0) throw new IOException("Missing edition");
    if (!league.basketball()) return roster(league, team.id, edition, 0);
    Clubs one = new Clubs(Collections.singleton(team), false, edition);
    List<Match.Player> list = historical(edition, one).byTeam.get(team.id);
    if (list == null || list.isEmpty()) throw new IOException("No regular-season participants");
    return list;
  }

  /**
   * Past NBA roster URLs often return an empty array. Read unqualified regular-season participants
   * in bounded pages, including every documented stint for a traded player.
   */
  static final class Stints {
    final Map<String, List<Match.Player>> byTeam = new LinkedHashMap<>();
    final Set<String> ids = new HashSet<>();
    int total = -1;
  }

  Stints historical(int year, Clubs clubs) throws IOException {
    Stints result = new Stints();
    for (Match.Team t : clubs.teams) result.byTeam.put(t.id, new ArrayList<>());
    if (EarlyBasketball.stints(names, year, result)) return result;
    for (int page = 1; page <= 8; page++) {
      JSONObject root =
          read(
              NbaLeaders.URL
                  + "?limit=180&isqualified=false&sort=offensive.points:desc&season="
                  + year
                  + "&seasontype=2&page="
                  + page);
      JSONObject season = obj(root, "requestedSeason"), pages = obj(root, "pagination");
      if (!"nba".equals(obj(root, "league").optString("slug"))
          || season.optInt("year") != year
          || obj(season, "type").optInt("type") != 2
          || pages.optInt("page") != page) throw new IOException("Different NBA season or page");
      int total = pages.optInt("count");
      if (total <= 0 || page > 1 && result.total != total)
        throw new IOException("Inconsistent participants");
      result.total = total;
      for (JSONObject entry : list(root, "athletes")) {
        JSONObject a = obj(entry, "athlete");
        String id = Archive.field(a, "id"),
            club = Archive.field(a, "teamId"),
            nested = Archive.field(obj(a, "team"), "id");
        if (!id.matches("[0-9]{1,16}")
            || PlayerNames.full(a).isEmpty()
            || !nested.isEmpty() && !club.isEmpty() && !nested.equals(club)
            || !result.ids.add(id)) continue;
        Set<String> teams = new LinkedHashSet<>();
        teams.add(club.isEmpty() ? nested : club);
        for (JSONObject t : list(a, "teams")) teams.add(Archive.field(t, "id"));
        Match.Player p =
            names.player(
                League.NBA,
                a,
                "",
                Archive.field(obj(a, "position"), "abbreviation"),
                new String[0]);
        p = PlayerNames.at(League.NBA, p, year, 0);
        for (String team : teams)
          if (result.byTeam.containsKey(team)) result.byTeam.get(team).add(p);
      }
      if (page == pages.optInt("pages")) {
        if (result.ids.size() != total) throw new IOException("Incomplete participants");
        return result;
      }
    }
    throw new IOException("Too many pages");
  }
}
