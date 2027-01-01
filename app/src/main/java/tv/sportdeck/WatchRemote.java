package tv.sportdeck;

import android.os.SystemClock;
import android.view.KeyEvent;
import tv.sportdeck.Deck.Key;

/** All playback D-pad paths share the same cancellation and foreground rules. */
final class WatchRemote {
  private final WatchActivity p;
  private final WatchSession session;
  private final GameCheck check;
  private final FeedExperience feeds;
  private int waiting = -1, manual = -1;
  private long started;
  private boolean slow, adjusted;
  private final Runnable offer = this::offer, expiry = this::slower;

  WatchRemote(WatchActivity p, WatchSession session) {
    this.p = p;
    this.session = session;
    this.check = new GameCheck(p, session);
    this.feeds = session.viewer.feeds;
  }

  private long now() {
    return SystemClock.elapsedRealtime();
  }

  int first() {
    adjusted = false;
    manual = session.resume(p.selection, now());
    if (manual >= 0) return manual;
    return feeds.preferred(p.game.key, p.selection, session.viewer.mode, 0, now());
  }

  void waiting(int index) {
    clear();
    waiting = index;
    started = now();
    p.ui.postDelayed(offer, feeds.slow(started));
  }

  void clear() {
    p.ui.removeCallbacks(offer);
    p.ui.removeCallbacks(expiry);
    slow = false;
    waiting = -1;
  }

  private int backup() {
    return WatchSession.verified(
        p.tuning, p.selection, waiting, p.rendered ? p.current : -1, now());
  }

  private void offer() {
    if (p.dead
        || p.hold
        || p.paused
        || waiting < 0
        || (p.pending < 0 && (p.rendered || p.current != waiting))) return;
    slow = true;
    p.hud.close();
    slower();
    if (p.pending >= 0 || backup() >= 0) return;
    for (int i = 0; i < p.tuning.size(); i++) {
      if (i != waiting && !p.selection.unavailable(i, now())) {
        p.lookup(i);
        break;
      }
    }
  }

  void slower() {
    if (!slow) return;
    p.ui.removeCallbacks(expiry);
    long change = p.tuning.nextChange(now());
    if (change < Long.MAX_VALUE) p.ui.postDelayed(expiry, Math.max(1, change - now()));
    String choice = backup() < 0 ? "" : p.hud.tr("   → 换备用线路", "   → Try backup feed");
    p.hud.info(
        p.hud.tr("起播比平常慢", "Taking longer than usual"),
        p.hud.tr("↓ 先看文字赛况", "↓ Open game details")
            + choice
            + p.hud.tr("   返回 退出或取消", "   Back Exit / cancel"),
        false);
  }

  void failed(int index) {
    if (manual == index) manual = -1;
    clear();
    if (index >= 0) feeds.fail(p.game.key, p.selection.labels.get(index), now());
  }

  void frame(int index, int width, int height) {
    if (index == manual) {
      session.remember(p.selection.labels.get(index));
      p.keepCurrent();
    }
    manual = -1;
    if (waiting == index) {
      feeds.first(
          p.game.key,
          p.selection.labels.get(index),
          Math.max(0, now() - started),
          width,
          height,
          now());
      clear();
    }
  }

  void size(int index, int width, int height) {
    feeds.dimensions(p.game.key, p.selection.labels.get(index), width, height, now());
  }

  boolean stall(int index) {
    if (!feeds.stall(p.game.key, p.selection.labels.get(index), now())
        || adjusted
        || session.viewer.mode != ViewerPlayback.STABLE
        || session.busy()
        || p.hud.stats.open
        || p.hud.scores.open
        || p.hud.choosing()) return false;
    int next = feeds.preferred(p.game.key, p.selection, session.viewer.mode, index, now());
    if (next == index) return false;
    adjusted = true; // At most one automatic correction per game visit.
    p.request(next);
    return true;
  }

  void interrupted() {
    clear();
    check.close();
    if (p.hud.scores.open) p.hud.scores.toggle();
    if (p.hud.stats.open) p.hud.stats.toggle();
  }

  void stop() {
    clear();
    check.close();
    session.close(false);
  }

  private void leave(boolean text) {
    if (text) session.close(true);
    p.stop();
    p.finish();
  }

  private void companion(Key key, int repeat) {
    SideScores panel = p.hud.scores;
    if (session.busy()) {
      if (key == Key.BACK) {
        check.close();
        panel.result(false);
      }
      return;
    }
    if (key == Key.UP || key == Key.DOWN) panel.move(key == Key.UP ? -1 : 1);
    else if (key == Key.OK) check.start(panel.selected(), p.game.rules);
    else if (key == Key.BACK || repeat == 0 && (key == Key.LEFT || key == Key.RIGHT)) {
      panel.toggle();
      if (p.paused) p.status();
      else if (p.player == null && p.pending < 0) unavailable();
    } else if (key == Key.PAUSE) p.toggle();
  }

  boolean input(KeyEvent event) {
    Key key = RemoteKeys.playback(event);
    if (key == null) return false;
    boolean arrow = RemoteKeys.arrow(key), ok = key == Key.OK, back = key == Key.BACK;
    boolean side = key == Key.LEFT || key == Key.RIGHT;
    int repeat = event.getRepeatCount();
    if (event.getAction() != KeyEvent.ACTION_DOWN || !arrow && repeat > 0) return true;
    if (p.hud.stats.open) {
      SideStats panel = p.hud.stats;
      if (key == Key.UP || key == Key.DOWN) panel.move(key == Key.UP ? -1 : 1);
      else if (ok || key == Key.PAUSE) p.toggle();
      else if (back || side && repeat == 0) {
        if (back) panel.back();
        else if (panel.inPlayers()) panel.team(key == Key.LEFT ? -1 : 1);
        else if (key == Key.LEFT) panel.players();
        else panel.toggle();
        p.hud.hide();
        if (p.paused) p.status();
      }
      return true;
    }
    if (p.hud.scores.open) {
      companion(key, repeat);
      return true;
    }
    if (p.scoreboard.shown() && side && !session.viewer.protectedScore(session.current.match)) {
      p.scoreboard.adjust(key == Key.LEFT ? -1 : 1);
      return true;
    }
    if (key != Key.DOWN || p.hud.choosing()) p.scoreboard.hide();
    if (slow) {
      if (key == Key.DOWN) {
        leave(true);
        return true;
      }
      if (key == Key.RIGHT) {
        int target = backup();
        if (target < 0) slower();
        else {
          p.cancel();
          p.keepCurrent();
          p.recovering = -1;
          manual = target;
          p.request(target);
        }
        return true;
      }
      if (back || ok || key == Key.PAUSE) clear();
    }
    if (!p.hud.motion.accept(event, key, p.rendered && p.pending < 0)) return true;
    if (p.hud.choosing()) choose(key, back, ok, arrow);
    else if (back) {
      if (p.pending >= 0 && p.prepared) {
        clear();
        p.cancel();
        p.status();
      } else if (!p.rendered && p.restore >= 0) {
        int backup = p.restore;
        p.restore = -1;
        p.cancel();
        p.releasePlayer();
        p.request(backup);
      } else leave(false);
    } else if (key == Key.UP && (p.rendered || p.player == null) && p.pending < 0) {
      p.keepCurrent();
      p.selected = Math.max(0, p.current);
      p.cancelLookup();
      p.hud.choose(p.selected, p.rendered ? p.current : -1);
      if (p.current < 0) p.ui.postDelayed(p.hover, 180);
    } else if (key == Key.DOWN && p.rendered && p.pending < 0) p.scoreboard.show();
    else if (key == Key.DOWN && p.player == null && p.pending < 0) leave(true);
    else if (side
        && p.pending < 0
        && (p.rendered || p.player == null && !session.previous.isEmpty())) {
      if (repeat == 0) {
        p.cancelLookup();
        p.stopComparing();
        p.hud.hide();
        // An unavailable feed has no playing picture. Preserve both ways back to the last game.
        if (p.rendered && key == Key.LEFT) p.hud.stats.toggle();
        else p.hud.scores.toggle();
      }
    } else if (arrow) p.status();
    else p.toggle();
    return true;
  }

  private void choose(Key key, boolean back, boolean ok, boolean arrow) {
    if (back) {
      p.cancel();
      p.hud.close();
      if (p.prepared) p.status();
      else unavailable();
    } else if (ok) {
      if (!p.hud.confirmFeed(p.selected, p.rendered ? p.current : -1)) return;
      p.selection.manual();
      manual = p.selected;
      if (p.rendered && p.selected == p.current)
        session.remember(p.selection.labels.get(p.selected));
      p.recovering = -1;
      if (p.rendered && p.selected != p.current) p.hud.switching(p.selected, p.current);
      p.request(p.selected);
    } else if (key == Key.LEFT || key == Key.RIGHT) {
      p.hud.motion.dock(key == Key.LEFT);
    } else if (arrow) {
      p.selected = Deck.clamp(p.selected + (key == Key.UP ? -1 : 1), p.tuning.size());
      if (!p.tuning.loading(p.selected)) p.cancelLookup();
      p.hud.choose(p.selected, p.rendered ? p.current : -1);
      p.ui.removeCallbacks(p.hover);
      if (p.selected != p.current) p.ui.postDelayed(p.hover, 180);
    }
  }

  void unavailable() {
    String previous =
        session.previous.isEmpty() ? "" : p.hud.tr("   ←→ 上一场", "   ←→ Previous game");
    p.hud.info(
        p.hud.tr("信号暂不可用", "Feed unavailable"),
        p.hud.tr("↑ 切换信号   ↓ 文字赛况", "↑ Feeds   ↓ Game details")
            + previous
            + p.hud.tr("   返回 比分", "   Back Scores"),
        false);
  }
}
