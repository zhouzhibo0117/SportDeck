package tv.sportdeck;

import java.util.*;

/** Player awards require a personal record in CHAMPIONS.md. */
final class PlayerHonours {
  private PlayerHonours() {}

  static List<Archive.Award> read(Catalog names, League league, String id) {
    if (names == null) return Collections.emptyList();
    String entries = names.get("medals." + league.sport() + "." + id, 1, "");
    List<Archive.Award> list = new ArrayList<>();
    if (!league.basketball())
      for (FootballAward award : names.footballAwards(id)) list.add(award.honour(names));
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

  static void merge(Directory.Entry e, List<Archive.Award> items) {
    if (items.isEmpty()) return;
    Archive.Award focused = e.awards.isEmpty() ? null : e.awards.get(e.cursor[2]);
    for (Archive.Award item : items) {
      boolean known = false;
      for (Archive.Award saved : e.awards) {
        boolean sameCup = !item.competition.isEmpty() && item.competition.equals(saved.competition);
        boolean sameYear =
            item.years.equals(saved.years)
                || sameCup && endYear(item.years).equals(endYear(saved.years));
        if (sameYear
            && (sameCup
                || saved.title.equalsIgnoreCase(item.title)
                    && saved.competition.isEmpty() == item.competition.isEmpty())) {
          known = true;
          break;
        }
      }
      if (!known) e.awards.add(item);
    }
    Collections.sort(e.awards, (a, b) -> endYear(b.years).compareTo(endYear(a.years)));
    if (focused != null && e.cursor[2] > 0) e.cursor[2] = e.awards.indexOf(focused);
  }

  private static String endYear(String value) {
    if (value.matches("[0-9]{4}[-/][0-9]{4}")) return value.substring(5);
    if (value.matches("[0-9]{4}[-/][0-9]{2}")) return value.substring(0, 2) + value.substring(5);
    return value;
  }
}
