package tv.sportdeck;

import static tv.sportdeck.Studio.*;

import java.util.*;

/** State for one visible page of game center rows. */
final class CenterCue extends CueInk {
  private final Studio ui;
  private final Screen screen;
  private float unfold = 1, bars = 1;

  CenterCue(Painter source) {
    super(source);
    ui = d.studio;
    screen = ui.screen;
    Row active = ui.selected();
    if (active == null || screen == null) return;
    if (screen.view == View.UNITS && screen.option == 1 && active.visual != null)
      bars = cue(30, screen.game.key + "/" + screen.cursor, 579, true);
    if (ScoreStory.fromTurn(screen) && active.visual instanceof MatchVisuals.ScoreRow) {
      Match m = ((MatchVisuals.ScoreRow) active.visual).game;
      unfold = cue(64, m.key, 655, true);
    }
  }

  float reveal(int index) {
    if (unfold >= 1 || screen.cursor == index) return 1;
    float at = .09f + .083f * Math.abs(index - screen.cursor);
    return part(unfold, at, at + .24f);
  }

  void hinge(float y) {
    if (unfold >= 1) return;
    float x = lerp(847, 1559, part(unfold, .19f, .60f));
    float alpha = FootballCue.gate(unfold, .14f, .23f, .58f, .84f);
    disc(x, y + 42, 4, fade(ink, alpha));
    s.line(x - 5, y + 42, x - 20, y + 42, 2.5f, fade(ink, alpha * .6f));
  }

  float onOff(float row) {
    float center = CenterRows.top(ui.pageSize(), screen.cursor % ui.pageSize(), false);
    float delay = Math.min(.22f, Math.abs(row - center) / 116 * .05f);
    return ease((bars - delay) / .78f);
  }

  void lineup(Match m, ReportEffects.Lineup selected, float x, float y, int color) {
    String prefix = m.key + "/" + selected.unit.side + "/";
    float p = cue(10, prefix + screen.cursor, 585, false);
    String prior = previousCue(10);
    if (p >= 1 || !prior.startsWith(prefix)) return;
    int index = Integer.parseInt(prior.substring(prefix.length()));
    if (index >= ui.rows.size() || index < 0) return;
    Rotation.Unit from = ui.rows.get(index).unit;
    if (from == null || from.side != selected.unit.side) return;
    boolean samePage = index / ui.pageSize() == screen.cursor / ui.pageSize();
    float direction = index < screen.cursor ? 1 : -1;
    int changed = 0;
    for (int i = 0; i < 5; i++) {
      String id = selected.current[i];
      if (Arrays.asList(from.ids).contains(id)) continue;
      float k = unit((p * 585 - 45 * changed++) / 405);
      float travel = ease(k), stretch = (float) Math.sin(Math.PI * travel);
      float cx = x + 167 + 122 * i;
      float cy = y + 50 - direction * (samePage ? 92 - 60 * travel : 39 - 8 * travel);
      float amount = FootballCue.gate(k, 0, .16f, .73f, 1);
      int tint = fade(color, amount);
      s.box(cx - 20 - 13 * stretch, cy - 2, 40 + 26 * stretch, 4, 2, tint);
      float h = 12 * stretch;
      s.line(cx - 47, y + 50 - h, cx - 47, y + 50 + h, 3, tint);
      s.line(cx + 47, y + 50 - h, cx + 47, y + 50 + h, 3, tint);
    }
  }

  /** Each interval remembers counts only while its row remains visible. */
  void corner(Match m, Studio.Row row, int[] count, float x, float y) {
    String key = "flags/" + m.key + "/" + row.bucket;
    MotionTimeline.Step local = d.motion.change(key, 0, 0);
    Counter counter = (Counter) local.layout;
    if (counter == null) local.layout = counter = new Counter(count);
    counter.sample(count);
    if (counter.side < 0) return;
    // More than one interval can be corrected by a feed. Only show the newest gain.
    if (counter.when == 0) counter.when = now;
    if (now - counter.when > 590 || counter.when < latest.time) return;
    latest.time = counter.when;
    latest.number = counter.side;
    latest.bucket = row.bucket;
    latest.x = x + 35 + Math.min(246, s.measure(row.note, ViewerType.size(d, 24), true)) + 19;
    latest.y = y + 82;
    latest.color = GameChart.bySide(this, m, counter.side);
    latest.value = count[counter.side];
  }

  private static final class Counter {
    int a, b, side = -1;
    long when;
    Counter(int[] initial) {
      a = initial[0];
      b = initial[1];
    }
    void sample(int[] values) {
      if (a == values[0] && b == values[1]) return;
      side = values[0] > a ? 0 : values[1] > b ? 1 : -1;
      a = values[0];
      b = values[1];
      when = 0;
    }
  }

  private static final class Flag {
    int bucket, number, value, color;
    float x, y;
    long time;
  }
  private final Flag latest = new Flag();

  void flag() {
    if (latest.time == 0) return;
    float t = cue(14, screen.game.key + "/" + latest.bucket + "/" + latest.number
        + "/" + latest.value, 590, true);
    if (t >= 1) return;
    float lift = part(t, 0, .27f) - part(t, .78f, 1);
    float wind = (float) Math.sin(unit((t - .08f) / .78f) * 2 * Math.PI);
    float a = FootballCue.gate(t, 0, .17f, .82f, 1);
    float x = latest.x, y = latest.y + 13 * (1 - lift);
    float reach = lerp(4, 23, part(t, 0, .27f)) - 1.8f * wind;
    float tip = y - 21 + wind * 4, bend = 3 * (float) Math.sin(2 * Math.PI * t + .8);
    s.line(x, y, x, y - 28, 2, fade(ink, a));
    s.polygon(new float[] {x + 1, y - 28, x + 9, y - 28 + bend,
        x + reach, tip, x + 10, y - 13 + bend, x + 1, y - 14}, fade(latest.color, a));
    arc(x - 6, y, 8, -90, 90, 1.6f, fade(ink, a));
  }
}
