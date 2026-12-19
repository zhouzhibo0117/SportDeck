package tv.sportdeck;

import android.os.Handler;
import android.os.SystemClock;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

/** A small, uncached manifest check. No media segments are requested while browsing scores. */
final class StreamCheck {
  interface Result {
    void complete(boolean playable);
  }

  static void check(Handler main, String address, Result result) {
    new Thread(
            () -> {
              boolean ok = playable(address);
              main.post(() -> result.complete(ok));
            },
            "playlist-check")
        .start();
  }

  private static boolean playable(String address) {
    long started = SystemClock.elapsedRealtime();
    if (!LiveSources.playlist(address)) return false;
    HttpsURLConnection c = null;
    try {
      c = (HttpsURLConnection) new URL(address).openConnection();
      c.setConnectTimeout(4000);
      c.setReadTimeout(4000);
      c.setUseCaches(false);
      c.setInstanceFollowRedirects(false);
      if (c.getResponseCode() != 200 || c.getContentLength() > 131072) return false;
      try (InputStream input = c.getInputStream();
          ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
        byte[] chunk = new byte[4096];
        for (int n; (n = input.read(chunk)) != -1; ) {
          if (bytes.size() + n > 131072 || SystemClock.elapsedRealtime() - started > 8500)
            return false;
          bytes.write(chunk, 0, n);
        }
        return LiveSources.manifest(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
      }
    } catch (IOException | RuntimeException rejected) {
      return false;
    } finally {
      if (c != null) c.disconnect();
    }
  }

  private StreamCheck() {}
}
