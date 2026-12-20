package tv.sportdeck;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.*;

/** Match a signed descriptor to the APK currently advertised by GitHub Releases. */
final class UpdateChannel {
  static final String LATEST = RuleFeed.PROJECT + "/releases/latest";
  static final String REF = RuleFeed.PROJECT + "/git/ref/heads/app-updates";
  static final String JSON = "application/vnd.github+json";
  private static final Pattern REF_URL =
      Pattern.compile(
          "https://api\\.github\\.com/repos/([A-Za-z0-9][A-Za-z0-9-]{0,38}/SportDeck)/git/refs/heads/app-updates");

  static final class Pending extends IOException {}

  interface Reader {
    byte[] read(String address, String accept) throws IOException;
  }

  interface Verifier {
    AppRelease verify(byte[] bytes);
  }

  final String tag, asset, digest;
  final long size;

  private UpdateChannel(String tag, JSONObject apk) throws JSONException {
    this.tag = tag;
    asset = String.valueOf(apk.get("id"));
    digest = apk.getString("digest");
    size = apk.getLong("size");
  }

  static UpdateChannel parse(byte[] data) throws UpdateFeed.Invalid {
    try {
      JSONObject release = new JSONObject(new String(data, StandardCharsets.UTF_8));
      String tag = release.getString("tag_name");
      if (release.getBoolean("draft")
          || release.getBoolean("prerelease")
          || !tag.matches("v[0-9]{1,4}\\.[0-9]{1,4}\\.[0-9]{1,4}")) throw new UpdateFeed.Invalid();
      String name = "SportDeck-" + tag.substring(1) + ".apk";
      JSONArray assets = release.getJSONArray("assets");
      UpdateChannel found = null;
      for (int i = 0; i < assets.length(); i++) {
        JSONObject apk = assets.getJSONObject(i);
        if (!name.equals(apk.getString("name"))) continue;
        if (found != null || !"uploaded".equals(apk.getString("state")))
          throw new UpdateFeed.Invalid();
        found = new UpdateChannel(tag, apk);
      }
      if (found != null
          && found.asset.matches("[1-9][0-9]{0,17}")
          && found.digest.matches("sha256:[0-9a-f]{64}")
          && found.size > 0
          && found.size <= 64 * 1024 * 1024) return found;
    } catch (JSONException malformed) {
      throw new UpdateFeed.Invalid();
    }
    throw new UpdateFeed.Invalid();
  }

  boolean matches(AppRelease release) {
    return "tv.sportdeck.live".equals(release.packageName)
        && tag.equals("v" + release.name)
        && asset.equals(release.asset)
        && digest.equals("sha256:" + release.sha256)
        && size == release.bytes;
  }

  static final class Snapshot {
    final String project, sha;

    Snapshot(byte[] data) throws UpdateFeed.Invalid {
      try {
        JSONObject ref = new JSONObject(new String(data, StandardCharsets.UTF_8));
        JSONObject object = ref.getJSONObject("object");
        Matcher url = REF_URL.matcher(ref.getString("url"));
        sha = object.getString("sha");
        if (!"refs/heads/app-updates".equals(ref.getString("ref"))
            || !"commit".equals(object.getString("type"))
            || !sha.matches("[0-9a-f]{40}")
            || !url.matches()) throw new UpdateFeed.Invalid();
        project = url.group(1);
      } catch (JSONException malformed) {
        throw new UpdateFeed.Invalid();
      }
    }

    String[] mirrors() {
      return new String[] {
        "https://cdn.jsdelivr.net/gh/" + project + "@" + sha + "/stable-v1.txt",
        "https://raw.githubusercontent.com/" + project + "/" + sha + "/stable-v1.txt"
      };
    }
  }

  private static AppRelease read(Reader reader, Verifier verifier, String url, String accept)
      throws UpdateFeed.Invalid {
    try {
      AppRelease signed = verifier.verify(reader.read(url, accept));
      if (signed == null || !"tv.sportdeck.live".equals(signed.packageName))
        throw new UpdateFeed.Invalid();
      return signed;
    } catch (UpdateFeed.Invalid bad) {
      throw bad;
    } catch (IOException unavailable) {
      return null;
    }
  }

  AppRelease resolve(Reader reader, Verifier verifier) throws IOException {
    AppRelease primary = read(reader, verifier, UpdateFeed.MANIFEST, UpdateFeed.RAW);
    if (primary != null && matches(primary)) return primary;
    boolean pending = primary != null;
    try {
      Snapshot current = new Snapshot(reader.read(REF, JSON));
      for (String url : current.mirrors()) {
        AppRelease signed = read(reader, verifier, url, "text/plain");
        if (signed == null) continue;
        if (matches(signed)) return signed;
        pending = true;
      }
    } catch (UpdateFeed.Invalid bad) {
      throw bad;
    } catch (IOException unavailable) {
      if (!pending) throw unavailable;
    }
    if (pending) throw new Pending();
    throw new IOException("Update channel unavailable");
  }
}
