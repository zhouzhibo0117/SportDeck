package tv.sportdeck;

import android.app.Activity;
import android.widget.FrameLayout;
import java.io.IOException;

/** Poll the playing event's summary only while its column is visible. */
final class SideStats extends PlayerColumn {
  private static final long INTERVAL = 20000;
  private final StatsPanel panel;
  WatchScore scoreboard;
  private boolean failed;
  private final boolean animated;

  SideStats(
      Activity owner,
      FrameLayout screen,
      boolean en,
      boolean dark,
      boolean animated,
      WatchSession session) {
    super(owner, screen, session, animated, true);
    this.animated = animated;
    panel = new StatsPanel(session, en, dark);
  }

  @Override
  void visibility(boolean visible) {
    failed = false;
    panel.reset();
    if (scoreboard != null) scoreboard.observe(visible ? this::bind : null);
  }

  @Override
  String describe(long now) {
    return animated ? panel.bind(now, failed, android.os.SystemClock.uptimeMillis())
        : panel.bind(now, failed);
  }

  @Override
  void drawPanel(Surface s) {
    if (!animated) panel.draw(s);
    else if (panel.draw(s, android.os.SystemClock.uptimeMillis())) postInvalidateOnAnimation();
  }

  void move(int by) {
    panel.move(by);
    bind();
  }

  void players() {
    panel.players();
    bind();
  }

  boolean inPlayers() {
    return panel.inPlayers();
  }

  void team(int by) {
    panel.team(by);
    bind();
  }

  void back() {
    if (panel.back()) bind();
    else if (open) toggle();
  }

  @Override
  void update() {
    if (!open) return;
    PlayerMotion.Score target = session.current;
    Match game = target.match;
    if (session.viewer.protectedScore(game)) return;
    if (!target.accepts(game) || game.home.id.equals(game.away.id)) {
      failed = true;
      bind();
      return;
    }
    long now = System.currentTimeMillis();
    Match.Detail latest = session.history.detail(game, now);
    if (latest != null && now - latest.fetched < INTERVAL) {
      main.postDelayed(refresh, INTERVAL - (now - latest.fetched));
      return;
    }
    int ticket = generation;
    task =
        worker.submit(
            () -> {
              Match.Detail detail = null;
              try {
                detail = new EspnFeed(session.names, null).detail(game);
              } catch (IOException | RuntimeException unavailable) {
                // Keep the last observation and its original timestamp.
              }
              Match.Detail update = detail;
              main.post(
                  () -> {
                    if (!open || generation != ticket || !session.current.accepts(game)) return;
                    failed = !session.receive(target, update);
                    bind();
                    main.postDelayed(refresh, INTERVAL);
                  });
            });
  }
}
