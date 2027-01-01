package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;
import static tv.sportdeck.Discover.*;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;

final class DiscoverScenarios {
  private int checks;
  private long now;

  private void check(boolean condition, String reason) {
    if (!condition) throw new AssertionError("Discover: " + reason);
    checks++;
  }

  private void press(Deck d, Deck.Key... keys) {
    for (Deck.Key key : keys) check(d.input(key, now), "unexpected exit on " + key);
  }

  private void index(TestData td) {
    List<Classics.Entry> entries = new Classics(td.names).entries;
    Set<String> keys = new HashSet<>();
    int nba = 0;
    for (Classics.Entry entry : entries) {
      Match m = entry.game;
      check(
          keys.add(m.key)
              && m.start > 0
              && m.start < now
              && m.state == Match.State.FINAL
              && m.scored(),
          "unique verified final " + m.key);
      if (m.nba()) nba++;
      check(!entry.zh.isEmpty() && !entry.en.isEmpty(), "both headlines");
      check(!m.home.id.equals(m.away.id), "distinct opponents");
      for (int slot = 0; slot < 2; slot++) {
        Match.Team team = m.teamAt(slot);
        Subject player = entry.cards[slot + 1];
        check(
            entry.cards[slot == 0 ? 0 : 3].team == team && player.team == team,
            "profile order " + m.key);
        check(
            player.valid()
                && player.name(false).equals(player.name(true))
                && player.key.startsWith(m.league.sport() + "/p/"),
            "player identity");
        check(Integer.parseInt(player.player.stats[0]) <= team.score, "consistent scoring");
        List<ProfileLabels.Metric> cells = ProfileLabels.box(player);
        List<ProfileLabels.Metric> club = ProfileLabels.box(entry.cards[slot == 0 ? 0 : 3]);
        check(cells.size() == 3 && club.size() == 2, "profile columns");
        check(
            cells.get(2).key.equals(m.nba() ? "assists" : "totalShots")
                && club.get(1).key.equals(m.nba() ? "threePointFieldGoalsMade" : "shotsOnTarget"),
            "correct player and team fields");
        for (int k = 0; k < 3; k++)
          check(cells.get(k).value.equals(player.player.stats[k]), "box value");
        if (m.nba()) {
          int points = 0;
          for (String value : team.periods) points += Integer.parseInt(value);
          check(team.periods.size() == m.period && points == team.score, "quarters and overtime");
        } else
          check(
              Integer.parseInt(team.stats.get("totalShots")) > 0, "missing archive stat " + m.key);
      }
      boolean found = false;
      for (Classics.Entry candidate : entries) {
        Subject link = entry.connection(candidate);
        if (link == null) continue;
        found = true;
        check(candidate != entry && candidate.game.nba() == m.nba(), "sport-scoped links");
      }
      check(found, "no dead Related games button for " + m.key);
    }
    check(entries.size() == 30 && nba == 12, "classic pool coverage");
  }

  private void cycle(Deck d, int count, int filter) {
    Discover ui = d.discover;
    Set<String> keys = new HashSet<>();
    for (int i = 0; i < count; i++) {
      Match m = ui.feature.game;
      check(keys.add(m.key) && !m.key.equals(ui.other.key), "no duplicate before cycle ends");
      check(
          filter == ALL || (filter == NBA) == m.nba() && ui.other.nba() == m.nba(),
          "sport filter applies to both cards");
      press(d, NEXT);
      check(ui.feature.game != m, "shuffle must advance");
    }
  }

  private void draw(Deck d, DesktopSurface canvas) {
    canvas.requested.clear();
    new DeckPainter(canvas, d, now).draw();
    check(canvas.focusCount == 1 && canvas.balanced(), "one clear focus target");
    // Each form card can show a player and crest, or two opponents. A table rank has no rival.
    int limit = 9;
    if (d.discover.form != null) {
      limit = 0;
      for (InForm.Pick pick : d.discover.form.picks) {
        if (pick == null) continue;
        limit += pick.who.player != null || pick.game != null ? 2 : 1;
      }
    }
    check(canvas.requested.size() <= limit, "media confined to visible profiles and crests");
    canvas.textBounds.check(145, 955);
  }

  private void offline(TestData td, DesktopSurface canvas) {
    Deck d = new Deck(new Boards());
    d.catalog = td.names;
    Discover ui = d.discover;
    d.go(Deck.SECTIONS.indexOf(DISCOVER), now);
    check(ui.archivedOther() && d.current() == null, "offline alternate classic");
    cycle(d, 30, ALL);
    for (boolean en : new boolean[] {true, false}) {
      d.english = en;
      for (int appearance : new int[] {1, 2}) {
        d.appearance = appearance;
        d.effects = appearance;
        canvas.labels.clear();
        draw(d, canvas);
        for (Subject item : ui.feature.cards)
          for (ProfileLabels.Metric m : ui.cardStats(item))
            check(
                canvas.labels.contains(m.value) && canvas.labels.contains(m.label(en, true)),
                "each card has distinct numbers and labels");
        press(d, OK);
        check(
            d.archived() && d.held == ui.feature.game && d.boards.games().isEmpty(),
            "classic remains outside the board");
        press(d, BACK);
        check(d.page == DISCOVER && ui.cursor == FEATURE, "return to classic");
        press(d, NEXT);
      }
    }
    Classics.Entry prior = ui.feature;
    press(d, UP, OK, DOWN, PREV);
    check(prior == ui.feature, "previous classic");
    press(d, UP, RIGHT, OK);
    check(d.menu.active(), "related choices");
    press(d, OK);
    check(ui.feature.connection(prior) != null && ui.cursor == FEATURE, "related game selection");
    press(d, UP, RIGHT, RIGHT, OK);
    check(ui.form != null, "in-form view");
    for (InForm.Pick p : ui.form.picks)
      check(
          p.classic && p.source(d).contains(Dates.full(p.game.start, d.english)),
          "offline standouts clearly dated");
    draw(d, canvas);
    press(d, DOWN, RIGHT, OK);
    check(d.directory.current.person(), "standout profile");
    press(d, BACK);
    check(ui.form.cursor == 5, "return to same standout");
    press(d, BACK);
    check(ui.form == null && ui.cursor == FORM, "restore In form action");
    press(d, RIGHT, RIGHT, OK);
    cycle(d, 18, FOOTBALL);
    press(d, RIGHT, OK);
    cycle(d, 12, NBA);
    press(d, DOWN, OK);
    check(d.archived() && d.held == ui.other, "other archive route");
    press(d, BACK, LEFT, DOWN);
    for (int i = 0; i < 4; i++) {
      Subject item = ui.feature.cards[i];
      check(FocusLabels.focusLabel(d).contains(item.name(d.english)), "spoken card");
      press(d, STAR, OK);
      check(
          d.library.has(item)
              && d.directory.current.team == item.team
              && d.directory.current.athlete == item.player,
          "open matching profile");
      press(d, BACK);
      check(
          ui.cursor == FIRST + i && d.directory.current == null && d.visits.isEmpty(),
          "restore selected profile card");
      press(d, RIGHT);
    }
    press(d, BACK);
    check(d.navigation && d.nav == Deck.SECTIONS.indexOf(DISCOVER), "back returns to tab");
  }

  private void leaders(TestData td, DesktopSurface canvas) throws Exception {
    Deck d = new Deck(new Boards());
    d.catalog = td.names;
    d.english = true;
    d.appearance = 2;
    d.go(Deck.SECTIONS.indexOf(DISCOVER), now);
    d.browse.enter(League.PREMIER);
    RankingParser parser = new RankingParser(td.names);
    for (Rankings.Metric metric : Arrays.asList(Rankings.Metric.TABLE, Rankings.Metric.GOALS)) {
      boolean players = metric == Rankings.Metric.GOALS;
      Rankings r =
          parser.parse(
              League.PREMIER, metric, TestData.bytes(players ? "leaders-eng" : "standings-eng"));
      d.browse.metricIndex = players ? 1 : 0;
      d.browse.replaceRanking(d, r, now);
      if (d.discover.cursor != FORM) press(d, UP, RIGHT, RIGHT);
      press(d, OK);
      InForm form = d.discover.form;
      InForm.Pick first = form.picks[players ? InForm.COLUMNS : 0];
      check(
          first.ranking == r && first.rank <= 3 && first.note(d).contains("#"),
          "loaded latest ranking provides dated leaders");
      draw(d, canvas);
      d.browse.chooseSeason(2021);
      d.browse.replaceRanking(d, new Rankings(r.league, metric, "2020/21", r.pages, 2021), now);
      press(d, NEXT);
      for (InForm.Pick p : form.picks) check(p.classic, "historical ranking excluded from form");
      press(d, BACK);
      d.browse.chooseSeason(0);
    }
  }

  private void currentForm(DesktopSurface canvas) throws Exception {
    TestData td = new TestData();
    Deck d = td.deck;
    d.go(Deck.SECTIONS.indexOf(DISCOVER), now);
    press(d, UP, RIGHT, RIGHT, OK);
    InForm form = d.discover.form;
    Set<String> ids = new HashSet<>();
    for (InForm.Pick p : form.picks) {
      check(ids.add(p.who.key), "unique sport and profile keys");
      check(!p.classic && p.game != null, "recent performances before classics");
      if (p.who.player != null)
        check(
            td.boards
                .details(p.game)
                .sides[p.game.home == p.who.team ? 0 : 1]
                .players
                .contains(p.who.player),
            "player belongs to the scoring side");
    }
    for (boolean en : new boolean[] {true, false}) {
      d.english = en;
      draw(d, canvas);
      press(d, UP);
      draw(d, canvas);
      press(d, DOWN);
    }
    Set<String> buttons = new HashSet<>();
    for (SpokenControls.Item item : new SpokenControls(d, now).items) {
      check(!item.identity.startsWith("discover/"), "no hidden actions");
      if (item.identity.startsWith("form/")) check(buttons.add(item.identity), "unique action");
    }
    check(buttons.size() == 9, "refresh and eight profiles");
    InForm.Pick first = form.picks[0];
    td.boards.replace(first.game.league, Collections.emptyList(), now + 5);
    d.reconcile(now + 5);
    press(d, STAR, OK);
    check(
        d.library.has(first.who) && d.directory.current.team == first.who.team,
        "late update cannot retarget a snapshot");
    press(d, BACK, BACK);
    check(!d.navigation && d.discover.cursor == FORM, "exact restore after two-level Back");
  }

  private Runnable response(BlockingQueue<Runnable> ui) throws Exception {
    Runnable result = ui.poll(3, TimeUnit.SECONDS);
    check(result != null, "missing In form reply");
    return result;
  }

  private void requests(TestData td, DesktopSurface canvas) throws Exception {
    Deck d = new Deck(new Boards());
    d.catalog = td.names;
    d.go(Deck.SECTIONS.indexOf(DISCOVER), now);
    RankingParser parser = new RankingParser(td.names);
    Rankings nba = parser.parse(League.NBA, Rankings.Metric.PTS, TestData.bytes("leaders-nba"));
    Rankings eng =
        parser.parse(League.PREMIER, Rankings.Metric.GOALS, TestData.bytes("leaders-eng"));
    Rankings old = new Rankings(nba.league, nba.metric, "2020/21", nba.pages, 2021);
    d.browse.enter(League.NBA);
    d.browse.chooseSeason(2021);
    d.browse.metricIndex = 1;
    d.browse.replaceRanking(d, old, now);
    int revision = d.browse.revision;
    List<League> calls = new CopyOnWriteArrayList<>();
    BlockingQueue<Runnable> ui = new LinkedBlockingQueue<>();
    Feed feed =
        new Feed() {
          public Match.Detail detail(Match m) {
            throw new AssertionError();
          }

          public List<Match> board(League l, String day) {
            throw new AssertionError();
          }

          public Rankings rankings(League l, Rankings.Metric m) throws IOException {
            calls.add(l);
            if (l == League.NBA && m == nba.metric) return calls.size() > 4 ? old : nba;
            if (l == League.PREMIER && m == eng.metric) {
              if (calls.size() > 4) throw new IOException("offline");
              return eng;
            }
            throw new AssertionError("unexpected request");
          }
        };
    BrowseEngine engine = new BrowseEngine(feed, d, ui::add, () -> {});
    try {
      engine.check(now);
      press(d, UP, RIGHT, RIGHT, OK);
      engine.check(now);
      Runnable first = response(ui), second = response(ui);
      InForm cancelled = d.discover.form;
      press(d, BACK);
      engine.check(now);
      first.run();
      second.run();
      for (InForm.Pick p : cancelled.picks) check(p.classic, "late response after Back");
      press(d, OK, DOWN);
      InForm form = d.discover.form;
      // Only the first NBA fixture row has an athlete ID. Keep that athlete eligible.
      if (form.picks[4].who.player.id.equals(nba.pages.get(0).rows.get(0).athlete.id))
        form.cursor++;
      int slot = form.cursor;
      InForm.Pick anchor = form.picks[slot];
      engine.check(now);
      engine.check(now);
      response(ui).run();
      response(ui).run();
      check(form.picks[slot] == anchor && form.cursor == slot, "protect focused classic");
      check(
          calls.size() == 4 && Collections.frequency(calls, League.NBA) == 2,
          "two cold requests per entry and no loading on the main page");
      press(d, STAR, OK);
      check(
          d.library.has(anchor.who) && d.directory.current.athlete == anchor.who.player,
          "focused classic stays actionable");
      engine.check(now);
      press(d, BACK, UP);
      engine.check(now);
      Set<Rankings> rankings = new HashSet<>();
      Set<String> profiles = new HashSet<>();
      for (int i = 0; i < InForm.COUNT; i++) {
        InForm.Pick p = form.picks[i];
        check(profiles.add(p.who.key), "no duplicate leader identity");
        if (i < InForm.COLUMNS) check(p.classic, "teams left alone");
        else {
          rankings.add(p.ranking);
          check(
              !p.classic && p.rank <= 3 && p.source(d).contains("2026-27"),
              "current player leaderboard");
        }
      }
      check(rankings.contains(nba) && rankings.contains(eng), "both sports represented");
      draw(d, canvas);
      press(d, NEXT);
      engine.check(System.currentTimeMillis());
      check(!form.refreshing() && form.leaders.pending.isEmpty() && !form.picks[4].classic, "cached players on refresh");
      long expired = System.currentTimeMillis() + 301000L;
      for (int sport : new int[] {FOOTBALL, NBA}) {
        press(d, BACK);
        d.discover.filter = sport;
        press(d, OK);
        form = d.discover.form;
        engine.check(expired);
        response(ui).run();
        check(
            calls.get(calls.size() - 1) == (sport == NBA ? League.NBA : League.PREMIER)
                && form.leaders.pending.isEmpty(),
            "one request per filtered sport");
        engine.check(expired);
        for (InForm.Pick p : form.picks) check(p.classic, "offline or mismatched edition");
      }
      check(calls.size() == 6 && ui.isEmpty(), "no retries on heartbeat or cache hit");
      check(
          d.browse.revision == revision
              && d.browse.ranking == old
              && d.browse.season == 2021
              && d.browse.received == now
              && d.browse.failed == 0
              && d.browse.pending == 0,
          "Discover callback leaves historical browse state untouched");
    } finally {
      engine.stop();
    }
  }

  private void live(TestData td, DesktopSurface canvas) {
    Deck d = td.deck;
    Discover ui = d.discover;
    press(d, UP, RIGHT, DOWN);
    check(d.page == DISCOVER && !ui.archivedOther() && ui.other.live(), "fresh live pick");
    press(d, RIGHT);
    Match game = ui.other;
    draw(d, canvas);
    Set<String> buttons = new HashSet<>();
    for (SpokenControls.Item node : new SpokenControls(d, now).items)
      if (node.identity.startsWith("discover/")) {
        check(buttons.add(node.identity), "distinct spoken ID");
        if (node.selected) check(node.identity.endsWith(game.key), "focus follows game key");
      }
    check(buttons.size() == LAST + 1, "all visible controls accessible");
    press(d, OK);
    check(d.current() == game && !d.archived(), "live opens directly");
    press(d, BACK);
    td.boards.replace(game.league, Collections.emptyList(), now + 1);
    d.reconcile(now + 1);
    check(ui.other == game && ui.unavailable(now + 1), "late response cannot retarget focus");
    press(d, OK);
    check(d.page == DISCOVER && ui.other != game, "refresh instead of opening a different game");
    now += 1000000;
    press(d, LEFT);
    d.reconcile(now);
    check(ui.archivedOther(), "stale slate falls back to archive");
  }

  int run(DesktopSurface canvas) throws Exception {
    TestData td = new TestData();
    now = td.now;
    index(td);
    offline(td, canvas);
    leaders(td, canvas);
    requests(td, canvas);
    currentForm(canvas);
    live(td, canvas);
    return checks;
  }
}
