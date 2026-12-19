package tv.sportdeck;

import static tv.sportdeck.Match.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

/** Team comparisons first, then the complete set of players with published match stats. */
final class BoxScore extends Painter {
  private static final int PLAYER_ROWS = 6;
  private static final String[] FOOT = {
    "possessionPct", "totalShots", "shotsOnTarget", "blockedShots", "wonCorners", "offsides",
    "totalPasses", "accuratePasses", "totalCrosses", "accurateCrosses", "totalLongBalls",
        "accurateLongBalls",
    "totalTackles", "effectiveTackles", "interceptions", "totalClearance", "effectiveClearance",
        "saves",
    "foulsCommitted", "yellowCards", "redCards", "penaltyKickShots", "penaltyKickGoals"
  };
  private static final String[] NBA = {
    "fieldGoalsMade-fieldGoalsAttempted", "fieldGoalPct",
        "threePointFieldGoalsMade-threePointFieldGoalsAttempted", "threePointFieldGoalPct",
        "freeThrowsMade-freeThrowsAttempted", "freeThrowPct",
    "pointsInPaint", "fastBreakPoints", "turnoverPoints", "assists", "turnovers", "largestLead",
    "totalRebounds", "offensiveRebounds", "defensiveRebounds", "steals", "blocks", "fouls",
    "technicalFouls", "flagrantFouls", "teamTurnovers", "totalTurnovers", "leadChanges",
        "leadPercentage"
  };
  private final Match game;
  private final Detail detail;

  BoxScore(Surface s, Deck d, long now, Match game, Detail detail) {
    super(s, d, now);
    this.game = game;
    this.detail = detail;
  }

  private static int sheets(Side side) {
    return (side.players.size() + PLAYER_ROWS - 1) / PLAYER_ROWS;
  }

  static int pages(Detail detail) {
    return 2 + sheets(detail.sides[0]) + sheets(detail.sides[1]);
  }

  static int side(Detail info, int index) {
    return index < 2 + sheets(info.sides[0]) ? 0 : 1;
  }

  static List<Player> visible(Detail info, int index) {
    if (index < 2 || index >= pages(info)) return Collections.emptyList();
    int side = side(info, index);
    List<Player> rows = info.sides[side].players;
    int start = (index - 2 - (side == 0 ? 0 : sheets(info.sides[0]))) * PLAYER_ROWS;
    return rows.subList(start, Math.min(start + PLAYER_ROWS, rows.size()));
  }

  void draw(int index) {
    if (game.state == State.PRE) {
      empty(
          t("本场尚未开始", "Game has not started"),
          t("开赛后显示球队和球员技术统计", "Team and player statistics appear after kickoff"),
          960,
          656,
          1370);
    } else if (index < 2) {
      teams(index);
    } else {
      int home = sheets(detail.sides[0]);
      if (index < 2 + home) players(0, index - 2);
      else players(1, index - 2 - home);
    }
  }

  private String get(int i, String key) {
    String v = detail.sides[i].stats.get(key);
    if (v == null) v = value(game.team(i), key);
    if (key.equals("leadPercentage") && !v.equals("–") && !v.endsWith("%")) v += "%";
    return v;
  }

  private static final Icon[] NBA_GROUPS = {Icon.RIM, Icon.BASKETBALL, Icon.REBOUND, Icon.TABLE};
  private static final Icon[] SOCCER_GROUPS = {Icon.TARGET, Icon.PASS, Icon.SHIELD, Icon.CARD};

  private void teams(int index) {
    String[] keys = game.nba() ? NBA : FOOT;
    String[] labels =
        (game.nba()
                ? t(
                    "投篮命中 / 出手|投篮命中率|三分命中 / 出手|三分命中率|罚球命中 /"
                        + " 出手|罚球命中率|内线得分|快攻得分|利用失误得分|助攻|失误|最大领先|总篮板|进攻篮板|防守篮板|抢断|盖帽|犯规|技术犯规|恶意犯规|全队失误|总失误|领先交替|领先时间占比",
                    "Field goals|FG %|3-pointers|3PT %|Free throws|FT %|Points in paint|Fast break"
                        + " points|Points off turnovers|Assists|Turnovers|Largest"
                        + " lead|Rebounds|Offensive rebounds|Defensive"
                        + " rebounds|Steals|Blocks|Fouls|Technical fouls|Flagrant fouls|Team"
                        + " turnovers|Total turnovers|Lead changes|Time leading")
                : t(
                    "控球率|射门|射正|射门被挡|角球|越位|传球|传球成功|传中|传中成功|长传|长传成功|抢断尝试|抢断成功|拦截|解围|有效解围|扑救|犯规|黄牌|红牌|点球尝试|点球命中",
                    "Possession|Shots|On target|Shots blocked|Corners|Offsides|Passes|Passes"
                        + " completed|Crosses|Accurate crosses|Long balls|Accurate long"
                        + " balls|Tackles|Tackles won|Interceptions|Clearances|Effective"
                        + " clearances|Saves|Fouls|Yellow cards|Red cards|Penalty"
                        + " attempts|Penalties scored"))
            .split("[|]");
    String[] sections =
        (game.nba()
                ? t("投篮|进攻|篮板与防守|其他数据", "Shooting|Offense|Rebounding & defense|Game stats")
                : t("进攻|传球|防守|犯规与点球", "Attack|Distribution|Defense|Discipline & penalties"))
            .split("[|]");
    for (int col = 0; col < 2; col++) {
      int x = 88 + 889 * col, group = index * 2 + col;
      s.box(x, 443, 855, 512, 30, card);
      badge(game.home, x + 56, 493, 43);
      badge(game.away, x + 799, 493, 43);
      left(game.home.abbr, x + 92, 493, 119, 23, orange);
      right(game.away.abbr, x + 763, 493, 119, 23, blue);
      centered(
          (game.nba() ? NBA_GROUPS : SOCCER_GROUPS)[group],
          sections[group],
          x + 427,
          493,
          417,
          30,
          ink);
      int n = 0;
      for (int j = group * 6; j < Math.min(group * 6 + 6, keys.length); j++) {
        String a = get(0, keys[j]), b = get(1, keys[j]);
        if (a.equals("–") && b.equals("–")) continue;
        float y = 570 + 64 * n++;
        s.line(x + 33, y - 32, x + 822, y - 32, 1.4f, soft);
        mid(a, x + 113, y, 174, 30, ink);
        text(labels[j], x + 427, y, 414, 25, false, CENTER, muted);
        mid(b, x + 742, y, 174, 30, ink);
      }
      if (n == 0) mid(t("暂无已发布数据", "No stats available"), x + 427, 718, 728, 28, muted);
    }
  }

  private void players(int side, int page) {
    boolean nba = game.nba();
    Side data = detail.sides[side];
    Team team = game.team(side);
    String[] headers =
        (nba
                ? t(
                    "分钟|得分|篮板|助攻|投篮|三分|罚球|抢断|盖帽|失误|犯规|正负值",
                    "MIN|PTS|REB|AST|FG|3PT|FT|STL|BLK|TO|PF|+/-")
                : t(
                    "进球|助攻|射门|射正|被犯规|犯规|黄牌|红牌|扑救",
                    "Goals|Assists|Shots|On target|Fouls won|Fouls|Yellow|Red|Saves"))
            .split("[|]");
    int[] order =
        nba
            ? new int[] {6, 0, 1, 2, 3, 4, 10, 7, 8, 9, 11, 5}
            : new int[] {0, 1, 2, 3, 4, 5, 6, 7, 8};
    s.box(88, 443, 1744, 512, 30, card);
    insetMarker(88, 443, 1744, 512);
    badge(team, 139, 494, 48);
    left(team.name(en), 180, 494, 390, 29, ink);
    float first = 599, step = 1204f / headers.length;
    for (int j = 0; j < headers.length; j++)
      mid(headers[j], first + (j + .5f) * step, 494, step - 8, 23, muted);
    for (int i = page * PLAYER_ROWS;
        i < Math.min((page + 1) * PLAYER_ROWS, data.players.size());
        i++) {
      Player p = data.players.get(i);
      float y = 566 + 68 * (i % PLAYER_ROWS);
      s.line(118, y - 34, 1801, y - 34, 1.5f, soft);
      if (d.pick == i % PLAYER_ROWS) {
        s.box(110, y - 31, 1700, 62, 17, blend(card, blue, .14f));
        insetMarker(110, y - 31, 1700, 62);
        ring(110, y - 29, 1700, 58, 15);
      }
      mid(p.number, 144, y, 62, 23, muted);
      playerLabel(p.en, 192, y, 393, 27, LEFT);
      for (int j = 0; j < headers.length; j++) {
        String value = order[j] < p.stats.length ? p.stats[order[j]] : "–";
        mid(
            value,
            first + (j + .5f) * step,
            y,
            step - 8,
            26,
            order[j] == 0 ? (side == 0 ? orange : blue) : ink);
      }
    }
  }
}
