package tv.sportdeck;

import static tv.sportdeck.Studio.*;
import static tv.sportdeck.Surface.*;

/** Binds only the seven visible records. Competition trophies belong to the large preview. */
final class CenterRows extends Painter {
  private final Studio ui;
  private final Screen screen;

  CenterRows(Surface surface, Deck deck, long now) {
    super(surface, deck, now);
    ui = d.studio;
    screen = ui.screen;
  }

  void heading() {
    switch (screen.view) {
      case FIND:
      case SEARCH:
      case LEAGUES:
        heading(Icon.SEARCH, t("数据检索", "Sports data"), 88, 84, 650, 30, blue);
        break;
      case APPEARANCE:
      case TEAM:
      case TONIGHT:
        heading(Icon.CALENDAR, t("赛历", "Calendar"), 88, 84, 650, 30, blue);
        break;
      case PERSON:
      case RACE:
      case RECENT:
      case TARGET:
        heading(Icon.TABLE, t("数据档案", "Profiles & stats"), 88, 84, 650, 30, blue);
        break;
      case BRACKET:
        heading(Icon.BRACKET, t("淘汰赛", "Knockouts"), 88, 84, 650, 30, blue);
        break;
      case FOLLOW:
      case UPDATES:
        heading(Icon.STAR, t("我的关注", "Following"), 88, 84, 650, 30, blue);
        break;
      default:
        String section = ui.selected() == null ? "" : ui.selected().section;
        heading(
            Icon.CENTER_HUB,
            t("观赛中心", "Game Center") + (section.isEmpty() ? "" : "   /   " + section),
            88,
            84,
            650,
            30,
            blue);
    }
  }

  String caption() {
    if (screen.view == View.FIND) return t("按名称、赛事或日期查找", "Names, competitions and dates");
    if (screen.view == View.LEAGUES) return League.ALL.size() + t(" 项赛事", " competitions");
    return ui.caption;
  }

  void draw(int begin, boolean filtered) {
    for (int i = begin; i < Math.min(ui.rows.size(), begin + 7); i++) {
      Row row = ui.rows.get(i);
      float x = 784, y = filtered ? 224 + (i - begin) * 105 : 145 + (i - begin) * 116, w = 1046;
      boolean active = i == screen.cursor;
      int accent = tone(row);
      if (active) {
        control(x, y, w, 99, 26, false);
        if (d.glass()) s.box(x, y, w, 99, 26, alpha(accent, dark ? 28 : 15));
        ring(x, y, w, 99, 26);
      } else {
        s.box(x, y, w, 99, 26, card);
      }
      int inset = mark(row, i, x, y + 50, active, accent);
      float valueW = row.value.isEmpty() ? 0 : Math.min(294, s.measure(row.value, 31, true) + 10);
      float textW = w - inset - (valueW == 0 ? 65 : valueW + 61);
      left(row.name, x + inset, y + (row.note.isEmpty() ? 50 : 34), textW, 32, ink);
      if (!row.note.isEmpty()) text(row.note, x + inset, y + 71, textW, 24, false, LEFT, muted);
      if (valueW > 0) right(row.value, x + w - 34, y + 50, valueW, 31, active ? blue : ink);
      else if (row.select != null)
        Icon.RIGHT.draw(s, x + w - 37, y + 50, 27, active ? blue : muted);
    }
  }

  private int tone(Row row) {
    switch (row.icon) {
      case PULSE:
      case LIVE:
      case WARNING:
      case DELETE:
        return red;
      case STAR:
      case STARRED:
      case CUP:
      case PODIUM:
        return dark ? 0xffffce72 : 0xff85500b;
      case GRID:
      case CALENDAR:
      case BRACKET:
        return dark ? 0xff71ddd5 : 0xff006960;
      default:
        return blue;
    }
  }

  private int mark(Row row, int index, float x, float cy, boolean active, int accent) {
    if (row.game != null && row.icon != Icon.DELETE && screen.bracket == null) {
      badge(row.game.teamAt(0), x + 50, cy, 54);
      badge(row.game.teamAt(1), x + 107, cy, 54);
      return 151;
    }
    float cx = x + 53;
    Subject who = row.subject;
    if (who != null && row.icon != Icon.STAR && row.icon != Icon.STARRED) {
      if (who.player != null) {
        disc(cx, cy, 34, blend(card, blue, .12f));
        if (portrait(who.league, who.player, cx, cy, 68) != Portrait.READY)
          Icon.JERSEY.draw(s, cx, cy, 42, blue);
      } else if (who.team != null) badge(who.team, cx, cy, 61);
      else competition(who.league, cx, cy, 63);
    } else {
      disc(cx, cy, 32, alpha(accent, active ? 41 : 24));
      if (active) s.movable(row.icon, cx, cy, 39, accent);
      else row.icon.draw(s, cx, cy, 37, accent);
    }
    return 100;
  }

  void competition(League l, float cx, float cy, float size) {
    if (competitionBadge(l, cx, cy, size)) return;
    Trophy trophy = Trophy.find(l.key);
    if (l == League.LIGUE_1) Trophy.modernCup(s, cx, cy, size * .84f, dark);
    else if (trophy != null) trophy.outline(s, cx, cy, size * .84f, dark);
    else (l.basketball() ? Icon.BASKETBALL : Icon.BALL).draw(s, cx, cy, size * .76f, muted);
  }
}
