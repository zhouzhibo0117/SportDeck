package tv.sportdeck;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Use the same calendar slices as the app. Never bundle these responses in a viewer APK. */
public final class DrawAudit {
  static String address(League league, String date, int limit) {
    return EspnFeed.base(league) + "scoreboard?dates=" + date + "&limit=" + limit;
  }

  static int check(SeasonFeed source, Catalog catalog) throws IOException {
    BracketProbe.nba(source, catalog);
    Explorer.Data copa = source.load(League.AMERICAS, 2021);
    if (copa.partial || copa.games.size() != 28 || copa.tree.ties.size() != 8)
      throw new IOException(
          "Incomplete Copa América 2021 " + copa.games.size() + "/" + copa.tree.ties.size());
    int copaFinals = 0;
    for (Bracket.Tie tie : copa.tree.ties) {
      if (tie.edition != 2021) throw new IOException("Wrong Copa edition");
      if (tie.champion()) {
        if (!"202".equals(tie.winner)) throw new IOException("Wrong Copa champion");
        copaFinals++;
      }
    }
    if (copaFinals != 1) throw new IOException("Missing Copa final");
    System.out.println("Copa America 2021 28 games, 8 ties");
    int games = 0;
    Map<String, String> champions = new HashMap<>();
    for (DataIndex.Entry row : catalog.champions(League.CHAMPIONS))
      champions.put(row.year, row.subject.team.id);
    for (int year = 2003; year <= 2026; year++) {
      Explorer.Data data = source.load(League.CHAMPIONS, year);
      if (data.partial || data.games.isEmpty())
        throw new IOException("Incomplete UCL season " + year);
      int finals = 0;
      for (Bracket.Tie tie : data.tree.ties) {
        if (tie.edition != year) throw new IOException("Different knockout edition " + year);
        if (tie.champion()) {
          finals++;
          if (!tie.winner.equals(champions.get("" + year)))
            throw new IOException("UCL winner " + year);
        }
      }
      if (finals != 1) throw new IOException("Missing UCL final " + year);
      games += data.games.size();
      System.out.println("UCL " + year + " " + data.games.size() + " games");
    }
    return games;
  }

  public static void main(String[] args) throws Exception {
    if (args.length != 2 || !"--capture".equals(args[0]))
      throw new IllegalArgumentException("--capture <external private cache>");
    Path root = Files.createDirectories(Paths.get(args[1])).toRealPath();
    if (root.startsWith(Paths.get("").toRealPath()))
      throw new IllegalArgumentException("External cache required");
    Catalog catalog = TestData.catalog();
    SeasonFeed seasons =
        new SeasonFeed(
            new EspnFeed(catalog, null),
            (l, date, limit) -> {
              String url = address(l, date, limit);
              try {
                return RankingAudit.fetch(root, url);
              } catch (java.net.SocketTimeoutException e) {
                return RankingAudit.fetch(root, url);
              }
            });
    System.out.println("UCL games " + check(seasons, catalog));
  }
}
