package tv.sportdeck;

import java.util.List;

final class RankVisuals {
  private RankVisuals() {}

  static String pageGroup(List<DataIndex.Entry> rows, int first, int limit) {
    if (first >= limit) return "";
    String group = rows.get(first).group;
    for (int i = first + 1; i < limit; i++) if (!group.equals(rows.get(i).group)) return "";
    return group;
  }

  // A combined ID is not a valid team route. Keep the season line on the player and
  // offer only the independently identified teams. Never divide his totals by club.
  static void membership(Deck d, Subject who, Rankings.Row row, long now) {
    int edition = d.browse.season;
    String[] ids = row.team.id.split("[+]");
    String label = ids.length + d.tr(" 队合计", " teams combined");
    d.menu.start(Icon.PEOPLE, row.player + " · " + label);
    Subject player = new Subject(who.league, row.team, row.athlete);
    if (player.valid() || row.athlete.id.startsWith("@nba"))
      d.menu.add(Icon.PEOPLE, d.tr("球员档案", "Player profile"), () -> {
        if (EarlyBasketball.card(d, row.athlete, edition, false, now)) return;
        d.visit(player);
        d.data.carrySeason(edition);
      }).player(who.league, row.athlete)
          .detail(RankingSeason.label(who.league, edition) + " · " + label)
          .value(d.browse.metric().title(d.english, who.league) + "  "
              + row.value(who.league.basketball() ? d.browse.metricIndex : 1, false));
    for (String id : ids) {
      Match.Team team = LeaderHistory.club(d.catalog, who.league, edition, id);
      if (team == null) continue;
      Subject club = new Subject(who.league, team, null);
      QuickMenu.Choice item = d.menu.add(Icon.JERSEY, team.name(d.english), () -> {
        if (club.valid()) ProfilePeriod.visit(d, club, edition);
      }).team(team);
      if (club.valid()) item.value(d.tr("球队档案", "Team profile"));
      else item.visual = (p, x, y, w, h, active) -> {
        p.left(team.name(p.en), x + 39, y + h / 2, w - 78, 29, p.ink);
        return true;
      };
    }
  }

  static boolean shared(Painter p, Match.Team team, float x, float y, float width) {
    if (!team.id.contains("+")) return false;
    Browse b = p.d.browse;
    String[] ids = team.id.split("[+]");
    float offset = 0;
    for (String id : ids) {
      if (id.startsWith("@") || id.isEmpty() || offset + 178 > width) continue;
      Match.Team club = LeaderHistory.club(p.d.catalog, b.league, b.ranking.edition, id);
      if (club == null || club.logo.isEmpty()) continue;
      p.badge(club, x + offset + 21, y, 42);
      offset += 50;
    }
    p.left(ids.length + p.t(" 队合计", " teams combined"),
        x + offset, y, width - offset, b.large ? 27 : 24, p.muted);
    return true;
  }
}
