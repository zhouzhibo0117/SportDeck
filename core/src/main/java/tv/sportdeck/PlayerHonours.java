package tv.sportdeck;

import java.util.*;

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
          if (team != null)
            list.add(
                new Archive.Award(
                    type.text(true), "" + year, team.en, "", type.text(false), team.zh));
        }
      }
    }
  }

  static AwardType nbaType(String title) {
    switch (title) {
      case "MVP":
        return AwardType.MVP;
      case "NBA Eastern Conference Finals MVP":
        return AwardType.EAST;
      case "NBA Western Conference Finals MVP":
        return AwardType.WEST;
      case "All-Star MVP":
        return AwardType.STAR;
      case "NBA Cup All-Tournament Team":
        return AwardType.CUPTEAM;
      case "All-NBA 1st Team":
        return AwardType.ALL1;
      case "All-NBA 2nd Team":
        return AwardType.ALL2;
      case "All-NBA 3rd Team":
        return AwardType.ALL3;
      case "All-Rookie 1st Team":
        return AwardType.ROOK1;
      case "All-Rookie 2nd Team":
        return AwardType.ROOK2;
      case "All-Defensive 1st Team":
        return AwardType.STOP1;
      case "All-Defensive 2nd Team":
        return AwardType.STOP2;
      case "Defensive Player of the Year":
        return AwardType.DEF;
      case "Sixth Man of the Year":
        return AwardType.SIX;
      case "Clutch Player of the Year":
        return AwardType.CLUTCH;
      case "Twyman-Stokes Teammate of the Year Award":
        return AwardType.MATE;
      case "NBA Sportsmanship Award":
        return AwardType.SPORT;
      default:
        for (AwardType type : AwardType.TYPES) if (type.text(true).equals(title)) return type;
        return null;
    }
  }

  static void merge(Directory.Entry e, List<Archive.Award> items) {
    if (items.isEmpty()) return;
    for (Archive.Award item : items) {
      boolean known = false;
      for (Archive.Award saved : e.awards)
        if (HonourList.same(item, saved)) {
          known = true;
          break;
        }
      if (known) continue;
      // A biography total may already include independently dated awards. The reply order
      // must not affect the count. Retain only the undated balance once an edition is known.
      int remaining = item.count;
      String key = HonourList.key(item);
      for (ListIterator<Archive.Award> it = e.awards.listIterator(); it.hasNext(); ) {
        Archive.Award a = it.next();
        if (!key.equals(HonourList.key(a))) continue;
        if (item.years.isEmpty()) remaining -= a.count;
        else if (a.years.isEmpty()) {
          if (a.count == 1) it.remove();
          else it.set(undated(a, a.count - 1));
        }
      }
      if (remaining > 0) e.awards.add(remaining == item.count ? item : undated(item, remaining));
    }
    Collections.sort(
        e.awards, (a, b) -> HonourList.year(b.years).compareTo(HonourList.year(a.years)));
    e.honours.refresh();
  }

  private static Archive.Award undated(Archive.Award a, int count) {
    return new Archive.Award(a.title, "", a.team, a.competition, a.titleZh, a.teamZh, count);
  }
}
