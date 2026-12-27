package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.UpdateState.Phase.*;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.json.*;

final class UpdateScenarios {
  private final String pkg = "tv.sportdeck.live";
  private final byte[] bytes = {1, 2, 3, 4};
  private KeyPair pair;
  private int count;

  private void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
    count++;
  }

  private byte[] sign(String body) throws Exception {
    Signature s = Signature.getInstance("SHA256withRSA");
    s.initSign(pair.getPrivate());
    s.update(body.getBytes(StandardCharsets.UTF_8));
    return (RuleFile.hex(s.sign()) + "\n" + body).getBytes(StandardCharsets.UTF_8);
  }

  int run() throws Exception {
    KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
    gen.initialize(2048);
    pair = gen.generateKeyPair();
    String hash = RuleFile.hex(MessageDigest.getInstance("SHA-256").digest(bytes));
    String body =
        "SportDeck-APK-1\n"
            + pkg
            + "\n40\n0.14.0\n23\n4\n"
            + hash
            + "\n23456\n改进比赛页面和遥控器操作，支持下载进度、校验结果和取消操作。\n"
            + "Follow the download on TV and confirm installation with the remote.\n";
    byte[] data = sign(body);
    AppRelease r = AppRelease.verify(data, pair.getPublic());
    check(
        r != null && r.code == 40 && r.bytes == 4 && r.name.equals("0.14.0") && r.sdk == 23,
        "release fields");
    check(r.url().equals(RuleFeed.PROJECT + "/releases/assets/23456"), "fixed repository");
    check(AppRelease.verify(data) == null, "test key cannot sign production updates");
    data[data.length - 3] ^= 1;
    check(AppRelease.verify(data, pair.getPublic()) == null, "tamper");
    for (byte[] invalid : new byte[][] {null, {}, new byte[4097], {0, 10, 1}})
      check(AppRelease.verify(invalid, pair.getPublic()) == null, "invalid envelope");
    for (String invalid :
        new String[] {
          body + "\n",
          body.replace("23456", "https://example.org"),
          body.replace("0.14.0", "../other"),
          body.replace("40\n", "-1\n"),
          body.replace("23\n", "0\n"),
          body.replace("\n4\n", "\n67108865\n"),
          body.replace(hash, "ff"),
          body.replace("Follow", "\u202eFollow"),
          body.replace("SportDeck-APK-1", "SportDeck-APK-2"),
          body.trim()
        })
      check(AppRelease.verify(sign(invalid), pair.getPublic()) == null, "signed but malformed");
    byte[][] same = {{1}}, other = {{2}};
    check(r.matches(pkg, 39, r.name, 40, same, same), "matching APK");
    check(
        !r.matches(pkg, 40, r.name, 40, same, same) && !r.matches(pkg, 41, r.name, 40, same, same),
        "no downgrade");
    check(!r.matches(pkg + ".other", 39, r.name, 40, same, same), "package");
    check(
        !r.matches(pkg, 39, "1", 40, same, same) && !r.matches(pkg, 39, r.name, 41, same, same),
        "version");
    for (byte[][] bad : new byte[][][] {null, {}, {{}}, {{1}, {1}}, other})
      check(!r.matches(pkg, 39, r.name, 40, same, bad), "certificate");
    for (String blocked :
        new String[] {
          "http://github.com",
          "https://api.github.com.example.org",
          "https://example.org@github.com",
          "https://github.com:9999",
          "https://github.com/#fragment"
        }) check(!UpdateFeed.allowed(new URL(blocked)), "restricted redirect");
    check(
        UpdateFeed.allowed(new URL(r.url()))
            && UpdateFeed.allowed(new URL("https://release-assets.githubusercontent.com/download")),
        "stable hosts");
    check(
        UpdateFeed.mirror(r)
            .equals(RuleFeed.PROJECT + "/contents/packages/SportDeck-0.14.0.apk?ref=app-updates"),
        "versioned package mirror");
    channels(sign(body), sign(body.replace("0.14.0", "0.13.0")), hash);
    byte[] large = new byte[200000];
    new Random(42).nextBytes(large);
    String digest = RuleFile.hex(MessageDigest.getInstance("SHA-256").digest(large));
    byte[] full = sign(body.replace("\n4\n", "\n200000\n").replace(hash, digest));
    AppRelease bigger = AppRelease.verify(full, pair.getPublic());
    String meta =
        "{\"tag_name\":\"v0.14.0\",\"draft\":false,\"prerelease\":false,\"assets\":[{\"id\":23456,\"size\":4,\"digest\":\"sha256:"
            + hash
            + "\",\"name\":\"SportDeck-0.14.0.apk\",\"state\":\"uploaded\"}]}";
    count +=
        new TransferScenarios()
            .run(
                r,
                bytes,
                sign(body),
                data2 -> AppRelease.verify(data2, pair.getPublic()),
                meta.getBytes(StandardCharsets.UTF_8),
                bigger,
                large);
    probe();
    transfer(r);
    navigation(r);
    return count;
  }

  private void channels(byte[] signed, byte[] old, String hash) throws Exception {
    String sha = "1234567890123456789012345678901234567890";
    String slug = "Example/SportDeck";
    JSONObject apk =
        new JSONObject()
            .put("name", "SportDeck-0.14.0.apk")
            .put("state", "uploaded")
            .put("id", 23456)
            .put("size", 4)
            .put("digest", "sha256:" + hash);
    JSONObject published =
        new JSONObject()
            .put("draft", false)
            .put("prerelease", false)
            .put("tag_name", "v0.14.0")
            .put("assets", new JSONArray().put(apk));
    String metadata = published.toString();
    UpdateChannel channel = UpdateChannel.parse(metadata.getBytes(StandardCharsets.UTF_8));
    AppRelease current = AppRelease.verify(signed, pair.getPublic());
    check(channel.matches(current), "published asset matches the signed release");
    for (String other :
        new String[] {
          metadata.replace("23456", "34567"),
          metadata.replace(hash, String.join("", Collections.nCopies(64, "0"))),
          metadata.replace("\"size\":4", "\"size\":8")
        })
      check(
          !UpdateChannel.parse(other.getBytes(StandardCharsets.UTF_8)).matches(current),
          "reject stale asset metadata");
    for (String invalid :
        new String[] {
          "{}",
          metadata.replace("false", "true"),
          metadata.replace("uploaded", "missing"),
          metadata.replace(".apk", ".zip"),
          metadata.replace("sha256:", "md5:"),
          published.put("assets", new JSONArray().put(apk).put(apk)).toString()
        }) {
      try {
        UpdateChannel.parse(invalid.getBytes(StandardCharsets.UTF_8));
        throw new AssertionError("invalid release metadata");
      } catch (UpdateFeed.Invalid expected) {
        count++;
      }
    }
    String reference =
        new JSONObject()
            .put("ref", "refs/heads/app-updates")
            .put("url", "https://api.github.com/repos/" + slug + "/git/refs/heads/app-updates")
            .put("object", new JSONObject().put("type", "commit").put("sha", sha))
            .toString();
    for (String invalid :
        new String[] {
          reference.replace(sha, "main"),
          reference.replace("commit", "tag"),
          reference.replace("app-updates", "another"),
          reference.replace("api.github.com", "api.github.com.invalid"),
          reference.replace(slug, "../SportDeck")
        }) {
      try {
        new UpdateChannel.Snapshot(invalid.getBytes(StandardCharsets.UTF_8));
        throw new AssertionError("invalid update reference");
      } catch (UpdateFeed.Invalid expected) {
        count++;
      }
    }
    byte[] ref = reference.getBytes(StandardCharsets.UTF_8);
    String[] urls = new UpdateChannel.Snapshot(ref).mirrors();
    check(
        urls[0].equals("https://cdn.jsdelivr.net/gh/" + slug + "@" + sha + "/stable-v1.txt")
            && urls[1].equals(
                "https://raw.githubusercontent.com/" + slug + "/" + sha + "/stable-v1.txt")
            && UpdateFeed.allowed(new URL(urls[0]))
            && UpdateFeed.allowed(new URL(urls[1])),
        "both mirrors use the same immutable revision");
    Map<String, byte[]> replies = new HashMap<>();
    List<String> requests = new ArrayList<>();
    UpdateChannel.Reader reader =
        (url, accept) -> {
          requests.add(url);
          if (!replies.containsKey(url)) throw new IOException("timeout");
          return replies.get(url);
        };
    UpdateChannel.Verifier verifier = bytes -> AppRelease.verify(bytes, pair.getPublic());
    replies.put(UpdateFeed.MANIFEST, signed);
    check(channel.resolve(reader, verifier).code == 40 && requests.size() == 1, "fresh primary");
    replies.put(UpdateFeed.MANIFEST, old);
    replies.put(UpdateChannel.REF, ref);
    replies.put(urls[0], signed);
    check(channel.resolve(reader, verifier).name.equals("0.14.0"), "retry a stale primary");
    replies.remove(UpdateFeed.MANIFEST);
    replies.put(urls[0], old);
    replies.put(urls[1], signed);
    check(channel.resolve(reader, verifier).name.equals("0.14.0"), "skip an older signed mirror");
    replies.put(urls[0], new byte[] {0});
    requests.clear();
    try {
      channel.resolve(reader, verifier);
      throw new AssertionError("invalid signature");
    } catch (UpdateFeed.Invalid expected) {
      check(!requests.contains(urls[1]), "never bypass an invalid signature");
    }
    replies.put(urls[0], old);
    replies.remove(urls[1]);
    for (boolean missingRef : new boolean[] {false, true}) {
      if (missingRef) {
        replies.put(UpdateFeed.MANIFEST, old);
        replies.remove(UpdateChannel.REF);
      }
      try {
        channel.resolve(reader, verifier);
        throw new AssertionError("old descriptor cannot confirm a current install");
      } catch (UpdateChannel.Pending expected) {
        count++;
      }
    }
    replies.clear();
    try {
      channel.resolve(reader, verifier);
      throw new AssertionError("offline");
    } catch (IOException expected) {
      check(
          !(expected instanceof UpdateChannel.Pending) && !(expected instanceof UpdateFeed.Invalid),
          "network failure stays distinct from a pending release");
    }
  }

  private void probe() throws Exception {
    String path = "/gh/fixture@app-updates/stable-v1.txt";
    String result =
        new JSONObject()
            .put("status", "finished")
            .put(
                "paths",
                new JSONObject()
                    .put(
                        path,
                        new JSONObject()
                            .put("throttled", false)
                            .put("providers", new JSONObject().put("A", true))))
            .toString();
    check(UpdateProbe.accepted(result.getBytes(StandardCharsets.UTF_8), path), "purge response");
    for (String value :
        new String[] {
          result.replace("finished", "waiting"),
          result.replace("false", "true"),
          result.replace("true", "false")
        }) {
      check(
          !UpdateProbe.accepted(value.getBytes(StandardCharsets.UTF_8), path),
          "pending, throttled or partial purge");
    }
    Map<String, UpdateProbe.Check> routes = new LinkedHashMap<>();
    routes.put(
        "unavailable",
        () -> {
          throw new IOException();
        });
    routes.put("stale", () -> UpdateProbe.compare(bytes, new byte[] {9}));
    routes.put("current", () -> UpdateProbe.compare(bytes, bytes.clone()));
    check(
        UpdateProbe.check(routes, line -> {})
            .equals(new HashSet<>(Arrays.asList("unavailable", "stale"))),
        "probe every route independently even when the purge was accepted");
    routes.put("old version", () -> "different signed descriptor 0.13.0");
    for (Map.Entry<String, UpdateProbe.Check> sample : routes.entrySet()) {
      List<String> lines = new ArrayList<>();
      UpdateProbe.checkLegacyFastly(sample.getValue(), lines::add);
      boolean fresh = sample.getKey().equals("current");
      check(
          lines.size() == 1
              && lines.get(0).contains("fastly.jsdelivr.net")
              && lines.get(0).startsWith("::warning::") == !fresh,
          "legacy Fastly status: " + sample.getKey());
      Set<String> failed =
          UpdateProbe.check(
              Collections.singletonMap("cdn.jsdelivr.net branch", sample.getValue()), line -> {});
      check(failed.isEmpty() == fresh, "required mirror status: " + sample.getKey());
    }
  }

  private void transfer(AppRelease r) throws Exception {
    UpdateFeed job = new UpdateFeed();
    List<Integer> progress = new ArrayList<>();
    ByteArrayOutputStream dest = new ByteArrayOutputStream();
    job.copy(new ByteArrayInputStream(bytes), dest, r.bytes, r.sha256, progress::add);
    check(
        Arrays.equals(dest.toByteArray(), bytes) && progress.equals(Collections.singletonList(100)),
        "complete transfer");
    for (byte[] bad : new byte[][] {{1, 2}, {1, 2, 4, 3}, {1, 2, 3, 4, 5}}) {
      try {
        job.copy(new ByteArrayInputStream(bad), dest, r.bytes, r.sha256, null);
        throw new AssertionError("invalid package");
      } catch (UpdateFeed.Invalid expected) {
        count++;
      }
    }
    job.cancel();
    try {
      job.copy(new ByteArrayInputStream(bytes), dest, r.bytes, r.sha256, null);
      throw new AssertionError("cancel");
    } catch (InterruptedIOException expected) {
      count++;
    }
  }

  private void navigation(AppRelease r) throws Exception {
    UpdateState state = new UpdateState();
    for (int code = 39; code <= 41; code++) {
      state.leave();
      state.press();
      state.checked(state.generation(), r, pkg, code, 34);
      check(
          state.phase() == (code == 39 ? AVAILABLE : code == 40 ? CURRENT : AHEAD),
          "version ordering");
    }
    state.press();
    state.checked(state.generation(), r, pkg, 40, 34, false);
    check(state.phase() == SNAPSHOT, "cached signed copy cannot declare current");
    state.press();
    state.checked(state.generation(), r, pkg, 39, 22);
    check(state.phase() == INCOMPATIBLE, "min SDK");
    state.press();
    state.checked(state.generation(), r, pkg + ".debug", 39, 34);
    check(state.phase() == INVALID, "another app");
    for (boolean english : new boolean[] {false, true})
      for (int theme : new int[] {1, 2}) {
        Deck d = new Deck(new Boards());
        d.english = english;
        d.appearance = theme;
        d.reduceMotion = true;
        d.about.installed("0.13.0-very-long-local-development-version");
        d.about.open();
        for (int i = 1; i < About.TOPICS.length; i++) d.input(DOWN, 0);
        UpdateState u = d.about.update;
        check(u.phase() == IDLE, "no automatic check");
        d.input(OK, 0);
        int stale = u.generation();
        d.input(BACK, 0);
        check(u.phase() == CANCELLED && d.about.isOpen(), "Back cancels first");
        d.input(OK, 0);
        u.checked(stale, r, pkg, 39, 34);
        check(u.phase() == CHECKING, "late check ignored");
        u.checked(u.generation(), r, pkg, 39, 34);
        check(
            u.phase() == AVAILABLE && u.command(d).equals(english ? "Download & install" : "下载并安装"),
            "offer");
        d.input(OK, 0);
        int request = u.generation();
        u.percent(request, 64);
        u.percent(request, 12);
        check(u.phase() == DOWNLOADING && u.progress() == 64, "monotonic progress");
        u.transfer(request, 64, 32000, 125, true, 445831);
        check(
            u.detail(d).contains("436 KiB") && u.detail(d).contains(english ? "Delta" : "增量"),
            "actual patch size, not installed bytes");
        DesktopSurface surface = new DesktopSurface();
        try {
          for (UpdateState.Phase phase : UpdateState.Phase.values()) {
            u.set(request, phase);
            surface.labels.clear();
            new DeckPainter(surface, d, 0).draw();
            surface.textBounds.check(153, 973);
            check(
                surface.focusCount == 1 && surface.labels.contains(u.title(d)),
                "update view " + phase);
            check(AboutContent.current(d).spoken().contains(u.detail(d)), "update speech");
            if (phase == CURRENT || phase == AHEAD) {
              String value = d.tr("公开版 ", "Public release ") + r.name;
              check(
                  u.detail(d).equals(value) && surface.labels.contains(value),
                  "public version name");
              check(!AboutContent.current(d).spoken().contains("(40)"), "no spoken build code");
            }
          }
        } finally {
          surface.g.dispose();
        }
        for (UpdateState.Phase phase : new UpdateState.Phase[] {INSTALLING, APPLYING}) {
          u.set(request, phase);
          d.input(OK, 0);
          d.input(RIGHT, 0);
          check(
              u.installing() && u.generation() == request && !u.busy() && u.command(d).isEmpty(),
              "system owns committed install");
        }
        u.set(request, DOWNLOADING);
        d.input(OK, 0);
        check(u.detail(d).contains("436 KiB"), "paused delta keeps its own size");
        u.set(request, INSTALLING);
        check(u.phase() == PAUSED && u.progress() == 64, "pause blocks late install");
        d.input(OK, 0);
        int old = u.generation();
        d.input(UP, 0);
        u.checked(old, r, pkg, 39, 34);
        check(u.phase() == IDLE, "leave cancels");
        d.input(DOWN, 0);
        d.input(RIGHT, 0);
        check(u.phase() == LISTENING, "manual LAN only");
        int token = u.generation();
        d.input(BACK, 0);
        u.receiving(token, r);
        check(u.phase() == CANCELLED, "Back disarms LAN");
        u.isolated = true;
        d.input(RIGHT, 0);
        d.input(OK, 0);
        check(u.phase() == CANCELLED, "beta has no receiver");
      }
  }
}
