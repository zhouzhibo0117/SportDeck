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
          float x = horizontal(d.playerSide, k, shape.length), y = vertical(j, shape[k].length);
          if (!relay(game, detail, x, y)) ring(x - 21, y - 21, 42, 42, 21);
          return;
        }
  }

  private float horizontal(int side, int index, int size) {
    return xs[side] + 119 + 617f * index / (size - 1);
  }

  private float vertical(int index, int size) {
    return 721 + (index - (size - 1) * .5f) * Math.min(108, 380f / size);
  }

  private boolean relay(Match game, Detail detail, float x, float y) {
    String prefix = game.key + "/";
    float p = cue(29, prefix + (d.playerSide * 11 + d.pick), 360, false);
    String before = previousCue(29);
    if (p >= 1 || !before.startsWith(prefix)) return false;
    int index = Integer.parseInt(before.substring(prefix.length()));
    int side = index / 11;
    if (side > 1) return false;
    int[][] shape = Formation.positions(detail.sides[side]);
    if (shape == null) return false;
    for (int k = 0; k < shape.length; k++)
      for (int j = 0; j < shape[k].length; j++)
        if (shape[k][j] == index % 11) {
          float px = horizontal(side, k, shape.length), py = vertical(j, shape[k].length);
          float phi = (float) Math.toDegrees(Math.atan2(y - py, x - px));
          float a = 180 * (1 - CueInk.part(p, 0, .78f)), b = 180 * CueInk.part(p, .23f, 1);
          CueInk marks = new CueInk(this);
          marks.arc(px, py, 27, phi - a, a * 2, 4, focus);
          marks.arc(x, y, 27, phi + 180 - b, b * 2, 4, focus);
          return true;
        }
    return false;
  }

  // Slightly curved paths keep crossing number discs separated at midfield.
  private static final int[][] BENDS = {
    {-6, -15}, {69, 29}, {-8, 5}, {-18, -9}, {-4, -12}, {-1, -3},
    {-23, -22}, {-10, 21}, {5, 14}, {0, 0}, {4, -10}
  };

  void transfer(Match game, Side side, int i, int[][] shape, float q) {
    int x = xs[i], tone = GameChart.bySide(this, game, i);
    float p = CueInk.part(q, .12f, .82f), curve = 4 * p * (1 - p);
    int green = dark ? 0xff102e2d : 0xffe1f0eb;
    int paint = dark ? 0xff34645b : 0xff91b7aa;
    s.box(x + 25, 543, 805, 387, 18, blend(green, card, p));
    grid(x, blend(paint, card, p));
    float list = CueInk.part(q, .79f, 1);
    if (list > 0) roster(game, side, i, list);
    for (int col = 0; col < shape.length; col++)
      for (int row = 0; row < shape[col].length; row++) {
        int j = shape[col][row];
        Player player = side.starters.get(j);
        float ax = horizontal(i, col, shape.length), ay = vertical(row, shape[col].length);
        float bx = x + 53 + j / 6 * 405, by = 573 + j % 6 * 63;
        float cx = CueInk.lerp(ax, bx, p) + curve * BENDS[j][0];
        float cy = CueInk.lerp(ay, by, p) + curve * BENDS[j][1];
        if (q < .16f)
          mid(player.shortEn, ax, ay + (shape[col].length >= 5 ? 38 : 44),
              Math.min(181, 617f / (shape.length - 1) - 4), shape[col].length >= 5 ? 21 : 24,
              blend(ink, green, CueInk.part(q, 0, .16f)));
        disc(cx, cy, 22, blend(tone, card, list));
        mid(player.number, cx, cy, 42, 25 - 2 * list, blend(bg, muted, list));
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

  void roster(Match game, Side side, int i, float visibility) {
    int x = xs[i];
    for (int j = 0; j < Math.min(12, side.starters.size()); j++) {
      Player p = side.starters.get(j);
      float left = x + 34 + (j / 6) * 405, y = 573 + (j % 6) * 63;
      if (d.pick == j && d.playerSide == i) {
        s.box(left - 9, y - 27, 384, 54, 17, blend(card, blue, .14f));
        ring(left - 9, y - 25, 384, 50, 16);
      }
      if (visibility >= 1) mid(p.number, left + 19, y, 42, 23, muted);
      else s.clip(left + 50, y - 31, 340 * visibility, 62);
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
      if (visibility < 1) s.restoreClip();
    }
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
