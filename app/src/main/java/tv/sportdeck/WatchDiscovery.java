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
  private final LinkedHashMap<String, Offer> recent = new LinkedHashMap<>();
  private ListingPage directory, reader;
  private JSONArray schedule;
  private long scheduleUntil, retryAt;
  private String key = "";
  private int generation;
  private Offer offer;
  private boolean watching;

  WatchDiscovery(Activity activity, Deck deck, Runnable redraw) {
    this.activity = activity;
    this.deck = deck;
    this.redraw = redraw;
  }

  void update() {
    Match game = deck.videoTarget(System.currentTimeMillis());
    long now = SystemClock.elapsedRealtime();
    String target = game == null ? "" : game.key;
    if (!target.equals(key)) {
      reset();
      key = target;
      if (game == null) {
        closeDirectory();
        return;
      }
      Offer cached = recent.get(key);
      if (cached != null && cached.fresh()) bind(cached);
    }
    if (offer != null && !offer.fresh()) {
      recent.remove(key);
      offer = null;
      deck.videoAvailable("");
    }
    if (target.isEmpty() || now < retryAt || reader != null || directory != null) return;
    retryAt = now + 45000;
    // Skip transient selections during fast D-pad repeats.
    ui.postDelayed(this::load, 180);
  }

  private void load() {
    if (schedule != null && SystemClock.elapsedRealtime() < scheduleUntil) {
      match();
      return;
    }
    directory =
        new ListingPage(
            null,
            null,
            (rows, unused, none) -> {
              directory = null;
              schedule = rows;
              scheduleUntil = SystemClock.elapsedRealtime() + 120000;
              if (rows != null) match();
              else retryAt = SystemClock.elapsedRealtime() + 30000;
            });
    directory.start(activity);
  }

  private void match() {
    Match current = deck.videoTarget(System.currentTimeMillis());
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
            (unused, labels, address) -> {
              reader = null;
              if (address == null) {
                if (selected == null && labels.size() > 1) lookup(game, labels.get(1));
                return;
              }
              StreamCheck.check(
                  ui,
                  address,
                  ok -> {
                    if (ok && generation == attempt) publish(game, labels, selected, address);
                  });
            });
    reader.start(activity);
  }

  private void publish(
      LiveSources.Game game, List<String> labels, String selected, String address) {
    Match current = deck.videoTarget(System.currentTimeMillis());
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
    deck.videoAvailable(found.game.key);
  }

  boolean open() {
    if (!deck.consumeWatch(key)) return false;
    Match m = deck.videoTarget(System.currentTimeMillis());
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
    ui.removeCallbacksAndMessages(null);
    if (reader != null) reader.close();
    reader = null;
    offer = null;
    retryAt = 0;
    key = "";
    deck.videoAvailable("");
  }

  private void closeDirectory() {
    if (directory != null) directory.close();
    directory = null;
  }

  void stop() {
    reset();
    closeDirectory();
    if (watching) ui.postDelayed(recent::clear, LiveTuning.TTL);
    else {
      recent.clear();
      schedule = null;
    }
    watching = false;
  }
}
