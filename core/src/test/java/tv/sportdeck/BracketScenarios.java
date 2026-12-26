package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.League.*;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.json.*;

final class BracketScenarios {
  private final TestData sample = new TestData();
  private final Deck d = sample.deck;
  private final Studio ui = d.studio;
  private final DesktopSurface surface = new DesktopSurface();
  private long now = sample.now;
  private int count;

  BracketScenarios() throws Exception {}

  private void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
    count++;
  }

  private void tap(Deck.Key... keys) {
    for (Deck.Key key : keys) d.input(key, now += 65);
  }

  private Match.Team side(String id, int score, int pens) {
    return new Match.Team(
        id,
        "Club Atlético " + id + " of the Greater Metropolitan Area",
        "城市体育俱乐部" + id,
        "Club " + id,
        id,
        "",
        "",
        0xff155698,
        score,
        pens,
        Collections.emptyList(),
        Collections.emptyMap());
  }

  private Match fixture(
      League league, int game, String stage, String home, String away, int a, int b) {
    return game(
        league,
        game,
        side(home, a, -1),
        side(away, b, -1),
        Match.State.FINAL,
        new GameInfo(league == NBA ? 2025 : 2024, stage, 0, -1, -1, "", ""));
  }

  private Match game(
      League l, int number, Match.Team home, Match.Team away, Match.State state, GameInfo context) {
    return new Match(
        l,
        "" + number,
        Dates.parse("2025-04-01T12:00Z") + number * 3600000L,
        state,
        "",
        "",
        0,
        home,
        away,
        "",
        "",
        "",
        "",
        context);
  }

  private void graph() {
    Match one =
        game(
            CHAMPIONS,
            1,
            side("A", 2, -1),
            side("B", 0, -1),
            Match.State.FINAL,
            new GameInfo(2024, "semifinals", 1, -1, -1, "", ""));
    Match two =
        game(
            CHAMPIONS,
            2,
            side("B", 3, 4),
            side("A", 1, 5),
            Match.State.FINAL,
            new GameInfo(2024, "semifinals", 2, -1, -1, "", ""));
    Match other = fixture(CHAMPIONS, 3, "semifinals", "C", "D", 2, 0);
    Match finalGame = fixture(CHAMPIONS, 5, "final", "C", "A", 1, 4);
    Match bronze = fixture(CHAMPIONS, 4, "3rd-place-match", "B", "D", 2, 1);
    Match league = fixture(CHAMPIONS, 6, "league-phase", "A", "B", 0, 2);
    Match wrong = fixture(EUROPA, 5, "final", "C", "A", 1, 0);
    List<Match> games = Arrays.asList(finalGame, other, two, one, one, league, bronze, wrong);
    Bracket tree = new Bracket(CHAMPIONS, games);
    Bracket.Tie t = tree.byGame.get(one.key), last = tree.byGame.get(finalGame.key);
    check(
        t == tree.byGame.get(two.key) && t.games.size() == 2 && t.games.get(0) == one,
        "order both legs and deduplicate");
    check(
        tree.byGame.size() == 5 && tree.ties.size() == 4,
        "only knockout matches of this competition");
    check(
        t.result(true).equals("Aggregate 3–3  ·  Pens 4–5") && t.winner.equals("A"),
        "reverse legs, then penalties");
    check(t.result(false, one).equals("总比分 3–3  ·  点球 5–4"), "shootout follows displayed teams");
    check(t.next == last && last.champion() && last.sources.size() == 2, "join by winner id");
    check(
        tree.byGame.get(bronze.key).next == null
            && tree.byGame.get(bronze.key).column == last.column,
        "third place separate from final");
    check(tree.adjacent(last, -1, t) == t, "reverse to the same branch");
    check(
        new Bracket(CHAMPIONS, Arrays.asList(one, finalGame)).ties.get(0).next == null,
        "no advancement from leg one");
    Match replay = fixture(FA_CUP, 7, "third-round", "A", "B", 1, 1);
    Match decided = fixture(FA_CUP, 8, "third-round", "B", "A", 0, 1);
    Bracket.Tie fa = new Bracket(FA_CUP, Arrays.asList(replay, decided)).ties.get(0);
    check(
        !fa.aggregate && fa.games.size() == 2 && fa.result(true).equals("0–1"),
        "replay is not an aggregate");
    Match old =
        game(
            CHAMPIONS,
            9,
            two.home,
            two.away,
            Match.State.FINAL,
            new GameInfo(2023, "semifinals", 2, 6, 0, "B", ""));
    check(
        !BracketSeason.includes(CHAMPIONS, 2025, old)
            && BracketSeason.includes(CHAMPIONS, 2025, one),
        "season filter");
    check(
        new Bracket(CHAMPIONS, Arrays.asList(two, old)).ties.size() == 2,
        "never merge the same teams across seasons");
    check(
        BracketSeason.calendarYear(CLUB_WORLD, 2022) == 2023
            && BracketSeason.calendarYear(CLUB_WORLD, 2023) == 2023,
        "two editions in one calendar year");
    check(
        BracketSeason.next(EURO, 2024, -1) == 2020
            && BracketSeason.calendarYear(EURO, 2020) == 2021,
        "deferred EURO");
    check(
        BracketSeason.next(NATIONS, 2025, -1) == 2023
            && BracketSeason.next(WORLD, 2026, -1) == 2022,
        "skip off-years");
    int supported = 0;
    for (League l : League.ALL) if (BracketSeason.supports(l)) supported++;
    check(
        supported == 19 && !BracketSeason.supports(PREMIER),
        "no knockout tab for a domestic league");
  }

  private List<Match> playoffs() {
    List<Match> games = new ArrayList<>();
    for (int i = 1; i <= 4; i++)
      games.add(
          fixture(
              NBA,
              i,
              "east-first-round",
              i % 2 == 0 ? "B" : "A",
              i % 2 == 0 ? "A" : "B",
              i % 2 == 0 ? 99 : 113,
              i % 2 == 0 ? 113 : 99));
    games.add(
        game(
            NBA,
            7,
            side("B", 0, -1),
            side("A", 0, -1),
            Match.State.POSTPONED,
            games.get(0).context));
    games.add(fixture(NBA, 8, "regular-season", "B", "A", 95, 101));
    games.add(
        game(
            NBA,
            12,
            side("C", 101, -1),
            side("A", 103, -1),
            Match.State.FINAL,
            new GameInfo(2025, "east-semifinals", 0, 2, 4, "A", "")));
    games.add(
        game(
            NBA,
            20,
            side("A", 106, -1),
            side("V", 105, -1),
            Match.State.FINAL,
            new GameInfo(2025, "east-finals", 0, 4, 1, "A", "")));
    games.add(
        game(
            NBA,
            21,
            side("U", 104, -1),
            side("W", 105, -1),
            Match.State.FINAL,
            new GameInfo(2025, "west-finals", 0, 2, 4, "W", "")));
    games.add(
        game(
            NBA,
            22,
            side("A", 106, -1),
            side("W", 105, -1),
            Match.State.FINAL,
            new GameInfo(2025, "nba-finals", 0, 4, 1, "A", "")));
    return games;
  }

  private void render() {
    surface.labels.clear();
    new DeckPainter(surface, d, now += 230).draw();
    surface.textBounds.check(35, 960);
    check(surface.balanced(), "chart clip restored");
    count++;
  }

  private void remote() {
    d.page = Deck.Page.RANKINGS;
    d.browse.enter(NBA);
    d.data.enter();
    tap(RIGHT, RIGHT, RIGHT, RIGHT, RIGHT);
    check(d.data.cursor == DataHub.DRAW, "tree next to standings");
    render();
    tap(OK);
    Studio.Screen screen = ui.screen;
    check(screen.year == 2026, "latest completed NBA playoffs during regular season");
    tap(PREV);
    screen = ui.screen;
    check(screen.year == 2025 && screen.parent == null, "change season without growing history");
    screen.data = new Explorer.Data();
    screen.data.games.addAll(playoffs());
    ui.rebuild();
    BracketView view = screen.bracket;
    Bracket.Tie first = view.selected;
    check(
        first.games.size() == 4
            && first.winner.equals("A")
            && first.result(true).equals("Series 4–0"),
        "count wins by ID, exclude postponed games");
    check(
        view.graph.center == 3 && view.graph.columns.size() == 7,
        "conference finals meet in the middle");
    tap(RIGHT, RIGHT, RIGHT);
    check(view.selected.stage.equals("nba-finals"), "follow the winning branch");
    tap(LEFT, LEFT, LEFT);
    check(view.selected == first, "go back along the same route");
    for (boolean english : new boolean[] {false, true})
      for (int theme : new int[] {1, 2}) {
        d.english = english;
        d.appearance = theme;
        d.reduceMotion = theme == 1;
        ui.rebuild();
        render();
        tap(RIGHT);
        render();
        tap(LEFT);
        check(ui.selected().game == first.game, "focus after a language or theme change");
        SpokenControls spoken = new SpokenControls(d, now);
        check(
            spoken.items.size() == view.graph.ties.size() + 3,
            "all visible ties and actions exposed");
        for (SpokenControls.Item item : spoken.items)
          if (item.identity.endsWith(first.key)) item.focus.run();
        tap(OK);
        check(
            ui.rows.size() == 4 && ui.screen.bracket.mode == BracketView.GAMES, "one row per game");
        render();
        check(surface.labels.contains(first.result(english, ui.selected().game)),
            "series result has its own line above the individual score");
        tap(UP, OK);
        check(d.page == Deck.Page.DETAIL && d.current().id.equals("3"), "open selected game");
        tap(BACK);
        check(ui.screen.cursor == 2 && ui.selected().game.id.equals("3"), "restore game focus");
        tap(BACK);
        check(ui.screen == screen && view.selected == first, "restore branch");
      }
    tap(UP, RIGHT, OK);
    check(ui.screen.bracket.mode == BracketView.ROUNDS, "header opens rounds");
    tap(DOWN, DOWN);
    render();
    check(surface.labels.contains(ui.selected().note) && ui.selected().icon == Icon.CUP,
        "round preview includes its fixture dates");
    tap(BACK);
    check(ui.screen == screen && view.header == 1, "return to header control");
    tap(LEFT, OK);
    check(d.menu.active() && d.menu.items.get(d.menu.cursor).current, "current year in picker");
    tap(BACK, DOWN, BACK);
    check(ui.screen == null && d.data.cursor == DataHub.DRAW, "restore rankings entry");
    tap(LEFT, LEFT, DOWN, RIGHT);
    check(d.browse.metricIndex == 1 && d.data.view == DataHub.TABLE, "first player metric after tree");
    d.browse.chooseSeason(2024);
    tap(UP, RIGHT, RIGHT, OK);
    check(ui.screen.year == 2024, "bracket shortcut follows the rankings season");
    ui.screen.error = true;
    ui.screen.due = Long.MAX_VALUE;
    ui.rebuild();
    render();
    check(surface.focusCount == 1 && surface.labels.contains(ui.screen.bracket.emptyAction()),
        "failed draw has one visible retry target");
    tap(OK);
    check(!ui.screen.error && ui.screen.due == 0, "retry offline without leaving");
    ui.screen.data = new Explorer.Data();
    ui.rebuild();
    tap(OK);
    check(d.menu.active(), "empty tournament can switch season");
    tap(BACK, BACK);
  }

  private void longDraw() {
    BracketView.open(ui, FA_CUP, 2025, BracketView.TREE, "");
    ui.screen.data = new Explorer.Data();
    for (int i = 0; i < 64; i++)
      ui.screen.data.games.add(fixture(FA_CUP, i, "first-round", "A" + i, "B" + i, 1, 2));
    for (int i = 0; i < 32; i++)
      ui.screen.data.games.add(
          fixture(FA_CUP, 100 + i, "second-round", "B" + (2 * i), "B" + (2 * i + 1), 2, 1));
    ui.rebuild();
    BracketView view = ui.screen.bracket;
    for (int i = 0; i < 64; i++) {
      BracketLayout layout = new BracketLayout(view.graph, view.selected);
      check(
          view.selected.row == i
              && layout.visible(view.selected)
              && layout.visible(view.selected.next),
          "keep next round in view");
      if (i == 0 || i == 36 || i == 63) render();
      tap(RIGHT, LEFT, DOWN);
    }
    tap(BACK);
  }

  private void denseDraw() {
    BracketView.open(ui, CHAMPIONS, 2025, BracketView.TREE, "");
    ui.screen.data = new Explorer.Data();
    for (int i = 0; i < 8; i++)
      ui.screen.data.games.add(
          fixture(CHAMPIONS, i, "round-of-16", "A" + i, "B" + i, 10, 2));
    for (int i = 0; i < 4; i++)
      ui.screen.data.games.add(
          fixture(CHAMPIONS, 10 + i, "quarterfinals", "A" + (2 * i), "A" + (2 * i + 1), 1, 2));
    ui.rebuild();
    BracketView view = ui.screen.bracket;
    for (int i = 0; i < 8; i++) {
      d.english = i % 2 == 0;
      d.appearance = d.english ? 1 : 2;
      d.reduceMotion = i < 4;
      ui.rebuild();
      render();
      if (d.motion.running) render(); // Compare accessibility bounds after the slide.
      BracketLayout layout = view.layout();
      check(layout.height(0) / 2 >= 44 && layout.step(0) - layout.height(0) >= 16,
          "comfortable line spacing and focus ring clearance");
      check(view.selected.row == i && layout.visible(view.selected.next),
          "scrolling keeps the route to the quarter-finals");
      int start = layout.offsets[0] + 1;
      check(surface.labels.contains(start + "–" + (start + layout.capacity - 1) + "/8"),
          "visible position in a long round");
      int targets = 0;
      for (SpokenControls.Item item : new SpokenControls(d, now).items)
        if (item.selected && item.identity.endsWith(view.selected.key)) {
          targets++;
          check(surface.focusBounds.contains(item.x, item.y, item.w, item.h),
              "visible focus encloses its accessible bounds");
        }
      check(targets == 1 && surface.focusCount == 1, "one focused fixture while scrolling");
      tap(DOWN);
    }
    tap(OK, BACK);
    check(view.selected.row == 7, "preserve last visible row on return");
    tap(BACK);
  }

  private void fetch() throws Exception {
    JSONObject archive = new JSONObject(new String(TestData.bytes("center"), "UTF-8"));
    JSONObject nba = archive.getJSONObject("playoffs");
    JSONObject e = nba.getJSONArray("events").getJSONObject(0);
    e.getJSONObject("season").put("type", 2).put("slug", "regular-season");
    Match regular = sample.feed.parse(NBA, nba.toString().getBytes("UTF-8")).get(0);
    check(
        !regular.context.series() && !BracketSeason.knockout(regular),
        "misleading playoff metadata on a regular game");
    byte[] semi = archive.getJSONObject("semi").toString().getBytes("UTF-8");
    AtomicInteger hits = new AtomicInteger();
    AtomicBoolean interrupted = new AtomicBoolean(true);
    SeasonFeed source =
        new SeasonFeed(
            sample.feed,
            (league, date, limit) -> {
              hits.incrementAndGet();
              if (date.equals("2025") && interrupted.get()) throw new IOException("missing autumn");
              return semi;
            });
    Explorer.Data partial = source.load(CHAMPIONS, 2026);
    check(partial.partial && partial.games.size() == 1, "partial season still playable");
    interrupted.set(false);
    Explorer.Data success = source.load(CHAMPIONS, 2026);
    check(
        !success.partial && success.tree.byGame.size() == 1 && hits.get() == 4,
        "retry, join and deduplicate");
    check(
        source.load(CHAMPIONS, 2026) == success && hits.get() == 4,
        "repeat lookup uses parsed season");
    check(
        source.load(CHAMPIONS, 2025).games.isEmpty(),
        "old season excludes a new tie between same clubs");
    Set<String> requests = Collections.synchronizedSet(new HashSet<>());
    byte[] empty = "{\"events\":[]}".getBytes("UTF-8");
    byte[] shifted =
        "{\"events\":[],\"leagues\":[{\"calendarEndDate\":\"2025-07-22T00:00Z\"}]}"
            .getBytes("UTF-8");
    SeasonFeed dates =
        new SeasonFeed(
            sample.feed,
            (league, date, limit) -> {
              requests.add(date);
              if (limit < 173) throw new IOException("cut-off in May 2021");
              return date.equals("202504") ? shifted : empty;
            });
    dates.load(NBA, 2020);
    dates.load(NBA, 2021);
    dates.load(NBA, 2025);
    check(
        requests.containsAll(
            Arrays.asList("202008", "202009", "202010", "202105", "202106", "202107", "202507")),
        "playoff extensions and exceptions");
    dates.load(CLUB_WORLD, 2022);
    dates.load(EURO, 2020);
    check(
        requests.contains("2023") && requests.contains("2021"), "delayed continental competitions");
    requests.clear();
    dates.load(WORLD_QUAL, 2018);
    check(
        requests.equals(new HashSet<>(Arrays.asList("2016", "2017"))),
        "earlier European qualifying cycle");
    requests.clear();
    dates.load(NATIONS, 2023);
    check(
        requests.containsAll(Arrays.asList("2022", "2023", "2024")),
        "late Nations League play-offs");
    SeasonFeed failed =
        new SeasonFeed(
            sample.feed,
            (league, date, limit) -> {
              throw new IOException("offline");
            });
    try {
      failed.load(NBA, 2025);
      throw new AssertionError("empty and failed seasons must differ");
    } catch (IOException ex) {
      check(true, "all requests failed");
    }
  }

  private void stale() throws Exception {
    BlockingQueue<Runnable> callbacks = new LinkedBlockingQueue<>();
    StudioEngine engine = new StudioEngine(sample.feed, d, callbacks::add, () -> {});
    try {
      BracketView.open(ui, NBA, 2025, BracketView.TREE, "");
      Explorer.Data first = new Explorer.Data(), second = new Explorer.Data();
      ui.screen.query = f -> first;
      engine.check(now);
      Runnable stale = callbacks.poll(5, TimeUnit.SECONDS);
      tap(PREV);
      ui.screen.query = f -> second;
      engine.check(now);
      callbacks.poll(5, TimeUnit.SECONDS).run();
      stale.run();
      check(
          ui.screen.year == 2024 && ui.screen.data == second,
          "late season must not replace a new selection");
      tap(BACK);
    } finally {
      engine.stop();
    }
  }

  int run() throws Exception {
    count += new NbaPlayoffScenarios().run();
    fetch();
    graph();
    remote();
    longDraw();
    denseDraw();
    stale();
    return count;
  }
}
