package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.StreamCheck.Status.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.json.JSONArray;

/** Tests sign fixtures with ephemeral keys. */
final class RuleScenarios {
  private static final long NOW = 1800000000000L;
  private static final String DATA =
      "label 普通话高清 2\n"
          + "label 中文高清M 1\n"
          + "label 高清直播Q 0\n"
          + "channel 中文原画B 3 Chinese_Original\n"
          + "alias soccer/367 托特纳姆\n"
          + "selector sub_channel channels-v2\n"
          + "selector play selected\n"
          + "selector lab_events cup\n"
          + "root edge.example.org\n"
          + "cdn child.example.org\n";
  private int count;
  private KeyPair pair;

  private void check(boolean ok, String label) {
    if (!ok) throw new AssertionError(label);
    count++;
  }

  private byte[] sign(String body) throws Exception {
    Signature signer = Signature.getInstance("SHA256withRSA");
    signer.initSign(pair.getPrivate());
    signer.update(body.getBytes(StandardCharsets.UTF_8));
    return (RuleFile.hex(signer.sign()) + "\n" + body).getBytes(StandardCharsets.UTF_8);
  }

  private String body(long v, long lifetime, String data) {
    return "sportdeck-v1 " + v + " 1800000000 " + (NOW / 1000 + lifetime) + "\n" + data;
  }

  private RuleFile file(long v, long lifetime, String data) throws Exception {
    return RuleFile.verify(sign(body(v, lifetime, data)), NOW, pair.getPublic());
  }

  int run(DesktopSurface canvas) throws Exception {
    KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
    generator.initialize(2048);
    pair = generator.generateKeyPair();
    RuleFile first = file(1, 86400, DATA);
    check(first != null, "Verify a signed package");
    byte[] bytes = RuleFile.decode(first.encoded);
    check(
        first.encoded.matches("[a-f0-9]+")
            && RuleFile.verify(bytes, NOW, pair.getPublic()).digest.equals(first.digest),
        "Signed bytes survive single-line storage");
    check(RuleFile.verify(bytes, NOW) == null, "Pinned production key rejects a test signature");
    check(RuleFile.verify(bytes, NOW - 301000, pair.getPublic()) == null, "Not issued yet");
    check(RuleFile.verify(bytes, NOW + 86400000, pair.getPublic()) == null, "Expired");
    bytes[bytes.length - 2] ^= 1;
    check(RuleFile.verify(bytes, NOW, pair.getPublic()) == null, "Modified payload");
    check(RuleFile.verify(new byte[RuleFile.LIMIT + 1], NOW) == null, "Bound envelope");
    check(file(1, LiveRules.MAX_AGE + 1, DATA) == null, "Bound validity");
    for (String bad :
        Arrays.asList(
            "root *.example.org",
            "root 127.0.0.1",
            "root user@demo.org",
            "cdn sample.njscwh.com",
            "cdn example.org:88",
            "cdn localhost",
            "root demo.local",
            "selector play .bad",
            "selector play x');go('",
            "selector script query",
            "channel 中文主播 1 Host",
            "channel 高清广告A 1 HD",
            "channel 中文VIP 0 Chinese",
            "channel 高清新线 1 Bad/URL",
            "alias nba/13 快船",
            "alias soccer/132 巴萨",
            "label 主播中文高清 0",
            "label 高清VIP 0",
            "label 广告 0",
            "label 中文高清 10",
            "label .* 0",
            "alias 13 球队",
            "alias nba/0 球队",
            "alias soccer/9 球 队",
            "cdn edge.example.org",
            "alias soccer/100 托特纳姆",
            "selector play duplicate",
            "label 普通话高清 9",
            "code eval",
            "",
            "root outside.org/stream")) {
      check(file(2, 100, DATA + bad + "\n") == null, "Reject entire invalid package: " + bad);
    }
    String project = "example/SportDeck";
    String repo = "{\"id\":1503335811,\"full_name\":\"" + project + "\"}";
    String mirrorPath = "/gh/" + project + "@live-rules/rules-v1.txt";
    byte[] metadata = repo.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    for (String invalid :
        Arrays.asList(
            "{}",
            "broken",
            repo.replace("1503335811", "12"),
            repo.replace("example", "../wrong"),
            repo.replace("SportDeck", "Other")))
      check(
          RuleFeed.mirrors(invalid.getBytes(java.nio.charset.StandardCharsets.UTF_8)).length == 0,
          "Invalid mirror route");
    List<String> calls = new ArrayList<>();
    RuleFeed bad =
        RuleFeed.read(
            address -> {
              calls.add(address);
              if (calls.size() == 1) throw new IOException();
              if (address.equals(RuleFeed.PROJECT)) return metadata;
              return bytes;
            },
            0,
            "",
            NOW);
    check(
        bad.rejected
            && calls.equals(
                Arrays.asList(
                    RuleFeed.GITHUB,
                    RuleFeed.PROJECT,
                    "https://cdn.jsdelivr.net" + mirrorPath,
                    "https://fastly.jsdelivr.net" + mirrorPath)),
        "Try fixed mirrors");
    RuleFeed offline = RuleFeed.read(address -> null, 0, "", NOW);
    check(!offline.rejected && offline.file == null, "Offline is distinct from invalid");
    VideoSelection picker = new VideoSelection(Arrays.asList("中文高清", "高清直播"));
    VideoSelection reordered =
        new VideoSelection(
            Arrays.asList("中文高清", "国语直播", "高清直播"),
            LiveRules.BUNDLED,
            new VideoSelection.Outage("高清直播", NOW - 30000));
    check(
        reordered.unavailable(2, NOW)
            && !reordered.unavailable(1, NOW)
            && !reordered.unavailable(2, NOW + 30000),
        "Carry one remaining cooldown across feed reordering without extending it");
    picker.missing(1, NOW);
    check(
        !picker.unavailable(0, NOW)
            && picker.unavailable(1, NOW + 59999)
            && !picker.unavailable(1, NOW + 60000),
        "Missing feed cooldown stays local to one choice and one minute");
    check(
        picker.nextChange(NOW) == NOW + 60000 && picker.nextChange(NOW + 60000) == Long.MAX_VALUE,
        "Refresh after cooldown");
    check(
        StreamCheck.validate(
                "https://demo.njyg56.com/live.m3u8",
                url -> {
                  throw new StreamCheck.Missing();
                })
            == MISSING,
        "Missing playlist is distinct from denial");
    check(
        "高清直播".equals(StreamCheck.fallback(MISSING, picker.labels, null)),
        "Missing first choice permits one alternate");
    policy(first);
    channels(first.rules);
    settings(first, canvas);
    return count;
  }

  private void policy(RuleFile file) throws Exception {
    RuleState state = new RuleState();
    check(state.due(NOW), "Initial automatic check");
    state.finish(file, false, NOW);
    check(
        !state.due(NOW + RuleState.INTERVAL - 1) && state.due(NOW + RuleState.INTERVAL),
        "Six hours");
    check(state.due(NOW - 1000), "Clock correction");
    state.discovery(false);
    state.discovery(false);
    state.discovery(true);
    state.discovery(false);
    state.discovery(false);
    check(!state.due(NOW + RuleState.COOLDOWN), "Success breaks a failure streak");
    state.discovery(false);
    check(
        !state.due(NOW + RuleState.COOLDOWN - 1) && state.due(NOW + RuleState.COOLDOWN),
        "Rate limit failure checks");
    state.finish(null, false, NOW);
    check(
        state.current == file && state.result == RuleState.Result.OFFLINE,
        "Offline keeps verified rules");
    state.finish(null, true, NOW);
    check(
        state.current == file && state.result == RuleState.Result.REJECTED,
        "Invalid keeps verified rules");
    RuleFile newer = file(2, 10, DATA);
    state.finish(newer, false, NOW);
    state.finish(file, false, NOW);
    check(
        state.current == newer
            && state.previous == file
            && state.result == RuleState.Result.REJECTED,
        "Reject a replay without overwriting the backup");
    Map<String, Object> values = new HashMap<>();
    values.put("current", 77);
    values.put("checked", false);
    values.put("version", 2L);
    values.put("auto", false);
    values.put("result", "bad");
    RuleState damaged = RuleState.load(values, NOW);
    check(
        !damaged.automatic
            && damaged.checked == 0
            && damaged.floor == 2
            && damaged.active() == LiveRules.BUNDLED
            && damaged.result == RuleState.Result.FALLBACK,
        "Wrong types cannot lock settings or discard the version floor");
    state.restore(null, file, false, NOW);
    check(state.current == file && state.floor == 2, "Corrupt latest copy uses verified backup");
    state.finish(newer, false, NOW);
    state.expire(NOW + 10000);
    check(state.current == file && state.result == RuleState.Result.FALLBACK, "Active expiry");
    state.expire(NOW + 86400000);
    check(state.active() == LiveRules.BUNDLED, "Expired backup uses bundled copy");
    state.reset();
    check(
        !state.due(NOW + RuleState.INTERVAL) && state.floor == 2,
        "Restore pauses automatic updates");
    state.finish(file(2, 10, "label 中文高清 1\n"), false, NOW);
    check(state.current == null, "Different bytes cannot reuse a revision after restore");
    state.finish(newer, false, NOW);
    check(state.current == newer && !state.automatic, "Explicit reinstall of identical revision");
    state.finish(newer, false, NOW);
    check(state.result == RuleState.Result.CURRENT, "Unchanged version");
  }

  private void channels(LiveRules rules) {
    check(
        rules.rank("中文原画B⑦") == 3
            && rules.rank("中文原画B⑦主播") == -1
            && new VideoSelection(Collections.singletonList("中文原画B⑦"), rules)
                .display(0, true)
                .equals("Chinese Original ⑦"),
        "Literal new family with an English title and a bounded numeric suffix");
    check(
        "Commentary".equals(LiveSources.display("解说", true)),
        "Standalone commentary stays legible");
    List<String> labels =
        LiveSources.labels(
            new JSONArray(
                Arrays.asList(
                    "普通话高清②",
                    "中文高清①",
                    "高清直播Q①",
                    "中文高清M③",
                    "主播普通话高清",
                    "普通话高清 VIP",
                    "中文高清1080P⑤",
                    "高清直播Q①广告")),
            rules);
    check(
        labels.equals(Arrays.asList("中文高清1080P⑤", "中文高清M③", "普通话高清②", "中文高清①", "高清直播Q①")),
        "Signed rank is subordinate to commentary and Full HD");
    check(
        LiveSources.chinese(labels.get(2))
            && LiveSources.display(labels.get(2), true).contains("Mandarin"),
        "Mandarin keeps the Chinese audio preference");
    check(
        rules.alias(false, "367", "托特纳姆") && !rules.alias(true, "367", "托特纳姆"),
        "Scoped team alias");
    check(
        ListingScripts.rows(rules).contains("value('.cup')")
            && ListingScripts.rows(LiveRules.BUNDLED).contains("value('.lab_events')"),
        "Isolated schedule selectors");
    check(
        ListingScripts.menu(rules).contains(".channels-v2 a")
            && ListingScripts.active(rules).contains("classList.contains('selected')"),
        "Menu and active selector");
    String root = "https://edge.example.org/feed.m3u8",
        child = "https://child.example.org/index.m3u8";
    String master = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=10\n" + child;
    String media = "#EXTM3U\n#EXTINF:2,\nchunk.ts";
    check(
        StreamCheck.validate(rules, root, address -> address.equals(root) ? master : media)
            == READY,
        "Trusted root can name the exact child and the child can use relative media");
    check(
        StreamCheck.validate(rules, child, address -> media) == UNAVAILABLE,
        "Child cannot start playback");
    check(StreamCheck.validate(root, address -> media) == UNAVAILABLE, "No global host changes");
    check(
        StreamCheck.validate(rules, root, address -> master.replace("child.", "other."))
            == UNAVAILABLE,
        "Sibling outside policy");
    check(
        StreamCheck.validate(
                rules, root, address -> media.replace("chunk", "https://child.example.org/chunk"))
            == UNAVAILABLE,
        "Root cannot load an unlisted child segment");
    for (String url :
        Arrays.asList(
            root.replace("https", "http"),
            root.replace("edge", "sub.edge"),
            root.replace("edge", "user@edge"),
            root.replace(".org/", ".org:443/"),
            root + "#frag"))
      check(!LiveSources.playlist(url, false, rules), "Keep transport and authority restrictions");
  }

  private void settings(RuleFile file, DesktopSurface canvas) throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    LiveSettings view = d.video.service;
    view.state.finish(file, false, NOW);
    for (Deck.Key key : Arrays.asList(MENU, DOWN, DOWN, DOWN, DOWN, OK)) d.input(key, data.now);
    check(view.open && ViewerOptions.at(d) == ViewerOptions.CHECK, "Remote enters Live TV");
    for (boolean english : new boolean[] {false, true}) {
      d.english = english;
      for (int theme : new int[] {1, 2}) {
        d.appearance = theme;
        d.reduceMotion = true;
        canvas.labels.clear();
        new DeckPainter(canvas, d, data.now).draw();
        check(
            canvas.labels.contains(view.version(d))
                && canvas.labels.contains(view.lastCheck(d))
                && FocusLabels.focusLabel(d).contains("v1"),
            "Bilingual version, date and spoken focus");
      }
    }
    d.input(OK, data.now);
    check(view.action == LiveSettings.Action.CHECK, "Manual update");
    d.input(DOWN, data.now);
    d.input(LEFT, data.now);
    d.input(OK, data.now);
    check(view.action == LiveSettings.Action.DISABLE, "Disable automatic updates");
    d.input(DOWN, data.now);
    d.input(OK, data.now);
    check(view.confirm && view.action != LiveSettings.Action.RESET, "Confirm restore");
    d.input(BACK, data.now);
    check(!view.confirm && view.open && d.row == 2, "Back cancels restore");
    d.input(OK, data.now);
    d.input(OK, data.now);
    check(view.action == LiveSettings.Action.RESET && !view.confirm, "Restore confirmed");
    d.input(MENU, data.now);
    check(
        !view.open && ViewerOptions.at(d) == ViewerOptions.SERVICE,
        "Return to invoking settings row");
    d.input(BACK, data.now);
    check(!ViewerOptions.active(d.page), "Return to original page");
  }
}
