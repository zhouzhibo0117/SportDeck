package tv.sportdeck;

import static tv.sportdeck.Rankings.*;

import java.util.*;

/** Page-local identity, standings projections and career semantics for the full TV row width. */
final class DataVisualScenarios {
  private int checks;
  private DesktopSurface surface;
  private Deck d;

  private void check(boolean condition, String label) {
    checks++;
    if (!condition) throw new AssertionError(label);
  }

  private void render(SemanticRow visual) {
    render(visual, 99);
  }

  private void render(SemanticRow visual, int height) {
    surface.beginFrame(false);
    surface.labels.clear();
    check(visual.draw(new DeckPainter(surface, d, 0), 784, 148, 1046, height, true), "custom row");
    surface.textBounds.check(146, 150 + height);
  }

  private DesktopSurface.Rect label(String text) {
    int index = surface.textBounds.text.indexOf(text);
    check(index >= 0, "expected label " + text);
    return surface.textBounds.boxes.get(index);
  }

  private Rankings table(League league, int end) {
    return new Rankings(league, Metric.TABLE, "", Collections.emptyList(), end);
  }

  private void standings() {
    List<DataIndex.Entry> groups = new ArrayList<>();
    for (String label : new String[] {"East", "West", "West", "K", "L"})
      groups.add(new DataIndex.Entry(null, "", label, null));
    check(RankVisuals.pageGroup(groups, 1, 3).equals("West"), "header uses visible group");
    check(RankVisuals.pageGroup(groups, 3, 5).isEmpty(), "no false group on mixed pages");
    check(!StandingsVisuals.playIn(table(League.NBA, 2020)), "no current cutoffs in 2020");
    check(!StandingsVisuals.playIn(table(League.PREMIER, 2023)), "no NBA cutoffs for football");
    check(StandingsVisuals.playIn(table(League.NBA, 2021)), "modern Play-In");
    check(!StandingsVisuals.playIn(table(League.NBA, 0)), "no assumptions for undated tables");
    check(
        StandingsVisuals.project(20, 0, 0) == 23
            && StandingsVisuals.project(20, 1, 0) == 20
            && StandingsVisuals.project(20, 1, 1) == 21
            && StandingsVisuals.project(20, 1, 2) == 23
            && StandingsVisuals.project(-1, 0, 0) == -1,
        "relative outcome grid");
    Match.Team home = Subject.team("2", "Newcastle United", "纽卡斯尔联", "NEW", "");
    Match.Team away = Subject.team("3", "Manchester City", "曼城", "MCI", "");
    Match game =
        new Match(League.PREMIER, "401", 1000, Match.State.PRE, "", "", 0, home, away, "", "", "");
    List<Page> pages = new ArrayList<>();
    paginate(
        pages,
        "G",
        Arrays.asList(
            new Row(2, away, "", new String[] {"", "", "", "", "", "", "", "29"}),
            new Row(3, home, "", new String[] {"", "", "", "", "", "", "", "27"})));
    Rankings table = new Rankings(League.PREMIER, Metric.TABLE, "2025/26", pages, 2026);
    d.studio.rows.clear();
    StandingsVisuals.fixtures(d.studio, table, "G", "1", 30, Arrays.asList(game, game));
    check(d.studio.rows.size() == 1, "one fixture when both opponents contest qualification");
    Studio.Row row = d.studio.rows.get(0);
    check(
        row.note.contains("30 / 28 / 27") && row.note.contains("29 / 30 / 32"),
        "home and away found by ID, independent of standings order");
    render(StandingsVisuals.own(home, 28), CenterRows.height(5));
    check(
        surface.labels.contains("31")
            && surface.labels.contains("29")
            && surface.labels.contains("28"),
        "own win, draw and loss");
    render(row.visual, CenterRows.height(5));
    check(label("=").getMinX() > label("30").getMaxX()
        && label("↑").getMinX() > label("32").getMaxX(), "equality and lead beside values");
    DesktopSurface.Rect first = label(home.name(d.english)), second = label(away.name(d.english));
    check(second.getMinY() - first.getMaxY() > 19, "clear gap between fixture teams");
    check(Math.abs(first.getCenterY() - label("30").getCenterY()) < .01
        && Math.abs(second.getCenterY() - label("32").getCenterY()) < .01,
        "points follow team baseline");
    check(Math.abs(label("30").getCenterX() - label("29").getCenterX()) < .01,
        "highlight marker cannot move the point column");
    check(second.getMaxY() <= 148 + CenterRows.height(5) - 16, "bottom safe area");
    racePages(row, table);
    d.studio.rows.clear();
    StandingsVisuals.fixtures(d.studio, table, "H", "1", 30, Collections.singletonList(game));
    check(d.studio.rows.isEmpty(), "no cross-group projections");
    render(PlayerVisuals.target("PTS 20", true, false, false, -1));
    check(surface.labels.contains(d.tr("暂无本场数据", "No game stats yet")), "no fake progress");
    render(PlayerVisuals.target("PTS 20", true, true, true, 16));
    check(surface.labels.contains("16 / 20"), "actual progress");
  }

  private void racePages(Studio.Row fixture, Rankings table) {
    Studio ui = d.studio;
    ui.screen = new Studio.Screen(Studio.View.RACE);
    ui.screen.league = table.league;
    ui.rows.clear();
    for (int i = 0; i < 12; i++) ui.rows.add(fixture);
    check(ui.pageSize() == 5, "football impact fits five tall cards");
    String section = SceneKey.section(d);
    ui.screen.cursor = 4;
    String prior = SceneKey.frame(d, section);
    ui.input(Deck.Key.DOWN, 900);
    check(ui.screen.cursor == 5 && !prior.equals(SceneKey.frame(d, section)), "page follows cursor");
    SpokenControls controls = new SpokenControls(d, 0);
    check(controls.items.size() == 6 && controls.items.get(5).focus == SpokenControls.BACK,
        "five visible fixtures plus Back");
    for (int i = 0; i < 5; i++) {
      SpokenControls.Item item = controls.items.get(i);
      check(item.h == 145 && item.y == 145 + 162 * i && item.selected == (i == 0),
          "spoken bounds match the selected fixture");
    }
    surface.beginFrame(false);
    new CenterRows(surface, d, 0).draw(5, false);
    surface.textBounds.check(140, 948);
    check(surface.focusCount == 1 && surface.focusBounds.height >= 145, "full row focus");
    ui.input(Deck.Key.RIGHT, 950);
    ui.input(Deck.Key.RIGHT, 960);
    check(ui.screen.cursor == 10 && new SpokenControls(d, 0).items.size() == 3,
        "last partial page retains focus");
    ui.input(Deck.Key.LEFT, 980);
    ui.input(Deck.Key.PREV, 990);
    check(ui.screen.cursor == 0, "both page keys use the fixture stride");
    ui.screen.league = League.NBA;
    check(ui.pageSize() == 7, "NBA rank list keeps standard density");
    ui.input(Deck.Key.BACK, 1000);
    check(ui.screen == null, "return from standings");
  }

  private Match.Team club(String name, String zh, int score, int pens) {
    return new Match.Team(name, name, zh, name, "", "", "", 0xff245a67, score, pens,
        Collections.emptyList(), Collections.emptyMap());
  }

  private void knockout() {
    for (boolean nba : new boolean[] {false, true}) {
      Match game = new Match(nba ? League.NBA : League.CHAMPIONS, "788", 1000, Match.State.FINAL,
          "", "", 0,
          nba ? club("Los Angeles Lakers", "洛杉矶湖人", 103, -1)
              : club("Paris Saint-Germain", "巴黎圣日耳曼", 1, 4),
          nba ? club("Minnesota Timberwolves", "明尼苏达森林狼", 116, -1)
              : club("Atlético Madrid", "马德里竞技", 1, 3),
          "", "", "", "", new GameInfo(2025, "semifinals", nba ? 0 : 2, nba ? 2 : 3, 3, "", ""));
      String date = Dates.full(game.start, d.english);
      String round = nba ? d.tr("第 5 场", "Game 5") : d.tr("第 2 回合", "Leg 2");
      render(KnockoutVisuals.result(game, null, date, round, game.displayScore(), true));
      DesktopSurface.Rect a = label(game.teamAt(0).name(d.english));
      DesktopSurface.Rect b = label(game.teamAt(1).name(d.english));
      DesktopSurface.Rect score = label(nba ? "116 – 103" : "1 – 1");
      check(Math.abs(a.getCenterY() - b.getCenterY()) < .01
          && Math.abs(a.getCenterY() - score.getCenterY()) < .01
          && a.getMaxX() < score.getMinX() && score.getMaxX() < b.getMinX(),
          "both teams share one scoreline in sport order");
      String extra = nba ? d.tr("系列赛 3–2", "Series 3–2")
          : d.tr("总比分 3–3 · 点球 4–3", "Aggregate 3–3 · Pens 4–3");
      check(label(extra).getMaxY() < score.getMinY(), "independent tie-break and series labels");
      Match masked = new Match(game, false);
      render(KnockoutVisuals.result(masked, null, date, "", masked.displayScore(), false));
      check(surface.labels.contains(masked.status(d.english)) && !surface.labels.contains(extra)
          && !surface.labels.contains(game.displayScore()), "protected result does not leak");
    }
  }

  private void career() throws Exception {
    check(
        CareerVisuals.span("1994-11-01 – 1994-12-20").equals("1994-11-01–12-20"),
        "complete split dates on screen");
    check(
        CareerVisuals.competition("ger.1", d.english).equals(d.tr("德甲", "Bundesliga")),
        "translated competition");
    check(
        CareerVisuals.competition("nba", d.english).equals("NBA")
            && CareerVisuals.suffix("", d.english).isEmpty()
            && CareerVisuals.suffix("unknown.code", d.english).isEmpty()
            && CareerVisuals.suffix("Test Cup", d.english).contains("Test Cup"),
        "scope label fallback");
    Match.Team team = SeasonAwards.team(d.catalog, League.LIGA, "93", 2024);
    Match.Team country = SeasonAwards.team(d.catalog, League.EURO, "164", 2024);
    Match.Player player =
        new Match.Player("11", "Test Player", "Player", "7", "F", "", new String[0]);
    Directory.Entry entry = new Directory.Entry(League.LIGA, team, player);
    entry.bio = Archive.bio(Archive.json(TestData.bytes("bio-312146")), League.EURO, d.catalog);
    Archive.Award cup = new Archive.Award("Cup", "2023/24", "Ath Bilbao", League.COPA.key);
    Archive.Award nation = new Archive.Award("Winner", "2024", "Spain", League.EURO.key);
    check(
        CareerVisuals.side(d, entry, cup).equals(team.name(d.english))
            && CareerVisuals.side(d, entry, nation).equals(country.name(d.english)),
        "career and honour identities match");
    check(
        CareerVisuals.honourTeam(
                d.catalog,
                entry,
                new Archive.Award("Winner", "2018", "Ath Bilbao", League.COPA.key))
            == null,
        "no unverified affiliation before a stint");
    check(
        CareerVisuals.honourTeam(
                d.catalog,
                entry,
                new Archive.Award("Winner", "2024", "Ath Bilbao", League.EURO.key))
            == null,
        "club cannot represent a national team");
    Directory.Entry nba =
        new Directory.Entry(
            League.NBA, SeasonAwards.team(d.catalog, League.NBA, "4", 1995), player);
    check(CareerVisuals.basis(d, nba).equals(d.tr("场均", "Per game")), "season is not a total");
    Archive.Season row =
        new Archive.Season(
            1995,
            "1994/95",
            "Chicago Bulls",
            "芝加哥公牛",
            "nba",
            new String[] {"10", "31.2", "19.8", "5.4", "3.1", "1.2", "0.9", "47.3"});
    nba.cumulative.add(row);
    nba.totals = true;
    check(CareerVisuals.basis(d, nba).equals(d.tr("累计", "Totals")), "cumulative basis");
    render(
        CareerVisuals.split(
            "1994/95",
            CareerVisuals.basis(d, nba),
            null,
            RecordPainter.labels(d, nba),
            null,
            true));
    check(surface.labels.contains("–"), "missing fields are not zeros");
    render(CareerVisuals.awardYear("2023/24", team.name(d.english), team));
    render(
        CareerVisuals.split(
            "Miami Heat",
            "1994-11-01 – 1994-12-20",
            nba.team,
            RecordPainter.labels(d, nba),
            row,
            false));
    check(surface.labels.contains("1994-11-01–12-20"), "both split dates fit");
    surface.beginFrame(false);
    surface.labels.clear();
    Subject target = new Subject(League.NBA, nba.team, player);
    check(
        PlayerVisuals.targetAside(target, "PTS 30", 15).draw(new DeckPainter(surface, d, 0)),
        "goal preview");
    surface.textBounds.check(344, 924);
    check(surface.labels.contains(nba.team.name(d.english)), "localized goal preview");
  }

  private void early() {
    d.browse.enter(League.NBA);
    d.browse.chooseSeason(1965);
    d.data.table(1);
    Rankings table = EarlyBasketball.load(d.catalog, Metric.PTS, 1965);
    d.browse.replaceRanking(d, table, 700);
    Row wilt = table.pages.get(0).rows.get(0);
    check(wilt.player.equals("Wilt Chamberlain") && wilt.team.id.contains("+"), "1965 fixture");
    surface.beginFrame(false);
    surface.crests.clear();
    surface.labels.clear();
    check(
        RankVisuals.shared(new DeckPainter(surface, d, 0), wilt.team, 780, 200, 370),
        "combined row");
    check(
        surface.crests.size() >= 2 && surface.labels.contains(d.tr("2 队合计", "2 teams combined")),
        "both period crests and combined basis");
    Subject player = new Subject(League.NBA, wilt.team, wilt.athlete);
    check(LeaderHistory.open(d, player, wilt, false, 700), "multiple-team drilldown");
    check(
        d.menu.items.size() == 3
            && d.menu.items.get(1).team != null
            && d.menu.items.get(2).team != null
            && !d.menu.items.get(1).team.id.equals(d.menu.items.get(2).team.id),
        "individual club IDs");
    d.menu.close();
    boolean checked = false;
    for (String[] record : EarlyBasketball.records(d.catalog, 1965)) {
      if (!record[2].startsWith("@nba")) continue;
      Match.Player who = new Match.Player(record[2], record[0], "", "", "", "", new String[0]);
      check(EarlyBasketball.card(d, who, 1965, false, 700), "local archive opens");
      check(d.menu.readOnly && d.menu.items.size() == 6, "all five recorded and absent metrics");
      for (QuickMenu.Choice item : d.menu.items) render(item.visual);
      check(
          surface.labels.contains(d.tr("该赛季未记录", "Not recorded for this season")),
          "no fabricated blocks in 1965");
      d.menu.close();
      checked = true;
      break;
    }
    check(checked, "local fixture");
  }

  private void subtitles() throws Exception {
    Subject hit = new CenterScenarios(new TestData()).search().people.get(0);
    check(
        hit.team.zh.equals("丹佛掘金")
            && hit.team.en.equals("Denver Nuggets")
            && hit.player.en.equals("Jamal Murray"),
        "bilingual NBA search team subtitle");
    check(
        hit.team.id.isEmpty() && hit.team.logo.isEmpty() && hit.team.abbr.isEmpty(),
        "name alone never binds a team identity");
    for (String label :
        new String[] {
          "",
          "Nuggets",
          "Denver",
          "DEN",
          "DenverNuggets",
          "Denver Nuggets U19",
          "Seattle SuperSonics"
        }) check(label.equals(d.catalog.get("nba.", 1, label)), "no partial match " + label);
    String full = "Denver Nuggets";
    for (String key : new String[] {"soccer.", "nba.9999", "wnba."})
      check(full.equals(d.catalog.get(key, 1, full)), "no cross-scope inference " + key);
    check(
        d.catalog.get("nba.", 1, null) == null && d.catalog.get("nba.", 2, full).equals(full),
        "null and original English retained");
    String rows = "nba.1\t甲队\tExample Team\nnba.2\t乙队\texample team\nnba.3\t甲队\tExample Team\n";
    Catalog ambiguous = new Catalog(new java.io.ByteArrayInputStream(rows.getBytes("UTF-8")));
    check("Example Team".equals(ambiguous.get("nba.", 1, "Example Team")), "conflicting labels");
  }

  int run(DesktopSurface canvas) throws Exception {
    d = new Deck(new Boards());
    d.catalog = TestData.catalog();
    surface = canvas;
    subtitles();
    for (boolean en : new boolean[] {true, false}) {
      d.english = en;
      d.appearance = en ? 2 : 1;
      for (boolean large : new boolean[] {true, false}) {
        d.browse.large = large;
        standings();
        knockout();
      }
      career();
      early();
    }
    return checks;
  }
}
