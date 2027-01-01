package tv.sportdeck;

import static tv.sportdeck.Match.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

/** Team comparisons first, then the complete set of players with published match stats. */
final class BoxScore extends Painter {
  static final int PLAYER_ROWS = 6;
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

  static int sheets(Side side) {
    return (side.players.size() + PLAYER_ROWS - 1) / PLAYER_ROWS;
  }

  static int pages(Detail detail) {
    return 2 + sheets(detail.sides[0]) + sheets(detail.sides[1]);
  }

  static int start(Match game, Detail info, int side) {
    int first = game.sideAt(0);
    return side == first ? 2 : 2 + sheets(info.sides[first]);
  }

  static int side(Match game, Detail info, int index) {
    int second = game.sideAt(1);
    return index < start(game, info, second) ? 1 - second : second;
  }

  static List<Player> visible(Match game, Detail info, int index) {
    if (index < 2 || index >= pages(info)) return Collections.emptyList();
    int side = side(game, info, index);
    List<Player> rows = info.sides[side].players;
    int start = (index - start(game, info, side)) * PLAYER_ROWS;
    return rows.subList(start, Math.min(start + PLAYER_ROWS, rows.size()));
  }

  void draw(int index) {
    if (game.state == State.PRE) {
      empty(
          t("本场尚未开始", "Game has not started"),
          t("开赛后显示球队和球员技术统计", "Team and player stats appear when the game starts"),
          960,
          656,
          1370);
    } else if (index < 2) {
      reusable(
          index == 0 ? PanelStamp.Slot.TOTALS : PanelStamp.Slot.DEFENSE,
          game,
          detail,
          () -> teams(index));
      for (int col = 0; col < 2; col++) {
        int x = 88 + 889 * col;
        badge(game.teamAt(0), x + 56, 493, 43);
        badge(game.teamAt(1), x + 799, 493, 43);
      }
    } else {
      int active = side(game, detail, index);
      players(active, index - start(game, detail, active));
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
                    "FGM / FGA|FG%|3PM / 3PA|3PT%|FTM / FTA|FT%|Points in paint|Fast break"
                        + " points|Points off turnovers|Assists|Turnovers|Largest"
                        + " lead|Rebounds|Offensive rebounds|Defensive"
                        + " rebounds|Steals|Blocks|Fouls|Technical fouls|Flagrant fouls|Team"
                        + " turnovers|Total turnovers|Lead changes|Time leading")
                : t(
                    "控球率|射门|射正|射门被挡|角球|越位|传球|传球成功|传中|传中成功|长传|长传成功|抢断尝试|抢断成功|拦截|解围|有效解围|扑救|犯规|黄牌|红牌|点球尝试|点球命中",
                    "Possession|Shots|On target|Shots blocked|Corners|Offsides|Passes|Passes"
                        + " completed|Crosses|Accurate crosses|Long balls|Accurate long"
                        + " balls|Tackles attempted|Tackles won|Interceptions|Clearances|Effective"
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

      left(game.teamAt(0).scoreLabel(en), x + 92, 493, 119, 23, GameChart.team(this, game, 0));
      right(game.teamAt(1).scoreLabel(en), x + 763, 493, 119, 23, GameChart.team(this, game, 1));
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
        String a = get(game.sideAt(0), keys[j]), b = get(game.sideAt(1), keys[j]);
        if (a.equals("–") && b.equals("–")) continue;
        float y = 570 + 64 * n++;
        s.line(x + 33, y - 32, x + 822, y - 32, 1.4f, soft);
        if (game.nba()) {
          a = made(a);
          b = made(b);
        }
        mid(a, x + 113, y, 174, 30, ink);
        text(labels[j], x + 427, y, 414, 25, false, CENTER, muted);
        mid(b, x + 742, y, 174, 30, ink);
      }
      if (n == 0) mid(t("暂无统计", "No stats"), x + 427, 718, 728, 28, muted);
    }
  }

  static boolean missing(Player p, int j) {
    return j >= p.stats.length
        || p.stats[j] == null
        || p.stats[j].isEmpty()
        || "–".equals(p.stats[j])
        || "—".equals(p.stats[j])
        || "-".equals(p.stats[j]);
  }

  private PlayerCues.Sheet sheet(boolean nba, Side data, boolean shooting) {
    String[] headers =
        (nba
                ? (shooting
                    ? t("分钟|得分|投篮中/投|三分中/投|罚球中/投|正负值", "MIN|PTS|FGM/A|3PM/A|FTM/A|+/-")
                    : t("分钟|得分|篮板|助攻|抢断|盖帽|失误|犯规|正负值", "MIN|PTS|REB|AST|STL|BLK|TO|PF|+/-"))
                : t(
                    "进球|助攻|射门|射正|被犯规|犯规|黄牌|红牌|扑救",
                    "Goals|Assists|Shots|On target|Fouls won|Fouls|Yellow|Red|Saves"))
            .split("[|]");
    int[] order =
        nba
            ? (shooting ? new int[] {6, 0, 3, 4, 10, 5} : new int[] {6, 0, 1, 2, 7, 8, 9, 11, 5})
            : new int[] {0, 1, 2, 3, 4, 5, 6, 7, 8};
    int used = 0;
    for (int j = 0; j < order.length; j++)
      for (Player player : data.players)
        if (!missing(player, order[j])) {
          headers[used] = headers[j];
          order[used++] = order[j];
          break;
        }
    return new PlayerCues.Sheet(Arrays.copyOf(headers, used), Arrays.copyOf(order, used), shooting);
  }

  private void players(int side, int page) {
    boolean nba = game.nba();
    Side data = detail.sides[side];
    Team team = game.team(side);
    boolean shooting = nba && d.shooting;
    PlayerCues.Sheet sheet = sheet(nba, data, shooting);
    int[] order = sheet.order;
    String[] headers = sheet.labels;
    s.box(88, 443, 1744, 512, 30, card);
    badge(team, 139, 494, 48);
    teamLabel(team.name(en), 180, 494, nba ? 370 : 543, 29, ink);
    if (headers.length == 0)
      right(t("暂无个人统计", "No individual stats"), 1780, 492, 630, 26, muted);
    float first = 743, step = sheet.step;
    PlayerCues fx = new PlayerCues(this, game, data, side, page, sheet);
    if (fx.moving()) fx.other = sheet(true, data, !shooting);
    if (nba)
      centered(
          Icon.LEFTRIGHT,
          shooting ? t("投篮", "Shooting") : t("基础", "Basic"),
          646,
          494,
          168,
          22,
          blue);
    if (fx.moving()) fx.exchange(null, 494, false, ink);
    else for (int j = 0; j < headers.length; j++)
      mid(headers[j], sheet.center(j), 494, step - 8, 23, muted);
    for (int i = page * PLAYER_ROWS;
        i < Math.min((page + 1) * PLAYER_ROWS, data.players.size());
        i++) {
      Player p = data.players.get(i);
      float y = 566 + 68 * (i % PLAYER_ROWS);
      s.line(118, y - 34, 1801, y - 34, 1.5f, soft);
      if (d.pick == i % PLAYER_ROWS) {
        s.box(110, y - 31, 1700, 62, 17, blend(card, blue, .14f));
        ring(110, y - 29, 1700, 58, 15);
      }
      boolean selected = d.pick == i % PLAYER_ROWS;
      int tone = GameChart.bySide(this, game, side);
      if (nba && !p.number.isEmpty())
        s.box(121, y - 20, 52, 40, 12, blend(card, tone, dark ? .32f : .14f));
      mid(p.number, 147, y, 48, 23, nba ? ink : muted);
      float start = 192;
      if (nba && selected && s.measure(p.en, ViewerType.size(d, 30), true) < first - 280
          && portrait(game.league, p, 216, y, 49) == Portrait.READY) start += 64;
      playerLabel(p.en, start, y, first - 22 - start, selected ? 30 : 27, LEFT);
      if (fx.moving()) {
        fx.exchange(p, y, selected, tone);
        continue;
      }
      for (int j = 0; j < headers.length; j++) {
        if (missing(p, order[j])) {
          mid("—", first + (j + .5f) * step, y, step - 8, 24, blend(card, muted, .68f));
          continue;
        }
        String value = shooting ? made(p.stats[order[j]]) : p.stats[order[j]];
        int column = order[j];
        float cx = first + (j + .5f) * step;
        if (selected && fx.special(p, column, cx, y)) continue;
        boolean key = !nba && (column == 0 || column == 6 || column == 7);
        if (key && value.matches("[1-9][0-9]*")) {
          int color = column == 0 ? tone : EventNames.tint(this, column == 6 ? "Yellow" : "Red");
          centered(column == 0 ? Icon.BALL : Icon.CARD, value, cx, y, step - 8, 26, color);
        } else mid(value, cx, y, step - 8, 26, key ? muted : column == 0 ? tone : ink);
      }
      if (selected && nba && !fx.moving()) fx.summary(p, y, start);
    }
    if (!nba) fx.assist();
  }

  static String made(String s) {
    int i = s.indexOf('-');
    return i > 0
            && Character.isDigit(s.charAt(i - 1))
            && i + 1 < s.length()
            && Character.isDigit(s.charAt(i + 1))
        ? s.replace('-', '/')
        : s;
  }
}
