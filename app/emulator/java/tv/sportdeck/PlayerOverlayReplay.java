package tv.sportdeck;

import android.graphics.*;
import android.os.SystemClock;
import android.text.Layout;
import android.view.*;
import android.widget.TextView;
import java.util.*;

/** Check the composited pixels, including the SurfaceView hole. No broadcast or secure window. */
final class PlayerOverlayReplay {
  private static final int FRAME = 0xff1e4345;
  private final RemoteWalk w;
  private MainActivity owner;
  private PlayerHud hud;
  private WatchSession session;
  private VideoSelection feeds;
  private boolean en;
  private int edgeChecks;

  PlayerOverlayReplay(RemoteWalk walk) {
    w = walk;
  }

  void run() throws Exception {
    owner = (MainActivity) w.overlay().getContext();
    for (boolean english : new boolean[] {true, false})
      for (boolean dark : new boolean[] {true, false}) {
        en = english;
        String id = (en ? "en" : "zh") + (dark ? "-dark" : "-light");
        try {
          attach(dark);
          w.suite.record(
              id + " stats",
              () -> {
                edgeChecks = 0;
                new PlayerStatsReplay(this, w, hud, session, en).run(id);
                return edgeChecks;
              });
          w.suite.record(id + " scores", () -> cards(id));
          w.suite.record(id + " strip", () -> strip(id));
          w.suite.record(id + " feeds", () -> picker(id));
        } finally {
          if (hud != null) ui(hud::stop);
        }
      }
  }

  void ui(Runnable r) {
    w.read(
        d -> {
          r.run();
          return true;
        });
  }

  private final Map<String, Match.Team> teams = new HashMap<>();
  private Match nba, football;

  private Match upcoming(String id, String away, String home, long start) {
    return new Match(
        League.NBA,
        id,
        start,
        Match.State.PRE,
        "",
        "",
        0,
        teams.get(home),
        teams.get(away),
        "",
        "",
        nba.logo,
        nba.darkLogo,
        nba.context);
  }

  private void attach(boolean dark) throws Exception {
    PlaybackScenarios f = new PlaybackScenarios();
    Catalog catalog = TestData.catalog();
    EspnFeed feed = new EspnFeed(catalog, null);
    nba = feed.parse(League.NBA, TestData.bytes("nba")).get(0);
    football = feed.parse(League.PREMIER, TestData.bytes("eng.1")).get(0);
    Rankings standings =
        new RankingParser(catalog)
            .parse(League.NBA, Rankings.Metric.TABLE, TestData.bytes("standings-nba"));
    for (Rankings.Page page : standings.pages)
      for (Rankings.Row r : page.rows) teams.put(r.team.abbr, r.team);
    Calendar kick = Calendar.getInstance();
    kick.add(Calendar.DAY_OF_MONTH, 1);
    kick.set(Calendar.HOUR_OF_DAY, 4);
    kick.set(Calendar.MINUTE, 0);
    Match main = f.match("991021", 4, 4);
    Match a = upcoming("991022", "MIL", "ATL", kick.getTimeInMillis());
    Match b = upcoming("991023", "LAC", "CLE", kick.getTimeInMillis());
    Deck d = f.board(main, a, b);
    d.catalog = catalog;
    session = new WatchSession(d, main, f.at);
    feeds = new VideoSelection(Arrays.asList("中文高清Q⑤", "中文高清M⑥", "高清⑦", "高清⑧"));
    long now = SystemClock.elapsedRealtime();
    for (int i = 0; i < 2; i++)
      session.viewer.feeds.first(main.key, feeds.labels.get(i), 1000, 1280, 720, now);
    feeds.missing(3, now);
    ui(
        () -> {
          owner.getIntent().putExtra("motion", dark);
          hud = new PlayerHud(owner, feeds, new LiveTuning(4), en, dark, session);
          hud.hide();
          hud.surface
              .getHolder()
              .addCallback(
                  new SurfaceHolder.Callback() {
                    public void surfaceCreated(SurfaceHolder holder) {}

                    public void surfaceDestroyed(SurfaceHolder holder) {}

                    public void surfaceChanged(
                        SurfaceHolder holder, int fmt, int width, int height) {
                      Canvas c = holder.lockCanvas();
                      if (c != null) {
                        c.drawColor(FRAME);
                        holder.unlockCanvasAndPost(c);
                      }
                    }
                  });
          owner.setContentView(hud.screen);
        });
    w.await(
        "synthetic video",
        x -> hud.surface.getHolder().getSurface().isValid() && hud.screen.getWidth() > 0);
    ui(() -> hud.size(1280, 720));
    SystemClock.sleep(160);
  }

  View pausedCard() {
    ArrayList<View> titles = new ArrayList<>();
    hud.screen.findViewsWithText(titles, en ? "Paused" : "已暂停", View.FIND_VIEWS_WITH_TEXT);
    if (titles.isEmpty()) throw new AssertionError("Pause status missing");
    return (View) titles.get(0).getParent();
  }

  private int cards(String id) throws Exception {
    edgeChecks = 0;
    ui(() -> hud.scores.toggle());
    SystemClock.sleep(400);
    ui(() -> hud.scores.move(1));
    w.shot(id + "-scores");
    checkCrests();
    View panel = hud.scores;
    checkEdges(panel);
    w.expect(
        "both teams on selected row",
        d ->
            panel.getContentDescription().toString().contains(teams.get("LAC").name(en))
                && panel.getContentDescription().toString().contains("04:00"));

    ui(() -> hud.info("Test", en ? "Buffering…" : "正在缓冲…", false));
    SystemClock.sleep(200);
    checkEdges(panel);
    ui(
        () -> {
          hud.hide();
          hud.size(640, 480);
        });
    SystemClock.sleep(200);
    w.expect(
        "source change retains sidebar",
        d ->
            hud.surface.getRight() < panel.getLeft()
                && Math.abs(hud.surface.getWidth() * 3 - hud.surface.getHeight() * 4) <= 4);
    checkEdges(panel);
    ui(
        () -> {
          hud.scores.toggle();
          hud.size(1280, 720);
          long at = System.currentTimeMillis();
          session.others.clear();
          session.others.add(new PlayerMotion.Score(live(football, 2, 1), at));
          session.others.add(new PlayerMotion.Score(live(nba, 123, 118), at));
          hud.scores.toggle();
        });
    SystemClock.sleep(550);
    w.shot(id + "-live");
    checkEdges(panel);
    ui(
        () -> {
          hud.paused(true);
          hud.playing("Test", 0, true);
          hud.expanded -= 16000;
        });
    w.await("compact pause", d -> hud.compact);
    w.expect("paused card clears sidebar", d -> pausedCard().getRight() <= panel.getLeft());
    checkEdges(panel);
    ui(
        () -> {
          hud.paused(false);
          hud.hide();
        });
    if (en) {
      ui(
          () -> {
            hud.scores.toggle();
            session.others.remove(1);
            session.delay = 20;
            hud.scores.toggle();
          });
      w.shot(id + "-delay");
      w.expect(
          "waiting with one live game",
          d -> panel.getContentDescription().toString().contains("Waiting for delay"));
      ui(
          () -> {
            hud.scores.toggle();
            session.others.clear();
            hud.scores.toggle();
          });
      w.shot(id + "-empty");
      w.expect("empty state", d -> hud.scores.selected() == null);
    }
    return edgeChecks;
  }

  /** Compare distinctive inks in the four pinned badges, allowing for TV resampling. */
  private void checkCrests() {
    long end = SystemClock.elapsedRealtime() + 4000;
    int[] inks = {0x004c26, 0xe9072b, 0x07103e, 0xcb9558};
    String[] teams = {"MIL", "ATL", "LAC", "CLE"};
    List<String> missing = new ArrayList<>();
    do {
      missing.clear();
      Bitmap b = w.capture("player composite");
      try {
        int[] pos =
            w.read(
                d -> {
                  int[] p = new int[2];
                  hud.scores.getLocationOnScreen(p);
                  return p;
                });
        float unit = hud.scores.getWidth() / (float) PlayerLayout.PANEL_W;
        for (int i = 0; i < teams.length; i++) {
          int x = i % 2 == 0 ? 88 : 412, y = i < 2 ? 181 : 531;
          int ink = 0;
          for (int dx = -54; dx < 54; dx += 2)
            for (int dy = -54; dy < 54; dy += 2) {
              int c =
                  b.getPixel(
                      pos[0] + Math.round((x + dx) * unit), pos[1] + Math.round((y + dy) * unit));
              if (Math.abs(Color.red(c) - Color.red(inks[i])) < 12
                  && Math.abs(Color.green(c) - Color.green(inks[i])) < 12
                  && Math.abs(Color.blue(c) - Color.blue(inks[i])) < 12) ink++;
            }
          if (ink < 40) missing.add(teams[i]);
        }
      } finally {
        b.recycle();
      }
      if (missing.isEmpty()) return;
      SystemClock.sleep(100);
    } while (SystemClock.elapsedRealtime() < end);
    throw new AssertionError("Missing team crests: " + missing);
  }

  private int strip(String id) throws Exception {
    edgeChecks = 0;
    WatchScore board =
        w.read(
            d -> {
              if (hud.scores.open) hud.scores.toggle();
              hud.hide();
              session.delay = 0;
              session.current =
                  new PlayerMotion.Score(session.current.match, System.currentTimeMillis());
              WatchScore result = new WatchScore(owner, hud.screen, session, en);
              result.show();
              return result;
            });
    try {
      View view = w.read(d -> hud.screen.getChildAt(hud.screen.getChildCount() - 1));
      SystemClock.sleep(260);
      w.shot(id + "-strip");
      checkEdges(view);
      int collapsed = w.read(d -> view.getHeight());
      ui(() -> board.adjust(120));
      SystemClock.sleep(250);
      checkEdges(view);
      w.shot(id + "-calibration");
      w.expect("calibration opens a second row", d -> view.getHeight() > collapsed);
      w.expect(
          "delay hides new score",
          d ->
              view.getContentDescription()
                  .toString()
                  .contains(en ? "Waiting for delay" : "等待延迟比分"));
    } finally {
      ui(board::stop);
    }
    return edgeChecks;
  }

  private Match.Team points(Match.Team t, int score) {
    return new Match.Team(
        t.id,
        t.en,
        t.zh,
        t.shortEn,
        t.abbr,
        t.logo,
        "",
        t.color,
        score,
        -1,
        Collections.emptyList(),
        Collections.emptyMap());
  }

  private Match live(Match game, int home, int away) {
    return new Match(
        game.league,
        "991024",
        System.currentTimeMillis() - 4000000,
        Match.State.LIVE,
        "STATUS_IN_PROGRESS",
        game.nba() ? "01:59" : "82'",
        game.nba() ? 4 : 2,
        points(game.home, home),
        points(game.away, away),
        "",
        "",
        game.logo,
        game.darkLogo,
        game.context);
  }

  private int picker(String id) throws Exception {
    edgeChecks = 0;
    ui(
        () -> {
          if (hud.scores.open) hud.scores.toggle();
          hud.hide();
        });
    SystemClock.sleep(360);
    ui(() -> hud.choose(2, 0));
    SystemClock.sleep(180);
    View menu = menu();
    checkEdges(menu);
    ui(() -> hud.motion.dock(true));
    SystemClock.sleep(300);
    w.shot(id + "-feeds-left");
    checkEdges(menu);
    ui(() -> hud.motion.dock(false));
    SystemClock.sleep(300);
    w.shot(id + "-feeds-right");
    checkEdges(menu);
    ui(
        () -> {
          List<String> names = new ArrayList<>(feeds.labels);
          for (int i = 5; i <= 14; i++) names.add(i == 13 ? "中文高清M13" : "原声" + i);
          feeds = new VideoSelection(names);
          feeds.missing(13, SystemClock.elapsedRealtime());
          hud.bind(feeds, new LiveTuning(names.size()));
          hud.choose(13, 0);
          hud.motion.dock(true);
        });
    SystemClock.sleep(320);
    checkEdges(menu);
    ui(() -> hud.motion.dock(false));
    SystemClock.sleep(280);
    w.shot(id + "-feeds-list");
    checkEdges(menu);
    ui(
        () -> {
          hud.choose(1, 0);
          hud.switching(1, 0);
          hud.motion.finish(true, false);
        });
    SystemClock.sleep(370);
    checkEdges(menu);
    w.expect("picker recovered", d -> hud.choosing());
    ui(
        () -> {
          hud.motion.dock(true);
          hud.motion.dock(false);
          hud.motion.dock(true);
        });
    SystemClock.sleep(320);
    checkEdges(menu);
    w.expect("last docking request", d -> menu.getRight() <= hud.screen.getWidth() / 2);
    return edgeChecks;
  }

  private View menu() {
    return w.read(
        d -> {
          ArrayList<View> titles = new ArrayList<>();
          hud.screen.findViewsWithText(
              titles, en ? "Live feeds" : "切换信号", View.FIND_VIEWS_WITH_TEXT);
          return (View) titles.get(0).getParent();
        });
  }

  void checkEdges(View... boxes) {
    Bitmap pixels = w.capture("player composite");
    try {
      for (View box : boxes) {
        Rect rect =
            w.read(
                d -> {
                  int[] xy = new int[2];
                  box.getLocationOnScreen(xy);
                  return new Rect(xy[0], xy[1], xy[0] + box.getWidth(), xy[1] + box.getHeight());
                });
        int dx = Math.max(5, rect.width() / 55);
        for (int x : new int[] {rect.left + dx, rect.right - dx}) {
          for (float percent : box == hud.scores ? new float[] {.22f, .68f} : new float[] {.5f}) {
            int y = rect.top + Math.round(rect.height() * percent), c = pixels.getPixel(x, y);
            edgeChecks++;
            if (Color.alpha(c) < 240 || Color.blue(c) < 27 || Color.green(c) >= Color.blue(c))
              throw new AssertionError(
                  "Missing panel edge "
                      + rect
                      + " x="
                      + x
                      + " y="
                      + y
                      + " actual="
                      + Integer.toHexString(c));
          }
        }
        if (box != hud.scores) {
          ui(() -> checkText(box));
        }
      }
    } finally {
      pixels.recycle();
    }
  }

  private void checkText(View box) {
    if (!box.isShown()) return;
    if (box instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) box;
      for (int i = 0; i < group.getChildCount(); i++) checkText(group.getChildAt(i));
    } else if (box instanceof TextView) {
      TextView label = (TextView) box;
      Layout layout = label.getLayout();
      if (layout == null || layout.getHeight() > label.getHeight())
        throw new AssertionError("Vertical overflow " + label.getText());
      for (int i = 0; i < layout.getLineCount(); i++)
        if (layout.getEllipsisCount(i) != 0)
          throw new AssertionError("Ellipsis " + label.getText());
    }
  }
}
