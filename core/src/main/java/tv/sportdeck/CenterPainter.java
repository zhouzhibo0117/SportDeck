package tv.sportdeck;

import static tv.sportdeck.Surface.*;

import java.util.*;

/** A contextual scoreboard and six previews, in the same order as D-pad navigation. */
final class CenterPainter extends Painter {
  private final Studio ui;

  CenterPainter(Surface surface, Deck deck, long now) {
    super(surface, deck, now);
    ui = d.studio;
  }

  void draw(Match game) {
    if (game != null) match(game);
    else heading(Icon.CENTER_HUB, t("观赛中心", "Game Center"), 88, 214, 1060, 47, ink);
    for (int i = 0; i < Studio.TOOLS; i++) {
      float x = 88 + (i % Studio.COLUMNS) * 590;
      float y = (game == null ? 292 : 490) + (i / Studio.COLUMNS) * (game == null ? 336 : 241);
      card(ui.rows.get(i), i, x, y, game == null ? 310 : 217);
    }
    footer(
        Icon.INFO,
        "",
        hint(Icon.DPAD, "选择", "Navigate"),
        ui.selected() != null && ui.selected().icon == Icon.DIRECTOR
            ? (d.library.smart ? hint(Icon.OK, "关闭", "Disable") : hint(Icon.OK, "开启", "Enable"))
            : hint(Icon.OK, "打开", "Open"),
        hint(Icon.RETURN, "返回", "Back"));
  }

  private void match(Match game) {
    String competition = game.league.label(en);
    float width = Math.min(560, s.measure(competition, 27, true));
    league(game, 960 - width / 2 - 23, 180, 39);
    left(competition, 960 - width / 2 + 9, 180, width + 3, 27, ink);
    for (int side = 0; side < 2; side++) {
      float x = side == 0 ? 490 : 1430;
      Match.Team team = game.teamAt(side);
      badge(team, x, 259, 188, 140);
      teamLabel(team.name(en), x, 381, 594, 38, CENTER, ink);
    }
    mid(
        game.state == Match.State.PRE ? Dates.format(game.start, "HH:mm") : game.displayScore(),
        960,
        251,
        435,
        87,
        ink);
    String status =
        game.live()
            ? phase(game, false)
            : Dates.compact(game.start, now, en)
                + "   ·   "
                + (game.state == Match.State.PRE ? t("未开始", "Upcoming") : phase(game, false));
    centered(statusIcon(game), status, 960, 320, 445, 25, game.live() ? red : muted);
    boolean active = ui.screen.cursor == Studio.TOOLS && !d.navigation;
    control(804, 371, 312, 70, 35, true);
    if (active) pill(960, 406, 306, 64, Icon.INSIGHTS, t("比赛分析", "Match center"), true, true);
    else centered(Icon.UP, t("比赛分析", "Match center"), 960, 406, 292, 27, ink);
  }

  private int tint(Icon icon) {
    switch (icon) {
      case STAR:
        return dark ? 0xffffce72 : 0xff85500b;
      case GRID:
        return dark ? 0xff71ddd5 : 0xff006960;
      case PULSE:
        return red;
      case DIRECTOR:
        return dark ? 0xff78e6a7 : 0xff13713f;
      case HISTORY:
        return dark ? 0xffc6b3ff : 0xff6141b6;
      default:
        return blue;
    }
  }

  private String status(Studio.Row row) {
    switch (row.icon) {
      case SEARCH:
        return League.ALL.size() + t(" 项赛事", " competitions");
      case STAR:
        return row.value + t(" 项关注", " followed");
      case GRID:
        return d.library.capacity() + t(" 场同屏", " screens");
      case HISTORY:
        return ui.replay.games.size() + " / 4";
      default:
        return row.value;
    }
  }

  private void card(Studio.Row row, int index, float x, float y, float h) {
    boolean active = !d.navigation && index == ui.screen.cursor;
    float w = 564;
    int accent = tint(row.icon);
    panelBox(x, y, w, h, 30);
    int fill = active ? blend(card, accent, dark ? .25f : .15f) : card;
    if (d.glass()) {
      s.tint(x + 1, y + 1, w - 2, h - 2, 29, blend(fill, accent, dark ? .115f : .08f), fill);
      s.border(x + 1, y + 1, w - 2, h - 2, 29, 1.5f, alpha(accent, dark ? 55 : 36));
    } else if (active) s.box(x, y, w, h, 30, soft);
    if (active) ring(x, y, w, h, 30);
    float extra = h - 217, glyph = y + 50 + extra * .31f;
    if (active) s.movable(row.icon, x + 51, glyph, 39, accent);
    else row.icon.draw(s, x + 51, glyph, 39, accent);
    left(status(row), x + 84, glyph, 216, 24, active ? ink : accent);
    float title = y + 116 + extra * .6f;
    left(row.name, x + 32, title, 311, 36, ink);
    text(row.note, x + 32, y + 172 + extra * .76f, w - 64, 25, false, LEFT, muted);
    float cx = x + 447, cy = y + 82 + extra * .42f;
    switch (row.icon) {
      case SEARCH:
        finder(cx, cy, accent);
        break;
      case STAR:
        followers(cx, cy, accent);
        break;
      case GRID:
        layout(cx, cy, accent);
        break;
      case PULSE:
        pulse(cx, cy, accent);
        break;
      case DIRECTOR:
        rotation(cx, cy, accent);
        break;
      case HISTORY:
        parallel(cx, cy, accent);
        break;
      default:
        break;
    }
  }

  private void finder(float cx, float cy, int color) {
    s.box(cx - 77, cy - 41, 112, 76, 15, alpha(color, 45));
    s.box(cx - 65, cy - 29, 112, 76, 15, blend(card, color, .35f));
    s.box(cx - 53, cy - 16, 55, 50, 10, card);
    Icon.JERSEY.draw(s, cx - 26, cy + 9, 37, color);
    s.line(cx + 46, cy + 3, cx + 73, cy + 34, 13, color);
    disc(cx + 24, cy - 16, 37, card);
    s.border(cx - 13, cy - 53, 74, 74, 37, 7, color);
    Icon.BALL.draw(s, cx + 24, cy - 16, 49, color);
  }

  private void followers(float cx, float cy, int color) {
    int count = Math.min(d.library.following.size(), 3);
    if (count == 0) {
      Icon.STARRED.draw(s, cx - 63, cy + 12, 41, alpha(color, 110));
      Icon.STARRED.draw(s, cx + 63, cy + 12, 41, alpha(color, 110));
      Icon.STARRED.draw(s, cx, cy - 5, 106, color);
      return;
    }
    float radius = count == 3 ? 31 : 40;
    Iterator<Subject> items = d.library.following.values().iterator();
    for (int i = 0; i < count; i++) {
      float x = cx + (2 * radius - 1) * (i - (count - 1) * .5f);
      Subject who = items.next();
      if (who.player != null) {
        disc(x, cy, radius + 2, blend(card, color, .43f));
        disc(x, cy, radius, card);
        if (portrait(who.league, who.player, x, cy, radius * 1.6f) != Portrait.READY)
          Icon.JERSEY.draw(s, x, cy, radius * 1.1f, color);
      } else if (who.team != null) badge(who.team, x, cy, radius * 1.6f);
      else Icon.CUP.draw(s, x, cy, radius * 1.1f, color);
    }
  }

  private void layout(float cx, float cy, int color) {
    int n = d.library.capacity();
    for (int i = 0; i < n; i++) {
      WallLayout v = new WallLayout(n, i);
      float x = cx + (v.x - 960) * .094f, y = cy + (v.y - 614) * .135f;
      float width = v.width * .094f - 3, height = v.height * .135f - 3;
      boolean pinned = i < d.library.pins.size() && !d.library.pins.get(i).isEmpty();
      s.box(x, y, width, height, 7, alpha(color, pinned ? 255 : i == 0 ? 185 : 70));
      if (pinned) Icon.PIN.draw(s, x + width / 2, y + height / 2, 25, card);
    }
  }

  private void pulse(float cx, float cy, int color) {
    for (int i = -3; i <= 3; i++)
      s.line(cx + i * 24, cy - 43, cx + i * 24, cy + 43, 2, alpha(color, 55));
    s.line(cx - 78, cy, cx - 35, cy, 5, color);
    s.line(cx - 35, cy, cx - 16, cy - 43, 5, color);
    s.line(cx - 16, cy - 43, cx + 10, cy + 41, 5, color);
    s.line(cx + 10, cy + 41, cx + 30, cy, 5, color);
    s.line(cx + 30, cy, cx + 72, cy, 5, color);
    disc(cx + 72, cy, 16, alpha(color, 55));
    disc(cx + 72, cy, 8, color);
  }

  private void rotation(float cx, float cy, int color) {
    boolean on = d.library.smart;
    int track = on ? color : blend(card, muted, .55f);
    s.box(cx - 69, cy - 36, 138, 72, 36, track);
    disc(cx + (on ? 33 : -33), cy, 29, WHITE);
    (on ? Icon.CHECK : Icon.PAUSE).draw(s, cx + (on ? -28 : 28), cy, 34, card);
  }

  private void parallel(float cx, float cy, int color) {
    int count = ui.replay.games.size();
    for (int i = 0; i < 4; i++) {
      float y = cy - 36 + i * 24;
      s.box(cx - 77, y - 8, 154, 16, 6, alpha(color, i < count ? 255 : 68));
    }
    s.line(cx - 21, cy - 54, cx - 21, cy + 54, 4, color);
    disc(cx + 42, cy, 36, card);
    disc(cx + 42, cy, 31, color);
    Icon.PLAY.draw(s, cx + 42, cy, 32, card);
  }
}
