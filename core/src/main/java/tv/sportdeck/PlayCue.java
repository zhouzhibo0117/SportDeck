package tv.sportdeck;

import java.util.*;

/** Local indicators in the left play inspector. */
final class PlayCue extends CueInk {
  PlayCue(Painter p) {
    super(p);
  }

  void pass(Match m, List<Analysis.Play> plays, int from, int to, float y0, float y1, int color) {
    Analysis.Play target = plays.get(to);
    float t = cue(61, m.key + "/" + target.period + "/" + target.elapsed + "/" + to, 530, false);
    if (t >= 1 || Math.abs(from - to) != 1 || target.points != 1
        || plays.get(from).points != 1 || target.side != plays.get(from).side) {
      disc(174, y1, 13, color);
      return;
    }
    boolean back = to < from;
    float u = unit(t / .72f), h = (float) Math.sin(Math.PI * u);
    float x = 174 - 35 * h, y = lerp(y0, y1, back ? u * (2 - u) : u * u) - 11 * h;
    disc(174, y0, 7, back ? muted : color);
    if (!back) arc(174, y0, 11, 0, 360, 2, fade(color, 1 - part(t, .66f, 1)));
    AnalysisCue.ball(this, x, y, 13 + 2 * h, -160 * h * (back ? -1 : 1), color,
        FootballCue.gate(t, .03f, .22f, .70f, .93f));
    if (t >= .7f)
      arc(174, y1, 13 + 7 * part(t, .7f, 1), 0, 360, 2,
          fade(color, FootballCue.gate(t, .7f, .77f, .8f, 1)));
  }

  void sequence(Match m, Analysis a, int from, int to) {
    float t = cue(62, m.key + "/" + from + "/" + to, 960, true);
    if (t >= 1) return;
    int count = to - from + 1;
    float close = part(t, .735f, .98f), spacing = Math.min(73, 553f / count);
    // For unusually long runs slide a readable window, rather than shrinking each digit.
    int first = count <= 10 ? 0 : Math.max(0, Math.min(count - 9, (int) (t * 2 * count) - 8));
    int visible = count <= 10 ? count : 9;
    if (count > 10) spacing = 54;
    for (int j = 0; j < visible; j++) {
      int i = first + j;
      Analysis.Play play = a.plays.get(from + i);
      float begin = .5f * i / count, lit = part(t, begin, begin + .132f);
      float amount = lit * (1 - close);
      if (amount <= 0) continue;
      float x = 413 + (j - (visible - 1) / 2f) * (spacing - close * 7);
      float y = 477 - 10 * (1 - lit) - 9 * close;
      int tone = GameChart.bySide(this, m, play.side);
      float width = Math.min(44, spacing - 20);
      s.box(x - width / 2, y - 17, width, 34, 9, fade(tone, .17f * amount));
      mid(String.valueOf(play.points), x, y, width, 27, fade(tone, amount));
      if (j > 0) mid("+", x - (spacing - close * 7) / 2, y, 19, 21, fade(muted, amount));
    }
    if (first > 0) mid("…", 137, 477, 22, 22, fade(muted, 1 - close));
    if (first + visible < count) mid("…", 689, 477, 22, 22, fade(muted, 1 - close));
  }

  void kick(float x, float y, float t, boolean scored, int tone) {
    float stamp = unit((t - .48f) / .45f);
    if (stamp <= 0) {
      s.border(x - 12, y - 12, 24, 24, 12, 2, muted);
    } else if (scored) {
      float r = 14 * part(stamp, 0, .6f);
      disc(x, y, r, tone);
      path(new float[] {x - 7, y, x - 2, y + 5, x + 7, y - 5},
          part(stamp, .27f, 1), 2.1f, bg);
    } else {
      path(new float[] {x - 7, y - 6, x + 7, y + 8}, part(stamp, 0, .52f), 4.4f, red);
      path(new float[] {x + 7, y - 6, x - 7, y + 8}, part(stamp, .34f, .91f), 4.4f, red);
    }
  }

  void handoff(Match m, List<Analysis.Play> kicks, int selected, float t, int first, float step) {
    String before = previousCue(15), prefix = m.key + "/";
    int previous = t < 1 && before.startsWith(prefix)
        ? Integer.parseInt(before.substring(prefix.length())) : selected;
    if (previous < 0 || previous >= kicks.size() || previous / 2 < first
        || previous / 2 >= first + 10) previous = selected;
    float part = part(t, .01f, .52f);
    float x = 266 + (lerp(previous / 2, selected / 2, part) - first) * step;
    float y = 535 + 99 * lerp(kicks.get(previous).side, kicks.get(selected).side, part);
    s.border(x - 19, y - 19, 38, 38, 19, 2, ink);
  }

  void clock(Match game, int bucket, String label) {
    if (bucket < 0) return;
    String prefix = game.key + "/";
    float t = cue(34, prefix + bucket, 610, false);
    String before = previousCue(34);
    if (t >= 1 || !before.startsWith(prefix)) return;
    int from = Integer.parseInt(before.substring(prefix.length()));
    float k = FootballCue.gate(t, 0, .18f, .72f, 1);
    float x = 413 + Math.min(287, s.measure(label, ViewerType.size(d, 32), true) / 2) + 31;
    float y = 402;
    x = Math.min(x, 692) - 5 * (1 - part(t, 0, .2f));
    arc(x, y, 15.5f, 0, 360, 2.3f, fade(blue, k));
    for (int n = 0; n < 12; n++) {
      float dx = (float) Math.sin(n * Math.PI / 6), dy = -(float) Math.cos(n * Math.PI / 6);
      s.line(x + dx * 11, y + dy * 11, x + dx * 12, y + dy * 12, 1.3f, fade(muted, k));
    }
    double theta = Math.PI / 6 * lerp(from, bucket, part(t, .12f, .67f));
    s.line(x, y, x + 11.4f * (float) Math.sin(theta), y - 11.4f * (float) Math.cos(theta),
        2.5f, fade(ink, k));
    disc(x, y, 2.25f, fade(ink, k));
  }

  void minute(Match game, Analysis.Attempt shot, float x, float y) {
    String key = game.key + "/" + d.studio.screen.cursor + "/" + shot.side + "/" + shot.bucket;
    float p = cue(70, key, 755, true);
    if (p >= 1 || shot.minute < 0) return;
    float amount = FootballCue.gate(p, .02f, .38f, .67f, .98f);
    if (amount < .006f) return;
    int direction = y < 540 ? 1 : -1;
    float cx = x + (x > 638 ? -25 : 25) * amount, cy = y + direction * (22 + 25 * amount);
    int tone = GameChart.bySide(this, game, shot.side);
    float alpha = part(amount, 0, .56f);
    s.polygon(new float[] {x, y + 15 * direction, cx - 10, cy - direction * 9,
        cx + 6, cy - direction * 9}, fade(tone, alpha));
    s.box(cx - 31, cy - 18, 62, 36, 10, fade(tone, alpha));
    mid(shot.minute + "′", cx, cy, 57, 23, fade(bg, alpha));
  }
}
