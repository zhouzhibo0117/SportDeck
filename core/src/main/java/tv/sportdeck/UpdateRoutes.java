package tv.sportdeck;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Only fixed project paths are contacted. A signed snapshot can offer an upgrade, but cannot attest
 * that no newer build exists.
 */
final class UpdateRoutes {
  static final String PROJECT = "zhouzhibo0117/SportDeck";
  static final String RAW = "https://raw.githubusercontent.com/" + PROJECT + "/app-updates/";
  static final String CDN = "https://cdn.jsdelivr.net/gh/" + PROJECT + "@app-updates/";
  static final String BINARY = "application/octet-stream";

  final String url, accept;
  final boolean delta;

  UpdateRoutes(String url, String accept, boolean delta) {
    this.url = url;
    this.accept = accept;
    this.delta = delta;
  }

  static List<UpdateRoutes> packages(AppRelease item, String base) {
    List<UpdateRoutes> result = new ArrayList<>();
    String tag = "/releases/download/v" + item.name + "/";
    String file = "SportDeck-" + item.name + ".apk";
    if (base != null) {
      String patch = "SportDeck-" + item.name + "-from-" + base + ".sdu";
      result.add(
          new UpdateRoutes(
              RuleFeed.PROJECT + "/contents/patches/" + patch + "?ref=app-updates",
              UpdateFeed.RAW,
              true));
      result.add(new UpdateRoutes(RAW + "patches/" + patch, BINARY, true));
      result.add(new UpdateRoutes("https://github.com/" + PROJECT + tag + patch, BINARY, true));
      return result;
    }
    result.add(new UpdateRoutes("https://github.com/" + PROJECT + tag + file, BINARY, false));
    result.add(new UpdateRoutes(RAW + "packages/" + file, BINARY, false));
    result.add(new UpdateRoutes(UpdateFeed.mirror(item), UpdateFeed.RAW, false));
    result.add(new UpdateRoutes(item.url(), BINARY, false));
    return result;
  }

  static final class Result {
    final AppRelease release;
    final boolean confirmed;

    Result(AppRelease r, boolean confirmed) {
      release = r;
      this.confirmed = confirmed;
    }
  }

  static Result check(UpdateFeed task, UpdateChannel.Reader reader, UpdateChannel.Verifier verify)
      throws IOException {
    List<String> paths =
        new ArrayList<>(
            Arrays.asList(
                UpdateChannel.LATEST,
                UpdateFeed.MANIFEST,
                CDN + "stable-v1.txt",
                RAW + "stable-v1.txt"));
    ExecutorService pool = Executors.newFixedThreadPool(paths.size());
    CompletionService<Object> done = new ExecutorCompletionService<>(pool);
    try {
      for (String path : paths)
        done.submit(
            () -> {
              if (path.equals(UpdateChannel.LATEST))
                return UpdateChannel.parse(reader.read(path, UpdateChannel.JSON));
              AppRelease item =
                  verify.verify(
                      reader.read(
                          path, path.equals(UpdateFeed.MANIFEST) ? UpdateFeed.RAW : "text/plain"));
              if (item == null || !"tv.sportdeck.live".equals(item.packageName))
                throw new UpdateFeed.Invalid();
              return item;
            });
      long limit = System.nanoTime() + 40000000000L, until = limit;
      UpdateChannel channel = null;
      List<AppRelease> items = new ArrayList<>();
      AppRelease best = null;
      boolean invalid = false, pinned = false;
      int remaining = paths.size();
      while (remaining > 0 && System.nanoTime() < until) {
        task.check();
        Future<Object> finished = done.poll(150, TimeUnit.MILLISECONDS);
        if (finished == null) continue;
        remaining--;
        try {
          Object value = finished.get();
          if (value instanceof UpdateChannel) {
            channel = (UpdateChannel) value;
            until = limit;
          } else {
            AppRelease item = (AppRelease) value;
            for (AppRelease other : items)
              if (other.code == item.code && !other.sha256.equals(item.sha256))
                throw new UpdateFeed.Invalid();
            items.add(item);
            if (best == null || best.code < item.code) best = item;
            if (channel == null) until = Math.min(until, System.nanoTime() + 1800000000L);
          }
          if (channel != null) {
            for (AppRelease record : items)
              if (channel.matches(record)) return new Result(record, true);
          }
        } catch (ExecutionException error) {
          if (error.getCause() instanceof UpdateFeed.Invalid) invalid = true;
        }
        if (!pinned && channel != null && (remaining == 0 || !items.isEmpty())) {
          pinned = true;
          UpdateChannel current = channel;
          done.submit(() -> current.resolve(reader, verify));
          remaining++;
        }
      }
      task.check();
      if (channel != null && best != null) throw new UpdateChannel.Pending();
      if (best != null) return new Result(best, false);
      if (invalid) throw new UpdateFeed.Invalid();
      throw new IOException("No verified update route");
    } catch (InterruptedException stop) {
      Thread.currentThread().interrupt();
      throw new InterruptedIOException();
    } finally {
      pool.shutdownNow();
      task.disconnect();
    }
  }
}
