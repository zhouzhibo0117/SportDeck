package tv.sportdeck;

import static tv.sportdeck.Match.*;

final class CourtCue extends CueInk {
  CourtCue(Painter p) {
    super(p);
  }

  void land(Shot shot, float x, float y, float p) {
    int tone = GameChart.result(this, shot.made);
    if (shot.made) {
      float r = 4.7f + 17 * (1 - ease(p));
      disc(x, y, 4.7f * part(p, 0, .46f), tone);
      s.border(x - r, y - r, 2 * r, 2 * r, r, 2.8f,
          fade(tone, part(p, 0, .16f) * (1 - part(p, .61f, 1))));
    } else {
      float r = 3 + 7 * (1 - part(p, .43f, 1));
      for (int i = 0; i < 2; i++) {
        float u = part(p, i * .18f, i * .18f + .37f), dx = i == 0 ? -r : r;
        if (u > 0) s.line(x + dx, y - r, x + dx * (1 - 2 * u), y + r * (2 * u - 1),
            3 - .6f * ease(p), tone);
      }
    }
  }

  void filter(Shot a, float x, float y, float p, boolean keep) {
    float u = ease((p - .33f * (float) a.x / 50) / .67f);
    float flash = (float) Math.sin(u * Math.PI);
    if (keep) {
      GameChart.shot(this, a.made, x, y, 1 + .32f * u + .23f * flash, 0);
      return;
    }
    float scale = 1 - .2f * u + (a.made ? .48f : -.08f) * flash;
    int color = blend(GameChart.result(this, a.made), card, .79f * u);
    if (a.made) {
      float r = 4.5f * scale;
      disc(x, y, 4.7f * scale, fade(color, 1 - flash));
      if (flash > .01f) s.border(x - r, y - r, r * 2, r * 2, r, 1.9f * flash, color);
    } else {
      float r = 3 * scale, pen = 2.4f * scale * (1 - .56f * flash);
      s.line(x - r, y - r, x + r, y + r, pen, color);
      s.line(x + r, y - r, x - r, y + r, pen, color);
    }
  }

  void pin(Match game, Analysis.Play selected, float duration, float max) {
    float p = cue(27, game.key + "/" + d.leadPeriod, 550, true);
    float mid = (GameClock.end(d.leadPeriod - 1) + GameClock.end(d.leadPeriod)) / 2f;
    float x = 180 + 717f * lerp(mid, selected.elapsed, part(p, 0, .7f)) / duration;
    float target = Math.max(571, Math.min(801, 686 - 115 * (selected.away - selected.home) / max));
    float k = part(p, 0, .83f), y = lerp(811, target, k);
    if (p < 1) {
      int stroke = fade(blue, part(p, 0, .1f) * (1 - part(p, .67f, 1)));
      s.line(x, 810, x, y, 2.6f, stroke);
      s.line(x - 5, 810, x + 5, 810, 2.6f, stroke);
      if (p < .82f) {
        disc(x, y, 10, card);
        s.border(x - 10, y - 10, 20, 20, 10, 2.4f, blue);
      }
    }
    disc(x, y, lerp(5.6f, 8, k), ink);
  }

  void highlight(int zone, float p) {
    float f = part(p, 0, .78f), a = part(p, 0, .13f) * (1 - part(p, .68f, .985f));
    if (a <= 0) return;
    float y = 450 + 310 * 5.25f / 46;
    double edge = Math.acos(22 / 23.75);
    float rx = 23.75f * 338 / 50, ry = 23.75f * 310 / 46;
    for (int side = -1; side <= 1; side += 2) {
      if (zone == 1) {
        float x = side < 0 ? 244 : 561.72f;
        float end = lerp(451, y + ry * (float) Math.sin(edge) + 11, f);
        s.box(x, 451, 20.28f, end - 451, 0, fade(blue, .24f * a));
        s.line(x, end, x + 20, end, 3.6f, fade(blue, a));
      } else {
        float x = 413 + side * rx * (float) Math.cos(edge), v = y + ry * (float) Math.sin(edge);
        for (int i = 1; i <= 22; i++) {
          double angle = edge + (Math.PI / 2 - edge) * Math.min(f, i / 22f);
          float nx = 413 + side * rx * (float) Math.cos(angle);
          float ny = y + ry * (float) Math.sin(angle);
          s.line(x, v, nx, ny, 4.5f, fade(blue, a));
          x = nx;
          v = ny;
          if (i >= f * 22) break;
        }
        disc(x, v, 4.2f, fade(ink, a));
      }
    }
  }

  static boolean reached(ShotZones.Dot dot, float p) {
    if (p >= .78f) return true;
    double edge = Math.acos(22 / 23.75);
    double y = dot.y * 46 - 5.25;
    double pos = dot.zone == 1 ? dot.y * 46 / (6.85 + 23.75 * Math.sin(edge))
        : (Math.atan2(y, Math.abs(dot.x - .5) * 50) - edge) / (Math.PI / 2 - edge);
    return pos <= part(p, 0, .78f);
  }
}
