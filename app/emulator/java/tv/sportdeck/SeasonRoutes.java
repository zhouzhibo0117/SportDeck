package tv.sportdeck;

import static tv.sportdeck.RemoteWalk.*;

/** Remote-only acceptance paths for historical teams, award recipients and second divisions. */
final class SeasonRoutes {
  private SeasonRoutes() {}

  static int rebounds(RemoteWalk r) throws Exception {
    r.competition(League.NBA);
    r.season(2022);
    r.key(D, R, R);
    for (int i = 0; i < 2; i++) {
      if (i == 1) r.key(OK);
      r.ready();
      String leader = i == 0 ? "Rudy Gobert" : "Nikola Jokić";
      String playerId = i == 0 ? "3032976" : "3112335";
      String value = i == 0 ? "14.7" : "1019";
      r.expect(
          "2022 " + leader,
          d ->
              d.browse.hasRows()
                  && d.browse.ranking.edition == 2022
                  && d.rankingRows().get(0).athlete.id.equals(playerId)
                  && d.rankingRows().get(0).athlete.en.equals(leader)
                  && value.equals(d.rankingRows().get(0).cells[2]));
      r.shot("rebounds-" + i);
    }
    return r.presses;
  }

  static int early(RemoteWalk r) throws Exception {
    r.competition(League.NBA);
    r.season(1962);
    r.ready();
    r.expect("early standings", d -> d.browse.ranking.edition == 1962 && !d.data.draw());
    r.key(D, R);
    r.ready();
    r.await(
        "50.4 per game",
        d ->
            d.browse.hasRows()
                && d.rankingRows().get(0).player.equals("Wilt Chamberlain")
                && d.rankingRows().get(0).cells[1].equals("50.4"));
    r.shot("early-average");
    r.key(OK);
    r.await(
        "4029 points",
        d ->
            d.browse.hasRows()
                && d.browse.totals
                && d.rankingRows().get(0).cells[1].equals("4029"));
    r.shot("early-total");
    r.key(R, R, R);
    r.await(
        "unrecorded steals",
        d ->
            d.browse.ranking != null
                && d.browse.ranking.metric.average() == Rankings.Metric.STL
                && !d.browse.hasRows());
    r.shot("early-steals");
    return r.presses;
  }

  static int goals(RemoteWalk r) throws Exception {
    r.competition(League.CHAMPIONS);
    r.season(2012);
    r.key(D, R);
    r.await(
        "European goal leaderboard",
        d ->
            d.browse.hasRows()
                && d.browse.ranking.metric == Rankings.Metric.GOALS
                && d.rankingRows().get(0).cells[1].equals("14"));
    r.shot("messi-goals");
    r.key(D, OK);
    r.expect(
        "linked scorer",
        d -> d.directory.current != null && d.directory.current.athlete.en.equals("Lionel Messi"));
    r.key(BACK);
    r.expect("same scorer", d -> d.pick == 0 && d.browse.season == 2012);
    return r.presses;
  }

  private static void honours(RemoteWalk r, String name) throws Exception {
    r.await(
        "honours ready",
        d ->
            d.directory.current != null
                && d.directory.current.tab == 2
                && d.directory.current.awards.size() > 2
                && !d.directory.current.busy());
    r.shot(name + "-timeline");
    r.key(OK);
    r.expect(
        "grouped titles",
        d ->
            d.directory.current.honours.grouped
                && d.directory.current.count() < d.directory.current.awards.size());
    r.shot(name + "-grouped");
    r.key(D);
    for (int i = 0;
        i < 30
            && r.read(
                d -> {
                  Directory.Entry e = d.directory.current;
                  return e.honours.rows().get(e.cursor[2]).size() == 1;
                });
        i++) r.key(D);
    r.key(OK);
    r.expect("multiple seasons", d -> d.menu.active() && d.menu.items.size() > 1);
    r.shot(name + "-seasons");
    r.key(D, OK);
    r.expect(
        "go to season",
        d ->
            !d.menu.active()
                && !d.directory.current.honours.grouped
                && d.directory.current.honours.active);
    if (name.equals("bulls")) {
      r.expect(
          "1997 title",
          d ->
              d.studio.screen != null
                  && d.studio.screen.view == Studio.View.TITLE_PATH
                  && d.studio.screen.year == 1997);
      r.await("title data", d -> d.studio.screen.data != null);
      r.shot("beta-title");
      r.key(BACK);
      r.expect("same title", d -> d.studio.screen == null && d.directory.current.honours.active);
    }
    r.key(BACK, BACK);
    r.expect("exit profile", d -> d.directory.current == null);
  }

  static int clubTitles(RemoteWalk r) throws Exception {
    r.competition(League.NBA);
    r.season(2012);
    r.ready();
    r.key(D, D, OK, R, R);
    honours(r, "bulls");
    r.expect("return to original row", d -> d.pick == 0 && d.browse.season == 2012);
    return r.presses;
  }

  static int playerTitles(RemoteWalk r) throws Exception {
    r.competition(League.NBA);
    r.season(2013);
    r.key(R, R, R, OK, D, OK, L);
    honours(r, "james");
    r.expect("return to MVP", d -> d.data.view == DataHub.AWARDS && d.data.awards.at == 1);
    return r.presses;
  }

  static int matchPreview(RemoteWalk r) throws Exception {
    r.tab(5);
    r.key(PREV, OK);
    r.expect("center search", d -> d.studio.screen.view == Studio.View.FIND);
    for (int i = 0;
        i < 4
            && !r.read(d -> d.studio.selected() != null && d.studio.selected().icon == Icon.CLOCK);
        i++) r.key(D);
    r.key(OK);
    r.expect(
        "evening match preview",
        d -> d.studio.screen != null && d.studio.screen.view == Studio.View.TONIGHT);
    r.await("list of matches", d -> d.studio.selected() != null);
    // An empty local evening has an explicit schedule action instead of a matchup.
    if (r.read(d -> d.studio.selected().game == null)) {
      r.expect("full schedule fallback", d -> d.studio.selected().icon == Icon.CALENDAR);
      r.shot("evening-empty");
    } else {
      android.os.SystemClock.sleep(1800);
      r.shot("search-match");
    }
    r.key(BACK);
    r.expect(
        "return to search",
        d -> d.studio.screen != null && d.studio.screen.view == Studio.View.FIND);
    return r.presses;
  }

  static int shared(RemoteWalk r) throws Exception {
    r.competition(League.WORLD);
    r.season(1998);
    r.key(D, R, R);
    r.await(
        "six joint leaders",
        d ->
            d.browse.hasRows()
                && d.browse.ranking.metric == Rankings.Metric.ASSISTS
                && d.rankingRows().size() == 6);
    r.expect("tie at first", d -> d.rankingRows().get(5).rank == 1);
    r.shot("assists-1998");
    r.key(D, OK);
    r.expect("local historical record", d -> d.menu.active());
    r.key(BACK);
    r.expect(
        "same World Cup edition", d -> !d.menu.active() && d.pick == 0 && d.browse.season == 1998);
    return r.presses;
  }

  static int vintage(RemoteWalk r) throws Exception {
    r.competition(League.NBA);
    r.season(1995);
    r.ready();
    r.key(D, D);
    for (int i = 0; i < 16 && !r.read(d -> "14".equals(d.rankingRows().get(d.pick).team.id)); i++)
      r.key(D);
    r.expect("Heat in Eastern standings", d -> "14".equals(d.rankingRows().get(d.pick).team.id));
    r.key(OK);
    r.expect(
        "original Heat artwork",
        d ->
            d.directory.current != null
                && SeasonMarks.design(SeasonMarks.preferred(d.directory.current.team.logo))
                    .equals("MIA1989"));
    android.os.SystemClock.sleep(2800);
    r.shot("heat-1995");
    r.key(BACK);
    r.expect("return to standings", d -> d.browse.season == 1995 && d.pick >= 0);
    return r.presses;
  }

  static int night(RemoteWalk r) throws Exception {
    r.competition(League.NBA);
    r.season(2012);
    r.await("2012 standings", d -> d.browse.hasRows() && d.browse.ranking.edition == 2012);
    r.key(D, D);
    android.os.SystemClock.sleep(3500);
    r.shot("east");
    for (String id : new String[] {"4", "14"}) {
      for (int i = 0; i < 30 && !r.read(d -> id.equals(d.rankingRows().get(d.pick).team.id)); i++)
        r.key(D);
      r.expect("2012 team " + id, d -> id.equals(d.rankingRows().get(d.pick).team.id));
      r.key(OK);
      r.expect(
          "season identity",
          d ->
              d.directory.current != null
                  && id.equals(d.directory.current.team.id)
                  && d.directory.current.squadEdition == 2012
                  && HistoricalTeams.allowed(d.directory.current.team.logo));
      android.os.SystemClock.sleep(2000);
      r.shot(id.equals("4") ? "bulls" : "heat");
      r.key(BACK);
      r.expect("return to standings", d -> d.browse.season == 2012 && d.pick >= 0);
    }
    return r.presses;
  }

  static int bobcats(RemoteWalk r) throws Exception {
    r.competition(League.NBA);
    r.season(2012);
    r.await("2012 standings", d -> d.browse.hasRows() && d.browse.ranking.edition == 2012);
    r.key(L, L, OK);
    r.await("2012 directory", d -> d.data.view == DataHub.BOOK && d.data.book.count() == 30);
    int club =
        r.read(
            d -> {
              SquadBook book = d.data.book;
              for (int i = 1; i <= book.count(); i++) if ("30".equals(book.team(i).id)) return i;
              throw new AssertionError("Missing Charlotte in 2012");
            });
    for (int i = 1; i < club; i++) r.key(D);
    r.expect("Charlotte selected", d -> d.data.book.club == club && d.data.book.edition == 2012);
    r.await("Charlotte roster", d -> !d.data.book.rows.isEmpty());
    r.shot("bobcats-roster");
    r.key(OK);
    r.expect(
        "Charlotte identity",
        d -> {
          Directory.Entry entry = d.directory.current;
          return entry != null
              && !entry.person()
              && "30".equals(entry.team.id)
              && "Charlotte Bobcats".equals(entry.team.en)
              && "夏洛特山猫".equals(entry.team.zh)
              && entry.badgeYear == 2012;
        });
    r.shot("bobcats-profile");
    r.key(L);
    r.await(
        "Charlotte season squad",
        d ->
            d.directory.current.tab == 3
                && d.directory.current.squadEdition == 2012
                && d.directory.current.count() > 0);
    r.shot("bobcats-squad");
    r.key(OK);
    r.expect(
        "player season",
        d -> d.directory.current.person() && d.directory.current.careerYear == 2012);
    r.key(BACK);
    r.key(BACK);
    r.expect(
        "back to Charlotte",
        d ->
            d.directory.current == null
                && d.data.view == DataHub.BOOK
                && d.data.book.club == club
                && d.browse.season == 2012);
    return r.presses;
  }

  static int awards(RemoteWalk r) throws Exception {
    r.competition(League.NBA);
    r.season(2024);
    r.key(R, R, R, OK);
    r.expect("2024 awards", d -> d.data.view == DataHub.AWARDS && d.data.awards.year == 2024);
    r.key(U, R, R, R, OK);
    r.expect(
        "award categories",
        d ->
            d.menu.active()
                && d.menu.items.stream()
                    .allMatch(i -> i.detail.isEmpty() && i.value.matches("[0-9]+")));
    r.shot("award-categories");
    r.key(BACK, L, L, L, D);
    r.shot("nba-awards");
    r.key(D, OK);
    r.expect(
        "2024 MVP",
        d ->
            d.directory.current.person()
                && "3112335".equals(d.directory.current.athlete.id)
                && d.directory.current.careerYear == 2024);
    r.key(BACK, U, U, R, OK, D, D, OK);
    r.expect("teams", d -> d.data.awards.group == 2 && d.data.awards.rows.size() >= 35);
    r.shot("all-nba");
    r.key(NEXT, PREV, L);
    r.expect("preserve selection", d -> d.data.awards.year == 2023 && d.data.awards.group == 2);
    r.key(BACK);
    r.expect(
        "table year unchanged", d -> d.data.cursor == DataHub.TITLES && d.browse.season == 2024);
    return r.presses;
  }

  static int second(RemoteWalk r) throws Exception {
    r.competition(League.CHAMPIONSHIP);
    r.season(2025);
    r.await("English second tier", d -> d.browse.hasRows() && d.browse.ranking.edition == 2025);
    r.shot("championship-table");
    r.key(R, R, OK);
    r.expect(
        "Leeds",
        d ->
            d.data.view == DataHub.AWARDS
                && d.data.awards.year == 2025
                && d.data.awards.rows.get(0).subject.team.en.contains("Leeds"));
    r.shot("championship-awards");
    r.key(D, OK);
    r.expect(
        "Hamer",
        d -> d.directory.current != null && "236912".equals(d.directory.current.athlete.id));
    r.key(BACK, D, OK);
    r.expect("coaches by year", d -> d.menu.active() && d.menu.items.size() >= 5);
    r.key(BACK, U, U, U, OK);
    r.expect("seasons", d -> d.menu.active() && d.menu.items.size() >= 22);
    return r.presses;
  }

  static int divisions(RemoteWalk r) throws Exception {
    r.firstLeague();
    for (int i = 0; i < League.SERIE_B.position(); i++) r.key(D);
    r.expect("Italian second flight", d -> d.browse.league == League.SERIE_B);
    r.await("Serie B table", d -> d.browse.hasRows());
    android.os.SystemClock.sleep(5500);
    r.shot("division-marks");
    r.key(D, D);
    r.await("Ligue 2 table", d -> d.browse.league == League.LIGUE_2 && d.browse.hasRows());
    android.os.SystemClock.sleep(5500);
    r.shot("ligue-two");
    return r.presses;
  }

  static int timeline(RemoteWalk r) throws Exception {
    r.competition(League.NBA);
    r.season(2013);
    r.key(R, R, R, OK, D, OK);
    r.expect(
        "James", d -> d.directory.current != null && d.directory.current.athlete.id.equals("1966"));
    r.await(
        "Cleveland return",
        d -> d.directory.current.bio != null && d.directory.current.bio.clubs.size() >= 4);
    r.key(D);
    r.expect(
        "newest first",
        d ->
            d.directory.current.career.active()
                && d.directory.current.bio.clubs.get(0).start >= 2018);
    android.os.SystemClock.sleep(5500);
    r.shot("james-career");
    r.key(NEXT);
    android.os.SystemClock.sleep(3800);
    r.shot("james-early");
    r.key(BACK, BACK);
    r.expect("same MVP", d -> d.data.view == DataHub.AWARDS && d.data.awards.at == 1);
    return r.presses;
  }

  static int salah(RemoteWalk r) throws Exception {
    r.competition(League.PREMIER);
    r.season(2025);
    r.key(R, R, OK);
    r.shot("pl-awards");
    r.key(D, OK);
    r.expect(
        "Salah award club",
        d ->
            d.directory.current != null
                && d.directory.current.athlete.id.equals("173896")
                && d.directory.current.team.id.equals("364")
                && d.directory.current.careerYear == 2025);
    r.await(
        "club and country",
        d ->
            d.directory.current.bio != null
                && !d.directory.current.bio.national.isEmpty()
                && !d.directory.current.bio.clubs.isEmpty());
    r.key(D, R);
    android.os.SystemClock.sleep(5500);
    r.shot("salah-career");
    r.key(BACK, BACK);
    r.expect("same recipient", d -> d.data.awards.at == 1 && d.directory.current == null);
    r.key(U, U, R, OK);
    r.expect("past winners action", d -> d.menu.active());
    r.key(D, D, OK, OK);
    r.expect("past winners list", d -> d.menu.active() && d.menu.items.size() > 25);
    return r.presses;
  }

  static int legends(RemoteWalk r) throws Exception {
    r.competition(League.LIGA);
    // The prize archive goes back further than the provider's standings.
    r.key(R, R, R, R, R, OK, U, OK);
    r.expect("award years", d -> d.menu.active() && d.data.view == DataHub.AWARDS);
    int index = r.read(d -> d.data.awards.years.indexOf(2000));
    r.expect("Pichichi 1999/00", d -> index >= 0 && d.menu.cursor == 0);
    for (int i = 0; i < index / 4; i++) r.key(D);
    for (int i = 0; i < index % 4; i++) r.key(R);
    r.key(OK);
    r.expect("independent edition", d -> d.data.awards.year == 2000);
    r.key(D, OK);
    r.expect(
        "archive player",
        d ->
            d.data.awards.archive != null && d.data.awards.archive.selected().name.equals("Salva"));
    r.shot("archive-winner");
    r.key(OK);
    r.expect(
        "archive club",
        d -> d.directory.current != null && d.directory.current.team.id.equals("87"));
    r.key(BACK, BACK);
    r.expect("archive return", d -> d.data.awards.archive == null && d.data.awards.at == 1);
    return r.presses;
  }

  static int roster(RemoteWalk r) throws Exception {
    r.competition(League.PREMIER);
    r.season(2016);
    r.key(R, R, OK, OK, L);
    r.await(
        "Leicester roster",
        d ->
            d.directory.current != null
                && d.directory.current.tab == 3
                && d.directory.current.squadEdition == 2016
                && d.directory.current.roster != null
                && d.directory.current.roster.year == 2015
                && d.directory.current.squad().stream().anyMatch(p -> p.en.contains("Vardy")));
    r.shot("leicester-roster");
    r.key(BACK);
    r.expect("back to awards", d -> d.data.view == DataHub.AWARDS && d.data.awards.year == 2016);
    return r.presses;
  }
}
