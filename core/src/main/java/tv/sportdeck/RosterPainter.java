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
        !e.teammateOf.isEmpty()
            ? t("当季队友", "Season teammates")
            : e.position == 0
                ? e.squadEdition > 0 && e.league.basketball()
                    ? t("常规赛出场球员", "Regular-season participants")
                    : e.squadLabel(d)
                : ArchiveTools.group(d, e.league.basketball(), e.position),
        127,
        453,
        702,
        30,
        ink);
    right(
        e.teammateOf.isEmpty() ? e.team.name(en) : TeamPeers.note(d, e), 1786, 453, 924, 26, muted);
    for (int i = e.offset(); i < Math.min(e.count(), e.offset() + e.size()); i++) {
      Match.Player a = e.squad().get(i);
      float y = 524 + 75 * (i - e.offset());
      boolean hot = i == e.cursor[3];
      if (hot) {
        s.box(111, y - 32, 1698, 64, 18, blend(card, blue, .14f));
        ring(113, y - 29, 1694, 58, 16);
      }
      boolean nba = e.league.basketball();
      int group = ArchiveTools.position(nba, a.position);
      boolean change = i == e.offset()
          || group != ArchiveTools.position(nba, e.squad().get(i - 1).position);
      if (change && i != e.offset()) s.line(125, y - 37, 1784, y - 37, 2, soft);
      if (change) s.box(127, y - 18, 5, 36, 2, blue);
      boolean placeholder = PlayerVisuals.roster(this, e.league, a, 264, y, 58);
      String identity = e.key + "/" + e.squadEdition + "/" + a.id + "/" + i;
      if (!hot || !placeholder || !ArchiveCues.jersey(this,identity,a.number,y))
        mid(a.number.isEmpty() ? "–" : a.number, 173, y, 83, 26, muted);
      if (hot && !nba && group<5 && s.measure(a.en,ViewerType.size(d,30),true)<795)
        ArchiveCues.pitch(this,identity,group,y);
      playerLabel(a.en, 330, y, 975, 30, LEFT);
      left(a.position.isEmpty() ? "–" : a.position, 1340, y, 114, 27, muted);
      if (change || hot)
        left(ArchiveTools.group(d, nba, group), 1460, y, 233, 26, change ? blue : ink);
      if (hot) s.movable(Icon.RIGHT, 1751, y, 30, blue);
      else Icon.RIGHT.draw(s, 1751, y, 30, muted);
    }
  }
}
