package tv.sportdeck;

import android.graphics.*;
import android.os.*;
import android.util.LruCache;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Visible-scene image loader. Encoded files and decoded pixels have separate budgets. */
final class Pictures {
  private final Handler main = new Handler(Looper.getMainLooper());
  private final Disk files;
  private final LogoCache logos;
  private final CrestResources bundled;
  private final LruCache<String, Bitmap> memory, badges;
  // A tiny prefiltered stadium texture gives controls local colour without blurring entire frames.
  private final Map<Bitmap, Bitmap> frosted = new WeakHashMap<>();

  final Map<Bitmap, Artwork> art = new WeakHashMap<>();
  private final Map<Bitmap, Bitmap> mini = new IdentityHashMap<>();
  private final Map<Bitmap, ImageBrush> portraits = new IdentityHashMap<>();

  Paint portrait(Bitmap bitmap, RectF dst) {
    ImageBrush brush = portraits.get(bitmap);
    if (brush == null) {
      brush = new ImageBrush();
      portraits.put(bitmap, brush);
    }
    return brush.at(bitmap, dst);
  }

  Bitmap backdrop(Bitmap source) {
    return frosted.get(source);
  }

  private static Bitmap diffuse(Bitmap image) {
    Bitmap tiny =
        Bitmap.createScaledBitmap(
            image, 80, Math.max(1, Math.min(90, 80 * image.getHeight() / image.getWidth())), true);
    int width = tiny.getWidth(), height = tiny.getHeight();
    int[] pixels = new int[width * height], result = new int[pixels.length];
    tiny.getPixels(pixels, 0, width, 0, 0, width, height);
    for (int y = 0; y < height; y++)
      for (int x = 0; x < width; x++) {
        int r = 0, g = 0, b = 0, n = 0;
        for (int j = Math.max(0, y - 2); j <= Math.min(height - 1, y + 2); j++)
          for (int i = Math.max(0, x - 2); i <= Math.min(width - 1, x + 2); i++) {
            int c = pixels[j * width + i];
            r += Color.red(c);
            g += Color.green(c);
            b += Color.blue(c);
            n++;
          }
        result[y * width + x] = Color.rgb(r / n, g / n, b / n);
      }
    Bitmap backdrop = Bitmap.createBitmap(result, width, height, Bitmap.Config.ARGB_8888);
    backdrop.prepareToDraw();
    return backdrop;
  }

  boolean cacheOnly;
  private final Runnable invalidate;
  private final Set<String> visible = new HashSet<>();
  private final Map<String, Load> requests = new HashMap<>();
  private final Map<String, Long> retry = new HashMap<>();
  private final Set<String> transientFrames = new HashSet<>();
  private final Map<String, Long> expiry = new HashMap<>();
  private final ExecutorService diskWorker = Executors.newSingleThreadExecutor();
  private final ExecutorService badgeReader = Executors.newSingleThreadExecutor();
  private ExecutorService pool, crestPool, seasonPool;
  private volatile int generation;

  Pictures(android.content.Context context, Runnable invalidate) {
    bundled = new CrestResources(context);
    files =
        new Disk(new File(context.getCacheDir(), "art-v1"), StoragePanel.PHOTO_MIB * 1024L * 1024);
    logos = new LogoCache(new File(context.getFilesDir(), "logos-v1"));
    diskWorker.execute(files::trim);
    this.invalidate = invalidate;
    long heap = Runtime.getRuntime().maxMemory();
    memory = cache(LogoCache.decodedBudget(heap, false));
    badges = cache(LogoCache.decodedBudget(heap, true));
  }

  private LruCache<String, Bitmap> cache(int budget) {
    return new LruCache<String, Bitmap>(budget) {
      @Override
      protected int sizeOf(String key, Bitmap bmp) {
        Bitmap small = mini.get(bmp);
        return bmp.getAllocationByteCount() + (small == null ? 0 : small.getAllocationByteCount());
      }

      @Override
      protected void entryRemoved(boolean evicted, String key, Bitmap old, Bitmap replacement) {
        portraits.remove(old);
        mini.remove(old);
        if (replacement == null) expiry.remove(key);
      }
    };
  }

  void resume() {
    if (pool == null) pool = Executors.newFixedThreadPool(3);
    // Reserve capacity for visible team crests.
    if (crestPool == null) crestPool = Executors.newFixedThreadPool(4);
  }

  void stop() {
    generation++;
    if (pool != null) pool.shutdownNow();
    if (crestPool != null) crestPool.shutdownNow();
    if (seasonPool != null) seasonPool.shutdownNow();
    pool = crestPool = seasonPool = null;
    for (Load job : requests.values()) job.cancel();
    requests.clear();
    visible.clear();
    for (String key : transientFrames) forget(key);
    transientFrames.clear();
  }

  private void forget(String key) {
    memory.remove(key);
    badges.remove(key);
  }

  void trim(boolean hiddenOnly) {
    memory.evictAll();
    frosted.clear();
    if (hiddenOnly) badges.trimToSize(badges.maxSize() / 2);
    else {
      badges.evictAll();
      expiry.clear();
      art.clear();
    }
  }

  void destroy() {
    stop();
    trim(false);
    diskWorker.shutdown();
    badgeReader.shutdown();
  }

  interface Cleanup {
    void finish(boolean success);
  }

  void clear(boolean includeLogos, Cleanup done) {
    stop();
    trim(false);
    retry.clear();
    int token = generation;
    diskWorker.execute(
        () -> {
          boolean photos = files.clear(), icons;
          synchronized (logos) {
            icons = !includeLogos || logos.clear();
          }
          main.post(
              () -> {
                if (token == generation) {
                  resume();
                  done.finish(photos && icons);
                  invalidate.run();
                }
              });
        });
  }

  void begin() {
    visible.clear();
  }

  void end() {
    Iterator<Map.Entry<String, Load>> it = requests.entrySet().iterator();
    while (it.hasNext()) {
      Map.Entry<String, Load> request = it.next();
      if (!visible.contains(request.getKey())) {
        request.getValue().cancel();
        it.remove();
      }
    }
    Iterator<String> sessionImages = transientFrames.iterator();
    while (sessionImages.hasNext()) {
      String key = sessionImages.next();
      if (!visible.contains(key)) {
        forget(key);
        sessionImages.remove();
      }
    }
    if (retry.size() > 512) retry.clear();
  }

  boolean failed(String url) {
    Long until = retry.get(url);
    return until != null && SystemClock.elapsedRealtime() < until;
  }

  boolean hasBadge(String url) {
    return !url.isEmpty()
        && (badges.get(url) != null
            || badges.get(url + "#small") != null
            || badges.get(url + "#ink") != null
            || badges.get(url + "#night") != null
            || badges.get(url + "#night#small") != null
            || cachedDesign(SeasonMarks.preferred(url))
            || cachedDesign(SeasonMarks.night(url))
            || memory.get(url + "#128") != null
            || memory.get(url + "#256") != null);
  }

  private boolean cachedDesign(String url) {
    return url != null && (badges.get(url) != null || badges.get(url + "#ink") != null);
  }

  Bitmap get(String url, float width, boolean darkCrest) {
    if (url == null || url.isEmpty()) return null;
    int resource = bundled.index.id(url, darkCrest);
    if (resource != 0) return lookup(url, width, resource, false);
    String night = darkCrest ? SeasonMarks.night(url) : null;
    String hd = night != null && !failed(night) ? night : SeasonMarks.preferred(url);
    if (hd != null) {
      Bitmap best = lookup(hd, width, 0, darkCrest);
      if (best != null) return sized(best, width);
    }
    return sized(lookup(url, width, 0, darkCrest), width);
  }

  private Bitmap sized(Bitmap original, float width) {
    Bitmap small = width <= 64 ? mini.get(original) : null;
    return small == null ? original : small;
  }

  private Bitmap lookup(String url, float width, int resource, boolean darkCrest) {
    boolean emblem = LogoCache.accepts(url);
    LruCache<String, Bitmap> store = emblem ? badges : memory;
    int target =
        emblem
            ? LogoCache.DECODE_SIZE
            : Web.portrait(url)
                ? 256
                : width > 1000 ? 1440 : width > 200 ? 384 : width > 100 ? 256 : 128;
    if (resource != 0) target = width <= 96 ? 128 : 512;
    String key =
        resource != 0
            ? bundled.index.key(url, resource, target)
            : emblem ? url : url + "#" + target;
    if (darkCrest && resource == 0 && CrestInk.adjust(url)) key += "#ink";
    visible.add(key);
    Bitmap cached = store.get(key);
    long now = SystemClock.elapsedRealtime();
    if (cached != null) {
      Long until = expiry.get(key);
      if (until == null || until > now) return cached;
      store.remove(key);
    }
    Long failed = retry.get(url);
    if (cacheOnly || pool == null || requests.containsKey(key) || failed != null && now < failed)
      return null;
    if (resource == 0 && !Web.allowed(url, true)) {
      retry.put(url, Long.MAX_VALUE);
      return null;
    }
    Load job = new Load(key, url, target, emblem, resource);
    requests.put(key, job);
    job.task = (emblem ? badgeReader : diskWorker).submit(job::readCache);
    return null;
  }

  /**
   * Fast local hits must not queue behind three slow CDN connections. Each job is owned by one
   * visible key, so a late callback cannot replace an image after navigating away.
   */
  private final class Load {
    final String key, url, compact;
    final boolean emblem;
    LogoCache.Saved saved;
    final int target, resource, token = generation;
    long retryAfter = 60000;
    boolean retried;
    final Runnable startNetwork = this::downloadIfVisible;
    Future<?> task;

    Load(String key, String url, int target, boolean emblem, int resource) {
      this.resource = resource;
      this.key = key;
      this.url = url;
      this.emblem = emblem;
      compact = Web.compactPortrait(url);
      this.target = target;
    }

    void cancel() {
      main.removeCallbacks(startNetwork);
      if (task != null) task.cancel(true);
    }

    boolean current() {
      return token == generation
          && pool != null
          && requests.get(key) == this
          && visible.contains(key);
    }

    private Bitmap decode(byte[] bytes) {
      Bitmap result = PictureDecoder.decode(bytes, target, url);
      return result != null && key.endsWith("#ink")
          ? BadgeBitmap.contrast(result, url, bytes)
          : result;
    }

    void readCache() {
      if (token != generation) return;
      if (resource != 0) {
        try {
          complete(bundled.render(resource, target), Long.MAX_VALUE / 2);
        } catch (RuntimeException unsupported) {
          main.post(
              () -> {
                if (!current()) return;
                requests.remove(key);
                bundled.index.unavailable(url, resource);
                invalidate.run();
              });
        }
        return;
      }
      if (emblem) {
        long now = System.currentTimeMillis();
        saved = logos.get(url, now);
        if (saved != null && saved.fresh(now)) {
          try {
            Bitmap image = decode(saved.response.bytes);
            if (image != null) {
              complete(image, saved.expires - now);
              return;
            }
          } catch (RuntimeException ignored) {
            // Discard validators for corrupt images.
          }
          logos.remove(url);
          saved = null;
        }
        if (saved != null) {
          if (token == generation && !Thread.currentThread().isInterrupted())
            main.post(startNetwork);
          return;
        }
      }
      Disk.Entry entry = files.get(compact, System.currentTimeMillis());
      if (entry == null && !compact.equals(url)) entry = files.get(url, System.currentTimeMillis());
      if (entry != null) {
        try {
          Bitmap bmp = decode(entry.data);
          if (bmp != null) {
            if (emblem)
              synchronized (logos) {
                if (token == generation && !Thread.currentThread().isInterrupted())
                  logos.migrate(url, entry);
              }
            complete(bmp, entry.expires - System.currentTimeMillis());
            return;
          }
        } catch (RuntimeException ignored) {
          // A corrupt cache entry gets a fresh download if the image stays visible.
        }
      }
      if (token == generation && !Thread.currentThread().isInterrupted())
        main.postDelayed(startNetwork, emblem ? 48 : 90);
    }

    void downloadIfVisible() {
      if (!current()) return;
      boolean hd = SeasonMarks.allowed(url) || ClubMarks.mapped(url);
      if (hd && seasonPool == null) seasonPool = Executors.newFixedThreadPool(3);
      task =
          (hd ? seasonPool : emblem ? crestPool : pool)
              .submit(
                  () -> {
                    Bitmap bmp = null;
                    long ttl = 0;
                    String source = compact;
                    while (true) {
                      try {
                        Web.Response response =
                            emblem ? Web.logo(source, saved) : Web.get(source, true);
                        bmp = decode(response.bytes);
                        ttl = response.cacheSeconds * 1000;
                        synchronized (emblem ? logos : files) {
                          if (token == generation && !Thread.currentThread().isInterrupted()) {
                            long now = System.currentTimeMillis();
                            if (emblem) {
                              if (bmp == null) logos.remove(url);
                              else logos.put(url, response, now);
                            } else if (bmp != null)
                              files.put(source, response.bytes, now, response.cacheSeconds);
                          }
                        }
                      } catch (Web.MissingImage missing) {
                        // A missing resize must never evict a newer record published by a
                        // different size or by a subsequent visit. Stale entries require
                        // validation.
                        if (source.equals(url)) retryAfter = 6 * 60 * 60000L;
                      } catch (IOException | RuntimeException ignored) {
                        if (hd
                            && !retried
                            && ignored instanceof IOException
                            && token == generation
                            && !Thread.currentThread().isInterrupted()) {
                          retried = true;
                          main.postDelayed(startNetwork, 600);
                          return;
                        }
                        // A size-specific CDN transformation can be missing even if the original
                        // exists.
                      }
                      if (bmp != null
                          || source.equals(url)
                          || token != generation
                          || Thread.currentThread().isInterrupted()) break;
                      source = url;
                    }
                    complete(bmp, ttl);
                  });
    }

    void complete(Bitmap result, long lifetime) {
      if (token != generation || Thread.currentThread().isInterrupted()) return;
      Artwork sample = null;
      if (result != null && target > 1000) {
        sample = Artwork.backdrop(result.getWidth(), result.getHeight(), result::getPixel);
      } else if (result != null
          && emblem
          && !Web.trophy(url)
          && !url.contains("/leaguelogos/")
          && !url.contains("/teamlogos/leagues/")) {
        sample = BadgeBitmap.measure(result);
      }
      Bitmap small =
          resource == 0
                  && sample != null
                  && (SeasonMarks.allowed(url)
                      || HistoricalTeams.allowed(url)
                      || ClubMarks.mapped(url))
              ? BadgeBitmap.reduce(result, 80)
              : null;
      Artwork tiny = small == null ? null : BadgeBitmap.measure(small);
      Artwork measured = sample;
      Bitmap blur = result != null && target > 1000 ? diffuse(result) : null;
      main.post(
          () -> {
            if (!current()) return;
            requests.remove(key);
            LruCache<String, Bitmap> store = emblem ? badges : memory;
            if (result == null || result.getAllocationByteCount() > store.maxSize()) {
              retry.put(url, SystemClock.elapsedRealtime() + retryAfter);
              invalidate.run();
              return;
            }
            retry.remove(url);
            if (measured != null) art.put(result, measured);
            if (blur != null) frosted.put(result, blur);
            if (small != null && small != result) {
              mini.put(result, small);
              art.put(small, tiny);
            }
            store.put(key, result);
            if (lifetime <= 0) transientFrames.add(key);
            else expiry.put(key, SystemClock.elapsedRealtime() + lifetime);
            invalidate.run();
          });
    }
  }

  void retryPortrait(Deck deck) {
    Directory.Entry e = deck.directory.current;
    if (e == null || e.athlete == null) return;
    for (String url : Painter.portraits(deck, e.league, e.athlete)) retry.remove(url);
    invalidate.run();
  }

  void measure(Deck d, Runnable done) {
    int token = generation;
    diskWorker.execute(
        () -> {
          long art = files.used(), icons = logos.used();
          main.post(
              () -> {
                if (generation == token) {
                  d.cache.photos = art;
                  d.cache.logos = icons;
                  done.run();
                }
              });
        });
  }
}
