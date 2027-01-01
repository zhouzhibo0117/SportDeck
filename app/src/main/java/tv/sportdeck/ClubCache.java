package tv.sportdeck;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.os.*;
import android.util.LruCache;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ExecutorService;

/** Only active, already-decoded badges request tracks. Never decode a film on the UI thread. */
final class ClubCache {
  private final Handler main = new Handler(Looper.getMainLooper());
  private final AssetManager assets;
  private final ExecutorService worker;
  private final Runnable invalidate;
  private final Map<Bitmap, String> pending = new IdentityHashMap<>();
  private final Set<String> missing = new HashSet<>();
  private final LruCache<Bitmap, ClubFilm> cache =
      new LruCache<Bitmap, ClubFilm>(14 * 1024 * 1024) {
        @Override protected int sizeOf(Bitmap src, ClubFilm film) {
          return src.getAllocationByteCount() + film.bytes();
        }
      };
  private int generation;

  ClubCache(AssetManager assets, ExecutorService worker, Runnable invalidate) {
    this.assets = assets;
    this.worker = worker;
    this.invalidate = invalidate;
  }

  void clear() {
    generation++;
    cache.evictAll();
    pending.clear();
    main.removeCallbacks(refresh);
  }

  private final Runnable refresh = this::redraw;

  private void redraw() { invalidate.run(); }

  void nextFrame() {
    main.removeCallbacks(refresh);
    main.postDelayed(refresh, 16);
  }

  ClubFilm get(Bitmap src, String id, boolean bundled) {
    ClubFilm film = cache.get(src);
    if (film != null) return film.team.equals(id) ? film : null;
    if (missing.contains(id) || pending.containsKey(src) || worker.isShutdown()) return null;
    pending.put(src, id);
    final int ticket = generation;
    worker.execute(() -> {
      ClubFilm decoded;
      try {
        decoded = ClubFilm.read(assets, id, src);
      } catch (IOException | IllegalArgumentException error) {
        decoded = null;
      }
      final ClubFilm next = decoded;
      main.post(() -> {
        if (generation != ticket) return;
        pending.remove(src);
        if (next == null) {
          if (missing.size() < 1024) missing.add(id);
          return;
        }
        next.vector = bundled;
        cache.put(src, next);
        invalidate.run();
      });
    });
    return null;
  }
}
