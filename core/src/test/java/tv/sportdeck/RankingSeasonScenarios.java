package tv.sportdeck;

import static tv.sportdeck.League.*;
import static tv.sportdeck.Rankings.Metric.*;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.*;

/** Editions use final years in navigation and provider-specific years on the wire. */
final class RankingSeasonScenarios {
  private int count;
  private Catalog names;
  private final long now = Dates.parse("2026-12-18T20:12Z");

  public static void main(String[] args) throws Exception {
    System.out.println("PASS: " + new RankingSeasonScenarios().run() + " season checks");
  }

  int run() throws Exception {
    names = TestData.catalog();
    years();
    selections();
    standings();
    latestStandings();
    emptySeason();
    clubWorldCup();
    nba();
    count += new NbaTotalsScenarios().run(names);
    count += new NbaPortraitScenarios().run(names);
    count += new HistoricalTeamScenarios().run(names);
    count += new FootballCrestScenarios().run(names);
    count += new IdentityScenarios().run(names);
    leaders();
    late();
    return count;
  }

  private void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
    count++;
  }

  private void years() {
    for (League league : League.ALL) {
      List<Integer> editions = RankingSeason.years(league, now);
      check(!editions.isEmpty(), "season choices for " + league);
      int last = Integer.MAX_VALUE;
      for (int edition : editions) {
        if (edition >= last) throw new AssertionError("year order for " + league);
        last = edition;
      }
    }
    check(RankingSeason.provider(NBA, 2024) == 2024, "NBA closing year");
    check(RankingSeason.provider(PREMIER, 2024) == 2023, "EPL opening year");
    check(RankingSeason.provider(WORLD_QUAL, 2018) == 2015, "qualifying season key");
    check(RankingSeason.provider(NATIONS, 2025) == 2024, "UEFA opening year");
    check(RankingSeason.provider(EURO, 2020) == 2020, "postponed European championship");
    check(RankingSeason.provider(MLS, 2024) == 2024, "MLS calendar year");
    check(RankingSeason.provider(AMERICAS, 2021) == 2020, "delayed Copa provider year");
    check(RankingSeason.edition(AMERICAS, 2020) == 2021, "delayed Copa display year");
    List<Integer> copa = RankingSeason.years(AMERICAS, now);
    check(copa.contains(2021) && !copa.contains(2020), "one visible Copa edition");
    check(BracketSeason.next(AMERICAS, 2019, 1) == 2021, "Copa 2019 to 2021");
    check(BracketSeason.next(AMERICAS, 2024, -1) == 2021, "Copa 2024 to 2021");
    for (League league : League.ALL)
      for (int edition : RankingSeason.years(league, now))
        check(
            RankingSeason.edition(league, RankingSeason.provider(league, edition)) == edition,
            "provider year round trip " + league + " " + edition);
    check(RankingSeason.label(NBA, 2000).equals("1999/00"), "century rollover");
    check(RankingSeason.label(WORLD, 2022).equals("2022"), "World Cup edition");
    check(RankingSeason.years(WORLD, now).contains(1986), "archived World Cup");
    check(!RankingSeason.years(WORLD, now).contains(2024), "no fictitious edition");
    check(RankingSeason.years(CONFERENCE, now).get(0) == 2027, "new club season");
    check(
        RankingSeason.years(NBA, Dates.parse("2026-01-01T18:00Z")).get(0) == 2026,
        "first half of NBA season");
  }

  private void selections() {
    Browse b = new Browse();
    b.enter(PREMIER);
    check(b.season == 0 && b.seasonLabel(true).equals("Latest"), "default selection");
    b.focus = Browse.Focus.RESULTS;
    b.page = 2;
    b.more = true;
    b.ranking = empty(PREMIER, TABLE, 0);
    b.chooseSeason(2024);
    check(b.ranking == null && !b.more && b.page == 0, "season clears previous pages");
    check(b.focus == Browse.Focus.OPTIONS, "season leaves the old rows");
    b.move(1, 0, 0, false);
    check(b.metric() == GOALS && b.season == 2024, "category keeps the edition");
    Browse copy = new Browse();
    copy.copyFrom(b);
    check(copy.season == 2024 && copy.seasonLabel(false).equals("2023/24"), "restored season");
    copy.focus = Browse.Focus.LEAGUE;
    copy.move(0, 1, 0, false);
    check(copy.season == 0 && copy.metric() == TABLE, "new competition, new defaults");
    b.enter(NBA);
    check(b.season == 0, "season does not leak across competitions");
  }

  private void rejected(RankingFeed feed, League league, Rankings.Metric m, int year) {
    try {
      feed.rankings(league, m, year);
      throw new AssertionError("not an archive: " + m + "/" + year);
    } catch (IOException expected) {
      count++;
    }
  }

  private static RankingFeed from(RankingArchive archive) {
    return new RankingFeed() {
      public Rankings rankings(League l, Rankings.Metric m) throws IOException {
        return archive.load(l, m, 0);
      }

      public Rankings rankings(League l, Rankings.Metric m, int season) throws IOException {
        return archive.load(l, m, season);
      }
    };
  }

  private void standings() throws Exception {
    JSONObject table = Archive.json(TestData.bytes("standings-world"));
    table.put("uid", RankingSeason.uid(CHAMPIONS));
    table.put("season", new JSONObject().put("year", 2023));
    for (JSONObject group : EspnFeed.list(table, "children"))
      group.getJSONObject("standings").put("season", 2023);
    RankingArchive source =
        new RankingArchive(
            names,
            url -> {
              check(url.endsWith("uefa.champions/standings?season=2023"), "competition query");
              return table;
            });
    Rankings r = source.load(CHAMPIONS, TABLE, 2024);
    check(r.season.equals("2023/24") && r.edition == 2024, "edition label");
    check(r.pages.get(0).group.equals("Group A"), "group title before league phase");
    check(r.resize(6).edition == 2024, "size change preserves edition");
    table.getJSONObject("season").put("year", 2026);
    rejected(from(source), CHAMPIONS, TABLE, 2024);
    table.getJSONObject("season").put("year", 2023);
    table.getJSONArray("children").getJSONObject(1).getJSONObject("standings").put("season", 2022);
    rejected(from(source), CHAMPIONS, TABLE, 2024);
    table.getJSONArray("children").getJSONObject(1).getJSONObject("standings").put("season", 2023);
    table.put("uid", RankingSeason.uid(EUROPA));
    rejected(from(source), CHAMPIONS, TABLE, 2024);
    table.remove("uid");
    rejected(from(source), CHAMPIONS, TABLE, 2024);
    rejected((league, m) -> empty(league, m, 0), NBA, TABLE, 2024);
  }

  private void latestStandings() throws Exception {
    JSONObject table = Archive.json(TestData.bytes("standings-world"));
    table.put("season", new JSONObject().put("year", 2027).put("displayName", "2027 MLS"));
    for (JSONObject group : EspnFeed.list(table, "children"))
      group.getJSONObject("standings").put("season", 2026);
    RankingArchive source = new RankingArchive(names, url -> table);
    Rankings latest = source.load(MLS, TABLE, 0);
    check(latest.season.equals("2026") && latest.edition == 0, "MLS uses the displayed table year");
    check(source.load(PREMIER, TABLE, 0).season.equals("2026/27"), "split football year");
    JSONObject group = table.getJSONArray("children").getJSONObject(0);
    group.getJSONObject("standings").put("season", 2027);
    rejected(from(source), MLS, TABLE, 0);
    group.getJSONObject("standings").remove("season");
    rejected(from(source), MLS, TABLE, 0);
    group.getJSONObject("standings").put("season", 2027);
    group.put(
        "season", new JSONObject().put("year", 2027).put("displayName", "2028 EURO Qualifying"));
    RankingArchive direct = new RankingArchive(names, url -> group);
    check(
        direct.load(EURO_QUAL, TABLE, 0).season.equals("2028"),
        "single table with qualifying year");
    for (League league : League.ALL)
      for (int year : RankingSeason.years(league, now))
        check(
            RankingSeason.edition(league, RankingSeason.provider(league, year)) == year,
            "provider year round trip " + league + " " + year);
  }

  private void emptySeason() {
    Deck d = new Deck(new Boards());
    d.page = Deck.Page.RANKINGS;
    d.browse.enter(ASIAN);
    d.data.table(1);
    d.browse.replaceRanking(d, empty(ASIAN, GOALS, 0), now);
    check(d.data.emptyAction(), "confirmed empty table");
    d.input(Deck.Key.OK, now);
    check(d.menu.active() && !d.browse.retry, "open seasons without retrying an empty response");
    d.input(Deck.Key.BACK, now);
    check(d.data.emptyAction() && d.browse.metric() == GOALS, "cancel preserves metric");
    d.input(Deck.Key.OK, now);
    d.input(Deck.Key.RIGHT, now);
    d.input(Deck.Key.OK, now);
    check(
        d.browse.season > 0 && d.browse.metric() == GOALS && d.browse.ranking == null,
        "new edition, same metric");
    d.browse.failed = 1;
    d.input(Deck.Key.OK, now);
    check(d.browse.retry && !d.menu.active(), "retry after failure");
  }

  private void clubWorldCup() throws Exception {
    JSONObject root =
        new JSONObject()
            .put("uid", RankingSeason.uid(CLUB_WORLD))
            .put("season", new JSONObject().put("year", 2023));
    RankingArchive source = new RankingArchive(names, url -> root);
    Rankings r = source.load(CLUB_WORLD, TABLE, 2023);
    check(r.pages.isEmpty() && r.edition == 2023, "confirmed group-free season");
    rejected(from(source), CLUB_WORLD, TABLE, 2022);
    Deck d = new Deck(new Boards());
    d.catalog = names;
    d.page = Deck.Page.RANKINGS;
    d.browse.enter(CLUB_WORLD);
    d.browse.chooseSeason(2023);
    d.data.table(0);
    d.browse.replaceRanking(d, r, now);
    check(d.browse.noGroups() && d.data.emptyAction(), "draw shortcut in empty cup table");
    d.input(Deck.Key.OK, now);
    check(
        d.studio.screen.bracket != null && d.studio.screen.year == 2023,
        "draw keeps selected year");
    d.input(Deck.Key.BACK, now);
    check(
        d.studio.screen == null && d.browse.noGroups() && d.data.emptyAction(),
        "back to empty cup table");
  }

  private void nba() throws Exception {
    JSONObject root = Archive.json(TestData.bytes("leaders-nba"));
    JSONObject leader = root.getJSONArray("athletes").getJSONObject(0);
    NbaTotalsScenarios.seasonLine(leader, 70, 2370);
    root.getJSONObject("requestedSeason")
        .put("year", 2024)
        .put("type", new JSONObject().put("type", 2));
    RankingArchive archive =
        new RankingArchive(
            names,
            url -> {
              check(url.endsWith("season=2024&seasontype=2"), "regular season parameter");
              return root;
            });
    Rankings ranks = archive.load(NBA, PTS, 2024);
    check(ranks.edition == 2024 && !ranks.pages.isEmpty(), "NBA regular season scoring");
    root.getJSONObject("requestedSeason").getJSONObject("type").put("type", 3);
    rejected(from(archive), NBA, PTS, 2024);
    root.remove("requestedSeason");
    rejected(from(archive), NBA, PTS, 2024);
    JSONObject table = Archive.json(TestData.bytes("standings-nba"));
    table.remove("season");
    table.put("uid", "s:40~l:46~g:7");
    for (JSONObject group : EspnFeed.list(table, "children")) {
      JSONObject standings = group.getJSONObject("standings");
      standings.put("season", 1998).put("seasonType", 2);
      for (JSONObject row : EspnFeed.list(standings, "entries")) {
        JSONObject team = row.getJSONObject("team");
        if (team.getString("id").equals("25"))
          team.put("displayName", "Seattle SuperSonics").put("abbreviation", "SEA");
      }
    }
    RankingArchive historical = new RankingArchive(names, url -> table);
    Rankings old = historical.load(NBA, TABLE, 1998);
    check(old.edition == 1998, "conference-level season before 2003");
    check(
        old.pages.stream()
            .flatMap(p -> p.rows.stream())
            .anyMatch(
                r ->
                    r.team.id.equals("25")
                        && r.team.zh.equals("西雅图超音速")
                        && r.team.en.equals("Seattle SuperSonics")
                        && r.team.logo.endsWith("/SEA-1998.png")),
        "a relocated team keeps its old name");
  }

  private void leaders() throws Exception {
    JSONObject feed = Archive.json(TestData.bytes("leaders-eng"));
    JSONObject record =
        feed.getJSONArray("stats").getJSONObject(0).getJSONArray("leaders").getJSONObject(0);
    record.put("shortDisplayValue", "M: 31, G: 27: A: 5").put("value", 27);
    JSONObject history =
        new JSONObject(
            "{categories:[{names:['A','G'],statistics:["
                + "{teamId:'382',leagueSlug:'eng.1',season:{year:2023},stats:['5','27']},"
                + "{teamId:'382',leagueSlug:'eng.1',season:{year:2025},stats:['8','27']}]}]}");
    RankingArchive archive =
        new RankingArchive(
            names,
            url -> {
              if (url.endsWith("eng.1/statistics?season=2023")) return feed;
              check(url.endsWith("/253989/stats?league=eng.1&team=382"), "verify leader by ID");
              return history;
            });
    Rankings ranks = archive.load(PREMIER, GOALS, 2024);
    check(
        ranks.season.equals("2023/24") && ranks.pages.get(0).rows.get(0).cells[1].equals("27"),
        "leader verified despite current-season header");
    JSONArray rows = history.getJSONArray("categories").getJSONObject(0).getJSONArray("statistics");
    rows.getJSONObject(1).getJSONArray("stats").put(0, "5");
    rejected(from(archive), PREMIER, GOALS, 2024);
    rows.getJSONObject(0).put("teamId", "1");
    rejected(from(archive), PREMIER, GOALS, 2024);
    rows.getJSONObject(1).put("leagueSlug", "uefa.champions");
    rejected(from(archive), PREMIER, GOALS, 2024);
    record.put("value", 28);
    rejected(from(archive), PREMIER, GOALS, 2024);
    record.remove("shortDisplayValue");
    rejected(from(archive), PREMIER, GOALS, 2024);
    feed.remove("stats");
    feed.put("status", "success");
    check(
        archive.load(PREMIER, GOALS, 2024).pages.isEmpty(),
        "confirmed empty leaderboard stays distinct from a failure");
  }

  private static Rankings empty(League league, Rankings.Metric m, int edition) {
    String season = edition == 0 ? "latest" : RankingSeason.label(league, edition);
    return new Rankings(league, m, season, Collections.emptyList(), edition);
  }

  private void late() throws Exception {
    AtomicInteger requests = new AtomicInteger();
    Feed feed =
        new Feed() {
          public List<Match> board(League l, String day) {
            throw new AssertionError();
          }

          public Match.Detail detail(Match m) {
            throw new AssertionError();
          }

          public Rankings rankings(League l, Rankings.Metric metric) {
            return empty(l, metric, 0);
          }

          public Rankings rankings(League l, Rankings.Metric metric, int edition) {
            requests.incrementAndGet();
            return empty(l, metric, edition == 2010 ? 0 : edition);
          }
        };
    BlockingQueue<Runnable> ui = new LinkedBlockingQueue<>();
    Deck deck = new Deck(new Boards());
    deck.page = Deck.Page.RANKINGS;
    Browse b = deck.browse;
    b.enter(NBA);
    BrowseEngine engine = new BrowseEngine(feed, deck, ui::add, () -> {});
    try {
      long t = System.currentTimeMillis();
      engine.check(t);
      Runnable stale = ui.poll(4, TimeUnit.SECONDS);
      b.chooseSeason(2023);
      stale.run();
      check(b.ranking == null && b.pending == 0, "ignore stale callback before next tick");
      engine.check(++t);
      stale = ui.poll(4, TimeUnit.SECONDS);
      b.chooseSeason(2024);
      engine.check(++t);
      stale.run();
      check(b.ranking == null && b.pending == 1, "ignore obsolete season after next tick");
      ui.poll(4, TimeUnit.SECONDS).run();
      check(b.ranking.edition == 2024, "selected edition accepted");
      b.chooseSeason(2025);
      engine.check(++t);
      ui.poll(4, TimeUnit.SECONDS).run();
      check(b.ranking.edition == 2025, "consecutive seasons use different keys");
      b.chooseSeason(2024);
      engine.check(System.currentTimeMillis());
      check(b.ranking.edition == 2024 && requests.get() == 4, "per-edition cache");
      b.chooseSeason(2010);
      engine.check(System.currentTimeMillis());
      ui.poll(4, TimeUnit.SECONDS).run();
      check(b.ranking == null && b.failed == 1, "never substitute latest response");
      b.chooseSeason(2010);
      check(b.retry, "retry failed edition");
    } finally {
      engine.stop();
    }
  }
}
