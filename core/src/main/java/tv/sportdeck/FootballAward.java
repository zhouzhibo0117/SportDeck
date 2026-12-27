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
      if (id.equals("185") && year < 2005)
        return Subject.team(id, "Dallas Burn", "达拉斯燃烧", "DAL", "");
      if (id.equals("191") && year < 2000)
        return Subject.team(id, "San Jose Clash", "圣何塞冲击", "SJ", "");
      if (id.equals("186") && year < 2011)
        return Subject.team(id, "Kansas City Wizards", "堪萨斯城巫师", "KC", "");
      if (id.equals("9720") && year < 2021)
        return Subject.team(id, "Montreal Impact", "蒙特利尔冲击", "MTL", "");
      if (id.equals("190") && year < 2006)
        return Subject.team(id, "MetroStars", "纽约大都会明星", "MET", "");
      if (id.equals("192") && year <= 2001)
        return Subject.team(id, "Tampa Bay Mutiny", "坦帕湾暴徒", "TB", "");
      if (id.equals("188") && year <= 2001)
        return Subject.team(id, "Miami Fusion", "迈阿密融合", "MIA", "");
    }
    String logo = c.badge(l, id, "");
    if (l.nationalTeams()) {
      String code = c.get("national.soccer." + id, 1, "").toLowerCase(Locale.US);
      if (!code.isEmpty())
        logo = "https://a.espncdn.com/i/teamlogos/countries/500/" + code + ".png";
    } else if (logo.isEmpty()) logo = "https://a.espncdn.com/i/teamlogos/soccer/500/" + id + ".png";
    Match.Team result = Subject.team(id, name, c.get(key, 1, name), "", logo);
    return l.nationalTeams() ? result : FootballCrests.season(result, year);
  }

  Match.Team team(Catalog c) {
    return team(c, league, club, year);
  }

  Archive.Award honour(Catalog c) {
    Match.Team team = team(c);
    // Keep the tournament-specific titles used by the individual trophy renderer.
    String title = league.compact(true) + " · " + type.text(true);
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
        league.compact(false) + " · " + type.text(false),
        team.zh);
  }
}
