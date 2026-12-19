package tv.sportdeck;

import android.app.Activity;
import android.os.*;
import java.util.*;
import org.json.*;

/** One schedule reader serves all foreground match changes. Offers never cross event IDs. */
final class WatchDiscovery {
  static final class Offer {
    final LiveSources.Game game;
    final List<String> labels;
    final String address;
    final long found = SystemClock.elapsedRealtime();

    Offer(LiveSources.Game game, List<String> labels, String address) {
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
  }

  void update() {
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
      offer = null;
      deck.video.available("");
    }
    if (target.isEmpty() || now < retryAt || reader != null || directory.busy()) return;
    retryAt = now + 45000;
    // Skip transient selections during fast D-pad repeats.
    ui.postDelayed(this::load, 180);
  }

  private void load() {
    if (schedule != null && SystemClock.elapsedRealtime() < scheduleUntil) {
      match();
      return;
    }
    directory.read(
        rows -> {
          schedule = rows;
          scheduleUntil = SystemClock.elapsedRealtime() + 120000;
          if (rows != null) match();
          else retryAt = SystemClock.elapsedRealtime() + 30000;
        });
  }

  private void match() {
    Match current = deck.video.target(System.currentTimeMillis());
    if (current == null || !key.equals(current.key)) return;
    retryAt = SystemClock.elapsedRealtime() + 45000;
    LiveSources.Game game;
    try {
      game = LiveSources.find(current, schedule);
    } catch (JSONException bad) {
      return;
    }
    if (game != null) lookup(game, null);
  }

  private void lookup(LiveSources.Game game, String selected) {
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
                  address,
                  status -> {
                    if (attempt != generation) return;
                    if (status == StreamCheck.Status.READY)
                      publish(game, labels, selected, address);
                    else retry(game, labels, selected, status);
                  });
            });
    reader.start(activity);
  }

  private void retry(
      LiveSources.Game game, List<String> labels, String selected, StreamCheck.Status status) {
    String next = StreamCheck.fallback(status, labels, selected);
    if (next == null) return;
    Match current = deck.video.target(System.currentTimeMillis());
    if (current != null && key.equals(game.key) && current.key.equals(game.key)) lookup(game, next);
  }

  private void publish(
      LiveSources.Game game, List<String> labels, String selected, String address) {
    Match current = deck.video.target(System.currentTimeMillis());
    if (current == null || !game.key.equals(current.key) || !key.equals(game.key)) return;
    List<String> available = labels;
    if (selected != null) {
      List<String> rest = new ArrayList<>(labels);
      rest.remove(selected);
      rest.add(0, selected);
      available = Collections.unmodifiableList(rest);
    }
    Offer found = new Offer(game, available, address);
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
    deck.video.available(found.game.key);
  }

  boolean open() {
    if (!deck.video.consume(key)) return false;
    Match m = deck.video.target(System.currentTimeMillis());
    if (m != null && offer != null && offer.fresh() && offer.game.key.equals(m.key)) {
      watching = true;
      WatchActivity.open(
          activity,
          offer,
          m.home.name(deck.english) + "  ·  " + m.away.name(deck.english),
          deck.english,
          deck.dark());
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
    deck.video.available("");
  }

  void stop() {
    reset();
    directory.stop();
    if (watching) ui.postDelayed(recent::clear, LiveTuning.TTL);
    else {
      recent.clear();
      schedule = null;
    }
    watching = false;
  }
}
