package tv.sportdeck;

import java.io.*;
import java.util.*;

/** Opt-in catalog audit. Uses the same scoreboard and summary endpoints as the TV. */
public final class ClassicProbe {
  private static void verify(boolean condition, String field) throws IOException {
    if (!condition) throw new IOException("Unverified " + field);
  }

  private static void check(Classics.Entry entry, Match game, Match.Detail detail)
      throws IOException {
    Match saved = entry.game;
    verify(game.key.equals(saved.key) && game.key.equals(detail.key), "game");
    verify(game.start == saved.start && game.state == Match.State.FINAL, "date or status");
    verify(game.period == saved.period && game.phase.equals(saved.phase), "period");
    verify(
        game.context.year == saved.context.year
            && game.context.leg == saved.context.leg
            && game.context.home == saved.context.home
            && game.context.away == saved.context.away,
        "edition or series");
    for (int slot = 0; slot < 2; slot++) {
      Match.Team team = game.teamAt(slot), original = saved.teamAt(slot);
      verify(
          original.id.equals(team.id)
              && original.score == team.score
              && original.pens == team.pens
              && original.periods.equals(team.periods),
          "team or score");
      for (String key : original.stats.keySet())
        verify(original.stats.get(key).equals(team.stats.get(key)), "team " + key);
      Subject star = entry.cards[slot + 1];
      verify(star.team.id.equals(team.id), "player-team link");
      Match.Player found = null;
      for (Match.Player p : detail.sides[game.sideAt(slot)].players)
        if (p.id.equals(star.player.id)) found = p;
      verify(found != null && found.en.equals(star.player.en), "player " + star.key);
      verify(found.stats.length >= 3, "player line");
      for (int j = 0; j < 3; j++)
        verify(found.stats[j].equals(star.player.stats[j]), "player " + star.key + " field " + j);
    }
  }

  public static void main(String[] args) throws Exception {
    Catalog names = new Catalog(new FileInputStream("app/src/main/assets/names.tsv"));
    EspnFeed feed = new EspnFeed(names, null);
    Set<String> only = new HashSet<>(Arrays.asList(args));
    int count = 0, failures = 0;
    for (Classics.Entry entry : new Classics(names).entries) {
      Match m = entry.game;
      if (args.length > 0 && !only.remove(m.key)) continue;
      try {
        Match current = null;
        for (Match candidate : feed.board(m.league, Dates.eventDate(m.start, 0)))
          if (candidate.key.equals(m.key)) current = candidate;
        verify(current != null, "scoreboard");
        check(entry, current, feed.detail(current));
        count++;
        System.out.println(m.key + " " + m.teamAt(0).en + " " + m.displayScore() + " " + m.teamAt(1).en);
      } catch (IOException ex) {
        failures++;
        System.err.println(m.key + " " + ex.getMessage());
      }
    }
    if (!only.isEmpty()) throw new IllegalArgumentException("Unknown games " + only);
    if (failures > 0) throw new IOException(failures + " classic checks failed");
    System.out.println("Verified " + count + " games and " + count * 2 + " player performances");
  }
}
