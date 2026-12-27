package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;
import static tv.sportdeck.League.*;

import java.util.*;

final class ArchiveSearchScenarios {
  private final TestData fixture = new TestData();
  private final Deck d = fixture.deck;
  private final Studio ui = d.studio;
  private final Browse b = d.browse;
  private int checks;

  ArchiveSearchScenarios() throws Exception {}

  int run(DesktopSurface surface) throws Exception {
    seasons();
    edit();
    playerRows(surface);
    footballPlayers(surface);
    results();
    return checks;
  }

  private void keys(Deck.Key... keys) {
    for (Deck.Key k : keys) check(d.input(k, fixture.now), "unexpected exit " + k);
  }

  private void check(boolean valid, String message) {
    if (!valid) throw new AssertionError(message + " / " + FocusLabels.focusLabel(d));
    checks++;
  }

  private boolean has(String id) {
    for (Studio.Row row : ui.rows) if (row.game != null && row.game.key.equals(id)) return true;
    return false;
  }

  private void seasons() {
    check(
        BracketSeason.next(ASIAN, 2007, -1) == 2004
            && BracketSeason.next(AMERICAS, 1987, -1) == 1983
            && BracketSeason.next(AMERICAS, 1925, 1) == 1926
            && BracketSeason.next(POKAL, 1953, -1) == 1944
            && BracketSeason.next(CHAMPIONS, 1956, -1) == 1956,
        "edition picker respects the competition's history and cancelled seasons");
    keys(SEARCH);
    check(d.page == RANKINGS && ui.wantsKeyboard && ui.screen == null, "remote search");
    d.search("NBA 1984");
    keys(DOWN, DOWN, OK);
    check(
        ui.screen.bracket != null && ui.screen.year == 1984 && ui.screen.league == NBA,
        "oldest verified draw independent of leaderboard coverage");
    keys(BACK);
    check(ui.screen.text.equals("NBA 1984"), "draw returns to original query");
    d.search("NBA 1983");
    check(
        ui.rows.stream().filter(r -> r.subject != null && r.subject.league == NBA).count() == 1,
        "early season rankings only, no unverified draw");
    d.search("EURO 1968");
    keys(DOWN, OK);
    check(
        ui.screen.bracket != null && ui.screen.year == 1968 && ui.screen.league == EURO,
        "European Championship predating archived rankings");
    keys(BACK);
    d.search("英超 2011/12");
    check(has("eng.1:318011"), "football uses opening year");
    d.search("Premier League 2010/11");
    check(!has("eng.1:318011"), "adjacent year excluded");
    d.search("La Liga 2016/17");
    check(has("esp.1:458756"), "league spelling and season");
    d.search("NBA 2016");
    check(has("nba:400878160") && ui.screen.query == null, "indexed final");
    keys(DOWN, OK);
    check(
        ui.screen == null && b.league == NBA && b.season == 2016 && d.data.view == DataHub.TABLE,
        "edition deep link");
    keys(BACK, OK);
    d.search("2007/08/15");
    check(
        ui.screen == null
            && d.page == SCHEDULE
            && d.timeline.period.key.equals("20070815")
            && d.timeline.league() == NBA,
        "day vs season");
    keys(BACK);
    d.search("2024-02");
    check(d.page == SCHEDULE && d.timeline.period.key.equals("202402"), "calendar month");
    keys(BACK);
  }

  private void edit() throws Exception {
    b.enter(NBA);
    b.ranking =
        new RankingParser(fixture.names)
            .parse(NBA, Rankings.Metric.TABLE, TestData.bytes("standings-nba"));
    d.search("Los Angeles");
    int second = -1;
    Set<String> seen = new HashSet<>();
    for (int i = 0; i < ui.rows.size(); i++) {
      Subject item = ui.rows.get(i).subject;
      if (item != null && item.team != null && item.player == null && seen.add(item.key))
        second = i;
    }
    check(seen.size() >= 2, "two LA teams");
    ui.screen.cursor = second;
    Subject before = ui.selected().subject;
    keys(OK, BACK);
    check(before.key.equals(ui.selected().subject.key), "selection survives recents reordering");
    Studio.Screen old = ui.screen;
    d.search("20260231");
    check(
        ui.screen == old && ui.selected().subject.key.equals(before.key),
        "invalid edit preserves results");
    keys(BACK);
  }

  private Rankings players() throws Exception {
    org.json.JSONObject root = Archive.json(TestData.bytes("leaders-nba"));
    NbaTotalsScenarios.seasonLine(root.getJSONArray("athletes").getJSONObject(0), 70, 2527);
    return new RankingParser(fixture.names).parse(NBA, b.metric(), root, b.season, null);
  }

  private void playerRows(DesktopSurface surface) throws Exception {
    b.enter(NBA);
    b.chooseSeason(2024);
    d.data.cursor = DataHub.PEOPLE;
    keys(OK);
    check(b.metric() == Rankings.Metric.PTS && d.data.view == DataHub.PLAYERS, "player entry");
    Rankings wrongSeason =
        new RankingParser(fixture.names).parse(NBA, b.metric(), TestData.bytes("leaders-nba"));
    b.ranking = wrongSeason;
    check(d.data.index.list().isEmpty(), "current leaders cannot fill a historical list");
    b.ranking = players();
    List<DataIndex.Entry> items = d.data.index.list();
    check(!items.isEmpty() && items.get(0).stat(d).equals("36.1"), "numeric player row");
    b.chooseSeason(2017);
    b.ranking = players();
    keys(OK);
    Directory.Entry athlete = d.directory.current;
    athlete.loadCareer(
        Archive.career(Archive.json(TestData.bytes("career-nba")), NBA, fixture.names));
    athlete.tab = 1;
    check(
        athlete.careerYear == 2017
            && athlete.cursor[1] >= athlete.offset()
            && athlete.highlighted(athlete.records().get(athlete.cursor[1])),
        "selected edition on career page");
    frame(surface);
    keys(BACK);
    b.chooseSeason(2024);
    b.ranking = players();
    for (boolean english : new boolean[] {true, false}) {
      d.english = english;
      for (int theme : new int[] {1, 2}) {
        d.appearance = theme;
        d.effects = 1;
        frame(surface);
        check(
            surface.labels.contains("36.1") && surface.labels.contains(d.tr("场均分", "PPG")),
            "main player metric and value");
        keys(UP);
        frame(surface);
        keys(LEFT);
        frame(surface);
        keys(BACK);
      }
    }
    keys(UP, OK);
    check(d.menu.items.size() == 5, "NBA individual categories");
    keys(DOWN, OK);
    check(
        b.season == 2024 && b.metric() == Rankings.Metric.REB && d.data.index.list().isEmpty(),
        "switch invalidates previous rows");
    frame(surface);
    keys(UP, LEFT, OK);
    check(d.menu.items.get(d.menu.cursor).label.equals("2023/24"), "season in player directory");
    keys(LEFT, OK);
    check(b.season == 2025 && b.metric() == Rankings.Metric.REB, "season preserves category");
    keys(BACK);
    check(
        d.data.view == DataHub.HUB && b.metric() == Rankings.Metric.REB,
        "retain the selected statistic on collapse");
  }

  private void footballPlayers(DesktopSurface surface) throws Exception {
    b.enter(PREMIER);
    d.data.cursor = DataHub.PEOPLE;
    keys(OK);
    org.json.JSONObject source = Archive.json(TestData.bytes("leaders-eng"));
    org.json.JSONArray leaders =
        source.getJSONArray("stats").getJSONObject(0).getJSONArray("leaders");
    String longName = "Maximilian Alexander de la Cruz Fernández-Martínez";
    leaders.getJSONObject(1).getJSONObject("athlete").put("displayName", longName);
    b.replaceRanking(
        d,
        new RankingParser(fixture.names).parse(PREMIER, b.metric(), source, 0, null),
        fixture.now);
    List<DataIndex.Entry> players = d.data.index.list();
    check(
        players.get(7).place().equals("=7") && players.get(8).place().equals("=7"),
        "equal goal totals keep the same position across pages");
    check(players.get(11).place().equals("=12"), "a tie skips occupied positions");
    for (boolean english : new boolean[] {true, false}) {
      d.english = english;
      d.reduceMotion = true;
      for (boolean large : new boolean[] {true, false}) {
        d.appearance = large ? 1 : 2;
        d.largeRankings(large);
        surface.requested.clear();
        frame(surface);
        int count = 0;
        for (SpokenControls.Item item : new SpokenControls(d, fixture.now).items) {
          if (!item.identity.startsWith("directory/")) continue;
          check(
              item.y == d.data.rowTop(count) && item.w == DataHub.LIST_WIDTH,
              "one full-width action per visible row");
          if (count == 1) check(item.text.contains(longName), "full accented name in both locales");
          if (count == 2)
            check(item.text.contains(d.tr("并列第 3 名", "Tied #3")), "announce tied position");
          count++;
        }
        check(count == (large ? 6 : 8), "list respects ranking text size");
        for (int i = count; i < players.size(); i++)
          if (surface.requested.contains(players.get(i).subject.player.photo))
            throw new AssertionError("off-screen player artwork");
      }
    }
    keys(NEXT, DOWN);
    DataIndex.Entry selected = d.data.index.list().get(9);
    check(FocusLabels.focusLabel(d).equals(selected.label(d)), "selected label includes stats");
    keys(OK, BACK);
    check(
        d.data.index.at == 9 && d.data.index.list().get(9).key().equals(selected.key()),
        "profile returns to the same page and player");
    keys(UP, UP);
    check(d.data.index.at == 7 && d.data.header < 0, "Up crosses a page boundary");
    keys(BACK);
    b.enter(NBA);
  }

  private void frame(DesktopSurface surface) {
    surface.labels.clear();
    new DeckPainter(surface, d, fixture.now + 400).draw();
    check(surface.focusCount == 1 && surface.balanced(), "profile focus and bounds");
    surface.textBounds.check(158, 969);
  }

  private void results() throws Exception {
    keys(BACK, BACK, BACK, LEFT, LEFT, DOWN, RIGHT, OK);
    check(d.page == SCHEDULE && !d.timeline.period.contains(fixture.now), "Games results");
    Match current = null;
    for (Match game : d.boards.games()) if (game.live()) current = game;
    check(current != null, "live fixture");
    d.visit(current);
    check(!d.archived(), "opening live search result from history");
    Match updated = null;
    List<Match> games = fixture.feed.parse(current.league, TestData.bytes(current.league.key));
    for (Match m : games) if (m.key.equals(current.key)) updated = m;
    d.boards.replace(current.league, games, fixture.now + 1);
    d.reconcile(fixture.now + 2);
    check(updated != null && d.held == updated, "live refresh during archive navigation");
    keys(BACK);
    d.search("NBA 2016");
    keys(DOWN, OK);
    check(
        d.page == RANKINGS && b.season == 2016 && !ui.wantsKeyboard,
        "season link from game search");
  }
}
