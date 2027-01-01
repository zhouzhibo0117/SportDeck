package tv.sportdeck;

import android.graphics.*;
import android.os.*;
import android.view.*;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Exercise real accelerated UI frames with known, in-memory scores and no network callbacks. */
final class CrestReplay {
  private final RemoteWalk walk;
  private final EmulatorSuite suite;
  private final CrestGallery screens;
  private MainActivity activity;
  private View board;
  private Deck d;
  private int frames;
  private long start;

  CrestReplay(RemoteWalk walk) {
    this.walk = walk;
    suite = walk.suite;
    screens = new CrestGallery(suite, walk.folder);
  }

  private static <T> T field(Object parent, String key, Class<T> type) throws Exception {
    Field field = parent.getClass().getDeclaredField(key);
    field.setAccessible(true);
    return type.cast(field.get(parent));
  }

  int run() throws Exception {
    activity = field(walk, "activity", MainActivity.class);
    board = field(activity, "stage", View.class);
    d = field(activity, "deck", Deck.class);
    LiveEngine live = field(activity, "live", LiveEngine.class);
    WatchDiscovery video = field(activity, "video", WatchDiscovery.class);
    suite.runOnMainSync(() -> {
      live.stop();
      video.stop();
      d.mode = 0;
      d.interacted = true;
      d.paused = true;
      d.navigation = false;
      d.cursor.leaveRail();
    });
    if (!board.isHardwareAccelerated()) throw new AssertionError("Window requires GPU rendering");
    fixture(League.NBA, "10", "6", false);
    capture("nba", this::enable, 3, false);
    capture("basket", () -> publish(game(League.NBA, "10", "6", 84, 85)), 1, false);
    capture("detail", () -> d.openMatch(d.hero()), 3, true);
    walk.key(RemoteWalk.BACK);
    walk.expect("back from animated match", deck -> deck.page == Deck.Page.HOME);
    // Let the new home focus finish before measuring the independent final result.
    SystemClock.sleep(1550);
    capture("title", () -> publish(new Match(League.NBA, "991710", start, Match.State.FINAL,
        "", "", 4, team(League.NBA, "10", 85), team(League.NBA, "6", 84), "", "", "", "",
        new GameInfo(2027, "nba-finals", 0, 4, 2, "10", ""))), 2, false);
    fixture(League.NBA, "30", "14", true);
    capture("wings", this::enable, 3, false);
    fixture(League.PREMIER, "359", "382", true);
    capture("club", this::enable, 3, false);
    capture("goal", () -> publish(game(League.PREMIER, "359", "382", 1, 2)), 2, false);
    suite.runOnMainSync(() -> {
      d.logoMotion = false;
      d.openDirectory(League.PREMIER, d.hero().home, null);
      board.invalidate();
    });
    SystemClock.sleep(480);
    capture("profile", this::enable, 1, false);
    capture("follow", () -> d.studio.toggle(new Subject(League.PREMIER,
        d.directory.current.team, null)), 1, false);
    walk.key(RemoteWalk.BACK);
    walk.expect("back from animated profile", deck -> deck.directory.current == null);
    SystemClock.sleep(1350);
    capture("reduced", () -> {
      d.motion.reset();
      d.reduceMotion = true;
      publish(game(League.PREMIER, "359", "382", 2, 2));
    }, 0, false);
    capture("disabled", () -> {
      d.reduceMotion = false;
      d.logoMotion = false;
      d.motion.reset();
    }, 0, false);
    return frames;
  }

  private Match.Team team(League league, String id, int score) {
    String key = league.sport() + "." + id;
    String en = d.catalog.get(key, 2, "");
    String logo = league.basketball() ? d.catalog.badge(league, id, "")
        : d.catalog.clubBadge(league, id);
    return new Match.Team(id, en, d.catalog.get(key, 1, ""), en, d.catalog.code(league, id, ""),
        logo, "", 0, score, -1, Collections.emptyList(), Collections.emptyMap());
  }

  private Match game(League l, String home, String away, int left, int right) {
    return new Match(l, "9917" + home, start, Match.State.LIVE, "", "", l.basketball() ? 3 : 2,
        team(l, home, l.basketball() ? right : left), team(l, away, l.basketball() ? left : right),
        "", "", "", "", GameInfo.EMPTY);
  }

  private void enable() {
    d.logoMotion = true;
    d.motion.reset();
  }

  private void publish(Match match) {
    long now = System.currentTimeMillis();
    List<Match> slate = Collections.singletonList(match);
    d.moments.change(match.league, slate, now);
    d.boards.replace(match.league, slate, now);
    d.reconcile(now);
  }

  private void fixture(League l, String home, String away, boolean light) throws Exception {
    suite.runOnMainSync(() -> {
      start = System.currentTimeMillis() - 1800000;
      d.appearance = light ? 1 : 2;
      d.english = light;
      d.logoMotion = false;
      d.effects = 0;
      d.reduceMotion = false;
      d.motion.reset();
      d.moments.resume();
      for (League other : League.values())
        if (other != l) d.boards.replace(other, Collections.emptyList(), System.currentTimeMillis());
      publish(game(l, home, away, l.basketball() ? 82 : 1, l.basketball() ? 85 : 1));
      board.invalidate();
    });
    Pictures pictures = walk.pictures();
    walk.await("both visible badges", deck -> deck.hero() != null && deck.hero().league == l
        && pictures.hasBadge(deck.hero().home.logo) && pictures.hasBadge(deck.hero().away.logo));
    SystemClock.sleep(480);
  }

  private Bitmap copy(Rect rect) throws Exception {
    Bitmap target = Bitmap.createBitmap(rect.width(), rect.height(), Bitmap.Config.ARGB_8888);
    CountDownLatch done = new CountDownLatch(1);
    AtomicInteger result = new AtomicInteger(-1);
    PixelCopy.request(activity.getWindow(), rect, target, code -> {
      result.set(code);
      done.countDown();
    }, new Handler(Looper.getMainLooper()));
    if (!done.await(3, TimeUnit.SECONDS) || result.get() != PixelCopy.SUCCESS)
      throw new AssertionError("Window pixel copy " + result.get());
    return target;
  }

  private int changed(Bitmap from, Bitmap to, int side) {
    int w = from.getWidth() / 2, h = from.getHeight(), delta = 0;
    int[] a = new int[w * h], b = new int[a.length];
    from.getPixels(a, 0, w, side * w, 0, w, h);
    to.getPixels(b, 0, w, side * w, 0, w, h);
    for (int i = 0; i < a.length; i++) {
      if (a[i] == b[i]) continue;
      if (Math.abs(Color.red(a[i]) - Color.red(b[i]))
          + Math.abs(Color.green(a[i]) - Color.green(b[i]))
          + Math.abs(Color.blue(a[i]) - Color.blue(b[i])) > 48) delta++;
    }
    return delta;
  }

  private void capture(String name, Runnable update, int expected, boolean detail) throws Exception {
    boolean profile = name.equals("profile") || name.equals("follow");
    int width = board.getWidth(), height = board.getHeight();
    float scale = Math.min(width / 1920f, height / 1080f);
    int w = Math.round((detail ? 176 : 280) * scale);
    int h = Math.round((detail ? 156 : 222) * scale);
    int x = Math.round((profile ? 187 : detail ? 646 : 410) * scale) + (width - Math.round(1920 * scale)) / 2;
    int y = Math.round((profile ? 151 : detail ? 230 : 358) * scale) + (height - Math.round(1080 * scale)) / 2;
    Rect strip = new Rect(x - w / 2, y - h / 2, width - x + w / 2, y - h / 2 + h);
    if (profile) strip.right = strip.left + w;
    List<Bitmap> samples = new ArrayList<>();
    List<Long> timestamps = new ArrayList<>();
    suite.runOnMainSync(() -> {
      update.run();
      board.invalidate();
    });
    long origin = SystemClock.uptimeMillis();
    int duration = detail || profile || name.equals("title") ? 2300 : expected == 0 ? 960 : 1550;
    do {
      long before = SystemClock.uptimeMillis();
      Bitmap src = copy(new Rect(strip));
      Bitmap pair = Bitmap.createBitmap(w * 2, h, Bitmap.Config.ARGB_8888);
      Canvas c = new Canvas(pair);
      c.drawBitmap(src, 0, 0, null);
      c.clipRect(w, 0, 2 * w, h);
      if (!profile) c.drawBitmap(src, 2 * w - src.getWidth(), 0, null);
      src.recycle();
      samples.add(pair);
      timestamps.add(SystemClock.uptimeMillis() - origin);
      SystemClock.sleep(Math.max(1, 44 - SystemClock.uptimeMillis() + before));
    } while (SystemClock.uptimeMillis() - origin <= duration);
    frames += samples.size();
    Bitmap last = samples.get(samples.size() - 1);
    int[] peak = new int[2];
    for (int i = 0; i < samples.size(); i++) {
      Bitmap sample = samples.get(i);
      for (int s = 0; s < 2; s++)
        if (timestamps.get(i) > (detail ? 370 : 0))
          peak[s] = Math.max(peak[s], changed(last, sample, s));
      if (!walk.folder.isEmpty() && expected != 0)
        screens.save(sample, name + "-" + String.format(Locale.US, "%04d", timestamps.get(i)));
    }
    for (Bitmap b : samples) b.recycle();
    if (!walk.folder.isEmpty()) {
      Bitmap window = copy(new Rect(0, 0, width, height));
      screens.save(window, name);
      window.recycle();
    }
    String log = name + " samples=" + samples.size() + " peak=" + Arrays.toString(peak);
    suite.report.append(log).append('\n');
    int observed = (peak[0] > 24 ? 1 : 0) | (peak[1] > 24 ? 2 : 0);
    if (observed != expected) throw new AssertionError(log + " expected mask " + expected);
  }
}
