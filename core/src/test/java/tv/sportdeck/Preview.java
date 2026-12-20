package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

public final class Preview {
  private final TestData data;
  private final DesktopSurface surface;
  private final Deck d;

  Preview() throws Exception {
    data = new TestData();
    d = data.deck;
    surface = new DesktopSurface();
  }

  void show(String name, Deck.Key... input) throws Exception {
    for (Deck.Key key : input) d.input(key, data.now);
    surface.requested.clear();
    new DeckPainter(surface, d, data.now).draw();
    File folder = new File("dist/preview");
    folder.mkdirs();
    ImageIO.write(surface.frame, "png", new File(folder, name + ".png"));
    System.out.println(name + "  " + surface.requested.size() + " visible image URLs");
  }

  private void rankings(
      String file, League league, Rankings.Metric metric, String fixture, int page)
      throws Exception {
    d.page = Deck.Page.RANKINGS;
    Browse b = d.browse;
    b.enter(league, data.now, false);
    b.metricIndex = Rankings.Metric.forLeague(league).indexOf(metric);
    b.ranking = new RankingParser(data.names).parse(league, metric, TestData.bytes(fixture));
    b.page = page;
    b.focus = Browse.Focus.OPTIONS;
    b.received = data.now;
    show(file);
  }

  private void additions() throws Exception {
    d.input(UP, data.now);
    d.input(RIGHT, data.now);
    d.input(RIGHT, data.now);
    d.input(OK, data.now);
    for (int i = d.browse.league.position(); i > League.PREMIER.position(); i--)
      d.input(UP, data.now);
    List<Match> games =
        new ArrayList<>(data.feed.parse(League.PREMIER, TestData.bytes("results-eng")));
    games.removeIf(m -> !d.browse.week.contains(m));
    games.sort((a, b) -> Long.compare(b.start, a.start));
    d.browse.publish(games, data.now);
    show("13-results", RIGHT, DOWN);
    rankings("14-pl-table", League.PREMIER, Rankings.Metric.TABLE, "standings-eng", 0);
    show("14a-club-city", DOWN, OK);
    FooterNote.Timeline timeline = new FooterNote.Timeline();
    timeline.bind(surface.note, 0);
    surface.noteAlpha = timeline.opacity(1125, true);
    show("14b-caption-fading");
    surface.noteAlpha = timeline.opacity(1250, true);
    show("14c-club-map");
    surface.noteAlpha = 255;
    d.input(BACK, data.now);
    rankings("15-pl-leaders", League.PREMIER, Rankings.Metric.GOALS, "leaders-eng", 0);
    rankings("16-nba-east", League.NBA, Rankings.Metric.TABLE, "standings-nba", 0);
    rankings("17-nba-scoring", League.NBA, Rankings.Metric.PTS, "leaders-nba", 0);
    show("17a-player-city", DOWN, OK);
    d.input(BACK, data.now);
    d.appearance = 1;
    d.english = true;
    rankings("18-world-cup", League.WORLD, Rankings.Metric.TABLE, "standings-world", 0);
    d.input(BACK, data.now);
    d.input(BACK, data.now);
    d.input(BACK, data.now);
    data.choose("401910132");
    show("19-nba-team-stats", OK, LEFT);
    show("20-nba-box-score", DOWN, DOWN);
    d.input(BACK, data.now);
    d.english = false;
    d.appearance = 2;
    data.choose("401884700");
    show("21-football-team-stats", OK, LEFT);
    show("22-football-box-score", DOWN, DOWN);
    show("23-english-names", LEFT, LEFT);
    show("24-starting-xi", LEFT, DOWN);
    d.input(BACK, data.now);
    data.choose("401910132");
    show("25-long-player-name", OK, RIGHT, RIGHT);
    for (String id : new String[] {"3936299", "4278039"})
      d.profileCache.put(
          "nba." + id, Profile.parse(TestData.bytes("profile-" + id), id, data.names));
    show("26-profiles", OK);
    show("27-insights", BACK, RIGHT);
    show("28-honours", DOWN);
    d.input(BACK, data.now);
    data.choose("401884700");
    d.english = true;
    d.appearance = 1;
    show("29-football-analysis", OK, LEFT, LEFT);
    show("30-club-honours", DOWN);
    rankings("31-nations", League.NATIONS, Rankings.Metric.TABLE, "standings-nations", 1);
  }

  private void directory() throws Exception {
    data.choose("401884700");
    show("32-team-focus", OK, UP);
    d.boards.detailError = d.current().key;
    surface.noteAlpha = 0;
    show("32a-stats-delayed");
    d.boards.detailError = "";
    surface.noteAlpha = 255;
    d.input(OK, data.now);
    Directory.Entry club = d.directory.current;
    club.club = Archive.club(Archive.json(TestData.bytes("club-132")), club.league, club.team.id);
    club.roster =
        Archive.roster(Archive.json(TestData.bytes("roster-132")), "132", club.league, data.names);
    club.awards.addAll(data.feed.archive().titles(club.league, club.team.id));
    for (int y : new int[] {2025, 2024})
      club.history.add(
          Archive.record(
              Archive.json(TestData.bytes("season-bayern" + (y - 2000))),
              club.league,
              club.team.id,
              y));
    show("33-club-overview");
    show("34-club-seasons", RIGHT);
    show("35-club-awards", RIGHT);
    show("36-squad", RIGHT, DOWN, DOWN);
    d.profileCache.put(
        "soccer.323790", Profile.parse(TestData.bytes("profile-323790"), "323790", data.names));
    show("37-goalkeeper", OK);
    show("38-squad-return", BACK);
    show("39-box-pick", BACK, DOWN, LEFT, DOWN, DOWN, OK, DOWN);
    show("49-lineup-pick", BACK, RIGHT, RIGHT, DOWN, OK, RIGHT, DOWN);
    show("50-lineup-away", RIGHT);
    d.input(BACK, data.now);
    d.input(BACK, data.now);
    data.choose("401910132");
    for (Deck.Key k : new Deck.Key[] {OK, RIGHT, RIGHT, OK, RIGHT, OK}) d.input(k, data.now);
    Directory.Entry player = d.directory.current;
    d.profileCache.put(
        player.key,
        Profile.parse(TestData.bytes("profile-3936299"), player.athlete.id, data.names));
    player.bio =
        Archive.bio(Archive.json(TestData.bytes("bio-3936299")), player.league, data.names);
    player.awards.addAll(player.bio.awards);
    player.history.addAll(
        Archive.career(Archive.json(TestData.bytes("career-nba")), player.league, data.names));
    d.english = true;
    d.appearance = 1;
    show("40-nba-player");
    show("40a-team-history", RIGHT);
    show("41-nba-seasons", RIGHT);
    show("42-nba-awards", RIGHT);
    for (int i = 0; i < 3; i++) d.input(BACK, data.now);
    rankings("43-leaders", League.PREMIER, Rankings.Metric.GOALS, "leaders-eng", 0);
    show("44-rank-player", DOWN, OK);
    show("45-rank-team", RIGHT);
    d.input(BACK, data.now);
    d.english = false;
    d.appearance = 2;
    Match.Team team =
        new Match.Team(
            "164",
            "Spain",
            "西班牙",
            "Spain",
            "ESP",
            "https://a.espncdn.com/i/teamlogos/soccer/500/164.png",
            "",
            0xffbd3034,
            -1,
            -1,
            Collections.emptyList(),
            Collections.emptyMap());
    Match.Player nico =
        new Match.Player("312146", "Nico Williams", "Williams", "17", "F", "", new String[0]);
    d.directory.open(League.EURO, team, nico);
    player = d.directory.current;
    Profile profile = Profile.parse(TestData.bytes("profile-312146"), nico.id, data.names);
    d.profileCache.put(player.key, profile);
    Archive.Identity match =
        Archive.identify(Archive.json(TestData.bytes("photo-source")), profile, League.EURO);
    d.directory.identities.put(player.key, match);
    player.bio = Archive.bio(Archive.json(TestData.bytes("bio-312146")), League.EURO, data.names);
    player.awards.addAll(
        Archive.honours(Archive.json(TestData.bytes("player-titles")), match, League.EURO));
    for (String file : new String[] {"career-football", "career-euro"})
      player.history.addAll(
          Archive.career(Archive.json(TestData.bytes(file)), League.EURO, data.names));
    Collections.sort(player.history, (a, b) -> Integer.compare(b.year, a.year));
    show("46-football-profile");
    show("46a-club", RIGHT);
    show("46b-country", RIGHT);
    show("47-football-seasons", RIGHT);
    show("48-football-honours", RIGHT);
    d.directory.open(
        League.LIGA,
        Subject.team("83", "Barcelona", "巴塞罗那", "BAR", ""),
        new Match.Player("231828", "Rodri", "Rodri", "16", "M", "", new String[0]));
    Directory.Entry rodri = d.directory.current;
    PlayerHonours.merge(rodri, PlayerHonours.read(data.names, rodri.league, rodri.athlete.id));
    show("48a-medals", LEFT);
    show("48b-medals", DOWN);
    show("48c-timeline", OK, DOWN, OK);
  }

  private void center() throws Exception {
    CenterScenarios samples = new CenterScenarios(data);
    data.choose("401910132");
    Studio ui = d.studio;
    ui.root();
    show("51-game-center");
    d.english = true;
    d.appearance = 1;
    ui.rebuild();
    show("51a-center-en", UP);
    d.english = false;
    d.appearance = 2;
    ui.rebuild();
    show("52-wall-editor", DOWN, RIGHT, RIGHT, OK, OK, OK);
    ui.close();
    d.showWall();
    show("53-feature-wall");
    d.library.layout = 1;
    d.english = true;
    d.appearance = 1;
    show("54-two-games");
    d.mode = 0;
    data.choose("401910132");
    ui.root();
    ui.person(samples.search().people.get(0));
    ui.open(Studio.View.RECENT);
    ui.screen.data = samples.recent();
    ui.rebuild();
    show("55-player-focus");
    ui.close();
    ui.match(d.hero());
    show("56-scoring", OK, RIGHT);
    ui.close();
    d.english = false;
    d.appearance = 2;
    Match mls = samples.game("mls", League.MLS), ucl = samples.game("ucl", League.CHAMPIONS);
    ui.match(mls);
    show("57-shots", OK);
    ui.close();
    ui.match(ucl);
    show("58-penalties", OK, RIGHT);
    ui.close();
    ui.open(Studio.View.BRACKET);
    ui.screen.year = 2026;
    ui.screen.league = League.CHAMPIONS;
    ui.screen.data = new Explorer.Data();
    ui.screen.data.games.add(samples.game("semi", League.CHAMPIONS));
    ui.screen.data.games.add(ucl);
    ui.rebuild();
    show("59-bracket");
    ui.close();
    for (Match m :
        Arrays.asList(
            mls,
            samples.game("cup", League.CLUB_WORLD),
            samples.game("asia", League.ASIAN),
            samples.game("copa", League.AMERICAS))) ui.replay.toggle(m, data.boards.details(m));
    ui.open(Studio.View.PLAY);
    ui.replay.elapsed = 65 * 60000;
    show("60-parallel");
    d.appearance = 1;
    show("61-parallel-points", DOWN);
    ui.close();
    d.english = true;
    ui.root();
    ui.results("Arsenal");
    ui.screen.data = new Explorer.Data();
    ui.screen.data.people.add(samples.search().people.get(1));
    ui.rebuild();
    d.input(DOWN, data.now);
    show("62-search");
  }

  private void upgrade() throws Exception {
    data.choose("401884700");
    show("59-goal", OK, DOWN);
    d.extra = 0;
    show("60-pitch-focus", RIGHT, OK, RIGHT, DOWN);
    d.detailControls.revealAt = 0;
    show("61-pitch-name");
    d.input(BACK, data.now);
    d.input(BACK, data.now);
    data.choose("401910132");
    show("62-quarter", OK, NEXT);
    d.english = true;
    d.appearance = 1;
    show("63-shooting", LEFT, DOWN, DOWN, OK, RIGHT);
    show("64-basic", LEFT);
    d.input(BACK, data.now);
    d.input(BACK, data.now);
    surface.compact = true;
    show("65-compact-en");
    d.english = false;
    d.appearance = 2;
    show("66-compact-zh");
    d.options(Deck.Page.HOME_FILTER);
    d.home.cursor = HomeCompetitions.CLEAR;
    show("67-undo", OK);
    show("68-restored", OK);
    show("69-apply", BACK, MENU, RIGHT);
    d.input(BACK, data.now);
    data.choose("401884700");
    d.boards.put(
        new SummaryParser(data.names)
            .parse(d.hero(), TestData.bytes("detail-" + d.hero().id), data.now - 90000));
    d.boards.detailError = d.hero().key;
    show("70-delayed", OK);
    d.input(BACK, data.now);
    d.boards.detailError = "";
    d.options(Deck.Page.SETTINGS);
    d.row = 4;
    d.col = 0;
    show("71-live-reset", OK, DOWN, DOWN, OK);
    d.input(BACK, data.now);
    d.video.service.state.verified = data.now - 7200000;
    d.video.service.state.finish(null, false, data.now);
    show("72-last-check");
    d.english = true;
    show("73-compact-live");
    d.english = false;
    d.input(BACK, data.now);
    d.input(BACK, data.now);
    d.options(Deck.Page.HOME_LAYOUT);
    d.col = 2;
    show("74-director-choice");
    d.input(BACK, data.now);
    d.mode = 2;
    d.paused = true;
    d.frozenElapsed = 5000;
    show("75-paused-director");
    d.mode = 0;
    d.paused = false;
    d.options(Deck.Page.SETTINGS);
    show("76-compact-settings");
    d.row = ViewerOptions.rows(d).length - 1;
    d.col = 0;
    show("about-overview", OK);
    show("about-service", DOWN);
    show("about-guide", DOWN);
    show("about-feedback", DOWN, DOWN, DOWN);
  }

  public static void main(String[] args) throws Exception {
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
    Preview p = new Preview();
    p.show("01-home");
    p.surface.unavailable.add(p.d.hero().background);
    p.show("01a-football-offline");
    p.surface.unavailable.clear();
    p.show("02-events", OK);
    p.show("03-lineup", RIGHT);
    p.show("04-players", RIGHT);
    p.d.input(BACK, p.data.now);
    p.data.choose("401910132");
    p.surface.unavailable.add(p.d.hero().background);
    p.show("05a-basketball-offline");
    p.surface.unavailable.clear();
    p.show("05-nba", OK);
    p.show("06-shots", RIGHT);
    p.d.english = true;
    p.d.appearance = 1;
    p.show("07-duel", RIGHT);
    p.d.input(BACK, p.data.now);
    p.data.choose("401910133");
    p.show("08-long-name");
    p.show("08a-tab", UP, RIGHT);
    p.show("09-schedule", DOWN);
    p.show("09a-munich", RIGHT);
    p.d.input(LEFT, p.data.now);
    p.d.english = false;
    p.d.appearance = 2;
    p.show("09b-filtered", DOWN, DOWN);
    p.show("10-settings", BACK, MENU);
    p.show("10-live-tv", DOWN, DOWN, DOWN, DOWN, OK);
    p.d.english = true;
    p.d.appearance = 1;
    p.d.video.service.state.checked = p.data.now;
    p.d.video.service.state.result = RuleState.Result.OFFLINE;
    p.show("10-live-tv-en", DOWN, DOWN, OK);
    p.d.input(BACK, p.data.now);
    p.d.input(BACK, p.data.now);
    p.d.english = false;
    p.d.appearance = 2;
    if (p.d.page == Deck.Page.SETTINGS) p.d.input(BACK, p.data.now);
    p.show("10-filter", BACK, UP, LEFT);
    p.show("10-filter-active", OK, OK, BACK);
    p.d.input(OK, p.data.now);
    p.d.input(OK, p.data.now);
    p.d.input(BACK, p.data.now);
    p.show("10a-home-competitions", OK, OK, RIGHT, RIGHT, RIGHT, DOWN, OK);
    if (p.d.page != Deck.Page.HOME_FILTER) throw new AssertionError("filter preview");
    p.d.english = true;
    p.d.appearance = 1;
    p.show("10b-home-competitions-en", DOWN, RIGHT);
    p.d.english = false;
    p.d.appearance = 2;
    p.show("10c-layout", UP, UP, UP, LEFT, LEFT, OK, BACK, LEFT, OK);
    if (p.d.page != Deck.Page.HOME_LAYOUT) throw new AssertionError("layout preview");
    p.show("11-multiview", RIGHT, OK, BACK, DOWN);
    p.show("12-director", UP, UP, LEFT, LEFT, OK, RIGHT, OK, BACK, DOWN);
    p.show("12a-following", UP, RIGHT, RIGHT, RIGHT, RIGHT, OK, UP);
    new Preview().additions();
    new Preview().directory();
    new Preview().center();
    new Preview().upgrade();
    new Preview().explore();
  }

  private void explore() throws Exception {
    data.choose("401910132");
    Studio u = d.studio;
    u.match(d.hero());
    show("77-snapshot", OK, DOWN);
    u.close();
    show("78-board-menu", OK, LEFT, OK);
    show("79-away-roster", DOWN, DOWN, OK);
    d.input(BACK, data.now);
    d.tab = 1;
    d.extra = 0;
    d.pick = -1;
    d.menu.close();
    show("80-shot-filter", OK);
    if (d.menu.active()) d.menu.choose(d.menu.items.size() - 1);
    show("81-shot-sample");
    d.input(BACK, data.now);
    d.english = true;
    d.appearance = 1;
    rankings("82-regular-table", League.NBA, Rankings.Metric.TABLE, "standings-nba", 0);
    d.largeRankings(true);
    d.browse.focus = Browse.Focus.RESULTS;
    show("83-six-rows");
    d.browse.more = true;
    show("84-more-columns");
    d.browse.more = false;
    d.pick = 5;
    show("85-cross-page", DOWN);
    show("86-neighbors", RIGHT);
    d.menu.close();
    d.pick = -1;
    d.appearance = 2;
    d.english = false;
    d.options(Deck.Page.SETTINGS);
    d.row = 1;
    d.col = 1;
    show("87-preview-light");
    d.row = 2;
    d.col = 2;
    show("88-preview-contrast");
    d.input(BACK, data.now);
    d.go(0, data.now);
    new DatePicker(d, false, data.now).year();
    show("91-month-grid", OK);
    show("92-day-grid", OK);
    d.input(BACK, data.now);
    Match game = d.hero();
    u.match(game);
    u.open(Studio.View.PREVIEW);
    show("89-preview");
    if (!d.boards.details(game).analysis.availability.isEmpty()) {
      u.open(Studio.View.AVAILABILITY);
      show("90-availability");
    }
  }
}
