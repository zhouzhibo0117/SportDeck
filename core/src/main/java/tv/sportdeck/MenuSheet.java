package tv.sportdeck;

import static tv.sportdeck.Surface.*;

/** A sheet keeps the highlighted row separate from the currently applied choice. */
final class MenuSheet extends Painter {
  private final QuickMenu menu;
  private final MenuLayout bounds;
  private final int green;

  MenuSheet(Surface s, Deck d, long now) {
    super(s, d, now);
    menu = d.menu;
    bounds = new MenuLayout(menu);
    green = dark ? 0xff74e2bf : 0xff006d58;
  }

  void draw() {
    int y = bounds.top, h = bounds.bottom - y;
    s.box(0, 0, 1920, 1080, 0, dark ? 0xb5050911 : 0x94081122);
    int accent = color(menu.symbol);
    if (d.glass()) {
      s.box(393, y + 14, 1134, h + 8, 55, alpha(BLACK, 56));
      s.box(398, y + 6, 1124, h + 4, 50, alpha(BLACK, 49));
      s.tint(400, y, 1120, h, 48, blend(card, accent, dark ? .094f : .062f), blend(card, bg, .48f));
      s.border(401, y + 1, 1118, h - 2, 47, 2, alpha(WHITE, dark ? 56 : 211));
    } else s.box(400, y, 1120, h, 48, card);
    disc(476, y + 61, 33, blend(card, accent, dark ? .21f : .12f));
    QuickMenu.Choice first = menu.items.get(0);
    if (menu.symbol == Icon.HISTORY && first.award != null && first.visual != null)
      HonourArt.draw(s, first.award, 476, y + 61, 62, dark);
    else menu.symbol.draw(s, 476, y + 61, 38, accent);
    left(menu.title, 531, y + 61, 784, 36, ink);
    if (bounds.weekday >= 0) {
      String[] names =
          en
              ? new String[] {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"}
              : new String[] {"一", "二", "三", "四", "五", "六", "日"};
      for (int day = 0; day < 7; day++)
        mid(names[day], 960 + (day - 3) * bounds.step, y + 217, 122, 25, day < 5 ? muted : blue);
    } else counter(y + 61);
    MotionTimeline.Step reveal = menu.yearAwards ? d.motion.awards(menu.revision) : null;
    float turn = bounds.weekday >= 0 ? cue(25, menu.title, 560, true) : 1;
    for (int k = 0; k < bounds.count; k++) {
      int index = bounds.first + k;
      QuickMenu.Choice item = menu.items.get(index);
      boolean active = index == menu.cursor;
      float x = bounds.x(k), top = bounds.y(k), w = bounds.width(k), height = bounds.height;
      float r = bounds.grid ? 20 : 25, cy = top + height / 2;
      int c = color(item.icon);
      if (active) {
        int base = blend(card, c, dark ? .27f : .14f);
        if (d.glass()) s.tint(x, top, w, height, r, blend(base, WHITE, dark ? .056f : .18f), base);
        else s.box(x, top, w, height, r, soft);
        focusRing(x, top, w, height, r);
      } else s.box(x, top, w, height, r, alpha(dark ? WHITE : BLACK, dark ? 10 : 9));
      if (item.visual != null && turn < 1 && index > 0) {
        int week = (index - 1 + bounds.weekday) / 7;
        float u = CueInk.part(turn, week * .112f, week * .112f + .43f);
        new GuideCues(this).day(item, x, top, w, height, active, u);
        continue;
      }
      if (item.visual != null && item.visual.draw(this, x, top, w, height, active)) continue;
      if (bounds.grid) {
        mid(item.label, x + w / 2, cy, w - (item.current ? 68 : 22), 31, active ? blue : ink);
        if (item.current) Icon.CHECK.draw(s, x + w - 23, cy, 22, green);
      } else if (reveal != null && reveal.part < 1) {
        float p = item.icon == Icon.MEDAL ? reveal.portion(0, .72f) : reveal.portion(.25f, 1);
        s.clip(x, top, w * p, height);
        row(item, x, cy, w, active, c);
        s.restoreClip();
      } else row(item, x, cy, w, active, c);
    }
    keys(bounds.bottom - 49);
  }

  private int color(Icon icon) {
    switch (icon) {
      case CUP:
      case MEDAL:
      case STAR:
      case BASKETBALL:
      case PODIUM:
        return orange;
      case CARD:
      case WARNING:
      case DELETE:
        return red;
      case CALENDAR:
      case HISTORY:
      case CLOCK:
      case CHECK:
      case TACTICS:
        return green;
      default:
        return blue;
    }
  }

  private void counter(float cy) {
    int n = menu.items.size();
    if (n <= 1) return;
    int page = menu.cursor + 1, total = n;
    if (bounds.grid) {
      int per = menu.columns * 5;
      page = 1 + menu.cursor / per;
      total = (n + per - 1) / per;
      if (total <= 1) return;
    }
    s.box(1344, cy - 23, 128, 46, 23, alpha(ink, 17));
    mid(page + "  /  " + total, 1408, cy, 114, 24, muted);
  }

  private void row(
      QuickMenu.Choice item, float x, float cy, float width, boolean active, int accent) {
    float end = x + width - 52;
    if (item.current) Icon.CHECK.draw(s, end + 17, cy, 30, green);
    else if (active) Icon.RIGHT.draw(s, end + 17, cy, 28, accent);
    float start = x + 54;
    if (!item.rank.isEmpty()) {
      mid(item.rank, start - 7, cy, 59, 29, active ? ink : muted);
      start += 64;
    }
    picture(item, start, cy, accent);
    start += 55;
    if (!item.value.isEmpty()) {
      float w = Math.min(290, s.measure(item.value, 26, true) + 38);
      s.box(end - w, cy - 23, w, 46, 18, blend(card, accent, dark ? .16f : .082f));
      mid(item.value, end - w / 2, cy, w - 24, 26, accent);
      end -= w + 26;
    }
    if (!item.detail.isEmpty()) {
      left(item.label, start, cy - 15, end - start, 30, ink);
      text(item.detail, start, cy + 18, end - start, 22, false, LEFT, muted);
    } else if (item.player != null || item.team != null) {
      teamLabel(item.label, start, cy, end - start, 31, ink);
    } else left(item.label, start, cy, end - start, 31, ink);
  }

  private void picture(QuickMenu.Choice item, float x, float y, int accent) {
    if (item.award != null) {
      HonourArt.draw(s, item.award, x, y, 68, dark);
    } else if (item.player != null) {
      disc(x, y, 33, blend(card, accent, .14f));
      ViewerType.player(this, item.league, item.player, x, y, 66);
    } else if (item.team != null) {
      badge(item.team, x, y, 62);
    } else if (competitionBadge(item.league, x, y, 55)) {
      return;
    } else if (item.league != null && Trophy.find(item.league.key) != null) {
      Trophy.find(item.league.key).draw(s, x, y, 62, dark);
    } else {
      disc(x, y, 30, blend(card, accent, dark ? .18f : .093f));
      item.icon.draw(s, x, y, 34, accent);
    }
  }

  private void keys(int y) {
    s.line(446, y - 42, 1474, y - 42, 1.5f, alpha(ink, 28));
    key(bounds.grid ? Icon.DPAD : Icon.UPDOWN, t("选择", "Select"), 454, y);
    if (!bounds.grid && menu.items.size() > MenuLayout.ROWS)
      key(Icon.LEFTRIGHT, t("上一项 / 下一项", "Previous / next"), 661, y);
    key(Icon.OK, menu.readOnly ? t("关闭", "Close") : t("确定", "Choose"), 1082, y);
    key(Icon.RETURN, t("返回", "Back"), 1301, y);
  }

  private void key(Icon icon, String label, int x, int y) {
    s.box(x, y - 19, 49, 38, 11, alpha(ink, 22));
    if (icon == Icon.OK) mid("OK", x + 24, y, 44, 20, ink);
    else icon.draw(s, x + 24, y, 30, ink);
    text(label, x + 62, y, icon == Icon.LEFTRIGHT ? 300 : 135, 23, false, LEFT, muted);
  }
}
