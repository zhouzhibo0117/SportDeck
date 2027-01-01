package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;
import org.json.*;

/** Offline, synthetic schedule and channel rows. No provider playback links or match recordings. */
final class VideoScenarios {
  private int count;
  private final long start = Dates.parse("2026-12-19T17:30Z");
  private final long now = start + 600000;
  private final String page = "http://" + LiveSources.MATCH_HOST + "/play/steam12345.html";

  private void check(boolean ok, String label) {
    if (!ok) throw new AssertionError(label);
    count++;
  }

  private Match.Team team(String id, String zh) {
    return team(id, zh, 1);
  }

  private Match.Team team(String id, String zh, int score) {
    return new Match.Team(
        id,
        zh.equals("利物浦") ? "Liverpool" : "Tottenham Hotspur",
        zh,
        "",
        "FC",
        "",
        "",
        0xff204263,
        score,
        -1,
        Collections.emptyList(),
        Collections.emptyMap());
  }

  private Match game(League league, Match.State state, Match.Team home, Match.Team away) {
    return new Match(
        league,
        "synthetic",
        start,
        state,
        "",
        "10'",
        1,
        home,
        away,
        "An unusually long stadium name",
        "",
        "");
  }

  private JSONArray row(String competition, String home, String away) {
    return new JSONArray()
        .put(competition)
        .put("12-20 01:30")
        .put(home)
        .put(away)
        .put("10'")
        .put(page);
  }

  private void intervalRows(Match football) throws Exception {
    Match pelicans = game(League.NBA, Match.State.LIVE, team("3", "新奥尔良鹈鹕", 69), team("13", "洛杉矶湖人", 59));
    Match thunder = game(League.NBA, Match.State.LIVE, team("25", "俄克拉荷马城雷霆"), team("14", "迈阿密热火"));
    JSONArray first = row("NBA", "鹈鹕", "湖人").put(4, "第二节完");
    JSONArray second = row("NBA", "雷霆", "热火").put(4, "第二节完");
    JSONArray rows = new JSONArray().put(second).put(first);
    check(LiveSources.find(pelicans, rows) != null, "Pelicans vs Lakers at halftime");
    check(LiveSources.find(thunder, rows) != null, "Thunder vs Heat at the same kickoff");
    check(LiveSources.find(pelicans, rows.put(first)) == null, "Duplicate halftime listings");
    check(
        LiveSources.find(game(League.NBA, Match.State.FINAL, pelicans.home, pelicans.away),
                new JSONArray().put(first))
            == null,
        "An old halftime listing cannot open a finished event");
    for (String state : new String[] {"第一节完", "第 2 节完", "第三节结束", "中场休息"})
      check(LiveSources.find(pelicans, new JSONArray().put(first.put(4, state))) != null,
          "NBA break " + state);
    for (String state : new String[] {"第四节完", "加时完", "加时赛结束"})
      check(LiveSources.find(thunder, new JSONArray().put(second.put(4, state))) != null,
          "Tied game awaiting overtime " + state);
    for (String state : new String[] {"上半场完", "上半场结束", "加时上半场完"})
      check(LiveSources.find(football, new JSONArray().put(row("英超", "利物浦", "热刺").put(4, state))) != null,
          "Football break " + state);
    for (String state : new String[] {"第四节完", "加时完", "加时赛结束", "上半场完", "第二节完场", "第二节完 中断",
        "第二节完延期", "第二节完待定", "取消", "完场", "全场结束", "终场", "未开始", "   "})
      check(LiveSources.find(pelicans, new JSONArray().put(first.put(4, state))) == null,
          "Inactive or ambiguous NBA listing " + state);
    for (String state : new String[] {"第二节完", "下半场完", "比赛结束", "上半场完取消"})
      check(LiveSources.find(football, new JSONArray().put(row("英超", "利物浦", "热刺").put(4, state))) == null,
          "Inactive or ambiguous football listing " + state);
  }

  int run(DesktopSurface canvas) throws Exception {
    check(VideoSelection.steady(3600, 16155 - 12688), "HLS clock after a nonzero first timestamp");
    check(!VideoSelection.steady(250, 250), "one frame is not stable playback");
    check(!VideoSelection.steady(5500, 779), "starved stream keeps the whole connection");
    check(!VideoSelection.steady(4000, 10000), "discontinuous clock is not stable playback");
    check(VideoSelection.steady(3800, 3500), "moving feed permits the quality check");
    count += new PlaylistScenarios().run();
    count += new PlaybackScenarios().run(canvas);
    count += new RuleScenarios().run(canvas);
    Match game = game(League.PREMIER, Match.State.LIVE, team("364", "利物浦"), team("367", "托特纳姆热刺"));
    intervalRows(game);
    JSONArray row = row("英超", "利物浦", "热刺");
    JSONArray schedule = new JSONArray().put(JSONObject.NULL).put(row);
    check(LiveSources.hasListings(schedule), "Valid schedule structure");
    check(
        !LiveSources.hasListings(
            new JSONArray().put(row("Cup", "A", "B").put(5, "https://www.example.org/"))),
        "Reject a page with unrelated links");
    LiveSources.Game listing = LiveSources.find(game, schedule);
    check(
        listing != null && listing.page.startsWith("https://") && listing.key.equals(game.key),
        "UTC to China kickoff and team alias");
    check(listing.matches("1-英超-12-20 01:30-利物浦-热刺 - 直播"), "Listing title");
    check(!listing.matches("1-英超-12-20 01:30-热刺-利物浦 - 直播"), "Reversed listing");
    check(LiveSources.find(game, new JSONArray().put(row).put(row)) == null, "Ambiguous pair");
    check(
        LiveSources.find(game, new JSONArray().put(row("英超", "热刺", "利物浦"))) == null,
        "Home and away matter");
    check(
        LiveSources.find(game, new JSONArray().put(row("英联杯", "利物浦", "热刺"))) == null,
        "Wrong competition");
    check(
        LiveSources.find(game, new JSONArray().put(row("英超", "利物浦", "热刺").put(1, "12-20 01:35")))
            == null,
        "Wrong kickoff");
    for (String state : new String[] {"未", "完", "延期", "取消", ""})
      check(
          LiveSources.find(game, new JSONArray().put(row("英超", "利物浦", "热刺").put(4, state))) == null,
          "Inactive row");
    for (String address :
        new String[] {
          page + "?q=1",
          page + "#anchor",
          page.replace(".com/", ".com.example/"),
          "javascript:void(0)",
          "file:///video"
        }) {
      check(
          LiveSources.find(game, new JSONArray().put(row("英超", "利物浦", "热刺").put(5, address)))
              == null,
          "Invalid listing page");
    }
    for (Match.State state : Match.State.values())
      if (state != Match.State.LIVE)
        check(
            LiveSources.find(game(League.PREMIER, state, game.home, game.away), schedule) == null,
            "Non-live score");
    Match nba = game(League.NBA, Match.State.LIVE, team("7", "丹佛掘金"), team("13", "洛杉矶湖人"));
    check(
        LiveSources.find(nba, new JSONArray().put(row("NBA", "掘金", "湖人").put(4, "第二节"))) != null,
        "NBA short names");
    check(
        LiveSources.find(nba, new JSONArray().put(row("NBA", "掘金", "快船"))) == null,
        "Other LA team");
    LiveRules custom =
        LiveRules.parse(
            "sportdeck-v1 1 1800000000 1800000400\nalias nba/13 洛杉矶湖人队\nalias nba/13 洛杉矶快船\n",
            1800000000000L);
    Catalog names = new TestData().names;
    LiveSources.Game bound =
        LiveSources.find(nba, new JSONArray().put(row("NBA", "掘金", "洛杉矶湖人队")), custom, names);
    check(
        bound != null && bound.rules == custom,
        "Manual switching keeps the original rule snapshot");
    check(
        LiveSources.find(nba, new JSONArray().put(row("NBA", "掘金", "洛杉矶快船")), custom, names)
            == null,
        "New alias cannot take over another team's full name");
    List<String> labels =
        LiveSources.labels(
            new JSONArray(
                Arrays.asList(
                    "主播解说①",
                    "高清直播⑨",
                    "主播中文高清④",
                    "中文高清 M⑤",
                    "中文高清⑥",
                    "中文高清⑦",
                    "高清直播⑧",
                    "中文高清⑧ 主播",
                    "VIP中文高清",
                    "中文高清 M⑤广告")));
    check(
        labels.equals(Arrays.asList("中文高清⑥", "中文高清⑦", "中文高清M⑤", "高清直播⑨", "高清直播⑧")),
        "Commentary allowlist and preferred order");
    check(
        LiveSources.labels(new JSONArray(Arrays.asList("中文高清①", " 中文高清 ①", "主播解说"))).isEmpty(),
        "Ambiguous labels");
    check(
        LiveSources.labels(new JSONArray(Arrays.asList("高清直播1080P①", "中文高清②", "中文高清1080P③")))
            .get(0)
            .equals("中文高清1080P③"),
        "Chinese full HD");
    check(LiveSources.display("中文高清⑥", true).equals("Chinese HD ⑥"), "Bilingual picker");
    check(
        LiveSources.labels(
                new JSONArray(
                    Arrays.asList(
                        "中文高清 Q ⑤", "中文高清 M⑥", "高清直播⑦", "主播中文高清 Q ④", "中文高清 VIP", "中文高清 QQ①")))
            .equals(Arrays.asList("中文高清Q⑤", "中文高清M⑥", "高清直播⑦")),
        "Numbered Q and M commentary feeds exclude presenter and unknown labels");
    String media = "https://demo.njscwh.com/example.m3u8";
    check(LiveSources.playlist(media), "Supported HTTPS playlist");
    for (String invalid :
        new String[] {
          media.replace("https:", "http:"),
          media + "#test",
          media.replace(".com/", ".com.example/"),
          media.replace(".com/", ".com:444/"),
          media.replace("demo.", "demo@"),
          media.replace("m3u8", "mpd"),
          "https://localhost/live.m3u8"
        }) check(!LiveSources.playlist(invalid), "Reject wrong host, port or protocol");
    String manifest = "#EXTM3U\n#EXTINF:2,\nexample.ts\n";
    check(LivePlaylist.parse(media, manifest) != null, "Live playlist");
    for (String invalid :
        new String[] {
          "<html>",
          manifest + "#EXT-X-ENDLIST",
          "#EXTM3U",
          manifest + "#EXT-X-KEY:METHOD=AES-128",
          manifest + "#EXT-X-SESSION-KEY:"
        })
      check(
          LivePlaylist.parse(media, invalid) == null, "No web fallback, VOD or protected playback");
    LiveTuning one = new LiveTuning(1);
    check(one.neighbour(0, now) == -1, "Single source never warms itself");
    LiveTuning tuning = new LiveTuning(labels.size());
    tuning.remember(0, media, now);
    check(tuning.neighbour(0, now) == 1, "Only the next feed is considered");
    int first = tuning.begin(1);
    check(tuning.active(first) && tuning.loading(1), "OK can adopt a pending lookup");
    int second = tuning.begin(2);
    check(
        !tuning.finish(first) && tuning.active(second),
        "A late hover cannot switch a newer selection");
    check(tuning.finish(second) && !tuning.finish(second), "A lookup completes once");
    tuning.remember(1, media, now);
    check(tuning.neighbour(0, now) == -1, "Do not fetch a cached neighbour");
    check(
        media.equals(tuning.get(0, now + LiveTuning.TTL - 1))
            && tuning.get(0, now + LiveTuning.TTL) == null,
        "Expire URLs on the deadline");
    int closed = tuning.begin(3);
    tuning.clear();
    check(
        !tuning.finish(closed) && tuning.get(1, now) == null,
        "Closing the player revokes pending work and clears its URLs");
    check(tuning.neighbour(labels.size() - 1, now) == labels.size() - 2, "Last row looks back one");
    tuning.remember(2, media, now);
    tuning.invalidate(2);
    check(tuning.get(2, now) == null, "Discard an unusable playlist");
    VideoSelection cooldown = new VideoSelection(labels);
    LiveTuning choices = new LiveTuning(labels.size());
    cooldown.missing(1, now);
    long retry = now + LiveTuning.TTL;
    check(!cooldown.canSelect(1, 0, retry - 1), "OK cannot start a known missing feed");
    check(cooldown.canSelect(0, 0, now), "Keep the current player during a failed lookup");
    check(cooldown.canSelect(2, 0, now), "A missing feed does not block its neighbour");
    check(cooldown.canSelect(1, 0, retry), "OK retries at the exact deadline");
    check(
        cooldown.rowStatus(choices, 1, 0, false, true, retry - 1, true).equals("1s to retry"),
        "Round the last fraction of a second up");
    check(
        cooldown.rowStatus(choices, 1, 0, false, false, retry, true).equals("可重试"),
        "Retry label when the timer clears");
    choices.remember(1, media, retry);
    check(
        cooldown.rowStatus(choices, 1, 0, false, true, retry, true).equals("Available")
            && cooldown.quality(1).isEmpty(),
        "Playlist validation never implies a measured resolution");
    check(
        cooldown.rowStatus(choices, 2, 0, false, false, retry, false).isEmpty(),
        "Unchecked and verified feeds have different labels");
    VideoSelection auto = new VideoSelection(labels);
    check(auto.quality(0).isEmpty(), "No inferred resolution");
    auto.measured(0, 1280, 720);
    check(auto.prepared(0, true) == 1, "Try another Chinese line at 720p");
    auto.measured(1, 1920, 1080);
    check(
        auto.prepared(1, true) == 1 && auto.quality(1).equals("1920 × 1080"),
        "Stop at measured Full HD");
    check(auto.better(1, 0) && !auto.better(0, 1), "Upgrade only on a measured improvement");
    auto.measured(3, 3840, 2160);
    check(!auto.better(3, 0), "An unspecified feed cannot displace Chinese commentary");
    check(!auto.better(2, 0), "Unknown dimensions do not trigger a switch");
    VideoSelection lost = new VideoSelection(labels);
    lost.measured(0, 1280, 720);
    lost.prepared(0, true);
    check(lost.failed(0, true) == 1, "Do not retry the same failed player");
    check(
        LiveSources.playlist("https://demo.njyg56.com/example.m3u8"),
        "Alternate approved media origin");
    VideoSelection fallback = new VideoSelection(labels);
    fallback.measured(0, 1280, 720);
    check(
        fallback.prepared(0, true) == 1 && fallback.failed(1, false) == 0,
        "Return to a known good signal");
    VideoSelection best = new VideoSelection(labels);
    best.measured(0, 1280, 720);
    best.measured(1, 854, 480);
    best.measured(2, 960, 540);
    check(
        best.prepared(0, true) == 1 && best.prepared(1, true) == 2 && best.prepared(2, true) == 0,
        "Prefer best Chinese over unlabelled video");
    auto.manual();
    check(
        auto.prepared(0, true) == 0 && auto.failed(0, true) == -1, "Manual choice stays selected");
    for (boolean english : new boolean[] {false, true})
      for (int theme : new int[] {1, 2}) {
        Boards boards = new Boards();
        boards.replace(game.league, Collections.singletonList(game), now);
        homeActions(canvas, boards, game, english, theme);
        Deck d = new Deck(boards);
        d.english = english;
        d.appearance = theme;
        d.reduceMotion = true;
        d.reconcile(now);
        d.input(RIGHT, now);
        check(d.action == 1, "No focus stop before discovery");
        d.input(LEFT, now);
        d.video.available(game.key);
        d.input(RIGHT, now);
        check(d.action == Deck.WATCH, "Watch focus");
        String watch = english ? "Watch live" : "看直播";
        new DeckPainter(canvas, d, now).draw();
        check(canvas.pulses.count() == 0, "Respect reduced motion");
        d.reduceMotion = false;
        new DeckPainter(canvas, d, now).draw();
        check(canvas.pulses.count() == 2, "Live time and watch marks");
        d.menu.start(Icon.GRID, "Test");
        d.menu.add("Single action", () -> {});
        new DeckPainter(canvas, d, now).draw();
        check(
            canvas.focusCount == 1 && canvas.pulses.count() == 0,
            "only the menu owns focus and live marks stay below it");
        d.menu.close();
        new DeckPainter(canvas, d, now).draw();
        check(canvas.pulses.count() == 2, "dismissal restores the live layer");
        canvas.pulses.draw(canvas, LivePulse.PERIOD_MS / 2);
        check(
            LivePulse.intensity(0) == 0
                && LivePulse.intensity(LivePulse.PERIOD_MS / 2) == 1
                && LivePulse.intensity(LivePulse.PERIOD_MS) == 0,
            "Consistent breathing period");
        new DeckPainter(canvas, d, now + 46000).draw();
        check(canvas.pulses.count() == 0, "Stale live data stays still");
        d.effects = 2;
        new DeckPainter(canvas, d, now).draw();
        check(canvas.pulses.count() == 0, "Solid appearance stays still");
        d.effects = 0;
        d.reduceMotion = true;
        canvas.labels.clear();
        new DeckPainter(canvas, d, now).draw();
        check(
            canvas.labels.contains(watch) && FocusLabels.focusLabel(d).equals(watch),
            "Watch action + spoken label");
        d.input(OK, now);
        check(d.video.consume(game.key) && !d.video.consume(game.key), "One action per press");
        d.video.available("");
        d.video.available(game.key);
        check(d.action == Deck.WATCH, "Return from playback restores focus");
        d.input(RIGHT, now);
        check(d.action == 1, "Follow remains accessible");
        d.input(LEFT, now);
        d.input(LEFT, now);
        d.input(OK, now);
        d.input(UP, now);
        d.input(RIGHT, now);
        d.input(RIGHT, now);
        check(d.page == Deck.Page.DETAIL && d.tools && d.col == Deck.WATCH_TOOL, "Detail action");
        canvas.labels.clear();
        new DeckPainter(canvas, d, now).draw();
        check(
            canvas.labels.contains(watch) && FocusLabels.focusLabel(d).equals(watch),
            "Detail watch label");
        d.input(OK, now);
        check(d.video.consume(game.key), "Detail playback request");
        d.video.available("");
        d.input(LEFT, now);
        d.video.available(game.key);
        check(d.col == 1, "Do not steal focus after another key");
        d.input(RIGHT, now);
        d.input(RIGHT, now);
        d.input(RIGHT, now);
        d.input(RIGHT, now);
        d.input(RIGHT, now);
        check(
            d.col == Deck.DEFAULT_TOOL
                && FocusLabels.focusLabel(d).contains(english ? "Default tab" : "默认页"),
            "Default tab control follows Match center");
        d.input(RIGHT, now);
        check(d.col == 0, "Detail toolbar wraps to Back");
        d.input(LEFT, now);
        d.input(LEFT, now);
        d.input(LEFT, now);
        d.input(LEFT, now);
        check(d.col == Deck.WATCH_TOOL, "Reverse order");
        d.input(OK, now + 50000);
        check(!d.video.consume(game.key) && !d.video.watchable(game, now + 50000), "Stale board");
        d.video.available("");
        check(d.col == 2, "Removal moves focus off a missing tool");
        d.input(BACK, now);
        check(d.page == Deck.Page.HOME, "Back returns to score");
        d.mode = 1;
        check(d.video.target(now) == null, "No background web load for a score wall");
        d.mode = 2;
        d.video.available(game.key);
        d.action = 2;
        d.input(RIGHT, now);
        check(d.action != Deck.WATCH, "Director wrap skips phantom action");
      }
    return count;
  }

  private void homeActions(
      DesktopSurface canvas, Boards boards, Match game, boolean english, int theme) {
    for (int mode : new int[] {0, 2}) {
      Deck d = new Deck(boards);
      d.mode = mode;
      d.english = english;
      d.appearance = theme;
      d.reduceMotion = theme == 1;
      d.reconcile(now);
      actionRow(canvas, d, game, now, false);
      d.video.available("another event");
      actionRow(canvas, d, game, now + 5000, false);
      d.focusHero(0);
      d.input(RIGHT, now);
      d.video.available(game.key);
      check(d.action == 1, "late offer keeps Star focused");
      actionRow(canvas, d, game, now, true);
      d.focusHero(1);
      d.input(LEFT, now);
      check(d.action == Deck.WATCH, "ready offer reachable from Star");
      d.video.available("");
      d.input(OK, now);
      check(d.page == Deck.Page.HOME && !d.video.consume(game.key), "expired offer consumes OK");
      actionRow(canvas, d, game, now, false);
      d.video.available(game.key);
      actionRow(canvas, d, game, now + 50000, false);
    }
  }

  private void actionRow(DesktopSurface surface, Deck d, Match game, long at, boolean ready) {
    List<SpokenControls.Item> buttons = new ArrayList<>();
    for (SpokenControls.Item item : new SpokenControls(d, at).items)
      if (item.identity.startsWith(game.key + "/")) buttons.add(item);
    List<String> expected = new ArrayList<>();
    expected.add("open");
    if (ready) expected.add("watch");
    expected.add("star");
    if (d.auto()) expected.add("rotation");
    check(buttons.size() == expected.size(), "only visible Home actions");
    int left = buttons.get(0).x, end = left;
    for (int i = 0; i < buttons.size(); i++) {
      SpokenControls.Item item = buttons.get(i);
      check(item.identity.equals(game.key + "/" + expected.get(i)), "Home action order");
      if (i > 0) check(item.x - end == 18, "no reserved space for a missing feed");
      end = item.x + item.w;
      item.focus.run();
      surface.labels.clear();
      new DeckPainter(surface, d, at).draw();
      check(surface.labels.contains(d.tr("看直播", "Watch live")) == ready, "feed visibility");
      check(
          surface.focusCount == 1
              && surface.focusBounds.x == item.x - 6
              && surface.focusBounds.y == item.y - 6
              && surface.focusBounds.width == item.w + 12
              && surface.focusBounds.height == item.h + 12,
          "painted focus matches spoken control " + item.identity);
    }
    check(left + end == 1920, "center the visible row");
  }
}
