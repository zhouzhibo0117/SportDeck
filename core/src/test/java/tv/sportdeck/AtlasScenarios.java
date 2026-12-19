package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** Exercise the same paths as a TV with no cached images or network access. */
final class AtlasScenarios {
  private int checks;

  private void check(boolean ok, String why) {
    checks++;
    if (!ok) throw new AssertionError(why);
  }

  int run(DesktopSurface canvas) throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    check(
        League.ALL.size() == League.values().length
            && EnumSet.copyOf(League.ALL).equals(EnumSet.allOf(League.class)),
        "Every competition has one position");
    check(
        League.NBA.position() == 0
            && League.PREMIER.position() == 1
            && League.LIGUE_1.position() == 5,
        "Basketball then five football leagues");
    for (Deck.Page page : new Deck.Page[] {Deck.Page.HISTORY, Deck.Page.RANKINGS}) {
      Browse browser = new Browse();
      for (League l : League.ALL) {
        check(browser.league == l, "League cursor " + l);
        browser.move(page == Deck.Page.HISTORY, 0, 1, 0, false, data.now);
      }
      check(browser.league == League.EURO_QUAL, "End of catalog");
    }
    for (String row : Files.readAllLines(Paths.get("app/src/main/assets/names.tsv"))) {
      if (!row.startsWith("venue.")) continue;
      String[] parts = row.split("\\t");
      check(parts.length == 3 || parts.length == 8, "Venue metadata " + parts[0]);
      if (!parts[2].equals("-")) check(Web.allowed(parts[2], true), "Photo host " + parts[0]);
      if (parts.length == 8)
        check(Geography.City.lookup(data.names, parts[0]) != null, "Map coordinate " + parts[0]);
    }
    check(
        Geography.City.lookup(data.names, "venue.nba.1935") == null,
        "No cross-sport venue matches");
    for (boolean schedule : new boolean[] {true, false}) {
      for (int y = 0; y <= 1080; y++) {
        float marker = AtlasPainter.markerLine(y, schedule);
        float top = schedule ? 269 : 276;
        for (int i = 0; i < 6; i++) {
          if (marker + 5 >= top && marker - 5 <= top + (schedule ? 103 : 102))
            throw new AssertionError("Marker hidden by game " + i);
          top += schedule ? 116 : 115;
        }
      }
      check(AtlasPainter.markerLine(620, schedule) > 580, "Map stays on the nearest gap");
    }
    Match football = d.hero();
    check(
        football.context.city.region == Geography.GER && football.context.city.en.equals("Munich"),
        "Fixture city");
    check(
        data.boards.games(League.PREMIER).get(0).background.contains("brentfordnew"),
        "Photo from the venue ID");
    JSONObject doc = new JSONObject(new String(TestData.bytes("ger.1"), "UTF-8"));
    doc.getJSONArray("events")
        .getJSONObject(0)
        .getJSONArray("competitions")
        .getJSONObject(0)
        .remove("venue");
    Match missing = data.feed.parse(League.BUNDESLIGA, doc.toString().getBytes("UTF-8")).get(0);
    check(
        missing.context.city == null && missing.background.isEmpty(),
        "No fabricated photo or location");
    for (Match m : Arrays.asList(missing, data.boards.games(League.NBA).get(0))) {
      canvas.requested.clear();
      int before = canvas.vectors;
      ArenaArt.draw(canvas, m);
      check(canvas.vectors > before && canvas.requested.isEmpty(), "Offline arena");
    }
    d.input(UP, data.now);
    d.input(RIGHT, data.now);
    d.input(OK, data.now);
    check(new AtlasPainter(canvas, d, data.now).label().equals("全球"), "All games show world");
    d.input(RIGHT, data.now);
    check(
        new AtlasPainter(canvas, d, data.now).label().equals("慕尼黑"),
        "Schedule follows selected game");
    d.input(LEFT, data.now);
    d.english = true;
    for (League l : League.ALL) {
      d.input(DOWN, data.now);
      AtlasPainter map = new AtlasPainter(canvas, d, data.now);
      check(map.label().equals(Geography.of(l).en), "Filter region " + l);
      canvas.requested.clear();
      map.draw();
      check(canvas.requested.isEmpty(), "No map network requests");
    }
    d.page = Deck.Page.HISTORY;
    d.browse.enter(League.CHAMPIONS, data.now, true);
    d.browse.publish(Collections.singletonList(football), data.now);
    d.browse.focus = Browse.Focus.RESULTS;
    check(
        new AtlasPainter(canvas, d, data.now).label().equals("Munich"),
        "Results use venue, not competition");
    d.page = Deck.Page.RANKINGS;
    check(
        new AtlasPainter(canvas, d, data.now).label().equals("Europe"),
        "Rankings never inherit a venue");
    d.browse.enter(League.NBA, data.now, false);
    check(
        new AtlasPainter(canvas, d, data.now).label().equals("North America"),
        "NBA includes Canada");
    return checks;
  }
}
