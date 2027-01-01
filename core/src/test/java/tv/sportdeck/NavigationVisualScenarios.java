package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Studio.View.*;

import java.util.*;
import org.json.JSONArray;

/** Search, follow, replay, and alert regressions shared with the Android TV drawing path. */
final class NavigationVisualScenarios {
  private int checks;
  private DesktopSurface canvas;

  private void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
    checks++;
  }

  private void paint(Deck d, long at) {
    canvas.labels.clear();
    new DeckPainter(canvas, d, at).draw();
    canvas.textBounds.check(133, 1046);
    check(canvas.balanced(), "balanced navigation panels");
  }

  int run(DesktopSurface surface) throws Exception {
    canvas = surface;
    for (boolean english : new boolean[] {false, true}) {
      TestData t = new TestData();
      Deck d = t.deck;
      d.english = english;
      d.appearance = english ? 2 : 1;
      d.reduceMotion = true;
      d.browse.large = true;
      Studio u = d.studio;
      u.results("NBA 2016");
      int[] totals = u.personal.searchCounts.clone();
      check(
          totals[4] == 3 && totals[3] >= 1 && totals[0] == u.rows.size() - 1,
          "calendar, bracket and table use one browse-link count");
      for (int i = 0; i < 5; i++) {
        paint(d, t.now);
        check(Arrays.equals(totals, u.personal.searchCounts), "stable totals while filtering");
        u.input(RIGHT, t.now);
      }
      u.results("fixture-missing-item");
      u.screen.data = new Explorer.Data();
      u.rebuild();
      paint(d, t.now);
      check(canvas.labels.contains("NBA 2016"), "empty search has a concrete example");
      u.input(DOWN, t.now);
      check(u.selected().icon == Icon.CALENDAR && u.selected().select != null, "date shortcut");
      u.input(DOWN, t.now);
      u.input(OK, t.now);
      check(u.screen.text.equals("NBA 2016"), "open example with one click");
      u.input(BACK, t.now);
      check(u.screen.text.equals("fixture-missing-item"), "retain original search after example");
      u.results("NBA");
      check(u.screen.waiting() && u.rows.get(0).icon == Icon.LOADING,
          "show an active lookup even with local matches");
      paint(d, t.now);
      u.screen.error = true;
      u.rebuild();
      paint(d, t.now);
      check(
          !u.screen.waiting() && u.rows.get(0).icon == Icon.SEARCH
              && u.rows.get(1).icon == Icon.SYNC && u.rows.get(1).select != null,
          "retry is next to search even when results span pages");
      u.close();
      Match game = t.boards.match("nba:401910132");
      d.desk.previous = game.key;
      d.desk.start = game.start;
      u.open(FIND);
      for (int j = 0; j < u.rows.size(); j++) {
        u.screen.cursor = j;
        paint(d, t.now);
      }
      u.close();
      u.open(TONIGHT);
      u.screen.window = GamePeriod.night(game.start);
      u.rebuild();
      u.screen.cursor = u.rows.size() - 1;
      paint(d, t.now);
      check(
          !canvas.labels.contains(d.tr("该时段暂无比赛", "No games in this window")),
          "a link to the full evening must not contradict loaded games");
      u.screen.window = GamePeriod.night(GamePeriod.date("20301231").start + 19 * 3600000L);
      u.rebuild();
      paint(d, t.now);
      check(
          canvas.labels.contains("31") && canvas.labels.contains("1"),
          "adjacent dates across New Year in an empty evening");
      u.close();
      u.open(REPLAY);
      u.screen.cursor = u.rows.size() - 1;
      paint(d, t.now);
      check(canvas.labels.contains(d.tr("待选比赛 1", "Game slot 1")), "empty game slots");
      u.screen.cursor = 0;
      u.input(OK, t.now);
      u.replay.playing = false;
      paint(d, t.now);
      check(canvas.labels.contains(d.tr("下一次得分", "Next score")), "next scoring track on pause");
      u.input(DOWN, t.now);
      paint(d, t.now);
      u.close();
      for (Match.Player player : t.boards.details(game).sides[1].players)
        d.library.toggle(new Subject(game.league, game.away, player));
      d.library.toggle(new Subject(game.league, game.away, null));
      u.open(FOLLOW);
      u.input(RIGHT, t.now);
      check(u.personal.tool == 1, "toolbar is directly navigable");
      u.input(DOWN, t.now);
      u.input(RIGHT, t.now);
      u.input(RIGHT, t.now);
      paint(d, t.now);
      check(
          u.screen.cursor == 1
              && u.selected().subject != null
              && u.selected().subject.player != null,
          "first record is focused after switching to Players");
      u.close();
      d.favorites.add(game.key);
      FollowRecap.show(d, t.now);
      for (int j = 0; j < u.rows.size(); j++) if (u.rows.get(j).game == game) u.screen.cursor = j;
      paint(d, t.now);
      check(
          u.selected().visual != null && u.selected().aside != null, "structured multi-player row");
      u.input(RIGHT, t.now);
      paint(d, t.now);
      check(
          canvas.labels.stream().anyMatch(a -> a.startsWith(d.tr("球员 2 /", "Players 2 /"))),
          "all followed players reachable past the first six");
      u.close();
      moments(t);
    }
    return checks;
  }

  private void moments(TestData t) throws Exception {
    Deck d = t.deck;
    d.go(Deck.SECTIONS.indexOf(Deck.Page.DISCOVER), t.now);
    Match before = LiveMotionScenarios.soccer(t, 0, "", false);
    Match after = LiveMotionScenarios.soccer(t, 1, d.english ? "goal1" : "", false);
    d.favorites.add(before.key);
    d.library.alerts = true;
    d.moments.change(before.league, Collections.singletonList(before), t.now);
    t.boards.replace(before.league, Collections.singletonList(before), t.now);
    d.moments.change(after.league, Collections.singletonList(after), t.now + 15);
    LiveMoments.Notice n = d.moments.banner();
    check(
        n != null && n.scoreRaised == 0 && n.icon() == Icon.BALL,
        "increased score highlighted even while goal details are unavailable");
    if (!d.english)
      check(
          new LiveMoments.Change(before, after, t.now + 15).goal() < 0,
          "an increased score alone never proves who scored");
    paint(d, t.now + 50);
    check(canvas.labels.contains(n.title(d.english)), "event appears in the safe footer");
    d.studio.open(UPDATES);
    paint(d, t.now + 2000);
    check(d.studio.rows.stream().anyMatch(r -> r.notice == n && r.visual != null), "event log row");
    d.studio.close();
    d.library.playback.restore(new JSONArray().put(new JSONArray().put(after.key)));
    paint(d, t.now + 60);
    check(
        canvas.labels.contains(d.tr("关注的比赛有新动态", "A followed game has an update")),
        "only a generic banner when score protection changes");
  }
}
