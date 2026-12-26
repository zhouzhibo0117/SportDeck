package tv.sportdeck;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;

/**
 * One request per calendar slice. A failed slice is retryable and never cached as an empty season.
 */
final class SeasonFeed {
  interface Source {
    byte[] read(League league, String date, int limit) throws IOException;
  }

  private final EspnFeed feed;
  private final Source source;
  private final LinkedHashMap<String, Entry> cache = new LinkedHashMap<>(8, .75f, true);
  private static final int LIMIT = 280;
  // The foreground worker parses one slice at a time. Spare readers only overlap the network waits.
  private static final ExecutorService readers =
      new ThreadPoolExecutor(
          0,
          2,
          10,
          TimeUnit.SECONDS,
          new SynchronousQueue<>(),
          r -> {
            Thread t = new Thread(r, "SportDeck-season");
            t.setDaemon(true);
            return t;
          });

  private static final class Entry {
    final Explorer.Data data;
    final long until;

    Entry(Explorer.Data data, long ttl) {
      this.data = data;
      until = System.nanoTime() + ttl * 1000000L;
    }
  }

  SeasonFeed(EspnFeed feed, Source source) {
    this.feed = feed;
    this.source = source;
  }

  Explorer.Data load(League l, int year) throws IOException {
    String key = l.key + "/" + year;
    synchronized (cache) {
      Entry e = cache.get(key);
      if (e != null && System.nanoTime() < e.until) return e.data;
    }
    Batch batch = new Batch(l, year);
    try {
      if (FootballEuro.covers(l, year)) {
        FootballEuro.load(year, batch.data.games);
        batch.loaded++;
      } else if (l.basketball() || l == League.MLS) {
        // The bubble and the following shortened season finished outside the usual spring window.
        int first = l == League.MLS ? 10 : year == 2020 ? 8 : year == 2021 ? 5 : 4;
        int end = first + 2;
        for (int i = first + 1; i <= end; i++) batch.prefetch(batch.month(i));
        for (int i = first; i <= end; i++) {
          int last = batch.slice(batch.month(i));
          // Some 1980s calendars extend past June despite the verified end of the Finals.
          if (l.basketball() && !NbaPlayoffs.archived(year) && last >= first && last < 12)
            end = Math.max(end, last);
        }
      } else {
        int end = BracketSeason.calendarYear(l, year);
        int start = BracketSeason.split(l) ? year - 1 : end;
        if (BracketSeason.qualifiers(l)) {
          if (BracketSeason.earlierQualifiers(l, year)) end--;
          start = end - 1;
        }
        // The C/D play-offs can fall in March after the Nations League finals.
        if (l == League.NATIONS && year >= 2021 && year < Calendar.getInstance().get(Calendar.YEAR))
          end++;
        for (int i = start + 1; i <= end; i++) batch.prefetch(Integer.toString(i));
        for (int i = start; i <= end; i++) batch.slice(Integer.toString(i));
      }
    } finally {
      for (Future<byte[]> request : batch.pending.values()) request.cancel(true);
    }
    if (batch.loaded == 0) throw new IOException("No season data");
    Explorer.Data result = batch.data;
    batch.scores.reconcile(feed, result);
    if (l == League.NBA) NbaPlayoffs.reconcile(year, result);
    Collections.sort(result.games, (a, b) -> Long.compare(a.start, b.start));
    result.tree = new Bracket(l, result.games, result.partial);
    check();
    if (!result.partial && !result.games.isEmpty())
      synchronized (cache) {
        if (cache.size() >= 5 && !cache.containsKey(key))
          cache.remove(cache.keySet().iterator().next());
        cache.put(
            key,
            new Entry(result, year < Calendar.getInstance().get(Calendar.YEAR) ? 3600000 : 180000));
      }
    return result;
  }

  private static void check() throws InterruptedIOException {
    if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
  }

  private final class Batch {
    final League league;
    final int year;
    int loaded;
    final Explorer.Data data = new Explorer.Data();
    final Set<String> seen = new HashSet<>();
    final ArchiveScore scores = new ArchiveScore();

    Batch(League league, int year) {
      this.league = league;
      this.year = year;
    }

    final Map<String, Future<byte[]>> pending = new HashMap<>();

    String month(int month) {
      return String.format(Locale.US, "%04d%02d", year, month);
    }

    void prefetch(String date) throws IOException {
      check();
      try {
        pending.put(date, readers.submit(() -> source.read(league, date, LIMIT)));
      } catch (RejectedExecutionException busy) {
        // A fast season change can leave both readers draining. The foreground worker reads it.
      }
    }

    byte[] read(String date) throws IOException {
      Future<byte[]> request = pending.get(date);
      if (request == null) return source.read(league, date, LIMIT);
      try {
        byte[] result = request.get();
        pending.remove(date);
        return result;
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new InterruptedIOException();
      } catch (ExecutionException e) {
        if (e.getCause() instanceof IOException) throw (IOException) e.getCause();
        throw new IOException("Season request failed", e.getCause());
      }
    }

    int slice(String date) throws IOException {
      check();
      try {
        byte[] bytes = read(date);
        check();
        JSONObject root = Archive.json(bytes);
        int count = root.optJSONArray("events") == null ? 0 : root.optJSONArray("events").length();
        if (count >= LIMIT && date.length() == 4) {
          for (int i = 1; i <= 12; i++) slice(date + String.format(Locale.US, "%02d", i));
          return 0;
        }
        List<Match> games = feed.parseBoard(league, root);
        scores.collect(league, root, year);
        if (count >= LIMIT || games.size() < count) data.partial = true;
        for (Match m : games) {
          if (m.state == Match.State.CANCELLED
              || m.state == Match.State.POSTPONED
              || !BracketSeason.includes(league, year, m)
              || !seen.add(m.key)) continue;
          if (league.basketball() || league == League.MLS) {
            if (!BracketSeason.knockout(m)) continue;
          }
          data.games.add(m);
        }
        loaded++;
        String end = EspnFeed.first(root, "leagues").optString("calendarEndDate");
        if (end.matches(year + "-[0-9]{2}-.*")) {
          int month = Integer.parseInt(end.substring(5, 7));
          return end.startsWith("-01T", 7) ? month - 1 : month;
        }
      } catch (IOException e) {
        check();
        data.partial = true;
      }
      return 0;
    }
  }
}
