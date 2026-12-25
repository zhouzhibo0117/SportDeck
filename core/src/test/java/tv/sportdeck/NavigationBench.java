package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/**
 * Measures desktop work per key. This deliberately excludes Android composition and display time.
 */
public final class NavigationBench {
  private static final class Samples {
    final List<Long> inputs = new ArrayList<>(), frames = new ArrayList<>();

    void print(String label) {
      Collections.sort(inputs);
      Collections.sort(frames);
      int n = inputs.size();
      if (n == 0) return;
      int rank = (int) Math.ceil(.95 * n) - 1;
      int longFrames = 0;
      for (long ns : frames) if (ns > 16666667L) longFrames++;
      System.out.printf(
          Locale.ROOT,
          "%s  n=%d  input p95=%.3f ms  input + paint p50=%.3f p95=%.3f p99=%.3f max=%.3f ms "
              + " >16.67ms=%d%n",
          label,
          n,
          inputs.get(rank) / 1e6,
          frames.get((n - 1) / 2) / 1e6,
          frames.get(rank) / 1e6,
          frames.get((int) Math.ceil(.99 * n) - 1) / 1e6,
          frames.get(n - 1) / 1e6,
          longFrames);
    }
  }

  private final TestData data;
  private final DesktopSurface s = new DesktopSurface();
  private final Deck d;
  private long now;
  private final Samples enter = new Samples(),
      focus = new Samples(),
      tabs = new Samples(),
      lineup = new Samples();
  private boolean enabled;
  private int interval;

  private NavigationBench() throws Exception {
    data = new TestData();
    d = data.deck;
    now = data.now;
  }

  private void step(Deck.Key k, Samples samples) {
    now += interval;
    long start = System.nanoTime();
    if (!d.input(k, now)) throw new AssertionError("Unexpected exit on " + k);
    long handled = System.nanoTime();
    if (samples == focus || samples == enter && k == DOWN) {
      OptionsPainter painter = new OptionsPainter(s, d, now);
      s.footerNote(painter.focusOnly());
      painter.preview(1);
    } else new DeckPainter(s, d, now).draw();
    long end = System.nanoTime();
    if (enabled && samples != null) {
      samples.inputs.add(handled - start);
      samples.frames.add(end - start);
    }
  }

  private void pass() {
    for (Deck.Key key : new Deck.Key[] {MENU, DOWN, DOWN, DOWN, DOWN, OK}) step(key, enter);
    if (!d.video.service.open) throw new AssertionError("Service page");
    step(BACK, null);
    for (int i = 0; i < 16; i++) step(i % 8 < 4 ? UP : DOWN, focus);
    if (d.row != 4) throw new AssertionError("Settings cursor");
    step(BACK, null);
    data.choose("401910132");
    step(OK, null);
    for (int i = 0; i < 48; i++) {
      step(i % 8 < 4 ? RIGHT : LEFT, tabs);
      int expected = 4 - Math.abs(4 - (i + 1) % 8);
      if (d.tab != expected || d.page != Deck.Page.DETAIL)
        throw new AssertionError(
            "Lost transition " + i + ": expected " + expected + ", got " + d.tab);
    }
    if (d.tab != 0 || d.page != Deck.Page.DETAIL) throw new AssertionError("Navigation drift");
    step(BACK, null);
    data.choose("401884700");
    step(OK, null);
    step(RIGHT, null);
    step(OK, null);
    for (int i = 0; i < 16; i++) step(i % 8 < 4 ? RIGHT : LEFT, lineup);
    step(BACK, null);
    step(BACK, null);
    if (d.page != Deck.Page.HOME) throw new AssertionError("Lost origin");
  }

  public static void main(String[] args) throws Exception {
    LogoBench.run();
    for (int gap : new int[] {100, 68}) {
      NavigationBench test = new NavigationBench();
      test.interval = gap;
      System.out.println("Desktop Java2D, 1920x1080, offline fixtures. Not TV frame timings.");
      test.pass();
      test.pass();
      test.enabled = true;
      for (int i = 0; i < 5; i++) test.pass();
      System.out.println("Simulated interval " + gap + " ms, verified 240/240 NBA steps");
      test.enter.print("Settings sequence");
      test.focus.print("Settings focus");
      test.tabs.print("NBA tabs");
      test.lineup.print("Lineup");
    }
  }
}
