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
