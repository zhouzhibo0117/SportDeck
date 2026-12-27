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
  private int serial, revision;
  private final Set<String> fetching = new HashSet<>();
  private Rankings deferred;
  private long deferredAt;
  private long due;
  private final Cache<Explorer.Data> periods = new Cache<>(56);
  private GamePeriod selectedPeriod;
  private final Cache<Rankings> tables = new Cache<>(16);
  private InForm.Leaders form;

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

  private void cancelJobs() {
    serial++;
    for (Future<?> f : jobs) f.cancel(true);
    jobs.clear();
    fetching.clear();
    form = null;
  }

  private void cancel() {
    cancelJobs();
    deferred = null;
    active = "";
    browse.pending = 0;
    deck.timeline.pending = 0;
    selectedPeriod = null;
  }

  void stop() {
    cancel();
    if (pool != null) pool.shutdownNow();
    pool = null;
  }

  void check(long now) {
    InForm.Leaders visible = visibleLeaders();
    if (form != null && form != visible) cancelJobs();
    if (deck.page == Deck.Page.SCHEDULE
        && deck.studio.screen == null
        && deck.directory.current == null) {
      if (deck.navigation || deck.menu.active()) {
        if (!active.isEmpty()) cancel();
        return;
      }
      schedule(now);
      return;
    }
    if (deck.page != Deck.Page.RANKINGS) {
      if (!active.isEmpty()) cancel();
      if (visible != null && visible != form) loadLeaders(visible, now);
      return;
    }
    if (deck.data.view == DataHub.AWARDS || deck.data.view == DataHub.CHAMPIONS) return;
    if (deck.data.view == DataHub.BOOK) {
      if (deck.directory.current != null || deck.studio.screen != null || deck.navigation) {
        if (!active.isEmpty()) cancel();
      } else squads(deck.data.book);
      return;
    }
    League league = browse.league;
    String key = league.key + "/" + browse.metric().name() + "/" + browse.season;
    boolean sameSelection = revision == browse.revision && key.equals(active);
    if (sameSelection && deferred != null && !deck.motion.settling(now) && !deck.menu.active()) {
      browse.replaceRanking(deck, deferred, deferredAt);
      deferred = null;
      repaint.run();
    }
    boolean retry = browse.retry;
    if (sameSelection && !retry && (browse.pending > 0 || now < due)) return;
    cancel();
    revision = browse.revision;
    active = key;
    browse.retry = false;
    browse.failed = 0;
    due = now + 300000L;
    loadRankings(league, browse.metric(), browse.season, key, now, retry);
  }

  private void squads(SquadBook book) {
    League league = book.league;
    int year = book.edition;
    String key = "squads/" + book.generation + "/" + (book.historical() ? 0 : book.club);
    if (!key.equals(active)) {
      cancel();
      active = key;
    }
    SquadFeed source = feed.squads();
    SquadFeed.Clubs clubs = book.clubs;
    if (source == null) {
      if (clubs == null) book.accept(null);
      for (Match.Team t : book.clubs.teams) if (!book.done(t.id)) book.failed.add(t.id);
      return;
    }
    if (clubs == null) {
      if (fetching.add("clubs"))
        enqueue(
            () -> source.clubs(league, year, feed),
            (value, at) -> {
              fetching.clear();
              book.accept(value);
              check(at);
              repaint.run();
            });
      return;
    }
    if (book.historical()) {
      if (clubs.teams.isEmpty()
          || !book.squads.isEmpty()
          || !book.failed.isEmpty()
          || !fetching.add("history")) return;
      enqueue(
          () -> source.historical(year, clubs),
          (value, at) -> {
            fetching.clear();
            for (Match.Team t : clubs.teams)
              book.receive(t, value == null ? null : value.byTeam.get(t.id));
            book.refresh();
            repaint.run();
          });
      return;
    }
    int last = book.club > 0 ? book.club : Math.min(book.count(), book.limit);
    for (int i = Math.max(1, book.club); i <= last && fetching.size() < 2; i++) {
      Match.Team t = book.team(i);
      if (book.done(t.id) || !fetching.add(t.id)) continue;
      enqueue(
          () -> source.roster(league, t.id, year, clubs.providerYear),
          (value, at) -> {
            fetching.remove(t.id);
            book.receive(t, value);
            book.refresh();
            check(at);
            repaint.run();
          });
    }
  }

  private interface Task<T> {
    T load() throws IOException;
  }

  private interface Result<T> {
    void accept(T value, long at);
  }

  private <T> void fetch(Task<T> task, Result<T> result) {
    int expected = revision;
    browse.pending++;
    enqueue(
        task,
        (answer, at) -> {
          if (expected != browse.revision) return;
          browse.pending--;
          if (answer == null) browse.failed++;
          else result.accept(answer, at);
          if (browse.failed > 0) due = Math.min(due, at + 30000L);
          repaint.run();
        });
  }

  private <T> void enqueue(Task<T> task, Result<T> result) {
    if (pool == null) {
      pool = new ScheduledThreadPoolExecutor(3);
      pool.setRemoveOnCancelPolicy(true);
    }
    int token = serial;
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
                    if (token == serial) result.accept(answer, System.currentTimeMillis());
                  });
            },
            170,
            TimeUnit.MILLISECONDS));
  }

  private InForm.Leaders visibleLeaders() {
    if (deck.page != Deck.Page.DISCOVER
        || deck.navigation
        || deck.directory.current != null
        || deck.studio.screen != null
        || deck.menu.active()
        || deck.discover.form == null) return null;
    return deck.discover.form.leaders;
  }

  // Share only the transport and current-season cache. Discover never publishes a browse selection.
  private void loadLeaders(InForm.Leaders sample, long now) {
    form = sample;
    sample.started = true;
    for (League league : sample.pending.clone()) {
      Rankings.Metric metric = league.basketball() ? Rankings.Metric.PTS : Rankings.Metric.GOALS;
      String key = league.key + "/" + metric.name() + "/0";
      Entry<Rankings> saved = tables.get(key);
      if (saved != null && now >= saved.at && now - saved.at < 300000L) {
        sample.received(league, saved.value);
        continue;
      }
      enqueue(
          () -> ranking(league, metric, 0),
          (response, at) -> {
            if (sample != visibleLeaders()) return;
            if (response != null) tables.put(key, new Entry<>(response, at));
            sample.received(league, response);
            repaint.run();
          });
    }
  }

  private Rankings ranking(League league, Rankings.Metric metric, int season) throws IOException {
    Rankings result = feed.rankings(league, metric, season);
    if (result.league != league || result.metric != metric || result.edition != season)
      throw new IOException("Unexpected ranking response");
    return result;
  }

  private void loadRankings(
      League league, Rankings.Metric metric, int season, String key, long now, boolean retry) {
    Entry<Rankings> saved = tables.get(key);
    if (saved != null) {
      show(saved.value, saved.at);
      if (!retry && now >= saved.at && now - saved.at < 300000L) {
        due = Math.min(due, saved.at + 300000L);
        return;
      }
    }
    fetch(
        () -> ranking(league, metric, season),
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

  static Explorer.Data mergePeriod(League league, Explorer.Data prior, Explorer.Data response) {
    if (prior == null || response == null || !response.partial) return response;
    Map<String, Match> rows = new LinkedHashMap<>();
    for (Match m : prior.games) if (m.league == league) rows.put(m.key, m);
    for (Match m : response.games) if (m.league == league) rows.put(m.key, m);
    Explorer.Data merged = new Explorer.Data();
    merged.games.addAll(rows.values());
    merged.partial = true;
    return merged;
  }

  private void schedule(long now) {
    GameTimeline t = deck.timeline;
    t.ensure(now);
    GamePeriod period = t.period;
    int filter = deck.filter;
    String selection = "games/" + filter;
    if (period == selectedPeriod
        && selection.equals(active)
        && !t.retry
        && (t.pending > 0 || now < due)) return;
    cancel();
    selectedPeriod = period;
    active = selection;
    long ttl = period.contains(now) ? 120000L : period.start > now ? 600000L : 3600000L;
    due = now + ttl;
    League one = t.retryOne;
    t.retryOne = null;
    t.retry = false;
    if (one == null) t.failures.clear();
    else t.failures.remove(one);
    t.failed = t.failures.size();
    if (t.failed > 0) due = Math.min(due, now + 30000L);
    for (League league : League.ALL) {
      if (filter != 0 && league.position() + 1 != filter || one != null && one != league) continue;
      String key = league.key + "/" + period.start + "/" + period.end;
      Entry<Explorer.Data> saved = periods.get(key);
      if (saved != null) {
        t.publish(league, saved.value.games, saved.at);
        if (!saved.value.partial && now >= saved.at && now - saved.at < ttl) {
          due = Math.min(due, saved.at + ttl);
          continue;
        }
      }
      t.pending++;
      enqueue(
          () -> feed.period(league, period),
          (response, at) -> {
            if (deck.page != Deck.Page.SCHEDULE || t.period != period || deck.filter != filter)
              return;
            t.pending--;
            if (response == null || response.partial) {
              t.failures.add(league);
              t.failed = t.failures.size();
              due = Math.min(due, at + 30000L);
            }
            if (response != null) {
              Explorer.Data result =
                  mergePeriod(league, saved == null ? null : saved.value, response);
              periods.put(key, new Entry<>(result, at));
              t.publish(league, result.games, at);
            }
            deck.reconcile(at);
            repaint.run();
          });
    }
    deck.reconcile(now);
  }
}
