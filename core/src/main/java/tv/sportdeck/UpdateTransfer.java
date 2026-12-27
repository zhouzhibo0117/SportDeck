package tv.sportdeck;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Race the first real bytes and keep the winning connection. Never concatenate an unchecked range.
 * A partial belongs to exactly one signed digest, including across app restarts.
 */
final class UpdateTransfer {
  interface Opener {
    Response open(UpdateRoutes route, int offset) throws IOException;
  }

  interface Listener {
    void report(int percent, long speed, int seconds, boolean delta, int total);
  }

  static final class Response implements Closeable {
    final int status, length;
    final String range;
    final InputStream in;
    final Runnable release;

    Response(int status, int length, String range, InputStream in, Runnable release) {
      this.status = status;
      this.length = length;
      this.range = range;
      this.in = in;
      this.release = release;
    }

    public void close() {
      try {
        in.close();
      } catch (IOException ignored) {
      } finally {
        release.run();
      }
    }

    int start(int from, int total) throws UpdateFeed.Invalid {
      int start = status == 206 ? from : 0;
      if ((status != 200 && status != 206)
          || start < 0
          || start >= total
          || (length >= 0 && length != total - start)
          || (status == 206
              ? !("bytes " + start + "-" + (total - 1) + "/" + total).equals(range)
              : range != null)) throw new UpdateFeed.Invalid();
      return start;
    }
  }

  static final class Meter {
    private final Listener listener;
    private final int start, total;
    private final boolean delta;
    private final long began = System.nanoTime();
    private long shown;

    Meter(Listener listener, int start, int total, boolean delta) {
      this.listener = listener;
      this.start = start;
      this.total = total;
      this.delta = delta;
      listener.report((int) (100L * start / total), 0, -1, delta, total);
    }

    void tick(int bytes) {
      long now = System.nanoTime();
      if (bytes < total && now - shown < 450000000L) return;
      shown = now;
      long speed = now - began < 250000000L ? 0 : 1000000000L * (bytes - start) / (now - began);
      int seconds = speed <= 0 ? -1 : (int) ((total - bytes + speed - 1) / speed);
      listener.report((int) (100L * bytes / total), speed, seconds, delta, total);
    }
  }

  private final UpdateFeed job;
  private final Opener opener;

  UpdateTransfer(UpdateFeed job, Opener opener) {
    this.job = job;
    this.opener = opener;
  }

  private static final class Pick {
    final UpdateRoutes route;
    final Response response;
    final int start;
    final InputStream input;
    final long score;

    Pick(UpdateRoutes route, Response response, int start, byte[] first, int count, long score) {
      this.route = route;
      this.response = response;
      this.start = start;
      this.score = score;
      input = new SequenceInputStream(new ByteArrayInputStream(first, 0, count), response.in);
    }
  }

  private Pick race(List<UpdateRoutes> routes, int from, int total, int compact)
      throws IOException {
    ExecutorService pool = Executors.newFixedThreadPool(routes.size());
    CompletionService<Pick> queue = new ExecutorCompletionService<>(pool);
    Set<Response> pending = new HashSet<>();
    boolean[] closed = {false};
    Pick winner = null;
    boolean keepWinner = false;
    try {
      for (UpdateRoutes route : routes)
        queue.submit(
            () -> {
              job.check();
              long began = System.nanoTime();
              Response r = opener.open(route, route.delta ? compact > 0 ? compact : -1 : from);
              boolean kept = false;
              try {
                int available = total;
                if (route.delta) {
                  if (r.length <= 0 || r.length > UpdateDelta.LIMIT) throw new UpdateFeed.Invalid();
                  available = (r.status == 206 ? compact : 0) + r.length;
                  if (available < 76 || available > UpdateDelta.LIMIT || available >= total)
                    throw new UpdateFeed.Invalid();
                }
                int start = r.start(route.delta ? compact : from, available);
                int needed = Math.min(16384, available - start);
                byte[] first = new byte[needed];
                int n = 0;
                while (n < needed) {
                  job.check();
                  int got = r.in.read(first, n, needed - n);
                  if (got <= 0) throw new EOFException();
                  n += got;
                }
                long score = (System.nanoTime() - began) / Math.max(1, n);
                synchronized (pending) {
                  if (closed[0] || Thread.currentThread().isInterrupted())
                    throw new InterruptedIOException();
                  pending.add(r);
                  kept = true;
                }
                return new Pick(route, r, start, first, n, score);
              } finally {
                if (!kept) r.close();
              }
            });
      int left = routes.size();
      long until = System.nanoTime() + (routes.get(0).delta ? 24000000000L : 50000000000L);
      boolean bad = false;
      while (left > 0 && System.nanoTime() < until) {
        job.check();
        Future<Pick> result = queue.poll(100, TimeUnit.MILLISECONDS);
        if (result == null) continue;
        left--;
        try {
          Pick p = result.get();
          if (winner == null
              || (p.start > winner.start || p.start == winner.start && p.score < winner.score))
            winner = p;
          until = Math.min(until, System.nanoTime() + 400000000L);
        } catch (ExecutionException failed) {
          if (failed.getCause() instanceof UpdateFeed.Invalid) bad = true;
        }
      }
      if (winner == null) {
        if (bad) throw new UpdateFeed.Invalid();
        throw new IOException("All update routes unavailable");
      }
      keepWinner = true;
      return winner;
    } catch (InterruptedException stopped) {
      Thread.currentThread().interrupt();
      throw new InterruptedIOException();
    } finally {
      pool.shutdownNow();
      synchronized (pending) {
        closed[0] = true;
        if (keepWinner) pending.remove(winner.response);
        for (Response unused : pending) unused.close();
      }
    }
  }

  private void copy(Pick pick, File file, int total, Listener listener) throws IOException {
    int done = pick.start;
    Meter meter = new Meter(listener, done, total, pick.route.delta);
    try (OutputStream out = new BufferedOutputStream(new FileOutputStream(file, done > 0), 65536)) {
      byte[] buf = new byte[32768];
      while (true) {
        job.check();
        int n = pick.input.read(buf);
        if (n < 0) break;
        if (n > total - done) throw new UpdateFeed.Invalid();
        out.write(buf, 0, n);
        done += n;
        meter.tick(done);
      }
    }
    if (done != total) throw new EOFException();
  }

  private static void discard(File file) throws IOException {
    if (file.exists() && !file.delete()) throw new IOException("Cannot reset update cache");
  }

  static File patch(File apk) {
    return new File(apk.getPath() + ".sdu");
  }

  private void rebuild(File source, String base, File patch, File file, AppRelease release)
      throws IOException {
    try (InputStream in = new FileInputStream(patch)) {
      int total = (int) patch.length();
      UpdateDelta.apply(job, source, base, in, total, file, release);
    } catch (IOException failed) {
      discard(file);
      throw failed;
    }
  }

  void download(AppRelease release, File file, File original, Listener listener)
      throws IOException {
    job.check();
    File patch = patch(file);
    if (file.length() >= release.bytes) {
      if (file.length() == release.bytes && release.sha256.equals(UpdateDelta.hash(job, file))) {
        patch.delete();
        listener.report(100, 0, 0, false, release.bytes);
        return;
      }
      discard(file);
    }
    if (patch.length() > UpdateDelta.LIMIT || file.length() > 0) discard(patch);
    String base = null;
    if (file.length() == 0 && original != null && original.isFile()) {
      try {
        base = UpdateDelta.hash(job, original);
      } catch (IOException noSource) {
        job.check();
      }
    }
    // A full APK transfer must never compete with a valid patch. Try the small
    // routes first, then retry with the complete APK only if none can be used.
    if (base != null) {
      try {
        transfer(release, file, patch, original, base, listener);
        return;
      } catch (IOException unavailable) {
        job.check();
        if (unavailable instanceof UpdateFeed.Invalid) discard(patch);
      }
    }
    transfer(release, file, patch, original, null, listener);
  }

  private void transfer(
      AppRelease release, File file, File patch, File original, String base, Listener listener)
      throws IOException {
    List<UpdateRoutes> routes = UpdateRoutes.packages(release, base);
    boolean delta = base != null;
    File partial = delta ? patch : file;
    int retries = 0;
    IOException failure = null;
    while (!routes.isEmpty()) {
      job.check();
      Pick pick;
      try {
        pick = race(routes, (int) file.length(), release.bytes, (int) patch.length());
      } catch (IOException offline) {
        job.check();
        if (failure instanceof UpdateFeed.Invalid) throw failure;
        if (!delta && retries++ == 0) {
          if (offline instanceof UpdateFeed.Invalid) {
            if (!partial.exists()) throw offline;
            discard(partial);
          }
          continue;
        }
        throw offline;
      }
      routes.remove(pick.route);
      try (Response response = pick.response) {
        if (delta) {
          copy(pick, patch, pick.start + response.length, listener);
          rebuild(original, base, patch, file, release);
          patch.delete();
        } else {
          discard(patch);
          copy(pick, file, release.bytes, listener);
          if (!release.sha256.equals(UpdateDelta.hash(job, file))) throw new UpdateFeed.Invalid();
        }
        job.check();
        return;
      } catch (IOException problem) {
        job.check();
        failure = problem;
        if (problem instanceof UpdateFeed.Invalid) {
          discard(partial);
          if (delta) throw problem;
          if (retries++ == 0) routes.add(pick.route);
        } else if (retries++ < (delta ? 1 : 3)) routes.add(pick.route);
      }
    }
    throw failure == null ? new IOException() : failure;
  }
}
