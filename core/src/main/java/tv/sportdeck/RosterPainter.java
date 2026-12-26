package tv.sportdeck;

import static tv.sportdeck.Surface.*;

/** The fourth team tab uses the same validated list as the overview. */
final class RosterPainter extends Painter {
  RosterPainter(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void draw(Directory.Entry e) {
    heading(
        Icon.PEOPLE,
        e.position == 0
            ? e.squadEdition > 0 && e.league.basketball()
                ? t("常规赛出场球员", "Regular-season participants")
                : e.squadLabel(d)
            : ArchiveTools.group(d, e.league.basketball(), e.position),
        127,
        453,
        702,
        30,
        ink);
    right(e.team.name(en), 1786, 453, 744, 26, muted);
    for (int i = e.offset(); i < Math.min(e.count(), e.offset() + e.size()); i++) {
      Match.Player a = e.squad().get(i);
      float y = 524 + 75 * (i - e.offset());
      boolean hot = i == e.cursor[3];
      if (hot) {
        s.box(111, y - 32, 1698, 64, 18, blend(card, blue, .14f));
        ring(113, y - 29, 1694, 58, 16);
      }
      mid(a.number.isEmpty() ? "–" : a.number, 173, y, 83, 26, muted);
      disc(264, y, 29, soft);
      Portrait status = portrait(e.league, a, 264, y, 58);
      if (status != Portrait.READY) {
        Icon mark =
            status == Portrait.LOADING
                ? Icon.SYNC
                : status == Portrait.FAILED ? Icon.PHOTO : Icon.JERSEY;
        mark.draw(s, 264, y, 34, status == Portrait.LOADING ? blue : muted);
      }
      playerLabel(a.en, 330, y, 975, 30, LEFT);
      left(a.position.isEmpty() ? "–" : a.position, 1340, y, 114, 27, muted);
      left(
          ArchiveTools.group(
              d, e.league.basketball(), ArchiveTools.position(e.league.basketball(), a.position)),
          1460,
          y,
          233,
          26,
          ink);
      if (hot) s.movable(Icon.RIGHT, 1751, y, 30, blue);
      else Icon.RIGHT.draw(s, 1751, y, 30, muted);
    }
  }
}
