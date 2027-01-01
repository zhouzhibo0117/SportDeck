package tv.sportdeck;

import java.util.*;

/** Individual archive defects, isolated from the live board, search, and other competitions. */
final class NbaPlayoffCorrections {
  private NbaPlayoffCorrections() {}

  // Source: https://github.com/fivethirtyeight/data/tree/master/nba-elo
  // NBA playoff home rows: game_id, ESPN home ID, home points, ESPN away ID, away points.
  // A trailing ESPN event ID identifies a conflicting entry to replace. A game_id without
  // that suffix is an omission. No ESPN ID or kickoff time is inferred for either case.
  private static final String[] CORRECTIONS = {
    "198405100NJN 17 97 15 98 40510015",
    "198405130BOS 2 121 18 104 40513002",
    "198604180DEN 7 133 22 126",
    "198604200DEN 7 106 22 108",
    "198604220POR 22 104 7 115",
    "198604240POR 22 112 7 116",
    "198606050HOU 10 111 2 96 60605002",
    "198606080BOS 2 114 10 97 60608010",
    "198704300HOU 10 113 22 101 70430010",
    "198705250SEA 25 102 13 133 70525013",
    "198706110BOS 2 123 13 108 70611013",
    "198706140LAL 13 106 2 93 70614002",
    "198805030CLE 5 110 4 102 80504005",
    "198805050CLE 5 97 4 91 80506005",
    "198805060UTA 26 111 22 96 80505026",
    "199006140POR 22 90 8 92 100614008",
    "199104300NYK 18 94 4 103 110430018",
    "200105060MIL 15 104 3 92",
    "200105080MIL 15 91 3 90",
    "200105270LAL 13 111 24 82",
    "200105300PHI 20 89 15 88",
    "200106010MIL 15 110 20 100",
    "200106030PHI 20 108 15 91",
    "200106060LAL 13 101 20 107",
    "200106080LAL 13 98 20 89",
    "200106100PHI 20 91 13 96",
    "200106130PHI 20 86 13 100"
  };

  static void apply(int year, List<Match> games) {
    if (games.isEmpty() || year > 2001) return;
    Map<String, Match.Team> teams = new HashMap<>();
    for (Iterator<Match> it = games.iterator(); it.hasNext(); ) {
      Match m = it.next();
      // Duplicate rows with a shifted date but the same clubs and scores. The remaining
      // spurious entries (e.g. 1997 East All-Stars) are excluded by the verified pair list.
      if (m.id.equals("190612021") || m.id.equals("200501028")) {
        it.remove();
        continue;
      }
      teams.put(m.home.id, m.home);
      teams.put(m.away.id, m.away);
    }
    if (year == 1986) {
      // Both participants disappear from the feed when an entire first-round series is missing.
      if (!teams.containsKey("22"))
        teams.put("22", Subject.team("22", "Portland Trail Blazers", "波特兰开拓者", "POR", ""));
      if (!teams.containsKey("7"))
        teams.put("7", Subject.team("7", "Denver Nuggets", "丹佛掘金", "DEN", ""));
    }
    for (String row : CORRECTIONS) {
      if (!row.startsWith(Integer.toString(year))) continue;
      String[] fields = row.split(" ");
      Match.Team home = scored(teams.get(fields[1]), fields[2]);
      Match.Team away = scored(teams.get(fields[3]), fields[4]);
      if (home == null || away == null) continue;
      String key = fields[0], day = key.substring(0, 8);
      boolean present = false;
      for (Iterator<Match> it = games.iterator(); it.hasNext(); ) {
        Match m = it.next();
        if (m.home.id.equals(home.id)
            && m.away.id.equals(away.id)
            && m.home.score == home.score
            && m.away.score == away.score
            && Dates.eventDate(m.start, 0).equals(day)) present = true;
        else if (fields.length == 6 && fields[5].equals(m.id)) it.remove();
      }
      if (present) continue;
      // A day key needs a sort position. Views format the source's civil date only.
      long sortKey =
          Dates.parse(year + "-" + day.substring(4, 6) + "-" + day.substring(6) + "T12:00Z");
      games.add(
          new Match(
              League.NBA,
              "br-" + key,
              sortKey,
              Match.State.FINAL,
              "STATUS_FINAL",
              "",
              0,
              home,
              away,
              "",
              "",
              "",
              "",
              new GameInfo(year, "post-season", 0, -1, -1, "", "")));
    }
  }

  private static Match.Team scored(Match.Team team, String points) {
    if (team == null) return null;
    return new Match.Team(
        team.id,
        team.en,
        team.zh,
        team.shortEn,
        team.abbr,
        team.logo,
        "",
        team.color,
        Integer.parseInt(points),
        -1,
        Collections.emptyList(),
        Collections.emptyMap(),
        team.former,
        team.alternateColor);
  }
}
