package tv.sportdeck;

import android.app.Activity;
import android.os.*;
import android.widget.FrameLayout;
import java.io.*;
import java.util.*;

/** The companion column is a single measured overlay, independent of video decoding. */
final class SideScores extends PlayerColumn {
  private final Activity owner;
  private final List<PlayerMotion.Score> games;
  private final CompanionPanel panel;
  private int cursor;
  private boolean unavailable;
  private long lastRequest;

  SideScores(
      Activity owner,
      FrameLayout screen,
      boolean en,
      boolean dark,
      boolean animated,
      WatchSession session) {
    super(owner, screen, session, animated, false);
    this.owner = owner;
    this.panel = new CompanionPanel(session, en, dark);
    games = session.others;
  }

  @Override
  void visibility(boolean visible) {
    cursor = 0;
    unavailable = false;
  }

  @Override
  String describe(long now) {
    return panel.bind(cursor, unavailable, now);
  }

  @Override
  void drawPanel(Surface s) {
    panel.draw(s);
  }

  void move(int by) {
    cursor = Deck.clamp(cursor + by, games.size());
    unavailable = false;
    bind();
  }

  PlayerMotion.Score selected() {
    return cursor >= games.size() ? null : games.get(cursor);
  }

  void result(boolean failed) {
    unavailable = failed;
    bind();
  }

  void switched() {
    if (open) toggle();
    lastRequest = 0;
  }

  @Override
  void update() {
    if (!open || games.isEmpty()) return;
    long now = SystemClock.elapsedRealtime();
    if (lastRequest > 0 && now - lastRequest < 20000) {
      main.postDelayed(refresh, 20000 - (now - lastRequest));
      return;
    }
    lastRequest = now;
    int token = generation;
    List<PlayerMotion.Score> visible = new ArrayList<>(games);
    task =
        worker.submit(
            () -> {
              Map<String, List<Match>> boards = new HashMap<>();
              try (InputStream file = owner.getAssets().open("names.tsv")) {
                EspnFeed feed = new EspnFeed(new Catalog(file), null);
                for (int i = 0;
                    i < visible.size() && !Thread.currentThread().isInterrupted();
                    i++) {
                  PlayerMotion.Score item = visible.get(i);
                  if (item.match.state == Match.State.FINAL) continue;
                  String day = Dates.eventDate(item.match.start, 0),
                      key = item.match.league.key + "/" + day;
                  try {
                    if (!boards.containsKey(key))
                      boards.put(key, feed.board(item.match.league, day));
                    for (Match m : boards.get(key))
                      if (item.accepts(m)) {
                        visible.set(i, new PlayerMotion.Score(m, System.currentTimeMillis()));
                        break;
                      }
                  } catch (IOException | RuntimeException ignored) {
                  }
                }
              } catch (IOException | RuntimeException ignored) {
              }
              main.post(
                  () -> {
                    if (!open || token != generation) return;
                    games.clear();
                    games.addAll(visible);
                    for (PlayerMotion.Score s : visible) session.history.remember(s.match, s.at);
                    bind();
                    main.postDelayed(refresh, 20000);
                  });
            });
  }
}
