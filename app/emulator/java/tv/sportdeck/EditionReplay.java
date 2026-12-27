package tv.sportdeck;

import android.graphics.*;
import android.os.SystemClock;
import java.util.*;
import java.util.concurrent.*;

/** Render the archived scoreboards and the home and season layouts with the viewer APK. */
final class EditionReplay {
  private final EmulatorSuite suite;
  private final CrestGallery files;
  private Pictures images;
  private AndroidSurface surface;

  EditionReplay(EmulatorSuite suite, String folder) {
    this.suite = suite;
    files = new CrestGallery(suite, folder);
  }

  private <T> T onMain(Callable<T> call) throws Exception {
    FutureTask<T> task = new FutureTask<>(call);
    suite.runOnMainSync(task);
    return task.get();
  }

  int run() throws Exception {
    TestData sample = new TestData();
    String source = RankingAudit.key(DrawAudit.address(League.NBA, "201604", 280));
    byte[] data = RankingAudit.unpack(suite.getContext().getAssets().open("draws/" + source));
    List<Match> matches = sample.feed.parse(League.NBA, data);
    int count = 0;
    start();
    try {
      for (Match m : matches) {
        if (!m.id.equals("400874357") && !m.id.equals("400874342")) continue;
        if (m.id.equals("400874357") && !"Staples Center".equals(m.venue))
          throw new AssertionError("Wrong arena period");
        Deck d = sample.deck;
        d.english = true;
        d.reduceMotion = true;
        d.openMatch(m);
        if (!d.archived()
            || HistoricalTeams.badgeYear(m.home) != 2016
            || HistoricalTeams.badgeYear(m.away) != 2016)
          throw new AssertionError("Missing season " + m.key);
        int[] before = null;
        for (boolean dark : new boolean[] {true, false, true}) {
          d.appearance = dark ? 2 : 1;
          long deadline = SystemClock.uptimeMillis() + 5000;
          while (!onMain(() -> ready(m, dark))) {
            if (SystemClock.uptimeMillis() > deadline)
              throw new AssertionError("Missing logo " + m.key);
            SystemClock.sleep(25);
          }
          Bitmap out = onMain(() -> frame(d, sample.now));
          String label = !dark ? "light" : before == null ? "dark" : "restored";
          int[] pixels = new int[146 * 126 * 2];
          for (int side = 0; side < 2; side++)
            out.getPixels(pixels, side * 146 * 126, 146, side == 0 ? 573 : 1201, 167, 146, 126);
          if (before != null && Arrays.equals(before, pixels) != dark)
            throw new AssertionError("Stale scoreboard theme " + m.key + " " + label);
          if (dark) before = pixels;
          files.save(out, "score-" + m.id + "-" + label);
          out.recycle();
          count++;
        }
      }
      if (count != 6) throw new AssertionError("Match count " + count);
      spacing();
      return count;
    } finally {
      close();
    }
  }

  Pictures start() throws Exception {
    onMain(
        () -> {
          images = new Pictures(suite.getTargetContext(), () -> {});
          images.resume();
          surface = new AndroidSurface(images, DesktopSurface.fonts);
          return null;
        });
    return images;
  }

  void close() throws Exception {
    onMain(
        () -> {
          images.destroy();
          return null;
        });
  }

  /** Same local time and ranking as the two user reports. Exercise both palettes and languages. */
  private void spacing() throws Exception {
    RankingArchive archive =
        new RankingArchive(
            TestData.catalog(),
            url ->
                RankingAudit.decode(
                    suite.getContext().getAssets().open("rankings/" + RankingAudit.key(url))));
    Rankings ranks = archive.load(League.NBA, Rankings.Metric.STL, 2027);
    long at = TestData.evening();
    for (boolean dark : new boolean[] {true, false}) {
      for (boolean english : new boolean[] {false, true}) {
        TestData data = new TestData();
        Deck d = data.deck;
        d.appearance = dark ? 2 : 1;
        d.english = english;
        d.reduceMotion = dark == english;
        Match game = data.kickoff(at);
        if (d.hero() != game) throw new AssertionError("Missing kickoff");
        String suffix = (english ? "-en" : "-zh") + (dark ? "-dark" : "-light");
        capture(d, at, "kickoff" + suffix);
        d.go(Deck.SECTIONS.indexOf(Deck.Page.RANKINGS), at);
        d.browse.enter(League.NBA);
        d.data.table(4);
        d.largeRankings(!dark);
        d.browse.replaceRanking(d, ranks, at);
        d.input(Deck.Key.UP, at);
        d.input(Deck.Key.OK, at);
        d.input(Deck.Key.RIGHT, at);
        if (!d.menu.active() || d.menu.cursor != 1 || !d.menu.items.get(0).current)
          throw new AssertionError("Year focus");
        capture(d, at, "seasons" + suffix);
        d.input(Deck.Key.BACK, at + 1200);
        if (d.menu.active() || d.browse.season != 0) throw new AssertionError("Year changed");
      }
    }
  }

  private void capture(Deck d, long at, String name) throws Exception {
    Bitmap bitmap = onMain(() -> frame(d, at, false));
    bitmap.recycle();
    SystemClock.sleep(900);
    bitmap = onMain(() -> frame(d, at + 1000));
    files.save(bitmap, name);
    bitmap.recycle();
  }

  private boolean ready(Match game, boolean dark) {
    boolean ready = true;
    images.cacheOnly = false;
    images.begin();
    for (Match.Team team : new Match.Team[] {game.home, game.away}) {
      for (int h : new int[] {126, 40}) {
        Bitmap mark = images.get(team.logo, h, dark);
        if (mark == null) {
          ready = false;
          continue;
        }
        if (mark.getWidth() < (h == 40 ? 128 : 256))
          throw new AssertionError("Season thumbnail " + team.id);
        if (team.id.equals("10")) {
          int red = 0, white = 0;
          int[] row = new int[mark.getWidth()];
          for (int y = 0; y < mark.getHeight(); y++) {
            mark.getPixels(row, 0, row.length, 0, y, row.length, 1);
            for (int c : row) {
              if (Color.alpha(c) < 20) continue;
              if (Color.red(c) > 155 && Color.green(c) < 145) red++;
              if (Color.green(c) > 206 && Color.blue(c) > 206) white++;
            }
          }
          if (white > 0 || red < 60)
            throw new AssertionError("Houston matte " + h + " white=" + white);
        }
      }
    }
    images.end();
    return ready;
  }

  private Bitmap frame(Deck d, long now) {
    return frame(d, now, true);
  }

  Bitmap frame(Deck d, long now, boolean cached) {
    Bitmap out = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888);
    images.cacheOnly = cached;
    images.begin();
    surface.start(new Canvas(out), null, false);
    // The Activity draws its atlas on a second layer. Include it in software captures too.
    AtlasPainter map = AtlasPainter.forScreen(surface, d, now);
    if (map != null && surface.separateAtlas()) surface.map(map);
    new DeckPainter(surface, d, now, true).draw();
    long uptime = SystemClock.uptimeMillis();
    surface.cursor.sample(uptime);
    surface.cursor.draw(surface, uptime, d.glass(), d.animated());
    images.end();
    surface.attach(null);
    return out;
  }
}
