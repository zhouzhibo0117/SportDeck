package tv.sportdeck;

import static tv.sportdeck.League.NBA;
import static tv.sportdeck.Rankings.Metric.*;

import java.io.*;
import java.util.*;

/** Optional network check for full seasons, the latest regular season and known edge cases. */
public final class NbaTotalsProbe {
  public static void main(String[] args) throws Exception {
    EspnFeed feed =
        new EspnFeed(new Catalog(new FileInputStream("app/src/main/assets/names.tsv")), null);
    int n = 0, failures = 0;
    if (args.length == 0)
      args =
          new String[] {
            "1990:TABLE",
            "1990:PTS",
            "1990:PTS_TOTAL",
            "1993:PTS",
            "1998:PTS_TOTAL",
            "1999:PTS",
            "2012:PTS",
            "2020:REB",
            "2021:BLK",
            "2024:PTS_TOTAL",
            "2024:REB_TOTAL",
            "2024:AST_TOTAL",
            "2024:STL_TOTAL",
            "2024:BLK_TOTAL",
            "0:PTS",
            "0:PTS_TOTAL"
          };
    for (String request : args) {
      String[] parts = request.split(":");
      int year = Integer.parseInt(parts[0]);
      Rankings.Metric metric = Rankings.Metric.valueOf(parts[1]);
      try {
        Rankings ranks = feed.rankings(NBA, metric, year);
        verify(ranks.edition == year && ranks.metric == metric && !ranks.pages.isEmpty(), request);
        List<Rankings.Row> rows = new ArrayList<>();
        for (Rankings.Page page : ranks.pages) rows.addAll(page.rows);
        Rankings.Row first = rows.get(0);
        int cell = Rankings.Metric.forLeague(NBA).indexOf(metric.average());
        if (metric == TABLE) {
          verify(year != 1990 || rows.size() == 27, "all 27 NBA teams");
        } else {
          Set<String> ids = new HashSet<>();
          double last = Double.POSITIVE_INFINITY;
          int previous = 0;
          verify(rows.size() >= 50, "short list " + rows.size());
          for (int i = 0; i < rows.size(); i++) {
            Rankings.Row row = rows.get(i);
            double score = Double.parseDouble(row.cells[cell]);
            verify(
                ids.add(row.athlete.id) && score <= last, "incorrect order or duplicated player");
            if (metric.isTotal()) {
              verify(row.rank == (score == last ? previous : i + 1), "tie at " + row.rank);
              for (int k = 1; k < 6; k++)
                verify(row.cells[k].matches("[0-9]+|–"), "fractional total");
            }
            last = score;
            previous = row.rank;
          }
          if (year == 1990 && metric.average() == PTS)
            verify(
                first.player.equals("Michael Jordan")
                    && first.cells[cell].equals(metric.isTotal() ? "2753" : "33.6"),
                "1989/90 leader");
          if (year == 2021 && metric == BLK)
            verify(first.player.equals("Myles Turner"), "leader exception");
          if (year == 2024 && metric == PTS_TOTAL)
            verify(
                rows.stream()
                    .anyMatch(
                        r ->
                            r.athlete.id.equals("3059318")
                                && r.cells[1].equals("1353")
                                && r.cells[0].equals("39")),
                "missing unqualified cumulative scorer");
          if (year == 2024 && metric == STL_TOTAL)
            verify(
                first.rank == 1 && rows.get(1).rank == 1 && first.cells[4].equals("150"),
                "joint leaders");
        }
        System.out.println(
            request
                + " "
                + ranks.season
                + " "
                + rows.size()
                + " rows "
                + first.player
                + " "
                + first.team.en
                + " "
                + Arrays.toString(first.cells));
        n++;
      } catch (IOException | RuntimeException ex) {
        System.out.println(request + " " + ex);
        failures++;
      }
    }
    if (failures > 0) throw new IOException(failures + " NBA leader requests failed");
    System.out.println("PASS: " + n + " NBA leader checks");
  }

  private static void verify(boolean ok, String name) throws IOException {
    if (!ok) throw new IOException(name);
  }
}
