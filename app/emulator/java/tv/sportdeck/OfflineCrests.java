package tv.sportdeck;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.util.TypedValue;
import java.io.*;
import java.net.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Dedicated TV emulator with app networking disabled by Android before instrumentation. */
final class OfflineCrests {
  private final EmulatorSuite suite;
  private final EditionReplay replay;
  private final CrestGallery screens;
  private final CrestResources art;
  private final Resources res;
  private final Map<String, Set<Boolean>> requests = new LinkedHashMap<>();
  private Pictures pictures;

  OfflineCrests(EmulatorSuite suite, String folder) {
    this.suite = suite;
    replay = new EditionReplay(suite, folder);
    screens = new CrestGallery(suite, folder);
    art = new CrestResources(suite.getTargetContext());
    res = suite.getTargetContext().getResources();
  }

  private <T> T main(Callable<T> action) throws Exception {
    FutureTask<T> future = new FutureTask<>(action);
    suite.runOnMainSync(future);
    return future.get();
  }

  private void offline() throws IOException {
    try (Socket s = new Socket()) {
      s.connect(new InetSocketAddress("a.espncdn.com", 443), 2500);
    } catch (IOException expected) {
      suite
          .report
          .append("Viewer connection blocked: ")
          .append(expected.getClass().getSimpleName())
          .append('\n');
      return;
    }
    throw new AssertionError("Disconnect SportDeck on the test AVD before running offline-crests");
  }

  private void cold() throws Exception {
    CompletableFuture<Boolean> cleared = new CompletableFuture<>();
    suite.runOnMainSync(() -> pictures.clear(true, cleared::complete));
    if (!cleared.get(10, TimeUnit.SECONDS)) throw new AssertionError("Clear images and logos");
  }

  private int named(String name) {
    int id = res.getIdentifier(name, "drawable", suite.getTargetContext().getPackageName());
    if (id == 0) throw new AssertionError("Absent resource " + name);
    return id;
  }

  private int target(int id) {
    TypedValue out = new TypedValue();
    res.getValue(id, out, true);
    return out.resourceId;
  }

  private void expect(String url, boolean dark, String name) {
    int id = art.index.id(url, dark);
    if (id == 0 || name != null && target(id) != target(named(name)))
      throw new AssertionError("Wrong badge " + url + " " + name + " dark=" + dark);
    requests.computeIfAbsent(url, k -> new HashSet<>()).add(dark);
  }

  private void inventory() throws Exception {
    int nba = 0, football = 0, absent = 0, variants = 0;
    try (BufferedReader in =
        new BufferedReader(
            new InputStreamReader(suite.getContext().getAssets().open("media.tsv"), "UTF-8"))) {
      String line;
      while ((line = in.readLine()) != null) {
        String[] row = line.split("\t", -1);
        if (row[3].isEmpty() && row[4].isEmpty()) {
          absent++;
          continue;
        }
        if (row[0].equals("nba")) nba++;
        else football++;
        if (row[4].isEmpty()) throw new AssertionError("No binding " + row[3]);
        expect(row[3], false, row[4].startsWith("snapshot_") ? row[4] : "crest_" + row[4]);
        String night = ClubMarks.forDark(row[1], row[3]);
        expect(night, true, null);
        if (!night.equals(row[3])) variants++;
      }
    }
    if (nba < 1687 || football == 0) throw new AssertionError("Incomplete replay");
    suite
        .report
        .append("Season rows: NBA ")
        .append(nba)
        .append(", football ")
        .append(football)
        .append(", no reference ")
        .append(absent)
        .append(", provider dark selections ")
        .append(variants)
        .append('\n');
    Set<String> night = new HashSet<>();
    for (String line : Files.readAllLines(TestData.root.resolve("tools/beta_night.tsv")))
      night.add(line.split("\t")[0]);
    for (String line : Files.readAllLines(TestData.root.resolve("tools/beta_crests.tsv"))) {
      String[] row = line.split("\t");
      if (row[0].startsWith("nba_")) continue; // All year aliases are checked in CrestGallery.
      // The build may compile a reviewed vector while the feed still carries a PNG reference.
      String ref = row[3];
      if (row[0].startsWith("club_") && !row[0].equals(SeasonMarks.resource(ref))) {
        String[] parts = row[0].split("_");
        ref =
            parts.length == 2
                ? ClubMarks.current(parts[1])
                : ClubMarks.season(parts[1], Integer.parseInt(parts[2]));
      }
      expect(ref, false, "crest_" + row[0]);
      expect(ref, true, "crest_" + row[0] + (night.contains(row[0]) ? "_night" : ""));
    }
    for (String line : Files.readAllLines(TestData.root.resolve("tools/crest_sources.tsv"))) {
      String[] row = line.split("\t");
      String key = "snapshot_" + row[0];
      named(key);
      // A reviewed base design may also own a standard provider URL.
      boolean base =
          SeasonMarks.resource(row[2]) != null
              && res.getIdentifier(
                      "crest_" + SeasonMarks.resource(row[2]),
                      "drawable",
                      suite.getTargetContext().getPackageName())
                  != 0;
      expect(row[2], false, base ? null : key);
      expect(row[2], true, base ? null : key + (row[3].equals("-") ? "" : "_night"));
    }
  }

  private final int[] pixels = new int[512 * 512];

  private void checkBatch(List<String> urls, int size, boolean dark) throws Exception {
    long end = SystemClock.uptimeMillis() + 10000;
    Set<String> checked = new HashSet<>();
    while (true) {
      String waiting =
          main(
              () -> {
                pictures.cacheOnly = false;
                pictures.begin();
                String missing = null;
                for (String url : urls) {
                  Bitmap b = pictures.get(url, size, dark);
                  if (checked.contains(url)) continue;
                  if (b == null) {
                    missing = url;
                    continue;
                  }
                  int w = b.getWidth(), h = b.getHeight(), painted = 0;
                  if (Math.max(w, h) < (size < 96 ? 128 : 256))
                    throw new AssertionError("Undersized " + url);
                  b.getPixels(pixels, 0, w, 0, 0, w, h);
                  for (int i = 0; i < w * h; i++) if ((pixels[i] >>> 24) > 60) painted++;
                  if (painted < w * h / 100) throw new AssertionError("Blank " + url);
                  checked.add(url);
                }
                pictures.end();
                return missing;
              });
      if (waiting == null) return;
      if (SystemClock.uptimeMillis() > end) throw new AssertionError("Load timeout " + waiting);
      SystemClock.sleep(12);
    }
  }

  private void subject(boolean nba, boolean english, boolean dark) throws Exception {
    cold();
    TestData t = new TestData();
    Deck d = t.deck;
    d.english = english;
    d.effects = 1;
    d.appearance = dark ? 2 : 1;
    d.reduceMotion = english == dark;
    List<String> visible = new ArrayList<>();
    if (nba) {
      byte[] data = TestData.bytes("kawhi-badges");
      Archive.Bio bio = Archive.bio(Archive.json(data), League.NBA, t.names);
      d.openDirectory(
          League.NBA,
          bio.clubs.get(0).team,
          new Match.Player("6450", "Kawhi Leonard", "Leonard", "", "F", "", new String[0]));
      Directory.Entry e = d.directory.current;
      e.bio = bio;
      d.profileCache.put(e.key, Profile.parse(data, "6450", t.names));
      for (int i = 0; i < 4; i++) {
        Match.Team team = bio.clubs.get(i).team;
        if (i == 1 || i == 2) {
          String key = i == 1 ? "nba_lac_2026" : "nba_lac_2021";
          if (!key.equals(SeasonMarks.resource(team.logo)))
            throw new AssertionError("Clippers period " + i);
        }
        visible.add(dark ? ClubMarks.forDark(team.id, team.logo) : team.logo);
      }
    } else {
      Match.Team city =
          FootballCrests.competition(
              League.CHAMPIONS,
              Subject.team("382", "Manchester City", "曼城", "MCI", ClubMarks.current("382")),
              2016);
      if (!"club_382_1998".equals(SeasonMarks.resource(city.logo)))
        throw new AssertionError("City period");
      d.openDirectory(League.CHAMPIONS, city, null);
      d.directory.current.forEdition(2016);
      visible.add(city.logo);
    }
    // The first frame is deliberately cache-only. Only a real view draw may request the badges.
    Bitmap before = main(() -> replay.frame(d, t.now, true));
    long limit = SystemClock.uptimeMillis() + 6000;
    while (!main(() -> visible.stream().allMatch(pictures::hasBadge))) {
      if (SystemClock.uptimeMillis() > limit) throw new AssertionError("Cold view " + visible);
      main(
          () -> {
            replay.frame(d, t.now, false).recycle();
            return null;
          });
      SystemClock.sleep(60);
    }
    Bitmap after = main(() -> replay.frame(d, t.now, true));
    for (int row = 0; row < visible.size(); row++) {
      int cx = nba ? 923 : 187, cy = nba ? 522 + 72 * row : 151, delta = 0;
      for (int y = cy - 26; y <= cy + 26; y++)
        for (int x = cx - 26; x <= cx + 26; x++)
          if (before.getPixel(x, y) != after.getPixel(x, y)) delta++;
      if (delta < 200) throw new AssertionError("Placeholder still on screen: " + visible.get(row));
    }
    screens.save(
        after, (nba ? "kawhi" : "city") + (english ? "-en" : "-zh") + (dark ? "-dark" : "-light"));
    before.recycle();
    after.recycle();
    d.input(Deck.Key.BACK, t.now + 1100);
    if (d.directory.current != null) throw new AssertionError("Back from " + visible);
  }

  int run() throws Exception {
    offline();
    pictures = replay.start();
    ProxySelector saved = ProxySelector.getDefault();
    AtomicInteger attempted = new AtomicInteger();
    try {
      ProxySelector.setDefault(
          new ProxySelector() {
            public List<Proxy> select(URI uri) {
              attempted.incrementAndGet();
              throw new UncheckedIOException(new ConnectException("Unexpected " + uri.getHost()));
            }

            public void connectFailed(URI uri, SocketAddress address, IOException failure) {}
          });
      for (boolean nba : new boolean[] {true, false})
        for (boolean dark : new boolean[] {true, false})
          for (boolean en : new boolean[] {true, false}) subject(nba, en, dark);
      suite.report.append("Eight cold profile views with Back and badge pixel checks passed\n");
      cold();
      inventory();
      int loads = 0;
      for (boolean dark : new boolean[] {false, true}) {
        List<String> refs = new ArrayList<>();
        for (String url : requests.keySet()) if (requests.get(url).contains(dark)) refs.add(url);
        for (int size : new int[] {40, 160})
          for (int i = 0; i < refs.size(); i += 12) {
            List<String> batch = refs.subList(i, Math.min(refs.size(), i + 12));
            checkBatch(batch, size, dark);
            loads += batch.size();
          }
      }
      if (attempted.get() != 0) throw new AssertionError("Network attempts " + attempted.get());
      suite
          .report
          .append("Network attempts 0, distinct URLs ")
          .append(requests.size())
          .append('\n');
      return loads;
    } finally {
      ProxySelector.setDefault(saved);
      replay.close();
      offline();
    }
  }
}
