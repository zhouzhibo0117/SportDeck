package tv.sportdeck;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * A separate, bounded queue keeps date lookups off the live-score workers. All state lives on the
 * UI thread.
 */
final class BrowseEngine {
  private final Feed feed;
  private final Deck deck;
  private final Browse browse;
  private final Executor ui;
  private final Runnable repaint;
  private final List<Future<?>> jobs = new ArrayList<>();
  private ScheduledThreadPoolExecutor pool;
  private String active = "";
  private int serial;
  private Rankings deferred;
  private long deferredAt;
  private long due;
  private final Cache<List<Match>> days = new Cache<>(56);
  private final Cache<Rankings> tables = new Cache<>(16);

  private static final class Entry<T> {
    final T value;
    final long at;

    Entry(T value, long at) {
      this.value = value;
      this.at = at;
    }
  }

  private static final class Cache<T> extends LinkedHashMap<String, Entry<T>> {
    private final int limit;

    Cache(int limit) {
      super(16, .75f, true);
      this.limit = limit;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<String, BrowseEngine.Entry<T>> entry) {
      return size() > limit;
    }
  }

  BrowseEngine(Feed feed, Deck deck, Executor ui, Runnable repaint) {
    this.feed = feed;
    this.deck = deck;
    this.browse = deck.browse;
    this.ui = ui;
    this.repaint = repaint;
  }

  private void cancel() {
    serial++;
    deferred = null;
    for (Future<?> f : jobs) f.cancel(true);
    jobs.clear();
    active = "";
    browse.pending = 0;
  }

  void stop() {
    cancel();
    if (pool != null) pool.shutdownNow();
    pool = null;
  }

  void check(long now) {
    boolean history = deck.page == Deck.Page.HISTORY;
    if (!history && deck.page != Deck.Page.RANKINGS) {
      if (!active.isEmpty()) cancel();
      return;
    }
    League league = browse.league;
    if (history && (browse.week == null || (browse.weeksAgo == 0 && now >= browse.week.end))) {
      browse.week = new HistoryWeek(now, browse.weeksAgo);
      browse.reset();
      browse.focus = Browse.Focus.OPTIONS;
    } else if (history
        && browse.weeksAgo == 0
        && !Dates.eventDate(now, 0).equals(browse.week.days.get(0))) {
      // Provider midnight can occur in the middle of the viewer's day.
      browse.week = new HistoryWeek(now, 0);
      cancel();
    }
    String key =
        league.key
            + "/"
            + (history ? browse.week.start + "/" + browse.day : browse.metric().name());
    if (deferred != null
        && active.equals(key)
        && !deck.motion.settling(now)
        && !deck.menu.active()) {
      browse.replaceRanking(deck, deferred, deferredAt);
      deferred = null;
      repaint.run();
    }
    boolean retry = browse.retry;
    if (key.equals(active) && !retry && (browse.pending > 0 || now < due)) return;
    cancel();
    active = key;
    browse.retry = false;
    browse.failed = 0;
    if (pool == null) {
      pool = new ScheduledThreadPoolExecutor(3);
      pool.setRemoveOnCancelPolicy(true);
    }
    due = now + (history && browse.weeksAgo == 0 ? 60000L : 300000L);
    if (history) loadWeek(league, now);
    else loadRankings(league, browse.metric(), key, now, retry);
  }

  private interface Task<T> {
    T load() throws IOException;
  }

  private interface Result<T> {
    void accept(T value, long at);
  }

  private <T> void fetch(Task<T> task, Result<T> result) {
    int token = serial;
    browse.pending++;
    jobs.add(
        pool.schedule(
            () -> {
              T value;
              try {
                value = task.load();
              } catch (IOException | RuntimeException failure) {
                value = null;
              }
              final T answer = value;
              ui.execute(
                  () -> {
                    if (token != serial) return;
                    browse.pending--;
                    if (answer == null) browse.failed++;
                    else result.accept(answer, System.currentTimeMillis());
                    if (browse.failed > 0) due = Math.min(due, System.currentTimeMillis() + 30000L);
                    repaint.run();
                  });
            },
            170,
            TimeUnit.MILLISECONDS));
  }

  private void loadRankings(
      League league, Rankings.Metric metric, String key, long now, boolean retry) {
    Entry<Rankings> saved = tables.get(key);
    if (saved != null) {
      show(saved.value, saved.at);
      if (!retry && now >= saved.at && now - saved.at < 300000L) {
        due = Math.min(due, saved.at + 300000L);
        return;
      }
    }
    fetch(
        () -> feed.rankings(league, metric),
        (rankings, at) -> {
          tables.put(key, new Entry<>(rankings, at));
          show(rankings, at);
        });
  }

  private void show(Rankings rankings, long at) {
    if (browse.pages() > 0 && (deck.motion.settling(at) || deck.menu.active())) {
      deferred = rankings;
      deferredAt = at;
    } else {
      deferred = null;
      browse.replaceRanking(deck, rankings, at);
    }
  }

  private void loadWeek(League league, long now) {
    HistoryWeek week = browse.week;
    String today = Dates.eventDate(now, 0);
    for (String day : week.days) {
      String key = league.key + "/" + day;
      Entry<List<Match>> cached = days.get(key);
      long ttl = day.equals(today) || day.equals(Dates.eventDate(now, -1)) ? 60000L : 3600000L;
      if (cached != null && now >= cached.at && now - cached.at < ttl) {
        due = Math.min(due, cached.at + ttl);
        continue;
      }
      fetch(
          () -> feed.board(league, day),
          (games, at) -> {
            days.put(key, new Entry<>(games, at));
            merge(league, week);
          });
    }
    merge(league, week);
  }

  private void merge(League league, HistoryWeek week) {
    Map<String, Match> games = new HashMap<>();
    long at = 0;
    for (String day : week.days) {
      Entry<List<Match>> entry = days.get(league.key + "/" + day);
      if (entry == null) continue;
      at = Math.max(at, entry.at);
      for (Match m : entry.value)
        if (m.league == league
            && week.contains(m)
            && (browse.day.isEmpty() || browse.day.equals(Dates.format(m.start, "yyyyMMdd")))
            && !games.containsKey(m.key)) games.put(m.key, m);
    }
    List<Match> sorted = new ArrayList<>(games.values());
    Collections.sort(
        sorted,
        (a, b) -> a.start == b.start ? a.key.compareTo(b.key) : Long.compare(b.start, a.start));
    if (browse.focus != Browse.Focus.RESULTS) browse.selected = "";
    browse.publish(sorted, at);
    if (deck.studio.atRoot()) deck.studio.rebuild();
  }
}
