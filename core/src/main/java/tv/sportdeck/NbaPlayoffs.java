package tv.sportdeck;

import java.util.*;

/** Reconcile the seasons in which ESPN calls multiple rounds simply "PLAYOFFS". */
final class NbaPlayoffs {
  private NbaPlayoffs() {}

  static final int FIRST = 1984;

  // https://www.nba.com/magic/history-no-1-vs-no-8-nba-playoffs-20200810
  static int toWin(int year, String stage) {
    return year >= FIRST && year <= 2002 && stage.endsWith("first-round") ? 3 : 4;
  }

  // Verified against FiveThirtyEight's NBA game log (nba-elo/nbaallelo.csv, playoff
  // home rows), using closing year and ESPN franchise IDs, including pre-move teams.
  // Each slot is winner-opponent-opponentWins. East 4/2/1, West 4/2/1, NBA Finals.
  private static final String[] SERIES = {
    /* 1984 */ "2-27-1 18-8-2 15-1-2 17-20-2 2-18-3 15-17-2 2-15-1 6-25-2 26-7-2 13-23-0 21-22-2"
                   + " 13-6-1 21-26-2 13-21-2 2-13-3",
    /* 1985 */ "20-27-1 2-5-1 8-17-0 15-4-1 2-8-2 20-15-0 2-20-1 22-6-1 7-24-2 13-21-0 26-10-2"
                   + " 13-22-1 7-26-1 13-7-1 13-2-2",
    /* 1986 */ "1-8-1 2-4-0 15-17-0 20-27-2 2-1-1 15-20-3 2-15-0 10-23-0 13-24-0 6-26-1 7-22-1"
                   + " 10-7-2 13-6-2 10-13-1 2-10-2",
    /* 1987 */ "2-4-0 1-11-1 8-27-0 15-20-2 8-1-1 2-15-3 2-8-3 25-6-1 13-7-0 9-26-2 10-22-1 25-10-2"
                   + " 13-9-1 13-25-0 13-2-2",
    /* 1988 */ "4-5-2 8-27-2 1-15-2 2-18-1 8-4-1 2-1-3 8-2-2 6-10-1 26-22-1 7-25-2 13-24-0 13-26-3"
                   + " 6-7-2 13-6-3 13-8-3",
    /* 1989 */ "15-1-2 18-20-0 4-5-2 8-2-0 4-18-2 8-15-0 8-4-2 13-22-0 9-26-0 21-7-0 25-10-1 21-9-1"
                   + " 13-25-0 13-21-0 8-13-0",
    /* 1990 */ "18-2-2 8-11-0 20-5-2 4-15-1 4-20-1 8-18-1 8-4-3 22-6-0 24-7-0 13-10-1 21-26-2"
                   + " 22-24-3 21-13-1 22-21-2 8-22-1",
    /* 1991 */ "4-18-0 20-15-0 2-11-2 8-1-2 4-20-1 8-2-2 4-8-0 13-10-0 26-21-1 9-24-1 22-25-2"
                   + " 13-9-1 22-26-1 13-22-2 4-13-1",
    /* 1992 */ "2-11-0 5-17-1 4-14-0 18-8-2 5-2-3 4-18-3 4-5-2 25-9-1 22-13-1 21-24-0 26-12-2"
                   + " 22-21-1 26-25-1 22-26-2 4-22-2",
    /* 1993 */ "3-2-1 5-17-2 4-1-0 18-11-1 18-3-1 4-5-0 4-18-2 10-12-2 24-22-1 21-13-2 25-26-2"
                   + " 25-10-3 21-24-2 21-25-3 4-21-2",
    /* 1994 */ "1-14-2 11-19-0 4-5-0 18-17-1 18-4-3 11-1-2 18-11-3 26-24-1 7-25-2 10-22-1 21-9-0"
                   + " 10-21-3 26-7-3 10-26-1 10-18-3",
    /* 1995 */ "11-1-0 18-5-1 4-3-1 19-2-1 11-18-3 19-4-2 19-11-3 13-25-1 10-26-2 21-22-0 24-7-0"
                   + " 24-13-2 10-21-3 10-24-2 10-19-0",
    /* 1996 */ "18-5-0 1-11-2 4-14-0 19-8-0 4-18-1 19-1-1 4-19-0 10-13-1 26-22-2 24-21-1 25-23-1"
                   + " 25-10-0 26-24-2 25-26-3 4-25-2",
    /* 1997 */ "14-19-2 18-3-0 1-8-2 4-27-0 4-1-1 14-18-3 4-14-1 10-16-0 26-12-0 13-22-1 25-21-2"
                   + " 26-13-1 10-25-3 26-10-2 4-26-2",
    /* 1998 */ "3-1-1 11-5-1 4-17-0 18-14-2 4-3-1 11-18-1 4-11-3 24-21-1 26-10-2 13-22-1 25-16-2"
                   + " 13-25-1 26-24-1 26-13-0 4-26-2",
    /* 1999 */ "1-8-2 18-14-2 11-15-0 20-19-1 11-20-0 18-1-0 18-11-2 22-21-0 26-23-2 13-10-1"
                   + " 24-16-1 24-13-0 22-26-2 24-22-0 24-18-1",
    /* 2000 */ "20-3-1 14-8-0 11-15-2 18-28-0 11-20-2 18-14-3 11-18-2 21-24-1 26-25-2 13-23-2"
                   + " 22-16-1 13-21-1 22-26-1 13-22-3 13-11-2",
    /* 2001 */ "3-14-0 20-11-1 15-19-1 28-18-2 15-3-3 20-28-3 20-15-3 24-16-1 6-26-2 13-22-0"
                   + " 23-21-1 24-6-1 13-23-0 13-24-0 13-20-1",
    /* 2002 */ "3-19-1 17-11-2 2-20-2 8-28-2 2-8-1 17-3-1 17-2-2 23-26-1 24-25-2 6-16-0 13-22-0"
                   + " 23-6-1 13-24-1 13-23-3 13-17-0",
    /* 2003 */ "2-11-2 17-15-2 8-19-3 20-3-2 17-2-0 8-20-2 17-8-0 6-22-3 23-26-1 24-21-2 13-16-2"
                   + " 24-13-2 6-23-3 24-6-2 24-17-2",
    /* 2004 */ "11-2-0 17-18-0 8-15-1 14-3-3 8-17-3 11-14-2 8-11-2 13-10-1 24-29-0 16-7-1 23-6-1"
                   + " 13-24-2 16-23-3 13-16-2 8-13-1",
    /* 2005 */ "11-2-3 8-20-1 27-4-2 14-17-0 14-27-0 8-11-2 8-14-3 6-10-3 25-23-1 21-29-0 24-7-1"
                   + " 24-25-2 21-6-2 24-21-1 24-8-3",
    /* 2006 */ "5-27-2 14-4-2 8-15-1 17-11-2 8-5-3 14-17-1 14-8-2 12-7-1 24-23-2 6-29-0 21-13-3"
                   + " 6-24-3 21-12-3 6-21-2 14-6-2",
    /* 2007 */ "4-14-0 8-19-0 17-28-2 5-27-0 8-4-2 5-17-2 5-8-2 26-10-3 9-6-2 21-13-1 24-7-1"
                   + " 24-21-2 26-9-1 24-26-1 24-5-0",
    /* 2008 */ "5-27-2 2-1-3 8-20-2 19-28-1 8-19-1 2-5-3 2-8-2 26-10-2 3-6-1 24-21-1 13-7-0 24-3-3"
                   + " 13-26-2 13-24-1 2-13-2",
  };

  private static final class Series {
    final String winner, loser, stage;
    final int wins, losses;
    final List<Match> games = new ArrayList<>();

    Series(int year, int index, String token) {
      String[] fields = token.split("-");
      winner = fields[0];
      loser = fields[1];
      losses = Integer.parseInt(fields[2]);
      int round = index % 7;
      stage =
          index == 14
              ? "nba-finals"
              : (index < 7 ? "east-" : "west-")
                  + (round < 4 ? "first-round" : round < 6 ? "semifinals" : "finals");
      wins = toWin(year, stage);
    }

    void publish(int year, Explorer.Data data) {
      Collections.sort(games, (a, b) -> Long.compare(a.start, b.start));
      int won = 0, lost = 0;
      List<Match> verified = new ArrayList<>();
      boolean complete = games.size() == wins + losses;
      for (Match m : games) {
        boolean home = m.home.id.equals(winner);
        if (home == (m.home.score > m.away.score)) won++;
        else lost++;
        boolean last = won == wins && lost == losses;
        if (won > wins || lost > losses || won == wins && !last) complete = false;
        verified.add(
            withSeries(m, year, stage, home ? won : lost, home ? lost : won, last ? winner : ""));
      }
      if (complete && won == wins && lost == losses) data.games.addAll(verified);
      else {
        // Missing dates must not turn an observed subset into a numbered or clinching game.
        data.partial = true;
        for (Match m : games) data.games.add(withSeries(m, year, stage, -1, -1, ""));
      }
    }
  }

  static boolean archived(int year) {
    return year >= FIRST && year < FIRST + SERIES.length;
  }

  static void reconcile(int year, Explorer.Data data) {
    if (!archived(year)) return;
    Map<String, Series> pairs = new HashMap<>();
    String[] tokens = SERIES[year - FIRST].split(" ");
    for (int i = 0; i < tokens.length; i++) {
      Series series = new Series(year, i, tokens[i]);
      pairs.put(key(series.winner, series.loser), series);
    }
    NbaPlayoffCorrections.apply(year, data.games);
    Set<String> seen = new HashSet<>();
    for (Match m : data.games) {
      Series series = pairs.get(key(m.home.id, m.away.id));
      if (series == null
          || m.state != Match.State.FINAL
          || !m.scored()
          || m.home.score == m.away.score) continue;
      if (seen.add(m.key)) series.games.add(m);
    }
    data.games.clear();
    for (Series series : pairs.values()) series.publish(year, data);
  }

  private static String key(String a, String b) {
    return a.compareTo(b) < 0 ? a + "/" + b : b + "/" + a;
  }

  private static Match withSeries(
      Match m, int year, String stage, int home, int away, String winner) {
    return new Match(
        m.league,
        m.id,
        m.start,
        m.state,
        m.phase,
        m.clock,
        m.period,
        m.home,
        m.away,
        m.venue,
        m.background,
        m.logo,
        m.darkLogo,
        new GameInfo(year, stage, 0, home, away, winner, ""));
  }
}
