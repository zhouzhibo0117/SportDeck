package tv.sportdeck;

import static tv.sportdeck.RemoteWalk.*;

import android.app.Instrumentation.ActivityMonitor;
import android.media.MediaPlayer;
import android.os.SystemClock;
import android.view.*;
import java.io.InputStream;
import java.nio.file.*;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Exercise the actual decoder and secure window with a silent 16:9 test asset. No captures. */
final class WatchPlaybackReplay {
  private final RemoteWalk w;
  private WatchActivity watch;
  private MediaPlayer player;

  WatchPlaybackReplay(RemoteWalk walk) {
    w = walk;
  }

  int run() throws Exception {
    MainActivity home = (MainActivity) w.overlay().getContext();
    Path file = TestData.root.resolve("test-frame.mp4");
    try {
      try (InputStream in = w.suite.getContext().getAssets().open("test-frame.mp4")) {
        Files.copy(in, file);
      }
      launch(home, file);
      await(
          "secure first frame",
          () ->
              watch.hasWindowFocus()
                  && watch.rendered
                  && watch.player != null
                  && watch.player.isPlaying()
                  && fits(false)
                  && (watch.getWindow().getAttributes().flags
                          & WindowManager.LayoutParams.FLAG_SECURE)
                      != 0);
      player = w.read(d -> watch.player);
      int start = w.read(d -> player.getCurrentPosition());
      key(R);
      await("first companion", () -> fits(true) && focused("991012"));
      key(D);
      await("second companion", () -> focused("991013"));
      key(OK);
      await(
          "upcoming cannot switch",
          () ->
              focused("991013")
                  && playing()
                  && watch.pending < 0
                  && player.getCurrentPosition() > start + 200);
      key(U);
      await("up restores first", () -> focused("991012"));
      key(L);
      await("full screen", () -> fits(false) && playing());
      key(L);
      key(R);
      key(L);
      await("interrupted animation", () -> fits(true) && focused("991012") && playing());
      key(BACK);
      await("Back closes scores only", () -> fits(false) && playing());
      key(OK);
      await("paused", () -> watch.player == player && watch.paused && !player.isPlaying());
      int pausedAt = w.read(d -> player.getCurrentPosition());
      key(OK);
      await("resumed", () -> playing() && player.getCurrentPosition() > pausedAt + 150);
      key(D);
      await("score strip", () -> watch.scoreboard.shown() && !watch.hud.scores.open);
      key(R);
      await("delay key stays on strip", () -> watch.scoreboard.shown() && !watch.hud.scores.open);
      key(U);
      await("feed picker", () -> !watch.scoreboard.shown() && docked(false));
      key(L);
      await("left dock", () -> docked(true));
      key(R);
      await("right dock", () -> docked(false));
      key(BACK);
      await("Back closes picker only", () -> !watch.hud.choosing() && fits(false) && playing());
      key(BACK);
      await("home restored", () -> watch.isDestroyed() && home.hasWindowFocus());
      return w.presses;
    } finally {
      if (watch != null && !w.read(d -> watch.isFinishing() || watch.isDestroyed()))
        w.suite.runOnMainSync(watch::finish);
      Files.deleteIfExists(file);
    }
  }

  private void launch(MainActivity home, Path file) throws Exception {
    PlaybackScenarios data = new PlaybackScenarios();
    Match main = data.match("991011", 6, 5);
    Match next = data.game(League.NBA, "991012", Match.State.PRE, data.at + 3600000, -1, -1, "");
    Match later = data.game(League.NBA, "991013", Match.State.PRE, data.at + 7200000, -1, -1, "");
    Deck deck = data.board(main, next, later);
    deck.catalog = TestData.catalog();
    deck.appearance = 2;
    deck.english = true;
    ActivityMonitor monitor = w.suite.addMonitor(WatchActivity.class.getName(), null, false);
    try {
      w.suite.runOnMainSync(
          () -> {
            LiveSources.Game game = new LiveSources.Game(main.key, "", "", LiveRules.BUNDLED);
            WatchDiscovery.Offer offer =
                new WatchDiscovery.Offer(
                    game, Collections.singletonList("中文高清"), file.toString(), null);
            PlaybackWindow.open(home, offer, main, data.at, "Test", true, deck);
          });
      watch = (WatchActivity) monitor.waitForActivityWithTimeout(6000);
      if (watch == null) throw new AssertionError("Player did not launch");
    } finally {
      w.suite.removeMonitor(monitor);
    }
  }

  private boolean playing() {
    return watch.player == player
        && watch.rendered
        && player.isPlaying()
        && watch.game.key.equals(League.NBA.key + ":991011");
  }

  private boolean focused(String id) {
    PlayerMotion.Score row = watch.hud.scores.selected();
    return watch.hud.scores.open
        && row != null
        && row.match.id.equals(id)
        && row.match.state == Match.State.PRE;
  }

  private boolean fits(boolean split) {
    PlayerHud hud = watch.hud;
    SurfaceView video = hud.surface;
    int w = hud.screen.getWidth(), h = hud.screen.getHeight();
    // Check the layout bounds themselves. A visual scale alone leaves the original surface hole.
    return w > 0
        && h > 0
        && hud.scores.open == split
        && video.getHolder().getSurface().isValid()
        && Math.abs(video.getWidth() * 9 - video.getHeight() * 16) <= 24
        && Math.abs(video.getTop() + video.getBottom() - h) <= 2
        && (split
            ? video.getRight() <= w * .705f && video.getWidth() >= w * .69f
            : Math.abs(video.getWidth() - w) <= 2
                && Math.abs(video.getHeight() - h) <= 2
                && Math.abs(video.getLeft()) <= 1);
  }

  private boolean docked(boolean left) {
    PlayerHud hud = watch.hud;
    if (!hud.choosing() || hud.scores.open) return false;
    ArrayList<View> titles = new ArrayList<>();
    hud.screen.findViewsWithText(titles, "Live feeds", View.FIND_VIEWS_WITH_TEXT);
    if (titles.isEmpty()) return false;
    View picker = (View) titles.get(0).getParent();
    return picker.isShown()
        && picker.getWidth() > 0
        && picker.getAlpha() >= .99f
        && (picker.getLeft() + picker.getRight() < hud.screen.getWidth()) == left;
  }

  private void key(int code) {
    if (!w.read(d -> watch.hasWindowFocus() && !watch.isFinishing()))
      throw new AssertionError("Player lost focus before key " + code);
    w.suite.sendKeyDownUpSync(code);
    w.presses++;
  }

  private void await(String state, BooleanSupplier test) {
    long deadline = SystemClock.uptimeMillis() + 5000;
    do {
      if (w.read(d -> test.getAsBoolean())) return;
      SystemClock.sleep(35);
    } while (SystemClock.uptimeMillis() < deadline);
    throw new AssertionError(
        state
            + " after "
            + w.presses
            + " keys, surface "
            + w.read(d -> watch.hud == null ? "none" : watch.hud.surface.toString()));
  }
}
