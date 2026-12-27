package tv.sportdeck;

import static tv.sportdeck.ViewerPlayback.*;

import java.util.*;

/** A feed can arrive early, late, or independently of the home scoreboard. */
final class CutoffScenarios {
  private final PlaybackScenarios fixture;
  private final long at;
  private int checks;

  CutoffScenarios(PlaybackScenarios fixture) {
    this.fixture = fixture;
    at = fixture.at;
  }

  int run() {
    cutoff();
    edgeSources();
    return checks;
  }

  private void check(boolean value, String message) {
    if (!value) throw new AssertionError(message);
    checks++;
  }

  private void edgeSources() {
    Match previous = fixture.game(League.NBA, "4211", Match.State.FINAL, at - 600000, 108, 98, "");
    Match main = fixture.match("4212", 91, 77);
    Deck d = fixture.board(main);
    d.library.playback.delay = 20;
    d.boards.recent(Collections.singletonList(previous), at + 1000);
    d.reconcile(at + 1000);
    check(d.boards.observedAt(previous) == at + 1000, "late scoreboard has its own receipt time");
    WatchSession viewer = new WatchSession(d, main, at);
    check(
        !viewer.others.isEmpty() && viewer.display(viewer.others.get(0), at + 20000) == null,
        "the live league timestamp cannot reveal yesterday early");
    check(
        viewer.display(viewer.others.get(0), at + 21000).match == previous,
        "real receipt closes the waiting state in the player");
    d.library.playback.tick(d, at + 21000);
    check(visible(d, previous) == previous, "real receipt closes yesterday on the board");
    Match parsed = fixture.game(League.NBA, "4211", Match.State.FINAL, previous.start, 109, 98, "");
    d.library.playback.sampleQuery(parsed, at + 22000);
    check(hidden(d, parsed), "alternate result needs its own timestamp");
    d.library.playback.tick(d, at + 42000);
    check(
        !hidden(d, parsed) && visible(d, parsed) == parsed && visible(d, previous) == previous,
        "separate parsing never replaces a live snapshot");
    menu(d, previous);
    d.menu.choose(0);
    check(
        d.library.playback.hideMeeting(
            new Analysis.Record(0, previous.start, "", "108–98", previous.key)),
        "next match preview conceals prior protected score");
    d.library.playback.delay = 0;
    check(
        !d.library.playback.hideMeeting(
            new Analysis.Record(0, previous.start, "", "4–1", "eng.1:4211")),
        "same event number in a different sport remains visible");
    Match pre = fixture.game(League.NBA, "4213", Match.State.PRE, at, -1, -1, "");
    Match advanced = fixture.game(pre.league, pre.id, Match.State.LIVE, pre.start, 8, 6, "1:59");
    Deck fresh = fixture.board(pre);
    fresh.go(1, at);
    fresh.library.playback.delay = 20;
    fresh.timeline.publish(League.NBA, Collections.singletonList(advanced), at + 1);
    fresh.reconcile(at + 1);
    MatchExtras.menu(fresh, visible(fresh, advanced));
    check(fresh.studio.screen.query == null, "wait for a safe analysis before requesting detail");
    fresh.library.playback.tick(fresh, at + 20001);
    fresh.reconcile(at + 20001);
    check(fresh.studio.screen.query != null, "waiting insight page unlocks in place");
    fresh.studio.close();
    fresh.library.playback.delay = 0;
    fresh.openMatch(advanced);
    fresh.reconcile(at + 22000);
    check(
        fresh.current() == advanced && fresh.boards.match(pre.key) == pre,
        "daily feed stays ahead across an unrelated live repaint");
    fresh.studio.open(Studio.View.MATCH);
    fresh.reconcile(at + 23000);
    check(fresh.studio.screen.game == advanced, "match center also keeps live data");
    Explorer.Data a = new Explorer.Data(), b = new Explorer.Data();
    a.partial = b.partial = true;
    a.games.add(pre);
    a.games.add(main);
    b.games.add(previous);
    b.games.add(advanced);
    Explorer.Data joined = BrowseEngine.mergePeriod(League.NBA, a, b);
    check(
        joined.partial
            && joined.games.size() == 3
            && joined.games.contains(advanced)
            && joined.games.contains(main),
        "two complementary partial responses retain both days and deduplicate");
    b.partial = false;
    check(
        BrowseEngine.mergePeriod(League.NBA, joined, b) == b,
        "a complete refresh replaces all days");
  }

  private void cutoff() {
    for (Match.State phase : new Match.State[] {Match.State.FINAL, Match.State.PAUSED}) {
      Match late = fixture.game(League.NBA, "4008", phase, at - 7200000L, 147, 145, "");
      Deck cold = fixture.board(late);
      cold.library.playback.delay = 20;
      cold.reconcile(at);
      check(
          hidden(cold, late) && !cold.current().scored(),
          "first observation of a recent " + phase + " waits");
      check(
          cold.library.playback.tick(cold, at + 20000) && cold.current().scored(),
          "closed by real first snapshot " + phase);
    }
    Match archived =
        fixture.game(League.NBA, "4007", Match.State.FINAL, at - 604800000L, 99, 102, "");
    Match timeline = fixture.game(League.NBA, "4009", Match.State.LIVE, at, 147, 145, "1:59");
    Deck d = fixture.board(archived);
    d.library.playback.delay = 20;
    d.reconcile(at);
    check(!hidden(d, archived), "older result outside delay");
    d.go(1, at);
    d.timeline.publish(timeline.league, Collections.singletonList(timeline), at);
    check(
        hidden(d, timeline) && d.boards.match(timeline.key) == null,
        "schedule starts without a score");
    d.library.playback.tick(d, at + 20000);
    check(
        !hidden(d, timeline) && d.boards.match(timeline.key) == null,
        "schedule has its own dated observation");
    Match scheduled = fixture.game(League.NBA, "4010", Match.State.PRE, at, -1, -1, "");
    // Use the same kickoff in both feeds. Backdating one view by 15 minutes can cross Monday.
    Match arrived =
        fixture.game(scheduled.league, scheduled.id, Match.State.LIVE, scheduled.start, 110, 118, "1:59");
    Deck behind = fixture.board(scheduled);
    behind.library.playback.delay = 20;
    behind.go(1, at);
    behind.timeline.publish(arrived.league, Collections.singletonList(arrived), at);
    check(!behind.list().get(0).scored(), "calendar ahead of board must still wait");
    behind.library.playback.tick(behind, at + 20000);
    check(
        behind.list().get(0) == arrived && behind.boards.match(arrived.key) == scheduled,
        "calendar projection and live board stay separate");
    MatchExtras.menu(d, timeline);
    d.studio.screen.data = new Explorer.Data();
    d.studio.screen.data.detail = new Match.Detail(timeline.key, at + 19000);
    d.studio.rebuild();
    check(
        d.studio.rows.stream().noneMatch(r -> r.icon == Icon.TARGET),
        "no future shot record via on-demand analysis");
    d.studio.close();
    menu(d, archived);
    d.menu.choose(0);
    d.studio.read(
        Studio.View.TITLE_PATH,
        new Championship(new Subject(League.NBA, archived.home, null), 2026));
    d.studio.screen.data = new Explorer.Data();
    d.studio.screen.data.games.add(archived);
    d.studio.rebuild();
    check(
        d.studio.rows.size() == 1 && d.studio.rows.get(0).icon == Icon.SHIELD,
        "protected championship cannot expose a final or title route");
  }
}
