package tv.sportdeck;

import static tv.sportdeck.Surface.*;

/** The match action sits above two rows of tools, in the same order as D-pad navigation. */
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
        hint(Icon.OK, "确认", "Select"),
        hint(Icon.RETURN, "返回", "Back"));
  }

  private void match(Match game) {
    String competition = game.league.label(en);
    float width = Math.min(560, s.measure(competition, 27, true));
    league(game, 960 - width / 2 - 23, 180, 39);
    left(competition, 960 - width / 2 + 9, 180, width + 3, 27, ink);
    for (int side = 0; side < 2; side++) {
      float x = side == 0 ? 490 : 1430;
      Match.Team team = game.team(side);
      badge(team, x, 267, 126);
      mid(team.name(en), x, 371, 594, 38, ink);
    }
    mid(
        game.state == Match.State.PRE ? Dates.format(game.start, "HH:mm") : game.score(),
        960,
        251,
        435,
        87,
        ink);
    String status =
        game.live()
            ? phase(game, false)
            : Dates.format(game.start, "MM/dd")
                + "   "
                + (game.state == Match.State.PRE ? t("未开始", "Upcoming") : phase(game, false));
    centered(statusIcon(game), status, 960, 320, 445, 25, game.live() ? red : muted);
    boolean active = ui.screen.cursor == Studio.TOOLS && !d.navigation;
    control(804, 371, 312, 70, 35, true);
    pill(960, 406, 306, 64, Icon.INSIGHTS, t("比赛分析", "Match center"), active, active);
  }

  private void card(Studio.Row row, int index, float x, float y, float h) {
    boolean active = !d.navigation && index == ui.screen.cursor;
    float w = 564;
    int accent = accent(row.icon);
    if (active) {
      control(x, y, w, h, 30, false);
      ring(x, y, w, h, 30);
    } else {
      panelBox(x, y, w, h, 30);
    }
    float glyph = y + (h - 217) * .26f + 53;
    disc(x + 58, glyph, 32, alpha(accent, dark ? 40 : 30));
    if (active) s.movable(row.icon, x + 58, glyph, 39, accent);
    else row.icon.draw(s, x + 58, glyph, 39, accent);
    if (row.icon == Icon.DIRECTOR) {
      boolean on = d.library.smart;
      s.box(
          x + w - 107,
          glyph - 18,
          73,
          36,
          18,
          on ? (dark ? 0xff34c979 : 0xff168853) : alpha(muted, 122));
      disc(x + w - (on ? 52 : 89), glyph, 14, WHITE);
    } else if (!row.value.isEmpty()) right(row.value, x + w - 35, glyph, 235, 37, ink);
    else Icon.RIGHT.draw(s, x + w - 49, glyph, 28, active ? ink : muted);
    float title = y + 124 + (h - 217) * .52f;
    left(row.name, x + 32, title, w - 64, 35, ink);
    text(row.note, x + 32, title + 48, w - 64, 25, false, LEFT, muted);
  }

  private int accent(Icon icon) {
    if (icon == Icon.STAR) return orange;
    if (icon == Icon.PULSE) return red;
    if (icon == Icon.HISTORY) return dark ? 0xffc6aeff : 0xff7851bc;
    if (icon == Icon.GRID) return dark ? 0xff7fdfdd : 0xff147470;
    if (icon == Icon.DIRECTOR) return dark ? 0xff86dba6 : 0xff177441;
    return blue;
  }
}
