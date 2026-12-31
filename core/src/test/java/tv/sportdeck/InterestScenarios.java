package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.MatchExtrasScenarios.*;

import java.util.*;
import org.json.*;

/** Following, short subscriptions, curated selections, story progress and the demo replay. */
final class InterestScenarios {
  int checks;

  private void check(boolean ok, String reason) {
    if (!ok) throw new AssertionError("Interests " + reason);
    checks++;
  }

  private void press(Deck d, Deck.Key... keys) {
    for (Deck.Key key : keys) check(d.input(key, System.currentTimeMillis()), "lost " + key);
  }

  private void draw(Deck d, DesktopSurface canvas, boolean focus) {
    for (boolean en : new boolean[] {true, false}) {
      d.english = en;
      d.appearance = en ? 2 : 1;
      d.reduceMotion = !en;
      d.studio.rebuild();
      new DeckPainter(canvas, d, System.currentTimeMillis()).draw();
      check(canvas.balanced(), "balanced drawing");
      if (focus) check(canvas.focusCount == 1, "focus");
      canvas.textBounds.check(145, 955);
    }
  }

  private void followingActions(TestData data, DesktopSurface surface, boolean english) {
    Deck board = new Deck(data.boards);
    board.catalog = data.names;
    board.english = english;
    board.appearance = english ? 1 : 2;
    board.reduceMotion = english;
    long at = data.now;
    board.reconcile(at);
    for (Deck.Key key : new Deck.Key[] {UP, RIGHT, RIGHT, RIGHT}) board.input(key, at += 180);
    Subject absent =
        new Subject(League.NBA, Subject.team("999999", "Test", "Test", "TST", ""), null);
    for (Studio.View target : new Studio.View[] {Studio.View.FIND, Studio.View.FOLLOW}) {
      if (target == Studio.View.FOLLOW) board.library.toggle(absent);
      check(
          board.tabs.focused()
              && board.nav == 4
              && board.page == Deck.Page.FOLLOWING
              && board.list().isEmpty(),
          "Empty Following tab");
      board.input(OK, at += 200);
      check(
          board.studio.screen != null && board.studio.screen.view == target,
          "One OK activates " + target + " from the Following tab");
      new DeckPainter(surface, board, at + 200).draw();
      check(!board.tabs.focused() && surface.focusCount == 1, "Only the opened tool has focus");
      board.input(BACK, at += 350);
      check(
          board.studio.screen == null && board.tabs.focused() && board.nav == 4,
          "Back restores Following");
      board.input(DOWN, at += 200);
      check(
          board.nav == Deck.MANAGE_FOLLOWS && board.studio.screen == null,
          "Down still selects the management shortcut");
      board.input(BACK, at += 200);
      SpokenControls.Item button =
          new SpokenControls(board, at)
              .items.stream()
                  .filter(item -> item.identity.equals("following/empty"))
                  .findFirst()
                  .orElseThrow(AssertionError::new);
      check(
          !button.selected && button.x + button.w / 2 == 960 && button.y + button.h / 2 == 703,
          "Empty action is distinct from the active tab");
      button.focus.run();
      check(button.text.equals(FocusLabels.focusLabel(board)), "Action has its own spoken label");
      board.input(button.activate, at += 200);
      check(
          board.studio.screen != null && board.studio.screen.view == target, "Same button action");
      board.input(BACK, at += 200);
      check(!board.navigation && board.studio.screen == null, "Back restores the in-page button");
      board.input(BACK, at += 200);
    }
    String game = board.homeGames().get(0).key;
    board.favorites.add(game);
    board.reconcile(at);
    board.input(OK, at += 200);
    check(
        !board.navigation && board.studio.screen == null && board.current().key.equals(game),
        "One OK enters the saved game list when populated");
  }

  private void recap(DesktopSurface canvas) throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    d.english = true;
    Match nba = t.boards.match("nba:401910132");
    Match.Detail v = t.boards.details(nba);
    Match.Player player = v.sides[1].players.get(0);
    Subject athlete = new Subject(League.NBA, nba.away, player);
    Subject team = new Subject(League.NBA, nba.away, null);
    d.library.toggle(athlete);
    d.library.toggle(team);
    d.library.toggle(new Subject(League.NBA, null, null));
    d.favorites.add(nba.key);
    MatchExtras.depart(d, t.now - 86400000L);
    FollowRecap.show(d, t.now);
    Set<String> keys = new HashSet<>();
    int results = 0, next = 0;
    for (Studio.Row row : d.studio.rows) {
      if (row.game == null) continue;
      check(keys.add(row.game.key), "game shown once");
      if (row.game.state == Match.State.PRE) next++;
      if (row.game.state == Match.State.FINAL) results++;
      if (row.game == nba)
        check(row.note.contains("Played") && row.note.contains(player.en), "played");
    }
    check(results == 3 && next == 1, "three results and nearest fixture");
    draw(d, canvas, true);
    d.english = true;
    press(d, BACK);
    Match.Player dnp = new Match.Player("4431941", "RayJ Dennis", "", "", "", "", new String[0]);
    Subject unused = new Subject(League.NBA, nba.away, dnp);
    check(FollowRecap.status(nba, v, unused) == Appearances.Status.UNUSED, "DNP retained");
    check(FollowRecap.status(nba, null, athlete) == Appearances.Status.UNKNOWN, "missing roster");
    Subject otherSport = new Subject(League.PREMIER, nba.away, player);
    check(FollowRecap.status(nba, v, otherSport) == Appearances.Status.UNKNOWN, "cross-sport ID");
    JSONObject inactive =
        new JSONObject()
            .put("notInSquad", true)
            .put("athlete", new JSONObject().put("id", "40404"));
    Appearances a = new Appearances();
    a.record(inactive, false, false, null);
    check(
        a.status("40404") == Appearances.Status.UNLISTED
            && a.status("50505") == Appearances.Status.UNKNOWN,
        "explicit exclusion and incomplete squad");
    MatchExtras.depart(d, t.now - 1800000);
    MatchExtras.resume(d);
    FollowRecap.show(d, t.now);
    for (Studio.Row row : d.studio.rows)
      check(row.game == null || row.game.state == Match.State.PRE, "prior finals omitted");
    press(d, BACK);
    Match football = t.boards.match("ger.1:401884700");
    d.favorites.add(football.key);
    MatchExtras.depart(d, t.now);
    String raw = d.library.save();
    JSONArray preferences = new JSONArray(raw);
    check(preferences.optJSONArray(9) != null, "explicit slot nine");
    Deck restored = new Deck(t.boards);
    restored.library.restore(raw, t.names);
    check(
        restored.library.extras.left == t.now
            && restored.library.extras.pending.contains(football.key),
        "in-progress checkpoint");
    JSONArray legacy = new JSONArray();
    for (int i = 0; i < 8; i++) legacy.put(preferences.get(i));
    Library older = new Library();
    older.restore(legacy.toString(), t.names);
    check(
        older.extras.left == 0 && older.has(athlete) && older.has(team), "legacy library restored");
    Library malformed = new Library();
    JSONArray extra = new JSONArray().put(-123).put(new JSONArray().put("invalid-location"));
    malformed.restore(preferences.put(9, extra).toString(), t.names);
    check(
        malformed.extras.left == 0 && malformed.extras.pending.isEmpty(), "discard invalid extras");
  }

  private void subscriptions(DesktopSurface canvas) throws Exception {
    Deck d = new Deck(new Boards());
    d.english = true;
    GameInfo round = new GameInfo(2022, "semifinals", 0, -1, -1, "", "");
    Match m =
        game(League.WORLD, "111", Match.State.PRE, 10, team("202", -1), team("478", -1), round);
    d.boards.replace(m.league, Collections.singletonList(m), 100);
    MatchExtras.menu(d, m);
    press(d, OK, OK);
    check(d.library.match(m) && d.library.extras.follows.size() == 1, "round only");
    Match other =
        game(League.WORLD, "119", Match.State.PRE, 12, team("481", -1), team("205", -1), round);
    check(d.library.match(other), "other game in the same round");
    check(
        d.library.match(new Match(other, false)),
        "spoiler-safe card preserves its temporary round subscription");
    Match finalGame =
        game(
            League.WORLD,
            "112",
            Match.State.PRE,
            15,
            team("478", -1),
            team("481", -1),
            new GameInfo(2022, "final", 0, -1, -1, "", ""));
    check(!d.library.match(finalGame), "round does not include final");
    press(d, DOWN, OK);
    check(d.library.extras.follows.size() == 2, "team subscription");
    press(d, DOWN, DOWN, OK);
    check(d.library.match(finalGame) && d.library.extras.follows.size() == 3, "cup through final");
    press(d, BACK, BACK);
    Subject permanent = new Subject(League.WORLD, m.home, null);
    d.library.toggle(permanent);
    d.favorites.add(m.key);
    String saved = d.library.save();
    Library copy = new Library();
    copy.restore(saved);
    check(copy.extras.follows.size() == 3 && copy.match(finalGame), "subscriptions restored");
    Match eliminated =
        game(
            League.WORLD,
            "111",
            Match.State.FINAL,
            10,
            team("202", 0),
            team("478", 2),
            new GameInfo(2022, "semifinals", 0, -1, -1, "478", ""));
    d.boards.replace(m.league, Arrays.asList(finalGame, eliminated), 101);
    d.reconcile(101);
    int expired = 0;
    for (ShortFollow f : d.library.extras.follows.values()) if (f.expired) expired++;
    check(expired == 1 && d.library.match(finalGame), "only eliminated team expires");
    Match finalResult =
        game(
            League.WORLD,
            "112",
            Match.State.FINAL,
            15,
            team("478", 1),
            team("481", 0),
            new GameInfo(2022, "final", 0, -1, -1, "478", ""));
    Match next =
        game(
            League.WORLD,
            "113",
            Match.State.PRE,
            20,
            team("202", -1),
            team("478", -1),
            new GameInfo(2026, "quarterfinals", 0, -1, -1, "", ""));
    d.boards.replace(m.league, Arrays.asList(next, finalResult, eliminated), 102);
    d.reconcile(102);
    for (ShortFollow f : d.library.extras.follows.values())
      check(f.expired, "delimited by edition");
    check(
        d.library.has(permanent) && d.favorite(m) && !d.library.match(finalGame),
        "long-term interests preserved");
    ShortFollow.manage(d);
    canvas.requested.clear();
    draw(d, canvas, true);
    check(d.studio.selected().icon == Icon.BRACKET, "expired round retains a bracket marker");
    check(
        canvas.requested.contains(PrizeArt.image(League.WORLD, AwardType.TITLE, 2022)),
        "tournament uses its own edition's trophy");
    press(d, OK, OK, OK);
    check(d.library.extras.matches(next), "renew for the next confirmed round");
    check(!d.library.extras.matches(finalResult), "no revival of the previous edition");
    press(d, BACK);
  }

  private void picks(DesktopSurface canvas) throws Exception {
    Deck d = new Deck(new Boards());
    d.catalog = TestData.catalog();
    d.go(Deck.SECTIONS.indexOf(Deck.Page.DISCOVER), System.currentTimeMillis());
    press(d, UP, RIGHT, RIGHT, RIGHT, RIGHT, RIGHT, RIGHT, OK);
    check(d.studio.screen.extra instanceof ClassicPicks, "open draw preferences by remote");
    ClassicPicks p = (ClassicPicks) d.studio.screen.extra;
    draw(d, canvas, true);
    press(d, DOWN, DOWN, OK, DOWN, OK);
    check(d.library.extras.decade == 2010, "decade filter");
    press(d, DOWN, OK, DOWN, OK);
    check(d.library.extras.kind == 1, "match type");
    press(d, DOWN, OK);
    check(d.library.extras.rare, "frequency filter");
    int count = p.available().size();
    check(count > 0, "non-empty filtered pool");
    Set<String> seen = new HashSet<>();
    for (int i = 0; i < count; i++) {
      check(p.pick(System.currentTimeMillis()), "pick");
      Match picked = d.discover.feature.game;
      check(
          seen.add(picked.key)
              && Qualification.titleRound(picked.context.stage)
              && Dates.eventDate(picked.start, 0).startsWith("201"),
          "no repeat under filters");
    }
    check(!p.pick(System.currentTimeMillis()), "honest end of selection");
    d.studio.rebuild();
    check(d.studio.rows.get(0).name.contains("已抽完"), "visible end state");
    press(d, DOWN, OK, DOWN, OK);
    String watched = d.discover.feature.game.key;
    check(
        d.library.extras.watched.contains(watched) && d.library.extras.less.size() == 1,
        "mark and reduce");
    Library copy = new Library();
    copy.restore(d.library.save());
    check(
        copy.extras.watched.contains(watched)
            && copy.extras.drawn.size() == count
            && copy.extras.less.size() == 1
            && copy.extras.rare,
        "preferences restored");
    press(d, DOWN, DOWN, OK, OK);
    check(!d.library.extras.watched.contains(watched), "undo watched");
    press(d, OK, DOWN, OK);
    check(!p.active() && p.available().size() == 30, "reset preferences");
    press(d, BACK);
    check(d.studio.screen == null, "exit to discovery");
  }

  private void stories(DesktopSurface canvas) throws Exception {
    Deck d = new Deck(new Boards());
    d.catalog = TestData.catalog();
    d.go(Deck.SECTIONS.indexOf(Deck.Page.DISCOVER), System.currentTimeMillis());
    Classics index = new Classics(d.catalog);
    List<ClassicStories> all = ClassicStories.collect(d, index);
    check(!all.isEmpty(), "story coverage");
    for (ClassicStories story : all) {
      check(story.chapters.size() >= 3 && story.chapters.size() <= 5, "chapter budget");
      long previous = 0;
      for (Classics.Entry chapter : story.chapters) {
        check(chapter.game.start > previous, "chronological chapters");
        previous = chapter.game.start;
        boolean same = false;
        for (Subject card : chapter.cards) if (card.key.equals(story.subject.key)) same = true;
        check(same, "verifiable relation");
      }
    }
    ClassicStories.show(d, index);
    press(d, OK, DOWN);
    draw(d, canvas, true);
    for (Studio.Row row : d.studio.rows)
      check(
          row.game == null && row.value.isEmpty() && !row.note.contains("夺冠"),
          "score-free introduction");
    String note = d.studio.selected().note;
    press(d, OK);
    check(d.archived() && d.boards.games().isEmpty(), "story isolated from board");
    press(d, BACK);
    check(
        d.studio.screen.cursor == 1 && d.studio.selected().note.equals(note), "return to chapter");
    Deck other = new Deck(new Boards());
    other.catalog = d.catalog;
    other.library.restore(d.library.save());
    other.go(Deck.SECTIONS.indexOf(Deck.Page.DISCOVER), System.currentTimeMillis());
    ClassicStories.show(other, new Classics(d.catalog));
    press(other, OK);
    check(other.studio.screen.cursor == 1, "resume saved chapter");
  }

  private void demo(DesktopSurface canvas) throws Exception {
    Deck d = new Deck(new Boards());
    d.studio.open(Studio.View.REPLAY);
    ParallelDay original = d.studio.replay;
    draw(d, canvas, true);
    press(d, OK);
    ParallelDay day = d.studio.replay;
    check(
        d.studio.replaying() && day != original && day.playing && day.demo && day.games.size() == 2,
        "one-key data demo");
    check(
        day.games.get(0).data.complete && day.games.get(1).data.complete, "verified demo scoring");
    int[] before = day.score(day.games.get(0));
    d.tick(day.changedAt + 701);
    check(!Arrays.equals(day.score(day.games.get(0)), before), "automatic score change");
    draw(d, canvas, false);
    press(d, DOWN);
    check(day.showPoints && day.standings().size() == 4, "partial standings");
    draw(d, canvas, false);
    press(d, BACK);
    check(
        d.studio.replay == original && original.games.isEmpty() && d.boards.games().isEmpty(),
        "demo cannot replace user slots");
    TestData t = new TestData();
    Match m = t.boards.match("nba:401910132");
    check(original.toggle(m, t.boards.details(m)), "user selection");
    press(d, OK, BACK);
    check(
        d.studio.replay == original && original.games.get(0).game == m,
        "demo preserves selected game");
  }

  int run(DesktopSurface canvas) throws Exception {
    TestData data = new TestData();
    for (boolean english : new boolean[] {false, true}) followingActions(data, canvas, english);
    recap(canvas);
    subscriptions(canvas);
    picks(canvas);
    stories(canvas);
    demo(canvas);
    return checks + new NavigationVisualScenarios().run(canvas);
  }
}
