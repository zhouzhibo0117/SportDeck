package tv.sportdeck;

import java.util.*;

/** One focus target per team, independent of the number of displayed date lines. */
final class CareerPainter extends Painter {
  private final Directory.Entry e;

  CareerPainter(Surface surface, Deck deck, long at, Directory.Entry entry) {
    super(surface, deck, at);
    e = entry;
  }

  void football() {
    Archive.Bio bio = e.bio;
    List<Archive.Side> sections = new ArrayList<>();
    for (Archive.Side side : Archive.Side.values())
      if (!bio.spells(side).isEmpty()) sections.add(side);
    if (sections.isEmpty()) return;
    float column = 956f / sections.size();
    for (int j = 0; j < sections.size(); j++) {
      Archive.Side side = sections.get(j);
      List<CareerTeams.Stint> spells = bio.spells(side);
      float x = 853 + j * column, width = column - 39;
      if (j > 0) s.line(x - 22, 440, x - 22, 853, 1.5f, soft);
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
      float cell = Math.min(146, 356f / visible);
      for (int i = first; i < Math.min(first + e.size(), spells.size()); i++) {
        CareerTeams.Stint row = spells.get(i);
        float top = 504 + (i - first) * cell;
        int lines = row.years.size();
        float height = Math.min(cell - 9, 80 + (lines - 1) * 28);
        if (e.career.column == side && e.cursor[0] == i) careerRow(x - 12, top, width + 22, height);
        float inset = row.team.logo.isEmpty() ? 0 : 60;
        if (inset > 0) badge(row.team, x + 23, top + height / 2, 47);
        float labelY = top + (height < 90 && lines > 1 ? 17 : 23);
        left(
            row.team.name(en),
            x + inset,
            labelY,
            width - inset,
            lines > 1 && height < 90 ? 24 : 29,
            ink);
        float step = (top + height - 19 - labelY) / lines;
        for (int k = 0; k < lines; k++) {
          String line = row.years.get(k).replace("CURRENT", t("至今", "present"));
          left(
              line.isEmpty() ? "–" : line,
              x + inset,
              labelY + (k + 1) * step,
              width - inset,
              Math.min(24, step * .94f),
              muted);
        }
      }
    }
  }

  private void careerRow(float x, float y, float w, float h) {
    s.box(x, y, w, h, 17, blend(card, blue, .14f));
    ring(x, y, w, h, 17);
  }

  void basketball() {
    for (int i = e.offset(); i < Math.min(e.offset() + e.size(), e.count()); i++) {
      CareerTeams.Stint row = e.bio.clubs.get(i);
      float y = 546 + (i - e.offset()) * 82;
      if (e.career.active() && e.cursor[0] == i) careerRow(839, y - 34, 964, 68);
      disc(869, y, 7, blue);
      if (i + 1 < Math.min(e.offset() + e.size(), e.count()))
        s.line(869, y + 12, 869, y + 70, 2, soft);
      teamLabel(row.team.name(en), 902, y, 476, 30, ink);
      float step = Math.min(30, 62f / row.years.size());
      for (int k = 0; k < row.years.size(); k++)
        right(
            row.years.get(k).replace("CURRENT", t("至今", "present")),
            1788,
            y + (k - (row.years.size() - 1) / 2f) * step,
            396,
            Math.min(25, step * .94f),
            muted);
    }
  }
}
