package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** Offline provider contracts and the routes that enter/leave the same drill-down. */
final class DirectoryScenarios {
  private final TestData data;
  private final Deck d;
  private final DesktopSurface surface;
  private int count;

  DirectoryScenarios(DesktopSurface surface) throws Exception {
    data = new TestData();
    d = data.deck;
    this.surface = surface;
  }

  private void check(boolean v, String what) {
    if (!v) throw new AssertionError(what);
    count++;
  }

  private void press(Deck.Key... keys) {
    for (Deck.Key key : keys) check(d.input(key, data.now), "Unexpected exit " + key);
  }

  private JSONObject json(String name) throws IOException {
    return Archive.json(TestData.bytes(name));
  }

  private void render() {
    surface.requested.clear();
    surface.labels.clear();
    new DeckPainter(surface, d, data.now).draw();
  }

  int run() throws Exception {
    identities();
    List<String> years =
        Archive.stintLines(
            "2008-2009, 2010-2010, 2011-2014, 2015-2015, 2018-2018, 2020-2021, 2022-2022,"
                + " 2023-2024, 2026-2026");
    check(
        years.size() == 3
            && String.join(", ", years)
                .equals("2008–2009, 2010, 2011–2014, 2015, 2018, 2020–2021, 2022, 2023–2024, 2026"),
        "preserve every international stint");
    // Different desktop fonts have different advances. Verify the actual label after fitting.
    DeckPainter painter = new DeckPainter(surface, d, data.now);
    for (String row : years) {
      surface.labels.clear();
      painter.right(row, 1788, 546, 396, 25, painter.muted);
      check(
          surface.labels.contains(row) && surface.measure(row, 20, true) <= 396,
          "all dates survive fitting in the TV year column");
    }
    String nba = data.names.portrait(League.NBA, "3936299");
    check(
        Web.portrait(nba) && Web.compactPortrait(nba).endsWith("/3936299.png&w=300&h=218"),
        "compact NBA headshot");
    check(
        Web.compactPortrait(nba + "?redirect").equals(nba + "?redirect"),
        "only simple CDN URLs transformed");
    check(
        Web.portrait(data.names.portrait(League.PREMIER, "253989"))
            && !Web.portrait("https://a.espncdn.com/i/teamlogos/nba/500/den.png"),
        "portrait-only sizing");
    check(
        Archive.club(json("club-7"), League.NBA, "7", data.names).year.equals("1967"),
        "NBA without ESPN mapping");
    check(Archive.club(json("club-7"), League.NBA, "12", data.names) == null, "another franchise");
    check(Web.allowed(data.names.get("p.soccer.235334", 2, ""), true), "club-verified image");
    archive();
    navigation();
    stale();
    return count;
  }

  private void identities() throws Exception {
    Profile p = Profile.parse(TestData.bytes("profile-312146"), "312146", data.names);
    check(p.birthday.equals("2002-07-12"), "day-first date");
    check(
        Profile.isoDate("30/2/2025").isEmpty() && Profile.isoDate("1997").isEmpty(),
        "invalid birthday");
    JSONObject lookup = json("photo-source");
    Archive.Identity who = Archive.identify(lookup, p, League.EURO);
    check(
        who != null
            && who.id.equals("34179705")
            && Web.allowed(who.portrait, true)
            && Web.allowed(who.thumb, true),
        "verified photo");
    check(Archive.identify(lookup, p, League.NBA) == null, "wrong sport");
    JSONObject row = lookup.getJSONArray("player").getJSONObject(0);
    row.put("dateBorn", "2002-12-07");
    check(Archive.identify(lookup, p, League.EURO) == null, "same name different birthday");
    row.put("dateBorn", p.birthday);
    lookup.getJSONArray("player").put(new JSONObject(row.toString()).put("idPlayer", "12345"));
    check(Archive.identify(lookup, p, League.EURO) == null, "ambiguous name and date");
    List<Archive.Award> honours = Archive.honours(json("player-titles"), who, League.EURO);
    check(
        honours.size() == 3 && honours.get(0).competition.equals("fifa.world"),
        "actual athlete honours");
    check(
        Archive.honours(json("player-titles"), new Archive.Identity("2", "", ""), League.EURO)
            .isEmpty(),
        "different player");
    check(
        !Web.allowed(who.thumb + "?extra", true) && !Web.allowed(who.thumb, false),
        "reject unapproved variants");
    String base = "https://www.thesportsdb.com/api/v1/json/123/";
    check(
        Web.allowed(base + "searchplayers.php?p=Nico%20Williams", false)
            && Web.allowed(base + "searchteams.php?t=Bayern_Munich", false),
        "lookup");
    check(
        !Web.allowed(base + "lookuphonours.php?id=22&x=1", false)
            && !Web.allowed(base + "searchteams.php?t=abc&u=0", false),
        "strict API");
    check(
        data.names.portrait(League.BUNDESLIGA, "84774").endsWith("324x324/97923.jpg"),
        "exact UEFA index");
    check(!data.names.portrait(League.NBA, "84774").contains("uefa"), "sport scoped");
    check(data.names.portrait(League.EURO, "../").isEmpty(), "reject invalid id");
    Match.Player athlete =
        new Match.Player("312146", p.name, p.name, "", "", who.portrait, who.thumb, new String[0]);
    surface.requested.clear();
    Painter subject = new DeckPainter(surface, d, data.now);
    subject.portrait(League.EURO, athlete, 110, 100, 90);
    check(
        surface.requested.size() == 1 && !surface.requested.contains(who.thumb),
        "no race to backup");
    surface.unavailable.add(who.portrait);
    subject.portrait(League.EURO, athlete, 110, 100, 90);
    check(surface.requested.contains(who.thumb), "failed primary advances to backup");
    surface.unavailable.clear();
    for (Trophy t : Trophy.values())
      check(Web.allowed(t.url, true) && !Web.allowed(t.url, false), "trophy image");
    check(
        Trophy.modernFrench("fra.1", "2025") && !Trophy.modernFrench("fra.1", "2024"),
        "Ligue 1 transition");
  }

  private void archive() throws Exception {
    Archive.Club club = Archive.club(json("club-132"), League.BUNDESLIGA, "132");
    check(club.year.equals("1900") && club.stadium.equals("Allianz Arena"), "team profile");
    check(
        Archive.club(json("club-132"), League.NBA, "132") == null
            && Archive.club(json("club-132"), League.BUNDESLIGA, "33") == null,
        "wrong club");
    check(
        Archive.roster(json("roster-132"), "132", League.BUNDESLIGA, data.names).players.size()
            == 31,
        "squad");
    try {
      Archive.roster(json("roster-132"), "13", League.BUNDESLIGA, data.names);
      throw new AssertionError("wrong squad accepted");
    } catch (IOException expected) {
      count++;
    }
    List<Archive.Season> nba = Archive.career(json("career-nba"), League.NBA, data.names);
    check(
        nba.size() == 10 && nba.get(0).year > nba.get(9).year && nba.get(9).values[2].equals("9.9"),
        "NBA career");
    List<Archive.Season> soccer = Archive.career(json("career-euro"), League.EURO, data.names);
    check(
        soccer.size() == 1
            && soccer.get(0).values[0].equals("6")
            && soccer.get(0).values[1].equals("2"),
        "starts and goals");
    JSONObject r = json("season-bayern25");
    check(
        Archive.record(r, League.BUNDESLIGA, "132", 2025).values[6].equals("89"),
        "published points");
    JSONArray stats =
        r.getJSONObject("team")
            .getJSONObject("record")
            .getJSONArray("items")
            .getJSONObject(0)
            .getJSONArray("stats");
    for (int i = 0; i < stats.length(); i++)
      if (stats.getJSONObject(i).getString("name").equals("ties"))
        stats.getJSONObject(i).remove("value");
    check(
        Archive.record(r, League.BUNDESLIGA, "132", 2025).values[2].equals("–"),
        "missing is not zero");
    check(
        Archive.record(json("season-nuggets23"), League.NBA, "7", 2023).values[3].equals("115.8"),
        "per-game points");
    check(
        Archive.bio(json("bio-3936299"), League.NBA, data.names).awards.size() == 2,
        "personal NBA awards");
    check(
        Archive.bio(json("bio-312146"), League.EURO, data.names).awards.isEmpty(),
        "do not copy team titles to players");
    Calendar c = new GregorianCalendar(2026, 11, 19);
    check(
        DirectoryEngine.seasons(League.EURO, c)[0] == 2024
            && DirectoryEngine.seasons(League.WORLD, c)[1] == 2022,
        "tournament editions");
    check(
        DirectoryEngine.seasons(League.NBA, c)[0] == 2027
            && DirectoryEngine.seasons(League.PREMIER, c)[0] == 2026,
        "sports use different year labels");
  }

  private void navigation() throws Exception {
    data.choose("401884700");
    press(OK, UP, RIGHT, OK);
    check(d.directory.current.team.id.equals("137"), "away team");
    press(BACK, LEFT, OK);
    Directory.Entry club = d.directory.current;
    check(club.team.id.equals("132"), "home team");
    club.roster = Archive.roster(json("roster-132"), "132", club.league, data.names);
    club.awards.addAll(data.feed.archive().titles(club.league, club.team.id));
    club.history.add(Archive.record(json("season-bayern25"), club.league, club.team.id, 2025));
    for (boolean en : new boolean[] {true, false}) {
      d.english = en;
      d.appearance = en ? 1 : 2;
      for (int tab = 0; tab < 4; tab++) {
        render();
        if (tab < 2) check(surface.requested.size() == 1, "only the badge");
        if (tab == 2) check(surface.requested.size() <= 7, "visible trophies");
        if (tab == 3)
          check(surface.requested.size() <= 7, "portraits limited to visible squad rows");
        press(RIGHT);
      }
    }
    press(LEFT, NEXT, DOWN, OK);
    check(d.directory.current.athlete == club.roster.players.get(7), "next-page player");
    press(RIGHT, RIGHT, BACK);
    check(
        d.directory.current == club && club.tab == 3 && club.cursor[3] == 7, "return to squad row");
    press(BACK);
    check(d.tools && d.col == 1 && d.tab == 0, "return to exact match control");
    press(DOWN, RIGHT, OK, RIGHT, RIGHT, DOWN);
    check(d.playerSide == 1 && d.pick == 1, "away starting XI cursor");
    press(OK);
    check(
        d.directory.current.team.id.equals("137") && d.directory.current.person(), "open starter");
    press(BACK, BACK, RIGHT, OK, RIGHT, OK);
    check(
        d.directory.current.person() && d.directory.current.team.id.equals("137"),
        "selected side in comparison");
    press(BACK, BACK, RIGHT, RIGHT, DOWN, DOWN, OK, DOWN, OK);
    check(
        d.directory.current.person() && d.directory.current.team.id.equals("132"),
        "match stat row");
    press(BACK, BACK, BACK);
    d.page = Deck.Page.RANKINGS;
    d.browse.enter(League.NBA, data.now, false);
    d.browse.metricIndex = 1;
    d.browse.ranking =
        new RankingParser(data.names)
            .parse(League.NBA, Rankings.Metric.PTS, TestData.bytes("leaders-nba"));
    d.browse.focus = Browse.Focus.RESULTS;
    press(OK, OK);
    check(d.directory.current.athlete.id.equals("3945274"), "leader id");
    press(BACK, RIGHT, OK);
    check(!d.directory.current.person() && d.directory.current.team.id.equals("13"), "leader team");
    press(BACK, BACK, BACK);
    check(d.browse.focus == Browse.Focus.OPTIONS, "leave selected row");
  }

  private void stale() throws Exception {
    ArchiveFeed archive =
        (ArchiveFeed)
            java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {ArchiveFeed.class},
                (proxy, method, args) -> {
                  if (method.getName().equals("titles")) return Collections.emptyList();
                  if (method.getName().equals("roster"))
                    return Archive.roster(json("roster-132"), "132", League.BUNDESLIGA, data.names);
                  if (method.getName().equals("club"))
                    return Archive.club(json("club-132"), League.BUNDESLIGA, "132");
                  throw new AssertionError("unrequested history");
                });
    Feed feed =
        new Feed() {
          public ArchiveFeed archive() {
            return archive;
          }

          public List<Match> board(League league, String day) {
            throw new AssertionError();
          }

          public Match.Detail detail(Match match) {
            throw new AssertionError();
          }

          public Rankings rankings(League league, Rankings.Metric metric) {
            throw new AssertionError();
          }
        };
    BlockingQueue<Runnable> updates = new LinkedBlockingQueue<>();
    DirectoryEngine engine = new DirectoryEngine(feed, d, updates::add, () -> {});
    try {
      d.directory.open(League.BUNDESLIGA, d.hero().home, null);
      Directory.Entry closed = d.directory.current;
      engine.check();
      Runnable callback = updates.poll(3, TimeUnit.SECONDS);
      check(callback != null, "directory callback");
      press(BACK);
      engine.check();
      callback.run();
      check(
          closed.roster == null && closed.club == null && closed.pending.isEmpty(),
          "late roster or intro ignored");
    } finally {
      engine.stop();
    }
  }
}
