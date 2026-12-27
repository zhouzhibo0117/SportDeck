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
    historicalTitles();
    Archive.Bio bio = Archive.bio(json("bio-312146"), League.EURO, data.names);
    check(
        bio.clubs.size() == 1 && "Athletic Club".equals(bio.clubs.get(0).team.en),
        "Spain is not a club");
    check(
        bio.national.size() == 1 && bio.national.get(0).team.zh.equals("西班牙"),
        "separate international stints");
    check(
        Archive.bio(json("bio-312146"), League.LIGA, data.names).national.size() == 1,
        "do not infer team type from selected league");
    Directory.Entry entry =
        new Directory.Entry(
            League.EURO,
            data.deck.hero().home,
            new Match.Player("312146", "Nico Williams", "Williams", "17", "F", "", new String[0]));
    entry.history.addAll(Archive.career(json("career-football"), League.EURO, data.names));
    entry.history.addAll(Archive.career(json("career-euro"), League.EURO, data.names));
    check(
        entry.records().size() == 1 && entry.records().get(0).team.equals("Spain"),
        "euro opens international records");
    entry.scope = Archive.Side.CLUB;
    check(
        entry.records().size() > 1
            && entry.records().stream().noneMatch(row -> row.team.equals("Spain")),
        "club plot excludes national team");
    entry.tab = 1;
    entry.errors.add("identity");
    check(
        new ArchiveTools(d, entry).handle(OK) && d.menu.items.size() == 3,
        "an unrelated network error cannot hide career filters");
    d.menu.choose(1);
    check(
        entry.records().size() == 1 && entry.selectedSide() == Archive.Side.NATIONAL,
        "remote changes career scope");
    Archive.Bio spells =
        Archive.bio(
            new org.json.JSONObject(
                "{teamHistory:[{id:5,displayName:'Cleveland Cavaliers',seasons:'2003-2010,"
                    + " 2014-2018'},{id:14,displayName:'Miami"
                    + " Heat',seasons:'2010-2014'},{id:5,displayName:'Cleveland"
                    + " Cavaliers',seasons:'2014-2018'},{id:13,displayName:'Los Angeles"
                    + " Lakers',seasons:'2018-CURRENT'},{id:1,displayName:'Atlanta Hawks'}]}"),
            League.NBA,
            data.names);
    check(
        spells.clubs.size() == 5
            && spells.clubs.get(0).active()
            && spells.clubs.get(4).term.equals("–"),
        "ongoing first, unknown last and exact repeats collapsed");
    check(
        spells.clubs.get(1).team.id.equals("5")
            && spells.clubs.get(1).term.equals("2014–2018")
            && spells.clubs.get(2).team.id.equals("14")
            && spells.clubs.get(3).term.equals("2003–2010")
            && !spells.clubs.get(1).team.logo.equals(spells.clubs.get(3).team.logo),
        "separate return visits and season-specific logos");
    Archive.Bio international =
        Archive.bio(
            new org.json.JSONObject(
                "{teamHistory:[{id:164,displayName:'Spain',seasons:'2008-2009, 2010-2010,"
                    + " 2011-2014, 2015-2015, 2018-2018, 2020-2021, 2022-2022, 2023-2024,"
                    + " 2026-2026'}]}"),
            League.EURO,
            data.names);
    check(
        international.national.size() == 4
            && international.national.get(0).term.equals("2026")
            && international.national.get(1).term.equals("2020–2024")
            && international.national.get(3).term.equals("2008–2015"),
        "no loss of international breaks");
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
    check(p.born(true).equals("Jul 12, 2002"), "English birthday");
    check(p.born(false).equals("2002年7月12日"), "Chinese birthday");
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
      check(
          t.url.isEmpty()
              ? t.name().matches("CHAMPIONSHIP|SEGUNDA|BUNDESLIGA_2|SERIE_B|LIGUE_2")
              : Web.allowed(t.url, true) && !Web.allowed(t.url, false),
          "trophy image");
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
    JSONObject euro = json("career-euro");
    JSONObject row =
        euro.getJSONArray("categories")
            .getJSONObject(0)
            .getJSONArray("statistics")
            .getJSONObject(0);
    row.remove("teamId");
    row.remove("leagueSlug");
    Archive.Season spain = Archive.career(euro, League.EURO, data.names).get(0);
    check(
        spain.side == Archive.Side.NATIONAL && spain.zh.equals("西班牙"),
        "fall back to the mapped team ID");
    row.put("teamId", "93");
    check(
        Archive.career(euro, League.EURO, data.names).isEmpty(),
        "reject conflicting career team IDs");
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
        SeasonIndex.years(League.PREMIER, c).contains(2010)
            && SeasonIndex.years(League.NBA, c).contains(2001)
            && !SeasonIndex.years(League.WORLD, c).contains(1942)
            && !SeasonIndex.years(League.CLUB_WORLD, c).contains(2024),
        "earlier seasons and skipped tournaments");
    check(
        SeasonIndex.years(League.WORLD_QUAL, c).contains(2025)
            && SeasonIndex.years(League.EURO_QUAL, c).contains(2027),
        "qualifying season keys differ from finals");
    check(
        DirectoryEngine.seasons(League.CONFERENCE, new GregorianCalendar(1970, 0, 1)).length == 0,
        "no future editions when clock is unset");
    check(
        Trophy.PREMIER.title(true, "1901").contains("First Division")
            && Trophy.CHAMPIONS.title(true, "1977").equals("European Cup")
            && Trophy.EUROPA.title(true, "2001").equals("UEFA Cup"),
        "titles keep the historical competition name");
    for (League league : League.ALL) {
      List<Integer> years = SeasonIndex.years(league, c);
      SortedSet<Integer> ordered = new TreeSet<>(Collections.reverseOrder());
      ordered.addAll(years);
      check(
          !years.isEmpty() && years.equals(new ArrayList<>(ordered)),
          "strict edition order " + league);
    }
    JSONObject mismatched = json("season-bayern25");
    mismatched.getJSONObject("team").put("season", new JSONObject().put("year", 2025));
    check(
        Archive.record(mismatched, League.BUNDESLIGA, "132", 1995) == null,
        "do not relabel a different season");
    check(
        DirectoryEngine.seasons(League.EURO, c)[0] == 2024
            && DirectoryEngine.seasons(League.WORLD, c)[1] == 2022,
        "tournament editions");
    check(
        DirectoryEngine.seasons(League.NBA, c)[0] == 2027
            && DirectoryEngine.seasons(League.PREMIER, c)[0] == 2026,
        "sports use different year labels");
  }

  private void historicalTitles() {
    List<Archive.Award> titles = data.feed.archive().titles(League.PREMIER, "364");
    check(
        titles.stream().filter(a -> a.competition.equals("eng.1")).count() == 20
            && titles.stream().filter(a -> a.competition.equals("uefa.champions")).count() == 6,
        "English top division and European Cup history");
    check(titles.stream().anyMatch(a -> a.years.equals("1901")), "Liverpool first championship");
  }

  private void navigation() throws Exception {
    data.choose("401884700");
    press(OK, UP);
    render();
    check(
        surface.labels.contains(d.tr("球队档案", "Team profile")),
        "selected team has a visible destination");
    press(RIGHT, OK);
    check(d.directory.current.team.id.equals("137"), "away team");
    press(BACK, LEFT, OK);
    Directory.Entry club = d.directory.current;
    check(club.team.id.equals("132"), "home team");
    press(RIGHT, OK);
    check(d.menu.active(), "years available without prior stats");
    d.menu.choose(0);
    check(d.menu.items.size() > 1, "earlier periods are reachable");
    d.menu.choose(1);
    check(
        club.requestedYears.size() == 5 && club.rangeStart < club.rangeEnd,
        "only requested batch added");
    club.history.add(Archive.record(json("season-bayern25"), club.league, club.team.id, 2025));
    club.addYears(Arrays.asList(2025, 2024));
    club.addSeason(new Archive.Season(1990, "1990", "", "", club.league.key, new String[0]));
    check(
        club.count() == 1 && club.records().get(0).year == 2025,
        "selected years exclude other batches");
    club.addYears(Arrays.asList(1993, 1992));
    club.pending.add("season2026");
    club.errors.add("season2020");
    check(!club.busy() && !club.failed(), "other batches do not affect this range");
    club.errors.add("season1992");
    check(club.failed(), "failure applies to current batch");
    d.directory.input(OK);
    check(!club.failed() && club.errors.contains("season2020"), "retry only the relevant batch");
    club.pending.clear();
    club.errors.clear();
    check(
        club.count() == 0 && club.records().isEmpty(), "empty year range cannot show recent stats");
    club.allLoaded();
    check(club.count() == 2, "back to all loaded years");
    club.trend = 0;
    club.point = 1;
    club.addSeason(new Archive.Season(2026, "2026", "", "", club.league.key, new String[0]));
    check(club.records().get(club.point).year == 1990, "late season keeps the focused year");
    club.trend = -1;
    club.point = 0;
    club.history.clear();
    press(LEFT);
    club.roster = Archive.roster(json("roster-132"), "132", club.league, data.names);
    club.awards.addAll(data.feed.archive().titles(club.league, club.team.id));
    club.tab = 2;
    club.errors.add("roster");
    ArchiveTools tools = new ArchiveTools(d, club);
    check(
        tools.handle(OK) && club.honours.grouped && club.count() < club.awards.size(),
        "team trophy groups");
    check(
        tools.handle(DOWN) && tools.handle(OK) && d.menu.active() && d.menu.items.size() > 0,
        "squad failures cannot block trophies");
    d.menu.close();
    tools.handle(BACK);
    check(
        tools.handle(OK) && !club.honours.grouped && club.count() == club.awards.size(),
        "restore team timeline");
    club.errors.clear();
    club.tab = 0;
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
    press(DOWN, RIGHT, DOWN, OK, RIGHT, RIGHT, DOWN);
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
    d.browse.enter(League.NBA);
    d.browse.metricIndex = 1;
    d.browse.ranking =
        new RankingParser(data.names)
            .parse(League.NBA, Rankings.Metric.PTS, TestData.bytes("leaders-nba"));
    d.browse.focus = Browse.Focus.RESULTS;
    press(OK, OK);
    check(d.directory.current.athlete.id.equals("3945274"), "leader id");
    press(BACK, RIGHT, OK);
    check(!d.directory.current.person() && d.directory.current.team.id.equals("13"), "leader team");
    press(BACK, BACK);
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
