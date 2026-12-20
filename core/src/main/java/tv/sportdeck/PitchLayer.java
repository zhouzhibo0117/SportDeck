package tv.sportdeck;

import static tv.sportdeck.Match.*;

/** The field, names and numbers are stable across focus moves. */
final class PitchLayer extends Painter {
  private final int[] xs;

  PitchLayer(Surface s, Deck d, long now, int[] columns) {
    super(s, d, now);
    xs = columns;
  }

  void draw(Match game, Detail detail) {
    reusable(
        PanelStamp.Slot.PITCH,
        game,
        detail,
        () -> {
          for (int i = 0; i < 2; i++) {
            Side side = detail.sides[i];
            int[][] shape = Formation.positions(side);
            if (shape != null && side.starters.size() == 11) field(i, side, shape);
          }
        });
    if (d.pick < 0) return;
    int[][] shape = Formation.positions(detail.sides[d.playerSide]);
    if (shape == null) return;
    for (int k = 0; k < shape.length; k++)
      for (int j = 0; j < shape[k].length; j++)
        if (shape[k][j] == d.pick) {
          ring(
              horizontal(d.playerSide, k, shape.length) - 23,
              vertical(j, shape[k].length) - 23,
              46,
              46,
              23);
          return;
        }
  }

  private float horizontal(int side, int index, int size) {
    return xs[side] + 119 + 617f * index / (size - 1);
  }

  private float vertical(int index, int size) {
    return 722 + (index - (size - 1) * .5f) * Math.min(108, 373f / size);
  }

  private void field(int i, Side a, int[][] formation) {
    int x = xs[i];
    int green = dark ? 0xff102e2d : 0xffe1f0eb, grid = dark ? 0xff34645b : 0xff91b7aa;
    s.box(x + 25, 543, 805, 387, 18, green);
    s.border(x + 39, 556, 777, 361, 5, 2, grid);
    s.line(x + 427, 556, x + 427, 917, 2, grid);
    s.border(x + 370, 680, 114, 114, 57, 2, grid);
    s.border(x + 39, 637, 123, 200, 1, 2, grid);
    s.border(x + 693, 637, 123, 200, 1, 2, grid);
    for (int k = 0; k < formation.length; k++) {
      int[] line = formation[k];
      float cx = horizontal(i, k, formation.length);
      for (int j = 0; j < line.length; j++) {
        float cy = vertical(j, line.length);
        Player p = a.starters.get(line[j]);
        disc(cx, cy, 22, i == 0 ? 0xffa91d39 : 0xff13598a);
        mid(p.number, cx, cy, 42, 25, WHITE);
        float slot = Math.min(181, 617f / (formation.length - 1) - 4);
        s.box(cx - slot / 2, cy + 25, slot, 27, 7, green);
        mid(p.shortEn, cx, cy + 38, slot, 24, ink);
      }
    }
  }
}
