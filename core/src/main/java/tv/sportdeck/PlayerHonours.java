package tv.sportdeck;

import java.util.*;
import java.util.regex.Pattern;

/** Player awards require a personal record in CHAMPIONS.md. */
final class PlayerHonours {
  private PlayerHonours() {}

  static List<Archive.Award> read(Catalog names, League league, String id) {
    if (names == null) return Collections.emptyList();
    String entries = names.get("medals." + league.sport() + "." + id, 1, "");
    List<Archive.Award> list = new ArrayList<>();
    if (league.basketball()) basketball(names, id, list);
    else for (FootballAward award : names.footballAwards(id)) list.add(award.honour(names));
    if (entries.isEmpty()) return list;
    for (String entry : entries.split("[|]")) {
      String[] fields = entry.split(":", -1);
      if (fields.length != 3 || !fields[0].matches("[0-9]{4}")) continue;
      String year = fields[0], key = fields[1], club = fields[2];
      Trophy cup = Trophy.find(key);
      String en = cup == null ? names.get("award." + key, 2, "") : cup.title(true, year);
      String zh = cup == null ? names.get("award." + key, 1, "") : cup.title(false, year);
      if (en.isEmpty() || zh.isEmpty()) continue;
      String team = club.isEmpty() ? "" : names.get(league.sport() + "." + club, 2, "");
      String teamZh = club.isEmpty() ? "" : names.get(league.sport() + "." + club, 1, "");
      if (!club.isEmpty() && team.isEmpty()) continue;
      list.add(new Archive.Award(en, year, team, team.isEmpty() ? "" : key, zh, teamZh));
    }
    return list;
  }

  // Look up only the authenticated player ID. Avoid a second resident index of season rows.
  private static void basketball(Catalog names, String id, List<Archive.Award> list) {
    if (!id.matches("[1-9][0-9]{0,15}")) return;
    String token = "~" + id + "~";
    for (int year : names.awardYears(League.NBA)) {
      String[] fields = names.awards(League.NBA, year);
      for (int i = 1; i < fields.length; i++) {
        String field = fields[i];
        if (!field.contains(token)) continue;
        int eq = field.indexOf('=');
        AwardType type = AwardType.valueOf(field.substring(0, eq));
        if (type == AwardType.EXEC || type == AwardType.COACH || type == AwardType.TITLE) continue;
        for (String winner : field.substring(eq + 1).split(";")) {
          if (!winner.contains(token)) continue;
          String[] p = winner.split("~");
          if (p.length != 3 || !p[1].equals(id)) continue;
          Match.Team team = SeasonAwards.team(names, League.NBA, p[2], year);
          if (team != null) list.add(new Archive.Award(type, "" + year, team.en, team.zh, 1));
        }
      }
    }
  }

  // Only recognise complete NBA award names. Never strip punctuation from arbitrary honours.
  private static final Pattern SEPARATORS = Pattern.compile("[\\s\\p{Zs}\\p{Pd}]+");
  private static final Map<String, AwardType> NBA = nbaNames();

  private static Map<String, AwardType> nbaNames() {
    Map<String, AwardType> names = new HashMap<>();
    for (AwardType type :
        new AwardType[] {
          AwardType.MVP,
          AwardType.FMVP,
          AwardType.DEF,
          AwardType.ROY,
          AwardType.SIX,
          AwardType.MIP,
          AwardType.CLUTCH,
          AwardType.EAST,
          AwardType.WEST,
          AwardType.STAR,
          AwardType.CUP,
          AwardType.ALL1,
          AwardType.ALL2,
          AwardType.ALL3,
          AwardType.STOP1,
          AwardType.STOP2,
          AwardType.ROOK1,
          AwardType.ROOK2,
          AwardType.CUPTEAM,
          AwardType.HUSTLE,
          AwardType.MATE,
          AwardType.SPORT,
          AwardType.JWK,
          AwardType.SOCIAL
        }) {
      String name = normalized(type.text(true));
      names.put(name, type);
      // NBA All-Defensive First Team, All Defensive 1st Team, etc.
      if (!name.contains("nba")) names.put("nba " + name, type);
    }
    names.put("mvp", AwardType.MVP);
    names.put("nba mvp", AwardType.MVP);
    names.put("nba finals most valuable player", AwardType.FMVP);
    names.put("all star mvp", AwardType.STAR);
    names.put("nba all star mvp", AwardType.STAR);
    names.put("nba all star game most valuable player", AwardType.STAR);
    names.put("twyman stokes teammate of the year award", AwardType.MATE);
    return names;
  }

  private static String normalized(String title) {
    return SEPARATORS
        .matcher(title.toLowerCase(Locale.ROOT))
        .replaceAll(" ")
        .trim()
        .replace(" 1st team", " first team")
        .replace(" 2nd team", " second team")
        .replace(" 3rd team", " third team");
  }

  static AwardType nbaType(String title) {
    return NBA.get(normalized(title));
  }

  /** Resolve both feed spellings before grouping, counting, or translating the award. */
  static Archive.Award canonical(League league, Archive.Award a) {
    if (!league.basketball() || !a.competition.isEmpty() || a.nba != null) return a;
    AwardType type = nbaType(a.title);
    return type == null ? a : new Archive.Award(type, a.years, a.team, a.teamZh, a.count);
  }

  static void merge(Directory.Entry e, List<Archive.Award> items) {
    if (items.isEmpty()) return;
    for (Archive.Award raw : items) add(e.awards, canonical(e.league, raw));
    Collections.sort(
        e.awards, (a, b) -> HonourList.year(b.years).compareTo(HonourList.year(a.years)));
    e.honours.refresh();
  }

  // A biography total includes any independently dated wins. Keep only its undated balance.
  private static void add(List<Archive.Award> records, Archive.Award item) {
    String key = HonourList.key(item);
    int known = 0, balance = -1;
    for (int i = 0; i < records.size(); i++) {
      Archive.Award saved = records.get(i);
      if (!key.equals(HonourList.key(saved))) continue;
      if (saved.years.isEmpty()) balance = i;
      else if (HonourList.same(item, saved)) return;
      known += saved.count;
    }
    if (item.years.isEmpty()) {
      int missing = item.count - known;
      if (missing <= 0) return;
      if (balance < 0) records.add(undated(item, missing));
      else {
        Archive.Award old = records.get(balance);
        records.set(balance, undated(old, old.count + missing));
      }
      return;
    }
    if (balance >= 0) {
      Archive.Award old = records.get(balance);
      if (old.count == 1) records.remove(balance);
      else records.set(balance, undated(old, old.count - 1));
    }
    records.add(item);
  }

  private static Archive.Award undated(Archive.Award a, int count) {
    if (a.count == count) return a;
    return new Archive.Award(
        a.title, "", a.team, a.competition, a.titleZh, a.teamZh, count, a.league, a.type);
  }
}
