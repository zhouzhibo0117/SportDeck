package tv.sportdeck;

import android.app.*;
import android.content.res.AssetManager;
import android.os.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Runs inside the target app, in a disposable Android TV emulator only. */
public final class EmulatorSuite extends Instrumentation {
  private String suite, folder;
  String route;
  EmulatorPreferences viewer;
  final StringBuilder report = new StringBuilder();
  int failures, groups;

  interface Check {
    int run() throws Exception;
  }

  @Override
  public void onCreate(Bundle args) {
    super.onCreate(args);
    suite = args.getString("suite", "all");
    route = args.getString("route", "");
    folder = args.getString("screens", "");
    start();
  }

  private void copy(AssetManager assets, String from, String to) throws IOException {
    Path dest = TestData.root.resolve(to);
    Files.createDirectories(dest.getParent());
    try (InputStream in = assets.open(from)) {
      Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  void record(String name, Check check) {
    try {
      groups++;
      int n = check.run();
      if (n <= 0) throw new AssertionError("No checks");
      report.append(name).append(" ").append(n).append("\n");
    } catch (Throwable error) {
      failures++;
      report
          .append(name)
          .append(" FAILED ")
          .append(android.util.Log.getStackTraceString(error))
          .append("\n");
    }
  }

  @Override
  public void onStart() {
    Bundle result = new Bundle();
    try {
      String target = getTargetContext().getPackageName();
      boolean beta = target.equals("tv.sportdeck.live.beta");
      if ((!beta && !target.equals("tv.sportdeck.live"))
          || !getTargetContext().getPackageManager().hasSystemFeature("android.software.leanback")
          || !(Build.HARDWARE.startsWith("ranchu") || Build.HARDWARE.startsWith("goldfish")))
        throw new AssertionError("Expected Android TV AVD and a known SportDeck package");
      TestData.root =
          Files.createTempDirectory(getTargetContext().getCacheDir().toPath(), "tv-qa-");
      try {
        AssetManager assets = getContext().getAssets();
        for (String file : assets.list("fixtures"))
          copy(assets, "fixtures/" + file, "tests/fixtures/" + file);
        for (String file :
            new String[] {
              "beta_crests.tsv", "beta_night.tsv", "beta_prizes.tsv", "crest_sources.tsv"
            }) copy(assets, file, "tools/" + file);
        copy(getTargetContext().getAssets(), "names.tsv", "app/src/main/assets/names.tsv");
        DesktopSurface.fonts = BoardFonts.get(getTargetContext().getAssets());
        if (selected("fixtures")) fixtures();
        if (suite.equals("draws"))
          record(
              "UCL matches",
              () -> {
                Catalog names = TestData.catalog();
                SeasonFeed seasons =
                    new SeasonFeed(
                        new EspnFeed(names, null),
                        (l, date, limit) -> {
                          String key = RankingAudit.key(DrawAudit.address(l, date, limit));
                          return RankingAudit.unpack(assets.open("draws/" + key));
                        });
                int matches = DrawAudit.check(seasons, names);
                report.append(
                    "NBA 1984-2026, UCL 2003-2026 and Copa America 2021 draws verified\n");
                return matches;
              });
        if (suite.equals("history")) record("archived queries", new HistoryReplay(this)::run);
        if (selected("matrix")) {
          CoverageMatrix matrix = new CoverageMatrix(this);
          record("packaged crest decodes", matrix::artwork);
          record("season and metric queries", matrix::seasons);
          record("directional inputs", matrix::walk);
          ControlSweep controls = new ControlSweep(this, matrix);
          record("virtual clicks", controls::visible);
          record("secondary views", () -> new StudioSweep(this, matrix).run());
          record("champion profile round trips", controls::champions);
        }
        if (!folder.isEmpty() && !folder.matches("qa-[a-f0-9]{16}"))
          throw new IllegalArgumentException("screens");
        if (suite.equals("offline-crests")) {
          record("offline crest loads", new OfflineCrests(this, folder)::run);
          try (EmulatorPreferences saved = new EmulatorPreferences(getTargetContext())) {
            viewer = saved;
            OfflineRoute walk = new OfflineRoute(this, folder);
            try {
              record("offline classic sides", walk::classics);
            } finally {
              walk.close();
            }
          }
        }
        if (suite.equals("editions")) record("match headers", new EditionReplay(this, folder)::run);
        if (suite.equals("arenas")) record("venue photos", new EditionReplay(this, folder)::arenas);
        if (suite.equals("venues")) record("reviewed venues", new VenueGallery(this, folder)::run);
        if (suite.equals("venue-sources")) {
          VenueGallery gallery = new VenueGallery(this, folder);
          record("venue credits", gallery::credits);
          record("live venue sources", gallery::sources);
        }
        if (suite.equals("crest-motion"))
          record("native crest animations", new CrestMotionGallery(this, folder)::run);
        if (suite.equals("crests")) record("crest slots", new CrestGallery(this, folder)::run);
        if (suite.equals("micro") || suite.equals("video-cues") || suite.equals("player-panels") || suite.equals("native-player") || suite.equals("crest-replay")) {
          try (EmulatorPreferences saved = new EmulatorPreferences(getTargetContext())) {
            viewer = saved;
            RemoteWalk walk = new RemoteWalk(this, folder);
            try {
              walk.launch();
              if (suite.equals("micro")) record("GPU micro motions", new MicroReplay(walk)::run);
              else if (suite.equals("video-cues")) record("Live HUD motion", new VideoCueReplay(walk)::run);
              else if (suite.equals("crest-replay"))
                record("GPU crest replay", new CrestReplay(walk)::run);
              else if (suite.equals("native-player"))
                record("native player keys", new WatchPlaybackReplay(walk)::run);
              else new PlayerOverlayReplay(walk).run();
            } finally {
              walk.close();
            }
          }
        }
        if (selected("tables") || selected("remote") || suite.equals("outage"))
          try (EmulatorPreferences saved = new EmulatorPreferences(getTargetContext())) {
            viewer = saved;
            if (suite.equals("outage"))
              record("network outage and recovery keys", new OfflineRoute(this, folder)::run);
            if (selected("remote")) new ViewerRoutes(this, folder).run();
            if (selected("tables")) {
              RemoteWalk walk = new RemoteWalk(this, folder);
              try {
                record("live queries", walk::tables);
              } finally {
                walk.close();
              }
            }
          }
        if (groups == 0) throw new AssertionError("Unknown suite " + suite);
        report
            .append("recorded frames ")
            .append(DesktopSurface.frames)
            .append(", labels ")
            .append(DesktopSurface.labelsDrawn)
            .append("\n");
      } finally {
        try (java.util.stream.Stream<Path> paths = Files.walk(TestData.root)) {
          for (Path p : paths.sorted(Comparator.reverseOrder()).toArray(Path[]::new))
            Files.delete(p);
        }
      }
    } catch (Throwable error) {
      failures++;
      report.append(android.util.Log.getStackTraceString(error));
    }
    result.putString("report", (failures == 0 ? "PASS " : "FAIL ") + suite + "\n" + report);
    finish(failures == 0 ? Activity.RESULT_OK : Activity.RESULT_CANCELED, result);
  }

  private boolean selected(String group) {
    return suite.equals(group) || suite.equals("all");
  }

  private void fixtures() {
    DesktopSurface canvas = new DesktopSurface();
    record("Match insights", () -> new MatchExtrasScenarios().run(canvas));
    record("Season and profile visuals", () -> new DataVisualScenarios().run(canvas));
    record("viewer", () -> new ViewerScenarios().run());
    record("navigation", () -> new NavigationScenarios().run());
    record("home", () -> new HomeScenarios().run(canvas));
    record("season", () -> new SeasonScenarios().run(canvas));
    record("experience", () -> new ExperienceScenarios().run());
    record("motion", () -> new MotionScenarios(canvas).run());
    record("crests", () -> new CrestIndexScenarios().run());
    record("trophies", () -> new PrizeScenarios().run(null));
    record("player stats", () -> new ProfileMetricScenarios().run());
    record("directory", () -> new DirectoryRouteScenarios().run());
    record("video", () -> new VideoScenarios().run(canvas));
    record("browse", () -> new BrowseScenarios(canvas).run());
    record("studio", () -> new StudioScenarios(canvas).run());
    record("center", () -> new CenterScenarios(new TestData()).run());
  }
}
