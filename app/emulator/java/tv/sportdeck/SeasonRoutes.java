package tv.sportdeck;

import static tv.sportdeck.RemoteWalk.*;

/** Remote-only acceptance paths for historical teams, award recipients and second divisions. */
final class SeasonRoutes {
  private SeasonRoutes() {}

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
