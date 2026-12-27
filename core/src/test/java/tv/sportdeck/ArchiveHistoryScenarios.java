package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Rankings.*;

import java.util.*;
import org.json.*;

/**
 * Exercise the same award, roster and career return paths as the TV, without opening the network.
 */
final class ArchiveHistoryScenarios extends ArchiveBetaScenarios {
  ArchiveHistoryScenarios(TestData f, DesktopSurface surface) {
    super(f, surface);
  }

  private Row standing(int rank, int club, int games, int points, String zone, String note) {
    Match.Team t = Subject.team("" + club, "Test " + club, "球队 " + club, "", "");
    Row r = new Row(rank, t, "", new String[] {"" + games, "", "", "", "", "", "", "" + points});
    r.note = note;
    r.zone = zone;
    return r;
  }

  private Rankings table(int edition, int rank) {
    List<Row> rows =
        Arrays.asList(
            standing(1, 1, 30, 60, "UCL", "UEFA Champions League"),
            standing(2, 2, 29, 60, "UCL", "Source order"),
            standing(rank, 3, 30, 49, "", "-3 points deduction"),
            standing(4, 4, 30, 39, "", ""),
            standing(5, 5, 28, 38, "REL", "Relegation"));
    List<Page> pages = new ArrayList<>();
    Rankings.paginate(pages, "A", rows);
    return new Rankings(League.PREMIER, Metric.TABLE, "2023/24", pages, edition);
  }

  private void cutoffs() {
    b.enter(League.PREMIER);
    b.chooseSeason(2024);
    d.data.table(0);
    b.replaceRanking(d, table(2024, 4), f.now);
    b.replaceRanking(d, table(2024, 3), f.now);
    keys(DOWN, RIGHT);
    check(
        d.menu.items.get(1).value.contains(d.tr("同分", "Level"))
            && d.menu.items.get(1).detail.contains(d.tr("少赛", "in hand")),
        "tied with a game in hand");
    check(
        d.menu.items.get(2).detail.contains(d.tr("扣除 3 分", "-3 points deduction"))
            && d.menu.items.get(2).detail.contains("#4 → #3"),
        "reported deduction, previous snapshot");
    check(
        d.menu.items.stream().anyMatch(i -> i.detail.contains(d.tr("降级", "Relegation"))),
        "both sides of a distant zone cutoff");
    draw();
    keys(BACK, BACK);
    b.chooseSeason(2025);
    b.replaceRanking(d, table(2025, 4), f.now);
    check(d.data.ranks.previous(d.rankingRows().get(2), "A") == null, "no prior-season movement");
  }

  private void choose(String label) {
    for (int i = 0; i < d.menu.items.size(); i++)
      if (d.menu.items.get(i).label.equals(label)) {
        d.menu.cursor = i;
        keys(OK);
        return;
      }
    throw new AssertionError("Missing action " + label);
  }

  private Match.Player player(String id) {
    return new Match.Player(id, "Test Player " + id, "Player", "3", "G", "", new String[0]);
  }

  private Archive.Roster roster(int year) {
    Archive.Roster result = new Archive.Roster();
    result.year = year;
    result.record = "";
    result.players.add(player("999901"));
    result.players.add(player("999902"));
    return result;
  }

  private Directory.Entry visit(String id, int year) {
    Match.Team club = SeasonAwards.team(d.catalog, League.NBA, id, year);
    ProfilePeriod.visit(d, new Subject(League.NBA, club, null), year);
    return d.directory.current;
  }

  private void seasons() throws Exception {
    b.enter(League.NBA);
    b.chooseSeason(1995);
    Directory.Entry heat = visit("14", 1995);
    heat.roster = roster(1995);
    keys(LEFT, DOWN, OK);
    Directory.Entry e = d.directory.current;
    check(e.careerYear == 1995 && e.athlete.id.equals("999902"), "roster selection carries season");
    e.bio = new Archive.Bio();
    List<CareerTeams.Stint> teams = e.bio.spells(Archive.Side.CLUB);
    teams.add(
        new CareerTeams.Stint(
            SeasonAwards.team(d.catalog, League.NBA, "4", 1999), "1998-2000", League.NBA));
    teams.add(new CareerTeams.Stint(heat.team, "1992-1997", League.NBA));
    e.awards.add(new Archive.Award("Past", "1995", "", ""));
    e.awards.add(new Archive.Award("Future", "2001", "", ""));
    e.awards.add(new Archive.Award("Unknown", "", "", ""));
    Profile p =
        Profile.parse(
            "{athlete:{id:999902,displayDOB:'01/01/1970'}}".getBytes("UTF-8"), "999902", d.catalog);
    d.profileCache.put(e.key, p);
    keys(UP, OK);
    check(
        e.through
            && e.shownBio().rows() == 1
            && e.shownBio().spells(Archive.Side.CLUB).get(0).end == 1995,
        "future stint and end date removed");
    check(ProfilePeriod.age(d, e, p).contains("25"), "age at cutoff");
    draw();
    keys(LEFT);
    check(
        e.honours.total() == 1 && e.honours.rows().get(0).get(0).title.equals("Past"),
        "no undated or future awards");
    draw();
    keys(RIGHT, UP);
    choose(d.tr("未标年份的荣誉", "Undated honours"));
    check(
        d.menu.items.size() == 1 && d.menu.items.get(0).label.equals("Unknown"),
        "undated separate");
    keys(BACK, DOWN, OK);
    choose(d.tr("当季队友", "Season teammates"));
    keys(OK);
    Directory.Entry peers = d.directory.current;
    check(
        peers.squadEdition == 1995 && peers.team.id.equals(heat.team.id) && peers.tab == 3,
        "stint and year retained");
    peers.roster = roster(1996);
    check(peers.squad().isEmpty(), "roster from another year rejected");
    peers.roster = roster(1995);
    peers.roster.players.remove(1);
    check(
        peers.squad().isEmpty(), "do not claim a teammate relationship without the source player");
    peers.roster = roster(1995);
    check(
        peers.squad().size() == 1
            && TeamPeers.note(d, peers).equals(d.tr("同季队友", "Same season roster")),
        "same season is not proof of playing together");
    draw();
    Match carried =
        new Match(
            League.NBA,
            "archive-only",
            f.now,
            Match.State.FINAL,
            "",
            "",
            4,
            teamScore("4", "Chicago", 81),
            teamScore("14", "Miami", 90),
            "",
            "",
            "",
            "",
            new GameInfo(1995, "regular-season", 0, -1, -1, "", ""));
    Match.Detail box = new Match.Detail(carried.key, f.now);
    d.held = carried;
    d.boards.put(box);
    for (String id : new String[] {"999901", "999902"})
      box.sides[1].players.add(
          new Match.Player(
              id,
              "Test",
              "Test",
              "",
              "",
              "",
              new String[] {"", "", "", "", "", "", id.equals("999902") ? "0" : "30"}));
    check(
        TeamPeers.note(d, peers).equals(d.tr("同季队友", "Same season roster")),
        "zero minutes do not qualify");
    box.sides[1].players.get(1).stats[6] = "11";
    check(TeamPeers.note(d, peers).contains(" 1"), "two verified box lines in one final");
    d.held = null;
    keys(OK, UP);
    choose(d.tr("当季奖项", "Season awards"));
    check(d.menu.title.contains("1994/95"), "edition of nested team awards");
    keys(OK);
    Directory.Entry winner = d.directory.current;
    check(winner != peers && winner.squadEdition == 1995, "champion in the same season");
    keys(UP);
    choose(d.tr("当季对阵", "Season draw"));
    check(
        d.studio.screen.view == Studio.View.BRACKET
            && d.studio.screen.year == 1995
            && d.studio.screen.league == League.NBA,
        "same league draw");
    keys(BACK, BACK, BACK, BACK);
    check(
        d.directory.current == e && e.through && e.career.active(),
        "restore initial player and stint");
    keys(BACK, UP, OK);
    check(
        !e.through
            && e.shownBio().rows() == 2
            && e.honours.total() == 3
            && ProfilePeriod.age(d, e, p).contains("30"),
        "full career restored together");
    keys(UP);
    choose(d.tr("打开最新档案", "Open latest profile"));
    check(
        d.directory.current != e && d.directory.current.careerYear == 0,
        "latest profile is an explicit separate visit");
    keys(BACK);
    check(d.directory.current == e && e.careerYear == 1995, "restore selected year after latest");
    keys(BACK);
    check(
        d.directory.current == heat && heat.cursor[3] == 1 && heat.squadEdition == 1995,
        "return to original team, edition and athlete");
    keys(BACK);
  }

  private void names() {
    for (String id : new String[] {"3", "30", "30"}) {
      int year = id.equals("3") ? 1995 : b.season == 2010 ? 2017 : 2010;
      b.chooseSeason(year);
      Directory.Entry e = visit(id, year);
      keys(UP, OK);
      check(
          d.menu.items.stream().noneMatch(i -> i.value.contains("ESPN #"))
              && d.menu.items.stream()
                  .filter(i -> i.team != null)
                  .allMatch(i -> i.team.id.equals(id)),
          "team history scoped to source identity");
      QuickMenu.Choice item = d.menu.items.stream().filter(i -> i.current).findFirst().get();
      check(
          item.team.en.contains(year == 2010 ? "Bobcats" : "Hornets")
              && item.team.id.equals(e.team.id),
          "correct Charlotte era " + year);
      draw();
      keys(BACK, BACK);
    }
  }

  private Match.Team teamScore(String id, String name, int score) {
    return new Match.Team(
        id,
        name,
        name,
        name,
        "",
        "",
        "",
        0,
        score,
        -1,
        Collections.emptyList(),
        Collections.emptyMap());
  }

  private void titles() {
    Directory.Entry bulls = visit("4", 1998);
    for (int year : new int[] {1991, 1992, 1993, 1996, 1997, 1998})
      bulls.awards.add(new Archive.Award("", "" + year, "", "nba"));
    keys(RIGHT, RIGHT, OK);
    draw();
    check(
        surface.labels.contains("1994")
            && surface.labels.contains("1995")
            && surface.labels.contains("1998"),
        "unwon years retained between title runs");
    keys(DOWN, OK);
    check(
        d.menu.items.size() == 6 && d.menu.items.get(0).value.equals(d.tr("夺冠回顾", "Title history")),
        "edition links on six verified titles");
    keys(OK);
    Studio ui = d.studio;
    Studio.Screen title = ui.screen;
    check(title.view == Studio.View.TITLE_PATH && title.year == 1998, "selected year of trophy");
    title.data = new Explorer.Data();
    ui.rebuild();
    check(ui.rows.size() == 1 && ui.rows.get(0).select == null, "no unsupported destinations");
    title.data = new Explorer.Data();
    title.data.games.add(
        new Match(
            League.NBA,
            "br-test",
            897782400000L,
            Match.State.FINAL,
            "",
            "",
            4,
            teamScore("26", "Utah", 86),
            teamScore("4", "Chicago", 87),
            "",
            "",
            "",
            "",
            new GameInfo(1998, "nba-finals", 0, 2, 4, "4", "")));
    title.data.people.add(new Subject(League.NBA, bulls.team, player("999901")));
    ui.rebuild();
    check(ui.rows.size() == 3 && ui.rows.get(0).note.contains("Utah"), "final, route and roster");
    draw();
    keys(OK);
    check(
        ui.screen.bracket.mode == BracketView.GAMES
            && ui.rows.stream().noneMatch(row -> row.icon == Icon.PLAY)
            && ui.rows.stream().anyMatch(row -> row.game != null && row.select == null),
        "no video on score-only games");
    keys(BACK, DOWN, DOWN, OK);
    check(
        d.directory.current.squadEdition == 1998 && d.directory.current.squad().size() == 1,
        "verified title roster");
    keys(BACK, BACK);
    check(
        d.directory.current == bulls
            && bulls.honours.active
            && bulls.honours.rows().get(bulls.cursor[2]).get(0).years.equals("1998"),
        "return to same trophy");
    keys(BACK, BACK);
  }

  private List<Archive.Season> transfer(boolean supplied, boolean attempts) throws Exception {
    String joined = supplied ? ",{teamSlug:'TOT',season:{year:1995},stats:[10,20.1,49.0]}" : "";
    String totals = supplied ? ",{teamSlug:'TOT',season:{year:1995},stats:[201,6,12]}" : "";
    JSONObject input =
        new JSONObject(
            "{categories:[{name:averages,labels:[GP,PTS,'FG%'],statistics:["
                + "{teamId:14,teamSlug:'heat',season:{year:1995},stats:[2,15,100],"
                + " startDate:'1994-11-01T00:00Z',endDate:'1994-12-20'},"
                + "{teamId:4,teamSlug:'bulls',season:{year:1995},stats:[8,20,33.3],"
                + " startDate:'1995-02-31',endDate:'1995-06-14'}"
                + joined
                + "]},"
                + "{name:totals,labels:[PTS,FGM,FGA],statistics:["
                + "{teamId:4,teamSlug:'bulls',season:{year:1995},stats:[171,3,9]},"
                + "{teamId:14,teamSlug:'heat',season:{year:1995},stats:[30,3,"
                + (attempts ? "3" : "null")
                + "]}"
                + totals
                + "]}]}");
    return Archive.career(input, League.NBA, d.catalog);
  }

  private void transfers() throws Exception {
    for (boolean combined : new boolean[] {false, true}) {
      List<Archive.Season> data = transfer(combined, true);
      Archive.Season summary = data.get(0);
      check(
          data.size() == 1 && summary.parts.size() == 2 && summary.combined,
          "one season and two splits");
      check(
          "201".equals(summary.cumulative.values[2]) && "50.0".equals(summary.values[7]),
          "component weighting, no double counting");
      check(
          summary.parts.get(0).period.contains("1994-11-01")
              && summary.parts.get(1).period.isEmpty(),
          "validate transfer dates");
    }
    Archive.Season absent = transfer(false, false).get(0);
    check("–".equals(absent.values[7]), "missing attempts leave rate unavailable");
    JSONObject soccer =
        new JSONObject(
            "{categories:[{labels:[STRT,G],statistics:["
                + "{teamId:359,teamSlug:'a',leagueSlug:'eng.1',season:{year:2022},stats:[8,8]},"
                + "{teamId:360,teamSlug:'b',leagueSlug:'eng.1',season:{year:2022},stats:[6,3]},"
                + "{teamId:202,teamSlug:'c',leagueSlug:'fifa.world',season:{year:2022},stats:[3,1]}]}]}");
    List<Archive.Season> football = Archive.career(soccer, League.PREMIER, d.catalog);
    check(
        football.size() == 2
            && football.get(0).values[1].equals("11")
            && football.get(1).values[1].equals("1")
            && football.get(1).side == Archive.Side.NATIONAL,
        "club and international split");
    ProfilePeriod.visit(
        d,
        new Subject(
            League.NBA, SeasonAwards.team(d.catalog, League.NBA, "14", 1995), player("999992")),
        1995);
    Directory.Entry e = d.directory.current;
    e.loadCareer(transfer(true, true));
    keys(UP, OK, RIGHT, OK, OK);
    check(
        e.totals && e.careerStats()[2].equals("201"),
        "through-year totals count the aggregate once");
    draw();
    keys(OK);
    choose(d.tr("季中转队 · 分队明细", "Mid-season moves · Team splits"));
    keys(OK);
    check(
        d.menu.items.size() == 3
            && d.menu.items.get(0).detail.contains("201")
            && d.menu.items.get(1).detail.contains("30")
            && d.menu.items.get(2).detail.contains("171"),
        "splits follow cumulative basis");
    draw();
    keys(BACK, BACK);
  }

  @Override
  int run() throws Exception {
    cutoffs();
    for (boolean en : new boolean[] {false, true}) {
      d.english = en;
      d.appearance = en ? 1 : 2;
      seasons();
      names();
      titles();
      transfers();
    }
    return checks;
  }
}
