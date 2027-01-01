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
    float entry = d.motion.formation(game.key);
    Runnable fieldLayer =
        () -> {
          for (int i = 0; i < 2; i++) {
            Side side = detail.sides[i];
            int[][] shape = Formation.positions(side);
            if (shape != null && side.starters.size() == 11)
              field(i, side, shape, entry, GameChart.bySide(this, game, i));
          }
        };
    if (entry < 1) fieldLayer.run();
    else reusable(PanelStamp.Slot.PITCH, game, detail, fieldLayer);
    if (d.pick < 0) return;
    int[][] shape = Formation.positions(detail.sides[d.playerSide]);
    if (shape == null) return;
    for (int k = 0; k < shape.length; k++)
      for (int j = 0; j < shape[k].length; j++)
        if (shape[k][j] == d.pick) {
          ring(
              horizontal(d.playerSide, k, shape.length) - 21,
              vertical(j, shape[k].length) - 21,
              42,
              42,
              21);
          return;
        }
  }

  private float horizontal(int side, int index, int size) {
    return xs[side] + 119 + 617f * index / (size - 1);
  }

  private float vertical(int index, int size) {
    return 721 + (index - (size - 1) * .5f) * Math.min(108, 380f / size);
  }

  private void transfer(
      int side, int index, int[][] shape, Match.Player player, float x, float y, float p, int tone) {
    for (int col = 0; col < shape.length; col++)
      for (int row = 0; row < shape[col].length; row++)
        if (shape[col][row] == index) {
          float cx = MotionTimeline.mix(horizontal(side, col, shape.length), x, p);
          float cy = MotionTimeline.mix(vertical(row, shape[col].length), y, p);
          disc(cx, cy, 22, tone);
          mid(player.number, cx, cy, 42, 24, bg);
          return;
        }
  }

  private void field(int i, Side a, int[][] formation, float entry, int tone) {
    int x = xs[i];
    int green = dark ? 0xff102e2d : 0xffe1f0eb, grid = dark ? 0xff34645b : 0xff91b7aa;
    s.box(x + 25, 543, 805, 387, 18, green);
    grid(x, grid);
    for (int k = 0; k < formation.length; k++) {
      int[] line = formation[k];
      float cx = horizontal(i, k, formation.length);
      for (int j = 0; j < line.length; j++) {
        float cy = vertical(j, line.length);
        Player p = a.starters.get(line[j]);
        float amount = MotionTimeline.smooth((entry - .62f * k / (formation.length - 1)) / .38f);
        disc(cx, cy, 22, blend(green, tone, amount));
        mid(p.number, cx, cy, 42, 25, blend(green, bg, amount));
        float slot = Math.min(181, 617f / (formation.length - 1) - 4);
        // Allow for the focus stroke around either this shirt or the one below.
        boolean tight = line.length >= 5;
        float label = cy + (tight ? 38 : 44);
        s.box(cx - slot / 2, label - 13, slot, 27, 7, green);
        mid(p.shortEn, cx, label, slot, tight ? 21 : 24, blend(green, ink, amount));
      }
    }
  }

  void grid(int x, int grid) {
    s.border(x + 39, 556, 777, 361, 5, 2, grid);
    s.line(x + 427, 556, x + 427, 917, 2, grid);
    s.border(x + 370, 680, 114, 114, 57, 2, grid);
    s.border(x + 39, 637, 123, 200, 1, 2, grid);
    s.border(x + 693, 637, 123, 200, 1, 2, grid);
  }

  void roster(
      Match game,
      Match.Side side,
      int i,
      int[][] formation,
      MotionTimeline.Step view,
      boolean roster) {
    int x = xs[i], moving = -1;
    if (roster
        && formation != null
        && side.starters.size() == 11
        && Boolean.FALSE.equals(view.prior)
        && d.pick < 0) {
      for (int j = 0; j < side.starters.size(); j++) {
        Player player = side.starters.get(j);
        if (!player.number.isEmpty() && d.detailControls.remembered(game, i, player)) {
          if (moving >= 0) {
            moving = -1;
            break;
          }
          moving = j;
        }
      }
    }
    if (moving >= 0) grid(x, alpha(muted, (int) (90 * (1 - view.ease()))));
    for (int j = 0; j < Math.min(12, side.starters.size()); j++) {
      Player p = side.starters.get(j);
      float left = x + 34 + (j / 6) * 405, y = 573 + (j % 6) * 63;
      if (d.pick == j && d.playerSide == i) {
        s.box(left - 9, y - 27, 384, 54, 17, blend(card, blue, .14f));
        ring(left - 9, y - 25, 384, 50, 16);
      }
      if (j != moving) mid(p.number, left + 19, y, 42, 23, muted);
      else s.clip(left + 50, y - 29, 340 * view.portion(.48f, 1), 58);
      String line = line(p.position);
      if (!line.isEmpty()) {
        boolean boundary = j % 6 == 0 || !line.equals(line(side.starters.get(j - 1).position));
        if (boundary && j % 6 != 0)
          s.line(left, y - 31, left + 366, y - 31, 1.5f, alpha(muted, 70));
        int tone = GameChart.bySide(this, game, i);
        s.box(left + 314, y - 18, 59, 36, 11, alpha(tone, 24));
        mid(line, left + 343, y, 54, 20, tone);
      }
      playerLabel(p.en, left + 53, y, line.isEmpty() ? 322 : 250, 25, Surface.LEFT);
      if (j == moving) s.restoreClip();
    }
    if (moving >= 0)
      transfer(
          i,
          moving,
          formation,
          side.starters.get(moving),
          x + 53 + (moving / 6) * 405,
          573 + (moving % 6) * 63,
          view.ease(),
          GameChart.bySide(this, game, i));
  }

  private String line(String role) {
    switch (role) {
      case "G": case "GK": return t("门将", "GK");
      case "D": case "LB": case "RB": case "CB": case "CD":
      case "CD-L": case "CD-R": case "SW": return t("后卫", "DF");
      case "M": case "DM": case "CM": case "CM-L": case "CM-R": case "AM":
      case "AM-L": case "AM-R": case "LM": case "RM": return t("中场", "MF");
      case "F": case "CF": case "RCF": case "CF-L": case "CF-R":
      case "LF": case "RF": return t("前锋", "FW");
      default: return "";
    }
  }
}
