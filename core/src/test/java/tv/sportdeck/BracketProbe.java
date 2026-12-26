package tv.sportdeck;

import java.io.*;
import java.util.*;

/** Opt-in archive checks against completed editions on the public scoreboard. */
public final class BracketProbe {
  private final EspnFeed feed;

  BracketProbe(EspnFeed feed) {
    this.feed = feed;
  }

  private static void require(boolean ok, String message) throws IOException {
    if (!ok) throw new IOException(message);
  }

  private Set<String> season(League league, int year, int games, int pairs, int links)
      throws IOException {
    String name = league.key + " " + year;
    Explorer.Data data = feed.explorer().rounds(league, year);
    Set<String> ids = new HashSet<>();
    for (Match m : data.games) {
      require(
          BracketSeason.includes(league, year, m) && ids.add(m.key),
          name + " mixed or repeated game");
      if (league == League.NBA)
        require(
            !m.context.stage.equals("regular-season") && m.state == Match.State.FINAL,
            name + " NBA phase");
    }
    int routes = 0, champions = 0;
    for (Bracket.Tie t : data.tree.ties) {
      if (t.next != null) {
        require(
            t.next.has(t.winner) && t.next.start() > t.game.start,
            name + " invalid progression " + t.game.key);
        routes++;
      }
      if (t.champion()) champions++;
      if (league == League.NBA) require(t.games.size() <= 7, name + " series length");
    }
    String totals =
        name
            + " "
            + data.tree.byGame.size()
            + " games, "
            + data.tree.ties.size()
            + " ties, "
            + routes
            + " links";
    require(
        !data.partial
            && data.tree.byGame.size() == games
            && data.tree.ties.size() == pairs
            && links == routes
            && champions == 1,
        totals);
    System.out.println(totals);
    return ids;
  }

  void run() throws IOException {
    season(League.NBA, 2020, 84, 16, 15);
    season(League.NBA, 2021, 91, 21, 20);
    season(League.NBA, 2025, 90, 21, 20);
    season(League.CHAMPIONS, 2025, 45, 23, 22);
    season(League.FA_CUP, 2025, 123, 123, 122);
    season(League.COPPA, 2025, 45, 43, 42);
    season(League.WORLD, 2022, 16, 16, 14);
    season(League.EURO, 2020, 15, 15, 14);
    Set<String> old = season(League.CLUB_WORLD, 2022, 7, 7, 5);
    Set<String> recent = season(League.CLUB_WORLD, 2023, 7, 7, 5);
    require(Collections.disjoint(old, recent), "Two Club World Cups shared a calendar year");
  }

  // --nba checks every 16-team postseason on the public scoreboard. Counts include
  // the 2020 West play-in and the six play-in games in each season from 2021.
  private static final int[] NBA_GAMES = {
    79, 68, 68, 71, 80, 62, 72, 68, 73, 76, 77, 73, 68, 72, 71, 66,
    75, 71, 71, 88, 82, 84, 89, 79, 86, 85, 82, 81, 84, 85, 89, 81,
    86, 79, 82, 82, 84, 91, 93, 90, 88, 90, 91
  };

  static void nba(SeasonFeed source, Catalog catalog) throws IOException {
    Map<String, String> champions = new HashMap<>();
    for (DataIndex.Entry entry : catalog.champions(League.NBA))
      champions.put(entry.year, entry.subject.team.id);
    for (int i = 0; i < NBA_GAMES.length; i++) {
      int year = 1984 + i, playIn = year < 2020 ? 0 : year == 2020 ? 1 : 6;
      String label = "NBA " + year + " ";
      Explorer.Data data = source.load(League.NBA, year);
      Bracket draw = data.tree;
      require(
          !data.partial && draw.byGame.size() == NBA_GAMES[i] && data.games.size() == NBA_GAMES[i],
          label + "game coverage");
      require(
          draw.ties.size() == 15 + playIn
              && draw.columns.size() == (playIn == 0 ? 7 : playIn == 1 ? 8 : 11),
          label + "rounds");
      int finals = 0;
      for (Bracket.Tie tie : draw.ties) {
        String at = label + tie.stage + " " + tie.game.key;
        int[] wins = new int[2];
        require(tie.edition == year && tie.game.nba(), at + " edition");
        for (Match m : tie.games) {
          require(
              m.state == Match.State.FINAL && m.scored() && m.home.score != m.away.score,
              at + " invalid game");
          String winner = m.home.score > m.away.score ? m.home.id : m.away.id;
          wins[winner.equals(tie.game.away.id) ? 0 : 1]++;
        }
        require(
            !tie.winner.isEmpty()
                && (wins[0] > wins[1] ? tie.game.away.id : tie.game.home.id).equals(tie.winner),
            at + " winner by franchise ID");
        if (tie.series) {
          int expected = year < 2003 && tie.stage.endsWith("first-round") ? 3 : 4;
          require(
              Arrays.equals(wins, tie.score) && Math.max(wins[0], wins[1]) == expected,
              at + " series count");
        }
        if (tie.champion()) {
          finals++;
          require(
              tie.winner.equals(champions.get("" + year)) && tie.sources.size() == 2,
              at + " champion");
        } else
          require(
              tie.next != null && tie.next.has(tie.winner) && tie.next.start() > tie.game.start,
              at + " winner must advance");
      }
      require(finals == 1, label + "finals");
      System.out.println(label + data.games.size() + " games, " + draw.ties.size() + " ties");
    }
  }

  public static void main(String[] args) throws IOException {
    try (InputStream names = new FileInputStream("app/src/main/assets/names.tsv")) {
      Catalog catalog = new Catalog(names);
      EspnFeed feed = new EspnFeed(catalog, null);
      if (args.length == 1 && args[0].equals("--nba")) nba(feed.tournaments, catalog);
      else new BracketProbe(feed).run();
    }
  }
}
