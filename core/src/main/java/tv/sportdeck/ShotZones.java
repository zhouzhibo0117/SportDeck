package tv.sportdeck;

import java.util.*;

/** Partition exactly the points drawn on the shared court. Never invent a missing location. */
final class ShotZones implements MatchExtras.Page {
  static final class Dot {
    final int side, zone;
    final float x, y;
    final boolean made;

    Dot(int side, int zone, double x, double y, boolean made) {
      this.side = side;
      this.zone = zone;
      this.x = (float) x;
      this.y = (float) y;
      this.made = made;
    }
  }

  final Match game;
  final List<Dot> dots = new ArrayList<>();
  final int[][] shots = new int[2][5], made = new int[2][5];
  final int[] missing = new int[2], mapped = new int[2], outside = new int[2];
  final int[] total = {-1, -1};

  ShotZones(Match game, Match.Detail detail) {
    this.game = game;
    for (int side = 0; side < 2; side++) {
      Match.Side team = detail.sides[side];
      String number =
          team.stats.get(game.nba() ? "fieldGoalsMade-fieldGoalsAttempted" : "totalShots");
      if (number != null) {
        if (game.nba() && number.matches("[0-9]{1,3}[-–/][0-9]{1,3}"))
          total[side] = Integer.parseInt(number.split("[-–/]")[1]);
        else if (!game.nba() && number.matches("[0-9]{1,3}"))
          total[side] = Integer.parseInt(number);
      }
      if (game.nba()) {
        missing[side] = team.missingLocations;
        outside[side] = team.heaves;
        for (Match.Shot p : team.shots) {
          if (p.visible()) add(new Dot(side, court(p), p.x / 50, (p.y + 5.25) / 46, p.made));
          else outside[side]++;
        }
      } else {
        for (Analysis.Attempt p : detail.analysis.attempts) {
          if (p.side != side) continue;
          double depth = Math.min(p.x, 100 - p.x), lateral = Math.abs(p.y - 50);
          int zone =
              depth <= 6 && lateral <= 14
                  ? 0
                  : depth <= 16 && lateral <= 30 ? 1 : depth <= 16 ? 2 : 3;
          add(new Dot(side, zone, p.x / 100, p.y / 100, EventNames.scored(p.kind)));
        }
        missing[side] = Math.max(0, detail.analysis.totalShots[side] - mapped[side]);
      }
      missing[side] = Math.max(missing[side], total[side] - mapped[side] - outside[side]);
    }
  }

  private void add(Dot p) {
    dots.add(p);
    shots[p.side][p.zone]++;
    mapped[p.side]++;
    if (p.made) made[p.side][p.zone]++;
  }

  private static int court(Match.Shot p) {
    double x = Math.abs(p.x - 25), distance = Math.hypot(x, p.y);
    if (distance <= 4) return 0;
    if (p.y <= Math.sqrt(23.75 * 23.75 - 22 * 22) && x >= 22) return 1;
    if (distance >= 23.75) return 2;
    return x <= 8 && p.y <= 13.75 ? 3 : 4;
  }

  private String name(int zone, boolean en) {
    String[] names =
        game.nba()
            ? (en
                ? new String[] {
                  "At rim · 4 ft", "Corners", "Above break", "Other paint", "Mid-range"
                }
                : new String[] {"篮下 4 英尺内", "底角", "弧顶与两翼", "其余禁区", "中距离"})
            : (en
                ? new String[] {"Goal area", "Other box", "Wide positions", "Further out"}
                : new String[] {"小禁区", "其余禁区", "两边路", "远距离"});
    return names[zone];
  }

  String stat(int side, int zone, boolean en) {
    int n = shots[side][zone];
    if (n == 0) {
      if (mapped[side] > 0 && missing[side] > 0) return en ? "0 mapped" : "有坐标 0 次";
      if (mapped[side] > 0 || total[side] == 0 && missing[side] == 0)
        return en ? "0 shots" : "0 次出手";
      return missing[side] > 0 ? (en ? "Unmapped" : "无坐标") : (en ? "Unknown" : "未知");
    }
    return made[side][zone]
        + "/"
        + n
        + String.format(Locale.US, "   %.1f%%", 100.0 * made[side][zone] / n);
  }

  public void build(Studio u, Studio.Screen s) {
    boolean en = u.d.english;
    u.title = game.nba() ? u.t("投篮区域", "Shot zones") : u.t("射门区域", "Shot zones");
    u.caption =
        game.nba()
            ? u.t("按位置分区 · 命中 / 出手", "By location · Made / attempted")
            : u.t("球场两端对称估算 · 进球 / 射门", "Both ends · Approx. zones · Goals / shots");
    if (MatchExtras.protectedGame(u, game)) return;
    int a = game.sideAt(0), b = 1 - a;
    for (int z = 0; z < (game.nba() ? 5 : 4); z++) {
      String text =
          game.team(a).scoreLabel(en)
              + "   "
              + stat(a, z, en)
              + "      ·      "
              + game.team(b).scoreLabel(en)
              + "   "
              + stat(b, z, en);
      Studio.Row row = u.row(Icon.TARGET, name(z, en), text, "", null);
      row.bucket = z;
      row.visual = MatchVisuals.zone(this, z, row.name);
    }
    // Keep the same team columns for location coverage and the zone breakdown.
    coverage(u, true);
    coverage(u, false);
  }

  private void coverage(Studio u, boolean plotted) {
    boolean split = game.nba() && !plotted;
    String label = plotted ? u.t("图内出手", "Mapped shots") : u.t("无坐标", "Unmapped");
    String extra = u.t("图外或超远", "Outside / heaves");
    int[] values = plotted ? mapped : missing;
    StringBuilder note = new StringBuilder();
    for (int i = 0; i < 2; i++) {
      int side = game.sideAt(i);
      note.append(game.team(side).name(u.d.english)).append(' ');
      if (split) note.append(label).append(' ');
      note.append(count(side, values));
      if (split) note.append("  ").append(extra).append(' ').append(count(side, outside));
      if (i == 0) note.append("   ·   ");
    }
    Studio.Row row = u.row(Icon.INFO, split ? u.t("未入图", "Not plotted") : label, note.toString(), "", null);
    row.visual = (p, x, y, w, h, active) -> {
      float cy = y + h / 2;
      coverageLine(p, x, split ? cy - 19 : cy, w, plotted ? Icon.LOCATION : Icon.INFO,
          label, values, split ? 24 : 27);
      if (split) coverageLine(p, x, cy + 19, w, Icon.PASS, extra, outside, 24);
      return true;
    };
  }

  private void coverageLine(Painter p, float x, float cy, float w, Icon icon,
      String label, int[] values, int size) {
    p.heading(icon, label, x + 32, cy, w - 760, size, p.muted);
    for (int i = 0; i < 2; i++) {
      int side = game.sideAt(i);
      int tone = values == mapped ? p.ink : values[side] > 0 ? p.orange : p.muted;
      p.mid(count(side, values), MatchVisuals.zoneColumn(x + w, i), cy, 252, size + 2, tone);
    }
  }

  private String count(int side, int[] values) {
    boolean known = mapped[side] + missing[side] + outside[side] > 0 || total[side] >= 0;
    return known ? Integer.toString(values[side]) : "—";
  }

  public boolean preview(ExtraPainter painter, Studio.Row row) {
    if (row == null
        || row.bucket < 0 && row.icon != Icon.INFO
        || ViewerPlayback.hidden(painter.d, game)) return false;
    painter.map(this, row);
    return true;
  }
}
