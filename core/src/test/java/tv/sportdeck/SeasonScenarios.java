package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;
import org.json.*;

/** Formation and name changes between provider snapshots. */
final class SeasonScenarios {
  private int assertions;

  private void check(boolean valid, String what) {
    assertions++;
    if (!valid) throw new AssertionError(what);
  }

  int run(DesktopSurface canvas) throws Exception {
    TestData t = new TestData();
    long now = t.now;
    Match m = t.deck.hero();
    Match prior = t.feed.parse(League.BUNDESLIGA, TestData.bytes("result-401884701")).get(0);
    Match.Detail added =
        new SummaryParser(t.names).parse(prior, TestData.bytes("formation-401884701"));
    int[][] home = Formation.positions(added.sides[0]);
    check(
        home != null
            && home.length == 5
            && home[1].length == 3
            && home[2].length == 1
            && home[3].length == 4
            && home[4].length == 2,
        "3-1-4-2 from provider roles");
    check(
        added.sides[0].starters.get(home[2][0]).en.equals("Santiago Castaneda"),
        "single screening player from the original roster");
    List<String> times = new ArrayList<>();
    for (Match.Moment e : added.events) times.add(e.time);
    check(
        times.equals(
            Arrays.asList(
                "90+2′", "90+1′", "81′", "51′", "49′", "45+5′", "45+2′", "45+2′", "45+1′", "43′")),
        "added minutes sorted within their halves, latest first: " + times);
    Match.Detail late = new SummaryParser(t.names).parse(m, TestData.bytes("formation-401884700"));
    Match.Side visitors = late.sides[1];
    int[][] shape = Formation.positions(visitors);
    check(
        shape != null && shape.length == 5 && shape[2].length == 5, "Five midfielders in a 3-5-1-1");
    check(
        visitors.starters.get(shape[3][0]).en.equals("Justin Njinmah"),
        "supporting forward from live roles");
    check(
        visitors.starters.get(shape[4][0]).en.equals("Niclas Füllkrug"),
        "centre forward from live roles");
    for (Match.Side side : late.sides) {
      check(Formation.positions(side) != null, "both teams have complete tactics");
      for (Match.Player p : side.players)
        check(!p.en.trim().isEmpty() && !p.shortEn.isEmpty(), "preserve English name for " + p.en);
    }
    t.boards.put(late);
    t.deck.input(OK, now);
    t.deck.input(RIGHT, now);
    for (boolean en : new boolean[] {true, false}) {
      t.deck.english = en;
      new DeckPainter(canvas, t.deck, now).draw();
      check(t.deck.tab == 1, "revised pitch renders in both languages");
    }
    Collections.reverse(visitors.starters);
    int[][] shuffled = Formation.positions(visitors);
    check(
        shuffled != null && visitors.starters.get(shuffled[4][0]).en.equals("Niclas Füllkrug"),
        "provider ordering does not move the striker");
    visitors.starters.set(0, visitors.starters.get(1));
    check(Formation.positions(visitors) == null, "ambiguous roles use the roster fallback");
    visitors.starters.remove(0);
    check(Formation.positions(visitors) == null, "no invented eleventh player");

    JSONObject slate = new JSONObject(new String(TestData.bytes("nba"), "UTF-8"));
    JSONObject game = EspnFeed.first(EspnFeed.first(slate, "events"), "competitions");
    for (JSONObject item : EspnFeed.list(game, "competitors")) {
      JSONObject team = item.getJSONObject("team");
      team.put("shortDisplayName", "25".equals(team.optString("id")) ? "Thunder" : "Hornets");
    }
    Match next = t.feed.parse(League.NBA, slate.toString().getBytes("UTF-8")).get(0);
    check(
        next.away.en.equals("Oklahoma City Thunder") && next.away.shortEn.equals("Thunder"),
        "short labels retain the full name");
    check(next.home.shortEn.equals("Hornets"), "source short label available");
    check(
        t.boards.match("nba:401910132").home.shortEn.equals("Denver Nuggets"),
        "missing short label keeps provider spelling");
    return assertions + new FootballHistoryScenarios().run(canvas);
  }
}
