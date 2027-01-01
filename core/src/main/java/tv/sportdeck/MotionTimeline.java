package tv.sportdeck;

import java.util.*;

/** Per-board presentation state. No delayed callback writes a selection or a score. */
final class MotionTimeline {
  static final class Step {
    Object value, prior, layout;
    long start;
    int frame;
    float part = 1;

    float ease() {
      return smooth(part);
    }

    float portion(float a, float b) {
      return smooth((part - a) / (b - a));
    }
  }

  static float smooth(float f) {
    f = Math.min(1, Math.max(0, f));
    return f * f * (3 - 2 * f);
  }

  static float mix(float a, float b, float t) {
    return a + (b - a) * t;
  }

  final CrestTimeline crests = new CrestTimeline();
  private final Map<String, Step> lanes = new HashMap<>();
  private int frame;
  private long time, inputAt;
  private boolean enabled, rapid, lastTab;
  boolean running, rapidTab;
  String returning = "", swapMain = "", swapSide = "";
  private long returnAt, swapAt;
  Set<String> pendingStars = Collections.emptySet();

  void accessHero() {
    Iterator<String> it = lanes.keySet().iterator();
    while (it.hasNext()) if (it.next().startsWith("watch/")) it.remove();
  }

  private long dateAt = Long.MIN_VALUE;
  private boolean canAnimate;
  float dayX, dayY;
  String day = "";

  boolean settling(long now) {
    return inputAt > 0 && now >= inputAt && now - inputAt < 140;
  }

  float dayPart() {
    return progress(dateAt, 240);
  }

  void input(Deck d, Deck.Key key, long now) {
    // The Android panel is committed after the key burst. Carry the decision to that draw,
    // even if the usual 100 ms suppression window has already elapsed.
    boolean tab = (key == Deck.Key.RIGHT || key == Deck.Key.LEFT) && d.tabs.focused();
    rapidTab = tab && lastTab && now >= inputAt && now - inputAt < 145;
    lastTab = tab;
    rapid = inputAt > 0 && now >= inputAt && now - inputAt < 88;
    inputAt = now;
    dateAt = Long.MIN_VALUE;
    if (key == Deck.Key.OK && d.menu.columns == 7 && d.menu.symbol == Icon.CALENDAR) {
      MenuLayout box = new MenuLayout(d.menu);
      int i = d.menu.cursor - box.first;
      day = d.menu.cursor>0 && box.weekday>=0 ? String.valueOf(d.menu.cursor) : d.menu.items.get(d.menu.cursor).label;
      if (day.matches("[0-9]{1,2}")) {
        dayX = box.x(i) + box.width(i) / 2f;
        dayY = box.y(i) + box.height / 2f;
        dateAt = now;
      }
    }
    returning = swapMain = swapSide = "";
    for (Step step : lanes.values()) step.start = Long.MIN_VALUE;
    if (key == Deck.Key.BACK
        && d.page == Deck.Page.DETAIL
        && !d.menu.active()
        && d.directory.current == null
        && d.studio.screen == null
        && !d.profiles
        && d.current() != null) {
      returning = d.current().key;
      returnAt = now;
    }
  }

  void swap(String big, String small) {
    swapMain = big;
    swapSide = small;
    swapAt = inputAt;
    rapid = false;
  }

  private final Set<String> fields = new LinkedHashSet<>();

  float formation(String game) {
    if (fields.size() > 96) fields.clear();
    boolean fresh = fields.add(game);
    return track("formation/" + game, game, 420, fresh).part;
  }

  private String held = "";
  private long heldAt;
  double heldProgress;

  boolean holding(Deck d, long now) {
    Match m = d.auto() ? d.hero() : null;
    boolean close =
        m != null
            && d.library.smart
            && !d.paused
            && !d.navigation
            && d.action == 0
            && !d.menu.active()
            && GameClock.close(m)
            && !d.boards.stale(m, now)
            && !d.others().isEmpty();
    if (!close) {
      held = "";
      return false;
    }
    if (!held.equals(m.key)) {
      held = m.key;
      heldAt = now;
      heldProgress = d.progress(now);
    }
    return true;
  }

  float brake(long now) {
    return smooth((now - heldAt) / 300f);
  }

  void reset() {
    held = "";
    crests.reset();
    lanes.clear();
    fields.clear();
    returning = swapMain = swapSide = "";
    running = rapid = rapidTab = lastTab = false;
    inputAt = 0;
    dateAt = Long.MIN_VALUE;
    frame = 0;
  }

  void begin(Deck d, long now) {
    frame++;
    crests.begin(d, now);
    time = now;
    running = false;
    canAnimate = d.animated() && !rapidTab && !(rapid && now - inputAt < 100);
    enabled = canAnimate && !d.menu.active();
  }

  void end() {
    crests.end();
    rapidTab = false;
    Iterator<Step> it = lanes.values().iterator();
    while (it.hasNext()) if (it.next().frame != frame) it.remove();
  }

  // A cue belongs to the currently visible widget. A missed frame ends its lifetime.
  // Stable keys must describe a data transition, never the current animation time.
  float cue(int id, String key, int ms, boolean onEnter) {
    boolean old = enabled;
    if (id == 25 || id == 47) enabled = canAnimate;
    Step step = track("cue/" + id, key, ms, onEnter);
    enabled = old;
    return step.part;
  }

  String previousCue(int id) {
    Step step = lanes.get("cue/" + id);
    return step != null && step.prior instanceof String ? (String) step.prior : "";
  }

  Step awards(int revision) {
    boolean wasEnabled = enabled;
    enabled = canAnimate;
    Step step = reveal("awards", revision, 280);
    enabled = wasEnabled;
    return step;
  }

  Step change(String lane, Object value, int ms) {
    return track(lane, value, ms, false);
  }

  Step reveal(String lane, Object value, int ms) {
    return track(lane, value, ms, true);
  }

  private Step track(String lane, Object value, int ms, boolean opening) {
    Step step = lanes.get(lane);
    boolean fresh = step == null;
    if (fresh) {
      step = new Step();
      lanes.put(lane, step);
    }
    if (fresh || !Objects.equals(step.value, value)) {
      step.prior = step.value;
      step.value = value;
      step.start = enabled && (!fresh || opening && frame > 1) ? time : Long.MIN_VALUE;
    }
    step.frame = frame;
    if (!enabled) step.start = Long.MIN_VALUE;
    step.part = progress(step.start, ms);
    if (step.part >= 1) step.prior = null;
    return step;
  }

  private float progress(long start, int ms) {
    if (!enabled || start == Long.MIN_VALUE || time < start || time - start >= ms) return 1;
    running = true;
    return (float) (time - start) / ms;
  }

  float swapProgress() {
    return swapMain.isEmpty() ? 1 : progress(swapAt, 320);
  }

  float restore(String key) {
    return returning.equals(key) ? progress(returnAt, 360) : 1;
  }
}
