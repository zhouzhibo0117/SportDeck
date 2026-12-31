package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.League.*;
import static tv.sportdeck.Rankings.*;

import java.util.*;
import org.json.*;

final class StatScopeScenarios {
  private final TestData sample = new TestData();
  private final Deck d = sample.deck;
  private final Browse b = d.browse;
  private final DesktopSurface s;
  private int checks;

  StatScopeScenarios(DesktopSurface surface) throws Exception {
    s = surface;
  }

  private void check(boolean good, String reason) {
    if (!good) throw new AssertionError(reason);
    checks++;
  }

  private void press(Deck.Key... keys) {
    for (Deck.Key k : keys) check(d.input(k, sample.now), "exit on " + k);
  }

  private void frame() {
    s.labels.clear();
    s.requested.clear();
    new DeckPainter(s, d, sample.now + 500).draw();
    check(s.focusCount == 1 && s.balanced(), "focus and clipping");
    s.textBounds.check(165, 953);
  }

  private Rankings leaders() {
    List<Row> rows = new ArrayList<>();
    Match.Team team = Subject.team("17", "Brooklyn Nets", "布鲁克林篮网", "BKN", "");
    for (int i = 1; i <= 12; i++) {
      String name = i == 1 ? "A very long basketball player name" : "Athlete " + i;
      Match.Player player =
          sample.names.player(NBA, "" + (60000 + i), name, name, "", "", "", new String[0]);
      String[] cells =
          b.totals
              ? new String[] {"57", "" + (1600 - i), "501", "206", "49", "14"}
              : new String[] {"57", "" + (30 - i) + ".2", "8.8", "3.6", "0.9", "0.2"};
      Match.Team club =
          i == 2 ? Subject.team("16", "Minnesota Timberwolves", "明尼苏达森林狼", "MIN", "") : team;
      rows.add(new Row(i, club, name, cells, player));
    }
    List<Page> pages = new ArrayList<>();
    Rankings.paginate(pages, "", rows);
    return new Rankings(NBA, b.metric(), "2022/23", pages, b.season);
  }

  private void visible() {
    frame();
    check(
        s.labels.contains(d.tr("明尼苏达森林狼", "Minnesota Timberwolves")),
        "single full team name on the player baseline");
    check(s.requested.contains(sample.names.portrait(NBA, "60001")), "visible headshot");
    check(!s.requested.contains(sample.names.portrait(NBA, "60009")), "no offscreen headshot");
    if (d.data.view == DataHub.TABLE && d.pick >= 0) {
      check(s.labels.contains(b.basis(d.english))
              && !s.labels.contains(b.totals ? d.tr("场均", "Per game") : d.tr("累计", "Totals"))
              && s.labels.contains(d.tr("返回榜单筛选", "Ranking controls")),
          "Only the active basis while reading players");
    } else {
      check(s.labels.contains(d.tr("场均", "Per game")) && s.labels.contains(d.tr("累计", "Totals")),
          "Both mode controls in filters");
    }
  }

  private void remote() throws Exception {
    d.page = Deck.Page.RANKINGS;
    d.navigation = false;
    d.effects = 1;
    b.enter(NBA);
    b.chooseSeason(2023);
    d.data.enter();
    d.data.cursor = DataHub.PEOPLE;
    press(OK);
    b.replaceRanking(d, leaders(), sample.now);
    for (boolean en : new boolean[] {false, true}) {
      d.english = en;
      d.appearance = en ? 1 : 2;
      b.large = en;
      visible();
      press(UP, RIGHT);
      check(d.data.header == 2, "basis next to category");
      press(OK);
      check(
          b.ranking == null && b.metric() == Metric.PTS_TOTAL && d.data.index.list().isEmpty(),
          "drop previous basis");
      b.replaceRanking(d, leaders(), sample.now);
      visible();
      check(s.labels.contains("1599") && !s.labels.contains("29.2"), "unrounded total");
      check(d.data.index.list().get(0).label(d).contains(b.basis(en)), "spoken mode");
      press(DOWN, OK);
      Directory.Entry e = d.directory.current;
      check(e.careerYear == 2023 && e.totals, "carry season and basis");
      frame();
      check(
          s.labels.contains("1599") && !s.labels.contains("29.2"),
          "overview repeats selected ranking");
      e.loadCareer(seasons());
      e.tab = 1;
      frame();
      check(
          s.labels.contains("1366")
              && s.labels.contains("3500")
              && s.labels.contains(d.tr("生涯累计", "Career totals")),
          "totals and career");
      press(OK, OK);
      frame();
      check(
          !e.totals
              && s.labels.contains("29.1")
              && s.labels.contains(d.tr("生涯场均", "Career averages")),
          "switch per game");
      press(OK, OK, OK, DOWN, OK, DOWN, DOWN, OK);
      check(
          e.trend == 2 && e.records().get(e.point).values[2].equals("1366"), "trend follows units");
      frame();
      press(BACK, BACK);
      check(b.totals && d.data.view == DataHub.PLAYERS, "restore basis in list");
      press(UP, RIGHT, OK, DOWN);
      b.replaceRanking(d, leaders(), sample.now);
    }
    press(BACK, LEFT, LEFT);
    check(
        b.metric() == Metric.PTS && b.focus == Browse.Focus.OPTIONS && d.data.view == DataHub.TABLE,
        "points tab");
    for (boolean large : new boolean[] {false, true}) {
      d.english = true;
      b.large = large;
      b.replaceRanking(d, leaders(), sample.now);
      visible();
      press(OK);
      check(b.metric() == Metric.PTS_TOTAL && b.ranking == null, "rank pivot");
      b.replaceRanking(d, leaders(), sample.now);
      visible();
      press(DOWN);
      check(d.pick == 0, "enter ranked rows");
      visible();
      press(BACK, RIGHT);
      check(b.metric() == Metric.REB_TOTAL && b.season == 2023, "basis follows metric");
      Browse saved = new Browse();
      saved.copyFrom(b);
      check(saved.metric() == Metric.REB_TOTAL && saved.season == 2023, "saved basis");
      press(LEFT, OK);
      check(b.metric() == Metric.PTS, "switch back");
    }
    b.enter(PREMIER);
    b.totals = true;
    b.metricIndex = 1;
    check(b.metric() == Metric.GOALS && !b.nbaPlayers(), "no per-game mode on football goals");
  }

  private JSONObject data() throws JSONException {
    return new JSONObject(
        "{categories:[{name:averages,labels:[GP,GS,MIN,PTS],totals:[130,128,32,26.9],statistics:["
            + "{teamId:17,teamSlug:nets,season:{year:2023},stats:[39,39,34,29]},"
            + "{teamId:21,teamSlug:suns,season:{year:2023},stats:[8,8,33,28]},"
            + "{teamSlug:'2022-23 Totals',season:{year:2023},stats:[47,47,35.6,29.1]},"
            + "{teamId:21,teamSlug:suns,season:{year:2024},stats:[75,74,34,26.1]},"
            + "{teamId:21,teamSlug:suns,season:{year:2025},stats:[8,7,34,21.9]}]},"
            + "{name:totals,labels:[REB,PTS,AST,'FG%'],totals:[522,'3,500',700,50.2],statistics:["
            + "{teamId:21,teamSlug:suns,season:{year:2024},stats:[200,1959,300,49.8]},"
            + "{teamId:18,teamSlug:suns,season:{year:2025},stats:[9,175,165,51.4]},"
            + "{teamSlug:'2022-23 Totals',season:{year:2023},stats:[313,1366,235,56.0]}]}]}");
  }

  private List<Archive.Season> seasons() throws Exception {
    List<Archive.Season> rows = Archive.career(data(), NBA, sample.names);
    check(
        rows.size() == 3 && rows.get(2).team.equals("Multiple teams"), "one row per traded season");
    check(
        rows.get(0).cumulative == null && rows.get(1).cumulative.values[2].equals("1959"),
        "season and team ID joins");
    check(
        rows.get(2).cumulative.values[2].equals("1366")
            && rows.get(2).cumulative.values[5].equals("–"),
        "no rounding or filling missing steals");
    check(rows.get(0).careerTotals[2].equals("3500"), "provider career summary");
    return rows;
  }

  private void teams() throws Exception {
    Map<String, Double> stats = new HashMap<>();
    stats.put("avgPointsFor", 91.8);
    stats.put("avgPointsAgainst", 89.3);
    check(TeamScoring.counts(stats, 66) == null, "no estimate for team points");
    stats.put("pointsFor", 6062.0);
    stats.put("pointsAgainst", 5896.0);
    String[] scores = TeamScoring.counts(stats, 66);
    check(
        scores != null && scores[0].equals("6062") && scores[1].equals("5896"),
        "exact team totals");
    check(TeamScoring.counts(stats, 82) == null, "wrong game denominator");
    d.data.enter();
    b.enter(NBA);
    b.totals = false;
    b.chooseSeason(2012);
    d.data.cursor = DataHub.CLUBS;
    press(OK);
    Match.Team team = Subject.team("2", "Boston Celtics", "波士顿凯尔特人", "BOS", "");
    Row r =
        new Row(4, team, "", new String[] {"39", "27", ".591", "11", "91.8", "89.3", "W1", "6-4"});
    r.scoring = scores;
    b.replaceRanking(
        d,
        new Rankings(
            NBA,
            Metric.TABLE,
            "2011/12",
            Collections.singletonList(new Page("Eastern Conference", Collections.singletonList(r))),
            2012),
        sample.now);
    frame();
    check(s.labels.contains("91.8"), "team per-game points");
    press(UP, RIGHT, RIGHT, OK);
    frame();
    check(s.labels.contains("6062") && !s.labels.contains("91.8"), "team toggle");
    press(DOWN, OK);
    Directory.Entry e = d.directory.current;
    e.tab = 1;
    e.addSeason(
        TeamScoring.attach(
            new Archive.Season(
                2012,
                "2011/12",
                "",
                "",
                "nba",
                new String[] {"66", "39", "27", "91.8", "89.3", "4"}),
            scores));
    frame();
    check(
        e.totals && s.labels.contains("5896") && !s.labels.contains("89.3"),
        "profile echoes exact count");
    press(OK);
    int swap = -1;
    for (int i = 0; i < d.menu.items.size(); i++)
      if (d.menu.items.get(i).label.equals(d.tr("切换到场均", "Show per game"))) swap = i;
    check(swap >= 0, "team stat menu");
    d.menu.choose(swap);
    frame();
    check(
        s.labels.contains("91.8") && !s.labels.contains("6062"),
        "team profile retains season on switch");
    press(BACK, BACK);
    check(b.totals && d.data.cursor == DataHub.CLUBS, "team totals selected on collapse");
    if (b.large) press(DOWN, LEFT);
    frame();
    check(s.labels.contains("6062") && s.labels.contains("5896"), "total columns survive collapse");
    check(
        new SpokenControls(d, sample.now)
            .items.stream()
                .anyMatch(
                    i ->
                        i.identity.startsWith("rank/")
                            && i.text.contains("6062")
                            && !i.text.contains("91.8")),
        "announce the displayed team totals");
  }

  int run() throws Exception {
    remote();
    teams();
    d.page = Deck.Page.SCHEDULE;
    d.filter = EURO.position() + 1;
    d.filterFocus = true;
    d.timeline.period = GamePeriod.date("19680605");
    d.timeline.received = sample.now;
    d.timeline.bar = -1;
    check(d.timeline.archiveYear() == 1968, "civil score archive on empty dates");
    press(OK);
    check(
        d.studio.screen != null
            && d.studio.screen.year == 1968
            && d.studio.screen.bracket.mode == BracketView.ROUNDS,
        "go to timed archive alternative");
    press(BACK);
    check(
        d.page == Deck.Page.SCHEDULE && d.timeline.period.key.equals("19680605"),
        "return from historical archive preserves date");
    JSONObject post = data();
    post.put("filters", new JSONArray("[{name:seasontype,value:'3'}]"));
    check(
        Archive.career(post, NBA, sample.names).isEmpty(),
        "postseason cannot enter regular-season table");
    JSONObject missing = data();
    missing.getJSONArray("categories").remove(1);
    List<Archive.Season> rows = Archive.career(missing, NBA, sample.names);
    check(
        rows.get(0).careerTotals == null && rows.get(2).cumulative == null,
        "do not estimate from rounded averages");
    return checks;
  }
}
