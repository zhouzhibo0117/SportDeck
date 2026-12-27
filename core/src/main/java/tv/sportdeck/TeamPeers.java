package tv.sportdeck;

import java.util.*;

/** A season roster is evidence of roster membership, not of shared minutes. */
final class TeamPeers {
  private TeamPeers() {}

  static void stints(Deck d, Directory.Entry e, long now) {
    d.menu.start(Icon.PEOPLE, d.tr("按效力经历选择", "Choose a stint"));
    for (Archive.Side side : Archive.Side.values()) {
      for (CareerTeams.Stint row : e.shownBio().spells(side)) {
        if (!row.valid || row.start <= 0) continue;
        League route =
            e.team.id.equals(row.team.id)
                    && e.league.nationalTeams() == (side == Archive.Side.NATIONAL)
                ? e.league
                : row.route;
        if (route == null) continue;
        Subject team = new Subject(route, row.team, null);
        d.menu
            .add(row.team.name(d.english), () -> years(d, e, row, team, now))
            .team(row.team)
            .detail(side.label(d))
            .value(row.label(d));
      }
    }
    if (!d.menu.active()) d.menu.add(d.tr("暂无效力经历", "No team history available"), () -> {});
  }

  static void options(Deck d, Directory.Entry e, CareerTeams.Stint row, Subject team, long now) {
    d.menu.start(Icon.PEOPLE, row.team.name(d.english) + "   " + row.label(d));
    int year = selectedYear(e, row, team);
    if (year > 0)
      d.menu
          .add(Icon.SHIELD, d.tr("当季球队档案", "Team profile"), () -> visit(d, e, team, year, false))
          .value(RankingSeason.label(team.league, year));
    d.menu.add(Icon.PEOPLE, d.tr("当季队友", "Season teammates"), () -> years(d, e, row, team, now));
    if (year == 0)
      d.menu
          .add(Icon.INFO, d.tr("该段经历未覆盖所选赛季", "Selected season outside this stint"), () -> {})
          .value(RankingSeason.label(e.league, e.careerYear));
  }

  private static int selectedYear(Directory.Entry e, CareerTeams.Stint row, Subject team) {
    int y = e.careerYear;
    return row.start <= y && y <= row.end && team.league == e.league ? y : 0;
  }

  private static void years(
      Deck d, Directory.Entry e, CareerTeams.Stint row, Subject team, long now) {
    d.menu.start(Icon.JERSEY, row.team.name(d.english) + "  ·  " + team.league.label(d.english));
    d.menu.columns = 4;
    for (int y : RankingSeason.years(team.league, now)) {
      if (y < row.start || y > row.end || e.through && y > e.careerYear) continue;
      if (y == e.careerYear) d.menu.cursor = d.menu.items.size();
      d.menu
          .add(RankingSeason.label(team.league, y), () -> visit(d, e, team, y, true))
          .current(y == e.careerYear);
    }
    if (!d.menu.active()) {
      d.menu.columns = 1;
      d.menu.add(d.tr("效力期间暂无可查赛季", "No indexed season for this stint"), () -> {});
    }
  }

  static void visit(Deck d, Directory.Entry e, Subject team, int year, boolean peers) {
    if (year > 0 && d.catalog != null) {
      Match.Team period = SeasonAwards.team(d.catalog, team.league, team.team.id, year);
      if (period == null && team.league.basketball())
        period = HistoricalTeams.season(team.team, year);
      if (period != null) team = new Subject(team.league, period, null);
    }
    ProfilePeriod.visit(d, team, year);
    Directory.Entry club = d.directory.current;
    if (club == null || club == e) return;
    if (peers) {
      club.teammateOf = e.athlete.id;
      club.tab = 3;
    }
  }

  static String note(Deck d, Directory.Entry e) {
    List<Match.Player> people = e.squad();
    if (people.isEmpty()) return d.tr("暂无当季队友资料", "No teammate data for this season");
    String player = people.get(Deck.clamp(e.cursor[3], people.size())).id;
    int shared = 0;
    List<Match> checked = d.boards.games(e.league);
    if (d.held != null && d.held.league == e.league && d.boards.match(d.held.key) == null) {
      checked = new ArrayList<>(checked);
      checked.add(d.held);
    }
    for (Match m : checked) {
      if (m.state != Match.State.FINAL
          || m.context.year <= 0
          || ProfilePeriod.edition(m) != e.squadEdition) continue;
      Match.Detail detail = d.boards.details(m);
      if (detail == null) continue;
      for (int i = 0; i < 2; i++) {
        if (!m.team(i).id.equals(e.team.id)) continue;
        boolean a = false, b = false;
        for (Match.Player p : detail.sides[i].players) {
          if (m.nba()
              ? p.stats.length <= 6 || SeasonTotals.number(p.stats[6]) <= 0
              : p.stats.length < 9) continue;
          if (p.id.equals(e.teammateOf)) a = true;
          if (p.id.equals(player)) b = true;
        }
        if (a && b) shared++;
      }
    }
    return shared > 0
        ? d.tr("共同出场至少 ", "Both played in at least ")
            + shared
            + d.tr(" 场", shared == 1 ? " game" : " games")
        : d.tr("同季队友", "Same season roster");
  }
}
