package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;
import static tv.sportdeck.RemoteWalk.*;

/** D-pad only. Inspect the actual Activity and restore the previous settings between routes. */
final class BetaRoutes {
  private final RemoteWalk w;

  BetaRoutes(RemoteWalk walk) {
    w = walk;
  }

  void option(Icon icon) {
    int index =
        w.read(
            d -> {
              for (int i = 0; i < d.menu.items.size(); i++)
                if (d.menu.items.get(i).icon == icon) return i;
              return -1;
            });
    if (index < 0)
      throw new AssertionError("Missing action " + icon + " in " + w.read(d -> d.menu.title));
    int delta = index - w.read(d -> d.menu.cursor);
    for (int i = 0; i < Math.abs(delta); i++) w.key(delta < 0 ? U : D);
    w.key(OK);
  }

  /** Open the 2006/07 Hornets from the team directory, then return to the same season. */
  int hornets(boolean english) throws Exception {
    if (english) w.key(MENU, R, OK, BACK);
    else w.key(MENU, D, R, R, OK, D, R, OK, BACK);
    w.expect(
        "Hornets settings",
        d ->
            d.english == english
                && d.appearance == (english ? 2 : 1)
                && (english || d.effects == 1));
    w.competition(League.NBA);
    w.season(2007);
    w.await("2006/07 standings", d -> d.browse.hasRows() && d.browse.ranking.edition == 2007);
    w.key(L, L, OK);
    w.await("2006/07 directory", d -> d.data.view == DataHub.BOOK && d.data.book.count() == 30);
    int club =
        w.read(
            d -> {
              SquadBook book = d.data.book;
              for (int i = 1; i <= book.count(); i++) if ("3".equals(book.team(i).id)) return i;
              throw new AssertionError("Missing New Orleans in 2006/07");
            });
    for (int i = 1; i < club; i++) w.key(D);
    w.expect("NOK selected", d -> d.data.book.club == club && d.data.book.edition == 2007);
    w.key(OK);
    w.await(
        "2006/07 Hornets",
        d -> {
          Directory.Entry e = d.directory.current;
          return e != null
              && !e.person()
              && "3".equals(e.team.id)
              && e.badgeYear == 2007
              && e.team.en.equals("New Orleans/Oklahoma City Hornets")
              && "nba_nok_2007".equals(SeasonMarks.resource(e.team.logo));
        });
    w.awaitProfileBadge(english);
    w.shot(english ? "hornets-en-dark" : "hornets-zh-light");
    w.key(BACK);
    w.expect(
        "return to NOK",
        d ->
            d.directory.current == null
                && d.data.view == DataHub.BOOK
                && d.data.book.club == club
                && d.browse.season == 2007);
    return w.presses;
  }

  /** The 1984/85 rookie opens a full career. Two online feeds can arrive after the catalog. */
  int jordan(boolean english) throws Exception {
    String prefix = english ? "jordan-en-" : "jordan-zh-";
    if (english) w.key(MENU, R, OK, BACK);
    else w.key(MENU, D, R, R, OK, D, R, OK, BACK);
    w.expect(
        "profile settings",
        d ->
            d.english == english
                && d.appearance == (english ? 2 : 1)
                && (english || d.effects == 1));
    w.competition(League.NBA);
    w.season(1985);
    w.key(R, R, R, OK);
    w.expect("1984/85 awards", d -> d.data.awards.year == 1985);
    int rookie =
        w.read(
            d -> {
              SeasonAwards a = d.data.awards;
              for (int n = 0; n < a.rows.size(); n++)
                if (a.rows.get(n).type == AwardType.ROY) return n;
              return -1;
            });
    if (rookie < 0) throw new AssertionError("Rookie missing");
    for (int n = 0; n < rookie; n++) w.key(D);
    w.key(OK, L);
    w.await(
        "Jordan honours",
        d -> {
          Directory.Entry e = d.directory.current;
          return e != null
              && e.tab == 2
              && "1035".equals(e.athlete.id)
              && e.careerYear == 1985
              && !e.through
              && e.loaded.contains("playerIndex")
              && !e.busy();
        });
    w.shot(prefix + "timeline");
    w.key(OK);
    int group =
        w.read(
            d -> {
              Directory.Entry e = d.directory.current;
              if (!e.honours.grouped) return -1;
              int pos = -1, index = 0;
              for (java.util.List<Archive.Award> row : e.honours.rows()) {
                Archive.Award first = row.get(0);
                if (first.nba == null && PlayerHonours.nbaType(first.title) == AwardType.ALL1)
                  return -1;
                if (first.nba == AwardType.ALL1) {
                  if (pos >= 0 || HonourList.count(row) != 10) return -1;
                  pos = index;
                }
                index++;
              }
              return pos;
            });
    if (group < 0) throw new AssertionError("Expected one ten-season All-NBA First Team group");
    w.key(D);
    for (int n = 0; n < group; n++) w.key(D);
    w.shot(prefix + "grouped");
    w.key(OK);
    w.expect(
        "ten unique seasons",
        d -> {
          if (!d.menu.active()) return false;
          java.util.Set<String> years = new java.util.HashSet<>();
          for (QuickMenu.Choice choice : d.menu.items)
            if (choice.award != null && !years.add(HonourList.year(choice.award.years)))
              return false;
          return years.size() == 10
              && years.containsAll(
                  java.util.Arrays.asList(
                      "1987", "1988", "1989", "1990", "1991", "1992", "1993", "1996", "1997",
                      "1998"));
        });
    w.shot(prefix + "years");
    w.key(D, D, D, D, D, D, D, D, D);
    w.expect(
        "oldest First Team edition",
        d -> d.menu.items.get(d.menu.cursor).award.years.equals("1987"));
    w.shot(prefix + "earliest");
    w.key(U, U, U, U, U, U, U, U, OK);
    w.expect(
        "1997 selected",
        d -> {
          Directory.Entry e = d.directory.current;
          Archive.Award a = e.honours.rows().get(e.cursor[2]).get(0);
          return e.honours.active
              && !e.honours.grouped
              && a.nba == AwardType.ALL1
              && a.years.equals("1997");
        });
    w.key(BACK, BACK);
    w.expect("return to rookie", d -> d.directory.current == null && d.data.awards.at == rookie);
    return w.presses;
  }

  int steals() throws Exception {
    w.competition(League.NBA);
    w.season(0);
    w.key(D, R, R, R, R);
    w.expect("steals", d -> d.browse.metric() == Rankings.Metric.STL);
    w.ready();
    w.key(U, OK, R);
    w.expect(
        "season choices only",
        d ->
            d.menu.active()
                && d.menu.cursor == 1
                && d.menu.items.get(0).current
                && d.menu.items.stream().allMatch(i -> i.detail.isEmpty() && i.value.isEmpty()));
    w.shot("steals-picker");
    w.key(D, D, D, D, D);
    w.expect("second page", d -> d.menu.cursor == 21);
    w.shot("steals-page-two");
    w.key(BACK);
    w.expect(
        "cancel keeps latest steals",
        d ->
            !d.menu.active()
                && d.browse.season == 0
                && d.data.cursor == DataHub.SEASON
                && d.browse.metric() == Rankings.Metric.STL);
    return w.presses;
  }

  int evening() throws Exception {
    w.tab(1);
    w.key(R, R, R, R, R, OK);
    w.expect("evening choices", d -> d.menu.active() && d.menu.cursor == 1);
    w.shot("beta-evening");
    w.key(U, OK);
    w.expect("last night", d -> d.timeline.period.unit == GamePeriod.Unit.NIGHT);
    long start = w.read(d -> d.timeline.period.start);
    w.key(NEXT, PREV);
    w.expect("same evening", d -> d.timeline.period.start == start);
    w.shot("beta-last-night");
    w.key(R, OK, OK);
    w.expect("follow filter", d -> d.timeline.followingOnly);
    w.shot("beta-filter");
    w.key(OK, OK, OK, D, OK);
    w.expect(
        "jump to this week",
        d -> !d.timeline.followingOnly && d.timeline.period.unit == GamePeriod.Unit.WEEK);
    w.await("games", d -> !d.list().isEmpty());
    w.key(D, R, R);
    w.expect("tools on row", d -> d.menu.active());
    w.shot("beta-schedule-tools");
    option(Icon.INSIGHTS);
    w.expect(
        "one game insight",
        d -> d.studio.screen != null && d.studio.screen.view == Studio.View.EXTRA);
    w.await(
        "game insight data or explicit coverage",
        d ->
            d.studio.screen.query == null || d.studio.screen.data != null || d.studio.screen.error);
    w.shot("beta-match");
    w.key(BACK);
    w.expect("restore row", d -> d.page == SCHEDULE && !d.filterFocus);
    return w.presses;
  }

  int viewer() throws Exception {
    w.await("home games", d -> d.homeGames().size() > 1);
    w.key(D, D);
    w.expect("rail actions", d -> d.menu.active());
    option(Icon.GRID);
    w.key(OK);
    w.expect("pinned", d -> d.library.pins.size() == 1);
    w.key(D, OK);
    w.expect("undo", d -> d.library.pins.isEmpty() && d.inRail());
    w.key(D);
    option(Icon.WATCH);
    w.shot("beta-privacy");
    w.key(OK);
    w.expect("hide one", d -> ViewerPlayback.hidden(d, d.current()));
    w.shot("beta-concealed");
    w.key(OK);
    w.expect("hide details", d -> d.page == DETAIL && ViewerPlayback.hidden(d, d.current()));
    w.shot("beta-concealed-details");
    w.key(BACK, D);
    option(Icon.WATCH);
    w.key(OK);
    w.expect("reveal one", d -> !ViewerPlayback.hidden(d, d.current()));
    w.key(D);
    option(Icon.WATCH);
    option(Icon.TIMER);
    w.key(D, D, OK);
    w.expect("20 seconds", d -> d.library.playback.delay == 20);
    w.key(D);
    option(Icon.WATCH);
    option(Icon.LIVE);
    w.shot("beta-feeds");
    w.key(D, OK);
    w.expect("stability", d -> d.library.playback.mode == ViewerPlayback.STABLE);
    w.key(D);
    option(Icon.TABLE);
    w.shot("beta-all");
    w.key(OK);
    if (w.read(d -> d.menu.active())) w.key(OK);
    w.expect("selection returns home", d -> d.page == HOME && !d.inRail() && !d.menu.active());
    return w.presses;
  }

  int compact() throws Exception {
    w.await("home", d -> d.hero() != null);
    w.key(U, L, L, OK);
    w.expect("fixed tabs", d -> d.page == HOME_LAYOUT && ViewerOptions.rows(d).length == 1);
    w.shot("beta-layout");
    w.key(BACK, BACK, D);
    w.expect("schedule", d -> d.page == SCHEDULE && d.timeline.bar == 0);
    w.shot("beta-compact");
    w.key(U, R);
    w.expect("Discover", d -> d.page == DISCOVER);
    w.key(R, R);
    w.expect("Following", d -> d.page == FOLLOWING && d.nav == 4);
    w.key(R);
    w.expect("Center waits for OK", d -> d.nav == 5 && !d.studio.atRoot());
    w.key(OK);
    w.expect("open center", d -> d.studio.atRoot());
    w.key(BACK, R);
    w.expect("settings", d -> d.nav == 6);
    boolean beta = "tv.sportdeck.live.beta".equals(w.suite.getTargetContext().getPackageName());
    w.key(OK, D, D, D, D, D, D, D, R);
    w.expect("update action focused", d -> ViewerOptions.at(d) == ViewerOptions.ABOUT);
    int before = w.read(d -> d.about.update.generation());
    w.key(OK);
    w.expect(
        "update shortcut",
        d ->
            d.about.topic() == About.Topic.HELP
                && d.about.update.isolated == beta
                && (beta
                    ? d.about.update.generation() == before && !d.about.update.busy()
                    : d.about.update.generation() > before
                        && d.about.update.phase() != UpdateState.Phase.IDLE));
    w.shot("beta-update");
    return w.presses;
  }

  int search() throws Exception {
    w.key(U);
    w.rapidKey(U);
    w.expect("search", d -> d.studio.screen != null && d.studio.screen.view == Studio.View.FIND);
    w.checkListArrows(L, R);
    w.shot("beta-find");
    w.key(D, D, D);
    w.expect("competitions", d -> d.studio.selected().icon == Icon.CUP);
    w.shot("find-all");
    w.checkListArrows(L, R, L, R);
    w.shot("find-left");
    w.key(U, OK);
    long start = w.read(d -> d.studio.screen.window.start);
    w.key(L, R);
    w.expect("evening round trip", d -> d.studio.screen.window.start == start);
    w.key(BACK, D, D, OK);
    w.expect("squads", d -> d.menu.active());
    int offset = League.NBA.position() - w.read(d -> d.menu.cursor);
    for (int i = 0; i < Math.abs(offset); i++) w.key(offset > 0 ? D : U);
    w.key(OK);
    w.await("NBA teams", d -> d.data.view == DataHub.BOOK && d.data.book.clubs != null);
    w.shot("beta-book");
    w.key(R);
    w.await("squad players", d -> !d.data.book.rows.isEmpty());
    w.key(R, R, R);
    if (w.read(d -> d.data.book.header == 2)) w.key(R);
    w.expect("number header", d -> d.data.book.header == 3);
    w.key(OK);
    w.expect("number choices", d -> d.menu.active() && d.menu.items.size() > 1);
    w.shot("beta-numbers");
    w.key(R, OK);
    w.expect(
        "number filter",
        d ->
            !d.data.book.number.isEmpty()
                && !d.data.book.rows.isEmpty()
                && d.data.book.rows.get(0).player.number.equals(d.data.book.number));
    w.shot("beta-number-filter");
    w.key(L, OK);
    w.await("roster", d -> d.directory.current != null && d.directory.current.roster != null);
    w.shot("beta-roster");
    w.key(D);
    option(Icon.SEARCH);
    w.expect("indexed jerseys", d -> d.menu.active() && !d.menu.items.isEmpty());
    w.shot("beta-team-numbers");
    w.key(OK);
    w.expect("team player", d -> d.directory.current.tab == 3);
    int row = w.read(d -> d.directory.current.cursor[3]);
    String id = w.read(d -> d.directory.current.squad().get(row).id);
    w.key(OK);
    w.expect(
        "chosen profile",
        d -> d.directory.current.person() && d.directory.current.athlete.id.equals(id));
    w.key(BACK);
    w.expect(
        "same player", d -> !d.directory.current.person() && d.directory.current.cursor[3] == row);
    w.key(BACK);
    return w.presses;
  }

  int blocks() throws Exception {
    w.key(MENU, R, OK, BACK);
    w.expect("English dark table", d -> d.english && d.appearance == 2);
    w.firstLeague();
    w.key(R, R, R, R, R, R);
    w.await(
        "NBA blocks", d -> d.browse.hasRows() && d.browse.ranking.metric == Rankings.Metric.BLK);
    for (int page = 0; page < w.read(d -> d.browse.pages()); page++) {
      if (w.read(d -> d.rankingRows().stream().anyMatch(r -> r.team.id.equals("16")))) {
        w.settleTeamBadges();
        w.shot("minnesota-blocks");
        break;
      }
      if (page + 1 == w.read(d -> d.browse.pages())) break;
      if (page == 0) w.key(D);
      w.key(NEXT);
    }
    w.shot("blocks-en");
    if (w.read(d -> d.pick >= 0)) w.key(BACK);
    w.key(OK);
    w.await(
        "total blocks",
        d -> d.browse.hasRows() && d.browse.ranking.metric == Rankings.Metric.BLK_TOTAL);
    w.settleTeamBadges();
    w.shot("blocks-total");
    return w.presses;
  }

  int picks() throws Exception {
    w.tab(2);
    w.key(U);
    for (int n = Discover.SHUFFLE; n < Discover.PICKS; n++) w.key(R);
    w.expect("picks button", d -> d.discover.cursor == Discover.PICKS);
    w.key(OK);
    w.expect("picks", d -> d.studio.screen != null && d.studio.screen.view == Studio.View.EXTRA);
    w.shot("beta-picks");
    w.key(D, OK);
    w.shot("beta-stories");
    w.key(OK);
    w.shot("beta-story");
    return w.presses;
  }

  int compare() throws Exception {
    w.competition(League.NBA);
    w.season(2012);
    w.key(D, R);
    w.await(
        "historical scorers",
        d ->
            d.browse.hasRows()
                && d.browse.ranking.edition == 2012
                && d.browse.ranking.metric == Rankings.Metric.PTS);
    w.key(D, L);
    w.expect("player tools", d -> d.menu.active());
    w.shot("beta-rank-actions");
    option(Icon.PEOPLE);
    w.key(D, L);
    option(Icon.PEOPLE);
    w.expect(
        "2012 comparison",
        d ->
            d.studio.screen != null
                && d.studio.screen.view == Studio.View.COMPARE
                && d.studio.screen.year == 2012
                && d.studio.rows.size() >= 5);
    w.shot("beta-comparison");
    w.key(D, OK);
    w.expect(
        "comparison player",
        d -> d.directory.current != null && d.directory.current.careerYear == 2012);
    w.key(BACK);
    w.expect(
        "same comparison",
        d ->
            d.studio.screen != null
                && d.studio.screen.view == Studio.View.COMPARE
                && d.studio.screen.cursor == 1);
    w.key(BACK);
    w.expect("second player", d -> d.pick == 1 && d.browse.season == 2012);
    String player = w.read(d -> d.rankingRows().get(d.pick).athlete.id);
    w.key(L);
    option(Icon.SWAP);
    w.await(
        "same player in totals",
        d ->
            d.browse.hasRows()
                && d.browse.ranking.metric == Rankings.Metric.PTS_TOTAL
                && d.pick >= 0
                && d.rankingRows().get(d.pick).athlete.id.equals(player));
    w.shot("beta-totals");
    w.key(L);
    option(Icon.EXPAND);
    w.expect("expanded", d -> d.data.view == DataHub.PLAYERS);
    w.shot("beta-expanded");
    w.key(BACK);
    w.expect(
        "same player after collapse",
        d -> d.pick >= 0 && d.rankingRows().get(d.pick).athlete.id.equals(player));
    return w.presses;
  }

  int demo() throws Exception {
    w.tab(5);
    w.key(NEXT, OK, OK);
    w.expect("demo playing", d -> d.studio.replaying() && d.studio.replay.demo);
    w.key(R, R);
    w.shot("beta-demo");
    w.key(BACK);
    w.expect(
        "original matchday restored",
        d -> !d.studio.replay.demo && d.studio.screen.view == Studio.View.REPLAY);
    return w.presses;
  }
}
