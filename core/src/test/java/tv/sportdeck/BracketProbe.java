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

  public static void main(String[] args) throws IOException {
    try (InputStream names = new FileInputStream("app/src/main/assets/names.tsv")) {
      new BracketProbe(new EspnFeed(new Catalog(names), null)).run();
    }
  }
}
