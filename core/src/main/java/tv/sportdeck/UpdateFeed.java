package tv.sportdeck;

import java.io.*;
import java.net.URL;
import java.security.*;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;

/** Foreground-only update transport. Every mirror must pass the same signature and size checks. */
final class UpdateFeed {
  static final String RAW = "application/vnd.github.raw+json";
  static final String MANIFEST = RuleFeed.PROJECT + "/contents/stable-v1.txt?ref=app-updates";

  static final class Invalid extends IOException {}

  interface Progress {
    void report(int percent);
  }

  private volatile boolean cancelled;
  private final Set<HttpsURLConnection> connections = Collections.synchronizedSet(new HashSet<>());

  void cancel() {
    cancelled = true;
    disconnect();
  }

  void disconnect() {
    HttpsURLConnection[] open = connections.toArray(new HttpsURLConnection[0]);
    if (open.length > 0)
      new Thread(
              () -> {
                for (HttpsURLConnection c : open) c.disconnect();
              },
              "UpdateCancel")
          .start();
  }

  void check() throws InterruptedIOException {
    if (cancelled || Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
  }

  static boolean allowed(URL url) {
    if (!"https".equals(url.getProtocol())
        || url.getUserInfo() != null
        || url.getRef() != null
        || (url.getPort() != -1 && url.getPort() != 443)) return false;
    switch (url.getHost()) {
      case "api.github.com":
      case "github.com":
      case "release-assets.githubusercontent.com":
      case "objects.githubusercontent.com":
      case "cdn.jsdelivr.net":
      case "raw.githubusercontent.com":
        return true;
      default:
        return false;
    }
  }

  UpdateTransfer.Response open(UpdateRoutes route, int offset) throws IOException {
    URL url = new URL(route.url);
    for (int step = 0; step < 5; step++) {
      check();
      if (!allowed(url)) throw new Invalid();
      HttpsURLConnection c = (HttpsURLConnection) url.openConnection();
      connections.add(c);
      boolean handed = false;
      try {
        check();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(11000);
        c.setReadTimeout(15000);
        c.setUseCaches(false);
        c.setRequestProperty("Cache-Control", "no-cache");
        c.setRequestProperty("Accept", route.accept);
        c.setRequestProperty("Accept-Encoding", "identity");
        if (offset >= 0) c.setRequestProperty("Range", "bytes=" + offset + "-");
        c.setRequestProperty("User-Agent", "SportDeck-AndroidTV/1");
        int status = c.getResponseCode();
        if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
          String next = c.getHeaderField("Location");
          if (next == null) throw new Invalid();
          url = new URL(url, next);
          continue;
        }
        if (status == 416 && offset > 0) throw new Invalid();
        if (status != 200 && !(offset >= 0 && status == 206))
          throw new IOException("HTTP " + status);
        String enc = c.getContentEncoding();
        if (enc != null && !"identity".equalsIgnoreCase(enc)) throw new Invalid();
        check();
        UpdateTransfer.Response answer =
            new UpdateTransfer.Response(
                status,
                c.getContentLength(),
                c.getHeaderField("Content-Range"),
                c.getInputStream(),
                () -> {
                  connections.remove(c);
                  c.disconnect();
                });
        handed = true;
        return answer;
      } finally {
        if (!handed) {
          connections.remove(c);
          c.disconnect();
        }
      }
    }
    throw new Invalid();
  }

  void fetch(String address, String accept, OutputStream out, AppRelease release, Progress progress)
      throws IOException {
    try (UpdateTransfer.Response response = open(new UpdateRoutes(address, accept, false), -1)) {
      int limit =
          release != null
              ? release.bytes
              : UpdateChannel.LATEST.equals(address) ? 65536 : AppRelease.LIMIT;
      if (response.length > limit
          || (release != null && response.length >= 0 && response.length != limit))
        throw new Invalid();
      copy(response.in, out, limit, release == null ? null : release.sha256, progress);
    }
  }

  void copy(InputStream in, OutputStream out, int limit, String expected, Progress progress)
      throws IOException {
    MessageDigest hash;
    try {
      hash = MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException e) {
      throw new AssertionError(e);
    }
    byte[] buffer = new byte[16384];
    int total = 0, last = 0;
    long shown = 0;
    for (int n; (n = in.read(buffer)) != -1; ) {
      check();
      if (n > limit - total) throw new Invalid();
      total += n;
      hash.update(buffer, 0, n);
      out.write(buffer, 0, n);
      if (progress != null) {
        int value = (int) (100L * total / limit);
        if (value > last
            && (value == 100 || last == 0 || System.nanoTime() - shown >= 100000000L)) {
          shown = System.nanoTime();
          progress.report(value);
          last = value;
        }
      }
    }
    check();
    if (expected != null && (total != limit || !RuleFile.hex(hash.digest()).equals(expected)))
      throw new Invalid();
  }

  byte[] read(String url, String accept) throws IOException {
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    fetch(url, accept, buffer, null, null);
    return buffer.toByteArray();
  }

  UpdateRoutes.Result lookup() throws IOException {
    return UpdateRoutes.check(this, this::read, AppRelease::verify);
  }

  AppRelease latest() throws IOException {
    return lookup().release;
  }

  static String mirror(AppRelease release) {
    return RuleFeed.PROJECT
        + "/contents/packages/SportDeck-"
        + release.name
        + ".apk?ref=app-updates";
  }

  void download(AppRelease release, File target, Progress progress) throws IOException {
    new UpdateTransfer(this, this::open)
        .download(
            release,
            target,
            null,
            (percent, speed, eta, delta, total) -> {
              if (progress != null) progress.report(percent);
            });
  }
}
