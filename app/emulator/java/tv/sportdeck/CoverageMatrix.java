package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import android.content.Context;
import android.graphics.Bitmap;
import java.nio.file.Files;
import java.util.*;

/** Bounded local coverage. Selecting a query does not count as verifying a server response. */
final class CoverageMatrix {
  private final EmulatorSuite suite;
  private final DesktopSurface canvas = new DesktopSurface();
  private static final long SEED = 20261226L;
  private int nodes;

  CoverageMatrix(EmulatorSuite suite) {
    this.suite = suite;
  }

  int artwork() throws Exception {
    Context context = suite.getTargetContext();
    CrestResources crests = new CrestResources(context);
    Set<Integer> tested = new HashSet<>();
    int excluded = 0;
    int[] pixels = new int[96 * 96];
    for (boolean dark : new boolean[] {false, true}) {
      String list = dark ? "beta_night.tsv" : "beta_crests.tsv";
      for (String line : Files.readAllLines(TestData.root.resolve("tools").resolve(list))) {
        String name = "crest_" + line.split("\t")[0] + (dark ? "_night" : "");
        int id = context.getResources().getIdentifier(name, "drawable", context.getPackageName());
        if (context.getPackageName().equals("tv.sportdeck.live")) {
          if (id != 0) throw new AssertionError(name + " present in public APK");
          excluded++;
          continue;
        }
        if (id == 0 || !tested.add(id)) throw new AssertionError(name + " missing or duplicate");
        Bitmap b = crests.render(id, 96);
        int w = b.getWidth(), h = b.getHeight(), ink = 0;
        b.getPixels(pixels, 0, w, 0, 0, w, h);
        b.recycle();
        for (int i = 0; i < w * h; i++) if ((pixels[i] >>> 24) > 100) ink++;
        if (ink < w * h / 50) throw new AssertionError(name + " blank");
      }
    }
    return excluded + tested.size();
  }

  void frame(Deck d, long now, boolean focus) {
    canvas.labels.clear();
    canvas.requested.clear();
    new DeckPainter(canvas, d, now).draw();
    if (!canvas.balanced() || canvas.labels.isEmpty() || focus && canvas.focusCount != 1)
      throw new AssertionError("Empty view, clip or focus count " + canvas.focusCount);
    DesktopSurface.Rect r = canvas.focusBounds;
    if (canvas.focusCount > 0
        && (r.x < 0
            || r.y < 0
            || r.x + r.width > 1920
            || r.y + r.height > 1080
            || r.width <= 0
            || r.height <= 0))
      throw new AssertionError(
          "Offscreen focus " + r.x + " " + r.y + " " + r.width + " " + r.height);
    for (SpokenControls.Item item : new SpokenControls(d, now).items) {
      if (item.text.trim().isEmpty()
          || item.w <= 0
          || item.h <= 0
          || item.x + item.w <= 0
          || item.x >= 1920
          || item.y + item.h <= 0
          || item.y >= 1080) throw new AssertionError("Invalid control " + item.identity);
      nodes++;
    }
  }

  int seasons() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    d.go(Deck.SECTIONS.indexOf(Deck.Page.RANKINGS), t.now);
    d.reduceMotion = true;
    Browse b = d.browse;
    int choices = 0, queries = 0;
    for (League l : League.ALL) {
      b.enter(l);
      List<Integer> years = new ArrayList<>(RankingSeason.years(l, t.now));
      years.add(0, 0);
      for (int i = 0; i < years.size(); i++) {
        int year = years.get(i);
        d.data.control(DataHub.SEASON);
        d.input(OK, t.now);
        if (d.menu.items.size() != years.size()) throw new AssertionError(l + " season count");
        if (i > 0) d.input(RIGHT, t.now);
        if (d.menu.cursor != i) throw new AssertionError(l + " unreachable " + year);
        frame(d, t.now, true);
        d.input(OK, t.now);
        if (d.menu.active() || b.season != year || b.league != l)
          throw new AssertionError(l + " " + year);
        choices++;
        for (int m = 0; m < Rankings.Metric.forLeague(l).size(); m++) {
          d.data.table(m);
          for (int basis = 0; basis < (b.nbaPlayers() ? 2 : 1); basis++) {
            if (b.nbaPlayers() && b.totals != (basis == 1)) d.input(OK, t.now);
            Rankings.Metric metric = Rankings.Metric.forLeague(l).get(m);
            if (b.metric() != (basis == 0 ? metric : metric.total()) || b.season != year)
              throw new AssertionError(l + " " + year + " " + metric);
            queries++;
            for (int variant = 0; variant < 4; variant++) {
              d.english = (variant & 1) != 0;
              d.appearance = 1 + (variant >> 1);
              d.largeRankings((variant == 1 || variant == 2));
              try {
                frame(d, t.now, true);
                canvas.textBounds.check(164, 954);
              } catch (Throwable e) {
                throw new AssertionError(
                    l + " " + year + " " + b.metric() + " variant " + variant, e);
              }
            }
          }
        }
      }
    }
    suite
        .report
        .append("competitions ")
        .append(League.ALL.size())
        .append(", season choices incl Latest ")
        .append(choices)
        .append(", control observations ")
        .append(nodes)
        .append("\n");
    return queries;
  }

  int walk() throws Exception {
    TestData t = new TestData();
    Random random = new Random(SEED);
    Deck.Key[] moves = {
      LEFT, RIGHT, UP, DOWN, OK, BACK, MENU, STAR, SEARCH, PAUSE, NEXT, PREV, DOWN, LEFT, RIGHT, OK,
      OK, DOWN, UP, BACK
    };
    Set<Deck.Page> pages = EnumSet.noneOf(Deck.Page.class);
    Set<Deck.Key> keys = EnumSet.noneOf(Deck.Key.class);
    Set<Studio.View> views = EnumSet.noneOf(Studio.View.class);
    int count = 0;
    for (int run = 0; run < 180; run++) {
      Deck d = new Deck(t.boards);
      d.catalog = t.names;
      d.mode = run / 10 % 3;
      d.effects = run / 30 % 3;
      d.appearance = 1 + (run / 30 % 2);
      d.english = (run / 10 % 2) == 1;
      d.reduceMotion = run >= 90;
      d.reconcile(t.now);
      int start = run % 10;
      if (start < 6) d.go(start, t.now);
      else if (start == 6) d.openMatch(d.hero());
      else d.options(Deck.Page.values()[start]);
      StringBuilder path = new StringBuilder();
      try {
        for (int i = 0; i < 90; i++) {
          long now = t.now + 320L * i;
          pages.add(d.studio.atRoot() ? Deck.Page.STUDIO : d.page);
          if (d.studio.screen != null) views.add(d.studio.screen.view);
          frame(d, now, false);
          Deck.Key key = moves[random.nextInt(moves.length)];
          keys.add(key);
          path.append(" ").append(key);
          count++;
          if (!d.input(key, now)) break;
          d.tick(now + 160);
        }
      } catch (Throwable e) {
        throw new AssertionError("seed " + SEED + " run " + run + " " + d.page + path, e);
      }
    }
    if (keys.size() != Deck.Key.values().length || pages.size() != Deck.Page.values().length)
      throw new AssertionError("Incomplete walk " + keys + " " + pages);
    suite
        .report
        .append("seed ")
        .append(SEED)
        .append(", keys ")
        .append(keys.size())
        .append(", pages ")
        .append(pages.size())
        .append(", studio sampled ")
        .append(views)
        .append("\n");
    return count;
  }
}
