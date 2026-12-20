package tv.sportdeck;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** Anonymous end-to-end checks for installed clients and the next release. */
public final class UpdateProbe {
  private final UpdateChannel channel;
  private final UpdateChannel.Snapshot snapshot;
  private final byte[] descriptor;
  private final AppRelease release;
  private final String branchPath;

  private UpdateProbe(String expectedTag) throws IOException {
    UpdateFeed source = new UpdateFeed();
    channel = UpdateChannel.parse(source.read(UpdateChannel.LATEST, UpdateChannel.JSON));
    if (expectedTag != null && !expectedTag.equals(channel.tag)) throw new UpdateChannel.Pending();
    snapshot = new UpdateChannel.Snapshot(source.read(UpdateChannel.REF, UpdateChannel.JSON));
    descriptor =
        source.read(
            RuleFeed.PROJECT + "/contents/stable-v1.txt?ref=" + snapshot.sha, UpdateFeed.RAW);
    release = AppRelease.verify(descriptor);
    if (release == null) throw new UpdateFeed.Invalid();
    if (!channel.matches(release)) throw new UpdateChannel.Pending();
    branchPath = "/gh/" + snapshot.project + "@app-updates/stable-v1.txt";
    System.out.println(
        "Verified signed " + channel.tag + " at " + snapshot.sha + " SHA-256 " + release.sha256);
  }

  // Only the release probe contacts the purge service and the older Fastly alias.
  private static byte[] request(String host, String path) throws IOException {
    HttpsURLConnection connection =
        (HttpsURLConnection) new URL("https://" + host + path).openConnection();
    try {
      connection.setConnectTimeout(8000);
      connection.setReadTimeout(15000);
      connection.setInstanceFollowRedirects(false);
      connection.setUseCaches(false);
      connection.setRequestProperty("User-Agent", "SportDeck-AndroidTV/1");
      connection.setRequestProperty("Accept-Encoding", "identity");
      connection.setRequestProperty(
          "Accept", host.equals("purge.jsdelivr.net") ? "application/json" : "text/plain");
      int status = connection.getResponseCode();
      if (status != 200) throw new IOException("HTTP " + status);
      try (InputStream in = connection.getInputStream();
          ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        new UpdateFeed().copy(in, out, 16384, null, null);
        return out.toByteArray();
      }
    } finally {
      connection.disconnect();
    }
  }

  static boolean accepted(byte[] data, String path) throws JSONException {
    JSONObject reply = new JSONObject(new String(data, StandardCharsets.UTF_8));
    JSONObject result = reply.getJSONObject("paths").getJSONObject(path);
    if (!"finished".equals(reply.getString("status")) || result.getBoolean("throttled"))
      return false;
    JSONObject providers = result.getJSONObject("providers");
    for (Iterator<String> names = providers.keys(); names.hasNext(); )
      if (!providers.getBoolean(names.next())) return false;
    return providers.length() > 0;
  }

  private void purge() {
    try {
      if (accepted(request("purge.jsdelivr.net", branchPath), branchPath)) {
        System.out.println("jsDelivr accepted the purge request. Checking public URLs.");
        return;
      }
    } catch (IOException | JSONException e) {
      System.out.println("Purge response: " + e.getClass().getSimpleName());
    }
    System.err.println("::warning::Purge unconfirmed or throttled. Checking public URLs.");
  }

  static String compare(byte[] expected, byte[] fetched) {
    if (Arrays.equals(expected, fetched)) return "OK";
    AppRelease other = AppRelease.verify(fetched);
    return other == null ? "invalid descriptor" : "different signed descriptor " + other.name;
  }

  private String apk(String url, String accept) throws IOException {
    new UpdateFeed()
        .fetch(
            url,
            accept,
            new OutputStream() {
              @Override
              public void write(int b) {}

              @Override
              public void write(byte[] b, int offset, int length) {}
            },
            release,
            null);
    return "OK";
  }

  interface Check {
    String run() throws IOException;
  }

  private Map<String, Check> requiredRoutes() {
    Map<String, Check> checks = new LinkedHashMap<>();
    checks.put(
        "GitHub branch",
        () -> compare(descriptor, new UpdateFeed().read(UpdateFeed.MANIFEST, UpdateFeed.RAW)));
    checks.put(
        "cdn.jsdelivr.net branch",
        () -> compare(descriptor, request("cdn.jsdelivr.net", branchPath)));
    for (String url : snapshot.mirrors()) {
      String host = URI.create(url).getHost();
      checks.put(
          host + " commit", () -> compare(descriptor, new UpdateFeed().read(url, "text/plain")));
    }
    checks.put("Update branch APK", () -> apk(UpdateFeed.mirror(release), UpdateFeed.RAW));
    checks.put("GitHub Releases APK", () -> apk(release.url(), "application/octet-stream"));
    return checks;
  }

  private static String result(Check route) {
    try {
      return route.run();
    } catch (IOException error) {
      return error.getClass().getSimpleName();
    }
  }

  static void checkLegacyFastly(Check route, Consumer<String> log) {
    String status = result(route);
    String prefix = "OK".equals(status) ? "" : "::warning::";
    log.accept(prefix + "fastly.jsdelivr.net branch (SportDeck 0.13.0 and 0.13.1)  " + status);
  }

  static Set<String> check(Map<String, Check> routes, Consumer<String> log) {
    Set<String> failed = new LinkedHashSet<>();
    for (Map.Entry<String, Check> route : routes.entrySet()) {
      String status = result(route.getValue());
      if (!"OK".equals(status)) failed.add(route.getKey());
      log.accept(route.getKey() + "  " + status);
    }
    return failed;
  }

  private void verify(boolean refresh) throws Exception {
    if (refresh) purge();
    Map<String, Check> routes = requiredRoutes();
    Set<String> failed = check(routes, System.out::println);
    checkLegacyFastly(
        () -> compare(descriptor, request("fastly.jsdelivr.net", branchPath)), System.out::println);
    if (refresh) {
      for (int delay : new int[] {10, 30, 60, 120}) {
        if (failed.isEmpty()) break;
        System.out.println("Retry in " + delay + " s");
        Thread.sleep(delay * 1000L);
        routes.keySet().retainAll(failed);
        failed = check(routes, System.out::println);
      }
    }
    if (!failed.isEmpty()) throw new IllegalStateException("Routes out of sync: " + failed);
    UpdateFeed finalCheck = new UpdateFeed();
    UpdateChannel current =
        UpdateChannel.parse(finalCheck.read(UpdateChannel.LATEST, UpdateChannel.JSON));
    UpdateChannel.Snapshot ref =
        new UpdateChannel.Snapshot(finalCheck.read(UpdateChannel.REF, UpdateChannel.JSON));
    if (!current.matches(release) || !snapshot.sha.equals(ref.sha))
      throw new IllegalStateException("Release or branch changed during verification");
    System.out.println("Verified required manifest and APK routes for " + channel.tag);
  }

  private static UpdateProbe published(String tag) throws Exception {
    // GitHub publishes the release before the signed channel commit is available.
    int[] delays =
        tag == null ? new int[] {0, 10, 30} : new int[] {0, 15, 30, 60, 120, 180, 240, 240};
    for (int delay : delays) {
      Thread.sleep(delay * 1000L);
      try {
        return new UpdateProbe(tag);
      } catch (UpdateFeed.Invalid invalid) {
        throw new IllegalStateException("Invalid update metadata or signature");
      } catch (UpdateChannel.Pending pending) {
        System.out.println("Waiting for the release and signed descriptor to agree");
      } catch (IOException network) {
        System.out.println("GitHub unavailable: " + network.getClass().getSimpleName());
      }
    }
    throw new IllegalStateException(
        "No matching signed update. Check the release and app-updates branch.");
  }

  public static void main(String[] args) throws Exception {
    String tag = System.getenv("SPORTDECK_RELEASE_TAG");
    if (tag != null && tag.isEmpty()) tag = null;
    if (tag != null && !tag.matches("v[0-9]{1,4}\\.[0-9]{1,4}\\.[0-9]{1,4}"))
      throw new IllegalArgumentException("Expected a stable vX.Y.Z tag");
    published(tag).verify(args.length == 1 && "--refresh".equals(args[0]));
  }
}
