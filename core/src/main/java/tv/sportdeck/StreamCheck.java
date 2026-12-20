package tv.sportdeck;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;

/** Check a bounded set of playlists. A refusal stops discovery for this attempt. */
final class StreamCheck {
  enum Status {
    READY,
    MISSING,
    UNAVAILABLE,
    DENIED
  }

  interface Reader {
    String read(String address) throws IOException;
  }

  static final class Missing extends IOException {}

  static final class Denied extends IOException {}

  private final LiveRead<Status> read;

  StreamCheck(java.util.concurrent.Executor ui) {
    read = new LiveRead<>(ui);
  }

  void cancel() {
    read.cancel();
  }

  void check(LiveRules rules, String address, LiveRead.Result<Status> callback) {
    read.start(
        request -> {
          long start = System.nanoTime();
          return validate(rules, address, link -> download(request, link, start));
        },
        callback);
  }

  static Status validate(String address, Reader reader) {
    return validate(LiveRules.BUNDLED, address, reader);
  }

  static Status validate(LiveRules rules, String address, Reader reader) {
    if (!LiveSources.playlist(address, false, rules)) return Status.UNAVAILABLE;
    try {
      Set<String> children = LivePlaylist.parse(address, reader.read(address), rules);
      if (children == null) return Status.UNAVAILABLE;
      for (String child : children) {
        Set<String> nested = LivePlaylist.parse(child, reader.read(child), rules);
        if (nested == null || !nested.isEmpty()) return Status.UNAVAILABLE;
      }
      return Status.READY;
    } catch (Missing missing) {
      return Status.MISSING;
    } catch (Denied refused) {
      return Status.DENIED;
    } catch (IOException | RuntimeException failure) {
      return Status.UNAVAILABLE;
    }
  }

  static String fallback(Status status, List<String> labels, String selected) {
    return (status == Status.UNAVAILABLE || status == Status.MISSING)
            && selected == null
            && labels.size() > 1
        ? labels.get(1)
        : null;
  }

  private static String download(LiveRead.Request request, String address, long start)
      throws IOException {
    int remaining = (int) (8500 - (System.nanoTime() - start) / 1000000);
    if (remaining <= 0) return null;
    HttpsURLConnection c = request.open(address);
    try {
      c.setConnectTimeout(Math.min(4000, remaining));
      c.setReadTimeout(Math.min(4000, remaining));
      int code = c.getResponseCode();
      if (code == 404 || code == 410) throw new Missing();
      if (LivePlaylist.denied(code)) throw new Denied();
      if (code != 200 || c.getContentLength() > 131072) return null;
      try (InputStream input = c.getInputStream();
          ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
        byte[] chunk = new byte[4096];
        for (int n; (n = input.read(chunk)) != -1; ) {
          request.check();
          if (bytes.size() + n > 131072 || System.nanoTime() - start > 8500000000L) return null;
          bytes.write(chunk, 0, n);
        }
        return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
      }
    } finally {
      request.disconnect();
    }
  }
}
