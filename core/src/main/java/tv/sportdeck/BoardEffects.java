package tv.sportdeck;

import static tv.sportdeck.MotionTimeline.*;

import java.util.List;

final class BoardEffects extends Painter {
  BoardEffects(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void restore(Match m, float x, float y, float w) {
    float u = 1 - smooth(d.motion.restore(m.key));
    if (u > 0) s.box(x + w * (1 - u) / 2, y, w * u, 4, 2, alpha(blue, (int) (245 * u)));
  }

  LiveMoments.Change recent(Match m) {
    LiveMoments.Change c = d.moments.recent(m, now);
    return d.archived() || d.menu.active() || d.boards.stale(m, now) ? null : c;
  }

  void net(Match m, boolean small) {
    LiveMoments.Change c = recent(m);
    s.scoreSource(c, en);
    Step change =
        d.motion.change("net/" + m.key, m.displayScore(), c != null && c.goal() >= 0 ? 460 : 0);
    if (c == null || c.goal() < 0) return;
    int side = c.goal();
    float x = small ? 646 + 628 * side : 410 + 1100 * side, y = small ? 230 : 358;
    float h = small ? 73 : 99;
    if (change.part < 1 && change.prior != null) {
      float wave = (float) Math.sin(change.part * Math.PI);
      int color = alpha(blue, (int) (178 * wave));
      for (int j = -5; j <= 5; j++) {
        float dx = x + j * h * .26f, dy = y + j * h * .18f;
        float push = (side == 0 ? -1 : 1) * wave * h * .5f * (1 - j * j / 32f);
        s.line(dx, y - h, dx + push, y, 2, color);
        s.line(dx + push, y, dx, y + h, 2, color);
        s.line(x - h * 1.33f, dy, x, dy + j * wave * 3, 2, color);
        s.line(x, dy + j * wave * 3, x + h * 1.33f, dy, 2, color);
      }
    }
    if (!small) mid(t("进球", "Goal"), x, 229, 168, 26, blue);
  }

  void status(Match m, String status, boolean live) {
    MatchAccent accent = MatchAccent.forGame(d, m, now);
    if (accent == MatchAccent.CLOSE) status = t("决胜时刻  ·  ", "Close finish  ·  ") + status;
    float width = Math.min(510, s.measure(status, ViewerType.size(d, 27), true) + 84);
    Step phase = d.motion.change("phase/" + m.key, m.state, recent(m) != null ? 240 : 0);
    boolean finish = phase.prior == Match.State.LIVE && m.state == Match.State.FINAL;
    if (finish) width = mix(404, width, phase.ease());
    s.box(960 - width / 2, 469, width, 54, 27, live ? 0xffbe1639 : card);
    if (!new ClockCues(this, m).paint(status, width, live))
      centered(statusIcon(m), status, 960, 496, width - 34, 27, live ? WHITE : ink);
    accent.trim(this, m, 496, width, false);
  }

  void corner(Match m, WallLayout b) {
    if (d.page != Deck.Page.HOME
        || !d.library.pins.contains(m.key)
        || d.library.pins.indexOf(m.key) >= d.library.capacity()) return;
    Step pin = d.motion.reveal("pin/" + m.key, true, 210);
    float k = pin.portion(0, .75f), x = b.x + b.width - 9, y = b.y + 7, w = 44 * k;
    if (k > 0) s.polygon(new float[] {x - w - 9, y, x - 9, y, x, y + 9, x, y + 9 + w}, blue);
    if (k > .6f) {
      float px = x - 13 * pin.ease(), py = y + 13 * pin.ease();
      s.line(px - 6, py + 6, px + 3, py - 3, 3, bg);
      s.line(px - 4, py - 5, px + 4, py + 3, 5, bg);
    }
  }

  void delta(Match m, WallLayout b, boolean active) {
    LiveMoments.Change c = recent(m);
    Step ribbon =
        d.motion.change("ribbon/" + m.key, m.displayScore(), active && c != null ? 300 : 0);
    if (c == null) return;
    long age = now - c.at;
    for (int slot = 0; slot < 2; slot++) {
      int diff = c.delta(slot);
      if (diff == 0) continue;
      float y = b.y + (b.height == 671 ? 242 + slot * 217 : 147 + slot * 91);
      float size = b.height == 671 ? 86 : 53;
      float scoreWidth = s.measure(String.valueOf(m.teamAt(slot).score), size, true);
      float x = b.x + b.width - (b.height == 671 ? 44 : 32) - scoreWidth - 38;
      int tint = c.delta(0) < 0 || c.delta(1) < 0 ? orange : blue;
      mid((diff > 0 ? "+" : "") + diff, x, y, 65, 21, tint);
      if (active && age < 300 && d.animated()) {
        float p = ribbon.part;
        float length = 80 * smooth(p * 2);
        if (p < 1)
          s.box(b.x + 5, y - length / 2, 6, length, 3, alpha(tint, (int) (235 * (1 - p * p))));
      }
    }
  }

  boolean exchange(List<Match> games, int start, int slot) {
    float p = d.motion.swapProgress();
    if (p >= 1 || !games.get(start).key.equals(d.motion.swapSide)) return false;
    int second = 0;
    for (int n = 1; n < 3 && start + n < games.size(); n++)
      if (games.get(start + n).key.equals(d.motion.swapMain)) second = n;
    if (second == 0 || slot != 0 && slot != second) return false;
    boolean main = slot == 0;
    Match m = games.get(start + slot);
    WallLayout a = new WallLayout(3, main ? second : 0), b = new WallLayout(3, slot);
    float fold = smooth(p / .27f),
        slide = smooth((p - .27f) / .46f),
        unfold = smooth((p - .73f) / .27f);
    float f = fold - unfold;
    float track = (second == 1 ? 279 : 629) + (main ? 0 : 162);
    float x = mix(a.x, b.x, slide), y = mix(mix(a.y, track, fold), b.y, unfold);
    float w = mix(mix(a.width, 600, fold), b.width, unfold);
    float h = mix(mix(a.height, 148, fold), b.height, unfold);
    panelBox(x, y, w, h, 27);
    if (main) {
      s.lockFocus();
      ring(x, y, w, h, 27);
    }
    for (int i = 0; i < 2; i++) {
      Match.Team team = m.teamAt(i);
      float cy = y + h * (i == 0 ? .31f : .69f);
      float size = 42 + (1 - f) * Math.min(72, h * .12f);
      badge(team, x + 42 + size / 2, cy, size);
      left(team.name(en), x + 70 + size, cy, w - size - 250, 32, ink);
      right(m.scored() ? String.valueOf(team.score) : "–", x + w - 40, cy, 120, 44, ink);
    }
    return true;
  }

  void calendar() {
    float p = d.motion.dayPart();
    if (p >= 1) return;
    float t = smooth(p);
    float x = mix(d.motion.dayX, 1090, t), y = mix(d.motion.dayY, 207, t);
    float w = mix(129, 58, t);
    s.box(x - w / 2, y - 36, w, 72, 18, blue);
    mid(d.motion.day, x, y, w - 4, 30, bg);
  }

  void date(String key, String value, float x, float y, float width, int size, boolean icon) {
    Step flip = d.motion.change("date/" + key, value, 175);
    if (flip.prior != null) {
      s.clip(x - 2, y - 20, width + 6, 40);
      dateLabel((String) flip.prior, x, y - flip.ease() * 42, width, size, icon);
      dateLabel(value, x, y + (1 - flip.ease()) * 42, width, size, icon);
      s.restoreClip();
    } else dateLabel(value, x, y, width, size, icon);
  }

  private void dateLabel(String v, float x, float y, float width, int size, boolean icon) {
    if (icon) heading(Icon.CALENDAR, v, x, y, width, size, blue);
    else left(v, x, y, width, size, blue);
  }
}
