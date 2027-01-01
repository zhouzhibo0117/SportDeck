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

  /** Opt-in photo comparison. Never turn a missing venue photo into a successful photo test. */
  int arenas() throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    Match game = data.toronto();
    long at = game.start - 7 * 3600000L;
    int count = 0;
    start();
    try {
      for (boolean en : new boolean[] {false, true}) {
        d.english = en;
        d.appearance = en ? 1 : 2;
        d.reduceMotion = en;
        for (boolean center : new boolean[] {false, true}) {
          if (center) d.studio.root();
          if (center && d.studio.screen.game != game) throw new AssertionError("Game Center");
          String tag = "toronto-" + (en ? "en" : "zh") + (center ? "-center" : "-home");
          if (count == 0) {
            Bitmap art = onMain(() -> frame(d, at, true));
            files.save(art, tag + "-offline");
            art.recycle();
          }
          Bitmap warm = onMain(() -> frame(d, at, false));
          warm.recycle();
          long limit = SystemClock.uptimeMillis() + 15000;
          while (!onMain(() -> images.get(game.background, 1920, false) != null)) {
            if (SystemClock.uptimeMillis() >= limit)
              throw new AssertionError("Venue photo unavailable " + tag);
            SystemClock.sleep(100);
          }
          capture(d, at, tag);
          if (center) d.studio.close();
          count++;
        }
      }
      // A controlled late-game score on the same photograph exercises the wider
      // three-digit label, the period clock and rotation with either theme.
      long late = game.start + 110 * 60000L;
      Match live = new Match(game.league, game.id, game.start, Match.State.LIVE,
          "IN_PROGRESS", "02:14", 4, scored(game.home, 103), scored(game.away, 105),
          game.venue, game.background, game.logo);
      update(d, live, late);
      if (d.hero() != live || !"105 – 103".equals(live.displayScore()))
        throw new AssertionError("Visitor score on the left");
      for (boolean en : new boolean[] {false, true}) {
        d.english = en;
        d.appearance = en ? 1 : 2;
        d.reduceMotion = en;
        String tag = "toronto-" + (en ? "en" : "zh") + "-live";
        d.setLayout(0, late);
        capture(d, late, tag);
        d.studio.root();
        if (d.studio.screen.game != live) throw new AssertionError("Live center game");
        capture(d, late, tag + "-center");
        d.studio.close();
        d.setLayout(2, late);
        if (!d.auto() || d.hero() != live) throw new AssertionError("Rotation");
        capture(d, late, tag + "-rotation");
        count += 3;
      }
      return count;
    } finally {
      close();
    }
  }

  static Match.Team scored(Match.Team t, int score) {
    return new Match.Team(t.id, t.en, t.zh, t.shortEn, t.abbr, t.logo, t.record,
        t.color, score, -1, Collections.emptyList(), Collections.emptyMap());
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
      design();
      return count;
    } finally {
      close();
    }
  }

  private void design() throws Exception {
    for (boolean en : new boolean[] {false, true}) {
      TestData data = new TestData();
      Deck d = data.deck;
      long t = data.now;
      d.english = en;
      d.appearance = en ? 1 : 2;
      d.effects = en ? 1 : 0;
      String tag = en ? "design-en-" : "design-zh-";
      d.input(Deck.Key.UP, t);
      capture(d, t, tag + "games");
      d.input(Deck.Key.OK, t + 1300);
      data.choose("401910132");
      d.input(Deck.Key.OK, t + 1500);
      capture(d, t + 1500, tag + "lead");
      d.input(Deck.Key.RIGHT, t + 3000);
      tabChange(d, t + 3000, tag);
      capture(d, t + 3000, tag + "shots");
      d.choices.period = 1;
      d.choices.shotTitle = "Q1";
      capture(d, t + 4500, tag + "filter");
      d.input(Deck.Key.BACK, t + 5700);
      possession(en, tag);
      TestData leaders = new TestData();
      leaders.deck.appearance = d.appearance;
      leaders.deck.english = en;
      DesignScenarios.leaders(leaders, en);
      capture(leaders.deck, t, tag + "rank");

      TestData live = new TestData();
      Deck board = live.deck;
      board.appearance = d.appearance;
      board.effects = d.effects;
      board.english = en;
      Match base = LiveMotionScenarios.soccer(live, 0, "", false);
      Match close = LiveMotionScenarios.phase(base, "IN_PROGRESS", "87′", 2);
      Match goal = LiveMotionScenarios.soccer(live, 1, "goal1", false);
      update(board, base, t);
      capture(board, t, tag + "baseline");
      update(board, goal, t + 3000);
      event(board, t + 3000, 230, tag + "goal");
      update(board, base, t + 6000);
      event(board, t + 6000, 2000, tag + "correction");
      update(board, close, t + 9000);
      capture(board, t + 9000, tag + "close");
      capture(board, t + 57000, tag + "stale");
      // Independent snapshots. These phases do not continue the earlier score sequence.
      Match extra =
          LiveMotionScenarios.phase(
              LiveMotionScenarios.soccer(live, 2, "", false), "IN_PROGRESS", "102′", 3);
      phase(board, extra, MatchAccent.EXTRA, t + 61000, tag + "extra");
      Match pens = LiveMotionScenarios.phase(base, "STATUS_PENALTIES", "", 5);
      phase(board, pens, MatchAccent.SHOOTOUT, t + 65000, tag + "pens");
      ViewerPlayback.menu(board, pens);
      board.input(Deck.Key.OK, t + 67000);
      if (!ViewerPlayback.hidden(board, pens)
          || MatchAccent.forGame(board, pens, t + 67000) != MatchAccent.NONE)
        throw new AssertionError("Hidden shootout");
      capture(board, t + 67000, tag + "protected");
      TestData nba = new TestData();
      nba.choose("401910132");
      nba.deck.english = en;
      nba.deck.appearance = d.appearance;
      nba.deck.effects = d.effects;
      Match ot = LiveMotionScenarios.phase(nba.deck.current(), "IN_PROGRESS", "04:10", 5);
      phase(nba.deck, ot, MatchAccent.EXTRA, t + 3000, tag + "overtime");
    }
  }

  // Exercise the football match center independently from the scoreboard and NBA plots.
  private void possession(boolean en, String tag) throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    d.appearance = en ? 1 : 2;
    d.english = en;
    data.choose("401884700");
    d.studio.match(d.hero());
    capture(d, data.now, tag + "possession");
  }

  private void phase(Deck d, Match m, MatchAccent expected, long at, String name) throws Exception {
    d.moments.resume();
    update(d, m, at);
    if (!d.hero().key.equals(m.key) || MatchAccent.forGame(d, m, at) != expected)
      throw new AssertionError(name);
    capture(d, at, name);
  }

  // Find the short red stroke in the actual Android raster, under the separate focus layer.
  private void tabChange(Deck d, long at, String tag) throws Exception {
    for (int elapsed : new int[] {0, 90, 180}) {
      if (elapsed > 0) SystemClock.sleep(90);
      Bitmap b = onMain(() -> frame(d, at + elapsed));
      try {
        int center = d.animated() ? Math.round(510 + 225 * elapsed / 180f) : 735;
        // At 90 ms the rounded focus outline crosses part of the slash. Verify both
        // coloured segments in their own bounds instead of sampling a covered pixel.
        int blue = 0, red = 0;
        for (int y = 399; y < 404; y++) {
          for (int x = center - 29; x < center + 29; x++) {
            int pixel = b.getPixel(x, y);
            if (x <= center + 15 && Color.blue(pixel) - Color.red(pixel) > 70) blue++;
            if (x >= center + 17
                && Color.red(pixel) - Color.green(pixel) > 90
                && Color.blue(pixel) - Color.green(pixel) > 14) red++;
          }
        }
        if (elapsed == 90) files.save(b, tag + "transition");
        if (blue < 30 || red < 5)
          throw new AssertionError(
              tag + "tab stroke at " + elapsed + " ms, blue=" + blue + " red=" + red);
      } finally {
        b.recycle();
      }
    }
  }

  private void update(Deck d, Match game, long at) {
    List<Match> next = Collections.singletonList(game);
    d.moments.change(game.league, next, at);
    d.boards.replace(game.league, next, at);
    d.focusGame(game);
    d.reconcile(at);
  }

  // The score layer uses monotonic time, separate from the board's fixture clock.
  private void event(Deck d, long at, int age, String name) throws Exception {
    Bitmap out =
        onMain(
            () -> {
              Bitmap first = frame(d, at, true);
              first.recycle();
              Bitmap shot = frame(d, at + age, true);
              if (!surface.scores.visible()) throw new AssertionError("No cue " + name);
              surface.attach(new Canvas(shot));
              surface.scores.draw(surface, SystemClock.uptimeMillis() + age, d.animated());
              surface.attach(null);
              return shot;
            });
    files.save(out, name);
    out.recycle();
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
    try {
      if (name.startsWith("toronto-")) {
        // Sample the reviewed photo next to the app's digits. Both an opaque centre
        // patch and a missing photo would defeat the selected composition.
        boolean center = name.endsWith("-center"), live = name.contains("-live");
        // The live score can occupy all 435 pixels of the centre label.
        int x0 = center ? 714 : 785, x1 = center ? (live ? 740 : 830) : 1135;
        int y0 = center ? 240 : 260, y1 = center ? 280 : (live ? 274 : 294);
        int min = 255, max = 0;
        for (int y = y0; y < y1; y++)
          for (int x = x0; x < x1; x++) {
            int red = Color.red(bitmap.getPixel(x, y));
            min = Math.min(min, red);
            max = Math.max(max, red);
          }
        if (max - min < 12 || (d.dark() ? max > 165 : min < 115))
          throw new AssertionError("Venue texture " + name + " " + min + "–" + max);
      }
      if (name.endsWith("-possession")) {
        Match game = d.studio.screen.game;
        TeamColors expected = new TeamColors(game.home, game.away, d.dark());
        int home = bitmap.getPixel(167, 854), away = bitmap.getPixel(655, 854);
        if (home == away || home != expected.left || away != expected.right)
          throw new AssertionError("Possession order " + name);
      }
      files.save(bitmap, name);
    } finally {
      bitmap.recycle();
    }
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
    // This capture has no MotionView to paint the separate director clock.
    new DeckPainter(surface, d, now, false).draw();
    long uptime = SystemClock.uptimeMillis();
    if (d.animated()) surface.pulses.draw(surface, uptime);
    surface.cursor.sample(uptime);
    surface.cursor.draw(surface, uptime, d.glass(), d.animated());
    images.end();
    surface.attach(null);
    return out;
  }
}
