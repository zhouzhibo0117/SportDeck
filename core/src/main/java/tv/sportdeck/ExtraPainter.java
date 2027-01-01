package tv.sportdeck;

final class ExtraPainter extends Painter {
  ExtraPainter(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void map(ShotZones zones, Studio.Row row) {
    boolean nba = zones.game.nba();
    int z = row.bucket;
    mid(z < 0 ? t("全部坐标", "All locations") : row.name, 413, 398, 524, 31, ink);
    float w = nba ? 338 : 527, h = 310, x = 413 - w / 2, y = 450;
    s.border(x, y, w, h, 6, 2, muted);
    if (nba) {
      s.border(x + .34f * w, y, w * .32f, h * 19 / 46, 0, 2, muted);
      float cy = y + h * 5.25f / 46;
      s.border(406, cy - 7, 14, 14, 7, 2, muted);
      double arc = Math.acos(22 / 23.75);
      float prev = x + w * .06f, top = y;
      for (int n = 0; n <= 44; n++) {
        double angle = Math.PI - arc - n * (Math.PI - 2 * arc) / 44;
        float nx = 413 + (float) Math.cos(angle) * 23.75f * w / 50;
        float ny = cy + (float) Math.sin(angle) * 23.75f * h / 46;
        s.line(prev, top, nx, ny, 2, muted);
        prev = nx;
        top = ny;
      }
      s.line(prev, top, prev, y, 2, muted);
    } else {
      s.line(413, y, 413, y + h, 2, muted);
      for (int side = 0; side < 2; side++) {
        s.border(x + .84f * side * w, y + .2f * h, w * .16f, h * .6f, 0, 2, muted);
        s.border(x + .94f * side * w, y + .36f * h, w * .06f, h * .28f, 0, 2, muted);
      }
    }
    float focus = nba && (z == 1 || z == 2) && !zones.dots.isEmpty()
        ? cue(63, zones.game.key + "/" + z, 625, true) : 1;
    if (focus < 1) new CourtCue(this).highlight(z, focus);
    for (int pass = 0; pass <= 1; pass++) {
      for (ShotZones.Dot dot : zones.dots) {
        boolean active = z == -1 || z == dot.zone && CourtCue.reached(dot, focus);
        if (active != (pass == 1)) continue;
        boolean first = dot.side == zones.game.sideAt(0);
        int color = active ? GameChart.bySide(this, zones.game, dot.side) : alpha(muted, 75);
        float r = active ? 6 : 3, px = x + w * dot.x, py = y + h * dot.y;
        if (first) disc(px, py, r, color);
        else s.box(px - r, py - r, 2 * r, 2 * r, 1, color);
        if (active && dot.made) s.border(px - 10, py - 10, 20, 20, 10, 2, ink);
      }
    }
    for (int slot = 0; slot < 2; slot++) {
      int i = zones.game.sideAt(slot);
      String name = (slot == 0 ? "●  " : "■  ") + zones.game.team(i).scoreLabel(en);
      String stat = z < 0 ? "" + zones.mapped[i] : zones.stat(i, z, en);
      mid(name + "   " + stat, 413, 798 + 46 * slot, 530, 28, GameChart.team(this, zones.game, slot));
    }
    if (!zones.dots.isEmpty()) {
      String label = nba ? t("外圈表示命中", "Ring = made") : t("外圈表示进球", "Ring = goal");
      mid(label, 413, 892, 520, 23, muted);
    } else {
      s.box(208, 572, 410, 63, 19, card);
      mid(t("暂无有效坐标", "No mapped attempts"), 413, 604, 393, 28, ink);
    }
  }

  void plot(ScoreStory story, Analysis.Play selected, int peak) {
    Match m = story.game;
    mid(story.clock(selected) + "    " + m.displayScore(selected), 413, 406, 545, 38, ink);
    float axis = m.nba() ? -1 : 1, x = 144, y = 614, cx = x, cy = y;
    s.line(x, y, 682, y, 2, muted);
    for (Analysis.Play p : story.plays) {
      float next = 144 + 538f * p.elapsed / story.duration;
      float level = 614 - 111f * axis * (p.home - p.away) / Math.max(1, peak);
      GameChart.step(this, m, x, y, next, level, 614, 3);
      x = next;
      y = level;
      if (p == selected) {
        cx = x;
        cy = y;
      }
    }
    s.line(cx, 487, cx, 741, 2, ink);
    disc(cx, cy, 12, ink);
    disc(cx, cy, 6, bg);
    mid(m.teamAt(0).name(en) + t(" 领先 ↑", " ahead ↑"), 413, 463, 548, 25, GameChart.team(this, m, 0));
    mid(m.teamAt(1).name(en) + t(" 领先 ↓", " ahead ↓"), 413, 761, 548, 25, GameChart.team(this, m, 1));
    playerLabel(
        selected.player.isEmpty() ? m.team(selected.side).name(en) : selected.player,
        413,
        841,
        537,
        32,
        Surface.CENTER);
  }
}
