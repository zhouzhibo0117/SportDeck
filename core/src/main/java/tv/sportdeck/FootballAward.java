package tv.sportdeck;

import java.util.*;

/** Selected from the edition table. Local archive identities never go to player or photo APIs. */
final class FootballAward {
  final League league;
  final int year;
  final AwardType type;
  final String player, name, club, games, goals;

  private FootballAward(League l, int year, AwardType type, String[] p) {
    league = l;
    this.year = year;
    this.type = type;
    name = p[0];
    player = p[1];
    club = p[2];
    games = p.length == 5 ? p[3] : "";
    goals = p.length == 5 ? p[4] : "";
  }

  static void index(Map<String, List<FootballAward>> index, League l, int year, String[] fields) {
    for (int i = 1; i < fields.length; i++) {
      int eq = fields[i].indexOf('=');
      if (eq <= 0) continue;
      AwardType type = AwardType.valueOf(fields[i].substring(0, eq));
      for (String entry : fields[i].substring(eq + 1).split(";")) {
        String[] p = entry.split("~");
        if (p.length < 3 || type == AwardType.COACH) continue;
        if (!index.containsKey(p[1])) index.put(p[1], new ArrayList<>());
        index.get(p[1]).add(new FootballAward(l, year, type, p));
      }
    }
  }

  static Match.Team team(Catalog c, League l, String id, int year) {
    String key = "soccer." + id, name = c.get(key, 2, "");
    if (name.isEmpty()) return null;
    if (l == League.MLS) {
      if (id.equals("192") && year <= 2001)
        return Subject.team(id, "Tampa Bay Mutiny", "坦帕湾暴徒", "TB", "");
      if (id.equals("188") && year <= 2001)
        return Subject.team(id, "Miami Fusion", "迈阿密融合", "MIA", "");
    }
    String logo = l.nationalTeams() ? c.badge(l, id, "") : c.clubBadge(l, id);
    Match.Team result = Subject.team(id, name, c.get(key, 1, name), c.code(l, id, ""), logo);
    return l.nationalTeams()
        ? FootballCrests.national(result, year)
        : FootballCrests.season(result, year);
  }

  Match.Team team(Catalog c) {
    return team(c, league, club, year);
  }

  Archive.Award honour(Catalog c) {
    Match.Team team = team(c);
    // Keep tournament-specific captions for grouping with older provider records.
    String title = league.compact(true) + " · " + type.text(true, league);
    if (type == AwardType.BEST && league == League.EURO) title = "EURO Player of the Tournament";
    if (type == AwardType.BEST && league == League.CHAMPIONS)
      title = "Champions League Player of the Season";
    if (type == AwardType.FINALS && league == League.NATIONS)
      title = "Nations League Player of the Finals";
    if (type == AwardType.BALL && league == League.CLUB_WORLD) title = "Club World Cup Golden Ball";
    return new Archive.Award(
        title,
        Integer.toString(year),
        team.en,
        "",
        league.compact(false) + " · " + type.text(false, league),
        team.zh,
        1,
        league,
        type);
  }
}
