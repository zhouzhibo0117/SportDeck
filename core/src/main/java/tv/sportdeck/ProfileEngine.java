package tv.sportdeck;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Demand-load only the two profiles currently in view. Never delay live or historical feeds. */
final class ProfileEngine {
  private final Feed feed;
  private final Deck d;
  private final Executor ui;
  private final Runnable repaint;
  private ScheduledThreadPoolExecutor workers;
  private final List<Future<?>> jobs = new ArrayList<>();
  private String pair = "";
  private int serial;
  private final Set<String> tried = new HashSet<>();

  ProfileEngine(Feed feed, Deck deck, Executor ui, Runnable repaint) {
    this.feed = feed;
    d = deck;
    this.ui = ui;
    this.repaint = repaint;
  }

  private void cancel() {
    serial++;
    for (Future<?> job : jobs) job.cancel(true);
    jobs.clear();
    tried.clear();
    pair = "";
    d.profilePending.clear();
  }

  void stop() {
    cancel();
    if (workers != null) workers.shutdownNow();
    workers = null;
  }

  private void lookup(String key, Profile p, League l, int token) {
    if (workers == null) {
      workers = new ScheduledThreadPoolExecutor(2);
      workers.setRemoveOnCancelPolicy(true);
    }
    jobs.add(
        workers.schedule(
            () -> {
              try {
                Archive.Identity who = feed.archive().identity(l, p);
                ui.execute(
                    () -> {
                      if (token != serial) return;
                      d.directory.identities.put(key, who);
                      repaint.run();
                    });
              } catch (IOException | RuntimeException unavailable) {
                // Optional portrait. A network failure may be retried after changing selections.
              }
            },
            225,
            TimeUnit.MILLISECONDS));
  }

  void check() {
    Match m =
        d.page == Deck.Page.DETAIL && d.tab == 2 && d.directory.current == null
            ? d.current()
            : null;
    Match.Detail info = d.boards.details(m);
    if (info == null || info.pairs() == 0) {
      if (!pair.isEmpty()) cancel();
      return;
    }
    String key =
        m.key
            + "/"
            + d.profiles
            + "/"
            + info.athleteKey(0, d.extra)
            + "/"
            + info.athleteKey(1, d.extra);
    if (!pair.equals(key)) {
      cancel();
      pair = key;
    }
    int token = serial;
    for (int i = 0; i < 2; i++) {
      String id = info.athleteKey(i, d.extra);
      if (!id.matches("[0-9]{1,16}")) continue;
      String cacheKey = m.league.sport() + "." + id;
      Profile profile = d.profileCache.get(cacheKey);
      boolean missing = d.directory.needsPhoto(info.player(i, d.extra), profile);
      if (!d.profiles && (!missing || feed.archive() == null)) continue;
      if (profile != null) {
        if (missing
            && feed.archive() != null
            && !d.directory.identities.containsKey(cacheKey)
            && tried.add("image." + cacheKey)) lookup(cacheKey, profile, m.league, token);
        continue;
      }
      if (!tried.add(cacheKey) || !d.profilePending.add(cacheKey)) continue;
      if (workers == null) {
        workers = new ScheduledThreadPoolExecutor(2);
        workers.setRemoveOnCancelPolicy(true);
      }
      jobs.add(
          workers.schedule(
              () -> {
                Profile result;
                try {
                  result = feed.profile(m.league, id);
                } catch (IOException | RuntimeException e) {
                  result = null;
                }
                final Profile value = result;
                ui.execute(
                    () -> {
                      if (token != serial) return;
                      d.profilePending.remove(cacheKey);
                      if (value != null) d.profileCache.put(cacheKey, value);
                      if (value != null) check();
                      repaint.run();
                    });
              },
              150,
              TimeUnit.MILLISECONDS));
    }
  }
}
