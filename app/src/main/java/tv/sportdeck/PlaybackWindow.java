package tv.sportdeck;

import android.app.Activity;
import android.content.Intent;
import android.view.*;

final class PlaybackWindow {
  // In-memory handoff on the main thread. Stream URLs expire.
  private static WatchDiscovery.Offer handoff;
  private static Match startGame;
  private static long startTime;
  private static java.util.List<PlayerMotion.Score> others;

  static java.util.List<PlayerMotion.Score> companions() {
    java.util.List<PlayerMotion.Score> value = others;
    others = null;
    return value == null ? java.util.Collections.emptyList() : value;
  }

  static void open(
      Activity from,
      WatchDiscovery.Offer offer,
      Match m,
      long fetched,
      String title,
      boolean english,
      Deck deck) {
    others = PlayerMotion.companions(deck, m);
    handoff = offer;
    startGame = m;
    startTime = fetched;
    from.startActivity(
        new Intent(from, WatchActivity.class)
            .putExtra("title", title)
            .putExtra("english", english)
            .putExtra("motion", deck.animated())
            .putExtra("dark", deck.dark()));
  }

  static WatchDiscovery.Offer take() {
    WatchDiscovery.Offer offer = handoff;
    handoff = null;
    return offer;
  }

  static Match snapshot() {
    Match game = startGame;
    startGame = null;
    return game;
  }

  static long timestamp() {
    return startTime;
  }

  static void configure(Activity owner) {
    owner
        .getWindow()
        .addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SECURE);
    owner
        .getWindow()
        .getDecorView()
        .setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
  }
}
