package tv.sportdeck;

import java.io.*;
import java.net.URL;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import javax.net.ssl.HttpsURLConnection;

/** One replaceable read per owner. Start, cancel and delivery run on the UI thread. */
final class LiveRead<T> {
  interface Task<T> {
    T read(Request request) throws IOException;
  }

  interface Result<T> {
    void complete(T value);
  }

  private static final int MAX_READS = 2;
  private static final ThreadPoolExecutor WORKERS = pool(MAX_READS, "live-metadata");
  // The read pool can be fully occupied by sockets that only disconnect() can release.
  private static final ThreadPoolExecutor CLOSER = pool(MAX_READS, "live-disconnect");

  private static ThreadPoolExecutor pool(int count, String name) {
    ThreadPoolExecutor pool =
        new ThreadPoolExecutor(
            count,
            count,
            15,
            TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(4),
            job -> {
              Thread thread = new Thread(job, name);
              thread.setDaemon(true);
              return thread;
            });
    pool.allowCoreThreadTimeOut(true);
    return pool;
  }

  static final class Request {
    private volatile boolean cancelled;
    private final AtomicReference<HttpsURLConnection> connection = new AtomicReference<>();

    HttpsURLConnection open(String address) throws IOException {
      check();
      return open(new URL(address));
    }

    HttpsURLConnection open(URL url) throws IOException {
      check();
      HttpsURLConnection connection = (HttpsURLConnection) url.openConnection();
      this.connection.set(connection);
      check();
      connection.setUseCaches(false);
      connection.setInstanceFollowRedirects(false);
      return connection;
    }

    void check() throws InterruptedIOException {
      if (cancelled || Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
    }

    void disconnect() {
      HttpsURLConnection current = connection.getAndSet(null);
      if (current != null) current.disconnect();
    }
  }

  private final Executor ui;
  private Request active;
  private FutureTask<Void> pending;

  LiveRead(Executor ui) {
    this.ui = ui;
  }

  void start(Task<T> task, Result<T> result) {
    cancel();
    Request request = new Request();
    active = request;
    pending =
        new FutureTask<>(
            () -> {
              T value = null;
              try {
                request.check();
                value = task.read(request);
              } catch (IOException | RuntimeException unavailable) {
                // No temporary stream address or network exception belongs in logs.
              } finally {
                request.disconnect();
              }
              deliver(request, result, value);
              return null;
            });
    try {
      WORKERS.execute(pending);
    } catch (RejectedExecutionException busy) {
      deliver(request, result, null);
    }
  }

  private void deliver(Request request, Result<T> result, T value) {
    if (request.cancelled) return;
    ui.execute(
        () -> {
          if (active != request) return;
          pending = null;
          active = null;
          result.complete(value);
        });
  }

  void cancel() {
    if (active == null) return;
    Request previous = active;
    previous.cancelled = true;
    active = null;
    pending.cancel(true);
    WORKERS.remove(pending);
    pending = null;
    if (previous.connection.get() == null) return;
    try {
      // Never block a remote key event waiting for a TLS read to finish.
      CLOSER.execute(previous::disconnect);
    } catch (RejectedExecutionException busy) {
      // The read also checks cancellation between chunks and disconnects in finally.
    }
  }
}
