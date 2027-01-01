package tv.sportdeck;

import java.util.*;

/**
 * One slot per spell, in reverse chronological order. The year never shares the name line in a
 * narrow column.
 */
final class CareerPainter extends Painter {
  private final Directory.Entry e;

  CareerPainter(Surface surface, Deck deck, long at, Directory.Entry entry) {
    super(surface, deck, at);
    e = entry;
  }

  static float stintHeight(boolean stats) {
    return stats ? 72 : 88;
  }

  static float stintCenter(boolean stats, int row) {
    return (stats ? 522 : 544) + row * stintHeight(stats);
  }

  void football(boolean stats) {
    Archive.Bio bio = e.shownBio();
    List<Archive.Side> sections = new ArrayList<>();
    for (Archive.Side side : Archive.Side.values())
      if (!bio.spells(side).isEmpty()) sections.add(side);
    if (sections.isEmpty()) return;
    float column = 956f / sections.size();
    for (int j = 0; j < sections.size(); j++) {
      Archive.Side side = sections.get(j);
      List<CareerTeams.Stint> spells = bio.spells(side);
      float x = 853 + j * column, width = column - 39;
      if (j > 0) s.line(x - 22, 440, x - 22, stats ? 765 : 853, 1.5f, soft);
      heading(
          side == Archive.Side.CLUB
              ? Icon.SHIELD
              : side == Archive.Side.NATIONAL ? Icon.LOCATION : Icon.HISTORY,
          side.label(d),
          x,
          460,
          width,
          29,
          ink);
      int first = Math.min(e.offset(), (spells.size() - 1) / e.size() * e.size());
      int visible = Math.min(e.size(), spells.size() - first);
      for (int k = 0; k < visible; k++) {
        int i = first + k;
        CareerTeams.Stint row = spells.get(i);
        float y = stintCenter(stats, k);
        float half = stats ? 34 : 39;
        if (e.career.column == side && e.cursor[0] == i)
          careerRow(x - 12, y - half, width + 22, half * 2);
        badge(row.team, x + 24, y, 49);
        float label = x + 64, room = width - 64;
        if (sections.size() == 1) {
          teamLabel(row.team.name(en), label, y, room - 315, 30, ink);
          right(row.label(d), x + width, y, 295, 26, row.active() ? blue : muted);
        } else {
          teamLabel(row.team.name(en), label, y - 15, room, 27, ink);
          left(row.label(d), label, y + 17, room, 23, row.active() ? blue : muted);
        }
      }
    }
    if (e.career.active()) ArchiveCues.spells(this, e, bio, stats);
  }

  private void careerRow(float x, float y, float w, float h) {
    s.box(x, y, w, h, 17, blend(card, blue, .14f));
    ring(x, y, w, h, 17);
  }

  void basketball(boolean stats) {
    int stop = Math.min(e.offset() + e.size(), e.count());
    for (int i = e.offset(); i < stop; i++) {
      CareerTeams.Stint row = e.shownBio().clubs.get(i);
      float step = stats ? 72 : 82;
      float y = (stats ? 522 : 544) + (i - e.offset()) * step;
      boolean focused = e.career.active() && e.cursor[0] == i;
      if (focused) careerRow(839, y - step / 2 + 4, 964, step - 8);
      if (i + 1 < stop) s.line(865, y + 10, 865, y + step - 10, 2, soft);
      disc(865, y, 6, focused || row.active() ? blue : muted);
      badge(row.team, 923, y, 58);
      teamLabel(row.team.name(en), 972, y, 512, 30, ink);
      right(row.label(d), 1784, y, 282, 26, row.active() ? blue : muted);
    }
  }
}
