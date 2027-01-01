package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.ViewerPlayback.*;

import java.util.*;
import tv.sportdeck.PlayerMotion.Score;

/**
 * Exercise remote actions against the same projection, feed selection and switch state as Android.
 */
final class PlaybackScenarios {
  private int checks;
  final long at = System.currentTimeMillis();
  private Catalog catalog;
  private DesktopSurface canvas;

  int run(DesktopSurface surface) throws Exception {
    canvas = surface;
    catalog = TestData.catalog();
    for (boolean english : new boolean[] {false, true})
      for (boolean dark : new boolean[] {false, true}) privacy(english, dark);
    evening();
    otherViews();
    delay();
    checks += new CutoffScenarios(this).run();
    preferences();
    alerts();
    feeds();
    companion();
    checks += new CompanionScenarios(this).run(canvas);
    checks += new StatsPanelScenarios(this).run(canvas);
    checks += new ViewingScenarios(this, canvas).run();
    checks += new ReviewPolishScenarios().run(this);
    return checks;
  }

  private void check(boolean value, String what) {
    if (!value) throw new AssertionError(what);
    checks++;
  }

  private Match.Team team(String id, int points) {
    String name = "Northbridge Athletic Club " + id;
    return new Match.Team(
        id,
        name,
        "北桥竞技俱乐部 " + id,
        "Northbridge " + id,
        "N" + id,
        "",
        "88-33",
        0xff174878,
        points,
        -1,
        Collections.singletonList("582"),
        Collections.singletonMap("fieldGoalPct", "93.71%"));
  }

  Match match(String id, int home, int away) {
    return game(League.NBA, id, Match.State.LIVE, at - 930000, home, away, "1:59");
  }

  Match game(
      League l, String id, Match.State state, long kickoff, int home, int away, String clock) {
    return new Match(
        l,
        id,
        kickoff,
        state,
        "STATUS_IN_PROGRESS",
        clock,
        l == League.NBA ? 4 : 2,
        team("11", home),
        team("12", away),
        "",
        "",
        "",
        "",
        new GameInfo(2026, "semifinal", 0, 3, 2, "11", ""));
  }

  Deck board(Match... rows) {
    Deck d = new Deck(new Boards());
    d.catalog = catalog;
    d.interacted = true;
    for (Match m : rows) {
      List<Match> league = new ArrayList<>(d.boards.games(m.league));
      league.add(m);
      d.boards.replace(m.league, league, at);
    }
    d.focusGame(rows[0]);
    d.reconcile(at);
    return d;
  }

  private void clean(Deck d, String where) {
    canvas.labels.clear();
    new DeckPainter(canvas, d, at).draw();
    StringBuilder words = new StringBuilder(FocusLabels.focusLabel(d));
    for (SpokenControls.Item item : new SpokenControls(d, at).items)
      words.append(' ').append(item.text);
    words.append(' ').append(canvas.labels).append(' ').append(d.toast);
    for (String leak :
        new String[] {
          "145",
          "147",
          "582",
          "93.71%",
          "Close finish",
          "比分胶着",
          "反超",
          "Lead change",
          "Series 3",
          "决胜时刻"
        }) check(!words.toString().contains(leak), where + " exposed " + leak + " in " + words);
    check(canvas.balanced(), where + " clips");
  }

  private void privacy(boolean en, boolean dark) {
    Match a = match("1001", 147, 145), b = match("1002", 86, 51);
    Deck d = board(a, b);
    d.english = en;
    d.appearance = dark ? 2 : 1;
    d.reduceMotion = !dark;
    d.boards.put(new Match.Detail(a.key, at));
    d.message("Lead change 147", at);
    ViewerPlayback.menu(d, a);
    d.input(OK, at);
    check(
        d.hero().original == a && !d.hero().scored() && !d.hero().context.series(),
        "hero protected");
    check(d.boards.match(a.key) == a && a.scored() && a.home.score == 147, "raw data retained");
    check(d.others().get(0) == b, "other games unchanged");
    clean(d, "spotlight");
    d.setLayout(1, at);
    clean(d, "wall");
    d.setLayout(2, at);
    check(!d.motion.holding(d, at), "no close-game stop");
    clean(d, "director");
    d.setLayout(0, at);
    d.search("Northbridge");
    int found = -1;
    for (int i = 0; i < d.studio.rows.size(); i++) {
      Studio.Row row = d.studio.rows.get(i);
      if (row.game != null && row.game.key.equals(a.key)) found = i;
    }
    check(found >= 0, "hidden game remains searchable");
    d.studio.screen.cursor = found;
    clean(d, "search and preview");
    d.input(OK, at);
    check(d.page == Deck.Page.DETAIL && d.current().key.equals(a.key), "open protected game");
    clean(d, "details");
    d.input(BACK, at);
    check(d.studio.screen != null && d.studio.screen.cursor == found, "restore search");
    clean(d, "restored search");
    d.input(OK, at);
    d.input(OK, at);
    check(d.menu.active(), "explicit reveal menu");
    Library loaded = new Library();
    loaded.restore(d.library.save());
    check(
        loaded.playback.protectedScore(a) && !loaded.playback.protectedScore(b),
        "restore protection");
    d.input(OK, at);
    check(d.current() == a && d.boards.details(a) != null, "explicit reveal recovers data");
    d.input(BACK, at);
    d.input(BACK, at);
    check(d.hero().key.equals(a.key), "back to original game");
  }

  private void evening() {
    long[] range = Studio.evening(at);
    Match a = game(League.NBA, "50", Match.State.FINAL, range[0], 80, 88, "");
    Match b = game(League.PREMIER, "50", Match.State.LIVE, range[1] - 1, 1, 2, "82'");
    Match c = game(League.NBA, "51", Match.State.PRE, range[1], -1, -1, "");
    Deck d = board(a, b, c);
    menu(d, null);
    d.input(OK, at);
    check(hidden(d, a) && hidden(d, b) && !hidden(d, c), "local evening half-open interval");
    menu(d, a);
    d.input(OK, at);
    check(!hidden(d, a) && hidden(d, b), "reveal exception is competition scoped");
    Library copy = new Library();
    copy.restore(d.library.save());
    check(
        !copy.playback.protectedScore(a) && copy.playback.protectedScore(b),
        "restore interval exception");
    menu(d, null);
    d.input(OK, at);
    check(!hidden(d, a) && !hidden(d, b), "leave tonight mode");
    menu(d, b);
    d.input(OK, at);
    d.timeline.jump(b.league, Dates.format(b.start, "yyyyMMdd"), at);
    d.timeline.publish(b.league, Collections.singletonList(b), at);
    check(!d.list().get(0).scored(), "date search also protected");
  }

  private void otherViews() {
    Match a = game(League.NBA, "7801", Match.State.FINAL, at - 3600000, 147, 145, "");
    Match b = game(League.NBA, "7802", Match.State.FINAL, at + 3600000, 91, 85, "");
    Deck d = board(a);
    menu(d, a);
    d.input(OK, at);
    BracketView.open(d.studio, League.NBA, 2026, BracketView.TREE, a.key);
    Studio.Screen screen = d.studio.screen;
    screen.data = new Explorer.Data();
    screen.data.games.add(a);
    screen.data.games.add(b);
    d.studio.rebuild();
    check(screen.bracket.mode != BracketView.TREE, "no advancement tree while a result is private");
    check(
        d.studio.rows.get(2).game.key.equals(a.key) && d.studio.rows.size() == 3,
        "hide the advancing team’s subsequent game");
    clean(d, "protected draw");
    d.studio.close();
    Analysis log = new Analysis();
    log.duration = 1000;
    log.plays.add(
        new Analysis.Play(new org.json.JSONObject(), 1, 100, 0, 147, 145, 2, "", "", "", false));
    d.studio.replay.games.add(new ParallelDay.Track(a, log));
    d.studio.replay.reset();
    d.studio.replay.elapsed = 200;
    d.studio.open(Studio.View.PLAY);
    clean(d, "hidden replay");
    d.studio.replay.duration = 900000;
    d.input(LEFT,at);
    check(d.studio.replay.elapsed==0,"hidden replay avoids the event at 100 ms");
    d.input(RIGHT,at);
    check(d.studio.replay.elapsed==60000,"hidden replay moves by time, never by goal");
    check(!d.studio.replay.canAdd(d,a), "never re-add an existing private track");
    d.studio.close();
    d.go(Deck.SECTIONS.indexOf(Deck.Page.DISCOVER), at);
    Match feature = d.discover.feature.game;
    String headline = d.discover.headline();
    menu(d, feature);
    d.input(OK, at);
    check(!headline.equals(d.discover.headline()), "classic result headline concealed");
    check(!d.discover.focus().contains(feature.displayScore()), "classic narration concealed");
    canvas.labels.clear();
    new DeckPainter(canvas, d, at).draw();
    check(!canvas.labels.contains(headline), "no visible classic spoiler");
    for (int i = Discover.FIRST; i <= Discover.LAST; i++) {
      d.discover.cursor = i;
      check(
          d.discover.cardStats(d.discover.feature.cards[i - Discover.FIRST]).isEmpty(),
          "no classic team or player numbers");
      check(d.discover.focus().endsWith(d.tr("已隐藏", "Hidden")), "classic profile narration");
    }
    ScoreMotion motion = new ScoreMotion();
    motion.bind(canvas, match("809", 145, 145), 347, 144, 570, 0, at);
    motion.bind(canvas, match("809", 147, 145), 347, 144, 570, 0, at + 10);
    check(motion.visible(), "animation in flight");
    motion.reset();
    canvas.labels.clear();
    motion.draw(canvas, at + 12, true);
    check(canvas.labels.isEmpty(), "no stale score overlay after changing privacy");
  }

  private void replace(Deck d, Match m, long when) {
    List<Match> rows = Collections.singletonList(m);
    d.moments.change(m.league, rows, when);
    d.boards.replace(m.league, rows, when);
    d.reconcile(when);
  }

  private void delay() {
    Match a = match("12345", 100, 103), b = match("12345", 104, 103);
    Deck d = board(a);
    ViewerPlayback p = d.library.playback;
    d.library.assign(0, a.key);
    menu(d, null);
    d.menu.choose(1);
    d.menu.choose(2);
    check(p.delay == 20 && hidden(d, a) && !d.current().scored(), "empty delay buffer");
    replace(d, a, at);
    Match.Detail first = new Match.Detail(a.key, at);
    d.boards.put(first);
    replace(d, b, at + 15000);
    d.boards.put(new Match.Detail(a.key, at + 15000));
    check(!d.hero().scored() && d.boards.details(d.hero()) == null, "no premature details");
    check(d.moments.entries.isEmpty() && d.toastUntil == 0, "defer alerts and log");
    check(!p.tick(d, at + 19999) && p.tick(d, at + 20000), "release at observed time plus offset");
    check(
        d.hero() == a && d.boards.match(a.key) == b && d.boards.details(d.hero()) == first,
        "old real snapshot displayed, new board retained");
    check(p.history.snapshot(b, at + 14999).at == at, "real timestamp");
    check(!p.tick(d, at + 34999) && d.moments.recent(b, at + 34999) == null, "no early cue");
    check(
        p.tick(d, at + 35000) && d.hero() == b && d.moments.recent(b, at + 35000) != null,
        "delay change and animation together");
    check(
        d.moments.entries.size() == 1 && d.toastUntil > at + 35000,
        "deferred log and tracked toast");
    Match end = game(League.NBA, a.id, Match.State.FINAL, a.start, 104, 110, "");
    replace(d, end, at + 40000);
    check(d.hero() == b, "late final held");
    check(p.tick(d, at + 60000) && d.hero() == end, "final after delay");
    d.boards.recent(Collections.singletonList(end));
    d.boards.replace(League.NBA, Collections.emptyList(), at + 70000);
    check(d.boards.observedAt(end) == 0, "do not timestamp old results from another refresh");
    ScoreHistory history = new ScoreHistory();
    history.remember(b, at + 5000);
    history.remember(a, at + 1000);
    check(history.snapshot(a, at + 2000) == null, "late sample discarded");
    Match reversed =
        new Match(
            a.league, a.id, a.start, a.state, a.phase, a.clock, a.period, a.away, a.home, "", "",
            "");
    check(history.snapshot(reversed, at + 8000) == null, "swapped teams never reuse score");
  }

  private void preferences() {
    Match a = match("17893", 101, 100);
    Deck d = board(a);
    d.studio.open(Studio.View.UPDATES);
    d.studio.screen.cursor = 1;
    d.input(OK, at);
    check(d.menu.active() && d.menu.items.size() == 7, "alert controls");
    d.menu.choose(4);
    d.menu.choose(6);
    d.input(BACK, at);
    menu(d, null);
    d.menu.choose(2);
    d.menu.choose(1);
    menu(d, null);
    d.menu.choose(1);
    d.menu.choose(6);
    d.menu.choose(7);
    d.input(BACK, at);
    String saved = d.library.save();
    Library copy = new Library();
    copy.restore(saved);
    check(
        copy.playback.mode == STABLE
            && copy.playback.delay == 1
            && copy.playback.quiet
            && (copy.playback.alerts & SCORE) == 0,
        "bounded user choices retained");
    check(
        !saved.contains("http") && !saved.contains("Northbridge"),
        "no media or match data persisted");
    copy = new Library();
    copy.restore("[[],[],[],0,true,true,[],[]]");
    check(
        copy.playback.mode == QUALITY && copy.playback.delay == 0 && !copy.playback.quiet,
        "existing libraries keep defaults");
  }

  private void alerts() {
    Match a = match("555", 87, 95);
    Deck d = board(a);
    ViewerPlayback p = d.library.playback;
    d.library.assign(0, a.key);
    p.alerts = CLOSE | FINAL;
    replace(d, a, at);
    replace(d, match(a.id, 88, 95), at + 7000);
    check(d.toastUntil == 0, "ordinary score disabled");
    replace(d, match(a.id, 91, 95), at + 14000);
    check(
        d.toastUntil > at + 14000 && d.moments.entries.get(0).type == CLOSE,
        "close finish stays enabled");
    p.quiet = true;
    replace(d, game(a.league, a.id, Match.State.FINAL, a.start, 91, 95, ""), at + 21000);
    check(
        d.toastUntil < at + 21000 && d.moments.entries.get(0).type == FINAL,
        "watching mutes pop-up only");
    Match before = game(League.PREMIER, "4789", Match.State.PRE, at, -1, -1, "");
    Deck soccer = board(before);
    soccer.library.assign(0, before.key);
    soccer.library.playback.alerts = START | GOAL;
    replace(soccer, before, at);
    for (int i = 0; i < 5; i++)
      replace(
          soccer,
          game(before.league, before.id, Match.State.LIVE, at, i % 2, 0, "50'"),
          at + (i + 1) * 8000);
    check(
        soccer.moments.entries.size() == 3,
        "start, goal and one correction, no repeated corrections");
    check(
        soccer.moments.entries.get(1).type == GOAL && soccer.moments.entries.get(2).type == START,
        "separate goal and kickoff types");
    menu(soccer, before);
    soccer.input(OK, at);
    check(
        soccer.moments.entries.isEmpty() && soccer.toastUntil == 0, "clear exposed log and toast");
    replace(soccer, game(before.league, before.id, Match.State.FINAL, at, 1, 0, ""), at + 49000);
    check(soccer.moments.entries.isEmpty(), "no final notice while protected");
  }

  private void feeds() {
    String game = "nba:17", a = "中文高清1080P①", b = "中文高清M②";
    VideoSelection selection = new VideoSelection(Arrays.asList(a, b));
    FeedExperience metrics = new FeedExperience();
    selection.measured(0, 1920, 1080);
    check(
        !metrics.name(game, a, true, at).contains("1080")
            && metrics.name(game, a, false, at).contains("未实测"),
        "probe dimensions are not decoded facts");
    check(selection.decodedSize(0).isEmpty(), "probe not shown on player overlay");
    selection.rendered(0, 1280, 720);
    check(selection.decodedSize(0).equals("1280 × 720"), "overlay uses decoded dimensions");
    metrics.first(game, a, 1000, 1920, 1080, at);
    metrics.first(game, b, 3300, 1280, 720, at + 100);
    check(metrics.name(game, a, true, at + 200).contains("1920 × 1080"), "decoded label");
    check(metrics.name("nba:18", a, false, at + 200).contains("未实测"), "no cross-game result");
    check(
        metrics.slow(at + 200) > 3300 && metrics.slow(at + 200) < 15000, "slow prompt from median");
    check(
        !metrics.stall(game, a, at + 1000)
            && !metrics.stall(game, a, at + 1001)
            && metrics.stall(game, a, at + 6000),
        "deduplicate decoder events");
    check(
        metrics.preferred(game, selection, STABLE, 0, at + 6500) == 1,
        "choose steady 720 over stalled HD");
    check(metrics.preferred(game, selection, FAST, 0, at + 6500) == 0, "fast policy weights start");
    metrics.fail(game, b, at + 7000);
    check(
        metrics.preferred(game, selection, STABLE, 0, at + 8000) == 0, "recent failure penalized");
    selection.manual();
    check(metrics.preferred(game, selection, STABLE, 1, at + 9000) == 1, "manual choice wins");
    check(metrics.name(game, a, true, at + 2000000).contains("Unmeasured"), "records expire");
    LiveTuning urls = new LiveTuning(2);
    check(WatchSession.verified(urls, selection, 0, -1, at) == -1, "no unchecked backup");
    urls.remember(1, "fixture", at);
    check(WatchSession.verified(urls, selection, 0, -1, at + 1) == 1, "confirmed backup");
    check(
        WatchSession.verified(urls, selection, 0, -1, at + LiveTuning.TTL) == -1,
        "expiry rechecked");
  }

  private void companion() {
    Match a = match("2390", 99, 100), b = match("2391", 96, 92);
    Deck d = board(a, b);
    WatchSession s = new WatchSession(d, a, at);
    Score destination = s.others.get(0);
    check(s.current.match == a && destination.match == b, "A with B on side");
    VideoSelection available = new VideoSelection(Arrays.asList("中文高清M⑤", "中文高清Q⑥"));
    s.remember("中文高清Q⑥");
    check(s.resume(available, at) == 1, "manual choice keyed by label");
    int late = s.confirm(destination);
    s.cancel();
    check(!s.commit(late, b.key) && s.current.match == a, "ignore late verification");
    int pick = s.confirm(destination);
    check(!s.commit(pick, a.key) && s.current.match == a, "identity mismatch retains A");
    check(s.commit(pick, b.key) && s.current.match == b && s.others.get(0).match == a, "A to B");
    check(s.resume(available, at) == -1, "manual choice isolated from B");
    check(
        s.commit(s.confirm(s.others.get(0)), a.key)
            && s.current.match == a
            && s.previous.equals(b.key),
        "B back to A");
    check(
        s.resume(new VideoSelection(Arrays.asList("中文高清Q⑥", "中文高清M⑤")), at) == 0,
        "restore prior hand-picked label after a source reorder");
    s.adjust(20, at + 1000);
    check(
        s.display(s.current, at + 19999) == null && s.display(s.current, at + 20000).match == a,
        "companion and overlay use same observed cutoff");
    int pending = s.confirm(s.others.get(0));
    s.close(true);
    check(
        pending >= 0 && !s.commit(pending, b.key) && s.confirm(s.others.get(0)) < 0,
        "a late verification cannot override text or restart the player");
    d.library.playback.returned(d);
    check(
        d.page == Deck.Page.DETAIL
            && d.current().key.equals(a.key)
            && d.library.playback.delay == 20,
        "fallback opens the correct text game and saves adjustment");
  }
}
