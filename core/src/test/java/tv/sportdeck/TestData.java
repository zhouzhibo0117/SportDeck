package tv.sportdeck;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.json.*;

final class TestData {
  // A dedicated Android emulator unpacks the same fixtures into its private cache.
  static Path root = Paths.get(".");

  Match cupWithLogos(JSONObject... marks) throws Exception {
    JSONObject cup = Archive.json(TestData.bytes("center")).getJSONObject("cup");
    JSONArray logos = new JSONArray();
    for (JSONObject mark : marks) logos.put(mark);
    cup.put("leagues", new JSONArray().put(new JSONObject().put("logos", logos)));
    return feed.parse(League.CLUB_WORLD, cup.toString().getBytes("UTF-8")).get(0);
  }

  static Catalog catalog() throws IOException {
    try (InputStream in = Files.newInputStream(root.resolve("app/src/main/assets/names.tsv"))) {
      return new Catalog(in);
    }
  }

  final Catalog names = catalog();
  final EspnFeed feed = new EspnFeed(names, null);
  final Boards boards = new Boards();
  final Deck deck = new Deck(boards);
  final long now = Dates.parse("2026-12-18T20:12Z");

  TestData() throws Exception {
    deck.catalog = names;
    for (League l : League.values())
      boards.replace(
          l,
          Files.isRegularFile(path(l.key)) ? feed.parse(l, bytes(l.key)) : Collections.emptyList(),
          now);
    boards.recent(feed.parse(League.NBA, bytes("nbaPrev")));
    for (Match m : boards.games())
      if (Files.isRegularFile(path("detail-" + m.id)))
        boards.put(new SummaryParser(names).parse(m, bytes("detail-" + m.id), now - 15000));
    deck.appearance = 2;
    deck.reconcile(now);
  }

  // Freeze local wall time so both desktop and TV render the same pre-kickoff layout.
  static long evening() {
    Calendar c = Calendar.getInstance();
    c.clear();
    c.set(2026, Calendar.DECEMBER, 27, 18, 55);
    return c.getTimeInMillis();
  }

  // Use the production selection for the venue which used to show a second clock.
  Match toronto() throws Exception {
    Calendar day = Calendar.getInstance();
    day.clear();
    day.set(2026, Calendar.DECEMBER, 29, 8, 30);
    long start = day.getTimeInMillis(), at = start - 7 * 3600000L;
    Rankings teams = new RankingParser(names)
        .parse(League.NBA, Rankings.Metric.TABLE, bytes("standings-nba"));
    Map<String, Match.Team> byId = new HashMap<>();
    for (Rankings.Page page : teams.pages)
      for (Rankings.Row row : page.rows) byId.put(row.team.id, row.team);
    Match game = new Match(
        League.NBA, "991006", start, Match.State.PRE, "", "", 0,
        Objects.requireNonNull(byId.get("28")), Objects.requireNonNull(byId.get("3")),
        "Scotiabank Arena", VenuePhoto.source(League.NBA, "1838"),
        CompetitionMarks.fallback(League.NBA, false));
    for (League l : League.ALL) boards.replace(l, Collections.emptyList(), at);
    boards.recent(Collections.emptyList());
    boards.replace(League.NBA, Collections.singletonList(game), at);
    deck.reconcile(at);
    deck.focusGame(game);
    deck.focusHero(0);
    if (deck.hero() != game || !"08:30".equals(Dates.format(game.start, "HH:mm")))
      throw new AssertionError("Wrong spotlight for arena replay");
    return game;
  }

  private Match.Team club(League l, String id, String record) {
    String name = names.get("soccer." + id, 2, "");
    return new Match.Team(
        id,
        name,
        names.get("soccer." + id, 1, ""),
        name,
        names.code(l, id, ""),
        names.clubBadge(l, id),
        record,
        0,
        -1,
        -1,
        Collections.emptyList(),
        Collections.emptyMap());
  }

  private Match later(League l, String id, long time, String home, String away) {
    return new Match(
        l,
        id,
        time,
        Match.State.PRE,
        "",
        "",
        0,
        club(l, home, ""),
        club(l, away, ""),
        "",
        "",
        CompetitionMarks.fallback(l, false));
  }

  Match kickoff(long at) {
    League l = League.SERIE_B;
    Match game =
        new Match(
            l,
            "991001",
            at + 35 * 60000L,
            Match.State.PRE,
            "",
            "",
            0,
            club(l, "2573", "12-3-3"),
            club(l, "2923", "12-5-1"),
            "Alberto Braglia",
            "",
            CompetitionMarks.fallback(l, false));
    long next = at + 185 * 60000L;
    for (League league : League.ALL) boards.replace(league, Collections.emptyList(), at);
    boards.replace(
        League.PREMIER,
        Collections.singletonList(later(League.PREMIER, "991002", next, "388", "363")),
        at);
    boards.replace(
        l,
        Arrays.asList(
            game,
            later(l, "991003", next, "11137", "4059"),
            later(l, "991004", next, "2574", "3988"),
            later(l, "991005", next, "3991", "3952")),
        at);
    deck.reconcile(at);
    deck.focusGame(game);
    deck.focusHero(0);
    return game;
  }

  void choose(String id) {
    for (int i = 0; i < boards.games().size() && !deck.hero().id.equals(id); i++)
      deck.input(Deck.Key.NEXT, now);
    if (!deck.hero().id.equals(id)) throw new AssertionError(id);
  }

  static Path path(String file) {
    return root.resolve("tests/fixtures").resolve(file + ".json");
  }

  static byte[] bytes(String file) throws IOException {
    return Files.readAllBytes(path(file));
  }
}
