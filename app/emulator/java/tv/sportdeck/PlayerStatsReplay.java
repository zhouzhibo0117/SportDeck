package tv.sportdeck;

import android.os.SystemClock;
import java.util.Collections;
import org.json.JSONArray;

/** Current-game and player pages in the same synthetic video window as the other controls. */
final class PlayerStatsReplay {
  private final PlayerOverlayReplay overlay;
  private final RemoteWalk w;
  private final PlayerHud hud;
  private final WatchSession session;
  private final boolean en;

  PlayerStatsReplay(
      PlayerOverlayReplay overlay, RemoteWalk w, PlayerHud hud, WatchSession session, boolean en) {
    this.overlay = overlay;
    this.w = w;
    this.hud = hud;
    this.session = session;
    this.en = en;
  }

  void run(String id) throws Exception {
    EspnFeed feed = new EspnFeed(session.names, null);
    Match basketball = feed.parse(League.NBA, TestData.bytes("nbaPrev")).get(0);
    Match soccer = feed.parse(League.BUNDESLIGA, TestData.bytes("ger.1")).get(0);
    PlayerMotion.Score original = session.current;
    JSONArray preferences = session.viewer.save();
    try {
      for (Match game : new Match[] {basketball, soccer}) {
        String name = id + (game.nba() ? "-nba" : "-football");
        Match.Detail detail =
            new SummaryParser(session.names).parse(game, TestData.bytes("detail-" + game.id));
        showStats(game, detail);
        w.shot(name + "-stats");
        overlay.checkEdges(hud.stats);
        String words = w.read(d -> hud.stats.getContentDescription().toString());
        int first = words.indexOf(game.teamAt(0).name(en));
        String row =
            game.nba()
                ? "51 " + (en ? "Rebounds" : "篮板") + " 43"
                : "73.2% " + (en ? "Possession" : "控球率") + " 26.8%";
        if (!words.contains(en ? "Team stats" : "球队统计")
            || first < 0
            || words.indexOf(game.teamAt(1).name(en)) <= first
            || !words.replaceAll("\\s+", " ").contains(row))
          throw new AssertionError("Wrong current game or stat order: " + words);
        players(name, game, detail);
        if (game.nba()) {
          overlay.ui(
              () -> {
                hud.paused(true);
                hud.playing("Test", 0, true);
              });
          SystemClock.sleep(200);
          w.expect(
              "pause clears stats", d -> overlay.pausedCard().getLeft() > hud.stats.getRight());
          w.shot(name + "-paused");
          overlay.ui(
              () -> {
                hud.paused(false);
                hud.hide();
              });
        }
        overlay.ui(
            () -> {
              hud.stats.move(1);
              hud.size(640, 480);
            });
        SystemClock.sleep(220);
        w.expect(
            "details retain 4:3 video and left panel",
            d ->
                hud.stats.getContentDescription().toString().contains(en ? "Game details" : "比赛详情")
                    && hud.stats.getRight() < hud.surface.getLeft()
                    && Math.abs(hud.surface.getWidth() * 3 - hud.surface.getHeight() * 4) <= 4);
        w.shot(name + "-details");
        overlay.checkEdges(hud.stats);
        refreshPlayers(game, detail);
        overlay.ui(
            () -> {
              hud.stats.toggle();
              hud.size(1280, 720);
            });
      }
      Match full = new PlaybackScenarios().match("991025", 147, 145);
      Match hidden =
          new Match(
              full.league,
              full.id,
              full.start,
              full.state,
              full.phase,
              full.clock,
              full.period,
              withoutCode(full.home),
              withoutCode(full.away),
              "",
              "",
              "");
      overlay.ui(
          () -> session.viewer.restore(new JSONArray().put(new JSONArray().put(hidden.key))));
      Match.Detail privateDetail = WatchPlaybackReplay.sampleDetail(hidden);
      showStats(hidden, privateDetail);
      for (int page = 0; page < 2; page++) {
        if (page == 1) overlay.ui(() -> hud.stats.move(1));
        String words = w.read(d -> hud.stats.getContentDescription().toString());
        if (!words.contains(en ? "Score and stats hidden" : "已隐藏比分与统计")
            || words.contains("147")
            || words.contains("145")
            || words.contains("93.71")
            || words.contains("582"))
          throw new AssertionError("Protected score visible in player: " + words);
        w.shot(id + (page == 0 ? "-private-stats" : "-private-details"));
      }
      overlay.ui(() -> hud.stats.players());
      w.expect("protected roster stays closed", d -> hud.stats.open && !hud.stats.inPlayers());
      String protectedWords = w.read(d -> hud.stats.getContentDescription().toString());
      for (Match.Side side : privateDetail.sides)
        for (Match.Player player : side.players)
          if (protectedWords.contains(player.en))
            throw new AssertionError("Protected player exposed: " + protectedWords);
      if (protectedWords.contains("45.6") || protectedWords.contains("51.4"))
        throw new AssertionError("Protected statistics exposed: " + protectedWords);
    } finally {
      overlay.ui(
          () -> {
            if (hud.stats.open) hud.stats.toggle();
            hud.paused(false);
            hud.hide();
            hud.size(1280, 720);
            session.current = original;
            session.viewer.restore(preferences);
          });
    }
  }

  private void players(String name, Match game, Match.Detail detail) throws Exception {
    String before = w.read(d -> hud.stats.getContentDescription().toString());
    overlay.ui(() -> hud.stats.players());
    for (int slot = 0; slot < 2; slot++) {
      if (slot == 1) overlay.ui(() -> hud.stats.team(1));
      expectPlayer(game, detail, slot, 0);
      w.shot(name + (game.sideAt(slot) == 0 ? "-players-home" : "-players-away"));
      overlay.checkEdges(hud.stats);
      overlay.ui(() -> hud.stats.move(1));
      expectPlayer(game, detail, slot, 1);
      if (slot == 1) {
        int last = detail.sides[game.sideAt(slot)].players.size() - 1;
        for (int i = 2; i <= last; i++) overlay.ui(() -> hud.stats.move(1));
        expectPlayer(game, detail, slot, last);
        w.shot(name + "-players-last");
      }
    }
    overlay.ui(() -> hud.stats.team(-1));
    expectPlayer(game, detail, 0, 0);
    overlay.ui(() -> hud.stats.back());
    w.expect(
        "players return to the same stats",
        d -> hud.stats.open && before.contentEquals(hud.stats.getContentDescription()));
  }

  private void expectPlayer(Match game, Match.Detail detail, int slot, int index) {
    Match.Player player = detail.sides[game.sideAt(slot)].players.get(index);
    String words =
        w.read(d -> hud.stats.getContentDescription().toString()).replaceAll("\\s+", " ") + " ";
    String label = game.nba() ? (en ? "PTS" : "得分") : (en ? "Goals" : "进球");
    String shooting = game.nba() ? BoxScore.made(player.stats[3]) : player.stats[3];
    if (!words.contains(en ? "Player stats" : "球员数据")
        || !words.contains(game.teamAt(slot).name(en))
        || !words.contains(player.en)
        || !words.contains(" " + label + " " + player.stats[0] + " ")
        || !words.contains(" " + shooting + " "))
      throw new AssertionError("Expected " + player.en + " on " + game.key + ": " + words);
  }

  private void refreshPlayers(Match game, Match.Detail detail) throws Exception {
    overlay.ui(() -> hud.stats.players());
    overlay.ui(() -> hud.stats.move(1));
    expectPlayer(game, detail, 0, 1);
    // A live scoring change can reorder a roster while the selected player is on screen.
    Match.Detail fresh =
        new SummaryParser(session.names).parse(game, TestData.bytes("detail-" + game.id));
    Collections.swap(fresh.sides[game.sideAt(0)].players, 1, 2);
    overlay.ui(
        () -> {
          session.history.remember(fresh);
          hud.stats.bind();
        });
    expectPlayer(game, detail, 0, 1);
    overlay.ui(() -> hud.stats.back());
    w.expect(
        "players return to game details",
        d ->
            hud.stats.open
                && hud.stats
                    .getContentDescription()
                    .toString()
                    .contains(en ? "Game details" : "比赛详情"));
  }

  private Match.Team withoutCode(Match.Team t) {
    return new Match.Team(
        t.id, t.en, t.zh, t.shortEn, "", t.logo, "", t.color, t.score, -1, t.periods, t.stats);
  }

  private void showStats(Match game, Match.Detail detail) {
    overlay.ui(
        () -> {
          long now = System.currentTimeMillis();
          session.current = new PlayerMotion.Score(game, now);
          session.history.remember(game, now);
          session.history.remember(detail);
          hud.stats.toggle();
        });
    SystemClock.sleep(PlayerMotion.PANEL + 100);
    w.expect(
        "left panel leaves room for 16:9 video",
        d ->
            hud.stats.open
                && !hud.scores.open
                && hud.stats.getLeft() > 0
                && hud.stats.getRight() < hud.surface.getLeft()
                && hud.surface.getRight() <= hud.screen.getWidth()
                && Math.abs(hud.surface.getWidth() * 9 - hud.surface.getHeight() * 16) <= 24);
  }
}
