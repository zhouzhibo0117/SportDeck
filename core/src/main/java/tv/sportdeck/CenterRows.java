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
        break;
      case SEARCH:
      case LEAGUES:
        heading(Icon.SEARCH, t("搜索", "Search"), 88, 84, 650, 30, muted);
        break;
      case APPEARANCE:
      case TEAM:
      case TONIGHT:
        heading(Icon.CALENDAR, t("赛历", "Calendar"), 88, 84, 650, 30, muted);
        break;
      case PERSON:
      case RACE:
      case RECENT:
      case TARGET:
        heading(Icon.TABLE, t("数据档案", "Profiles & stats"), 88, 84, 650, 30, muted);
        break;
      case BRACKET:
        heading(Icon.BRACKET, t("淘汰赛", "Knockouts"), 88, 84, 650, 30, muted);
        break;
      case FOLLOW:
      case UPDATES:
        heading(Icon.STAR, t("我的关注", "Following"), 88, 84, 650, 30, muted);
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
            muted);
    }
  }

  String caption() {
    if (screen.view == View.FIND) return "";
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
      if (row.visual != null && row.visual.draw(this, x, y, w, 99, active)) continue;
      int inset = mark(row, i, x, y + 50, active, accent);
      float valueW = row.value.isEmpty() ? 0 : Math.min(294, s.measure(row.value, 31, true) + 10);
      float textW = w - inset - (valueW == 0 ? 65 : valueW + 61);
      if (row.metrics != null && !row.metrics.isEmpty()) {
        float width = Math.min(row.metrics.size() * 100f, textW * .56f);
        ProfileLabels.draw(this, row.metrics, x + inset + textW - width, width, y + 13, 74, true);
        textW -= width + 15;
      }
      left(row.name, x + inset, y + (row.note.isEmpty() ? 50 : 34), textW, 32, ink);
      if (!row.note.isEmpty()) text(row.note, x + inset, y + 71, textW, 24, false, LEFT, muted);
      if (valueW > 0) right(row.value, x + w - 34, y + 50, valueW, 31, ink);
      else if (row.select != null)
        Icon.RIGHT.draw(s, x + w - 37, y + 50, 27, active ? blue : muted);
    }
  }

  private int tone(Row row) {
    switch (row.icon) {
      case PULSE:
      case LIVE:
      case CARD:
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
        ViewerType.player(this, who.league, who.player, cx, cy, 68);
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
    if (trophy != null) trophy.outline(s, cx, cy, size * .84f, dark);
    else (l.basketball() ? Icon.BASKETBALL : Icon.BALL).draw(s, cx, cy, size * .76f, muted);
  }
}
