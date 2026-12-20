package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.io.*;
import java.text.Normalizer;
import java.util.*;
import org.json.*;

/** Club or athlete records. Missing metrics remain unset. */
final class Archive {
  enum Side {
    CLUB,
    NATIONAL,
    OTHER;

    String label(Deck deck) {
      switch (this) {
        case CLUB:
          return deck.tr("俱乐部", "Clubs");
        case NATIONAL:
          return deck.tr("国家队", "National teams");
        default:
          return deck.tr("未分类", "Unclassified");
      }
    }
  }

  private static Side side(Catalog names, String id, String logo, String competition) {
    if (names.nationalTeam(id) || logo.startsWith("https://a.espncdn.com/i/teamlogos/countries/"))
      return Side.NATIONAL;
    League l = League.of(competition);
    if (l != null) return l.nationalTeams() ? Side.NATIONAL : Side.CLUB;
    if (logo.startsWith("https://a.espncdn.com/i/teamlogos/soccer/")
        || !names.get("soccer." + id, 2, "").isEmpty()) return Side.CLUB;
    return Side.OTHER;
  }

  static final class Season {
    final int year;
    final Side side;
    final String label, team, zh, competition;
    final String[] values;
    final boolean complete, active;
    int total;

    Season(int y, String label, String team, String zh, String competition, String[] v) {
      this(y, label, team, zh, competition, v, false, false);
    }

    Season(
        int y,
        String label,
        String team,
        String zh,
        String competition,
        String[] v,
        boolean complete,
        boolean active) {
      this(y, label, team, zh, competition, v, complete, active, Side.OTHER);
    }

    Season(
        int y,
        String label,
        String team,
        String zh,
        String competition,
        String[] v,
        boolean complete,
        boolean active,
        Side side) {
      this.side = side;
      this.complete = complete;
      this.active = active && !complete;
      year = y;
      this.label = label;
      this.team = team;
      this.zh = zh;
      this.competition = competition;
      values = v;
    }
  }

  static final class Award {
    final String title, years, team, competition, titleZh, teamZh;

    Award(String title, String years, String team, String competition) {
      this(title, years, team, competition, "", "");
    }

    String name(boolean en) {
      return en || titleZh.isEmpty() ? title : titleZh;
    }

    String side(boolean en) {
      return en || teamZh.isEmpty() ? team : teamZh;
    }

    Award(
        String title,
        String years,
        String team,
        String competition,
        String titleZh,
        String teamZh) {
      this.titleZh = titleZh;
      this.teamZh = teamZh;
      this.title = title;
      this.years = years;
      this.team = team;
      this.competition = competition;
    }
  }

  static final class Bio {
    final List<Award> awards = new ArrayList<>();
    final List<CareerTeams.Stint> clubs = new ArrayList<>();
    final List<CareerTeams.Stint> national = new ArrayList<>();
    final List<CareerTeams.Stint> other = new ArrayList<>();

    List<CareerTeams.Stint> spells(Side side) {
      return side == Side.CLUB ? clubs : side == Side.NATIONAL ? national : other;
    }

    int rows() {
      return Math.max(other.size(), Math.max(clubs.size(), national.size()));
    }
  }

  static final class Club {
    final String year, city, stadium;

    Club(String year, String city, String stadium) {
      this.year = year;
      this.city = city;
      this.stadium = stadium;
    }
  }

  static Club club(JSONObject root, League league, String id) {
    return club(root, league, id, null);
  }

  /** Some NBA records publish ESPN ID 0. Require all three local franchise identifiers then. */
  static Club club(JSONObject root, League league, String id, Catalog names) {
    for (JSONObject t : list(root, "teams")) {
      if (!field(t, "strSport").equals(league.basketball() ? "Basketball" : "Soccer")) continue;
      String sourceId = field(t, "idESPN");
      if (!id.equals(sourceId)) {
        if (!league.basketball()
            || names == null
            || !sourceId.equals("0")
            || !field(t, "idLeague").equals("4387")
            || field(t, "strTeam").isEmpty()
            || field(t, "strTeamShort").isEmpty()
            || !names.get("nba." + id, 2, "").equals(field(t, "strTeam"))
            || !names.get("nba." + id, 3, "").equalsIgnoreCase(field(t, "strTeamShort"))) continue;
      }
      String year = field(t, "intFormedYear");
      return new Club(
          year.matches("[12][0-9]{3}") ? year : "",
          field(t, "strLocation"),
          Venue.name(field(t, "strStadium"), ""));
    }
    return null;
  }

  static final class Roster {
    final List<Match.Player> players = new ArrayList<>();
    String record;
    int year;
  }

  static final class Identity {
    final String id, portrait, thumb;

    Identity(String id, String portrait, String thumb) {
      this.id = id;
      this.portrait = portrait;
      this.thumb = thumb;
    }
  }

  private Archive() {}

  static String field(JSONObject o, String k) {
    return o.isNull(k) ? "" : o.optString(k).trim();
  }

  static JSONObject json(byte[] bytes) throws IOException {
    try {
      return new JSONObject(new String(bytes, "UTF-8"));
    } catch (JSONException e) {
      throw new IOException("Invalid archive data", e);
    }
  }

  static Roster roster(JSONObject root, String teamId, League league, Catalog names)
      throws IOException {
    JSONObject team = obj(root, "team");
    if (!teamId.equals(field(team, "id")) || root.optJSONArray("athletes") == null)
      throw new IOException("Mismatched roster");
    Roster r = new Roster();
    r.record = field(team, "recordSummary");
    r.year = obj(root, "season").optInt("year", 0);
    Set<String> seen = new HashSet<>();
    for (JSONObject a : list(root, "athletes")) {
      String id = field(a, "id");
      if (!id.matches("[0-9]{1,16}") || !seen.add(id) || PlayerNames.full(a).isEmpty()) continue;
      r.players.add(
          names.player(
              league,
              a,
              field(a, "jersey"),
              field(obj(a, "position"), "abbreviation"),
              new String[0]));
    }
    return r;
  }

  static List<String> stintLines(String seasons) {
    List<String> lines = new ArrayList<>();
    String text = "";
    for (String term : seasons.split(",\\s*")) {
      String[] parts = term.split("-");
      String value =
          parts.length == 2 && parts[0].equals(parts[1]) ? parts[0] : term.replace('-', '–');
      if (!text.isEmpty() && text.length() + 2 + value.length() > 26) {
        lines.add(text);
        text = "";
      }
      text += (text.isEmpty() ? "" : ", ") + value;
    }
    if (!text.isEmpty() || lines.isEmpty()) lines.add(text);
    return lines;
  }

  static Bio bio(JSONObject root, League league, Catalog names) {
    Bio bio = new Bio();
    for (JSONObject row : list(root, "teamHistory")) {
      String name = field(row, "displayName");
      if (name.isEmpty()) continue;
      String localized = names.get(league.sport() + "." + field(row, "id"), 1, name);
      Side affiliation =
          league.basketball()
              ? Side.CLUB
              : side(names, field(row, "id"), field(row, "logo"), field(row, "leagueSlug"));
      String id = field(row, "id");
      String logo = names.badge(league, id, row);
      if (logo.isEmpty()
          && affiliation == Side.CLUB
          && !league.basketball()
          && id.matches("[1-9][0-9]{0,15}"))
        logo = "https://a.espncdn.com/i/teamlogos/soccer/500/" + id + ".png";
      Match.Team team = Subject.team(id, name, localized, field(row, "abbreviation"), logo);
      League route = CareerTeams.route(names, league, affiliation, team, field(row, "leagueSlug"));
      CareerTeams.add(bio.spells(affiliation), team, field(row, "seasons"), route);
    }
    for (JSONObject row : list(root, "awards")) {
      String name = field(row, "name");
      if (name.isEmpty()) continue;
      JSONArray seasons = row.optJSONArray("seasons");
      StringBuilder years = new StringBuilder();
      for (int i = 0; seasons != null && i < seasons.length(); i++) {
        if (i > 0) years.append("  ·  ");
        years.append(seasons.optString(i));
      }
      bio.awards.add(
          new Award(
              name, years.length() > 0 ? years.toString() : field(row, "displayCount"), "", ""));
    }
    return bio;
  }

  private static String normalize(String value) {
    return Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFKD)
        .replaceAll("[^\\p{L}\\p{N}]", "");
  }

  private static String small(String value) {
    return Web.allowed(value + "/small", true) ? value + "/small" : "";
  }

  /** No fuzzy lookups. Ambiguous results and names without verified birth dates are ignored. */
  static Identity identify(JSONObject root, Profile p, League league) {
    if (p == null || p.birthday.isEmpty() || normalize(p.name).length() < 3) return null;
    Identity found = null;
    for (JSONObject a : list(root, "player")) {
      String id = field(a, "idPlayer");
      if (!id.matches("[0-9]{1,16}")
          || !field(a, "strSport").equals(league.basketball() ? "Basketball" : "Soccer")
          || !p.birthday.equals(field(a, "dateBorn"))
          || !normalize(p.name).equals(normalize(field(a, "strPlayer")))) continue;
      if (found != null && !found.id.equals(id)) return null;
      found = new Identity(id, small(field(a, "strCutout")), small(field(a, "strThumb")));
    }
    return found;
  }

  private static String competition(String id) {
    switch (id) {
      case "4331":
        return "ger.1";
      case "4387":
        return "nba";
      case "4328":
        return "eng.1";
      case "4332":
        return "ita.1";
      case "4335":
        return "esp.1";
      case "4334":
        return "fra.1";
      case "4480":
        return "uefa.champions";
      case "4429":
        return "fifa.world";
      case "4502":
        return "uefa.euro";
      case "4481":
        return "uefa.europa";
      case "5071":
        return "uefa.europa.conf";
      case "4490":
        return "uefa.nations";
      case "4482":
        return "eng.fa";
      case "4570":
        return "eng.league_cup";
      case "4483":
        return "esp.copa_del_rey";
      case "4485":
        return "ger.dfb_pokal";
      case "4506":
        return "ita.coppa_italia";
      case "4484":
        return "fra.coupe_de_france";
      default:
        return "";
    }
  }

  static List<Award> honours(JSONObject root, Identity identity, League league) {
    List<Award> out = new ArrayList<>();
    for (JSONObject row : list(root, "honours")) {
      if (!identity.id.equals(field(row, "idPlayer"))
          || !field(row, "strSport").equals(league.basketball() ? "Basketball" : "Soccer"))
        continue;
      String name = field(row, "strHonour");
      if (name.isEmpty()) continue;
      String cup = competition(field(row, "idLeague"));
      Trophy trophy = Trophy.find(cup);
      if (trophy == null || field(row, "strTeam").isEmpty() || !teamTrophy(name, trophy)) cup = "";
      out.add(new Award(name, field(row, "strSeason"), field(row, "strTeam"), cup));
    }
    return out;
  }

  static List<Award> titles(String raw) {
    List<Award> out = new ArrayList<>();
    for (String row : raw.split("[|]")) {
      String[] a = row.split("=");
      if (a.length != 2 || Trophy.find(a[0]) == null) continue;
      for (String y : a[1].split(","))
        if (y.matches("[0-9]{4}")) out.add(new Award("", y, "", a[0]));
    }
    Collections.sort(out, (a, b) -> b.years.compareTo(a.years));
    return out;
  }

  static List<Season> career(JSONObject root, League league, Catalog names) {
    List<Season> out = new ArrayList<>();
    boolean nba = league.basketball();
    String[] keys =
        nba
            ? new String[] {"GP", "MIN", "PTS", "REB", "AST", "STL", "BLK", "FG%"}
            : new String[] {"STRT", "G", "A", "SHOT", "SOG", "FC", "YC", "RC"};
    for (JSONObject category : list(root, "categories")) {
      if (nba && !"averages".equals(field(category, "name"))) continue;
      JSONArray labels = category.optJSONArray("labels");
      if (labels == null) continue;
      Map<String, Integer> positions = new HashMap<>();
      for (int i = 0; i < labels.length(); i++) positions.put(labels.optString(i), i);
      if (!positions.containsKey(nba ? "GP" : "STRT")) continue;
      for (JSONObject row : list(category, "statistics")) {
        JSONObject season = obj(row, "season");
        int year = season.optInt("year", 0);
        JSONArray stats = row.optJSONArray("stats");
        if (year < 1850 || stats == null || stats.length() == 0) continue;
        JSONObject side = obj(obj(root, "teams"), field(row, "teamSlug"));
        String team = field(side, "displayName");
        String teamId = field(row, "teamId");
        String nested = field(side, "id");
        if (teamId.isEmpty()) teamId = nested;
        else if (!nested.isEmpty() && !nested.equals(teamId)) continue;
        if (team.isEmpty()) team = field(row, "teamSlug").replace('_', ' ');
        String zh = names.get(league.sport() + "." + teamId, 1, team);
        String[] cells = new String[keys.length];
        for (int i = 0; i < cells.length; i++) {
          Integer n = positions.get(keys[i]);
          String v = n == null || stats.isNull(n) ? "" : stats.optString(n);
          cells[i] = v.isEmpty() ? "–" : v;
        }
        String label = field(season, "displayName");
        if (label.isEmpty()) label = String.valueOf(year);
        String competition = nba ? "nba" : field(row, "leagueSlug");
        out.add(
            new Season(
                year,
                label,
                team,
                zh,
                competition,
                cells,
                false,
                false,
                nba ? Side.CLUB : side(names, teamId, field(side, "logo"), competition)));
      }
      break;
    }
    Collections.sort(out, (a, b) -> Integer.compare(b.year, a.year));
    return out;
  }

  static Season record(JSONObject root, League league, String id, int year) throws IOException {
    JSONObject team = obj(root, "team");
    if (!id.equals(field(team, "id"))) throw new IOException("Mismatched team");
    for (JSONObject item : list(obj(team, "record"), "items")) {
      if (!"total".equals(field(item, "type"))) continue;
      boolean nba = league.basketball();
      String[] keys =
          nba
              ? new String[] {
                "gamesPlayed", "wins", "losses", "avgPointsFor", "avgPointsAgainst", "playoffSeed"
              }
              : new String[] {
                "gamesPlayed", "wins", "ties", "losses", "pointsFor", "pointsAgainst", "points"
              };
      Map<String, Double> stats = new HashMap<>();
      for (JSONObject s : list(item, "stats")) {
        double value = s.optDouble("value", Double.NaN);
        if (!Double.isNaN(value) && !Double.isInfinite(value)) stats.put(field(s, "name"), value);
      }
      if (!stats.containsKey("gamesPlayed") || stats.get("gamesPlayed") <= 0) continue;
      String[] values = new String[keys.length];
      for (int i = 0; i < keys.length; i++) {
        Double v = stats.get(keys[i]);
        values[i] =
            v == null
                ? "–"
                : String.format(Locale.US, keys[i].startsWith("avg") ? "%.1f" : "%.0f", v);
      }
      int first = nba ? year - 1 : year;
      String label =
          league.groups() || league == League.MLS
              ? Integer.toString(year)
              : String.format(Locale.US, "%d–%02d", first, (first + 1) % 100);
      JSONObject season = obj(team, "season");
      if (season.has("year") && season.optInt("year", -1) != year) return null;
      boolean known = season.optInt("year", -1) == year;
      boolean complete = known && season.optBoolean("complete");
      boolean active = known && season.optBoolean("isActive");
      int total = known ? season.optInt("gamesScheduled") : 0;
      if (total > 0) complete = !active && stats.get("gamesPlayed") == total;
      Season row = new Season(year, label, "", "", league.key, values, complete, active);
      if (known && total > 0 && total >= stats.get("gamesPlayed")) row.total = total;
      return row;
    }
    return null;
  }

  private static boolean teamTrophy(String name, Trophy trophy) {
    String label =
        name.toLowerCase(Locale.US).trim().replaceFirst(" (champions?|winners?|title)$", "");
    if (trophy == Trophy.find("fifa.world"))
      return label.equals("fifa world cup") || label.equals("world cup");
    if (trophy == Trophy.find("uefa.euro"))
      return label.equals("uefa european championship")
          || label.equals("european championship")
          || label.equals("uefa euro");
    if (trophy == Trophy.find("esp.copa_del_rey"))
      return label.equals("spanish copa del rey") || label.equals("copa del rey");
    if (trophy == Trophy.NBA)
      return label.equals("nba") || label.equals("nba championship") || label.equals("nba finals");
    return label.equals(trophy.title(true).toLowerCase(Locale.US))
        || trophy == Trophy.find("eng.1") && label.equals("english premier league")
        || trophy == Trophy.find("uefa.champions") && label.equals("uefa champions league");
  }
}
