package tv.sportdeck;

import java.io.*;
import java.util.*;

/** Opt-in checks for the actual team and roster routes. No names or images written to disk. */
public final class SquadProbe {
  public static void main(String[] args) throws Exception {
    EspnFeed feed =
        new EspnFeed(new Catalog(new FileInputStream("app/src/main/assets/names.tsv")), null);
    SquadFeed source = feed.squads();
    int failed = 0;
    for (String test : args) {
      String[] parts = test.split("/");
      League l = League.of(parts[0]);
      int year = Integer.parseInt(parts[1]);
      try {
        SquadFeed.Clubs clubs = source.clubs(l, year, feed);
        if (l == League.NBA && year != 0) {
          SquadFeed.Stints season = source.historical(year, clubs);
          Set<String> players = new HashSet<>();
          for (List<Match.Player> team : season.byTeam.values()) {
            if (team.isEmpty()) throw new IOException("No participants");
            for (Match.Player p : team) players.add(p.id);
          }
          if (players.size() != season.total)
            throw new IOException("Unassigned players " + players.size() + "/" + season.total);
          System.out.println(
              test + " teams=" + clubs.teams.size() + " participants=" + players.size());
        } else {
          int checked = 0, entries = 0;
          Set<String> unique = new HashSet<>();
          for (Match.Team t : clubs.teams) {
            if (parts.length == 3 && !parts[2].equals("all") && !parts[2].equals(t.id)) continue;
            List<Match.Player> roster = source.roster(l, t.id, year, clubs.providerYear);
            entries += roster.size();
            for (Match.Player p : roster) unique.add(p.id);
            checked++;
            if (parts.length == 2) break;
          }
          if (checked == 0) throw new IOException("Missing team");
          System.out.println(
              test
                  + " teams="
                  + clubs.teams.size()
                  + " squads="
                  + checked
                  + " entries="
                  + entries
                  + " unique="
                  + unique.size());
        }
      } catch (Exception e) {
        failed++;
        System.err.println(test + " " + e);
      }
    }
    if (failed != 0) throw new AssertionError(failed + " failures");
  }
}
