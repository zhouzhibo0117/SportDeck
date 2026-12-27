package tv.sportdeck;

import android.os.*;
import java.util.*;
import org.json.*;

/** A confirmed companion game must pass the same schedule, identity and playlist checks as Home. */
final class GameCheck {
  private final WatchActivity owner;
  private final WatchSession session;
  private final ScheduleReader directory;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final StreamCheck check = new StreamCheck(ui::post);
  private ListingPage page;

  GameCheck(WatchActivity owner, WatchSession session) {
    this.owner = owner;
    this.session = session;
    directory = new ScheduleReader(owner);
  }

  void start(PlayerMotion.Score next, LiveRules rules) {
    int ticket = session.confirm(next);
    if (ticket < 0) return;
    owner.hud.scores.result(false);
    ui.postDelayed(() -> failed(ticket), 25000);
    directory.read(
        rules,
        (rows, denied) -> {
          if (!session.accepts(ticket)) return;
          try {
            LiveSources.Game game =
                rows == null || denied
                    ? null
                    : LiveSources.find(next.match, rows, rules, session.names);
            if (game == null) failed(ticket);
            else lookup(ticket, game, null, null);
          } catch (JSONException | IllegalArgumentException malformed) {
            failed(ticket);
          }
        });
  }

  private void lookup(
      int ticket, LiveSources.Game game, String preferred, VideoSelection.Outage gap) {
    page =
        new ListingPage(
            game,
            preferred,
            (labels, address, denied) -> {
              if (!session.accepts(ticket)) return;
              page = null;
              if (denied || labels.isEmpty()) {
                failed(ticket);
                return;
              }
              if (address == null) {
                retry(ticket, game, labels, preferred, StreamCheck.Status.UNAVAILABLE);
                return;
              }
              check.check(
                  game.rules,
                  address,
                  status -> {
                    if (!session.accepts(ticket)) return;
                    if (status != StreamCheck.Status.READY) {
                      retry(ticket, game, labels, preferred, status);
                      return;
                    }
                    List<String> ordered = new ArrayList<>(labels);
                    if (preferred != null) {
                      if (!ordered.remove(preferred)) {
                        failed(ticket);
                        return;
                      }
                      ordered.add(0, preferred);
                    }
                    if (!session.commit(ticket, game.key)) {
                      failed(ticket);
                      return;
                    }
                    close();
                    owner.switchTo(new WatchDiscovery.Offer(game, ordered, address, gap));
                  });
            });
    page.start(owner);
  }

  private void retry(
      int ticket,
      LiveSources.Game game,
      List<String> labels,
      String preferred,
      StreamCheck.Status status) {
    String next = StreamCheck.fallback(status, labels, preferred);
    if (next == null) failed(ticket);
    else
      lookup(
          ticket,
          game,
          next,
          status == StreamCheck.Status.MISSING
              ? new VideoSelection.Outage(labels.get(0), SystemClock.elapsedRealtime())
              : null);
  }

  private void failed(int ticket) {
    if (!session.accepts(ticket)) return;
    close();
    owner.hud.scores.result(true);
  }

  void close() {
    session.cancel();
    ui.removeCallbacksAndMessages(null);
    directory.stop();
    check.cancel();
    if (page != null) page.close();
    page = null;
  }
}
