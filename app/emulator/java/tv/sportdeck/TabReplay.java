package tv.sportdeck;

import static tv.sportdeck.RemoteWalk.*;

import android.graphics.Bitmap;
import android.graphics.RenderNode;
import android.os.SystemClock;
import android.view.View;
import java.lang.reflect.Field;
import java.util.Collections;

/** Record separately from FrameMetrics. Exercise real RenderNodes with controlled photo timing. */
final class TabReplay {
  private final RemoteWalk w;
  private final MainActivity owner;
  private final SceneView scene;
  private final View board;

  TabReplay(RemoteWalk w) throws Exception {
    this.w = w;
    owner = (MainActivity) w.overlay().getContext();
    scene = (SceneView) get(owner, "content");
    board = (View) get(owner, "stage");
    if (scene == null) throw new AssertionError("Hardware scene required");
  }

  private static Object get(Object target, String key) {
    try {
      Field field = target.getClass().getDeclaredField(key);
      field.setAccessible(true);
      return field.get(target);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }

  private void settle(int tab, Deck.Page page) {
    long start = SystemClock.uptimeMillis();
    while (w.changingTab() && SystemClock.uptimeMillis() - start < 350) SystemClock.sleep(5);
    if (w.changingTab()) throw new AssertionError("Did not settle at " + tab);
    w.expect("released tab " + tab, d -> d.tabs.focused() && d.page == page && d.nav == tab);
    SystemClock.sleep(420);
    w.expect("finished tab " + tab, d -> d.nav == tab && d.page == page
        && scene.getTranslationX() == 0 && scene.getTranslationY() == 0);
  }

  private void present(Match m) {
    w.expect("featured game", d -> {
      long now = System.currentTimeMillis();
      d.boards.replace(League.NBA, Collections.singletonList(m), now);
      d.reconcile(now);
      d.focusGame(m);
      d.focusHero(0);
      board.invalidate();
      return d.hero() == m;
    });
  }

  int chase() throws Exception {
    String url = VenuePhoto.source(League.NBA, "6270");
    w.await("featured game", d -> d.hero() != null);
    w.read(d -> {
      ((LiveEngine) get(owner, "live")).stop();
      return true;
    });
    if (!w.read(d -> url.equals(d.hero().background))) {
      Rankings table = new RankingParser(new TestData().names)
          .parse(League.NBA, Rankings.Metric.TABLE, TestData.bytes("standings-nba"));
      java.util.Map<String, Match.Team> teams = new java.util.HashMap<>();
      for (Rankings.Page page : table.pages)
        for (Rankings.Row row : page.rows) teams.put(row.team.id, row.team);
      present(new Match(League.NBA, "991007", System.currentTimeMillis(), Match.State.FINAL,
          "FINAL", "", 4, EditionReplay.scored(teams.get("9"), 106),
          EditionReplay.scored(teams.get("10"), 105), "Chase Center", url,
          CompetitionMarks.fallback(League.NBA, false)));
    }
    for (boolean light : new boolean[] {false, true}) {
      if (light) w.key(MENU, R, OK, D, R, R, OK, D, R, OK, BACK);
      w.await("Chase Center at full resolution", d -> {
        Bitmap b = (Bitmap) get(scene, "stadiumImage");
        return b != null && url.equals(d.hero().background) && d.dark() != light
            && d.hero().key.equals(get(scene, "stadiumKey")) && !(Boolean) get(scene, "arriving");
      });
      w.expect("no intermediate upscale", d -> {
        Bitmap b = (Bitmap) get(scene, "stadiumImage");
        RenderNode layer = (RenderNode) get(scene, "stadium");
        return b.getWidth() == 1920 && b.getHeight() == 816
            && layer.getWidth() == 1920 && layer.getHeight() == 816
            && layer.getScaleX() == 1 && layer.getScaleY() == 1;
      });
      w.shot(light ? "chase-light" : "chase-dark");
    }
    return w.presses;
  }

  int run() throws Exception {
    w.await("game", d -> d.hero() != null);
    if (w.suite.route.equals("HandoffLess")) w.key(MENU, D, D, R, OK, BACK);
    boolean animated = w.read(Deck::animated);
    SystemClock.sleep(900);
    w.key(U);
    settle(0, Deck.Page.HOME);
    w.hold(R, 2, 68);
    settle(3, Deck.Page.RANKINGS);
    w.key(R);
    settle(4, Deck.Page.FOLLOWING);
    w.key(D, R);
    w.expect("secondary row uses full height", d -> TabNavigation.followAction(d.nav)
        && !owner.changingTab());
    w.key(BACK);
    w.hold(L, 3, 68);
    settle(0, Deck.Page.HOME);
    w.hold(R, 5, 68);
    settle(6, Deck.Page.FOLLOWING);
    w.hold(L, 5, 68);
    w.key(OK);
    w.expect("immediate OK", d -> !d.navigation && d.page == Deck.Page.HOME && !owner.changingTab());
    SystemClock.sleep(600);
    Match game = new TestData().toronto();
    w.read(d -> {
      ((LiveEngine) get(owner, "live")).stop();
      for (League l : League.ALL)
        d.boards.replace(l, Collections.emptyList(), System.currentTimeMillis());
      d.boards.recent(Collections.emptyList());
      return true;
    });
    long start = System.currentTimeMillis() + 3600000;
    present(new Match(game.league, game.id, start, game.state, "", "", 0,
        game.home, game.away, game.venue, "", game.logo));
    SystemClock.sleep(800);
    w.expect("placeholder", d -> game.key.equals(get(scene, "stadiumKey"))
        && get(scene, "stadiumImage") == null);
    present(new Match(game.league, game.id, start, game.state, "", "", 0,
        game.home, game.away, game.venue, game.background, game.logo));
    long wait = SystemClock.uptimeMillis();
    while (w.read(d -> get(scene, "stadiumImage") == null)
        && SystemClock.uptimeMillis() - wait < 8000) SystemClock.sleep(8);
    w.expect("photo arrival respects motion", d -> get(scene, "stadiumImage") != null
        && animated == (Boolean) get(scene, "arriving") && scene.getTranslationX() == 0);
    SystemClock.sleep(480);
    w.expect("photo settled", d -> !(Boolean) get(scene, "arriving")
        && get(scene, "stadiumImage") != null && game.key.equals(get(scene, "stadiumKey")));
    w.suite.report.append("photo arrival, animated ").append(animated).append("\n");
    w.shot("photo-arrival");
    return w.presses;
  }
}
