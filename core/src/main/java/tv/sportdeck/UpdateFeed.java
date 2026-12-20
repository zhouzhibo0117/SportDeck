package tv.sportdeck;

import java.io.*;
import java.net.URL;
import java.security.*;
import javax.net.ssl.HttpsURLConnection;

/** Foreground-only update transport. Every mirror must pass the same signature and size checks. */
final class UpdateFeed {
  private static final String RAW = "application/vnd.github.raw+json";
  static final String MANIFEST = RuleFeed.PROJECT + "/contents/stable-v1.txt?ref=app-updates";

  static final class Invalid extends IOException {}

  interface Progress {
    void report(int percent);
  }

  private volatile boolean cancelled;
  private volatile HttpsURLConnection connection;
  private long deadline = System.nanoTime() + 180000000000L;

  void cancel() {
    cancelled = true;
    HttpsURLConnection open = connection;
    if (open != null) new Thread(open::disconnect, "UpdateCancel").start();
  }

  void check() throws InterruptedIOException {
    if (cancelled || Thread.currentThread().isInterrupted() || System.nanoTime() - deadline > 0)
      throw new InterruptedIOException();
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
      case "fastly.jsdelivr.net":
        return true;
      default:
        return false;
    }
  }

  private void fetch(
      String address, String accept, OutputStream out, AppRelease release, Progress progress)
      throws IOException {
    URL url = new URL(address);
    for (int step = 0; step < 4; step++) {
      check();
      if (!allowed(url)) throw new Invalid();
      HttpsURLConnection c = (HttpsURLConnection) url.openConnection();
      connection = c;
      try {
        check();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(5000);
        c.setReadTimeout(release == null ? 5500 : 12000);
        c.setUseCaches(false);
        c.setRequestProperty("Accept", accept);
        c.setRequestProperty("Accept-Encoding", "identity");
        c.setRequestProperty("User-Agent", "SportDeck-AndroidTV/1");
        int status = c.getResponseCode();
        if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
          String next = c.getHeaderField("Location");
          if (next == null) throw new Invalid();
          url = new URL(url, next);
          continue;
        }
        if (status != 200) throw new IOException();
        int length = c.getContentLength();
        if (release != null && length >= 0 && length != release.bytes) throw new Invalid();
        int limit =
            release != null
                ? release.bytes
                : RuleFeed.PROJECT.equals(address) ? RuleFile.LIMIT : AppRelease.LIMIT;
        if (length > limit) throw new Invalid();
        try (InputStream in = c.getInputStream()) {
          copy(in, out, limit, release == null ? null : release.sha256, progress);
        }
        return;
      } finally {
        connection = null;
        c.disconnect();
      }
    }
    throw new Invalid();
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

  private byte[] read(String url, String accept) throws IOException {
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    fetch(url, accept, buffer, null, null);
    return buffer.toByteArray();
  }

  private String project() throws IOException {
    String slug = RuleFeed.slug(read(RuleFeed.PROJECT, "application/vnd.github+json"));
    if (slug == null) throw new Invalid();
    return slug;
  }

  AppRelease latest() throws IOException {
    deadline = System.nanoTime() + 20000000000L;
    byte[] bytes;
    try {
      bytes = read(MANIFEST, RAW);
    } catch (Invalid bad) {
      throw bad;
    } catch (IOException network) {
      String path = "/gh/" + project() + "@app-updates/stable-v1.txt";
      try {
        bytes = read("https://cdn.jsdelivr.net" + path, "text/plain");
      } catch (Invalid bad) {
        throw bad;
      } catch (IOException unavailable) {
        bytes = read("https://fastly.jsdelivr.net" + path, "text/plain");
      }
    }
    AppRelease release = AppRelease.verify(bytes);
    if (release == null) throw new Invalid();
    return release;
  }

  static String mirror(AppRelease release) {
    return RuleFeed.PROJECT
        + "/contents/packages/SportDeck-"
        + release.name
        + ".apk?ref=app-updates";
  }

  void download(AppRelease release, File target, Progress progress) throws IOException {
    deadline = System.nanoTime() + 180000000000L;
    // The contents API serves the small APK without redirecting to the release asset host.
    try (OutputStream out = new FileOutputStream(target)) {
      fetch(mirror(release), RAW, out, release, progress);
      return;
    } catch (Invalid bad) {
      throw bad;
    } catch (IOException unavailable) {
      check();
    }
    try (OutputStream out = new FileOutputStream(target)) {
      fetch(release.url(), "application/octet-stream", out, release, progress);
    }
  }
}
