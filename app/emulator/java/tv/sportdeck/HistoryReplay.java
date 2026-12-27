package tv.sportdeck;

import android.content.res.AssetManager;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Replay only responses captured by the host, through the installed APK's Android JSON parser. */
final class HistoryReplay {
  private final EmulatorSuite suite;
  private final AssetManager assets;
  private final DesktopSurface canvas = new DesktopSurface();
  private final List<String> unavailable = new ArrayList<>(), empty = new ArrayList<>();
  private final Map<String, String> expected = new HashMap<>();
  private int missing, pages, rows, queries, populated;

  HistoryReplay(EmulatorSuite suite) {
    this.suite = suite;
    assets = suite.getContext().getAssets();
  }

  private void frame(Deck d) {
    canvas.labels.clear();
    canvas.requested.clear();
    new DeckPainter(canvas, d, RankingAudit.AT).draw();
    if (!canvas.balanced() || canvas.focusCount != 1 || canvas.labels.isEmpty())
      throw new AssertionError("Empty or unfocused table");
    canvas.textBounds.check(164, 954);
  }

  private void table(Deck d, Rankings result, String id) {
    Browse b = d.browse;
    int total = 0;
    for (Rankings.Page page : result.pages) {
      total += page.rows.size();
      for (Rankings.Row r : page.rows) {
        if (r.team == null
            || r.team.id.isEmpty()
            || result.metric != Rankings.Metric.TABLE && r.athlete == null)
          throw new AssertionError("Unidentified ranking record " + id);
      }
    }
    if (!Integer.toString(total).equals(expected.get(id)))
      throw new AssertionError(
          "Android returned " + total + " for " + id + ", desktop " + expected.get(id));
    if (total == 0) empty.add(id);
    else populated++;
    rows += total;
    pages += result.pages.size();
    for (int variant = 0; variant < 4; variant++) {
      d.english = (variant & 1) != 0;
      d.appearance = variant == 1 || variant == 2 ? 1 : 2;
      d.largeRankings(variant >= 2);
      b.replaceRanking(d, result, RankingAudit.AT);
      b.page = 0;
      frame(d);
      if (total == 0) continue;
      d.input(Deck.Key.DOWN, RankingAudit.AT);
      int visible = 0;
      for (int i = 0; i < b.pages(); i++) {
        if (i > 0) d.input(Deck.Key.NEXT, RankingAudit.AT);
        if (d.pick < 0 || b.page != i || d.rankingRows().isEmpty())
          throw new AssertionError("Missing page " + i);
        visible += d.rankingRows().size();
        frame(d);
      }
      if (visible != total) throw new AssertionError("Rows lost on resize");
      d.input(Deck.Key.BACK, RankingAudit.AT);
    }
  }

  int run() throws Exception {
    try (BufferedReader reader =
        new BufferedReader(
            new InputStreamReader(assets.open("rankings/results.tsv"), StandardCharsets.UTF_8))) {
      String line;
      while ((line = reader.readLine()) != null) {
        String[] cells = line.split("\t");
        if (cells.length != 2 || expected.put(cells[0], cells[1]) != null)
          throw new AssertionError("Invalid replay inventory");
      }
    }
    TestData data = new TestData();
    RankingArchive archive =
        new RankingArchive(
            data.names,
            url -> RankingAudit.decode(assets.open("rankings/" + RankingAudit.key(url))));
    Deck d = data.deck;
    d.reduceMotion = true;
    d.go(Deck.SECTIONS.indexOf(Deck.Page.RANKINGS), RankingAudit.AT);
    for (League l : League.ALL) {
      int start = queries;
      d.browse.enter(l);
      for (int year : RankingSeason.years(l, RankingAudit.AT)) {
        d.browse.chooseSeason(year);
        for (Rankings.Metric m : RankingAudit.metrics(l)) {
          String id = l + " " + year + " " + m;
          if (!expected.containsKey(id)) {
            missing++;
            continue;
          }
          queries++;
          d.data.table(Rankings.Metric.forLeague(l).indexOf(m.average()));
          if (d.browse.totals != m.isTotal() && d.browse.nbaPlayers()) d.browse.toggleBasis();
          if (d.browse.metric() != m) throw new AssertionError(id + " unexpected metric");
          try {
            Rankings ranks = archive.load(l, m, year);
            if (ranks.metric != m || ranks.league != l || ranks.edition != year)
              throw new AssertionError("Mixed ranking");
            table(d, ranks, id);
          } catch (IOException problem) {
            if (!"unavailable".equals(expected.get(id)))
              throw new AssertionError("Missing or rejected " + id, problem);
            unavailable.add(id);
            d.browse.reset();
            d.browse.failed = 1;
            frame(d);
            d.input(Deck.Key.OK, RankingAudit.AT);
            if (!d.browse.retry) throw new AssertionError("Retry missing " + id);
          } catch (Throwable e) {
            throw new AssertionError(id + " page " + d.browse.page + " English " + d.english, e);
          }
        }
      }
      android.util.Log.i("SportDeckQA", "replayed " + l + " queries " + queries + " rows " + rows);
      suite.report.append(l).append(" ").append(queries - start).append(" queries\n");
    }
    if (expected.size() != queries || populated == 0 || missing > 0)
      throw new AssertionError("Incomplete history inventory " + missing + " missing");
    suite
        .report
        .append("populated ")
        .append(populated)
        .append(" pages ")
        .append(pages)
        .append(" rows ")
        .append(rows)
        .append(" empty ")
        .append(empty.size())
        .append(" unavailable ")
        .append(unavailable.size())
        .append("\n");
    return queries;
  }
}
