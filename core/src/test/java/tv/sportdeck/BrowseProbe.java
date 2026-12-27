package tv.sportdeck;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Explicit network probe, separate from offline checks. Historical games are fixed regression
 * targets.
 */
public final class BrowseProbe {
  public static void main(String[] args) throws Exception {
    EspnFeed feed =
        new EspnFeed(new Catalog(new FileInputStream("app/src/main/assets/names.tsv")), null);
    int checked = 0, empty = 0, failed = 0;
    for (League l : League.values()) {
      for (Rankings.Metric metric : Rankings.Metric.forLeague(l)) {
        try {
          Rankings r = feed.rankings(l, metric);
          int rows = 0;
          for (Rankings.Page p : r.pages) {
            int rank = -1;
            for (Rankings.Row item : p.rows) {
              if (item.rank > 0 && item.rank < rank) throw new IOException("Unsorted ranks");
              rank = item.rank;
              rows++;
            }
          }
          System.out.println(
              l.key + " " + metric + " " + r.season + " rows=" + rows + " pages=" + r.pages.size());
          if (rows == 0
              && (l == League.COUPE
                  || l == League.EURO_QUAL
                  || (l == League.ASIAN && "2027".equals(r.season)))
              && metric != Rankings.Metric.TABLE) {
            empty++;
            continue;
          }
          if (rows == 0) throw new IOException("No rows from provider");
          checked++;
        } catch (IOException e) {
          System.err.println(l + " " + metric + " " + e);
          failed++;
        }
      }
    }
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
    history(feed, League.PREMIER, "401879207");
    history(feed, League.NBA, "401910116");
    if (failed != 0) throw new IOException(failed + " ranking requests returned no usable data");
    System.out.println(
        "PASS: "
            + checked
            + " populated tables, "
            + empty
            + " empty categories and two historical games with team and player"
            + " statistics");
  }

  private static void history(Feed feed, League l, String id) throws Exception {
    // Select the same week, league and chronological list as the TV.
    long now = Dates.parse("2026-12-18T20:12Z");
    Deck deck = new Deck(new Boards());
    deck.input(Deck.Key.UP, now);
    deck.input(Deck.Key.DOWN, now);
    deck.input(Deck.Key.DOWN, now); // Leave the time bar for the competition rail.
    for (int i = 0; i <= l.position(); i++) deck.input(Deck.Key.DOWN, now);
    if (deck.page != Deck.Page.SCHEDULE || deck.timeline.league() != l || !deck.filterFocus)
      throw new IOException("Wrong league in Games");
    BlockingQueue<Runnable> ui = new LinkedBlockingQueue<>();
    BrowseEngine browser = new BrowseEngine(feed, deck, ui::add, () -> {});
    try {
      browser.check(now);
      while (deck.timeline.pending > 0) {
        Runnable event = ui.poll(24, TimeUnit.SECONDS);
        if (event == null) throw new IOException("History timeout");
        event.run();
      }
      System.out.println(
          l
              + " "
              + deck.timeline.period.label(deck.english)
              + " results="
              + deck.list().size()
              + " failed queries="
              + deck.timeline.failed);
      if (deck.timeline.failed > 0) throw new IOException("Incomplete weekly results");
    } finally {
      browser.stop();
    }
    deck.input(Deck.Key.OK, now);
    while (deck.selected(deck.list()) > 0) deck.input(Deck.Key.UP, now);
    for (Match m : deck.list()) {
      if (!m.id.equals(id)) {
        deck.input(Deck.Key.DOWN, now);
        continue;
      }
      deck.input(Deck.Key.OK, now);
      if (!deck.archived() || deck.current() != m) throw new IOException("Wrong result opened");
      if (m.state != Match.State.FINAL || !m.scored()) throw new IOException("Result not final");
      Match.Detail detail = feed.detail(m);
      System.out.println(
          "Result "
              + m.key
              + " "
              + m.score()
              + " stats="
              + detail.sides[0].stats.size()
              + " players="
              + detail.sides[0].players.size()
              + "/"
              + detail.sides[1].players.size());
      for (Match.Side side : detail.sides)
        if (side.players.isEmpty() || side.stats.isEmpty())
          throw new IOException("Missing box score " + m.key);
      return;
    }
    throw new IOException("Missing historical game " + l.key + " " + id);
  }
}
