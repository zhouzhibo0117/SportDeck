package tv.sportdeck;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.SurfaceHolder;
import java.io.*;
import java.util.Arrays;
import java.util.Collections;
import org.json.JSONArray;

/** Mid-transition frames of the production HUD over a real TV SurfaceView with no stream. */
final class VideoCueReplay {
  private final RemoteWalk w;
  private MainActivity owner;
  private WatchSession session;
  private PlayerHud hud;
  private VideoSelection selection;
  private WatchScore board;
  private int captures;

  VideoCueReplay(RemoteWalk walk) {
    w = walk;
  }

  int run() throws Exception {
    owner = (MainActivity) w.overlay().getContext();
    Catalog names = TestData.catalog();
    Match game = new EspnFeed(names, null).parse(League.NBA, TestData.bytes("nbaPrev")).get(0);
    Deck fixture = new Deck(new Boards());
    fixture.catalog = names;
    long now = System.currentTimeMillis();
    fixture.boards.replace(game.league, Collections.singletonList(game), now);
    fixture.reconcile(now);
    Match.Detail detail =
        new SummaryParser(names).parse(game, TestData.bytes("detail-" + game.id), now);
    fixture.boards.put(detail);
    session = new WatchSession(fixture, game, now);
    session.history.remember(detail);
    selection = new VideoSelection(Arrays.asList("中文高清Q⑤", "中文高清M⑥", "原声⑦", "原声⑧"));
    try {
      ui(this::attach);
      w.await("Video HUD attached", d -> hud.surface.getHolder().getSurface().isValid());
      ui(() -> hud.stats.toggle());
      SystemClock.sleep(400);
      ui(hud.stats::players);
      capture("016-crest-relay", 170);
      w.expect("NBA roster", d -> hud.stats.inPlayers()
          && hud.stats.getContentDescription().toString().contains("球员数据"));
      ui(() -> hud.stats.move(1));
      capture("073-player-attempts", 422);
      ui(hud.stats::back);
      SystemClock.sleep(485);
      ui(() -> hud.stats.move(1));
      capture("074-detail-sheet", 205);
      w.expect("Stats page changed", d -> hud.stats.getContentDescription().toString().contains("比赛详情"));
      ui(() -> {
        hud.paused(true);
        hud.playing("SportDeck", 0, true);
      });
      capture("036-pause", 137);
      ui(() -> {
        hud.paused(false);
        hud.hide();
        session.viewer.restore(new JSONArray().put(new JSONArray().put(game.key)));
        hud.stats.move(-1);
      });
      capture("072-protected", 250);
      String words = w.read(d -> hud.stats.getContentDescription().toString());
      if (!words.contains("已隐藏比分与统计") || words.contains(game.displayScore()))
        throw new AssertionError("Protected stats leaked");
      ui(() -> {
        hud.stats.toggle();
        ViewerPlayback.menu(fixture,game);
        fixture.input(Deck.Key.OK,System.currentTimeMillis());
        board = new WatchScore(owner, hud.screen, session, false);
        board.show();
      });
      w.expect("Score strip unmasked", d -> !session.viewer.protectedScore(game));
      capture("071-score-strip", 138);
      ui(() -> {
        session.delay = 119;
        board.adjust(1);
      });
      capture("038-delay-digits", 145);
      w.expect("Calibrated", d -> session.delay == 120);
      ui(() -> {
        board.hide();
        hud.choose(1,0);
      });
      SystemClock.sleep(180);
      ui(() -> hud.motion.dock(true));
      capture("075-dock", 167);
      SystemClock.sleep(265);
      ui(() -> {
        hud.switching(1,0);
        hud.motion.waiting(true);
        session.viewer.feeds.first(game.key, selection.labels.get(1), 760, 1920, 1080,
            SystemClock.elapsedRealtime());
        selection.rendered(1,1920,1080);
        hud.motion.finish(false,false);
      });
      capture("017-037-first-frame", 154);
      w.await("First-frame indicator settles", d -> hud.motion.target < 0 && !hud.choosing());
      ui(() -> {
        selection.missing(3,SystemClock.elapsedRealtime()-LiveTuning.TTL+585);
        hud.choose(3,1);
      });
      capture("076-retry", 400);
      w.await("Retry enabled without tuning", d -> selection.canSelect(3,1,SystemClock.elapsedRealtime())
          && hud.choosing());
      return captures;
    } finally {
      ui(() -> {
        if (board!=null) board.stop();
        if (hud!=null) hud.stop();
      });
    }
  }

  private void ui(Runnable r) {
    w.suite.runOnMainSync(r);
  }

  private void attach() {
    owner.getIntent().putExtra("motion",true);
    hud = new PlayerHud(owner, selection, new LiveTuning(4), false, true, session);
    hud.hide();
    hud.surface.getHolder().addCallback(new SurfaceHolder.Callback() {
      @Override public void surfaceCreated(SurfaceHolder holder) {}
      @Override public void surfaceDestroyed(SurfaceHolder holder) {}
      @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        Canvas c = holder.lockCanvas();
        if (c != null) {
          c.drawColor(0xff1e4345);
          holder.unlockCanvasAndPost(c);
        }
      }
    });
    owner.setContentView(hud.screen);
    hud.size(1280,720);
  }

  private void capture(String id, int delay) throws Exception {
    SystemClock.sleep(delay);
    w.expect(id, d -> owner.hasWindowFocus() && hud.surface.getHolder().getSurface().isValid());
    Bitmap b = w.capture(id);
    try {
      if (b.getWidth()<640 || b.getHeight()<360) throw new AssertionError("Small frame "+id);
      if (!w.folder.isEmpty()) {
        File dir = new File(owner.getExternalCacheDir(), w.folder);
        if (!dir.isDirectory() && !dir.mkdir()) throw new IOException("Video cue folder");
        try (OutputStream out = new FileOutputStream(new File(dir,id+".png"))) {
          if (!b.compress(Bitmap.CompressFormat.PNG,100,out)) throw new IOException(id);
        }
        w.suite.report.append("screen ").append(id).append("\n");
      }
      captures++;
    } finally {
      b.recycle();
    }
  }
}
