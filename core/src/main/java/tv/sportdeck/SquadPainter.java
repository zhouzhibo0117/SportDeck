package tv.sportdeck;

import static tv.sportdeck.Surface.*;

/** The active club stays visible while the right column is being browsed. */
final class SquadPainter extends Painter {
  private final SquadBook book;
  private final int h;

  SquadPainter(Surface s, Deck d, long now) {
    super(s, d, now);
    book = d.data.book;
    h = d.data.rowHeight();
  }

  private String page(int at, int count) {
    return count == 0
        ? ""
        : (at / book.size() + 1) + " / " + ((count + book.size() - 1) / book.size());
  }

  void draw() {
    boolean all = book.club == 0, people = book.players, list = !d.navigation && book.header < 0;
    heading(
        Icon.SHIELD,
        book.league.label(en) + "  ·  " + d.browse.seasonLabel(en),
        92,
        207,
        600,
        32,
        ink);
    String title = all ? t("球员名录", "Player directory") : book.name(book.club);
    for (int i = 0; i < 5; i++) {
      int x = SquadBook.toolX(i);
      boolean hot = !d.navigation && book.header == i;
      if (i == 2 && !book.more()) {
        if (book.busy()) centered(Icon.LOADING, book.label(i), x + 106, 207, 200, 25, muted);
        else right(book.rows.size() + t(" 人", " players"), x + 200, 207, 194, 25, muted);
        continue;
      }
      s.box(x, 169, 212, 76, 38, hot ? ink : card);
      if (hot) ring(x, 169, 212, 76, 38);
      centered(
          i == 2 ? Icon.SYNC : i == 3 ? Icon.JERSEY : Icon.FILTER,
          book.label(i),
          x + 106,
          207,
          194,
          25,
          hot ? bg : blue);
    }
    panelBox(88, 268, 500, 678, 28);
    panelBox(612, 268, 1220, 678, 28);
    String clubs = t("球队", "Teams");
    if (book.count() > 0) clubs += "   " + book.count();
    if (book.clubs != null && book.clubs.partial) clubs += t("  ·  部分", "  ·  Partial");
    left(clubs, 116, 302, 328, 26, muted);
    right(page(book.club, book.count() + 1), 560, 302, 124, 24, muted);
    for (int i = book.first(book.club);
        i < book.first(book.club) + book.size() && i <= Math.max(book.club, book.count());
        i++) {
      int y = book.top(i);
      boolean chosen = book.club == i;
      if (chosen) {
        s.box(100, y, 476, h - 10, 18, soft);
        if (list && !people) ring(100, y, 476, h - 10, 18);
      }
      float cy = y + (h - 10) / 2f;
      if (book.team(i) == null) Icon.PEOPLE.draw(s, 143, cy, 37, blue);
      else {
        float size = h == 75 ? 46 : 57;
        CrestBadges.team(this, book.league, book.team(i), book.edition, chosen && list && !people,
            143, cy, size, size);
      }
      teamLabel(book.name(i), 186, cy, 345, h == 75 ? 28 : 32, chosen ? blue : ink);
      if (chosen) Icon.RIGHT.draw(s, 548, cy, 26, blue);
    }
    boolean history = book.historical();
    String names = title + "   ·   " + book.rows.size();
    left(names, 650, 302, 474, 26, muted);
    if (!history) mid(t("号码", "No."), all ? 1140 : 1280, 302, 84, 24, muted);
    mid(t("位置", "Position"), all ? 1255 : 1480, 302, 126, 24, muted);
    if (all) left(t("球队", "Team"), 1360, 302, 255, 25, muted);
    right(page(book.at, book.rows.size()), 1805, 302, 145, 24, muted);
    if (book.rows.isEmpty()) {
      if (list && people) ring(640, 565, 1164, 105, 26);
      centered(book.waitingForRows() ? Icon.LOADING : Icon.INFO, book.empty(), 1222, 617, 1060, 31, muted);
    }
    for (int i = book.first(book.at);
        i < book.first(book.at) + book.size() && i < book.rows.size();
        i++) {
      Subject record = book.rows.get(i);
      Match.Player p = record.player;
      int y = book.top(i);
      float cy = y + (h - 10) / 2f;
      if (i == book.at && people) {
        s.box(624, y, 1196, h - 10, 18, soft);
        if (list) ring(624, y, 1196, h - 10, 18);
      } else if (i % book.size() != 0) s.line(644, y - 5, 1800, y - 5, 1, soft);
      if (history) playerPortrait(book.league, p, 671, cy, h == 75 ? 55 : 71);
      else PlayerVisuals.roster(this, book.league, p, 671, cy, h == 75 ? 55 : 71);
      playerLabel(p.en, 729, cy, all ? (history ? 440 : 355) : 500, h == 75 ? 29 : 34, LEFT);
      if (!history) mid(p.number.isEmpty() ? "–" : p.number, all ? 1140 : 1280, cy, 78, 27, muted);
      String pos = p.position;
      if (!all && !pos.isEmpty()) {
        int group = ArchiveTools.position(book.league.basketball(), pos);
        if (group != 5) pos = ArchiveTools.group(d, book.league.basketball(), group) + "   " + pos;
      }
      mid(pos.isEmpty() ? "–" : pos, all ? 1255 : 1480, cy, all ? 108 : 265, 27, blue);
      if (all) {
        badge(record.team, 1375, cy, 40);
        teamLabel(record.team.name(en), 1415, cy, 382, 26, muted);
      }
    }
    String note =
        history
            ? t("常规赛出场名单", "Regular-season participants")
            : book.more() ? t("名单尚不完整", "Incomplete list") : t("按姓氏排序", "Sorted by surname");
    if (book.header >= 0)
      footer(
          Icon.INFO,
          note,
          hint(Icon.LEFTRIGHT, "选择", "Select"),
          hint(Icon.OK, "确认", "Choose"),
          hint(Icon.DOWN, "返回列表", "List"));
    else
      footer(
          Icon.INFO,
          note,
          people ? hint(Icon.UPDOWN, "选球员", "Players") : hint(Icon.UPDOWN, "选球队", "Teams"),
          people ? hint(Icon.LEFT, "球队", "Teams") : hint(Icon.RIGHT, "进入阵容", "Squad"),
          people ? hint(Icon.RIGHT, "筛选", "Filters") : null,
          people && book.rows.isEmpty() || !people && book.team(book.club) == null
              ? null
              : hint(Icon.OK, "资料", "Profile"),
          hint(Icon.BACK, "返回", "Back"));
  }
}
