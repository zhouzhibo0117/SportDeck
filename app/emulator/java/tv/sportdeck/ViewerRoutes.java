package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;

import java.util.*;

/** Each route starts in a new Activity. Never clear storage or trigger an installer. */
final class ViewerRoutes extends RemoteWalk {
  ViewerRoutes(EmulatorSuite suite, String folder) {
    super(suite, folder);
  }

  void run() {
    if (suite.route.equals("Speed")) route("Speed", this::speed);
    if (suite.route.equals("SpeedLess")) route("SpeedLess", this::speed);
    if (suite.route.equals("Handoff") || suite.route.equals("HandoffLess"))
      route(suite.route, () -> new TabReplay(this).run());
    route("Chase", () -> new TabReplay(this).chase());
    route("home", this::home);
    route("settings", this::settings);
    route("games", this::games);
    route("discover", this::discover);
    route("directory", this::directory);
    route("hold", this::holdNavigation);
    route("Early", () -> SeasonRoutes.early(this));
    route("ArchiveGoals", () -> SeasonRoutes.goals(this));
    route("ClubTitles", () -> SeasonRoutes.clubTitles(this));
    route("PlayerTitles", () -> SeasonRoutes.playerTitles(this));
    route("Night", () -> SeasonRoutes.night(this));
    route("Vintage", () -> SeasonRoutes.vintage(this));
    route("Joint", () -> SeasonRoutes.shared(this));
    route("MatchPreview", () -> SeasonRoutes.matchPreview(this));
    route("Bobcats", () -> SeasonRoutes.bobcats(this));
    route("awards", () -> SeasonRoutes.awards(this));
    route("second", () -> SeasonRoutes.second(this));
    route("roster", () -> SeasonRoutes.roster(this));
    route("James", () -> SeasonRoutes.timeline(this));
    route("Salah", () -> SeasonRoutes.salah(this));
    route("Legends", () -> SeasonRoutes.legends(this));
    route("Divisions", () -> SeasonRoutes.divisions(this));
    route("NBA archive", () -> archive(League.NBA, 2007));
    route("UCL archive", () -> archive(League.CHAMPIONS, 2016));
    route("Asian archive", () -> previous(League.ASIAN, 2023));
    route("EURO qualifier archive", () -> previous(League.EURO_QUAL, 2024));
    route("Rebounds", () -> SeasonRoutes.rebounds(this));
    route("CWC", this::cup);
    route("Copa", this::copa);
    route("following", this::following);
    route("EmptyFollowing", () -> DesignRoutes.emptyFollowing(this));
    route("center", this::center);
    BetaRoutes beta = new BetaRoutes(this);
    route("Pedri", () -> ProfileRoutes.pedri(this, true));
    route("PedriZh", () -> ProfileRoutes.pedri(this, false));
    route("Hornets", () -> beta.hornets(true));
    route("HornetsZh", () -> beta.hornets(false));
    route("Jordan", () -> beta.jordan(true));
    route("JordanZh", () -> beta.jordan(false));
    route("Steals", beta::steals);
    route("Evening", beta::evening);
    route("Playback", beta::viewer);
    route("Compact", beta::compact);
    route("Search", beta::search);
    route("Picks", beta::picks);
    route("Blocks", beta::blocks);
    route("Demo", beta::demo);
    route("Compare", beta::compare);
    route("Shortcuts", () -> DesignRoutes.games(this));
    route("SearchButton", () -> DesignRoutes.searchButton(this));
    route("Focus", () -> DesignRoutes.focus(this));
    route("Pair", () -> DesignRoutes.compare(this, false));
    route("PairLarge", () -> DesignRoutes.compare(this, true));
  }

  private void route(String name, EmulatorSuite.Check check) {
    if (!suite.route.isEmpty()
        && !Arrays.asList(suite.route.split(",")).contains(name.split(" ")[0])) return;
    suite.record(
        name + " key events",
        () -> {
          android.util.Log.i("SportDeckQA", "route " + name);
          presses = 0;
          try {
            launch();
            check.run();
            return presses;
          } catch (Throwable e) {
            try {
              shot("error-" + name.replace(" ", "-"));
            } catch (Throwable screenshotFailure) {
              e.addSuppressed(screenshotFailure);
            }
            throw e;
          } finally {
            close();
          }
        });
  }

  private int home() throws Exception {
    await("home fixture", d -> d.hero() != null);
    shot("home");
    key(OK);
    await("live details", d -> d.current() != null && d.boards.details(d.current()) != null);
    expect("open match", d -> d.page == DETAIL);
    Set<Integer> tabs = new HashSet<>();
    for (int i = 0; i < Deck.DETAIL_TABS; i++) {
      if (!tabs.add(read(d -> d.tab))) throw new AssertionError("Repeated detail tab " + i);
      expect("detail tab " + i, d -> d.page == DETAIL);
      shot("detail-" + read(d -> d.tab));
      key(R);
    }
    key(BACK);
    expect("detail back", d -> d.page == HOME);
    key(U, L, OK);
    expect("home filter", d -> d.page == HOME_FILTER);
    shot("home-filter");
    key(D, R, OK, OK, BACK, L, OK);
    expect("home layout", d -> d.page == HOME_LAYOUT);
    for (int i = 0; i < 3; i++) {
      int mode = read(d -> d.col);
      key(OK, BACK, BACK);
      expect("apply layout", d -> d.homeMode() == mode && d.page == HOME);
      expect("layout returned to Home tab", d -> d.navigation && d.nav == 0);
      key(OK);
      expect("layout restored Home", d -> !d.navigation && d.page == HOME);
      shot("home-layout-" + mode);
      if (mode == 1) {
        // Verify the deep-page shortcut even on a quiet day with no live match.
        if (!read(d -> d.cursor.deepWall()) && read(d -> d.list().size() > 6)) key(NEXT);
        if (read(d -> d.cursor.deepWall())) key(BACK);
      }
      for (int step = 0; step < 2 && !read(d -> d.navigation); step++) key(U);
      expect("reached tabs from layout " + mode, d -> d.navigation && d.nav == 0);
      key(L, L, OK, R);
      expect("next layout preview", d -> d.page == HOME_LAYOUT && d.col == (mode + 1) % 3);
    }
    key(OK, BACK);
    return presses;
  }

  private int settings() throws Exception {
    key(MENU);
    expect("settings", d -> d.page == SETTINGS);
    key(R, OK, D, R, R, OK, D);
    expect("English light", d -> d.english && d.appearance == 1);
    for (int i = 0; i < 3; i++) key(R, OK);
    shot("settings-en");
    key(D, OK, D, OK);
    expect("cache confirmation", d -> d.menu.active() && !d.clearImages);
    key(OK, D, OK);
    expect("service", d -> d.video.service.open && !d.clearImages);
    key(D, D, BACK, D, R, OK, D);
    DesignRoutes.logoMotionAndAbout(this);
    int pages = 0;
    for (About.Topic topic : About.TOPICS) {
      if (topic.ordinal() > 0) key(D);
      for (int i = 0; i < topic.count; i++) {
        int number = i;
        expect(
            "topic " + topic + " page " + i,
            d -> d.about.topic() == topic && d.about.page() == number);
        if (i == 0) shot("about-en-" + topic);
        // Right on Updates starts a LAN transfer on release builds.
        if (topic.count > 1) key(R);
        pages++;
      }
    }
    key(BACK);
    expect("close About", d -> !d.about.isOpen() && d.page == SETTINGS);
    key(BACK);
    expect("settings back", d -> d.page == HOME);
    suite.report.append("About pages ").append(pages).append("\n");
    tab(3);
    await("English table", d -> d.browse.hasRows());
    shot("data-light-large");
    return presses;
  }

  private int games() throws Exception {
    tab(1);
    String week = read(d -> d.timeline.period.key);
    key(NEXT);
    expect("next week", d -> !week.equals(d.timeline.period.key));
    key(PREV);
    expect("previous week", d -> week.equals(d.timeline.period.key));
    await("weekly list", d -> !d.list().isEmpty());
    shot("games");
    key(R, R, R, OK, OK, OK);
    expect("days", d -> d.menu.active() && d.menu.columns == 7);
    shot("games-days");
    key(R, OK);
    expect("date", d -> !d.menu.active() && d.timeline.period.unit == GamePeriod.Unit.DAY);
    key(L, L, L, OK, D, R);
    await("games refreshed", d -> !d.list().isEmpty());
    if (read(d -> d.filterFocus)) key(R);
    expect("row", d -> !d.filterFocus);
    String match = read(d -> d.current().key);
    key(OK);
    expect("games detail", d -> d.page == DETAIL && d.current().key.equals(match));
    key(BACK);
    expect("games return", d -> d.page == SCHEDULE && d.current().key.equals(match));
    return presses;
  }

  private int discover() throws Exception {
    tab(2);
    shot("discover");
    Set<String> classics = new HashSet<>();
    int size = read(d -> new Classics(d.catalog).entries.size());
    for (int i = 0; i < size; i++) {
      if (!classics.add(read(d -> d.discover.feature.game.key))) throw new AssertionError("Repeat");
      if (i + 1 < size) key(NEXT);
    }
    suite.report.append("distinct classics ").append(size).append("\n");
    key(U, OK, R, OK);
    expect("related matches", d -> d.menu.active());
    shot("discover-related");
    key(BACK, R, OK);
    expect("in form", d -> d.discover.form != null);
    key(D, NEXT, PREV);
    shot("discover-form");
    key(BACK, R, R, OK);
    expect("football", d -> !d.discover.feature.game.nba());
    key(R, OK);
    expect("NBA", d -> d.discover.feature.game.nba());
    key(D, L, OK);
    expect("classic detail", d -> d.page == DETAIL);
    key(BACK, D, R, OK);
    expect("related profile", d -> d.directory.current != null);
    key(BACK);
    expect("related return", d -> d.page == DISCOVER && d.directory.current == null);
    return presses;
  }

  private int holdNavigation() throws Exception {
    key(U);
    for (int i = 0; i < 6; i++) {
      hold(R, 5, 88);
      expect("hold to Settings", d -> d.navigation && d.nav == 6 && !d.studio.atRoot());
      hold(L, 5, 88);
      expect("hold to Home", d -> d.navigation && d.nav == 0 && d.page == HOME);
    }
    key(OK);
    competition(League.NBA);
    season(2012);
    await("NBA standings", d -> d.browse.hasRows());
    key(D, D);
    expect("first row", d -> d.browse.page == 0 && d.pick == 0);
    String team = read(d -> d.rankingRows().get(0).team.id);
    int firstPageSize = read(d -> d.rankingRows().size());
    for (int i = 0; i < 4; i++) {
      hold(D, 10, 68);
      expect(
          "eleventh row across page boundary",
          d -> d.browse.page == 1 && d.pick >= 0 && firstPageSize + d.pick == 10);
      hold(U, 10, 68);
      expect(
          "same team after hold",
          d -> d.browse.page == 0 && d.pick == 0 && d.rankingRows().get(0).team.id.equals(team));
    }
    key(NEXT);
    expect("next group after hold", d -> d.browse.page == 1 && d.pick >= 0);
    key(PREV);
    expect("previous group after hold", d -> d.browse.page == 0 && d.pick >= 0);
    shot("standings-after-hold");
    return presses;
  }

  private int directory() throws Exception {
    competition(League.NBA);
    await("standings", d -> d.browse.hasRows());
    key(R, OK);
    await("team roster", d -> d.data.view == DataHub.BOOK && !d.data.book.rows.isEmpty());
    shot("teams");
    key(OK);
    expect("team page", d -> d.directory.current != null && !d.directory.current.person());
    android.os.SystemClock.sleep(2400);
    shot("team-profile");
    key(R, R, L, L, BACK, R, D, OK);
    expect("player page", d -> d.directory.current != null && d.directory.current.person());
    android.os.SystemClock.sleep(1800);
    shot("player-profile");
    key(R, R, L, L, BACK, BACK, BACK, R, OK);
    await(
        "all players",
        d ->
            d.data.book.players
                && d.data.view == DataHub.BOOK
                && d.data.book.club == 0
                && !d.data.book.rows.isEmpty());
    shot("players");
    key(R, OK);
    expect("surname", d -> d.menu.active() && d.menu.items.size() == 27);
    shot("players-initial");
    key(D, OK, R, R, OK);
    expect("position", d -> d.menu.active() && d.menu.items.size() == 5 && d.data.book.letter == 6);
    shot("players-position");
    key(D, OK);
    expect("apply both filters", d -> d.data.book.position == 1 && d.data.book.letter == 6);
    await("filtered results", d -> !d.data.book.rows.isEmpty());
    expect(
        "position rows",
        d ->
            d.data.book.rows.stream()
                .allMatch(s -> ArchiveTools.position(true, s.player.position) == 1));
    shot("players-filtered");
    key(BACK);
    return presses;
  }

  private int previous(League league, int year) throws Exception {
    competition(league);
    season(year);
    key(D, R);
    ready();
    for (Rankings.Metric metric :
        new Rankings.Metric[] {Rankings.Metric.GOALS, Rankings.Metric.ASSISTS}) {
      if (metric == Rankings.Metric.ASSISTS) {
        key(R);
        ready();
      }
      expect(
          "past " + metric, d -> d.browse.ranking.edition == year && d.browse.metric() == metric);
      if (!read(d -> d.browse.hasRows())) {
        if (league == League.ASIAN) throw new AssertionError("Known populated Asian Cup missing");
        suite
            .report
            .append("empty historical ")
            .append(league)
            .append(" ")
            .append(year)
            .append(" ")
            .append(metric)
            .append("\n");
        shot("archive-empty-" + league + "-" + metric);
        key(OK);
        expect("from empty to seasons", d -> d.menu.active() && d.menu.items.size() > 1);
        shot("from-empty-" + league + "-" + metric);
        key(BACK);
        expect(
            "cancel preserves year", d -> d.browse.season == year && d.browse.metric() == metric);
      } else shot("leaders-" + league + "-" + metric);
    }
    return presses;
  }

  private int copa() throws Exception {
    competition(League.AMERICAS);
    season(2021);
    await("2021 groups", d -> d.browse.hasRows());
    expect(
        "ten teams in two groups",
        d ->
            d.browse.ranking.edition == 2021
                && "2021".equals(d.browse.ranking.season)
                && d.browse.ranking.pages.size() == 2
                && d.browse.ranking.pages.stream().allMatch(p -> p.rows.size() == 5));
    shot("copa-groups");
    key(R, R, OK);
    await(
        "2021 Copa bracket",
        d ->
            d.studio.screen != null
                && d.studio.screen.year == 2021
                && d.studio.screen.bracket != null
                && d.studio.screen.bracket.selected != null
                && d.studio.screen.data.games.size() == 28);
    shot("copa-bracket");
    key(BACK, L, L);
    expect("Copa return", d -> d.data.cursor == DataHub.SEASON && d.browse.season == 2021);
    key(D);
    for (Rankings.Metric metric :
        new Rankings.Metric[] {Rankings.Metric.GOALS, Rankings.Metric.ASSISTS}) {
      key(R);
      ready();
      String value = metric == Rankings.Metric.GOALS ? "4" : "5";
      expect(
          "Copa " + metric,
          d ->
              d.browse.hasRows()
                  && d.browse.metric() == metric
                  && d.browse.ranking.edition == 2021
                  && d.rankingRows().get(0).athlete.en.equals("Lionel Messi")
                  && value.equals(d.rankingRows().get(0).cells[1]));
      shot("copa-" + metric);
    }
    return presses;
  }

  private int cup() throws Exception {
    competition(League.CLUB_WORLD);
    season(2023);
    key(D);
    await("2023 group status", d -> d.browse.noGroups());
    shot("club-world-empty");
    key(OK);
    await(
        "2023 cup bracket",
        d ->
            d.studio.screen != null
                && d.studio.screen.year == 2023
                && d.studio.screen.bracket != null
                && d.studio.screen.bracket.selected != null);
    shot("club-world-2023");
    key(BACK);
    expect(
        "return to 2023",
        d -> d.studio.screen == null && d.browse.season == 2023 && d.browse.noGroups());
    key(R);
    ready();
    expect(
        "2023 club goals", d -> d.browse.metric() == Rankings.Metric.GOALS && d.browse.hasRows());
    return presses;
  }

  private int archive(League league, int year) throws Exception {
    competition(league);
    season(year);
    await("historical table", d -> d.browse.hasRows());
    shot("archive-" + league + "-" + year);
    key(R, R, R, OK);
    expect("awards", d -> d.data.view == DataHub.AWARDS && d.data.awards.year == year);
    shot("awards-" + league);
    key(U, R);
    key(read(d -> d.data.awards.header == 1) ? new int[] {R, OK} : new int[] {OK});
    expect("champions", d -> d.data.view == DataHub.CHAMPIONS);
    shot("champions-" + league);
    key(BACK, BACK, L, OK);
    await(
        "tree " + year,
        d ->
            d.studio.screen != null
                && d.studio.screen.bracket != null
                && d.studio.screen.bracket.selected != null
                && d.studio.screen.year == year);
    shot("bracket-" + league + "-" + year);
    key(R, D, L, OK);
    expect("series", d -> d.studio.screen.bracket.mode == BracketView.GAMES);
    shot("series-" + league);
    key(BACK, PREV);
    await(
        "previous tree",
        d -> d.studio.screen.year == year - 1 && d.studio.screen.bracket.selected != null);
    shot("bracket-" + league + "-" + (year - 1));
    key(BACK);
    expect("draw return", d -> d.studio.screen == null && d.data.cursor == DataHub.DRAW);
    return presses;
  }

  private int following() throws Exception {
    tab(4);
    key(L);
    expect("recap action", d -> d.nav == TabNavigation.RECAP);
    shot("beta-following");
    key(OK);
    expect("recap", d -> d.studio.screen != null && d.studio.screen.extra instanceof FollowRecap);
    key(BACK, R, OK);
    expect("manage follows", d -> d.studio.screen.view == Studio.View.FOLLOW);
    key(BACK, R, OK);
    expect("alerts", d -> d.studio.screen.view == Studio.View.UPDATES);
    shot("alerts");
    key(BACK);
    return presses;
  }

  private int center() throws Exception {
    tab(5);
    shot("center");
    Studio.View[] tools = {
      Studio.View.FIND,
      Studio.View.FOLLOW,
      Studio.View.WALL,
      Studio.View.UPDATES,
      null,
      Studio.View.REPLAY
    };
    for (int i = 0; i < tools.length; i++) {
      key(PREV);
      if (i >= 3) key(D);
      for (int j = 0; j < i % 3; j++) key(R);
      Studio.View tool = tools[i];
      key(OK);
      if (tool == null) key(OK);
      else {
        expect("center " + tool, d -> d.studio.screen.view == tool);
        shot("center-" + tool);
        key(BACK);
      }
      expect("back to center", d -> d.studio.atRoot());
    }
    key(PREV, U);
    if (read(d -> !d.navigation)) {
      key(OK);
      expect("match center", d -> d.studio.screen.view == Studio.View.MATCH);
      shot("match-center");
      key(BACK);
    }
    return presses;
  }
}
