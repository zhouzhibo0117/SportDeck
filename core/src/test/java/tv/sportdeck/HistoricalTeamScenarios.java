package tv.sportdeck;

import static tv.sportdeck.League.NBA;
import static tv.sportdeck.Rankings.Metric.*;

import java.util.*;
import org.json.*;

/** Archived names, marks and statistics all follow the same team in the same season. */
final class HistoricalTeamScenarios {
  private int checks;
  private Catalog names;

  int run(Catalog catalog) throws Exception {
    names = catalog;
    timeline();
    players();
    game();
    champions();
    saved();
    retiredProfile();
    return checks;
  }

  private void check(boolean success, String message) {
    if (!success) throw new AssertionError(message);
    checks++;
  }

  private Match.Team dated(String id, int year) {
    String en = names.get("nba." + id, 2, "Unknown");
    Match.Team raw =
        Subject.team(id, en, names.get("nba." + id, 1, en), "", names.badge(NBA, id, ""));
    return HistoricalTeams.season(raw, year);
  }

  private void expect(String id, int year, String code, String zh) {
    Match.Team team = dated(id, year);
    check(
        team.zh.equals(zh) && team.logo.endsWith("/" + code + "-" + year + ".png"),
        year + " " + zh + " " + team.logo);
    check(
        Web.allowed(team.logo, true)
            && LogoCache.accepts(team.logo)
            && !Web.allowed(team.logo, false),
        "Only the image path accepts this mark");
    Subject s = new Subject(NBA, team, null);
    Match.Team copy = Subject.decode(s.encode(), names).team;
    check(
        copy.en.equals(team.en) && copy.zh.equals(zh) && copy.logo.equals(team.logo),
        "Season survives saving and reopening " + year + " " + team.en);
  }

  private void timeline() {
    expect("3", 2002, "CHH", "夏洛特黄蜂");
    expect("3", 2003, "NOH", "新奥尔良黄蜂");
    expect("3", 2006, "NOK", "新奥尔良/俄城黄蜂");
    expect("3", 2007, "NOK", "新奥尔良/俄城黄蜂");
    expect("3", 2008, "NOH", "新奥尔良黄蜂");
    expect("3", 2013, "NOH", "新奥尔良黄蜂");
    expect("3", 2014, "NOP", "新奥尔良鹈鹕");
    for (int year = 2005; year <= 2014; year++) expect("30", year, "CHA", "夏洛特山猫");
    expect("30", 2015, "CHO", "夏洛特黄蜂");
    expect("25", 2008, "SEA", "西雅图超音速");
    expect("25", 2009, "OKC", "俄克拉荷马城雷霆");
    expect("29", 2001, "VAN", "温哥华灰熊");
    expect("29", 2002, "MEM", "孟菲斯灰熊");
    expect("17", 2012, "NJN", "新泽西篮网");
    expect("17", 2013, "BRK", "布鲁克林篮网");
    expect("27", 1997, "WSB", "华盛顿子弹");
    expect("27", 1998, "WAS", "华盛顿奇才");
    expect("9", 1998, "GSW", "金州勇士");
    expect("9", 2024, "GSW", "金州勇士");
    expect("6", 2017, "DAL", "达拉斯小牛");
    expect("6", 2018, "DAL", "达拉斯独行侠");
    Match.Team dallas = dated("6", 2011);
    check(
        dallas.en.equals("Dallas Mavericks")
            && !dallas.former
            && new Directory.Entry(NBA, dallas, null).tabs() == 4,
        "Chinese-only name changes keep the existing franchise and squad");
    check(names.base(NBA, dated("25", 2008)) == null, "No Oklahoma coordinates for Seattle");
    check(dated("30", 0).logo.endsWith("/cha.png"), "Current feed keeps the ESPN crest");
    check(dated("777", 2013).logo.isEmpty(), "Unmapped archived club");
    check(dated("30", 2003).logo.isEmpty(), "No Bobcats before expansion");
    for (int year = 1990; year <= 2026; year++) {
      Set<String> logos = new HashSet<>();
      for (int id = 1; id <= 30; id++) {
        String logo = dated(Integer.toString(id), year).logo;
        if (!logo.isEmpty() && Web.allowed(logo, true) && LogoCache.accepts(logo)) logos.add(logo);
      }
      check(
          logos.size() == (year < 1996 ? 27 : year < 2005 ? 29 : 30),
          "Distinct team-year image cache keys for " + year);
    }
  }

  private void players() throws Exception {
    JSONObject table = Archive.json(TestData.bytes("standings-nba"));
    table.put("uid", "s:40~l:46").put("season", new JSONObject().put("year", 2012));
    for (JSONObject group : EspnFeed.list(table, "children"))
      group.getJSONObject("standings").put("season", 2012).put("seasonType", 2);
    JSONObject leaders = Archive.json(TestData.bytes("leaders-nba"));
    leaders
        .getJSONObject("requestedSeason")
        .put("year", 2012)
        .put("type", new JSONObject().put("type", 2));
    JSONObject athlete = leaders.getJSONArray("athletes").getJSONObject(0);
    NbaTotalsScenarios.seasonLine(athlete, 66, 964);
    athlete.getJSONObject("athlete").put("teamId", "30");
    leaders.put("athletes", new JSONArray().put(athlete));
    RankingArchive source =
        new RankingArchive(names, url -> url.contains("standings") ? table : leaders);
    Match.Team t = source.load(NBA, PTS, 2012).pages.get(0).rows.get(0).team;
    check(
        t.en.equals("Charlotte Bobcats")
            && t.zh.equals("夏洛特山猫")
            && t.logo.endsWith("/CHA-2012.png"),
        "Player join overrides the current Hornets label and mark");
    JSONObject bio =
        new JSONObject(
            "{teamHistory:["
                + "{id:'30',displayName:'Charlotte Hornets',seasons:'2014-2019'},"
                + "{id:'30',displayName:'Charlotte Bobcats',seasons:'2011-2014'}]}");
    List<CareerTeams.Stint> teams = Archive.bio(bio, NBA, names).spells(Archive.Side.CLUB);
    check(
        teams.size() == 2
            && teams.get(0).team.logo.endsWith("/CHO-2019.png")
            && teams.get(1).team.logo.endsWith("/CHA-2014.png"),
        "Keep separate stints across a rename");
    JSONObject stats =
        new JSONObject(
            "{categories:[{name:averages,labels:[GP],statistics:["
                + "{season:{year:2008},teamId:25,teamSlug:okc,stats:[80]}]}],"
                + "teams:{okc:{id:25,displayName:'Oklahoma City Thunder'}}}");
    Archive.Season season = Archive.career(stats, NBA, names).get(0);
    check(
        season.team.equals("Seattle SuperSonics") && season.zh.equals("西雅图超音速"),
        "Career years match the season on the row");
  }

  private void game() throws Exception {
    JSONObject root = Archive.json(TestData.bytes("nbaPrev"));
    JSONObject event = EspnFeed.first(root, "events");
    event.put("season", new JSONObject().put("year", 2008));
    JSONArray sides = EspnFeed.first(event, "competitions").getJSONArray("competitors");
    JSONObject home = sides.getJSONObject(0), away = sides.getJSONObject(1);
    home.getJSONObject("team").put("id", "25").put("displayName", "Oklahoma City Thunder");
    away.getJSONObject("team").put("id", "30").put("displayName", "Charlotte Hornets");
    sides.put(0, away).put(1, home);
    Match m = new EspnFeed(names, null).parseBoard(NBA, root).get(0);
    check(
        m.away.id.equals("30")
            && m.away.abbr.equals("CHA")
            && m.away.score == 122
            && m.away.logo.endsWith("/CHA-2008.png"),
        "Away-first Bobcats score");
    check(
        m.home.shortEn.equals("SuperSonics")
            && m.home.score == 115
            && m.home.logo.endsWith("/SEA-2008.png"),
        "Seattle home score and period mark");
    check(
        m.spoken(false).contains("夏洛特山猫") && m.spoken(true).contains("Seattle SuperSonics"),
        "Both languages use the historical game participants");
  }

  private void champions() {
    Map<String, Match.Team> winners = new HashMap<>();
    for (DataIndex.Entry entry : names.champions(NBA)) {
      winners.put(entry.year, entry.subject.team);
      check(
          entry.subject.team.logo.endsWith("-" + entry.year + ".png"),
          "Champion year " + entry.year);
    }
    check(
        winners.get("1947").en.equals("Philadelphia Warriors")
            && winners.get("1954").en.equals("Minneapolis Lakers")
            && winners.get("1955").en.equals("Syracuse Nationals")
            && winners.get("1958").en.equals("St. Louis Hawks"),
        "Championship cities before moves");
    check(
        winners.get("1979").en.equals("Seattle SuperSonics")
            && winners.get("2025").en.equals("Oklahoma City Thunder"),
        "Separate title season identities");
  }

  private void retiredProfile() throws Exception {
    Match.Team team = dated("25", 2008);
    Deck deck = new Deck(new Boards());
    deck.catalog = names;
    deck.directory.open(NBA, team, null);
    Directory.Entry e = deck.directory.current;
    check(
        e.tabs() == 4
            && e.squadEdition == 2008
            && e.teamYears().get(0) == 2008
            && e.teamYears().size() == 41,
        "Seattle profile offers only Seattle years and its final-season squad");
    List<Rankings.Page> pages = new ArrayList<>();
    Rankings.paginate(
        pages,
        "Western Conference",
        Collections.singletonList(
            new Rankings.Row(
                15, team, "", new String[] {"20", "62", ".244", "–", "97.5", "106.3"})));
    deck.browse.ranking = new Rankings(NBA, TABLE, "2007/08", pages, 2008);
    java.util.concurrent.BlockingQueue<Runnable> updates =
        new java.util.concurrent.LinkedBlockingQueue<>();
    ArchiveFeed archive =
        (ArchiveFeed)
            java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {ArchiveFeed.class},
                (proxy, method, args) -> {
                  if (method.getName().equals("titles"))
                    return new EspnArchive(names).titles(NBA, team.id);
                  throw new AssertionError("Unexpected profile request " + method);
                });
    Feed offline =
        new Feed() {
          public ArchiveFeed archive() {
            return archive;
          }

          public List<Match> board(League league, String day) {
            throw new AssertionError();
          }

          public Match.Detail detail(Match game) {
            throw new AssertionError();
          }

          public Rankings rankings(League league, Rankings.Metric metric) {
            throw new AssertionError();
          }
        };
    DirectoryEngine engine = new DirectoryEngine(offline, deck, updates::add, () -> {});
    try {
      engine.check();
      check(e.pending.equals(Collections.singleton("season2008")), "Only the selected season");
      Runnable update = updates.poll(4, java.util.concurrent.TimeUnit.SECONDS);
      check(update != null, "The displayed table supplies the season record");
      update.run();
      check(
          e.history.size() == 1 && e.history.get(0).values[0].equals("82"),
          "Record joined by edition, team ID and name");
      check(
          e.awards.size() == 1 && e.awards.get(0).years.equals("1979"),
          "Seattle excludes the 2025 Oklahoma City title");
    } finally {
      engine.stop();
    }
    DesktopSurface surface = new DesktopSurface();
    for (boolean en : new boolean[] {false, true}) {
      deck.english = en;
      deck.appearance = en ? 1 : 2;
      surface.labels.clear();
      new DeckPainter(surface, deck, 0).draw();
      surface.textBounds.check(420, 940);
      check(
          surface.labels.contains(team.name(en))
              && surface.labels.contains("2007/08")
              && surface.labels.contains("20")
              && surface.labels.contains("62")
              && !surface.labels.contains("Current squad")
              && !surface.labels.contains("当前阵容"),
          "Historical profile renders verified record and period in both languages");
    }
    check(
        new ArchiveTools(deck, e).handle(Deck.Key.OK) && e.tab == 1,
        "OK opens the team's seasons instead of current form");
    deck.directory.input(Deck.Key.RIGHT);
    deck.directory.input(Deck.Key.RIGHT);
    check(e.tab == 3 && e.squadEdition == 2008, "Focus reaches the Seattle squad");
    deck.directory.input(Deck.Key.BACK);
    check(deck.directory.current == null, "Back leaves the historical profile");
  }

  private void saved() throws Exception {
    Match.Team bobcats = dated("30", 2012);
    String mark = bobcats.logo;
    for (String bad :
        Arrays.asList(
            mark.replace("CHA", "XXX"),
            mark.replace("2012", "2015"),
            mark + "?season=2024",
            mark + "#fragment",
            mark.replace("/CHA", "/../CHA"),
            mark.replace("https:", "http:"),
            mark.replace("cdn.", "notcdn.")))
      check(!Web.allowed(bad, true) && !LogoCache.accepts(bad), "Reject other image paths");
    JSONArray old = new Subject(NBA, bobcats, null).encode().put(5, names.badge(NBA, "30", ""));
    Match.Team safe = Subject.decode(old, names).team;
    check(safe.logo.isEmpty() && safe.zh.equals("夏洛特山猫"), "Strip a stored modern crest");
    old.put(5, dated("25", 2008).logo);
    check(Subject.decode(old, names).team.logo.isEmpty(), "Reject another team’s historical mark");
    DesktopSurface surface = new DesktopSurface();
    surface.unavailable.add(mark);
    Deck deck = new Deck(new Boards());
    deck.catalog = names;
    for (int theme : new int[] {1, 2}) {
      deck.appearance = theme;
      surface.labels.clear();
      surface.requested.clear();
      new DeckPainter(surface, deck, 0).badge(bobcats, 100, 100, 64);
      check(
          surface.requested.equals(Collections.singleton(mark)) && surface.labels.contains("CHA"),
          "Offline monogram never requests a modern fallback");
    }
  }
}
