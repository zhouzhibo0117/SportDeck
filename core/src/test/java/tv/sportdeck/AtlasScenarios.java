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
    VenuePhoto chase = VenuePhoto.find(VenuePhoto.source(League.NBA, "6270"));
    check(chase != null && chase.span == chase.width && chase.span >= 1920
        && chase.top >= 1210 && chase.displayHeight == VenuePhoto.HEIGHT,
        "Chase Center keeps the entire court below the overhead scoreboard");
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
    Browse browser = new Browse();
    for (League l : League.ALL) {
      check(browser.league == l, "League cursor " + l);
      browser.move(0, 1, 0, false);
    }
    check(browser.league == League.EURO_QUAL, "End of catalog");
    int venues = 0, arenas = 0;
    Set<String> digests = new HashSet<>();
    for (VenuePhoto frame : VenuePhoto.all()) {
      boolean nba = frame.key.startsWith("nba.");
      String id = frame.key.substring(frame.key.indexOf('.') + 1);
      League league = nba ? League.NBA : League.PREMIER;
      check(frame.url.equals(VenuePhoto.source(league, id)) && Web.allowed(frame.url, true)
          && VenuePhoto.find(frame.url) == frame, "Photo lookup " + frame.key);
      check("image/jpeg".equals(Web.accept(frame.url, true)), "Request original " + frame.key);
      check(frame.digest.matches("[a-f0-9]{64}") && digests.add(frame.digest),
          "One reviewed original per venue " + frame.key);
      check(!frame.url.equals(VenuePhoto.source(nba ? League.PREMIER : League.NBA, id)),
          "Sport-scoped venue " + id);
      check(frame.span * 5 >= frame.width * 4 && frame.span >= (nba ? 1280 : 800),
          "Avoid enlarging a small detail of the venue " + frame.key);
      check(frame.rows + frame.top <= frame.height && frame.displayHeight >= 420
          && Math.abs(frame.displayHeight - frame.rows * 1920f / frame.span) <= 1.25f,
          "Preserve the photograph's proportions " + frame.key);
      venues++;
      if (nba) arenas++;
    }
    check(venues == 94 && arenas == 30, "Current venue coverage");
    check(Web.accept("https://a.espncdn.com/i/teamlogos/nba/500/tor.png", true).contains("webp")
        && Web.accept("https://site.api.espn.com", false).equals("application/json"),
        "Keep ordinary media and API content negotiation");
    check(!Web.allowed(VenuePhoto.source(League.NBA, "1838") + "?other", true)
        && !Web.allowed("https://a.espncdn.com/i/venues/nba/day/1838.jpg", true)
        && !Web.allowed("https://www.stadiumguide.com/wp-content/uploads/unseen.jpg", true)
        && VenuePhoto.source(League.NBA, "99999").isEmpty()
        && VenuePhoto.source(League.NBA, "1838.0").isEmpty(), "Only reviewed locations");
    for (String row : Files.readAllLines(Paths.get("app/src/main/assets/names.tsv"))) {
      if (!row.startsWith("venue.")) continue;
      String[] parts = row.split("\\t");
      check(parts.length == 3 || parts.length == 8, "Venue metadata " + parts[0]);
      check(parts[2].equals("-") && !VenuePhoto.source(
          parts[0].startsWith("venue.nba.") ? League.NBA : League.PREMIER,
          parts[0].substring(parts[0].lastIndexOf('.') + 1)).isEmpty(),
          "Reviewed venue " + parts[0]);
      if (parts.length == 8)
        check(Geography.City.lookup(data.names, parts[0]) != null, "Map coordinate " + parts[0]);
    }
    check(
        Geography.City.lookup(data.names, "venue.nba.1935") == null,
        "No cross-sport venue matches");
    long rename = Dates.parse("2021-12-25T08:00Z");
    check(
        Venue.at(League.NBA, "1841", rename - 1, "crypto.com Arena").equals("Staples Center")
            && Venue.at(League.NBA, "1841", rename, "Staples Center").equals("Crypto.com Arena")
            && Venue.at(League.NBA, "1", rename - 1, "Crypto.com Arena").equals("Crypto.com Arena")
            && Venue.at(League.PREMIER, "1841", rename - 1, "Crypto.com Arena")
                .equals("Crypto.com Arena"),
        "Los Angeles arena date and sport");
    Match football = d.hero();
    check(football.venue.equals("Allianz Arena"), "Use the feed's venue in both languages");
    check(
        Venue.name("体育场", "Stadium").equals("Stadium")
            && Venue.name("  Stadio  Olimpico  ", "").equals("Stadio Olimpico")
            && Venue.name("Estádio do Dragão", "").equals("Estádio do Dragão")
            && Venue.name("null", "").isEmpty(),
        "Latin stadium name or a clean omission");
    check(
        football.context.city.region == Geography.GER && football.context.city.en.equals("Munich"),
        "Fixture city");
    check(
        data.boards.games(League.PREMIER).get(0).background.endsWith("/brentford_community_stadium05.jpg"),
        "Photo from the venue ID");
    JSONObject doc = new JSONObject(new String(TestData.bytes("ger.1"), "UTF-8"));
    JSONObject neutral = new JSONObject(new String(TestData.bytes("nba"), "UTF-8"));
    neutral.getJSONArray("events").getJSONObject(0).getJSONArray("competitions")
        .getJSONObject(0).put("venue", new JSONObject().put("id","99999")
            .put("fullName","Scotiabank Arena"));
    check(data.feed.parse(League.NBA, neutral.toString().getBytes("UTF-8"))
        .get(0).background.isEmpty(), "No automatic photo for an unknown numeric venue");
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
    d.input(DOWN, data.now);
    d.input(OK, data.now);
    check(new AtlasPainter(canvas, d, data.now).regionLabel().equals("全球"), "All games show world");
    d.input(RIGHT, data.now);
    check(
        new AtlasPainter(canvas, d, data.now).city.zh.equals("慕尼黑"),
        "Schedule follows selected game");
    d.input(LEFT, data.now);
    d.english = true;
    for (League l : League.ALL) {
      d.input(DOWN, data.now);
      check(d.filter == l.position() + 1, "Games follows the same league order " + l);
      AtlasPainter map = new AtlasPainter(canvas, d, data.now);
      check(map.regionLabel().equals(Geography.of(l).en), "Filter region " + l);
      canvas.requested.clear();
      map.draw();
      check(canvas.requested.isEmpty(), "No map network requests");
    }
    d.input(DOWN, data.now);
    check(d.filter == League.ALL.size(), "End of Games catalog");
    d.timeline.jump(football.league, Dates.format(football.start, "yyyyMMdd"), data.now);
    d.timeline.publish(football.league, Collections.singletonList(football), data.now);
    d.timeline.bar = -1;
    d.focusGame(football);
    check(
        new AtlasPainter(canvas, d, data.now).city.en.equals("Munich"),
        "Date-filtered game uses its venue");
    d.page = Deck.Page.RANKINGS;
    d.browse.enter(League.CHAMPIONS);
    check(
        new AtlasPainter(canvas, d, data.now).regionLabel().equals("Europe"),
        "Rankings never inherit a venue");
    d.browse.enter(League.NBA);
    check(
        new AtlasPainter(canvas, d, data.now).regionLabel().equals("North America"),
        "NBA includes Canada");
    clubs(data, canvas, football);
    movement();
    return checks;
  }

  private void clubs(TestData data, DesktopSurface canvas, Match game) throws Exception {
    Deck d = data.deck;
    Set<String> ids = new HashSet<>();
    for (String row : Files.readAllLines(Paths.get("app/src/main/assets/names.tsv"))) {
      if (!row.startsWith("base.")) continue;
      String[] parts = row.split("\t");
      check(ids.add(parts[0]) && parts.length == 8, "Unique club base " + parts[0]);
    }
    check(ids.size() == 156, "NBA, MLS and five European league rosters");
    Geography.City munich = data.names.base(League.CHAMPIONS, game.home);
    check(
        munich != null && munich.en.equals("Munich"),
        "Club ID works across domestic and European games");
    check(
        data.names.base(League.WORLD, game.home) == null
            && data.names.base(League.NBA, game.home) == null,
        "No country or cross-sport guesses");
    d.browse.enter(League.PREMIER);
    d.browse.ranking =
        new RankingParser(data.names)
            .parse(League.PREMIER, Rankings.Metric.TABLE, TestData.bytes("standings-eng"));
    d.browse.focus = Browse.Focus.RESULTS;
    d.input(OK, data.now);
    AtlasPainter club = AtlasPainter.forScreen(canvas, d, data.now);
    check(
        club.city != null && club.city.en.equals("London") && club.camera.zoom > club.area.zoom,
        "Club focus zoom");
    check(
        club.regionLabel().isEmpty()
            && club.camera.x(club.city.longitude) == 960
            && club.camera.y(club.city.northing) == 540,
        "No extra label and city centered in the projection");
    for (int contrast : new int[] {0, 2}) {
      d.effects = contrast;
      canvas.labels.clear();
      new DeckPainter(canvas, d, data.now).draw();
      check(canvas.centerMarks == 0, "Map and table do not draw a fixed center mark");
      check(!canvas.labels.contains("London"), "No duplicate location in Rankings");
    }
    d.effects = 0;
    d.input(DOWN, data.now);
    AtlasPainter next = AtlasPainter.forScreen(canvas, d, data.now);
    check(
        next.city.en.equals("Manchester") && !next.camera.same(club.camera),
        "Rankings change city with row");
    d.input(BACK, data.now);
    check(
        AtlasPainter.forScreen(canvas, d, data.now).city == null, "Back returns to league extent");
    d.browse.enter(League.NBA);
    d.browse.ranking =
        new RankingParser(data.names)
            .parse(League.NBA, Rankings.Metric.PTS, TestData.bytes("leaders-nba"));
    d.browse.focus = Browse.Focus.RESULTS;
    d.input(OK, data.now);
    AtlasPainter player = AtlasPainter.forScreen(canvas, d, data.now);
    check(
        player.city.en.equals("Los Angeles"),
        "Player follows the team attached to the leaderboard row");
    d.input(RIGHT, data.now);
    check(
        AtlasPainter.forScreen(canvas, d, data.now).camera.same(player.camera),
        "Player and associated team share coordinates");
    d.input(LEFT, data.now);
    d.input(OK, data.now);
    check(
        d.directory.current.person()
            && AtlasPainter.forScreen(canvas, d, data.now).city == player.city,
        "Player profile keeps club location");
    d.input(BACK, data.now);
    d.input(BACK, data.now);
    d.page = Deck.Page.HOME;
    check(AtlasPainter.forScreen(canvas, d, data.now) == null, "Home remains a stadium");
    d.input(OK, data.now);
    d.input(UP, data.now);
    check(
        AtlasPainter.forScreen(canvas, d, data.now).city == munich,
        "Team button uses its own city");
    d.input(RIGHT, data.now);
    check(
        AtlasPainter.forScreen(canvas, d, data.now).city.en.equals("Bremen"),
        "Away button ignores the host venue");
    d.input(OK, data.now);
    check(
        AtlasPainter.forScreen(canvas, d, data.now).city.en.equals("Bremen"),
        "Team profile opens in its own city");
    d.directory.open(League.WORLD, game.home, null);
    AtlasPainter national = AtlasPainter.forScreen(canvas, d, data.now);
    check(
        national.city == null && national.area == Geography.WORLD,
        "National sides keep the tournament extent");
  }

  private void movement() {
    MapMotion camera = new MapMotion();
    MapMotion.Pose start = new MapMotion.Pose(0, 30, 10), end = new MapMotion.Pose(11, 54, 150);
    MapMotion.Pose far = new MapMotion.Pose(-106, 40, 150);
    check(
        Math.abs(far.x(-106) - 960) < .01f && Math.abs(far.y(40) - 540) < .01f,
        "Projection remains centered on the city");
    check(camera.move(start, 120, true) && !camera.moving(120), "First frame is stable");
    camera.move(end, 200, true);
    MapMotion.Pose middle = camera.sample(325);
    check(
        middle.longitude > 0 && middle.longitude < 11 && middle.zoom > 10 && middle.zoom < 150,
        "Pan and zoom together");
    check(!camera.move(end, 325, true), "Data refresh cannot restart a pan");
    camera.move(far, 325, true);
    check(middle.same(camera.sample(325)), "Retarget from the visible camera");
    check(
        camera.sample(480).longitude < 0 && camera.sample(480).zoom < middle.zoom,
        "Long trip pulls back");
    check(
        !camera.moving(645) && camera.sample(645).same(far), "Settle on destination within 320 ms");
    camera.move(start, 700, true);
    check(
        camera.move(start, 724, false) && camera.sample(724).same(start) && !camera.moving(724),
        "Reduced motion cancels an in-flight trip");
  }
}
