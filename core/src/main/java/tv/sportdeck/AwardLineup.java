package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** Keep the parent list cursor on the selected recipient, even when the visual order differs. */
final class AwardLineup {
  private final SeasonAwards a;
  private final Deck d;
  private final List<AwardType> teams = new ArrayList<>();
  private final List<Integer> order = new ArrayList<>();
  private final Map<Integer, Integer> positions = new HashMap<>();
  private boolean byPosition;

  AwardLineup(SeasonAwards awards) {
    a = awards;
    d = awards.d;
    for (SeasonAwards.Row row : a.rows)
      if (row.type.group == 2 && !teams.contains(row.type)) teams.add(row.type);
    a.header = -1;
    choose(type().group == 2 ? type() : teams.get(0));
  }

  AwardType type() {
    return a.rows.get(a.at).type;
  }

  private int position(Subject who) {
    SquadBook book = a.hub.book;
    if (who == null || book.edition != a.year || book.league != a.league) return 5;
    List<Match.Player> roster = book.squads.get(who.team.id);
    if (roster != null)
      for (Match.Player p : roster)
        if (p.id.equals(who.player.id))
          return ArchiveTools.position(a.league.basketball(), p.position);
    return 5;
  }

  private void choose(AwardType type) {
    order.clear();
    positions.clear();
    byPosition = true;
    for (int i = 0; i < a.rows.size(); i++) {
      SeasonAwards.Row row = a.rows.get(i);
      if (row.type != type) continue;
      order.add(i);
      int pos = position(row.subject);
      if (pos == 5) byPosition = false;
      positions.put(i, pos);
    }
    if (byPosition) Collections.sort(order, (x, y) -> positions.get(x) - positions.get(y));
    if (!order.contains(a.at)) a.at = order.get(0);
  }

  boolean input(Deck.Key key) {
    if (key == BACK) a.lineup = null;
    else if (key == OK) a.activate();
    else if (key == UP || key == DOWN) {
      int pos = order.indexOf(a.at) + (key == UP ? -1 : 1);
      a.at = order.get((pos + order.size()) % order.size());
    } else if (key == LEFT || key == RIGHT || key == NEXT || key == PREV) {
      int pos = teams.indexOf(type()) + (key == LEFT || key == PREV ? -1 : 1);
      choose(teams.get((pos + teams.size()) % teams.size()));
    } else if (key == STAR && a.rows.get(a.at).subject != null)
      d.studio.toggle(a.rows.get(a.at).subject);
    return true;
  }

  private String role(int index) {
    Subject who = a.rows.get(index).subject;
    if (byPosition) return ArchiveTools.group(d, a.league.basketball(), positions.get(index));
    if (who != null) return who.team.name(d.english);
    return a.rows.get(index).local.isEmpty() ? "" : d.tr("历史档案", "Archive profile");
  }

  private int x(int index) {
    return order.size() <= 6 ? 306 : 112 + index / 6 * 860;
  }

  private int y(int index) {
    return 314 + index % 6 * 102;
  }

  private int width() {
    return order.size() <= 6 ? 1308 : 836;
  }

  void draw(AwardsPainter p) {
    p.heading(Icon.JERSEY, type().label(d), 94, 207, 866, 40, p.ink);
    p.right(a.league.label(d.english) + "   ·   " + a.label(0), 1820, 207, 811, 32, p.muted);
    p.panelBox(88, 257, 1744, 688, 28);
    p.left(
        byPosition
            ? d.tr("按当季名单位置", "Grouped by season roster position")
            : d.tr("位置未齐，按奖项原名单排列", "Positions incomplete · source order"),
        120,
        284,
        1310,
        24,
        p.muted);
    p.right((teams.indexOf(type()) + 1) + " / " + teams.size(), 1784, 284, 233, 25, p.blue);
    for (int i = 0; i < order.size(); i++) {
      int index = order.get(i);
      SeasonAwards.Row row = a.rows.get(index);
      int x = x(i), y = y(i), cy = y + 44;
      boolean hot = !d.navigation && index == a.at;
      if (hot) {
        p.s.box(x, y, width(), 88, 20, p.soft);
        p.ring(x, y, width(), 88, 20);
      }
      Subject who = row.subject;
      if (who != null) p.playerPortrait(a.league, who.player, x + 52, cy, 64);
      String note = who != null && !byPosition ? "" : role(index);
      float start = who == null ? 35 : 104;
      float divider = who == null ? width() - 42 : width() * .56f;
      if (note.isEmpty())
        p.playerLabel(row.name(d), x + start, cy, divider - start - 18, 30, Surface.LEFT);
      else p.left(row.name(d), x + start, cy - 14, divider - start - 18, 31, p.ink);
      if (!note.isEmpty()) p.left(note, x + start, cy + 20, divider - start - 18, 23, p.blue);
      if (who != null) {
        p.badge(who.team, x + divider + 35, cy, 57);
        p.teamLabel(who.team.name(d.english), x + divider + 85, cy,
            width() - divider - 145, 27, p.muted);
      }
      Icon.RIGHT.draw(p.s, x + width() - 31, cy, 26, hot ? p.blue : p.muted);
    }
    SeasonAwards.Row row = a.rows.get(a.at);
    p.footer(
        Icon.INFO,
        "",
        teams.size() > 1 ? p.hint(Icon.LEFTRIGHT, "切换阵容", "Selection") : null,
        p.hint(Icon.UPDOWN, "球员", "Player"),
        row.subject != null || !row.local.isEmpty()
            ? p.hint(Icon.OK, "档案", "Profile")
            : p.hint(Icon.OK, "历届得主", "Past winners"),
        p.hint(Icon.RETURN, "返回名单", "Back to list"));
  }

  void controls(SpokenControls c) {
    for (int i = 0; i < order.size(); i++) {
      int index = order.get(i);
      c.button(
          a.rows.get(index).label(d) + "  " + role(index),
          x(i),
          y(i),
          width(),
          88,
          !d.navigation && index == a.at,
          () -> {
            d.navigation = false;
            a.at = index;
          });
      c.identify("award-team/" + a.league.key + "/" + a.year + "/" + index);
    }
  }
}
