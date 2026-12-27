package tv.sportdeck;

import java.util.*;

/** A direct jump to each award in this edition, including ties and team selections. */
final class AwardCoverage {
  static void open(SeasonAwards a) {
    Deck d = a.d;
    Map<AwardType, Integer> counts = new LinkedHashMap<>();
    for (SeasonAwards.Row row : a.edition) {
      Integer previous = counts.get(row.type);
      counts.put(row.type, previous == null ? 1 : previous + 1);
    }
    QuickMenu m = d.menu;
    m.start(Icon.INFO, RankingSeason.label(a.league, a.year) + "   ·   " + a.label(3));
    for (Map.Entry<AwardType, Integer> entry : counts.entrySet()) {
      AwardType type = entry.getKey();
      boolean team = type == AwardType.TITLE;
      m.add(
              team ? Icon.CUP : type.group == 2 ? Icon.PEOPLE : Icon.MEDAL,
              type.label(d),
              () -> a.select(type))
          .award(Archive.Award.season(a.league, type, a.year))
          .value(String.valueOf(entry.getValue()));
    }
    if (counts.isEmpty()) {
      m.add(
          Icon.CALENDAR,
          d.tr("选择其他赛季", "Choose another season"),
          () -> {
            a.header = 0;
            a.activate();
          });
    }
  }

  private AwardCoverage() {}
}
