package tv.sportdeck;

/** The editor keeps each slot number on its own side of a moving divider. */
final class WallCues extends CueInk {
  private final int count;
  private final float pinTime, swapTime;
  private final String[] prior;

  WallCues(Painter p) {
    super(p);
    count = d.library.capacity();
    StringBuilder pins = new StringBuilder();
    for (int i = 0; i < count; i++) pins.append(key(i)).append('|');
    String state = pins.toString();
    pinTime = cue(112, state, 615, false);
    swapTime = cue(78, state, 640, false);
    String before = previousCue(78);
    prior = before.isEmpty() ? null : before.split("[|]", -1);
  }

  private String key(int i) {
    return i < d.library.pins.size() ? d.library.pins.get(i) : "";
  }

  private boolean edited(int i) {
    return prior != null && prior.length == count + 1 && !prior[i].equals(key(i));
  }

  private void pin(float x, float y, boolean pinned, int color, float size) {
    float k = pinned ? pinTime : 1 - pinTime;
    float angle = -26 * (1 - part(k, .09f, .62f));
    float lift = -size * .74f * (1 - part(k, .22f, .66f));
    lift += size * .1f * (float) Math.sin(Math.PI * part(k, .66f, .9f));
    s.vector(Icon.PIN.path, x, y + lift, size, Icon.PIN.stroke, fade(color, part(k, 0, .22f)), angle);
  }

  void small(float cx, float cy, int color) {
    for (int i = 0; i < count; i++) {
      WallLayout v = new WallLayout(count, i);
      float x = cx + (v.x - 960) * .094f, y = cy + (v.y - 614) * .135f;
      float width = v.width * .094f - 3, height = v.height * .135f - 3;
      boolean pinned = !key(i).isEmpty();
      boolean moving = edited(i) && pinTime < 1;
      int rest = i == 0 ? 185 : 70;
      float k = pinned ? 1 : 0;
      if (moving) k = part(pinned ? pinTime : 1 - pinTime, .3f, .73f);
      s.box(x, y, width, height, 7, alpha(color, (int) lerp(rest, 255, k)));
      if (moving) pin(x + width / 2, y + height / 2, pinned, card, 25);
      else if (pinned) Icon.PIN.draw(s, x + width / 2, y + height / 2, 25, card);
    }
  }

  static void director(Painter p, float cx, float cy, int color) {
    boolean on = p.d.library.smart;
    float t = p.cue(113, on ? "on" : "off", 620, false);
    float k = part(on ? t : 1 - t, .08f, .87f);
    int inactive = blend(p.card, p.muted, .55f);
    p.s.box(cx - 69, cy - 36, 138, 72, 36, inactive);
    if (k > 0) {
      p.s.clip(cx - 69, cy - 36, k * 138, 72);
      p.s.box(cx - 69, cy - 36, 138, 72, 36, color);
      p.s.restoreClip();
    }
    if (k > 0) Icon.CHECK.draw(p.s, cx - 28, cy, 34, fade(p.card, k));
    if (k < 1) Icon.PAUSE.draw(p.s, cx + 28, cy, 34, fade(p.card, 1 - k));
    float x = cx - 33 + 66 * k;
    p.disc(x, cy, 29, WHITE);
    if (t < 1)
      p.s.vector(Icon.BASKETBALL.path, x, cy, 42, Icon.BASKETBALL.stroke,
          fade(BLACK, (float) Math.sin(Math.PI * t)), 160 * k - 9);
  }

  private static float cx(int n, int i) {
    WallLayout v = new WallLayout(n, i);
    return 121 + (v.x + v.width * .5f - 88) * .335f;
  }

  private static float cy(int n, int i) {
    WallLayout v = new WallLayout(n, i);
    return 489 + (v.y + v.height * .5f - 279) * .335f;
  }

  private boolean chosen(int i) {
    return i == d.studio.screen.cursor - 2;
  }

  private void cell(int i, float x, float y, float w, float h) {
    if (w > 0 && h > 0) s.box(x, y, w, h, Math.min(15, Math.min(w,h)/2), chosen(i) ? blue : soft);
  }

  private void label(int i, float x, float y, float a, float lift) {
    if (a <= 0) return;
    boolean pinned = !key(i).isEmpty();
    int fg = fade(chosen(i) ? bg : ink, a);
    if (pinTime < 1 && edited(i) && prior[i].isEmpty() == pinned) {
      pin(x - 15, y, pinned, fg, 33);
      float k = part(pinned ? pinTime : 1 - pinTime, .08f, .39f);
      Icon.GRID.draw(s, x - 15, y, 30, fade(fg, 1 - k));
      mid(String.valueOf(i + 1), x + 18, y, 39, 30, fg);
    } else centered(pinned ? Icon.PIN : Icon.GRID, String.valueOf(i + 1), x, y - lift, 150, 30, fg);
  }

  // Layout changes use native rectangles and unscaled vector labels.
  private void split(int from, float t) {
    float k = part(t, .03f, .93f);
    float base = 489, bottom = 713.8f;
    if (from == 2 && count == 3) {
      float wide = lerp(286.76f, 351.75f, k), right = 121 + wide + 10.4f;
      float w = 705 - right, q = part(t, .26f, .94f);
      cell(0, 121, base, wide, 224.8f);
      cell(1, right, base, w, 224.8f - 117.25f * q);
      cell(2, right, bottom - 107.55f * q, w, 107.55f * q);
      label(0, 121 + wide / 2, 601.4f, 1, 0);
      label(1, right + w / 2, 601.4f - 58.625f * q, 1, 0);
      label(2, right + w / 2, bottom - 53.775f * q, part(q, .6f, .96f), 0);
      return;
    }
    boolean two = count == 2;
    float f = two ? 1 - k : k;
    float w = lerp(two ? 286.76f : 351.75f, 188.27f, f);
    float middle = lerp(two ? 286.76f : 221.77f, 188.27f, f);
    float right = 121 + w + middle + 19.5f;
    float h = 224.8f - 117.25f * f, lower = bottom - 107.55f * f;
    cell(0, 121, base, w, h);
    cell(1, 131 + w, base, middle, two ? h : 107.55f);
    cell(2, right, base, 705 - right, two ? h : 107.55f);
    cell(3, 121, lower, w, 107.55f * f);
    cell(4, 131 + w, two ? lower : 606.25f, middle, two ? 107.55f*f : 107.55f);
    cell(5, right, lower, 705 - right, 107.55f*f);
    label(0, 121 + w / 2, base + h / 2, 1, 0);
    label(1, 131 + w + middle / 2, base + (two ? h : 107.55f) / 2, 1, 0);
    if (two) label(2, (right + 705) / 2, base + h / 2, part(f, .48f, .93f), 0);
    else {
      float x = lerp(cx(3, 2), cx(6, 2), part(f, .05f, .59f));
      float y = lerp(cy(3, 2), cy(6, 2), part(f, .42f, .91f));
      s.box(x - 37, y - 21, 74, 42, 9, soft);
      label(2, x, y, 1, 0);
    }
    for (int i = 3; i < 6; i++) label(i, cx(6, i), cy(6, i), part(f, .61f, .98f), 0);
  }

  void editor() {
    float t = cue(77, String.valueOf(count), 563, false);
    String old = previousCue(77);
    if (!old.isEmpty() && t < 1) {
      int from = Integer.parseInt(old);
      if (from == 2 && count == 3 || from == 3 && count == 6 || from == 6 && count == 2) {
        split(from, t);
        return;
      }
    }
    float rise = part(swapTime, 0, .18f) * (1 - part(swapTime, .82f, 1));
    for (int i = 0; i < count; i++) {
      WallLayout slot = new WallLayout(count, i);
      float x = 121 + (slot.x - 88) * .335f, y = 489 + (slot.y - 279) * .335f;
      cell(i, x, y, slot.width * .335f, slot.height * .335f);
      label(i, cx(count, i), cy(count, i), 1, edited(i) && !prior[i].isEmpty() && !key(i).isEmpty() ? 23 * rise : 0);
    }
    if (rise <= 0) return;
    for (int i = 0; i < count; i++) {
      if (!edited(i) || key(i).isEmpty()) continue;
      for (int j = 0; j < count; j++) {
        if (i == j || !key(i).equals(prior[j])) continue;
        Match m = d.boards.match(key(i));
        if (m == null) continue;
        float k = part(swapTime, .15f, .85f);
        float x = lerp(cx(count,j), cx(count,i), k);
        float bend = (float) Math.sin(Math.PI*k);
        // Travel on separate arcs without obscuring either slot label at the endpoints.
        float y = lerp(cy(count,j), cy(count,i), k) + 24 + (i < j ? -40 : 40) * bend;
        if (Math.abs(cx(count,i)-cx(count,j)) < 1) {
          x += (i < j ? -62 : 62) * bend;
          y = lerp(cy(count,j), cy(count,i), k) + 24;
        }
        s.box(x-50, y-25, 100, 50, 25, fade(card,rise));
        s.border(x-50, y-25, 100, 50, 25, 1.7f, fade(blue,rise));
        badge(m.teamAt(0), x-21, y, 40);
        badge(m.teamAt(1), x+21, y, 40);
      }
    }
  }
}
