package tv.sportdeck;

import static tv.sportdeck.League.*;
import static tv.sportdeck.Rankings.Metric.*;

import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Small, explicit online check. No network requests in the fixture suite. */
public final class RankingSeasonProbe {
  private static void badge(Rankings ranks, String id, String name, String code)
      throws IOException {
    for (Rankings.Page page : ranks.pages)
      for (Rankings.Row row : page.rows) {
        Match.Team team = row.team;
        if (!id.equals(team.id)) continue;
        if (!name.equals(team.en) || !team.logo.endsWith("/" + code + "-" + ranks.edition + ".png"))
          throw new IOException("Unexpected archived team or badge " + team.en);
        Web.Response image = Web.logo(team.logo, null);
        if (ImageIO.read(new ByteArrayInputStream(image.bytes)) == null)
          throw new IOException("Unreadable badge " + team.en);
        System.out.println("Verified " + team.en + " " + code + "-" + ranks.edition);
        return;
      }
    throw new IOException("Missing archived team " + name);
  }

  public static void main(String[] args) throws Exception {
    EspnFeed feed =
        new EspnFeed(new Catalog(new FileInputStream("app/src/main/assets/names.tsv")), null);
    int failures = 0;
    List<String> requests =
        args.length > 0
            ? Arrays.asList(args)
            : Arrays.asList(
                "NBA:2024:TABLE",
                "NBA:2024:PTS",
                "NBA:1998:TABLE",
                "NBA:1998:PTS",
                "PREMIER:2024:TABLE",
                "PREMIER:2016:TABLE",
                "PREMIER:2016:GOALS",
                "PREMIER:2024:ASSISTS",
                "WORLD:2022:TABLE",
                "WORLD:2022:GOALS",
                "CHAMPIONS:2024:TABLE",
                "CHAMPIONS:2025:TABLE",
                "CHAMPIONS:2025:GOALS",
                "FA_CUP:2024:GOALS");
    for (String request : requests) {
      String[] parts = request.split(":");
      League l = League.valueOf(parts[0]);
      int year = Integer.parseInt(parts[1]);
      Rankings.Metric m = Rankings.Metric.valueOf(parts[2]);
      try {
        Rankings ranks = feed.rankings(l, m, year);
        if (ranks.edition != year
            || !ranks.season.equals(RankingSeason.label(l, year))
            || ranks.pages.isEmpty()) throw new IOException("Empty or unexpected edition");
        Rankings.Row leader = ranks.pages.get(0).rows.get(0);
        if (l == NBA && m == TABLE) {
          if (year == 1998) badge(ranks, "25", "Seattle SuperSonics", "SEA");
          if (year >= 2005 && year <= 2014) badge(ranks, "30", "Charlotte Bobcats", "CHA");
          if (year == 2015) badge(ranks, "30", "Charlotte Hornets", "CHO");
        }
        if (l == PREMIER && year == 2016 && m == TABLE && !leader.team.id.equals("375")
            || l == PREMIER && year == 2016 && m == GOALS && !leader.athlete.id.equals("142200")
            || l == NBA && year == 2024 && m == PTS && !leader.athlete.id.equals("3945274")
            || l == WORLD && year == 2022 && m == GOALS && !leader.athlete.id.equals("231388"))
          throw new IOException("Unexpected season leader");
        System.out.println(
            request
                + " "
                + ranks.season
                + " "
                + ranks.pages.size()
                + " pages "
                + leader.team.en
                + " "
                + leader.player);
      } catch (IOException failure) {
        failures++;
        System.out.println(request + " " + failure);
      }
    }
    if (failures > 0) throw new IOException(failures + " historical requests failed");
    System.out.println("PASS: " + requests.size() + " historical rankings");
  }
}
