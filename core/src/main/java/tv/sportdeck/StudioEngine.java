package tv.sportdeck;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;

/** Separate interactive queries from foreground monitoring. No work survives stop(). */
final class StudioEngine {
  private final Feed feed;
  private final Deck deck;
  private final Executor ui;
  private final Runnable repaint;
  private ExecutorService pool;
  private Future<?> task, watch, link;
  private long nextWatch, nextLink;
  private final Map<String, Long> lookups = new HashMap<>();
  private Studio.Screen active;
  private final Map<String, Long> due = new HashMap<>();
  private int generation, revision;

  StudioEngine(Feed f, Deck d, Executor ui, Runnable repaint) {
    feed = f;
    deck = d;
    this.ui = ui;
    this.repaint = repaint;
  }

  void stop() {
    generation++;
    revision++;
    active = null;
    if (pool != null) pool.shutdownNow();
    pool = null;
    task = null;
    watch = null;
    link = null;
    due.clear();
    lookups.clear();
    nextWatch = nextLink = 0;
  }

  private ExecutorService workers() {
    if (pool == null) pool = Executors.newFixedThreadPool(2);
    return pool;
  }

  void check(long now) {
    Studio.Screen screen = deck.studio.screen;
    if (active != screen) {
      revision++;
      if (task != null) task.cancel(true);
      task = null;
      active = screen;
    }
    if (screen != null && screen.query != null && task == null && now >= screen.due) {
      int id = ++revision;
      task =
          workers()
              .submit(
                  () -> {
                    Explorer.Data found = null;
                    try {
                      found = screen.query.load(feed);
                    } catch (IOException | RuntimeException ignored) {
                    }
                    Explorer.Data result = found;
                    ui.execute(
                        () -> {
                          if (id != revision || active != screen) return;
                          task = null;
                          if (screen != deck.studio.screen) return;
                          if (result != null) {
                            screen.data = result;
                            long received = System.currentTimeMillis();
                            for (Match row : result.games)
                              deck.library.playback.sampleQuery(row, received);
                            if (screen.view == Studio.View.RECENT)
                              linkPlayer(screen.subject, result);
                            if (result.detail != null) deck.boards.mergeDetail(result.detail);
                          }
                          screen.error = result == null;
                          screen.due =
                              screen.refresh == 0
                                  ? Long.MAX_VALUE
                                  : System.currentTimeMillis() + screen.refresh;
                          deck.studio.rebuild();
                          repaint.run();
                        });
                  });
    }
    if (link == null && now >= nextLink) lookUpPlayer(now);
    if (watch == null && deck.library.alerts && now >= nextWatch) watch(now);
  }

  private void linkPlayer(Subject subject, Explorer.Data data) {
    if (!deck.library.has(subject)) return;
    if (!data.nextKey.isEmpty()) deck.library.nextGames.put(subject.key, data.nextKey);
    lookups.put(subject.key, System.currentTimeMillis() + 1800000);
  }

  private void lookUpPlayer(long now) {
    lookups.keySet().retainAll(deck.library.following.keySet());
    for (Subject s : deck.library.following.values()) {
      if (s.player == null
          || active != null
              && active.view == Studio.View.RECENT
              && s.key.equals(active.subject.key)) continue;
      Long check = lookups.get(s.key);
      if (check != null && check > now) continue;
      lookups.put(s.key, now + 300000);
      nextLink = now + 15000;
      int token = generation;
      link =
          workers()
              .submit(
                  () -> {
                    Explorer.Data payload = null;
                    try {
                      payload = feed.explorer().recent(s);
                    } catch (IOException | RuntimeException ignored) {
                    }
                    Explorer.Data result = payload;
                    ui.execute(
                        () -> {
                          if (token != generation) return;
                          link = null;
                          if (result != null && deck.library.following.get(s.key) == s) {
                            linkPlayer(s, result);
                            deck.reconcile(System.currentTimeMillis());
                            repaint.run();
                          }
                        });
                  });
      return;
    }
  }

  private void watch(long now) {
    Match selected = deck.page == Deck.Page.DETAIL ? deck.current() : null;
    Match candidate = null;
    long oldest = Long.MAX_VALUE;
    for (Match game : deck.boards.games()) {
      if (deck.library.playback.protectedScore(game)
          || !game.live()
          || deck.boards.stale(game, now)
          || !deck.moments.tracked(game)
          || selected != null && game.key.equals(selected.key)) continue;
      Long at = due.get(game.key);
      if (at == null) {
        candidate = game;
        break;
      }
      if (at <= now && at < oldest) {
        candidate = game;
        oldest = at;
      }
    }
    if (candidate != null) {
      final Match game = candidate;
      nextWatch = now + 15000;
      if (due.size() > 64) due.clear();
      due.put(game.key, now + 30000);
      int token = generation;
      watch =
          workers()
              .submit(
                  () -> {
                    Match.Detail payload = null;
                    try {
                      payload = feed.detail(game);
                    } catch (IOException | RuntimeException ignored) {
                    }
                    Match.Detail result = payload;
                    ui.execute(
                        () -> {
                          if (token != generation) return;
                          watch = null;
                          Match latest = deck.boards.match(game.key);
                          if (result != null
                              && latest != null
                              && latest.live()
                              && deck.moments.tracked(latest)) {
                            deck.moments.detail(latest, result, System.currentTimeMillis());
                            if (deck.studio.screen != null
                                && deck.studio.screen.view == Studio.View.UPDATES)
                              deck.studio.rebuild();
                            repaint.run();
                          }
                        });
                  });
    }
  }
}
