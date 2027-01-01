package tv.sportdeck;

import static tv.sportdeck.Surface.*;

/** One recipient per row keeps ties and full squads readable from across the room. */
final class AwardsPainter extends Painter {
  private final SeasonAwards a;

  AwardsPainter(Surface s, Deck d, long now) {
    super(s, d, now);
    a = d.data.awards;
  }

  void draw() {
    if (a.archive != null) {
      a.archive.draw(this);
      return;
    }
    if (a.lineup != null) {
      a.lineup.draw(this);
      return;
    }
    heading(
        Icon.CUP,
        a.league.label(en) + "   ·   " + a.hub.label(DataHub.TITLES),
        94,
        207,
        a.x(0) - 119,
        40,
        ink);
    for (int i = 0; i < 5; i++) {
      if (!a.visible(i)) continue;
      int x = a.x(i), w = SeasonAwards.WIDTH;
      boolean hot = !d.navigation && a.header == i;
      s.box(x, SeasonAwards.TOP, w, 76, 38, hot ? ink : card);
      if (hot) ring(x, SeasonAwards.TOP, w, 76, 38);
      centered(
          i == 0
              ? Icon.CALENDAR
              : i == 1 ? Icon.FILTER : i == 2 ? Icon.HISTORY : i == 3 ? Icon.INFO : Icon.PEOPLE,
          a.label(i),
          x + w / 2,
          207,
          w - 32,
          27,
          hot ? bg : blue);
    }
    panelBox(88, 268, 1744, 678, 28);
    left(t("奖项", "Award"), 156, 303, 425, 26, muted);
    left(t("获奖者", "Recipient"), 688, 303, 526, 26, muted);
    int total = a.rows.size();
    if (total == 0)
      empty(
          Icon.CUP,
          t("该赛季暂无奖项记录", "No awards available for this season"),
          t("确定选择其他赛季", "OK to choose another season"),
          960,
          609,
          1280);
    else {
      right((a.first() + 1) + " – " + a.end() + "   /   " + total, 1777, 303, 390, 25, muted);
      for (int i = a.first(); i < a.end(); i++) row(i);
    }
    boolean linked =
        total > 0
            && a.header < 0
            && (a.rows.get(a.at).subject != null || !a.rows.get(a.at).local.isEmpty());
    footer(
        Icon.INFO,
        "",
        hint(Icon.LEFTRIGHT, "切换赛季", "Season"),
        a.header >= 0
            ? hint(Icon.OK, "选择", "Select")
            : linked ? hint(Icon.OK, "查看档案", "Profile") : hint(Icon.OK, "历届得主", "Past winners"),
        hint(Icon.RETURN, "返回", "Back"));
  }

  private void row(int i) {
    SeasonAwards.Row row = a.rows.get(i);
    int y = a.y(i), h = a.hub.rowHeight() - 9, cy = y + h / 2;
    boolean hot = !d.navigation && a.header == -1 && i == a.at;
    if (hot) {
      s.box(100, y, 1720, h, 18, soft);
      ring(100, y, 1720, h, 18);
    }
    int size = h > 70 ? 33 : 28;
    Subject who = row.subject;
    boolean title = row.type == AwardType.TITLE;
    int color = title ? (dark ? 0xffffd17c : 0xff8b5800) : blue;
    HonourArt.draw(s, a.league, row.type, a.year, 156, cy, Math.min(h - 6, 58), dark);
    left(row.type.label(d), 194, cy, 446, size, color);
    if (who != null) {
      int dim = Math.min(61, h - 6);
      if (title) CrestBadges.champion(this, a.league, who.team, a.year, hot, 719, cy, dim);
      else {
        ViewerType.player(this, who.league, who.player, 719, cy, dim);
        badge(who.team, 1293, cy, dim - 5);
        teamLabel(who.team.name(en), 1340, cy, 377, size - 3, muted);
      }
    }
    boolean archive = !row.local.isEmpty();
    if (archive) {
      Icon.JERSEY.draw(s, 719, cy, 36, muted);
      right(t("历史球员档案", "Archive profile"), 1715, cy, 409, size - 3, muted);
    }
    left(
        row.name(d),
        who == null && !archive ? 688 : 778,
        cy,
        title || who == null && !archive ? 931 : 467,
        size + 2,
        ink);
    (who == null && !archive ? Icon.HISTORY : Icon.RIGHT).draw(s, 1765, cy, 28, hot ? blue : muted);
  }
}
