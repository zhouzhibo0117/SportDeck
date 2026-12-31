package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.League.*;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** A person can be in a squad without having a stat line or a place on a leaderboard. */
final class SquadScenarios {
  private final TestData f;
  private final DesktopSurface surface;
  private final Deck d = new Deck(new Boards());
  private final SquadBook book = d.data.book;
  private int checks;
  private final Match.Team a =
      Subject.team(
          "13", "A Very Long Club Name For The United Athletic Association", "甲队", "AAA", "");
  private final Match.Team b = Subject.team("25", "Boston", "乙队", "BBB", "");
  private final Match.Player unranked = player("12", "James Álvarez", "Álvarez", "SG");
  private final Match.Player later =
      player("34", "An Exceptionally Long Full Player Name With A Suffix Zola Jr.", "Jr.", "C");

  SquadScenarios(TestData f, DesktopSurface surface) {
    this.f = f;
    this.surface = surface;
    d.catalog = f.names;
    d.page = Deck.Page.RANKINGS;
    d.navigation = false;
    d.reduceMotion = true;
  }

  private void check(boolean yes, String msg) {
    if (!yes) throw new AssertionError("Squad directory " + msg);
    checks++;
  }

  private void press(Deck.Key... keys) {
    for (Deck.Key key : keys)
      check(d.input(key, f.now) && !d.studio.wantsKeyboard, "unexpected exit or keyboard " + key);
  }

  private void start(League league, int year, boolean all) {
    d.browse.enter(league);
    d.browse.chooseSeason(year);
    d.data.enter();
    press(RIGHT);
    if (all) press(RIGHT);
    press(OK);
    check(d.data.view == DataHub.BOOK && book.players == all, "entry point");
  }

  private Match.Player player(String id, String name, String shortName, String position) {
    return new Match.Player(id, name, shortName, "10", position, "", "", new String[0]);
  }

  private void draw() {
    surface.labels.clear();
    new DeckPainter(surface, d, f.now + 600).draw();
    check(surface.focusCount == 1 && surface.balanced(), "one focus ring");
    surface.textBounds.check(164, 954);
    int selected = 0;
    for (SpokenControls.Item item : new SpokenControls(d, f.now).items)
      if (item.selected && item.y >= 169) {
        selected++;
        check(!item.text.isEmpty() && item.focus != null, "spoken control");
      }
    check(selected == 1 && !FocusLabels.focusLabel(d).isEmpty(), "one spoken selection");
  }

  private void paths() {
    d.browse.enter(NBA);
    d.data.enter();
    // On the hub the league rail also marks the active competition as selected.
    surface.labels.clear();
    new DeckPainter(surface, d, f.now + 2500).draw();
    check(
        surface.focusCount == 1
            && surface.balanced()
            && new SpokenControls(d, f.now)
                .items.stream()
                    .anyMatch(i -> i.identity.equals("data/nba/" + DataHub.SEARCH) && i.selected),
        "first action selected");
    surface.textBounds.check(164, 954);
    check(
        surface.labels.contains(d.tr("球队 → 阵容 → 按号码", "Teams → Squad → Shirt number")),
        "persistent first-screen route to a shirt number");
    start(NBA, 0, false);
    draw();
    book.accept(new SquadFeed.Clubs(Arrays.asList(b, a), false, 2027));
    check(book.team(book.club) == a, "alphabetical preview");
    book.receive(a, Arrays.asList(later, unranked));
    book.refresh();
    check(
        book.rows.size() == 2 && book.rows.get(0).player == unranked,
        "unlisted player and surname order");
    press(OK);
    check(d.directory.current.team == a && !d.directory.current.person(), "club profile");
    press(BACK, RIGHT, DOWN, OK);
    check(
        d.directory.current.athlete == later && d.directory.current.leader == null,
        "player profile without borrowed rank");
    press(BACK);
    check(book.players && book.at == 1 && book.club == 1, "return to player");
    for (boolean en : new boolean[] {true, false})
      for (int theme : new int[] {1, 2}) {
        d.english = en;
        d.appearance = theme;
        d.largeRankings(theme == 1);
        draw();
      }
    press(RIGHT, RIGHT, RIGHT, OK);
    check(d.menu.active() && d.menu.items.get(1).label.equals("#10"), "visible shirt selector");
    press(RIGHT, OK, RIGHT, OK, RIGHT, OK, RIGHT, RIGHT, OK, DOWN, DOWN, DOWN, OK);
    check(book.rows.isEmpty(), "all three filters");
    press(OK);
    check(book.rows.size() == 1 && book.letter == 1 && book.position == 0, "undo latest filter");
    press(RIGHT, RIGHT, RIGHT, RIGHT, OK);
    check(book.rows.size() == 2 && book.letter == 0, "clear all");
    press(BACK, BACK);
    check(d.data.cursor == DataHub.TEAM_BOOK, "return to Teams");
    press(RIGHT, OK, DOWN);
    check(book.busy() && book.club == 0, "all players across teams");
    book.receive(b, Arrays.asList(unranked, player("56", "Alex Bailey", "Bailey", "C")));
    book.refresh();
    check(
        book.rows.size() == 3 && book.rows.get(book.at).player == later,
        "transfer de-duplication and stable focus");
    press(RIGHT, OK);
    check(d.menu.items.size() == 27 && d.menu.columns == 6, "all initials in one view");
    press(RIGHT, OK);
    check(
        book.letter == 1 && book.rows.size() == 1 && book.rows.get(0).player == unranked,
        "fold accents");
    press(RIGHT, RIGHT, OK, DOWN, DOWN, DOWN, OK);
    check(book.rows.isEmpty() && !book.busy() && book.position == 3, "letter and position combine");
    draw();
    press(RIGHT, OK, LEFT, OK);
    check(book.rows.size() == 2 && book.position == 3, "clear letter only");
    press(LEFT, DOWN, DOWN);
    check(book.club == 2 && book.position == 0 && book.rows.size() == 2, "switch to second team");
    check(book.rows.get(0).team == b, "the same player appears in both teams");
    press(BACK);
    check(d.data.cursor == DataHub.PLAYER_BOOK, "return to Players");
  }

  private void editions() throws Exception {
    start(PREMIER, 2012, true);
    check(book.clubs == null && book.rows.isEmpty(), "new year has no stale entries");
    book.accept(null);
    check(!book.busy() && book.more() && book.count() == 0, "empty history is recoverable");
    draw();
    press(OK);
    check(book.clubs == null && book.busy(), "explicit retry");
    book.accept(new SquadFeed.Clubs(Collections.singletonList(a), false, 2011));
    book.receive(a, null);
    book.refresh();
    check(book.more() && !book.busy(), "missing roster not a zero-match filter");
    press(OK);
    book.receive(a, Collections.singletonList(player("22", "Chris Goal", "Goal", "GK")));
    book.refresh();
    press(RIGHT, RIGHT, OK, DOWN, OK, OK);
    check(
        d.directory.current.careerYear == 2012 && book.position == 1,
        "soccer position and career year");
    String profile =
        "{'athlete':{'id':'22','displayName':'Chris Goal','team':{'displayName':'Later"
            + " Club'},'position':{'abbreviation':'CM'}}}";
    d.profileCache.put(
        d.directory.current.key, Profile.parse(profile.getBytes("UTF-8"), "22", f.names));
    for (boolean english : new boolean[] {true, false}) {
      d.english = english;
      surface.labels.clear();
      new DeckPainter(surface, d, f.now + 600).draw();
      check(
          surface.labels.stream()
                  .noneMatch(
                      text ->
                          text.contains("Later Club") || text.equals("CM") || text.equals("中前卫"))
              && surface.labels.contains(english ? "GK" : "门将"),
          "historical header and position use the selected roster");
    }
    press(BACK, BACK);
    start(FA_CUP, 0, true);
    List<Match.Team> teams = new ArrayList<>();
    for (int i = 0; i < 49; i++)
      teams.add(Subject.team("" + (100 + i), "Club " + i, "球队" + i, "", ""));
    book.accept(new SquadFeed.Clubs(teams, false, 2026));
    for (int i = 1; i <= 48; i++)
      book.receive(
          book.team(i),
          Collections.singletonList(player("" + (200 + i), "Player " + i, "Player " + i, "F")));
    book.refresh();
    press(NEXT);
    check(book.at == book.size() && book.more() && !book.busy(), "large cup explicit continuation");
    draw();
    press(RIGHT, RIGHT, RIGHT, OK);
    check(book.limit >= 49 && book.busy(), "request next batch");
    press(BACK);
  }

  private void payloads() throws Exception {
    JSONObject old =
        new JSONObject(
            "{'season':{'year':2011},'team':{'id':'13'},'athletes':[{'id':'5','displayName':'J."
                + " Smith'},{'id':'5','displayName':'Duplicate'},{'id':'6'}]}");
    SquadFeed football = new SquadFeed(f.names, url -> old);
    check(
        football.roster(PREMIER, "13", 2012, 0).size() == 1,
        "provider season, missing fields and duplicates");
    check(football.participants(PREMIER, a, 2012).size() == 1, "profile roster honours edition");
    try {
      football.participants(PREMIER, a, 2026);
      throw new AssertionError("accepted a roster from the wrong year");
    } catch (IOException expected) {
      checks++;
    }
    for (String id : new String[] {"13", "14"}) {
      try {
        football.roster(PREMIER, id, 2013, 0);
        throw new AssertionError("accepted wrong identity");
      } catch (IOException expected) {
        checks++;
      }
    }
    JSONObject directory =
        new JSONObject(
            "{'sports':[{'slug':'soccer','leagues':[{'slug':'eng.fa','year':2026,'teams':[{'team':{'id':'13','displayName':'Not"
                + " in scorers'}}]}]}]}");
    SquadFeed cup = new SquadFeed(f.names, url -> directory);
    check(
        cup.clubs(FA_CUP, 0, null).teams.size() == 1,
        "independent team list for knockout competitions");
    try {
      cup.clubs(FA_CUP, 2012, null);
      throw new AssertionError("present-day cup clubs in old season");
    } catch (IOException expected) {
      checks++;
    }
    JSONObject json =
        new JSONObject(
            "{'league':{'slug':'nba'},'requestedSeason':{'year':2012,'type':{'type':2}},'pagination':{'count':1,'page':1,'pages':1},'athletes':[{'athlete':{'id':'12','displayName':'Trade"
                + " Player','teamId':'13','teams':[{'id':'13'},{'id':'25'}]}}]}");
    SquadFeed source = new SquadFeed(f.names, url -> json);
    SquadFeed.Clubs clubs = new SquadFeed.Clubs(Arrays.asList(a, b), false, 2012);
    SquadFeed.Stints stints = source.historical(2012, clubs);
    check(stints.byTeam.get("13").get(0) == stints.byTeam.get("25").get(0), "traded participant");
    check(source.participants(NBA, b, 2012).get(0).id.equals("12"), "single-team traded stint");
    for (int year : new int[] {2013, 2012}) {
      json.getJSONObject("pagination").put("count", 2);
      try {
        source.historical(year, clubs);
        throw new AssertionError("accepted missing page or wrong year");
      } catch (IOException expected) {
        checks++;
      }
    }
  }

  private void connectionLoss() throws Exception {
    List<String> requests = new ArrayList<>();
    RankingArchive.Source source = url -> {
      requests.add(url);
      if (requests.size() == 1) throw new java.net.SocketTimeoutException();
      return Archive.json(TestData.bytes("standings-nba"));
    };
    Rankings table = new RankingArchive(f.names, source).load(NBA, Rankings.Metric.TABLE, 0);
    check(requests.size() == 2 && requests.get(0).equals(requests.get(1)),
        "Retry the same standings request once");
    requests.clear();
    SquadFeed unavailable = new SquadFeed(f.names, url -> {
      requests.add(url);
      throw new java.net.SocketException("connection reset");
    });
    try {
      unavailable.roster(NBA, "2", 0, 0);
      throw new AssertionError("Failed roster treated as empty");
    } catch (java.net.SocketException expected) {
      check(requests.size() == 2, "Repeated failure leaves manual retry available");
    }
    requests.clear();
    SquadFeed cancelled = new SquadFeed(f.names, url -> {
      requests.add(url);
      Thread.currentThread().interrupt();
      throw new java.net.SocketTimeoutException();
    });
    try {
      cancelled.roster(NBA, "2", 0, 0);
      throw new AssertionError("Cancelled request completed");
    } catch (java.net.SocketTimeoutException expected) {
      check(requests.size() == 1 && Thread.currentThread().isInterrupted(),
          "Changing the selected club cancels the retry");
    } finally {
      Thread.interrupted();
    }

    start(NBA, 0, false);
    book.accept(null);
    check(book.clubs.partial && book.count() == 30 && book.rows.isEmpty(),
        "Local directory gives all teams without inventing a roster");
    Map<String, Match.Team> teams = new HashMap<>();
    for (Match.Team t : book.clubs.teams) teams.put(t.id, t);
    for (Rankings.Page page : table.pages)
      for (Rankings.Row row : page.rows) {
        Match.Team ref = row.team, local = teams.remove(ref.id);
        check(local != null && ref.en.equals(local.en) && ref.zh.equals(local.zh)
            && ref.abbr.equals(local.abbr) && ref.logo.equals(local.logo),
            "Local team identity matches the standings " + ref.id);
      }
    check(teams.isEmpty(), "No extra directory entries");
    press(DOWN, RIGHT);
    Match.Team selected = book.team(book.club);
    book.receive(selected, null);
    press(OK);
    check(book.busy() && "2".equals(selected.id) && book.team(book.club) == selected,
        "Retry holds the Celtics selection");
    book.receive(selected, Collections.singletonList(unranked));
    book.refresh();
    check(book.count() == 30 && book.rows.size() == 1 && book.rows.get(0).team == selected,
        "A recovered roster belongs to the selected team");
    press(BACK, BACK);
    start(NBA, 2012, false);
    book.accept(null);
    check(book.count() == 0 && book.more(), "Current teams do not fill an unavailable past season");
    press(BACK);
  }

  private void callbacks() throws Exception {
    start(NBA, 0, false);
    book.accept(new SquadFeed.Clubs(Arrays.asList(a, b), false, 2027));
    BlockingQueue<Runnable> ui = new LinkedBlockingQueue<>();
    Feed feed =
        new Feed() {
          public SquadFeed squads() {
            return new SquadFeed(
                f.names,
                url ->
                    new JSONObject(
                        "{'season':{'year':2027},'team':{'id':'"
                            + (url.contains("/13/") ? "13" : "25")
                            + "'},'athletes':[{'id':'7','displayName':'Reserve'}]}"));
          }

          public List<Match> board(League l, String day) {
            throw new AssertionError();
          }

          public Rankings rankings(League l, Rankings.Metric metric) {
            throw new AssertionError();
          }

          public Match.Detail detail(Match m) {
            throw new AssertionError();
          }
        };
    BrowseEngine engine = new BrowseEngine(feed, d, ui::add, () -> {});
    try {
      engine.check(f.now);
      Runnable old = ui.poll(4, TimeUnit.SECONDS);
      press(DOWN);
      engine.check(f.now);
      old.run();
      check(book.rows.isEmpty() && book.busy(), "ignore old team callback");
      ui.poll(4, TimeUnit.SECONDS).run();
      check(
          book.rows.size() == 1 && book.rows.get(0).team == b && book.squads.size() == 1,
          "selected club only");
    } finally {
      engine.stop();
    }
  }

  int run() throws Exception {
    paths();
    editions();
    payloads();
    connectionLoss();
    callbacks();
    return checks;
  }
}
