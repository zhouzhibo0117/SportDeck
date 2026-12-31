package tv.sportdeck;

import java.io.*;
import java.util.*;

/** Small locale and source index. Unknown names stay in the provider's original spelling. */
public final class Catalog {
  static final String[] NBA_NAMES =
      (" 老鹰 凯尔特人 鹈鹕 公牛 骑士 独行侠 掘金 活塞 勇士 火箭 步行者 快船 湖人 热火 雄鹿 森林狼 篮网 尼克斯 魔术 76人 太阳 开拓者 国王 马刺 雷霆 爵士 奇才"
              + " 猛龙 灰熊 黄蜂")
          .split(" ");

  static String basketballLabel(Match.Team team) {
    if (team.former) return team.zh;
    for (int i = 1; i < NBA_NAMES.length; i++)
      if (team.id.equals(Integer.toString(i)) && team.zh.endsWith(NBA_NAMES[i]))
        return NBA_NAMES[i];
    return team.zh;
  }

  private final Map<String, String[]> rows = new HashMap<>();
  private final Map<String, String> nbaNames = new HashMap<>();
  private final Map<League, List<Integer>> editions = new EnumMap<>(League.class);
  private final Map<String, List<FootballAward>> footballAwards = new HashMap<>();

  List<FootballAward> footballAwards(String player) {
    List<FootballAward> items = footballAwards.get(player);
    return items == null ? Collections.emptyList() : items;
  }

  private final List<String[]> honours = new ArrayList<>();

  List<Integer> awardYears(League l) {
    return editions.containsKey(l) ? editions.get(l) : Collections.emptyList();
  }

  String[] awards(League l, int year) {
    String[] record = rows.get("season." + l.key + "." + year);
    return record == null ? EMPTY : record;
  }

  private static final String[] EMPTY = new String[0];
  private final Map<String, Geography.City> bases = new HashMap<>();

  /** Country identifiers are scoped to football, including when a player opens from a club. */
  boolean nationalTeam(String id) {
    return rows.containsKey("national.soccer." + id);
  }

  // Youth sides often have no catalogue entry. Require the country name and flag
  // to agree. Keep the squad's own feed ID, age group and original spelling.
  String nationalLabel(String en, String zh, String flag) {
    int split = en.lastIndexOf(" U");
    if (split < 1 || !en.substring(split + 1).matches("U-?[12][0-9]")) return zh;
    String country = en.substring(0, split);
    for (Map.Entry<String, String[]> entry : rows.entrySet()) {
      if (!entry.getKey().startsWith("national.soccer.")) continue;
      String code = entry.getValue()[1].toLowerCase(Locale.ROOT);
      if (!flag.equals("https://a.espncdn.com/i/teamlogos/countries/500/" + code + ".png"))
        continue;
      String senior = entry.getKey().substring("national.".length());
      if (!get(senior, 2, "").equalsIgnoreCase(country)) continue;
      String base = get(senior, 1, "");
      if (!base.isEmpty()) return base + en.substring(split);
    }
    return zh;
  }

  String code(League league, String id, String supplied) {
    if (league.basketball()) return HistoricalTeams.code(id, supplied);
    String checked =
        get((league.nationalTeams() ? "national.soccer." : "code.soccer.") + id, 1, "");
    if (!checked.isEmpty()) return checked;
    return supplied.matches("[A-Z0-9]{2,5}") ? supplied : "";
  }

  private final Set<String> published = new HashSet<>(), missing = new HashSet<>();

  // A club ID alone does not imply an image exists at the standard CDN path.
  String clubBadge(League league, String id) {
    return badge(
        league,
        id,
        published.contains(id)
            ? "https://a.espncdn.com/i/teamlogos/soccer/500/" + id + ".png"
            : "");
  }

  static String full(League league, String id, String name) {
    if (!league.basketball() && !league.nationalTeams()) {
      if ("20874".equals(id) && name.equals("Olympique d\"Alès")) return "Olympique d'Alès";
      if ("7028".equals(id) && name.equals("Ahlen")) return "Rot Weiss Ahlen";
      if ("8258".equals(id) && name.equals("Inter")) return "Inter Baku";
    }
    return name;
  }

  String footballBadge(String id) {
    String alternate = get("badge.soccer." + id, 1, "");
    return alternate.isEmpty() ? "" : LogoCache.TEAM_BASE + alternate + ".png";
  }

  String badge(League league, String id, String supplied) {
    if (league.nationalTeams()) {
      // The display code and CDN key are independent. Some keys based on
      // three-letter codes (notably tch and urs) return an HTTP 404.
      String flag = "";
      switch (id) {
        case "446":
          return FootballCrests.UNION;
        case "6647":
          return FootballCrests.flagAsset(supplied) != null
              ? supplied
              : "https://a.espncdn.com/i/teamlogos/countries/500/yug.png";
        case "10529":
          flag = "gum";
          break;
        case "2652":
          flag = "gua";
          break;
        case "10596":
          flag = "stm";
          break;
        case "2644":
          flag = "bvr";
          break;
        case "2645":
          flag = "vir";
          break;
        case "2728":
          flag = "marq";
          break;
        case "6654":
          return "";
        case "6648":
          flag = "czk";
          break;
        case "6680":
          flag = "ussr";
          break;
        case "451":
          flag = "kors";
          break;
        case "6655":
          flag = "frg";
          break;
        case "18272":
          flag = "kos";
          break;
        case "473":
          flag = "rou";
          break;
        case "6757":
          flag = "srb";
          break;
        case "6775":
          flag = "mne";
          break;
        default:
          if (supplied.isEmpty()
              || supplied.startsWith("https://a.espncdn.com/i/teamlogos/countries/500/"))
            flag = get("national.soccer." + id, 1, "").toLowerCase(Locale.US);
      }
      if (!flag.isEmpty())
        return "https://a.espncdn.com/i/teamlogos/countries/500/" + flag + ".png";
    }
    if (ClubMarks.mapped(supplied))
      return !league.basketball()
              && !league.nationalTeams()
              && ClubMarks.matches(supplied, id)
              && (!ClubMarks.championsOnly(supplied) || league == League.CHAMPIONS)
          ? supplied
          : "";
    // Only registered, identity-checked replacements for broken provider URLs.
    if (!league.basketball()
        && !league.nationalTeams()
        && supplied.equals("https://a.espncdn.com/i/teamlogos/soccer/500/" + id + ".png")) {
      String alternate = footballBadge(id);
      if (!alternate.isEmpty()) return alternate;
      if (missing.contains(id)) return ClubMarks.current(id);
    }
    if (Web.allowed(supplied, true) && !NbaPortraits.allowed(supplied))
      return league.basketball() || league.nationalTeams()
          ? supplied
          : ClubMarks.preferred(id, supplied);
    if (!league.basketball()) {
      String alternate = footballBadge(id);
      return league.nationalTeams() || !alternate.isEmpty() ? alternate : ClubMarks.current(id);
    }
    String code = get("nba." + id, 3, "");
    return code.isEmpty() ? "" : "https://a.espncdn.com/i/teamlogos/nba/500/" + code + ".png";
  }

  String badge(League league, String id, org.json.JSONObject team) {
    String url = team.optString("logo").trim();
    if (!Web.allowed(url, true)) {
      for (org.json.JSONObject item : EspnFeed.list(team, "logos")) {
        String candidate = item.optString("href").trim();
        if (Web.allowed(candidate, true)) {
          url = candidate;
          break;
        }
      }
    }
    return badge(league, id, url.replace("/500/scoreboard/", "/500/"));
  }

  boolean otherTeam(boolean nba, String id, String label) {
    String sport = nba ? "nba." : "soccer.";
    String expected = sport + id;
    for (String[] row : rows.values()) {
      if (row[0].startsWith(sport)
          && !row[0].equals(expected)
          && (row[1].equals(label) || row.length >= 3 && row[2].equalsIgnoreCase(label)))
        return true;
    }
    return false;
  }

  Geography.City base(League league, Match.Team team) {
    return team == null || team.former || league == null || league.nationalTeams()
        ? null
        : bases.get(league.sport() + "." + team.id);
  }

  public Catalog(InputStream source) throws IOException {
    try (BufferedReader r = new BufferedReader(new InputStreamReader(source, "UTF-8"))) {
      String line;
      while ((line = r.readLine()) != null) {
        String[] fields = line.split("\\t", -1);
        if (fields.length > 1
            && (fields[0].equals("crests.soccer") || fields[0].equals("absent.soccer"))) {
          Collections.addAll(
              fields[0].equals("crests.soccer") ? published : missing, fields[1].split(" "));
          continue;
        }
        if (fields.length > 1) rows.put(fields[0], fields);
        // An NBA subtitle can supply a full team label without an ID. Translate only the
        // label, and retain the original if two checked translations disagree.
        if (fields.length >= 3
            && fields[0].startsWith("nba.")
            && fields[0].matches("nba[.][0-9]+")
            && !fields[1].trim().isEmpty()
            && !fields[1].equals("-")
            && !fields[2].trim().isEmpty()
            && !fields[2].equals("-")) {
          String key = fields[2].trim().toLowerCase(Locale.ROOT);
          String prior = nbaNames.get(key);
          nbaNames.put(key, prior == null || prior.equals(fields[1]) ? fields[1] : "");
        }
        if (fields[0].startsWith("honors.")) honours.add(fields);
        if (fields[0].startsWith("season.")) {
          int split = fields[0].lastIndexOf('.');
          League l = League.of(fields[0].substring(7, split));
          if (l != null) {
            if (!editions.containsKey(l)) editions.put(l, new ArrayList<>());
            int year = Integer.parseInt(fields[0].substring(split + 1));
            editions.get(l).add(year);
            if (!l.basketball()) FootballAward.index(footballAwards, l, year, fields);
          }
        }
        if (fields[0].startsWith("base.")) {
          Geography.City city = Geography.City.lookup(this, fields[0]);
          if (city != null) bases.put(fields[0].substring(5), city);
          rows.remove(fields[0]);
        }
      }
    }
  }

  /** Only provider identifiers ship in the UEFA index. Fetch the JPEG when it becomes visible. */
  String portrait(League league, String id) {
    if (!id.matches("[0-9]{1,16}")) return "";
    if (league.basketball())
      return "https://a.espncdn.com/i/headshots/nba/players/full/" + id + ".png";
    String[] row = rows.get("u." + id);
    return row == null || row.length != 3
        ? ""
        : "https://img.uefa.com/imgml/TP/players/" + row[1] + "/2027/324x324/" + row[2] + ".jpg";
  }

  Match.Player player(
      League l, org.json.JSONObject a, String number, String position, String[] stats) {
    String id = a.optString("id"), name = PlayerNames.full(a);
    if (name.isEmpty()) name = "–";
    String supplied = EspnFeed.obj(a, "headshot").optString("href");
    return player(l, id, name, PlayerNames.compact(a, name), number, position, supplied, stats, a);
  }

  Match.Player player(
      League l,
      String id,
      String name,
      String shortName,
      String number,
      String position,
      String supplied,
      String[] stats) {
    return player(l, id, name, shortName, number, position, supplied, stats, null);
  }

  private Match.Player player(
      League l,
      String id,
      String name,
      String shortName,
      String number,
      String position,
      String supplied,
      String[] stats,
      org.json.JSONObject athlete) {
    if (supplied.startsWith(NbaPortraits.BASE)) supplied = "";
    String indexed = portrait(l, id), legacy = get("p." + l.sport() + "." + id, 2, "");
    String first = !supplied.isEmpty() ? supplied : !legacy.isEmpty() ? legacy : indexed;
    String second =
        !indexed.isEmpty() && !first.equals(indexed)
            ? indexed
            : !first.equals(legacy) ? legacy : "";
    String nba = NbaPortraits.lookup(l, id, name, athlete);
    if (!nba.isEmpty()) {
      if (supplied.isEmpty() && first.equals(indexed)) {
        second = first;
        first = nba;
      } else second = nba;
    }
    return normalizePlayer(
        l, new Match.Player(id, name, shortName, number, position, first, second, stats));
  }

  Match.Player normalizePlayer(League l, Match.Player source) {
    String id = source.id, name = source.en, shortName = source.shortEn;
    String[] spellings = rows.get("spelling." + l.sport() + "." + id);
    if (spellings != null)
      for (int i = 2; i < spellings.length; i++) {
        if (!name.equals(spellings[i])) continue;
        shortName = PlayerNames.tail(spellings[1]);
        name = spellings[1];
        break;
      }
    String standard = PlayerNames.tail(name);
    if (shortName.isEmpty()
        || shortName.equals(name)
        || standard.endsWith(" " + shortName)
        || shortName.matches(".* (?:Jr[.]?|Sr[.]?|II|III|IV|V)")) shortName = standard;
    String[] compact = rows.get("compact." + l.sport() + "." + id);
    if (compact != null && compact[1].equals(name)) shortName = compact[2];
    if (name.equals(source.en) && shortName.equals(source.shortEn)) return source;
    return new Match.Player(
        id,
        name,
        shortName,
        source.number,
        source.position,
        source.photo,
        source.alternate,
        source.stats);
  }

  List<DataIndex.Entry> champions(League league) {
    List<DataIndex.Entry> out = new ArrayList<>();
    String prefix = "honors." + league.sport() + ".";
    for (String[] row : honours) {
      if (!row[0].startsWith(prefix) || row.length < 2 || !row[1].contains(league.key + "="))
        continue;
      String id = row[0].substring(prefix.length()), key = league.sport() + "." + id;
      String name = get(key, 2, "");
      if (name.isEmpty()) continue;
      String logo = badge(league, id, "");
      if (!league.basketball() && !league.nationalTeams()) logo = clubBadge(league, id);
      Match.Team team = Subject.team(id, name, get(key, 1, name), code(league, id, ""), logo);
      for (Archive.Award a : Archive.titles(row[1])) {
        if (!a.competition.equals(league.key)) continue;
        Match.Team winner = team;
        if (a.years.matches("[0-9]{4}")) {
          int year = Integer.parseInt(a.years);
          if (league.basketball()) winner = HistoricalTeams.season(team, year);
          else
            winner =
                league.nationalTeams()
                    ? FootballCrests.national(team, year)
                    : FootballCrests.season(team, year);
        }
        Subject subject = new Subject(league, winner, null);
        if (subject.valid()) out.add(new DataIndex.Entry(subject, a.years, "", null));
      }
    }
    Collections.sort(
        out,
        (a, b) ->
            a.year.equals(b.year)
                ? a.subject.key.compareTo(b.subject.key)
                : b.year.compareTo(a.year));
    return out;
  }

  String searchText(String text) {
    String query = Subject.fold(text);
    if (query.length() < 2) return text;
    String found = "";
    for (String[] row : rows.values()) {
      if (row.length < 3 || (!row[0].startsWith("nba.") && !row[0].startsWith("soccer."))) continue;
      if (!query.equals(Subject.fold(row[1]))) continue;
      if (!found.isEmpty() && !found.equals(row[2])) return text;
      found = row[2];
    }
    return found.isEmpty() ? text : found;
  }

  // Some football history rows and search subtitles contain just a name. Only translate
  // an unambiguous full label. Never infer a club ID, artwork or affiliation from text.
  private Map<String, String> footballNames;

  private synchronized String translateFootballName(String original) {
    if (footballNames == null) {
      footballNames = new HashMap<>();
      for (String[] row : rows.values()) {
        if (!row[0].startsWith("soccer.") || row.length < 3 || row[1].equals("-")) continue;
        String key = Subject.fold(row[2]);
        if (key.isEmpty()) continue;
        String previous = footballNames.get(key);
        footballNames.put(key, previous == null || previous.equals(row[1]) ? row[1] : "");
      }
    }
    String label = footballNames.get(Subject.fold(original));
    return label == null || label.isEmpty() ? original : label;
  }

  public String get(String key, int column, String fallback) {
    if (column == 1 && "nba.".equals(key) && fallback != null) {
      String name = nbaNames.get(fallback.trim().toLowerCase(Locale.ROOT));
      return name == null || name.isEmpty() ? fallback : name;
    }
    if (column == 1 && "soccer.".equals(key) && fallback != null && !fallback.isEmpty())
      return translateFootballName(fallback);
    String[] row = rows.get(key);
    return row == null || column >= row.length || row[column].isEmpty() || row[column].equals("-")
        ? fallback
        : row[column];
  }
}
