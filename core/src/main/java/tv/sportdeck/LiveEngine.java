package tv.sportdeck;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;

/** Foreground-only scheduler. The callback executor must serialize calls on the UI thread. */
public final class LiveEngine {
  private final Feed feed;
  private final StudioEngine studio;
  private final BrowseEngine browser;
  private final ProfileEngine profiles;
  private final DirectoryEngine directory;
  private ExecutorService detailPool;
  private final Deck deck;
  private final Executor ui;
  private final Runnable repaint;
  private final EnumMap<League, Long> due = new EnumMap<>(League.class);
  private final EnumMap<League, Integer> errors = new EnumMap<>(League.class);
  private final EnumSet<League> loading = EnumSet.noneOf(League.class);
  private ExecutorService pool;
  private int session;
  private boolean restored, recentBusy;
  private long recentDue, detailDue;
  private String detailKey = "", desired = "", currentDay = "";
  private Match.State detailState;
  private Future<?> detailTask;
  private int detailSerial, detailFailures;

  public LiveEngine(Feed feed, Deck deck, Executor ui, Runnable repaint) {
    this.feed = feed;
    studio = new StudioEngine(feed, deck, ui, repaint);
    browser = new BrowseEngine(feed, deck, ui, repaint);
    profiles = new ProfileEngine(feed, deck, ui, repaint);
    directory = new DirectoryEngine(feed, deck, ui, repaint);
    this.deck = deck;
    this.ui = ui;
    this.repaint = repaint;
  }

  public void resume() {
    if (pool != null) return;
    pool = Executors.newFixedThreadPool(4);
    session++;
    deck.moments.resume();
    // Returning from video should not start another batch of still-fresh competitions.
    // Honor successful deadlines only, and never delay a retry, date rollover or clock reset.
    long now = System.currentTimeMillis();
    if (!Dates.eventDate(now, 0).equals(currentDay)) due.clear();
    else
      for (League l : League.ALL)
        if (errors.containsKey(l) || deck.boards.fetched(l) > now) due.remove(l);
    loading.clear();
    errors.clear();
    recentBusy = false;
    desired = "";
    detailDue = 0;
    if (!restored) {
      int token = session;
      pool.execute(
          () -> {
            List<Feed.Saved> saved = feed.restore();
            if (!saved.isEmpty())
              post(
                  token,
                  () -> {
                    restored = true;
                    if (deck.boards.restore(saved)) updated();
                  });
          });
    }
    tick(System.currentTimeMillis());
  }

  public void stop() {
    studio.stop();
    deck.studio.replay.playing = false;
    browser.stop();
    profiles.stop();
    directory.stop();
    if (detailPool != null) detailPool.shutdownNow();
    detailPool = null;
    session++;
    detailSerial++;
    if (pool != null) pool.shutdownNow();
    pool = null;
    detailTask = null;
  }

  public void retry() {
    due.clear();
    detailDue = 0;
    tick(System.currentTimeMillis());
  }

  public void tick(long now) {
    if (pool == null) return;
    if (deck.library.playback.tick(deck, now)) updated();
    Match visible = deck.current();
    if (visible != null) refresh(visible.league, now);
    for (League l : League.values()) if (visible == null || l != visible.league) refresh(l, now);
    String today = Dates.eventDate(now, 0);
    if (!today.equals(currentDay)) {
      recentDue = 0;
      currentDay = today;
    }
    if (!recentBusy && recentDue <= now) previousNba(now);
    checkDetail(now);
  }

  private void refresh(League league, long now) {
    Long next = due.get(league);
    if (!loading.contains(league) && (next == null || next <= now)) request(league);
  }

  private void post(int token, Runnable event) {
    ui.execute(
        () -> {
          if (token == session && pool != null) event.run();
        });
  }

  private void updated() {
    deck.reconcile(System.currentTimeMillis());
    repaint.run();
  }

  private void request(League league) {
    int token = session;
    loading.add(league);
    pool.execute(
        () -> {
          try {
            List<Match> games = feed.board(league, "");
            long at = System.currentTimeMillis();
            post(
                token,
                () -> {
                  loading.remove(league);
                  errors.remove(league);
                  due.put(league, at + Refresh.next(games, at));
                  deck.moments.change(league, games, at);
                  deck.boards.replace(league, games, at);
                  updated();
                  checkDetail(at);
                });
          } catch (IOException | RuntimeException ex) {
            post(
                token,
                () -> {
                  loading.remove(league);
                  int count = errors.containsKey(league) ? errors.get(league) + 1 : 1;
                  errors.put(league, count);
                  due.put(league, System.currentTimeMillis() + Refresh.backoff(count));
                  deck.moments.failed(league);
                  deck.boards.fail(league);
                  updated();
                });
          }
        });
  }

  private void previousNba(long now) {
    int token = session;
    recentBusy = true;
    String day = Dates.eventDate(now, -1);
    pool.execute(
        () -> {
          try {
            List<Match> games = feed.board(League.NBA, day);
            post(
                token,
                () -> {
                  recentDue = now + 3600000;
                  recentBusy = false;
                  deck.boards.recent(games, System.currentTimeMillis());
                  updated();
                });
          } catch (IOException | RuntimeException ex) {
            post(
                token,
                () -> {
                  recentDue = now + 300000;
                  recentBusy = false;
                });
          }
        });
  }

  /** Cancels obsolete requests. A queued result has to match both the session and the selection. */
  public void checkDetail(long now) {
    if (pool == null) return;
    studio.check(now);
    browser.check(now);
    profiles.check();
    directory.check();
    Match choice = deck.page == Deck.Page.DETAIL ? deck.current() : null;
    Match selected =
        deck.library.playback.protectedScore(choice) ? null : ViewerPlayback.original(choice);
    String next = selected == null ? "" : selected.key;
    if (!desired.equals(next) || selected != null && detailState != selected.state) {
      if (detailTask != null) detailTask.cancel(true);
      detailTask = null;
      detailSerial++;
      desired = next;
      detailDue = 0;
      detailFailures = 0;
      if (selected != null) {
        Match.Detail last = deck.boards.details(selected);
        if (last != null && selected.state == detailState && selected.key.equals(detailKey))
          detailDue = last.fetched + (selected.live() ? 15000 : 60000);
        detailState = selected.state;
      }
    }
    if (selected == null || detailTask != null || now < detailDue) return;
    if (deck.boards.details(selected) == null) deck.boards.detailError = "";
    int seq = ++detailSerial, token = session;
    if (detailPool == null) detailPool = Executors.newSingleThreadExecutor();
    detailTask =
        detailPool.submit(
            () -> {
              try {
                Match.Detail info = feed.detail(selected);
                post(
                    token,
                    () -> {
                      if (seq != detailSerial) return;
                      detailTask = null;
                      if (!info.key.equals(selected.key) || !deck.boards.mergeDetail(info)) return;
                      detailKey = selected.key;
                      detailFailures = 0;
                      detailDue =
                          info.fetched
                              + (selected.live()
                                  ? 15000
                                  : selected.state == Match.State.FINAL ? 900000 : 90000);
                      deck.detailControls.restorePlayer();
                      deck.moments.detail(selected, info, System.currentTimeMillis());
                      profiles.check();
                      updated();
                    });
              } catch (IOException | RuntimeException ex) {
                post(
                    token,
                    () -> {
                      if (seq != detailSerial) return;
                      detailTask = null;
                      detailDue = System.currentTimeMillis() + Refresh.backoff(++detailFailures);
                      deck.boards.detailError = selected.key;
                      updated();
                    });
              }
            });
  }
}
