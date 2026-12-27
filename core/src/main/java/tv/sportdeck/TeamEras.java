package tv.sportdeck;

import java.util.*;

/** The NBA record book and historical ESPN routing keys are distinct. */
final class TeamEras {
  private TeamEras() {}

  static void show(Deck d, Directory.Entry e) {
    String id = e.team.id;
    int selected = e.squadEdition > 0 ? e.squadEdition : HistoricalTeams.badgeYear(e.team);
    QuickMenu m = d.menu;
    m.start(Icon.SHIELD, d.tr("队名和队徽 · 赛季结束年", "Names and marks · season end years"));
    if (id.equals("3") || id.equals("30"))
      m.add(Icon.INFO, d.tr("夏洛特队史", "Charlotte history"), () -> {})
          .detail(
              d.tr(
                  "1988–2002 和 2004 年起，迁址后的新奥尔良单列",
                  "1988–2002 and 2004 onward. New Orleans is separate."));
    for (HistoricalTeams.Era era : HistoricalTeams.eras(id)) {
      String current = "";
      int first = era.first;
      for (int y = first; y <= era.last + 1; y++) {
        Match.Team team = y > era.last ? null : team(d, e.team, y);
        String source = team == null ? "" : SeasonMarks.preferred(team.logo);
        if (y == first) current = source;
        if (y > era.last || !Objects.equals(current, source)) {
          int year = y - 1;
          int date = selected >= first && selected <= year ? selected : year;
          Match.Team mark = team(d, e.team, date);
          if (current == null) mark = Subject.team(mark.id, mark.en, mark.zh, mark.abbr, "");
          Subject item = new Subject(League.NBA, mark, null);
          String stamp = first == year ? String.valueOf(year) : first + "–" + year;
          m.add(Icon.SHIELD, mark.name(d.english), () -> ProfilePeriod.visit(d, item, date))
              .detail(era.code)
              .team(mark)
              .value(stamp)
              .current(date == selected);
          first = y;
          current = source;
        }
      }
    }
  }

  private static Match.Team team(Deck d, Match.Team team, int year) {
    if (d.catalog != null) {
      Match.Team known = SeasonAwards.team(d.catalog, League.NBA, team.id, year);
      if (known != null) return known;
    }
    return HistoricalTeams.season(team, year);
  }
}
