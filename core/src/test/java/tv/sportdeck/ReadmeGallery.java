package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.json.JSONObject;

/** The two guides use the same games, camera positions and focus paths. */
public final class ReadmeGallery {
  private final DesktopSurface surface = new DesktopSurface();
  private final TestData data = new TestData();
  private final Deck deck = data.deck;
  private final Map<League, List<Match>> boards = new EnumMap<>(League.class);
  private final String suffix;
  private final Path folder = Paths.get("dist", "gallery");

  private ReadmeGallery(boolean english, String version) throws Exception {
    deck.english = english;
    deck.about.installed(version);
    suffix = english ? "-en" : "-zh";
    Files.createDirectories(folder);
  }

  // Retain the games that match the detail fixtures. Other leagues only supply filter artwork.
  private void loadCompetitionArt() throws Exception {
    String feeds = System.getenv("SD_GALLERY_FEEDS");
    if (feeds == null) return;
    for (League league : League.ALL) {
      Path path = Paths.get(feeds, league.key + ".json");
      if (!Files.isRegularFile(path)) continue;
      byte[] raw = Files.readAllBytes(path);
      if (Files.isRegularFile(TestData.path(league.key)) && !data.boards.games(league).isEmpty()) {
        JSONObject source = new JSONObject(new String(raw, StandardCharsets.UTF_8));
        JSONObject games =
            new JSONObject(new String(TestData.bytes(league.key), StandardCharsets.UTF_8));
        games.put("leagues", source.getJSONArray("leagues"));
        raw = games.toString().getBytes(StandardCharsets.UTF_8);
      }
      boards.put(league, data.feed.parse(league, raw));
      if (!data.boards.games(league).isEmpty())
        data.boards.replace(league, boards.get(league), data.now);
    }
    deck.reconcile(data.now);
  }

  private void keys(Deck.Key... keys) {
    for (Deck.Key key : keys) deck.input(key, data.now);
  }

  private void capture(String view, Deck.Key... input) throws Exception {
    keys(input);
    surface.requested.clear();
    new DeckPainter(surface, deck, data.now).draw();
    Path target = folder.resolve(view + suffix + ".png");
    ImageIO.write(surface.frame, "png", target.toFile());
    System.out.println(target + "  " + surface.requested.size() + " visible image URLs");
  }

  private void render() throws Exception {
    try {
      loadCompetitionArt();
      home();
      games();
      updates();
      calendar();
      competitions();
    } finally {
      surface.g.dispose();
    }
  }

  private void home() throws Exception {
    capture("spotlight");
    deck.mode = 1;
    capture("multiview");
    deck.mode = 0;
    Studio ui = deck.studio;
    ui.root();
    capture("center");
    ui.close();
  }

  private void games() throws Exception {
    Studio ui = deck.studio;
    data.choose("401910132");
    deck.appearance = 2;
    capture("lead", OK);
    capture("shot-dark", RIGHT);
    capture("insights", RIGHT, RIGHT);
    keys(LEFT, LEFT);
    deck.appearance = 1;
    capture("nba");
    capture("lead-light", LEFT);
    keys(BACK);
    CenterScenarios samples = new CenterScenarios(data);
    ui.root();
    ui.person(samples.search().people.get(0));
    ui.open(Studio.View.RECENT);
    ui.screen.data = samples.recent();
    ui.rebuild();
    capture("player");
    ui.close();
    deck.appearance = 2;
    ui.match(samples.game("mls", League.MLS));
    capture("football", OK);
    ui.close();
    data.choose("401884700");
    capture("lineup", OK, RIGHT);
    keys(BACK);
  }

  private void updates() throws Exception {
    deck.options(Deck.Page.SETTINGS);
    deck.about.open();
    for (int i = 1; i < About.TOPICS.length; i++) keys(DOWN);
    capture("updates");
    deck.about.input(BACK);
    keys(BACK);
  }

  private void calendar() throws Exception {
    deck.navigation = false;
    deck.page = Deck.Page.SCHEDULE;
    deck.filter = 0;
    deck.filterFocus = true;
    capture("schedule");
    deck.page = Deck.Page.HISTORY;
    Browse b = deck.browse;
    b.enter(League.PREMIER, data.now, true);
    List<Match> results =
        new ArrayList<>(data.feed.parse(League.PREMIER, TestData.bytes("results-eng")));
    results.removeIf(game -> !b.week.contains(game));
    results.sort((a, z) -> Long.compare(z.start, a.start));
    b.publish(results, data.now);
    b.focus = Browse.Focus.OPTIONS;
    capture("history");
  }

  private void competitions() throws Exception {
    boards.forEach((league, games) -> data.boards.replace(league, games, data.now));
    deck.reconcile(data.now);
    deck.appearance = 1;
    deck.options(Deck.Page.HOME_FILTER);
    deck.home.cursor = HomeCompetitions.FIRST + League.MLS.position();
    capture("filter");
    keys(BACK);
    deck.appearance = 2;
    deck.page = Deck.Page.RANKINGS;
    Browse b = deck.browse;
    ranking(b, League.PREMIER, Rankings.Metric.TABLE, "standings-eng", "table");
    keys(BACK);
    deck.appearance = 1;
    ranking(b, League.NBA, Rankings.Metric.PTS, "leaders-nba", "leaders");
  }

  private void ranking(
      Browse b, League league, Rankings.Metric metric, String fixture, String view)
      throws Exception {
    b.enter(league, data.now, false);
    b.metricIndex = Rankings.Metric.forLeague(league).indexOf(metric);
    b.replaceRanking(
        deck, new RankingParser(data.names).parse(league, metric, TestData.bytes(fixture)), data.now);
    b.page = 0;
    b.focus = Browse.Focus.OPTIONS;
    capture(view, DOWN, OK);
  }

  public static void main(String[] args) throws Exception {
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
    for (boolean english : new boolean[] {true, false})
      new ReadmeGallery(english, args[0]).render();
  }
}
