package tv.sportdeck;

import java.io.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class RuleFeed {
  private static final long REPO_ID = 1503335811L;
  static final String PROJECT = "https://api.github.com/repositories/" + REPO_ID;
  static final String GITHUB = PROJECT + "/contents/rules-v1.txt?ref=live-rules";

  /** Resolve the CDN path from the repository ID. Hosts and file paths stay fixed. */
  static String slug(byte[] metadata) {
    if (metadata == null || metadata.length > RuleFile.LIMIT) return null;
    try {
      JSONObject repo = new JSONObject(new String(metadata, StandardCharsets.UTF_8));
      String slug = repo.optString("full_name", "");
      if (repo.optLong("id", -1) != REPO_ID
          || !slug.matches("[A-Za-z0-9][A-Za-z0-9-]{0,38}/SportDeck")) return null;
      return slug;
    } catch (JSONException invalid) {
      return null;
    }
  }

  static String[] mirrors(byte[] metadata) {
    String slug = slug(metadata);
    if (slug == null) return new String[0];
    String path = "/gh/" + slug + "@live-rules/rules-v1.txt";
    return new String[] {"https://cdn.jsdelivr.net" + path, "https://fastly.jsdelivr.net" + path};
  }

  interface Reader {
    byte[] fetch(String address) throws IOException;
  }

  final RuleFile file;
  final boolean rejected;

  private RuleFeed(RuleFile file, boolean rejected) {
    this.file = file;
    this.rejected = rejected;
  }

  static RuleFeed fetch(LiveRead.Request request, long floor, String digest) throws IOException {
    return read(address -> download(request, address), floor, digest, System.currentTimeMillis());
  }

  static RuleFeed read(Reader reader, long floor, String digest, long now) {
    RuleFeed result = trySource(reader, GITHUB, floor, digest, now);
    if (result.file != null || Thread.currentThread().isInterrupted()) return result;
    try {
      for (String address : mirrors(reader.fetch(PROJECT))) {
        if (Thread.currentThread().isInterrupted()) break;
        RuleFeed next = trySource(reader, address, floor, digest, now);
        if (next.file != null) return next;
        if (next.rejected) result = next;
      }
    } catch (IOException offline) {
      return result;
    }
    return result;
  }

  private static RuleFeed trySource(
      Reader reader, String address, long floor, String digest, long now) {
    try {
      byte[] bytes = reader.fetch(address);
      if (bytes == null) return new RuleFeed(null, false);
      RuleFile file = RuleFile.verify(bytes, now);
      return RuleState.acceptable(file, floor, digest, now)
          ? new RuleFeed(file, false)
          : new RuleFeed(null, true);
    } catch (IOException offline) {
      return new RuleFeed(null, false);
    }
  }

  static byte[] download(LiveRead.Request request, String address) throws IOException {
    long started = System.nanoTime();
    HttpsURLConnection c = request.open(address);
    try {
      c.setConnectTimeout(2700);
      c.setReadTimeout(3100);
      c.setRequestProperty("User-Agent", "SportDeck-LiveTV/1");
      c.setRequestProperty(
          "Accept",
          GITHUB.equals(address)
              ? "application/vnd.github.raw+json"
              : PROJECT.equals(address) ? "application/vnd.github+json" : "text/plain");
      c.setRequestProperty("Cache-Control", "no-cache");
      if (c.getResponseCode() != 200) return null;
      if (c.getContentLength() > RuleFile.LIMIT) return new byte[0];
      try (InputStream input = c.getInputStream();
          ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
        byte[] chunk = new byte[2048];
        for (int n; (n = input.read(chunk)) != -1; ) {
          request.check();
          if (bytes.size() + n > RuleFile.LIMIT) return new byte[0];
          if (System.nanoTime() - started > 8500000000L) return null;
          bytes.write(chunk, 0, n);
        }
        return bytes.toByteArray();
      }
    } finally {
      request.disconnect();
    }
  }
}
