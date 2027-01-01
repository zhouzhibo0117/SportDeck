package tv.sportdeck;

/** Animated shapes use the native 24-unit glyphs and measured header position. */
final class AnalysisCue extends CueInk {
  AnalysisCue(Painter p) {
    super(p);
  }

  static void ball(Painter p, float x, float y, float r, float angle, int fill, float amount) {
    p.disc(x, y, r, fill);
    p.s.vector(Icon.BASKETBALL.path, x, y, r * 2.44f, 1.48f, fade(p.card, amount), angle);
  }

  void title(Icon icon, String name, float x, float y, boolean nba, int i, float time) {
    float t = nba ? (time * 840 - 110 * i) / 620 : (time * 1005 - 160 * (i - 2)) / 685;
    if (t < 0 || t >= 1 || (nba ? i != 0 && i != 2 : i < 2 || i > 4)) {
      centered(icon, name, x, y, 378, 28, ink);
      return;
    }
    float side = 28 * 1.04f, gap = 28 * .32f, room = 378 - side - gap;
    float length = Math.min(room, s.measure(name, ViewerType.size(d, 28), true));
    float cx = x - (length + gap) / 2;
    left(name, cx + side / 2 + gap, y, room, 28, ink);
    if (nba) rim(cx, y, t, i == 2);
    else pass(icon, cx, y, side, i, t);
  }

  private void rim(float x, float y, float t, boolean rebound) {
    float u = unit(t / .48f), v = unit((t - .48f) / .52f);
    float visible = FootballCue.gate(t, .02f, .14f, .805f, .99f);
    float bx = -24 + 24 * u;
    float by = -22 - 10 * (float) Math.sin(Math.PI * u) + (rebound ? 10 : 12) * u * u;
    if (rebound) {
      bx = -25 + 31 * u + 5 * v;
      if (v > 0) by = -12 - 13 * (float) Math.sin(Math.PI * v) + 3 * v;
      float lift = 5 * FootballCue.gate(t, .31f, .51f, .67f, .94f);
      path(new float[] {x - 8.5f, y - 6, x - 6, y + 5, x, y + 5}, 1, 2.25f, ink);
      path(new float[] {x - 5, y - 5, x - 1, y, x + 4, y - 5}, 1, 2.25f, ink);
      s.line(x + 7, y + 10 - lift, x + 7, y - 1 - lift, 2.4f, ink);
      path(new float[] {x + 2, y + 4 - lift, x + 7, y - 1 - lift, x + 12, y + 4 - lift},
          1, 2.4f, ink);
    } else {
      if (v > 0) {
        bx = 2 * v;
        by = -10 + 36 * v * v;
      }
      float stretch = 3.2f * FootballCue.gate(t, .46f, .65f, .76f, .985f);
      float a = x + .45f * stretch;
      for (int sign = -1; sign <= 1; sign += 2) {
        s.line(x + 8.5f * sign, y - 8.5f, a + 5 * sign, y + 8.5f + stretch, 2, ink);
        s.line(x + 7.2f * sign, y - 2.4f, a - 5.8f * sign, y + 4.85f + stretch, 2, ink);
        s.line(x + 4.85f * sign, y - 8.5f, x - 6 * sign, y - 1 + .45f * stretch, 2, ink);
      }
      s.line(a - 5, y + 8.5f + stretch, a + 5, y + 8.5f + stretch, 2, ink);
    }
    ball(this, x + bx, y + by, 6.3f, t * 240, fade(orange, visible), visible);
    float bar = y - (rebound ? 6 : 9.7f);
    s.line(x - 11, bar, x + 11, bar, 2.25f, ink);
  }

  private void pass(Icon icon, float x, float y, float side, int i, float t) {
    float p = part(t, .045f, .845f), k = (float) Math.sin(p * Math.PI);
    float a = FootballCue.gate(t, 0, .13f, .74f, .955f);
    float dx, dy, angle, radius;
    if (i == 2) {
      float q = 1 - p;
      dx = -8 * q * q * q - 24 * p * q * q + 27 * p * p * q + 9 * p * p * p;
      dy = 6 * q - 5 * p - 6 * k;
      radius = 4.3f + 2.5f * k;
      angle = 206 * p;
    } else if (i == 3) {
      dx = -27 + 38 * p;
      dy = 7 - 16 * p - 14 * k;
      radius = 6 + 1.8f * k;
      angle = 286 * p;
    } else {
      float u = unit(p / .54f), v = unit((p - .54f) / .46f);
      dx = -18 + 28 * (u - v);
      dy = -6 + 12 * v - 6 * (float) Math.sin(u * Math.PI) - 4 * (float) Math.sin(v * Math.PI);
      radius = 5.8f + 1.1f * k;
      angle = 212 * (u - v);
    }
    icon.draw(s, x, y, side, ink);
    disc(x + dx, y + dy, radius, fade(card, a));
    s.vector(Icon.BALL.path, x + dx, y + dy, radius * 2.5f, 1.9f, fade(ink, a), angle);
  }

  void equation(Match m, int[][] values, int side, int total) {
    float t = cue(65, m.key + "/" + side, 980, false);
    if (t >= 1) return;
    String label = m.teamAt(side).scoreLabel(en) + "    " + (total > 0 ? "+" : "") + total;
    boolean tight = s.measure(label, ViewerType.size(d, 36), true) > 158;
    float goal = tight ? 553 : 503;
    for (int i = 0; i < 3; i++) {
      int diff = values[0][i] - values[1][i];
      float start = .185f + .105f * i, u = part(t, start, start + .271f);
      float end = part(t, .795f + i * .035f, .926f + i * .035f);
      float a = part(t, start, start + .046f) * (1 - end);
      if (a == 0) continue;
      float x = lerp(lerp(1615, 1366 + 80 * i, part(u, .46f, 1)), 1644, end);
      float y = lerp(612 + i * 112, goal, 1 - (1 - u) * (1 - u));
      int color = GameChart.advantage(this, m, side, diff);
      s.box(x - 32, y - 21, 64, 42, 12, fade(blend(card, color, .16f), a));
      mid((diff < 0 ? "−" : "+") + Math.abs(diff), x, y, 60, 27, fade(color, a));
    }
    int tone = fade(muted, FootballCue.gate(t, .585f, .687f, .798f, .887f));
    mid("=", 1586, goal, 32, 28, tone);
    if (tight) mid((total > 0 ? "+" : "") + total, 1644, goal, 72, 27, tone);
  }
}
