package tv.sportdeck;

import static tv.sportdeck.Match.*;

/** The event glyph is temporarily drawn here, in the occupied slot of the same row. */
final class FootballCue extends CueInk {
  private static final VectorPath LEFT_HALF = new VectorPath("M12 2 L3 5 4 13 Q5 18 12 22");
  private static final VectorPath RIGHT_HALF = new VectorPath("M12 2 L21 5 20 13 Q19 18 12 22");
  private static final float SIZE = 24 * 1.04f;

  FootballCue(Painter p) {
    super(p);
  }

  static int effect(Moment event) {
    switch (event.kind) {
      case "Yellow Card":
      case "Red Card": return 11;
      case "Second Yellow Card": return 12;
      case "Substitution": return 13;
      case "Shot Blocked":
      case "Penalty - Saved": return 32;
      case "Shot On Target": return 33;
      case "Shot Hit Woodwork": return 35;
      case "Shot Off Target":
      case "Penalty - Missed": return 67;
      case "Own Goal": return 68;
      default: return event.scoring || EventNames.scored(event.kind) ? 31 : 0;
    }
  }

  private static int duration(int id) {
    switch (id) {
      case 11: return 510;
      case 12: return 650;
      case 13: return 680;
      case 31: return 530;
      case 32: return 535;
      case 33: return 555;
      case 35: return 615;
      case 67: return 590;
      default: return 665;
    }
  }

  // A new top event plays once. Refreshes of the same ID and reordering below it are silent.
  boolean header(Match game, Detail detail, Moment e, float y, int tone, boolean first) {
    int id = first ? effect(e) : 0;
    float p = id == 0 ? 1 : cue(id, game.key + "/" + e.side + "/" + e.kind + "/"
        + (e.id.isEmpty() ? e.time + "/" + e.en : e.id), duration(id), true);
    Icon mark = e.scoring ? Icon.BALL : EventNames.mark(e.kind);
    String label = EventNames.compact(e.kind, en);
    if (p >= 1) {
      heading(mark, label, 248, y, 193, 24, tone);
      return false;
    }
    float x = 248 + SIZE / 2;
    int sign = e.side == 0 ? 1 : -1;
    s.clip(201, y - 37, 79, 74);
    switch (id) {
      case 11:
      case 12: cards(x, y, p, id == 12, tone); break;
      case 13: exchange(x, y, p); break;
      case 31: roll(x, y, p, e.kind.contains("Header"), tone); break;
      case 32: shield(x, y, p, e.kind.contains("Saved"), tone); break;
      case 33: target(x, y, p, sign, tone); break;
      case 35: post(x, y, p, sign, tone); break;
      case 67: miss(x, y, p, sign, tone); break;
      case 68: deflection(x, y, p, -sign, tone); break;
      default: break;
    }
    s.restoreClip();
    left(label, 248 + SIZE + 7.68f, y, 193 - SIZE - 7.68f, 24, tone);
    return id == 13 && substitute(detail.sides[e.side], e, y, p);
  }

  private static float out(float t, float from, float to) {
    float rest = 1 - unit((t - from) / (to - from));
    return 1 - rest * rest * rest;
  }

  static float gate(float t, float a, float b, float c, float d) {
    return part(t, a, b) * (1 - part(t, c, d));
  }

  private static float bounce(float t) {
    return (float) Math.sin(Math.PI * unit(t));
  }

  private void card(float x, float y, float angle, float scale, int tint) {
    if (tint >>> 24 != 0)
      s.vector(Icon.CARD.path, x, y, SIZE * scale, 0, tint, angle);
  }

  private void cards(float x, float y, float p, boolean second, int tone) {
    if (!second) {
      float raise = out(p, 0, .44f), h = raise - part(p, .49f, .96f);
      card(x - 8 * (1 - raise), y + 45 * (1 - raise) - 13 * h,
          -21 * (1 - raise) - 10 * h, 1 + .57f * h, tone);
      return;
    }
    int gold = EventNames.tint(this, "Yellow Card");
    float spread = out(p, .04f, .45f) - part(p, .56f, .85f);
    float lift = out(p, .3f, .6f), h = lift - part(p, .61f, .95f);
    card(x - 12 * spread, y + 5 * spread, -31 * spread, 1 + .24f * spread,
        fade(gold, 1 - part(p, .64f, .81f)));
    card(x + 5 * spread, y + spread, 13 * spread, 1 + .25f * spread,
        fade(gold, gate(p, .1f, .28f, .61f, .8f)));
    card(x, y + 25 * (1 - lift) - 5 * h, -9 * h, 1 + .39f * h, fade(red, part(p, .34f, .55f)));
  }

  private void arrow(float x, float y, int direction, int tint) {
    s.line(x, y - 9 * direction, x, y + 9 * direction, 2.9f, tint);
    s.line(x - 7, y + 2 * direction, x, y + 9 * direction, 2.9f, tint);
    s.line(x + 7, y + 2 * direction, x, y + 9 * direction, 2.9f, tint);
  }

  private void exchange(float x, float y, float p) {
    float t = part(p, .65f, 1);
    arrow(x - 6, y - 9 + 9 * part(p, 0, .53f), 1, fade(red, 1 - t));
    arrow(x + 6, y + 15 * (1 - part(p, .31f, .72f)), -1,
        fade(GameChart.result(this, true), 1 - t));
    Icon.SWAP.draw(s, x, y, SIZE, fade(muted, t));
  }

  private boolean substitute(Side team, Moment event, float y, float p) {
    // The first participant in the event is not always the incoming player.
    // Reuse only pairs verified against the starting XI and all roster changes.
    if (team.field == null || event.id.isEmpty()) return false;
    Player[] pair = team.field.exchanges.get(event.id);
    if (pair == null || pair[0].en.isEmpty() || pair[1].en.isEmpty()) return false;
    float enter = out(p, .02f, .38f), leave = part(p, .53f, .92f), close = part(p, .78f, 1);
    float a = y + 34 * (1 - enter), b = y + 34 * leave;
    s.clip(506, y - 34, 402, 68);
    float first = 538 - 22 * close;
    arrow(717, b, 1, fade(red, 1 - leave));
    left(pair[0].en, 732, b, 171, 25, fade(ink, 1 - leave));
    arrow(first - 15, a, -1, fade(GameChart.result(this, true), enter * (1 - close)));
    left(pair[1].en, first, a, 161 + 196 * close, 25, fade(ink, enter * (1 - close)));
    if (close > 0) left(event.en, 516, y, 389, 26, fade(ink, close));
    s.restoreClip();
    return true;
  }

  private void roll(float x, float y, float t, boolean header, int tone) {
    float u = (1 - t) * (1 - t), h = bounce(1 - u);
    float dy = header ? -21 * u - 5 * (float) Math.sin(Math.PI * 2 * u) : -8 * h;
    s.vector(Icon.BALL.path, x - 42 * u, y + dy, SIZE * (1 + .33f * h), Icon.BALL.stroke,
        fade(tone, out(t, 0, .09f)), -180 * u);
  }

  private void shield(float x, float y, float p, boolean saved, int tone) {
    float k = 1 - part(p, .04f, .51f);
    x -= 1.3f * bounce((p - .49f) / .25f) + 7.4f * k;
    int color = fade(tone, out(p, 0, .12f));
    float dy = saved ? 4 * k : 0;
    s.vector(LEFT_HALF, x - 12 * k, y - dy, SIZE, 2, color, 0);
    s.vector(RIGHT_HALF, x + 12 * k, y + dy, SIZE, 2, color, 0);
    path(new float[] {x - 4, y, x - 1, y + 3, x + 4, y - 3}, part(p, .48f, .95f), 2, tone);
  }

  private void target(float x, float y, float p, int dir, int tone) {
    float outer = 1 - out(p, 0, .5f), inner = 1 - out(p, .1f, .55f);
    float r = 9.36f + 6 * outer + 1.55f * bounce((p - .71f) / .25f);
    arc(x, y, r, dir > 0 ? 180 : 0, 360 * part(p, 0, .43f), 2, tone);
    arc(x - dir * 5 * inner, y, 4.68f + 2 * inner, dir > 0 ? 0 : 180,
        360 * part(p, .1f, .49f), 2, tone);
    float away = 1 - part(p, .32f, .74f);
    int color = fade(tone, part(p, .2f, .39f));
    x += 5 * away;
    y -= 10 * away;
    s.line(x, y, x + 9, y - 9, 2, color);
    s.line(x + 6, y - 9, x + 9, y - 9, 2, color);
    s.line(x + 9, y - 6, x + 9, y - 9, 2, color);
  }

  private void post(float x, float y, float p, int dir, int tone) {
    float d = 1 - unit(p / .42f), b = unit((p - .42f) / .39f);
    float change = part(p, .71f, .94f);
    int frame = fade(tone, gate(p, .02f, .17f, .6f, .78f));
    s.line(x - 16, y - 16, x + 13, y - 16, 2.45f, frame);
    s.line(x + 13, y - 16, x + 13, y + 14, 2.45f, frame);
    disc(x + (dir > 0 ? -6 - 20 * d + 11 * b : 7 - 30 * d - 14 * b),
        y + (dir > 0 ? -10 + 22 * d + 19 * b : -3 - 6 * d + 5 * b),
        4.9f, fade(tone, (1 - change) * out(p, 0, .105f)));
    Icon.TARGET.draw(s, x, y, SIZE * (.86f + .14f * change), fade(tone, change));
  }

  private void miss(float x, float y, float p, int dir, int tone) {
    float f = part(p, .07f, .69f);
    int frame = fade(tone, gate(p, 0, .15f, .57f, .79f));
    s.line(x + dir * 8, y - 6, x - dir * 6, y - 6, 2.2f, frame);
    s.line(x - dir * 6, y - 6, x - dir * 6, y + 8, 2.2f, frame);
    s.line(x - dir * 6, y + 8, x + dir * 7, y + 8, 2.2f, frame);
    arc(x + dir * (-27 + 41 * f), y + 12 - 24 * f - 11 * bounce(.92f * f), 3.9f, 0, 360,
        2.2f, fade(tone, gate(p, 0, .12f, .58f, .73f)));
    Icon.PASS.draw(s, x, y, SIZE, fade(tone, part(p, .63f, .87f)));
  }

  private void deflection(float x, float y, float p, int dir, int tone) {
    float r = unit((p - .04f) / .36f), q = unit((p - .4f) / .48f);
    s.line(x + dir * 16, y - 12, x + dir * 17.5f, y + 5, 2.6f,
        fade(tone, gate(p, .05f, .27f, .52f, .75f)));
    s.vector(Icon.BALL.path, x + dir * (-4 + 13 * r - 9 * q), y + 14 - 18 * r - 9 * bounce(q) + 4 * q,
        lerp(16, SIZE, part(p, .6f, .955f)), Icon.BALL.stroke,
        fade(tone, part(p, .015f, .14f)), dir * 109 * (r - q));
  }
}
