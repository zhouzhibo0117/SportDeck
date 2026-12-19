package tv.sportdeck;

import java.io.*;
import java.util.*;

/** Opt-in network smoke test. All calls use the same transport and parsers as the APK. */
public final class LiveProbe {
  public static void main(String[] args) throws Exception {
    Catalog names = new Catalog(new FileInputStream("app/src/main/assets/names.tsv"));
    EspnFeed feed = new EspnFeed(names, null);
    List<League> live = new ArrayList<>();
    int ok = 0;
    for (League l : League.values()) {
      try {
        List<Match> games = feed.board(l, "");
        System.out.println(l + " " + games.size() + " events");
        for (Match m : games)
          if (m.live()) {
            if (!live.contains(l)) live.add(l);
            print(m);
          }
        if (!games.isEmpty() && (l == League.NBA || l == League.BUNDESLIGA))
          check(feed, games.get(0));
        ok++;
      } catch (IOException e) {
        System.err.println(l + " " + e);
      }
    }
    List<Match> prev = feed.board(League.NBA, Dates.eventDate(System.currentTimeMillis(), -1));
    for (Match g : prev)
      if (g.state == Match.State.FINAL) {
        print(g);
        check(feed, g);
        break;
      }
    int rounds = args.length == 0 ? 1 : Integer.parseInt(args[0]);
    for (int i = 1; i < rounds && !live.isEmpty(); i++) {
      Thread.sleep(15000);
      for (League league : live)
        for (Match m : feed.board(league, ""))
          if (m.live() || m.state == Match.State.FINAL) print(m);
    }
    if (ok != League.values().length) throw new IOException("Only " + ok + " leagues passed");
  }

  private static void check(Feed feed, Match m) throws IOException {
    Match.Detail d = feed.detail(m);
    Match.Side s = d.sides[0];
    System.out.println(
        "  "
            + m.key
            + " starters="
            + s.starters.size()
            + " players="
            + s.players.size()
            + " shots="
            + s.shots.size()
            + " events="
            + d.events.size());
    for (String url :
        new String[] {
          m.home.logo, m.background, s.players.isEmpty() ? "" : s.players.get(0).photo
        }) {
      if (!url.isEmpty())
        System.out.println(
            "  "
                + new java.net.URL(url).getHost()
                + " "
                + Web.get(url, true).bytes.length
                + " bytes");
    }
  }

  private static void print(Match m) {
    System.out.println(
        Dates.format(System.currentTimeMillis(), "HH:mm:ss")
            + " "
            + m.home.zh
            + " "
            + m.score()
            + " "
            + m.away.zh
            + " "
            + m.status(false));
  }
}
