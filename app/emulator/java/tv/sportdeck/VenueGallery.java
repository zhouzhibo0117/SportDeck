package tv.sportdeck;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.AssetManager;
import android.graphics.*;
import android.os.SystemClock;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.*;

/** Frozen originals in a disposable APK. Uses the viewer's worker, cache and Android crop. */
final class VenueGallery {
  private final EmulatorSuite suite;
  private final CrestGallery files;
  private final AssetManager originals;
  private AndroidSurface surface;
  private Pictures images;

  VenueGallery(EmulatorSuite suite, String folder) {
    this.suite = suite;
    files = new CrestGallery(suite, folder);
    originals = suite.getContext().getAssets();
  }

  private <T> T main(Callable<T> call) throws Exception {
    FutureTask<T> task = new FutureTask<>(call);
    suite.runOnMainSync(task);
    return task.get();
  }

  /** Check the installed pack first, then fetch each remaining source without a disk cache. */
  int sources() throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(3);
    Map<String, Future<Boolean>> pending = new LinkedHashMap<>();
    AssetManager pack = suite.getTargetContext().getAssets();
    Set<String> assets = new HashSet<>(Arrays.asList(pack.list("venues")));
    int local = 0;
    try {
      for (VenuePhoto p : VenuePhoto.all()) {
        if (assets.remove(p.digest)) {
          try (InputStream stream = pack.open("venues/" + p.digest)) {
            if (!p.matches(Web.read(stream, 5 * 1024 * 1024))) throw new AssertionError(p.key);
            local++;
          }
          continue;
        }
        pending.put(p.key, pool.submit(() -> {
          byte[] bytes = Web.get(p.url, true).bytes;
          return p.matches(bytes);
        }));
      }
      if (!assets.isEmpty()) throw new AssertionError("Unknown venue assets");
      int received = 0;
      for (Map.Entry<String, Future<Boolean>> job : pending.entrySet()) {
        String issue;
        try {
          if (job.getValue().get()) {
            received++;
            continue;
          }
          issue = "changed bytes";
        } catch (ExecutionException ex) {
          issue = ex.getCause().toString();
        }
        suite.report.append(job.getKey()).append(" ").append(issue).append("\n");
      }
      suite.report.append("packaged ").append(local).append(", network ").append(received)
          .append("/").append(pending.size()).append("\n");
      if (received != pending.size())
        throw new AssertionError("Verified live sources " + received + "/" + pending.size());
      return received;
    } finally {
      pool.shutdownNow();
    }
  }

  int credits() throws Exception {
    EditionReplay replay = new EditionReplay(suite, "");
    replay.start();
    try {
      for (boolean en : new boolean[] {false, true}) {
        Deck d = new TestData().deck;
        long at = TestData.evening();
        d.english = en;
        d.appearance = en ? 1 : 2;
        d.browse.large = en;
        d.input(Deck.Key.MENU, at);
        d.about.open();
        for (int i = 0; i < About.Topic.CREDITS.ordinal(); i++) d.input(Deck.Key.DOWN, at);
        d.input(Deck.Key.LEFT, at);
        if (d.about.topic() != About.Topic.CREDITS || d.about.page() != 3)
          throw new AssertionError("Missing photo credits");
        Bitmap result = main(() -> replay.frame(d, at, true));
        files.save(result, "venue-credits-" + (en ? "en" : "zh"));
        result.recycle();
        d.input(Deck.Key.BACK, at);
        if (d.about.page() != 0 || d.about.topic() != About.Topic.CREDITS)
          throw new AssertionError("Credits Back");
      }
      return 2;
    } finally {
      replay.close();
    }
  }

  int run() throws Exception {
    Context context = new ContextWrapper(suite.getTargetContext()) {
      @Override public AssetManager getAssets() { return originals; }
    };
    main(() -> {
      images = new Pictures(context, () -> {});
      images.resume();
      surface = new AndroidSurface(images, DesktopSurface.fonts);
      return null;
    });
    int count = 0;
    Bitmap sheet = Bitmap.createBitmap(1920, 816, Bitmap.Config.ARGB_8888);
    Canvas canvas = new Canvas(sheet);
    VenuePhoto prior = null;
    try {
      for (VenuePhoto p : VenuePhoto.all()) {
        try (InputStream in = originals.open("venues/" + p.digest)) {
          byte[] bytes = Web.read(in, 5 * 1024 * 1024);
          if (!p.matches(bytes) || prior != null
              && PictureDecoder.decode(bytes, 1440, prior.url, false) != null)
            throw new AssertionError("Unexpected image identity " + p.key);
        }
        prior = p;
        int slot = count % 16;
        if (slot == 0) sheet.eraseColor(Color.TRANSPARENT);
        long until = SystemClock.uptimeMillis() + 6000;
        while (!main(() -> tile(canvas, p, slot))) {
          if (SystemClock.uptimeMillis() >= until) throw new AssertionError("Not ready " + p.key);
          SystemClock.sleep(32);
        }
        int x = slot % 4 * 480, y = slot / 4 * 204;
        for (int dx : new int[] {0, 479})
          for (int dy : new int[] {0, p.displayHeight / 4 - 1})
            if (Color.alpha(sheet.getPixel(x + dx, y + dy)) < 250)
              throw new AssertionError("Unfilled viewport " + p.key);
        count++;
        if (slot == 15 || count == VenuePhoto.all().size())
          files.save(sheet, "venues-" + ((count + 15) / 16));
      }
      if (count != 94) throw new AssertionError("Gallery count " + count);
      return count;
    } finally {
      main(() -> { images.destroy(); return null; });
      sheet.recycle();
    }
  }

  private boolean tile(Canvas canvas, VenuePhoto photo, int slot) {
    images.begin();
    canvas.save();
    try {
      canvas.translate(slot % 4 * 480, slot / 4 * 204);
      canvas.scale(.25f, .25f);
      surface.start(canvas, null, false);
      if (!photo.draw(surface)) return false;
      Bitmap bitmap = images.get(photo.url, VenuePhoto.WIDTH, false);
      if (bitmap == null || bitmap.getWidth() < Math.min(photo.span, VenuePhoto.WIDTH)
          || bitmap.getHeight() < Math.min(photo.rows, photo.displayHeight)
          || (long) bitmap.getWidth() * bitmap.getHeight() > 2400000L)
        throw new AssertionError("Unexpected venue decode " + photo.key);
      suite.report.append(photo.key).append(" decoded ").append(bitmap.getWidth())
          .append("x").append(bitmap.getHeight()).append("\n");
      return true;
    } finally {
      canvas.restore();
      images.end();
    }
  }
}
