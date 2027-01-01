package tv.sportdeck;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import org.json.*;

final class LogoScenarios {
  private static final String TEAM = "https://a.espncdn.com/i/teamlogos/soccer/500/132.png";
  private static final String FLAG = "https://a.espncdn.com/i/teamlogos/countries/500/esp.png";
  private static final String LEAGUE = "https://a.espncdn.com/i/leaguelogos/soccer/500/1932.png";
  private int checks;

  private void check(boolean ok, String why) {
    checks++;
    if (!ok) throw new AssertionError(why);
  }

  private static final String DARK = LEAGUE.replace("/500/", "/500-dark/");

  private static BufferedImage circle(int color) {
    BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
    for (int y = 0; y < 64; y++)
      for (int x = 0; x < 64; x++)
        if ((x - 32) * (x - 32) + (y - 32) * (y - 32) < 30 * 30) image.setRGB(x, y, color);
    return image;
  }

  private void competitionLogos(TestData t) throws Exception {
    JSONObject normal =
        new JSONObject().put("href", LEAGUE).put("rel", new JSONArray().put("full").put("default"));
    JSONObject dark =
        new JSONObject().put("href", DARK).put("rel", new JSONArray().put("dark").put("full"));
    JSONObject plain = new JSONObject().put("href", TEAM);
    Match m = t.cupWithLogos(dark, plain, normal);
    check(
        m.competitionLogo(false).equals(LEAGUE) && m.competitionLogo(true).equals(DARK),
        "prefer labelled variants in either order");
    check(
        t.cupWithLogos(normal, dark).competitionLogo(true).equals(DARK),
        "a second logo can be the dark variant");
    check(
        t.cupWithLogos(normal).competitionLogo(true).equals(LEAGUE),
        "single competition image in both themes");
    check(
        t.cupWithLogos(new JSONObject(), new JSONObject().put("href", JSONObject.NULL), plain)
            .competitionLogo(true).equals(TEAM),
        "unlabelled image after missing entries");
    check(
        t.cupWithLogos(
                new JSONObject()
                    .put("href", "http://invalid.test/badge")
                    .put("rel", dark.get("rel")),
                normal)
            .competitionLogo(true).equals(LEAGUE),
        "skip unusable dark image");
    check(t.cupWithLogos().competitionLogo(true).isEmpty(), "missing competition image");
    String root = "https://a.espncdn.com/combiner/i?img=/i/";
    String nba = root + "teamlogos/leagues/500-dark/nba.png&w=500&h=500&transparent=true";
    String asian = root + "leaguelogos/soccer/500-dark/2243.png";
    check(
        LogoCache.accepts(nba) && LogoCache.accepts(asian), "NBA and Asian Cup CDN image formats");
    for (String bad :
        Arrays.asList(
            nba + "&other=1", asian + "#bad", asian + "?x=1",
            asian.replace("2243", "../3"), nba.replace("leagues", "nba")))
      check(!LogoCache.accepts(bad), "only exact competition image formats enter the logo cache");

    DesktopSurface s = new DesktopSurface();
    check(
        "league_nba_dark".equals(CompetitionMarks.resource(nba))
            && "league_nba_dark".equals(CompetitionMarks.resource(
                "https://a.espncdn.com/i/teamlogos/leagues/500-dark/nba.png"))
            && "league_2243".equals(CompetitionMarks.resource(asian))
            && CompetitionMarks.resource(TEAM) == null
            && CompetitionMarks.resource(nba + "&other=1") == null,
        "exact combiner aliases and shared night pixels");
    Match mismatched =
        t.cupWithLogos(new JSONObject().put("href", CompetitionMarks.fallback(League.BUNDESLIGA, false)));
    String edition = LEAGUE.replace("1932", "99001");
    Match dated = t.cupWithLogos(new JSONObject().put("href", edition));
    check(
        LEAGUE.equals(CompetitionMarks.select(League.CLUB_WORLD, mismatched, s, false))
            && edition.equals(CompetitionMarks.select(League.CLUB_WORLD, dated, s, true))
            && nba.equals(CompetitionMarks.select(League.NBA, dated, s, true)),
        "never borrow another competition or replace an explicit historical mark");
    int surface = 0xff262e43, day = 0xff331044, night = 0xffddf4ff;
    s.supply(LEAGUE, circle(day));
    s.supply(DARK, circle(night));
    for (int mode : new int[] {2, 1, 2}) {
      t.deck.appearance = mode;
      s.box(0, 0, 200, 200, 0, surface);
      s.requested.clear();
      new DeckPainter(s, t.deck, t.now).league(m, 100, 100, 60);
      check(
          s.requested.equals(Collections.singleton(mode == 2 ? DARK : LEAGUE)),
          "request only the visible theme");
      check(
          s.frame.getRGB(100, 100) == (mode == 2 ? night : day),
          "switch the artwork when the theme changes");
      check(s.frame.getRGB(79, 79) == surface, "leave transparent corners untouched");
    }
    s.unavailable.add(DARK);
    s.requested.clear();
    new DeckPainter(s, t.deck, t.now).league(m, 100, 100, 60);
    check(
        s.frame.getRGB(100, 100) == day && s.requested.equals(Collections.singleton(LEAGUE)),
        "failed dark variant retries with the original");
    s.unavailable.add(LEAGUE);
    s.box(0, 0, 200, 200, 0, surface);
    new DeckPainter(s, t.deck, t.now).league(m, 100, 100, 60);
    check(s.frame.getRGB(79, 79) == surface, "offline glyph has no added background");
    boolean visible = false;
    for (int y = 73; y <= 127; y++)
      for (int x = 73; x <= 127; x++) if ((s.frame.getRGB(x, y) & 255) > 170) visible = true;
    check(visible, "offline glyph remains visible on dark surfaces");
    s.g.dispose();
  }

  private void scheduleCrest(TestData t) throws Exception {
    Match m = t.cupWithLogos();
    check(m.away.id.equals("160"), "PSG is the visiting side in the Club World Cup fixture");
    Deck d = t.deck;
    d.boards.replace(League.CLUB_WORLD, Collections.singletonList(m), t.now + 1000);
    d.go(1, t.now + 1200);
    d.timeline.jump(League.CLUB_WORLD, Dates.format(m.start, "yyyyMMdd"), t.now);
    d.timeline.bar = -1;
    d.focusGame(m);
    DesktopSurface s = new DesktopSurface();
    int navy = 0xff001e42;
    s.supply(m.away.logo, circle(navy));
    for (int mode : new int[] {2, 1}) {
      d.appearance = mode;
      new DeckPainter(s, d, t.now + 1800).draw();
      // Sample the first schedule row inside the crest, then just outside its circular edge.
      check(s.frame.getRGB(1361, 321) == navy, "load PSG in the first schedule row");
      check(
          s.frame.getRGB(1340, 300) == s.frame.getRGB(1324, 300),
          "PSG transparent corner shows the same row as the adjacent pixel");
    }
    s.g.dispose();
  }

  private void limits() throws Exception {
    check(LogoCache.DISK_MIB == 96 && StoragePanel.PHOTO_MIB == 32, "Independent disk budgets");
    for (int mib : new int[] {64, 96, 128, 192, 256, 384, 512, 1024}) {
      long heap = mib * 1048576L;
      int logos = LogoCache.decodedBudget(heap, true),
          photos = LogoCache.decodedBudget(heap, false);
      check(logos > 0 && logos <= 20 * 1048576, "Bounded crest memory");
      check(photos > 0 && photos <= 24 * 1048576, "Bounded photo memory");
      check(photos + logos <= heap / 5, "TV heap headroom");
    }
    Deck deck = new Deck(new Boards());
    deck.cache.photos = 1048576;
    deck.cache.logos = 3670016;
    for (boolean english : new boolean[] {true, false}) {
      deck.english = english;
      String line = deck.cache.summary(deck);
      check(
          line.contains("3.5/96 MiB") && line.contains("1.0/32 MiB"),
          "Used space with separate limits");
      check(line.contains(english ? "Logos" : "徽标"), "Localized logo usage");
    }
    Path dir = Files.createTempDirectory("sd-capacity-");
    Disk disk = new Disk(dir.toFile(), 1024);
    long now = System.currentTimeMillis();
    try {
      disk.put(TEAM, new byte[800], now, 300);
      disk.put(TEAM, new byte[320], now, 300);
      disk.put(FLAG, new byte[320], now, 300);
      disk.put(LEAGUE, new byte[320], now, 300);
      check(disk.used() == 1008, "Shorter replacement releases the difference");
      disk.remove(FLAG);
      disk.put(TEAM, new byte[560], now, 300);
      check(disk.used() == 912, "Deletion and larger replacement");
      disk = new Disk(dir.toFile(), 1024);
      check(disk.get(TEAM, now + 70000).data.length == 560, "Touch after restart");
      disk.put(FLAG, new byte[250], now, 300);
      check(
          disk.get(TEAM, now + 70001) != null && disk.get(LEAGUE, now + 70001) == null,
          "First write after restart evicts the least recent entry");
      check(disk.get(FLAG, now + 70001) != null && disk.used() == 842, "New flag fits");
      check(disk.get(FLAG, now + 300001) == null, "Expired record removed");
      disk.put(LEAGUE, new byte[400], now + 300001, 10);
      check(disk.used() == 992, "Expiry frees capacity even before an explicit rescan");
      check(disk.clear() && disk.used() == 0, "Purge resets budget");
    } finally {
      disk.clear();
      Files.delete(dir);
    }
  }

  private static int[] extract(BufferedImage image) {
    int w = image.getWidth(), h = image.getHeight();
    return CrestMatte.extract(w, h, data -> image.getRGB(0, 0, w, h, data, 0, w));
  }

  private void historicCrests() throws Exception {
    int paper = 0xfffdfefd, ink = 0xff092449;
    BufferedImage src = new BufferedImage(33, 33, BufferedImage.TYPE_INT_ARGB);
    for (int y = 0; y < 33; y++)
      for (int x = 0; x < 33; x++) {
        int d = Math.abs(x - 16) + Math.abs(y - 16);
        src.setRGB(x, y, d == 12 ? ink : d < 12 ? -1 : paper);
      }
    src.setRGB(3, 3, 0xffefeff1);
    src.setRGB(16, 3, 0xffb3bfd0);
    int[] cut = extract(src);
    check(cut != null && cut[0] == 0 && cut[3 * 33 + 3] == 0, "Clear dithered exterior");
    check(cut[16 * 33 + 16] == -1 && cut[5 * 33 + 16] == -1, "White inside a diagonal border");
    check(cut[4 * 33 + 16] == ink, "Keep the crest colours");
    check(cut[16 * 33 + 3] == 0 && cut[16 * 33 + 29] == 0, "Never add a white line next to ink");
    int edge = cut[3 * 33 + 16];
    check((edge >>> 24) > 0 && (edge >>> 24) < 255 && (edge & 255) < 208, "Unmix edge white");

    String logo = HistoricalTeams.season(Subject.team("30", "", "", "", ""), 2012).logo;
    DesktopSurface surface = new DesktopSurface();
    surface.supply(logo, src);
    surface.supply(TEAM, src);
    for (int bg : new int[] {0xff171e29, 0xffdfe8f1}) {
      surface.g.setColor(new java.awt.Color(bg));
      surface.g.fillRect(0, 0, 192, 96);
      surface.image(logo, 0, 0, 96, 96, Surface.ImageFit.CREST);
      surface.image(TEAM, 96, 0, 96, 96, Surface.ImageFit.CREST);
      check(surface.frame.getRGB(16, 16) == bg, "Historical crest follows the card colour");
      check(surface.frame.getRGB(48, 48) == -1, "Interior white survives scaling");
      check(surface.frame.getRGB(116, 24) == paper, "Other providers retain their original art");
    }
    check(src.getRGB(0, 0) == paper, "Keep the source intact");
    for (int y = 0; y < 33; y++) src.setRGB(16, y, ink);
    cut = extract(src);
    check(
        cut[16 * 33 + 1] == 0 && cut[16 * 33 + 31] == 0, "Flood both sides of a full-height mark");
    src.setRGB(15, 16, 0x80ffffff);
    check(extract(src) == null, "Respect existing partial alpha");
    src.setRGB(0, 0, ink);
    src.setRGB(15, 16, -1);
    check(extract(src) == null, "Skip ambiguous corners");
    BufferedImage white = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
    for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) white.setRGB(x, y, -1);
    check(extract(white) == null, "Do not turn a plain white image invisible");
    check(CrestMatte.extract(4096, 4096, null) == null, "Bound the worker allocation");
  }

  private String mark(String id, int year) {
    return SeasonMarks.preferred(
        HistoricalTeams.season(Subject.team(id, "", "", "", ""), year).logo);
  }

  private void highResolution() throws Exception {
    String mid = mark("30", 2012);
    check(
        mid != null
            && mid.equals(mark("30", 2008))
            && !mid.equals(mark("30", 2007))
            && !mid.equals(mark("30", 2013)),
        "Three Bobcats designs by season");
    check(
        !mark("30", 2014).equals(mark("30", 2015))
            && !mark("17", 2012).equals(mark("17", 2013))
            && !mark("25", 2008).equals(mark("25", 2009))
            && !mark("29", 2001).equals(mark("29", 2002)),
        "Artwork changes at relocation or rebrand");
    check(
        mark("25", 2008).equals(mark("25", 2002))
            && mark("30", 2004) == null
            && mark("0", 2012) == null,
        "Reuse by era only");
    check(
        SeasonMarks.preferred(TEAM) == null && SeasonMarks.preferred(null) == null,
        "No change to modern or absent artwork");
    check(
        LogoCache.accepts(mid)
            && Web.allowed(mid, true)
            && !Web.allowed(mid, false)
            && !Web.allowed(mid + "?width=80", true)
            && !Web.allowed(mid.replace("https:", "http:"), true)
            && !Web.allowed(mid.replace(".png", "x.png"), true),
        "Exact approved image URL only");
    try {
      SeasonMarks.verify(mid, new byte[] {1, 2, 3});
      throw new AssertionError("Unreviewed image accepted");
    } catch (Web.MissingImage expected) {
      checks++;
    }
    String original = HistoricalTeams.season(Subject.team("30", "", "", "", ""), 2012).logo;
    DesktopSurface surface = new DesktopSurface();
    surface.supply(original, circle(0xff111111));
    surface.supply(mid, circle(0xffbb4422));
    surface.image(original, 0, 0, 96, 96, Surface.ImageFit.CREST);
    check(surface.frame.getRGB(48, 48) == 0xffbb4422, "Prefer verified artwork on a warm cache");
  }

  int run() throws Exception {
    limits();
    checks += new CrestIndexScenarios().run();
    checks += new PrizeScenarios().run(null);
    checks += new ProfileMetricScenarios().run();
    historicCrests();
    highResolution();
    for (String url :
        Arrays.asList(
            HonourArt.BALLON,
            HonourArt.UCL,
            HonourArt.EURO,
            HonourArt.SUPER,
            HonourArt.SHIELD,
            HonourArt.CLUB_CLASSIC,
            Trophy.PREMIER.url,
            Web.COPA_TROPHY)) {
      check(
          Web.allowed(url, true) && !Web.allowed(url, false) && LogoCache.accepts(url),
          "trophies use the logo cache");
      check(
          !Web.allowed(url + "?id=1", true) && !LogoCache.accepts(url + "?id=1"),
          "no query on trophy images");
    }
    check(!Web.allowed(HonourArt.UCL.replace("nfhhj6", "other6"), true), "unknown award image");
    for (String s : Arrays.asList(TEAM, FLAG, LEAGUE, TEAM.replace("soccer", "nba")))
      check(LogoCache.accepts(s), "Expected logo");
    for (String s :
        Arrays.asList(
            TEAM + "?version=1",
            TEAM.replace("https:", "http:"),
            TEAM.replace("teamlogos", "headshots"),
            TEAM.replace("teamlogos", "venues"),
            TEAM.replace("a.espncdn.com", "test.invalid"),
            "",
            null)) check(!LogoCache.accepts(s), "Unexpected logo");
    competitionLogos(new TestData());
    scheduleCrest(new TestData());
    TestData t = new TestData();
    check("卡斯塔内".equals(t.names.get("soccer.134106", 1, "")), "French cup team missing");
    org.json.JSONObject source =
        new org.json.JSONObject("{\"logo\":\"\",\"logos\":[{}, {\"href\":\"" + TEAM + "\"}]}");
    check(
        TEAM.equals(t.names.badge(League.CHAMPIONS, "132", source)),
        "skip blank primary and first href");
    source.put("logo", org.json.JSONObject.NULL);
    check(
        TEAM.equals(t.names.badge(League.CHAMPIONS, "132", source)),
        "null logo does not mask valid secondary url");
    String alternate = t.names.badge(League.COUPE, "134106", "");
    check(
        alternate.endsWith("/293333.png")
            && LogoCache.accepts(alternate)
            && Web.allowed(alternate, true),
        "Castanet mapped by ID");
    check(
        t.names.badge(League.NBA, "134106", "").isEmpty()
            && t.names.badge(League.COUPE, "9000000", "").isEmpty(),
        "no cross-sport or guessed crest");
    check(
        !LogoCache.accepts(LogoCache.TEAM_BASE + "../123.png")
            && !LogoCache.accepts(LogoCache.TEAM_BASE + "default.png"),
        "numeric crest paths only");
    Subject saved =
        new Subject(League.COUPE, Subject.team("134106", "Castanet", "Castanet", "CAS", ""), null);
    Subject updated = Subject.decode(saved.encode(), t.names);
    check(
        updated.name(false).equals("卡斯塔内")
            && updated.name(true).equals("Castanet")
            && updated.team.logo.equals(alternate),
        "saved team refreshes names and missing crest");
    Artwork round =
        Artwork.crest(
            100,
            100,
            (y, row) -> {
              for (int x = 0; x < 100; x++)
                row[x] = (x - 50) * (x - 50) + (y - 50) * (y - 50) < 46 * 46 ? 0xff001e42 : 0;
            });
    Artwork wide =
        Artwork.crest(
            100,
            100,
            (y, row) -> {
              Arrays.fill(row, 0x00ffffff);
              if (y >= 32 && y < 68) Arrays.fill(row, 4, 96, 0xffef003e);
            });
    float big = wide.scale(248, 184);
    check(
        big > round.scale(248, 184) * 1.35f && big * 92 <= 248.001f,
        "wide crest balances a dense badge in the available space");
    check(
        wide.scale(40, 40) * 92 <= 40.001f && round.scale(40, 40) * 92 > 33, "compact row bounds");
    Artwork narrow =
        Artwork.crest(
            80,
            120,
            (y, row) -> {
              Arrays.fill(row, 0);
              if (y >= 10 && y < 90) Arrays.fill(row, 10, 28, 0xff000000);
            });
    check(
        narrow.offsetX == 21 && narrow.offsetY == 10 && narrow.scale(60, 40) == .5f,
        "centre the visible shape without clipping");
    Artwork blank = Artwork.crest(32, 64, (y, row) -> {});
    check(blank.scale(20, 32) == .5f && blank.offsetX == 0, "empty transparent image");
    Artwork edge =
        Artwork.crest(
            64,
            64,
            (y, row) -> {
              Arrays.fill(row, 0);
              row[0] = row[63] = 0x01000000;
            });
    check(edge.scale(72, 60) <= 60f / 64, "preserve translucent boundary");
    DesktopSurface device = new DesktopSurface();
    Painter painter = new DeckPainter(device, t.deck, t.now);
    String juventus = TEAM.replace("132.png", "111.png");
    String away = juventus.replace("/500/", "/500-dark/");
    Match.Team juve = Subject.team("111", "Juventus", "尤文图斯", "JUV", juventus);
    painter.badge(juve, 130, 130, 72);
    check(
        device.requested.contains(away) && !device.requested.contains(juventus),
        "use the white Juventus mark on dark backgrounds");
    Match.Team wordmark = FootballCrests.season(juve, 2019);
    device.supply(wordmark.logo, circle(0xff000000));
    painter.badge(wordmark, 210, 130, 72);
    check(device.frame.getRGB(210, 130) == 0xffffffff, "white period wordmark on dark cards");
    Match.Team cats = HistoricalTeams.season(Subject.team("30", "Charlotte", "夏洛特", "", ""), 2012);
    String recordedBadge = cats.logo;
    device.supply(recordedBadge, circle(0xff183452));
    device.supply("crest_nba_cha_2012_night", circle(0xffb5cee5));
    for (int mode : new int[] {2, 1, 2}) {
      t.deck.appearance = mode;
      new DeckPainter(device, t.deck, t.now).badge(cats, 310, 130, 72);
      check(
          device.frame.getRGB(310, 130) == (mode == 2 ? 0xffb5cee5 : 0xff183452)
              && cats.logo.equals(recordedBadge),
          "Switch theme in place without changing the saved team");
    }
    device.unavailable.add(away);
    painter.badge(juve, 130, 130, 72);
    check(device.requested.contains(juventus), "failed dark variant falls back to original");
    device.requested.clear();
    t.deck.appearance = 1;
    new DeckPainter(device, t.deck, t.now).badge(juve, 130, 130, 72);
    check(
        device.requested.contains(juventus) && !device.requested.contains(away),
        "use the original Juventus mark in light mode");
    new DeckPainter(device, t.deck, t.now).badge(wordmark, 210, 130, 72);
    check(device.frame.getRGB(210, 130) == 0xff000000, "same mark in black on light cards");
    t.deck.appearance = 2;
    String red = TEAM.replace("132.png", "364.png");
    device.unavailable.add(red.replace("/500/", "/500-dark/"));
    painter.badge(Subject.team("364", "Liverpool", "利物浦", "LIV", red), 130, 130, 72);
    check(device.requested.contains(red), "dark crest failure returns to regular crest");
    Path folder = Files.createTempDirectory("sd-logos-");
    Disk storage = new Disk(folder.toFile(), 180);
    LogoCache cache = new LogoCache(storage);
    long now = System.currentTimeMillis();
    byte[] original = new byte[80];
    original[0] = 42;
    Web.Response response =
        new Web.Response(original, 60, "\"tag\"", "Wed, 11 Nov 2026 12:00:00 GMT");
    try {
      cache.migrate(TEAM, new Disk.Entry(now - 60000, now + 30000, original));
      check(cache.get(TEAM, now).expires == now + 30000, "Promoted logo keeps server deadline");
      cache.put(TEAM, response, now);
      cache = new LogoCache(new Disk(folder.toFile(), 180));
      LogoCache.Saved fresh = cache.get(TEAM, now + 1000);
      check(
          fresh.fresh(now + 1000) && Arrays.equals(fresh.response.bytes, original),
          "New process reads local bytes");
      long later = now + 86400000L * 100;
      LogoCache.Saved stale = cache.get(TEAM, later);
      check(!stale.fresh(later) && stale.canValidate(), "Retained for revalidation, not fresh");
      Web.Response same = stale.confirm("max-age=90", null, null);
      check(
          same.bytes == stale.response.bytes
              && same.cacheSeconds == 90
              && same.tag.equals(response.tag),
          "304 reuses payload");
      cache.put(TEAM, same, later);
      check(cache.get(TEAM, later + 89000).fresh(later + 89000), "304 resets deadline");
      cache.put(TEAM, stale.confirm("no-store", null, null), later);
      check(cache.get(TEAM, later) == null, "Discard on no-store");
      cache.put(TEAM, new Web.Response(original, 2), now);
      check(cache.get(TEAM, now + 3000) == null, "No validator means a new request");
      cache.put(FLAG, response, now);
      cache.put(LEAGUE, response, now);
      check(folder.toFile().list().length == 1, "Bounded storage");
      cache.clear();
      check(folder.toFile().list().length == 0, "Explicit purge");
      storage.put(FLAG, new byte[] {0, 2, 65}, now, 30);
      check(cache.get(FLAG, now) == null, "Corrupt record");
      check(LogoCache.header("bad\r\nline").isEmpty(), "Only single-line validators");
      cache.put(FLAG, new Web.Response(new byte[524289], 30), now);
      check(cache.get(FLAG, now) == null, "Reject oversized files");
    } finally {
      cache.clear();
      Files.delete(folder);
    }
    return checks;
  }
}
