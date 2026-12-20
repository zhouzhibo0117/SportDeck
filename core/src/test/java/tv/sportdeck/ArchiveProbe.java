package tv.sportdeck;

import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Opt-in HTTPS checks of the same provider routes used by the TV. No photos are saved. */
public final class ArchiveProbe {
  public static void main(String[] args) throws Exception {
    Catalog names = new Catalog(new FileInputStream("app/src/main/assets/names.tsv"));
    EspnFeed feed = new EspnFeed(names, null);
    ArchiveFeed a = feed.archive();
    int failures = 0;
    for (League l : new League[] {League.NBA, League.BUNDESLIGA, League.EURO}) {
      String team = l == League.NBA ? "7" : l == League.EURO ? "164" : "132";
      String id = l == League.NBA ? "3936299" : l == League.EURO ? "312146" : "142200";
      try {
        Archive.Roster squad = a.roster(l, team);
        int mapped = 0;
        for (Match.Player p : squad.players) if (!p.photo.isEmpty()) mapped++;
        Archive.Season season =
            a.record(l, team, l == League.NBA ? 2023 : l == League.EURO ? 2024 : 2025);
        Archive.Bio bio = a.biography(l, id);
        Profile p = feed.profile(l, id);
        List<Archive.Season> seasons = a.seasons(l, id, team);
        System.out.println(
            l
                + " "
                + squad.players.size()
                + " in roster, "
                + mapped
                + " portrait URLs, record "
                + (season == null ? "missing" : season.label + " " + Arrays.toString(season.values))
                + ", "
                + p.name
                + " "
                + (bio.clubs.size() + bio.national.size() + bio.other.size())
                + " teams, "
                + bio.awards.size()
                + " awards, "
                + seasons.size()
                + " season rows");
        if (season == null || squad.players.isEmpty() || seasons.isEmpty()) failures++;
        if (l == League.EURO) {
          Archive.Identity who = a.identity(l, p);
          if (who == null) throw new IOException("No verified secondary record");
          System.out.println("Verified " + p.name + ", " + a.honours(l, who).size() + " honours");
          photo(who.portrait);
        } else {
          Rankings leaders =
              feed.rankings(l, l.basketball() ? Rankings.Metric.PTS : Rankings.Metric.GOALS);
          Rankings.Row row = leaders.pages.get(0).rows.get(0);
          System.out.println(
              l + " leaders, " + row.athlete.en + " " + row.athlete.id + " team " + row.team.id);
          if (row.athlete.id.isEmpty()) failures++;
          photo(Web.compactPortrait(names.portrait(l, id)));
        }
      } catch (IOException ex) {
        System.err.println(l + " " + ex);
        failures++;
      }
    }
    if (failures > 0) throw new IOException(failures + " archive checks failed");
  }

  private static void photo(String url) throws IOException {
    byte[] image = Web.get(url, true).bytes;
    java.awt.image.BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(image));
    if (decoded == null || decoded.getWidth() < 90) throw new IOException("Unexpected portrait");
    System.out.println("Portrait decoded " + decoded.getWidth() + " x " + decoded.getHeight());
  }
}
