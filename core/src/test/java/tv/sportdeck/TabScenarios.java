package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;

import java.util.*;

/** Cover the whole remote path, including the page drawn while the tab still owns focus. */
final class TabScenarios {
  final TestData data;
  final Deck d;
  final DesktopSurface surface = new DesktopSurface();
  int checks;

  TabScenarios() throws Exception {
    data = new TestData();
    d = data.deck;
  }

  void check(boolean result, String message) {
    if (!result) throw new AssertionError(message);
    checks++;
  }

  void keys(Deck.Key... keys) {
    for (Deck.Key key : keys)
      check(d.input(key, data.now), "unexpected exit from " + d.page + " on " + key);
  }

  void draw() {
    surface.labels.clear();
    new DeckPainter(surface, d, data.now).draw();
    check(
        !surface.labels.contains("← 分类") && !surface.labels.contains("← Groups"),
        "inline shortcut leaked into title");
    String target = d.navigation ? "toolbar " + d.nav : "content";
    check(surface.focusCount == 1, d.page + " " + target + " focus rings: " + surface.focusCount);
  }

  void tab(int index) {
    int active = d.tabs.active(index);
    check(d.navigation && d.nav == active, "expected tab " + index);
    check(
        index == 5
            ? d.studio.atRoot() || d.page == FOLLOWING
            : d.page == Deck.SECTIONS.get(index) && d.studio.screen == null,
        "moving to tab " + index + " must display its own content");
    String[] labels = d.english ? FocusLabels.NAV_EN : FocusLabels.NAV_ZH;
    check(FocusLabels.focusLabel(d).equals(labels[active]), "spoken tab");
    draw();
  }

  void traverse() {
    keys(UP);
    tab(0);
    for (int i : new int[] {2, 3, 4, 5}) {
      keys(RIGHT);
      tab(i);
    }
    keys(RIGHT);
    check(d.nav == 6 && !d.studio.atRoot(), "buttons wait for activation");
    keys(LEFT, OK);
    check(d.studio.atRoot() && !d.navigation, "center button opens tools");
    keys(BACK);
    tab(5);
    for (int i : new int[] {4, 3, 2, 0}) {
      keys(LEFT);
      tab(i);
    }
    keys(LEFT);
    check(d.nav == Deck.FILTER && d.page == HOME, "funnel is an action");
    keys(LEFT);
    check(d.nav == Deck.LAYOUT, "Layout between Filter and Search");
    keys(LEFT, LEFT);
    check(d.nav == TabNavigation.FIND, "Search is the left edge");
    keys(UP);
    check(d.studio.screen != null && d.studio.screen.view == Studio.View.FIND, "Up opens Search");
    keys(BACK);
    check(d.tabs.focused() && d.nav == TabNavigation.FIND, "Up shortcut restores Search");
    keys(LEFT, BACK);
    tab(0);
    keys(BACK);
    check(!d.navigation && d.page == HOME, "leave the Home bar without closing");
  }

  void schedule() {
    keys(UP, DOWN, OK);
    check(d.page == SCHEDULE && !d.navigation && d.filterFocus, "down enters schedule");
    keys(DOWN, DOWN);
    check(d.filter == League.PREMIER.position() + 1, "Premier League selection");
    draw();
    String label = League.PREMIER.compact(d.english);
    for (int i = 0; i < surface.textBounds.text.size(); i++)
      if (surface.textBounds.boxes.get(i).getCenterX() > 490
          && surface.textBounds.boxes.get(i).getCenterY() > 260)
        check(!label.equals(surface.textBounds.text.get(i)), "filtered row repeats the league");
    keys(LEFT);
    check(d.menu.active(), "groups available on the competition list");
    keys(BACK, RIGHT, DOWN);
    String key = d.current().key;
    keys(OK, BACK);
    check(
        d.page == SCHEDULE && !d.filterFocus && key.equals(d.current().key),
        "restore fixture after details");
    keys(BACK);
    check(d.filterFocus && d.page == SCHEDULE, "schedule Back returns to leagues");
    keys(BACK);
    tab(1);
    keys(LEFT, LEFT, LEFT, OK);
    check(d.studio.screen != null && d.studio.screen.view == Studio.View.FIND, "Search from schedule");
    keys(BACK, RIGHT, RIGHT, RIGHT);
    tab(1);
    check(key.equals(d.current().key), "Returning across Search preserves the schedule row");
    keys(DOWN, RIGHT);
    check(
        d.page == SCHEDULE && d.timeline.league() == League.PREMIER,
        "carry competition into date controls");
    keys(LEFT, OK, BACK);
    tab(1);
    check(
        d.filter == League.PREMIER.position() + 1 && d.current().key.equals(key),
        "restore league and match");
    keys(DOWN, DOWN, RIGHT);
    check(
        !d.filterFocus && d.current().key.equals(key), "confirm must not reset the selected match");
    keys(LEFT, BACK);
    tab(1);
  }

  void detailRoutes() throws Exception {
    keys(DOWN, RIGHT, RIGHT, RIGHT, OK);
    check(d.menu.active() && d.menu.cursor == 1, "date action has a useful default");
    keys(BACK, BACK);
    tab(1);
    keys(RIGHT);
    tab(2);
    keys(RIGHT, DOWN, DOWN, OK, RIGHT);
    int metric = d.browse.metricIndex;
    keys(BACK, BACK);
    tab(3);
    keys(RIGHT, LEFT);
    check(metric != 0 && d.browse.metricIndex == metric, "ranking metric survives crossing tabs");
    keys(RIGHT, DOWN);
    check(d.nav == Deck.MANAGE_FOLLOWS, "manage follows");
    keys(RIGHT, OK);
    check(d.studio.screen.view == Studio.View.UPDATES, "alert settings");
    keys(BACK, BACK);
    tab(4);
    keys(RIGHT, RIGHT, OK);
    check(d.page == SETTINGS, "opens settings");
    keys(BACK, BACK);
    tab(4);
    keys(BACK);
  }

  void career() throws Exception {
    Match.Player p =
        new Match.Player("2222", "Sample Player", "Sample", "7", "F", "", new String[0]);
    d.openDirectory(League.EURO, Subject.team("482", "Portugal", "葡萄牙", "POR", ""), p);
    Directory.Entry original = d.directory.current;
    org.json.JSONArray clubs = new org.json.JSONArray();
    for (String id : new String[] {"360", "482", "86", "111", "93", "118", "364", ""}) {
      org.json.JSONObject item =
          new org.json.JSONObject()
              .put("id", id)
              .put("displayName", data.names.get("soccer." + id, 2, "Unknown"))
              .put("seasons", "2012-2014");
      if (id.isEmpty()) item.put("leagueSlug", "ita.1");
      clubs.put(item);
    }
    clubs.put(
        new org.json.JSONObject()
            .put("id", "482")
            .put("displayName", "Portugal")
            .put("seasons", "2017-2018, 2019-2022, 2023-2026"));
    original.bio =
        Archive.bio(new org.json.JSONObject().put("teamHistory", clubs), League.EURO, data.names);
    check(
        original.bio.national.size() == 2
            && original.bio.national.get(0).label(d).equals("2017–2026")
            && original.bio.national.get(1).label(d).equals("2012–2014"),
        "merge adjacent international years but preserve an absence");
    keys(RIGHT, DOWN, DOWN);
    check(original.career.selected().team.id.equals("111"), "focus former club by ID");
    draw();
    keys(OK);
    check(
        d.directory.current.team.id.equals("111") && d.directory.current.league == League.SERIE_A,
        "open former club in its own competition");
    keys(BACK);
    check(
        d.directory.current == original && original.cursor[0] == 2 && original.career.active(),
        "return to the selected spell");
    keys(RIGHT, OK);
    check(
        d.directory.current.team.id.equals("482") && d.directory.current.league.nationalTeams(),
        "separate country profile");
    keys(BACK, LEFT, NEXT);
    check(original.offset() == 4, "long team history advances a page");
    draw();
    keys(DOWN, DOWN, OK);
    check(
        d.directory.current == original && original.career.destination(d) == null,
        "no invented team without ID");
    keys(BACK);
    check(!original.career.active(), "Back releases the history column");
    keys(RIGHT, RIGHT, RIGHT);
    check(original.tab == 1, "seasons remain reachable");
    keys(BACK);
    d.openDirectory(League.NBA, d.hero().home, p);
    d.directory.current.bio =
        Archive.bio(Archive.json(TestData.bytes("bio-3936299")), League.NBA, data.names);
    keys(RIGHT, OK);
    check(
        d.directory.current.team.id.equals("7") && !d.directory.current.person(),
        "NBA team from career");
    keys(BACK, BACK, BACK);
    check(d.directory.current == null && d.visits.isEmpty(), "no stale dossier");
  }

  void honours() throws Exception {
    List<Archive.Award> nba = PlayerHonours.read(data.names, League.NBA, "1966");
    check(
        nba.stream()
            .anyMatch(
                a ->
                    a.title.equals("Finals MVP")
                        && a.years.equals("2012")
                        && a.team.endsWith("Heat")),
        "verified NBA individual title with season club");
    check(
        PlayerHonours.nbaType("MVP") == AwardType.MVP
            && PlayerHonours.nbaType("All-NBA 1st Team") == AwardType.ALL1,
        "feed and catalog have common award keys");
    check(
        RecordPainter.awardName(
                new Archive.Award("NBA Cup All-Tournament Team", "2023", "", ""), false, true)
            .equals("NBA 杯最佳阵容"),
        "localized NBA awards");
    List<Archive.Award> list = PlayerHonours.read(data.names, League.LIGA, "231828");
    check(
        list.size() == 25 && list.stream().filter(a -> a.competition.isEmpty()).count() == 7,
        "Rodri's seven personal and eighteen team honours");
    check(
        PlayerHonours.read(data.names, League.NBA, "231828").isEmpty(),
        "honours cannot cross sports");
    check(
        PlayerHonours.read(data.names, League.LIGA, "231829").isEmpty(),
        "no surname or team fallback");
    Match.Player athlete =
        new Match.Player("231828", "Rodri", "Rodri", "16", "M", "", new String[0]);
    d.openDirectory(League.LIGA, d.hero().home, athlete);
    Directory.Entry e = d.directory.current;
    PlayerHonours.merge(e, list);
    PlayerHonours.merge(
        e,
        Collections.singletonList(
            new Archive.Award("Premier League", "2023/24", "Manchester City", "eng.1")));
    check(e.awards.size() == 25, "merge by competition and season end");
    keys(LEFT);
    check(e.tab == 2, "honours reachable from the overview");
    e.pending.add("bio");
    d.english = true;
    draw();
    check(
        surface.labels.stream().anyMatch(s -> s.contains("Loading more")),
        "in-flight award sources are visible");
    e.pending.remove("bio");
    int count = HonourList.count(e.awards);
    for (boolean en : new boolean[] {true, false}) {
      d.english = en;
      for (int i = 0; i < e.pages(); i++) {
        draw();
        if (i == 0)
          check(surface.labels.contains(en ? "Ballon d'Or" : "金球奖"), "localized individual award");
        keys(NEXT);
      }
    }
    keys(OK);
    check(e.honours.grouped && e.count() < e.awards.size(), "player trophy groups");
    check(
        e.honours.rows().stream().mapToInt(HonourList::count).sum() == count,
        "same awards in either view");
    keys(DOWN);
    while (!e.honours.rows().get(e.cursor[2]).get(0).competition.equals("eng.1")
        && e.cursor[2] + 1 < e.count()) keys(DOWN);
    keys(OK);
    check(
        d.menu.items.size() == 4 && d.menu.items.get(0).label.equals("2024"), "four league titles");
    keys(OK);
    check(
        !e.honours.grouped
            && e.honours.active
            && e.honours.rows().get(e.cursor[2]).get(0).years.equals("2024"),
        "restore edition in timeline");
    keys(OK);
    check(d.menu.items.size() == 5, "2024 timeline");
    surface.requested.clear();
    draw();
    check(
        surface.requested.containsAll(
            Arrays.asList(HonourArt.BALLON, HonourArt.EURO, HonourArt.SHIELD)),
        "use award-specific images in the timeline");
    check(d.menu.items.get(0).award.competition.isEmpty(), "individual prize stays individual");
    check(d.menu.items.get(4).award.competition.equals("eng.shield"), "last row links to a shield");

    keys(OK, BACK);
    int older = -1;
    for (int i = 0; i < e.count(); i++) {
      Archive.Award a = e.honours.rows().get(i).get(0);
      if (a.competition.equals("eng.1") && a.years.equals("2021")) older = i;
    }
    check(older >= 0, "earlier trophy");
    e.cursor[2] = older;
    keys(OK, OK);
    check(e.cursor[2] == older && !e.honours.grouped, "group toggle preserves older edition");
    check(HonourList.year("1999–00").equals("2000"), "century boundary and long dash");
    keys(BACK);
    check(d.directory.current == null, "leave honours");
  }

  void sheets() {
    for (boolean en : new boolean[] {false, true}) {
      d.english = en;
      d.appearance = en ? 1 : 2;
      d.menu.start(Icon.PODIUM, "Standings");
      for (int i = 0; i < 12; i++) {
        QuickMenu.Choice choice =
            d.menu
                .add(Icon.SHIELD, "Borussia Mönchengladbach Football Club", () -> {})
                .rank(i + 1)
                .detail("Champions League")
                .value("+11 pts")
                .current(i == 0);
        if (i == 6) choice.award(new Archive.Award("", "2023", "", "fifa.cwc"));
      }
      surface.requested.clear();
      draw();
      check(!surface.requested.contains(HonourArt.CLUB_CLASSIC), "no trophy request below fold");
      keys(NEXT);
      draw();
      check(
          surface.requested.contains(HonourArt.CLUB_CLASSIC)
              && !surface.requested.contains(Trophy.CLUB_WORLD.url),
          "historical Club World Cup");
      SpokenControls controls = new SpokenControls(d, data.now);
      check(
          controls.items.size() == 6
              && controls.items.get(0).selected
              && controls.items.get(0).text.contains("+11 pts"),
          "spoken value and selection");
      check(
          controls.items.get(5).y + controls.items.get(5).h < 1000,
          "last row clear of menu footer");
      keys(BACK);
      check(!d.menu.active(), "dismiss populated menu");
    }
  }

  private void gameOrder() throws Exception {
    for (String id : new String[] {"401910132", "401884700"}) {
      TestData t = new TestData();
      t.choose(id);
      Deck deck = t.deck;
      Match m = deck.hero();
      boolean nba = id.equals("401910132");
      Match.Team first = nba ? m.away : m.home, second = nba ? m.home : m.away;
      check(m.teamAt(0) == first && m.teamAt(1) == second, "left and top team identity");
      check(m.team(0) == m.home && m.team(1) == m.away, "parser sides stay home first");
      check(m.displayScore().equals(first.score + " – " + second.score), "displayed result");
      Match.Detail detail = t.boards.details(m);
      if (nba) {
        check(first.score != second.score, "asymmetric basketball fixture");
        Analysis.Play end = detail.analysis.plays.get(detail.analysis.plays.size() - 1);
        check(m.displayScore(end).equals(end.away + " – " + end.home), "replay result");
        check(Surface.Chart.AWAY_SHOTS.x < Surface.Chart.HOME_SHOTS.x, "visitor court on left");
        check(
            BoxScore.visible(m, detail, 2).get(0) == detail.sides[1].players.get(0),
            "away roster first");
        check(
            BoxScore.visible(m, detail, BoxScore.start(m, detail, 0)).get(0)
                == detail.sides[0].players.get(0),
            "home roster second");
      }
      deck.openMatch(m);
      deck.input(UP, t.now);
      deck.input(OK, t.now);
      check(deck.directory.current.team.id.equals(first.id), "open left team");
      deck.input(BACK, t.now);
      deck.input(RIGHT, t.now);
      deck.input(OK, t.now);
      check(deck.directory.current.team.id.equals(second.id), "open right team");
      deck.input(BACK, t.now);
      deck.input(DOWN, t.now);
      deck.input(LEFT, t.now);
      deck.input(OK, t.now);
      check(
          deck.menu.items.get(1).team.id.equals(first.id)
              && deck.menu.items.get(2).team.id.equals(second.id),
          "box picker order");
    }
  }

  /** Replay the quick reversals and page keys from a TV session with data already loaded. */
  private void scheduleReversal(boolean english, int mode) {
    Deck board = new Deck(data.boards);
    board.catalog = data.names;
    board.appearance = english ? 1 : 2;
    board.english = english;
    board.effects = mode;
    long at = data.now;
    board.reconcile(at);
    for (Deck.Key key : new Deck.Key[] {UP, DOWN, OK, RIGHT}) board.input(key, at += 250);
    check(board.page == SCHEDULE && !board.filterFocus && !board.navigation, "Enter from tab");
    int row = board.selected(board.list()) + 2;
    String expected = board.list().get(row).key;
    for (Deck.Key key : new Deck.Key[] {DOWN, DOWN, DOWN, UP, DOWN, UP, DOWN, DOWN, UP, UP}) {
      board.input(key, at += 65);
      new DeckPainter(surface, board, at + 32).draw();
      check(
          surface.focusCount == 1 && surface.balanced(), "Single usable focus after rapid " + key);
    }
    check(expected.equals(board.current().key), "Focus followed last input");
    board.input(NEXT, at += 250);
    check(board.current().key.equals(board.list().get(row + 6).key), "Next page, same row");
    board.input(PREV, at += 250);
    board.input(OK, at += 100);
    check(
        board.page == DETAIL && expected.equals(board.current().key),
        "Confirm after reverse paging");
    new DeckPainter(surface, board, at + 42).draw();
    board.input(BACK, at += 65);
    new DeckPainter(surface, board, at + 32).draw();
    check(
        board.page == SCHEDULE
            && expected.equals(board.current().key)
            && surface.focusCount == 1
            && surface.balanced(),
        "Back restores match across effects modes");
    board.input(BACK, at += 65);
    board.input(LEFT, at += 65);
    check(board.menu.active() && board.menu.items.size() == 7, "Group picker after quick return");
    board.input(BACK, at += 65);
    check(
        board.filterFocus && !board.menu.active() && board.page == SCHEDULE,
        "Dismiss just the group picker");
  }

  private void searchActions(boolean english) {
    Deck board = new Deck(data.boards);
    board.catalog = data.names;
    board.english = english;
    long at = data.now;
    board.reconcile(at);
    board.studio.root();
    board.input(OK, at);
    board.search("Bayern");
    Studio s = board.studio;
    check(
        s.screen.view == Studio.View.SEARCH && s.rows.size() > 1, "Search contains a local record");
    board.input(OK, at += 400);
    check(s.wantsKeyboard && s.screen.view == Studio.View.SEARCH, "First action edits the phrase");
    board.search("Bayern");
    board.input(DOWN, at += 450);
    Studio.Row row = s.selected();
    check(!s.wantsKeyboard && row.subject != null, "Second action selects a search result");
    String key = row.subject.key;
    board.input(OK, at += 200);
    check(
        s.screen.view == Studio.View.PERSON && s.screen.subject.key.equals(key),
        "Open the selected record");
    board.input(BACK, at += 300);
    check(
        s.screen.view == Studio.View.SEARCH && s.selected().subject.key.equals(key),
        "Back also preserves result after a recent entry was saved");
    board.input(BACK, at += 150);
    check(s.screen.view == Studio.View.FIND, "Return to search home");
  }

  int run() throws Exception {
    gameOrder();
    for (boolean english : new boolean[] {false, true}) {
      for (int mode = 0; mode < 3; mode++) scheduleReversal(english, mode);
      searchActions(english);
    }
    for (boolean en : new boolean[] {false, true}) {
      d.english = en;
      d.appearance = en ? 1 : 2;
      d.reduceMotion = en;
      traverse();
    }
    schedule();
    detailRoutes();
    career();
    honours();
    sheets();
    return checks;
  }
}
