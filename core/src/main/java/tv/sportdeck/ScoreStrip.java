package tv.sportdeck;

import static tv.sportdeck.Surface.*;
import static tv.sportdeck.CueInk.*;

/** A broadcast clock and the provider timestamp must never look like the same clock. */
final class ScoreStrip {
  static final int WIDTH = 1160, HEIGHT = 104, EXTENDED = 166;
  private final WatchSession session;
  private final boolean en;
  private final CompanionScore row;
  private final boolean editing;
  private final int seconds;
  private static final VectorPath DIAL = new VectorPath(
      "M20 13.5 C20 24 4 24 4 13.5 C4 3 20 3 20 13.5 Z M10 2 L14 2 M12 2 L12 5 M18 8 L20.5 5.5");

  ScoreStrip(WatchSession session, boolean en, long at, boolean adjusting) {
    this.session = session;
    this.en = en;
    seconds = session.delay;
    row = new CompanionScore(session, session.current, at, en);
    editing = adjusting && !session.viewer.protectedScore(row.game);
  }

  int height() {
    return editing ? EXTENDED : HEIGHT;
  }

  private String delay() {
    return (en ? "Score delay   " : "比分延迟   ") + seconds + " s";
  }

  String spoken() {
    return row.league
        + "  "
        + row.game.teamAt(0).name(en)
        + "  "
        + (row.revealed ? row.center : "")
        + "  "
        + row.game.teamAt(1).name(en)
        + "  "
        + row.status
        + (row.updated.isEmpty() ? "" : (en ? "   Data " : "   数据 ") + row.updated)
        + (editing ? "  " + delay() : "");
  }

  void draw(Surface s) {
    draw(s, 1, seconds, 1);
  }

  // #71. Reveal the plate from the score outwards. Reversing the same timeline closes it.
  void draw(Surface s, float exposure, int previous, float change) {
    float reach = part(exposure, .03f, .52f);
    float left = 350 * (1 - reach), right = lerp(570, WIDTH, reach);
    s.tint(left, 0, right-left, height(), 26, 0xf61b3555, 0xf5102036);
    final int light = 0xfff7faff, blue = 0xff95dcff;
    Match game = row.game;
    // This overlay always uses its own dark broadcast plate, even in a light board.
    if (exposure > .76f) {
      if (!BadgePainter.leagueImage(s, true, game.league, game, 53, 52, 82)) {
        TextFit.line(s, game.league.tile(en), 53, 52, 86, 24, true, CENTER, blue);
      }
      s.line(104, 20, 104, 84, 2, 0x48accdeb);
    }
    for (int i = 0; i < 2; i++) {
      int cx = i == 0 ? 166 : 755;
      if (exposure > .54f && !BadgePainter.crest(s, session.names, true, row.game.teamAt(i), cx, 52, 76, 72))
        Icon.JERSEY.draw(s, cx, 52, 43, blue);
      if (exposure > .26f)
        TextFit.line(s, i == 0 ? row.left : row.right, i == 0 ? 278 : 642, 52, 133, 32,
            true, CENTER, fade(light,part(exposure,.26f,.51f)));
    }
    TextFit.line(
        s,
        row.revealed ? row.center : row.status,
        460,
        52,
        209,
        row.revealed ? 56 : 26,
        true,
        CENTER,
        light);
    if (exposure <= .76f) return;
    s.line(815, 20, 815, 84, 2, 0x48accdeb);
    int cy = row.updated.isEmpty() ? 52 : 36;
    (row.revealed ? Icon.CLOCK : Icon.SHIELD).draw(s, 857, cy, 30, blue);
    TextFit.line(s, row.revealed ? row.status : row.league, 887, cy, 246, 29, true, LEFT, light);
    if (!row.updated.isEmpty()) {
      Icon.SYNC.draw(s, 857, 73, 21, blue);
      TextFit.line(
          s, (en ? "Data  " : "数据  ") + row.updated, 887, 73, 246, 23, false, LEFT, 0xffb8d2ed);
    }
    if (!editing) return;
    s.line(28, 104, WIDTH - 28, 104, 1, 0x48accdeb);
    if (change >= 1 || previous == seconds) {
      Icon.TIMER.draw(s, 325, 135, 30, blue);
      TextFit.line(s, delay(), 356, 135, 271, 27, true, LEFT, light);
    } else calibrate(s, previous, change, light, blue);
    for (int i = 0; i < 2; i++) {
      int x = 681 + i * 131;
      s.box(x - 22, 115, 44, 40, 11, 0xff2d4f78);
      (i == 0 ? Icon.LEFT : Icon.RIGHT).draw(s, x, 135, 26, light);
      TextFit.line(s, i == 0 ? "−1 s" : "+1 s", x + 33, 135, 80, 26, true, LEFT, blue);
    }
  }

  // #38. The delay can change independently of the score. Only changed columns roll.
  private void calibrate(Surface s, int previous, float t, int light, int blue) {
    s.vector(DIAL, 325, 135, 30, Icon.TIMER.stroke, blue, 0);
    int dir = Integer.signum(seconds - previous);
    double angle = Math.toRadians(40.6 - dir * 36 * (1 - ease(t)));
    s.line(325, 136.875f, 325 + 5.8f * (float)Math.sin(angle),
        136.875f - 5.8f * (float)Math.cos(angle), 2.4f, blue);
    String prefix = en ? "Score delay   " : "比分延迟   ";
    String a = Integer.toString(previous), b = Integer.toString(seconds);
    int count = Math.max(a.length(), b.length());
    float digit = s.measure("0",27,true);
    TextFit.line(s, prefix, 356, 135, 188, 27, true, LEFT, light);
    float x = 356 + Math.min(188, s.measure(prefix,27,true));
    float u = part(t,.10f,.82f);
    s.clip(x-2,116,count*digit+4,38);
    for (int i=0; i<count; i++) {
      int old = i - count + a.length(), next = i - count + b.length();
      float at = x + digit*(i+.5f) - digit*(count-b.length())*u;
      boolean same = old>=0 && next>=0 && a.charAt(old)==b.charAt(next);
      int index = u<.5f ? old : next;
      if (index<0) continue;
      char digitChar = (u<.5f ? a : b).charAt(index);
      float rise = same ? 0 : (u<.5f ? -u : 1-u)*dir*10;
      int tint = same ? light : Painter.blend(light,blue,(float)Math.sin(Math.PI*u));
      s.label(String.valueOf(digitChar),at,135+rise,27,true,CENTER,tint);
    }
    s.restoreClip();
    s.label(" s", x+(count-(count-b.length())*u)*digit,135,27,true,LEFT,light);
  }
}
