package tv.sportdeck;

import android.app.Activity;
import android.os.*;
import java.util.*;
import org.json.*;

/** Shared foreground reader. Each offer belongs to one event ID. */
final class WatchDiscovery {
  static final class Offer {
    final LiveSources.Game game;
    final List<String> labels;
    final String address;
    final VideoSelection.Outage missing;
    final long found = SystemClock.elapsedRealtime();

    Offer(
        LiveSources.Game game, List<String> labels, String address, VideoSelection.Outage missing) {
      this.missing = missing;
      this.game = game;
      this.labels = labels;
      this.address = address;
    }

    boolean fresh() {
      return SystemClock.elapsedRealtime() - found < LiveTuning.TTL;
    }
  }

  private final Activity activity;
  private final Deck deck;
  private final Runnable redraw;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final StreamCheck check = new StreamCheck(ui::post);
  private final LinkedHashMap<String, Offer> recent = new LinkedHashMap<>();
  private final ScheduleReader directory;
  private final RuleUpdates updates;
  private LiveRules rules = LiveRules.BUNDLED;
  private ListingPage reader;
  private JSONArray schedule;
  private long scheduleUntil, retryAt;
  private String key = "";
  private int generation;
  private Offer offer;
  private boolean watching;

  WatchDiscovery(Activity activity, Deck deck, Runnable redraw) {
    this.activity = activity;
    directory = new ScheduleReader(activity);
    this.deck = deck;
    this.redraw = redraw;
    updates = new RuleUpdates(activity, deck.video.service, redraw);
  }

  void start() {
    deck.library.playback.returned(deck);
    updates.start();
  }

  void update() {
    updates.input();
    LiveRules active = deck.video.service.state.active();
    if (rules != active) {
      reset();
      directory.stop();
      recent.clear();
      deck.video.offers.clear();
      schedule = null;
      rules = active;
    }
    Match game = deck.video.target(System.currentTimeMillis());
    long now = SystemClock.elapsedRealtime();
    String target = game == null ? "" : game.key;
    if (!target.equals(key)) {
      reset();
      key = target;
      if (game == null) {
        directory.stop();
        return;
      }
      Offer cached = recent.get(key);
      if (cached != null && cached.fresh()) bind(cached);
    }
    if (offer != null && !offer.fresh()) {
      recent.remove(key);
      deck.video.offers.remove(key);
      offer = null;
      deck.video.available("");
    }
    if (target.isEmpty() || now < retryAt || reader != null || directory.busy()) return;
    retryAt = now + 45000;
    deck.video.checking = target;
    deck.video.checkingUntil = System.currentTimeMillis() + 12000;
    // Skip transient selections during fast D-pad repeats.
    ui.postDelayed(this::load, 180);
  }

  private void load() {
    if (schedule != null && SystemClock.elapsedRealtime() < scheduleUntil) {
      match();
      return;
    }
    directory.read(
        rules,
        (rows, denied) -> {
          schedule = rows;
          scheduleUntil = SystemClock.elapsedRealtime() + 120000;
          if (rows != null) match();
          else {
            retryAt = SystemClock.elapsedRealtime() + 30000;
            if (!denied) updates.discovery(false);
          }
        });
  }

  private void match() {
    Match current = deck.video.target(System.currentTimeMillis());
    if (current == null || !key.equals(current.key)) return;
    retryAt = SystemClock.elapsedRealtime() + 45000;
    LiveSources.Game game;
    try {
      game = LiveSources.find(current, schedule, rules, deck.catalog);
    } catch (JSONException bad) {
      return;
    }
    if (game != null) lookup(game, null, null);
  }

  private void lookup(LiveSources.Game game, String selected, VideoSelection.Outage missing) {
    int attempt = ++generation;
    reader =
        new ListingPage(
            game,
            selected,
            (labels, address, denied) -> {
              if (attempt != generation) return;
              reader = null;
              if (denied) return;
              if (address == null) {
                retry(game, labels, selected, StreamCheck.Status.UNAVAILABLE);
                return;
              }
              check.check(
                  game.rules,
                  address,
                  status -> {
                    if (attempt != generation) return;
                    if (status == StreamCheck.Status.READY)
                      publish(game, labels, selected, address, missing);
                    else retry(game, labels, selected, status);
                  });
            });
    reader.start(activity);
  }

  private void retry(
      LiveSources.Game game, List<String> labels, String selected, StreamCheck.Status status) {
    String next = StreamCheck.fallback(status, labels, selected);
    if (next == null) {
      if (status == StreamCheck.Status.UNAVAILABLE || status == StreamCheck.Status.MISSING)
        updates.discovery(false);
      return;
    }
    Match current = deck.video.target(System.currentTimeMillis());
    if (current != null && key.equals(game.key) && current.key.equals(game.key)) {
      VideoSelection.Outage missing =
          status == StreamCheck.Status.MISSING
              ? new VideoSelection.Outage(labels.get(0), SystemClock.elapsedRealtime())
              : null;
      lookup(game, next, missing);
    }
  }

  private void publish(
      LiveSources.Game game,
      List<String> labels,
      String selected,
      String address,
      VideoSelection.Outage missing) {
    Match current = deck.video.target(System.currentTimeMillis());
    if (current == null || !game.key.equals(current.key) || !key.equals(game.key)) return;
    List<String> available = labels;
    if (selected != null) {
      List<String> rest = new ArrayList<>(labels);
      rest.remove(selected);
      rest.add(0, selected);
      available = Collections.unmodifiableList(rest);
    }
    updates.discovery(true);
    Offer found = new Offer(game, available, address, missing);
    recent.remove(game.key);
    recent.put(game.key, found);
    if (recent.size() > 3) recent.remove(recent.keySet().iterator().next());
    bind(found);
    redraw.run();
  }

  private void bind(Offer found) {
    offer = found;
    long now = SystemClock.elapsedRealtime();
    retryAt = found.found + 42000;
    if (retryAt > now) ui.postDelayed(redraw, retryAt - now);
    ui.postDelayed(redraw, Math.max(1, found.found + LiveTuning.TTL - now));
    deck.video.offers.keySet().retainAll(recent.keySet());
    deck.video.offers.put(
        found.game.key, System.currentTimeMillis() + found.found + LiveTuning.TTL - now);
    deck.video.checking = "";
    deck.video.available(found.game.key);
  }

  boolean open() {
    if (!deck.video.consume(key)) return false;
    Match m = deck.video.target(System.currentTimeMillis());
    if (m != null && offer != null && offer.fresh() && offer.game.key.equals(m.key)) {
      watching = true;
      PlaybackWindow.open(
          activity,
          offer,
          m,
          deck.boards.observedAt(GameTimeline.latest(deck, m)),
          m.teamAt(0).name(deck.english) + "  ·  " + m.teamAt(1).name(deck.english),
          deck.english,
          deck);
    } else {
      reset();
      redraw.run();
    }
    return true;
  }

  private void reset() {
    generation++;
    check.cancel();
    ui.removeCallbacksAndMessages(null);
    if (reader != null) reader.close();
    reader = null;
    offer = null;
    retryAt = 0;
    key = "";
    deck.video.checking = "";
    deck.video.available("");
  }

  void stop() {
    updates.stop();
    reset();
    directory.stop();
    if (watching) ui.postDelayed(recent::clear, LiveTuning.TTL);
    else {
      recent.clear();
      deck.video.offers.clear();
      schedule = null;
    }
    watching = false;
  }
}
