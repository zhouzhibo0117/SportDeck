package tv.sportdeck;

import android.content.*;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.view.KeyEvent;
import java.io.*;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.FutureTask;
import java.util.function.*;

/** Drive the real Activity. Deck access is read-only, on the main thread, for assertions. */
class RemoteWalk {
  static final int U = 19,
      D = 20,
      L = 21,
      R = 22,
      OK = 23,
      BACK = 4,
      MENU = 82,
      PREV = 92,
      NEXT = 93;
  final EmulatorSuite suite;
  private MainActivity activity;
  private Deck deck;
  int presses;
  final String folder;

  RemoteWalk(EmulatorSuite suite, String folder) {
    this.suite = suite;
    this.folder = folder;
  }

  private <V> V main(Supplier<V> action) {
    FutureTask<V> task = new FutureTask<>(action::get);
    suite.runOnMainSync(task);
    try {
      return task.get();
    } catch (Exception e) {
      throw new AssertionError(e);
    }
  }

  <V> V read(Function<Deck, V> check) {
    return main(() -> check.apply(deck));
  }

  private String state() {
    return read(
        d ->
            d.page
                + " nav="
                + d.navigation
                + " menu="
                + d.menu.active()
                + " studio="
                + (d.studio.screen == null ? "-" : d.studio.screen.view)
                + " "
                + d.browse.league
                + " "
                + d.browse.metric()
                + " "
                + d.browse.season
                + " "
                + d.browse.focus
                + " page="
                + d.browse.page
                + " row="
                + d.pick
                + " view="
                + d.data.view
                + " cursor="
                + d.data.cursor
                + " pending="
                + d.browse.pending
                + " failed="
                + d.browse.failed);
  }

  void expect(String name, Predicate<Deck> condition) {
    if (!read(condition::test))
      throw new AssertionError(name + " after " + presses + " keys " + state());
  }

  void await(String name, Predicate<Deck> condition) {
    long end = SystemClock.uptimeMillis() + 32000L;
    do {
      if (read(condition::test)) return;
      SystemClock.sleep(150);
    } while (SystemClock.uptimeMillis() < end);
    throw new AssertionError("Timeout " + name + " " + state());
  }

  Pictures pictures() throws Exception {
    Field field = MainActivity.class.getDeclaredField("pictures");
    field.setAccessible(true);
    return (Pictures) field.get(activity);
  }

  void awaitProfileBadge(boolean dark) throws Exception {
    Pictures pictures = pictures();
    await(
        "visible profile badge",
        d -> {
          String ref = d.directory.current.team.logo;
          return pictures.hasBadge(ref) && pictures.get(ref, 160, dark) != null;
        });
  }

  void settleTeamBadges() throws Exception {
    Pictures pictures = pictures();
    long end = SystemClock.uptimeMillis() + 6500;
    do {
      if (read(
          d -> {
            for (Rankings.Row row : d.rankingRows())
              if (!row.team.logo.isEmpty()
                  && !pictures.hasBadge(row.team.logo)
                  && !pictures.failed(row.team.logo)) return false;
            return true;
          })) break;
      SystemClock.sleep(125);
    } while (SystemClock.uptimeMillis() < end);
  }

  NavigationSample sample;

  int speed() throws Exception {
    new NavigationSample().run(this, activity);
    return presses;
  }

  void key(int... sequence) {
    for (int code : sequence) hold(code, 1, 0);
  }

  // A held D-pad key has one down time, increasing repeat counts and a single release.
  void hold(int code, int steps, long intervalMs) {
    hold(code, steps, intervalMs, null);
  }

  void hold(int code, int steps, long intervalMs, Runnable beforeRelease) {
    press(code, steps, intervalMs, beforeRelease, 80);
  }

  void rapidKey(int code) {
    press(code, 1, 0, null, 32);
  }

  private void press(int code, int steps, long intervalMs, Runnable beforeRelease, long settleMs) {
    long down = SystemClock.uptimeMillis();
    for (int i = 0; i < steps; i++) {
      if (i > 0) SystemClock.sleep(intervalMs);
      long pressAt = System.nanoTime();
      dispatch(down, code, KeyEvent.ACTION_DOWN, i);
      if (sample != null) sample.press(pressAt);
      presses++;
    }
    if (beforeRelease != null) beforeRelease.run();
    dispatch(down, code, KeyEvent.ACTION_UP, 0);
    SystemClock.sleep(settleMs);
  }

  private void dispatch(long down, int code, int action, int repeat) {
    boolean handled =
        main(
            () ->
                !activity.isFinishing()
                    && !activity.isDestroyed()
                    && activity.dispatchKeyEvent(
                        new KeyEvent(down, SystemClock.uptimeMillis(), action, code, repeat)));
    if (!handled) throw new AssertionError("Key not handled " + code + " " + state());
  }

  FocusMotion cursor() throws Exception {
    Field view = MainActivity.class.getDeclaredField("stage");
    view.setAccessible(true);
    Object stage = view.get(activity);
    Field surface = stage.getClass().getDeclaredField("surface");
    surface.setAccessible(true);
    return ((AndroidSurface) surface.get(stage)).cursor;
  }

  MotionView overlay() throws Exception {
    Field view = MainActivity.class.getDeclaredField("motion");
    view.setAccessible(true);
    return (MotionView) view.get(activity);
  }

  boolean changingTab() {
    return main(activity::changingTab);
  }

  /**
   * A press can arrive during the 58–160 ms entry animation. The destination must never change, and
   * the visible outline may only finish the movement already in progress.
   */
  void checkListArrows(int... keys) throws Exception {
    FocusMotion cursor = cursor();
    Field field = FocusMotion.class.getDeclaredField("to");
    field.setAccessible(true);
    float[] goal = (float[]) field.get(cursor);
    int selected = read(d -> d.studio.screen.cursor);
    await("Find list drawn", d -> cursor.visible && goal[0] >= 750 && goal[2] >= 1000);
    float[] row = main(goal::clone);
    float[] prior = main(() -> cursor.bounds.clone());
    Predicate<Deck> stays =
        d -> {
          if (!cursor.visible
              || d.tabs.focused()
              || d.studio.screen.cursor != selected
              || !Arrays.equals(row, goal)
              || cursor.bounds[0] < 750
              || cursor.bounds[2] < 1000) return false;
          for (int i = 0; i < row.length; i++) {
            float v = cursor.bounds[i];
            if (v < Math.min(prior[i], row[i]) || v > Math.max(prior[i], row[i])) return false;
            prior[i] = v;
          }
          return true;
        };
    for (int code : keys) {
      long down = SystemClock.uptimeMillis();
      dispatch(down, code, KeyEvent.ACTION_DOWN, 0);
      presses++;
      expect("no header flash on key down", stays);
      dispatch(down, code, KeyEvent.ACTION_UP, 0);
      SystemClock.sleep(42);
      expect("outline stays in list", stays);
    }
    await("outline reached selected row", d -> stays.test(d) && Arrays.equals(row, cursor.bounds));
  }

  Bitmap capture(String name) {
    // UiAutomation can return null while the compositor swaps surfaces. Never retry a bad frame.
    for (int i = 0; i < 3; i++) {
      if (i != 0) SystemClock.sleep(80);
      Bitmap frame = suite.getUiAutomation().takeScreenshot();
      if (frame != null) return frame;
    }
    throw new AssertionError("No screenshot " + name);
  }

  void shot(String name) throws Exception {
    if (folder.isEmpty()) return;
    SystemClock.sleep(600);
    if (!main(() -> activity.hasWindowFocus())) throw new AssertionError("Lost window " + name);
    Bitmap b = capture(name);
    File dir = new File(activity.getExternalCacheDir(), folder);
    if (!dir.isDirectory() && !dir.mkdir()) throw new IOException("Screenshot directory");
    try (OutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
      if (!b.compress(Bitmap.CompressFormat.PNG, 100, out))
        throw new IOException("Screenshot " + name);
    } finally {
      b.recycle();
    }
    suite.report.append("screen ").append(name).append("\n");
  }

  void launch() throws Exception {
    suite.viewer.defaults();
    Context context = suite.getTargetContext();
    activity =
        (MainActivity)
            suite.startActivitySync(
                new Intent(Intent.ACTION_MAIN)
                    .setClass(context, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    Field field = MainActivity.class.getDeclaredField("deck");
    field.setAccessible(true);
    deck = (Deck) field.get(activity);
    await("main window", d -> activity.hasWindowFocus());
  }

  void close() {
    if (activity != null) {
      suite.runOnMainSync(activity::finish);
      // finish() posts a lifecycle transaction. A queue-idle callback can run before onPause.
      await("activity destroyed", d -> activity.isDestroyed());
      suite.waitForIdleSync();
      java.util.concurrent.CountDownLatch saved = new java.util.concurrent.CountDownLatch(1);
      android.os.AsyncTask.SERIAL_EXECUTOR.execute(saved::countDown);
      try {
        if (!saved.await(8, java.util.concurrent.TimeUnit.SECONDS))
          throw new AssertionError("Viewer preferences still being saved");
      } catch (InterruptedException ex) {
        Thread.currentThread().interrupt();
        throw new AssertionError(ex);
      }
    }
  }

  void tab(int index) {
    key(U);
    expect("home to navigation", d -> d.navigation && d.nav == 0);
    for (int i = 1; i < index; i++) key(R);
    key(D);
    expect("tab " + index, d -> d.tabs.selected() == index && (index == 4 || !d.navigation));
  }

  void firstLeague() {
    tab(3);
    key(L);
    for (int i = 0; i < League.ALL.size() && read(d -> d.browse.league.position() > 0); i += 8)
      key(PREV);
    expect("first competition", d -> d.data.cursor < 0 && d.browse.league == League.ALL.get(0));
  }

  void competition(League league) {
    firstLeague();
    for (int i = 0; i < league.position(); i++) key(D);
    key(BACK);
    expect("Search", d -> d.browse.league == league && d.data.cursor == DataHub.SEARCH);
  }

  void season(int year) {
    key(R, R, R, OK);
    expect("season picker", d -> d.menu.active() && d.data.cursor == DataHub.SEASON);
    int dest =
        read(d -> RankingSeason.years(d.browse.league, System.currentTimeMillis()).indexOf(year))
            + 1;
    if (year != 0 && dest == 0) throw new AssertionError("Missing edition " + year);
    int delta = dest - read(d -> d.menu.cursor);
    for (int i = 0; i < Math.abs(delta) / 4; i++) key(delta > 0 ? D : U);
    for (int i = 0; i < Math.abs(delta) % 4; i++) key(delta > 0 ? R : L);
    key(OK);
    expect("selected " + year, d -> !d.menu.active() && d.browse.season == year);
  }

  void ready() {
    await("ranking", d -> d.browse.ranking != null || d.browse.failed > 0);
    if (read(d -> d.browse.ranking == null)) {
      key(OK);
      await("ranking retry", d -> d.browse.ranking != null);
    }
  }

  /** Changing basis follows the selected athlete, even if the new rank is on a later page. */
  private void enterRanking(Rankings ranks, String previous) {
    boolean available = false;
    if (!previous.isEmpty())
      for (Rankings.Page p : ranks.pages)
        for (Rankings.Row r : p.rows)
          if (r.athlete != null && previous.equals(r.athlete.id)) available = true;
    if (available) {
      expect(
          "same athlete after switching basis " + previous,
          d ->
              d.browse.focus == Browse.Focus.RESULTS
                  && d.pick >= 0
                  && previous.equals(d.rankingRows().get(d.pick).athlete.id));
      key(L);
      new BetaRoutes(this).option(Icon.UP);
    } else {
      expect("new table at options", d -> d.pick < 0 && d.browse.focus == Browse.Focus.OPTIONS);
      key(D);
    }
    expect("read from top", d -> d.browse.page == 0 && d.pick == 0);
  }

  int tables() throws Exception {
    launch();
    firstLeague();
    int queries = 0, rows = 0, pages = 0, empty = 0;
    List<String> missing = new ArrayList<>();
    for (League league : League.ALL) {
      if (league.position() > 0) key(D);
      key(R);
      for (Rankings.Metric metric : Rankings.Metric.forLeague(league)) {
        if (metric != Rankings.Metric.forLeague(league).get(0)) key(R);
        String selected = "";
        for (int basis = 0; basis < (metric.total() != metric ? 2 : 1); basis++) {
          Rankings.Metric wanted = basis == 0 ? metric : metric.total();
          if (read(d -> d.browse.metric() != wanted && d.browse.nbaPlayers())) key(OK);
          String previous = selected;
          expect(
              "query " + league + " " + wanted,
              d ->
                  d.browse.league == league
                      && d.browse.metric() == wanted
                      && (d.browse.focus == Browse.Focus.OPTIONS
                          || !previous.isEmpty() && d.browse.focus == Browse.Focus.RESULTS));
          ready();
          Rankings r = read(d -> d.browse.ranking);
          if (r.metric != wanted || r.league != league)
            throw new AssertionError("Stale table " + league + " " + wanted);
          queries++;
          String id = league + "-" + wanted;
          if (r.pages.isEmpty()) {
            missing.add(id + " " + r.season);
            empty++;
            shot("empty-" + id);
          } else {
            if (wanted == Rankings.Metric.PTS_TOTAL
                || wanted == Rankings.Metric.PTS
                || wanted == Rankings.Metric.TABLE
                    && (league == League.NBA || league == League.MLS || league == League.CHAMPIONS))
              shot("table-" + id);
            enterRanking(r, previous);
            int page = 0;
            for (Rankings.Page p : r.pages) {
              if (page > 0) key(NEXT);
              final int current = page++;
              expect(
                  "read " + id + " page " + current,
                  d -> d.pick >= 0 && d.browse.page == current && !d.rankingRows().isEmpty());
              pages++;
              for (Rankings.Row row : p.rows) {
                if (row.team == null
                    || row.team.id.isEmpty()
                    || wanted != Rankings.Metric.TABLE && row.athlete == null)
                  throw new AssertionError("Incomplete identity " + id + " " + current);
                rows++;
              }
            }
            if (basis == 0 && metric.total() != metric)
              selected = read(d -> d.rankingRows().get(d.pick).athlete.id);
            key(BACK);
          }
        }
      }
      suite
          .report
          .append("league ")
          .append(league)
          .append(" cumulative ")
          .append(queries)
          .append(" / ")
          .append(pages)
          .append(" / ")
          .append(rows)
          .append("\n");
      android.util.Log.i(
          "SportDeckQA", league + " queries " + queries + " pages " + pages + " rows " + rows);
      key(BACK, L);
    }
    suite
        .report
        .append("empty ")
        .append(empty)
        .append(" ")
        .append(missing)
        .append(", remote keys ")
        .append(presses)
        .append("\n");
    if (rows == 0) throw new AssertionError("All tables empty");
    return queries;
  }
}
