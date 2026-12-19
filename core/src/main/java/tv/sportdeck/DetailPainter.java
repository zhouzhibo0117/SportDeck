package tv.sportdeck;

import static tv.sportdeck.Match.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

/** Detail panels retain the scoreboard while the heavier event payload is in flight. */
final class DetailPainter extends Painter {
  private Match game;
  private Detail detail;
  private final int[] xs = {88, 977};

  DetailPainter(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void draw(Match m) {
    draw(m, null);
  }

  void draw(Match m, AtlasPainter map) {
    if (m == null) return;
    game = m;
    detail = d.boards.details(m);
    if (map == null)
      s.gradient(
          0,
          0,
          1920,
          512,
          true,
          new int[] {blend(bg, m.home.color, .16f), bg, blend(bg, m.away.color, .16f)},
          new float[] {0, .5f, 1});
    if (map == null)
      s.gradient(0, 0, 1920, 512, false, new int[] {alpha(bg, 0), bg}, new float[] {0, 1});
    else
      s.gradient(
          0,
          0,
          1920,
          1080,
          false,
          new int[] {alpha(bg, 0), alpha(bg, 60), bg},
          new float[] {0, .38f, 1});
    symbol(122, 87, Icon.BACK, d.tools && d.col == 0, false);
    league(m, 205, 87, 45);
    left(m.league.label(en), 244, 87, 480, 28, ink);
    boolean liveVideo = d.watchable(m, now);
    if (liveVideo) watchButton(1258, 87, 242, d.tools && d.col == Deck.WATCH_TOOL);
    String where = en ? m.venue : m.venueZh;
    caption(
        where.isEmpty() ? Icon.CALENDAR : Icon.LOCATION,
        Dates.format(m.start, "MM/dd") + (where.isEmpty() ? "" : "   ·   " + where),
        liveVideo ? 1115 : 1385,
        87,
        liveVideo ? 378 : 648,
        25,
        muted,
        RIGHT,
        false,
        false);
    boolean defaultTab = d.defaultTab == d.tab;
    control(1588, 53, 244, 68, 34, false);
    pill(
        1710,
        87,
        244,
        68,
        defaultTab ? Icon.CHECK : Icon.PIN,
        defaultTab ? t("默认页", "Default tab") : t("设为默认", "Set default"),
        defaultTab,
        d.tools && d.col == Deck.DEFAULT_TOOL);
    symbol(1534, 87, Icon.CENTER_HUB, d.tools && d.col == 4, false);
    symbol(1440, 87, d.favorite(m) ? Icon.STARRED : Icon.STAR, d.tools && d.col == 3, false);
    if (d.tools && (d.col == 1 || d.col == 2)) {
      float x = d.col == 1 ? 84 : 1194;
      control(x, 151, 642, 158, 39, false);
      ring(x, 151, 642, 158, 39);
    }
    right(m.home.name(en), 565, 230, 473, 42, ink);
    badge(m.home, 646, 230, 126);
    mid(m.state == State.PRE ? Dates.format(m.start, "HH:mm") : m.score(), 960, 208, 446, 88, ink);
    centered(
        statusIcon(m),
        m.state == State.PRE ? m.status(en) : phase(m, false),
        960,
        282,
        460,
        26,
        m.live() ? red : muted);
    badge(m.away, 1274, 230, 126);
    left(m.away.name(en), 1355, 230, 475, 42, ink);
    control(389, 327, 1142, 78, 39, false);
    for (int i = 0; i < Deck.DETAIL_TABS; i++)
      pill(
          960 + (i - 2f) * 225,
          366,
          205,
          62,
          TABS[i],
          tab(i),
          i == d.tab,
          i == d.tab && !d.tools && !d.profiles && d.pick < 0);
    boolean statsDelayed =
        detail != null
            && (d.boards.detailError.equals(m.key) || m.live() && now - detail.fetched > 60000);
    if (statsDelayed) heading(Icon.WARNING, t("统计延迟", "Stats delayed"), 1558, 366, 274, 24, orange);
    s.beginContent();
    String foot = sync(m);
    Icon footIcon = syncIcon(m);
    Hint more = null, select = null;
    if (detail == null) {
      empty(
          d.boards.detailError.equals(m.key)
              ? t("暂时无法读取详情", "Details unavailable")
              : t("正在读取比赛数据", "Loading game details"),
          t("比分照常更新，详情会自动重试", "Scores update independently. Details retry automatically."),
          960,
          661,
          1450);
    } else {
      int total = d.infoCount(m), index = d.extra % total;
      if (total > 1) more = new Hint(Icon.DOWN, t("换一组  ", "Next  ") + (index + 1) + " / " + total);
      if (d.tab == 4) {
        new BoxScore(s, d, now, m, detail).draw(index);
        if (index >= 2) select = hint(Icon.OK, "选择球员", "Pick player");
        if (total > 1)
          more = new Hint(Icon.UPDOWN, t("翻页  ", "Page  ") + (index + 1) + " / " + total);
        if (m.state != State.PRE) {
          footIcon = index < 2 ? Icon.TABLE : Icon.PEOPLE;
          foot =
              index < 2
                  ? t("球队统计   ·   向下查看球员明细", "Team stats   ·   Down for player lines")
                  : t("已出场球员   ·   按本场表现排序", "Players who appeared   ·   Game stats");
        }
      } else if (d.tab == 3) {
        InsightsPainter insights = new InsightsPainter(s, d, now, m, detail);
        if (index == 0 && m.scored()) {
          footIcon = Icon.INSIGHTS;
          insights.rates();
          more = hint(Icon.DOWN, "球队荣誉", "Team honours");
          foot = t("按本场数据计算   ·   左为主队，右为客队", "Game calculations   ·   Home left, away right");
        } else {
          footIcon = Icon.CUP;
          insights.honors();
          more = total > 1 ? hint(Icon.UP, "高阶数据", "Advanced stats") : null;
          foot =
              m.nba()
                  ? t("近十季 NBA 总冠军", "NBA champions over ten seasons")
                  : t(
                      "收录主要联赛及杯赛冠军   ·   按赛季结束年或届次",
                      "Selected titles   ·   Season ending year or edition");
        }
      } else if (d.tab == 2) {
        if (d.profiles) new InsightsPainter(s, d, now, m, detail).profiles(index);
        else players(index);
        if (detail.pairs() > 0) {
          more =
              total > 1
                  ? new Hint(Icon.DOWN, t("换人  ", "Next player  ") + (index + 1) + " / " + total)
                  : null;
          select =
              d.profiles ? hint(Icon.OK, "个人档案", "Open player") : hint(Icon.OK, "球员资料", "Profiles");
          if (d.profiles) {
            footIcon = Icon.PEOPLE;
            foot = t("当前球员资料", "Current profiles");
          }
        }
      } else if (d.tab == 1) {
        if (m.state == State.PRE)
          empty(
              m.nba() ? t("等待开赛", "Waiting for tipoff") : t("首发尚未公布", "Lineups pending"),
              m.nba()
                  ? t("开赛后显示实际出手位置", "Shot locations appear after tipoff")
                  : t("球队公布首发后显示阵型", "Formations appear when confirmed"),
              960,
              660,
              1400);
        else {
          for (int i = 0; i < 2; i++)
            if (m.nba()) court(i);
            else pitch(i, index > 0);
          if (!m.nba()
              && (!detail.sides[0].starters.isEmpty() || !detail.sides[1].starters.isEmpty()))
            select = hint(Icon.OK, "选择球员", "Pick player");
          if (!m.nba() && total > 1)
            more =
                index == 0
                    ? hint(Icon.DOWN, "首发全名", "Full names")
                    : hint(Icon.DOWN, "阵型", "Formation");
          footIcon = m.nba() ? Icon.RIM : index > 0 || total == 1 ? Icon.JERSEY : Icon.TACTICS;
          foot =
              m.nba()
                  ? t(
                      "● 命中    × 未中    ·    不含罚球和超远压哨球",
                      "● Made   × Missed   ·   Excludes free throws and heaves")
                  : index > 0 || total == 1
                      ? t("首发名单   ·   球衣号码", "Starting lineups   ·   Shirt numbers")
                      : t(
                          "首发阵型示意   ·   两队均向右进攻",
                          "Starting formations   ·   Both teams attack right");
        }
      } else if (m.state == State.PRE) {
        recent(0);
        recent(1);
      } else if (m.nba()) {
        lead();
        if (index == 0) periods();
        else stats();
      } else {
        moments(index);
        stats();
      }
      if (statsDelayed) {
        footIcon = Icon.WARNING;
        foot = t("详情上次更新  ", "Stats last updated  ") + Dates.format(detail.fetched, "HH:mm:ss");
      }
    }
    if (d.tools)
      footer(
          footIcon,
          foot,
          hint(Icon.LEFTRIGHT, "选择", "Select"),
          (d.col == 1 || d.col == 2)
              ? hint(Icon.OK, "球队档案", "Open team")
              : hint(Icon.OK, "确认", "Confirm"),
          hint(Icon.DOWN, "切换视图", "Tabs"));
    else if (d.pick >= 0 && d.tab == 1)
      footer(
          footIcon,
          foot,
          hint(Icon.DPAD, "选择首发", "Select player"),
          hint(Icon.OK, "个人档案", "Open player"),
          hint(Icon.RETURN, "名单", "Lineup"));
    else if (d.pick >= 0)
      footer(
          footIcon,
          foot,
          hint(Icon.UPDOWN, "选择球员", "Pick player"),
          hint(Icon.OK, "个人档案", "Open player"),
          hint(Icon.RETURN, "统计", "Stats"));
    else if (d.profiles)
      footer(
          footIcon,
          foot,
          hint(Icon.LEFTRIGHT, "选择球员", "Choose player"),
          select,
          more,
          hint(Icon.RETURN, "对比", "Compare"));
    else
      footer(
          footIcon,
          foot,
          hint(Icon.LEFTRIGHT, "切换视图", "Tabs"),
          d.extra == 0 ? hint(Icon.UP, "选球队", "Teams") : null,
          more,
          select == null ? hint(Icon.RETURN, "上一页", "Return") : select);
  }

  private void panel(int side, String title, String subtitle, boolean team) {
    int x = xs[side];
    panelBox(x, 443, 855, 512, 30);
    if (team) badge(game.team(side), x + 52, 496, 45);
    float w = Math.min(370, s.measure(subtitle, 24, false));
    if (team) left(title, x + 90, 496, 700 - w, 31, ink);
    else
      heading(
          side == 0
              ? (game.nba() ? Icon.INSIGHTS : Icon.PULSE)
              : (game.nba() && d.extra == 0 ? Icon.TABLE : Icon.PODIUM),
          title,
          x + 33,
          496,
          760 - w,
          31,
          ink);
    text(subtitle, x + 820, 496, 376, 24, false, RIGHT, muted);
  }

  private void missing(int i, String msg) {
    mid(msg, xs[i] + 427, 727, 748, 29, muted);
  }

  private void moments(int page) {
    panel(0, t("关键事件", "Key Events"), t("最新在前", "Latest first"), false);
    if (detail.events.isEmpty()) {
      missing(0, t("暂未记录关键事件", "No key events recorded"));
      return;
    }
    for (int i = page * 5; i < Math.min((page + 1) * 5, detail.events.size()); i++) {
      Moment e = detail.events.get(i);
      float y = 577 + i % 5 * 76;
      if (i % 5 > 0) s.line(122, y - 38, 905, y - 38, 1, soft);
      left(e.time, 121, y, 113, 27, ink);
      badge(game.team(e.side), 266, y, 38);
      playerLabel(e.en.isEmpty() ? game.team(e.side).name(en) : e.en, 306, y, 366, 27, LEFT);
      int color = e.kind.contains("Red") ? red : e.kind.contains("Yellow") ? orange : muted;
      Icon mark =
          e.kind.contains("Card")
              ? Icon.CARD
              : e.kind.equals("Substitution")
                  ? Icon.SWAP
                  : e.kind.contains("Goal") || e.kind.contains("Scored")
                      ? Icon.BALL
                      : e.kind.contains("Saved") || e.kind.contains("Blocked")
                          ? Icon.SHIELD
                          : Icon.TARGET;
      caption(mark, eventName(e.kind), 906, y, 222, 24, color, RIGHT, false, false);
    }
  }

  private String eventName(String type) {
    if (en) return type;
    switch (type) {
      case "Goal":
        return "进球";
      case "Goal - Header":
        return "头球破门";
      case "Goal - Free-kick":
      case "Goal - Free Kick":
        return "任意球破门";
      case "Goal - Volley":
        return "凌空破门";
      case "Goal - Penalty":
        return "点球命中";
      case "Shot On Target":
        return "射正";
      case "Shot Off Target":
        return "射偏";
      case "Shot Blocked":
        return "射门被挡";
      case "Shot Hit Woodwork":
        return "击中门框";
      case "Yellow Card":
        return "黄牌";
      case "Red Card":
        return "红牌";
      case "Second Yellow Card":
        return "两黄变红";
      case "Penalty - Scored":
        return "点球命中";
      case "Own Goal":
        return "乌龙球";
      case "Penalty - Missed":
        return "点球射失";
      case "Penalty - Saved":
        return "点球被扑";
      case "Substitution":
        return "换人";
      default:
        return type.startsWith("Goal - ") ? "进球" : type;
    }
  }

  private String stat(int side, String key) {
    String v = detail.sides[side].stats.get(key);
    return v != null ? v : value(game.team(side), key);
  }

  private static float number(String value) {
    try {
      return Float.parseFloat(value.replace("%", ""));
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  private void stats() {
    panel(1, t("球队数据", "Team Stats"), game.home.abbr + "  /  " + game.away.abbr, false);
    String[] keys =
        game.nba()
            ? new String[] {
              "fieldGoalPct",
              "threePointFieldGoalPct",
              "totalRebounds",
              "assists",
              "turnovers",
              "pointsInPaint"
            }
            : new String[] {
              "possessionPct",
              "totalShots",
              "shotsOnTarget",
              "wonCorners",
              "foulsCommitted",
              "accuratePasses"
            };
    String[] labels =
        (game.nba()
                ? t(
                    "投篮命中率|三分命中率|篮板|助攻|失误|内线得分",
                    "Field goals|3-pointers|Rebounds|Assists|Turnovers|Paint points")
                : t("控球率|射门|射正|角球|犯规|成功传球", "Possession|Shots|On target|Corners|Fouls|Passes made"))
            .split("[|]");
    for (int i = 0; i < keys.length; i++) {
      float y = 571 + 63 * i;
      String a = stat(0, keys[i]), b = stat(1, keys[i]);
      float x = number(a), z = number(b);
      float total = keys[i].endsWith("Pct") ? 100 : Math.max(1, x + z);
      left(a, 1012, y, 103, 27, ink);
      right(b, 1797, y, 103, 27, ink);
      mid(labels[i], 1404, y, 178, 25, muted);
      s.box(1120, y - 4, 186, 8, 4, soft);
      s.box(1503, y - 4, 186, 8, 4, soft);
      float aw = 186 * Math.min(1, x / total), bw = 186 * Math.min(1, z / total);
      if (aw > 0) s.box(1306 - aw, y - 4, aw, 8, 4, orange);
      if (bw > 0) s.box(1503, y - 4, bw, 8, 4, blue);
    }
  }

  private void recent(int i) {
    Team team = game.team(i);
    int x = xs[i];
    List<String[]> rows = detail.sides[i].recent;
    panel(i, team.name(en), t("近五场 · 本队在前", "Last five · Team first"), true);
    if (rows.isEmpty()) {
      missing(i, t("暂无近期比赛", "No recent results"));
      return;
    }
    for (int j = 0; j < rows.size(); j++) {
      float cx = x + 115 + 156 * j;
      String[] a = rows.get(j);
      boolean win = "W".equals(a[0]), lost = "L".equals(a[0]);
      int color = win ? (dark ? 0xff7debc2 : 0xff00664c) : lost ? red : muted;
      disc(cx, 633, 33, blend(card, color, .17f));
      mid(en ? a[0] : win ? "胜" : lost ? "负" : "平", cx, 633, 57, 27, color);
      mid(a[1], cx, 715, 133, 24, muted);
      mid(a[2], cx, 769, 145, 31, ink);
    }
    left(
        game.nba() ? t("赛季胜负", "Season W / L") : t("胜 / 平 / 负", "Wins / Draws / Losses"),
        x + 39,
        893,
        525,
        25,
        muted);
    right(team.record, x + 814, 893, 247, 28, ink);
  }

  private void periods() {
    panel(1, t("分节比分", "Period Scores"), t("球队数据", "Team stats"), false);
    int count = Math.max(game.home.periods.size(), game.away.periods.size());
    if (count == 0) {
      missing(1, t("暂无分节数据", "Period scores unavailable"));
      return;
    }
    float step = 535f / (count + 1);
    for (int i = 0; i <= count; i++) {
      float cx = 1226 + i * step;
      mid(
          i == count ? t("总分", "Total") : i < 4 ? "Q" + (i + 1) : "OT" + (i - 3),
          cx,
          607,
          step - 6,
          23,
          muted);
      for (int j = 0; j < 2; j++) {
        Team team = game.team(j);
        String v =
            i == count
                ? (team.score < 0 ? "–" : String.valueOf(team.score))
                : i < team.periods.size() ? team.periods.get(i) : "–";
        mid(v, cx, 705 + 109 * j, step - 8, i == count ? 38 : 31, ink);
      }
    }
    for (int i = 0; i < 2; i++) {
      badge(game.team(i), 1038, 705 + i * 109, 53);
      left(game.team(i).abbr, 1084, 705 + i * 109, 99, 25, ink);
    }
    s.line(1013, 650, 1798, 650, 1.5f, soft);
    s.line(1013, 760, 1798, 760, 1.5f, soft);
  }

  private void lead() {
    panel(0, t("比分走势", "Lead Tracker"), t("上方为主队领先", "Home lead above zero"), false);
    if (detail.lead.isEmpty()) {
      missing(0, t("暂无逐球记录", "No play-by-play yet"));
      return;
    }
    int high = 0, low = 0;
    for (int[] p : detail.lead) {
      high = Math.max(high, p[1]);
      low = Math.min(low, p[1]);
    }
    float max = Math.max(1, Math.max(high, -low)),
        duration = GameClock.end(Math.max(4, game.period));
    s.line(131, 686, 897, 686, 2, muted);
    for (int i = 0; i <= 4; i++) {
      float x = 131 + 766f * 720000 * i / duration;
      s.line(x, 566, x, 807, 1, soft);
      mid(i == 0 ? t("开场", "Start") : "Q" + i, x + 12, 839, 76, 20, muted);
    }
    s.chart(Chart.LEAD, detail, game.period, dark, () -> drawLead(max, duration));
    left(game.home.abbr + t(" 最大领先 ", " max lead ") + high, 132, 903, 356, 24, orange);
    right(game.away.abbr + t(" 最大领先 ", " max lead ") + (-low), 897, 903, 356, 24, blue);
  }

  private void drawLead(float max, float duration) {
    float previousX = 131, previousY = 686;
    for (int[] p : detail.lead) {
      float x = 131 + 766 * Math.min(1, p[0] / duration), y = 686 - 117 * p[1] / max;
      s.line(previousX, previousY, x, previousY, 4, previousY <= 686 ? orange : blue);
      s.line(x, previousY, x, y, 4, y <= 686 ? orange : blue);
      previousX = x;
      previousY = y;
    }
  }

  private void pitch(int i, boolean roster) {
    Side a = detail.sides[i];
    int x = xs[i];
    panel(i, game.team(i).name(en), a.formation, true);
    int[][] formation = Formation.positions(a);
    if (a.starters.isEmpty()) {
      missing(i, t("暂无首发名单", "Lineup unavailable"));
      return;
    }
    // An unrecognized formation gets a roster, never guessed coordinates.
    if (roster || formation == null || a.starters.size() != 11) {
      for (int j = 0; j < Math.min(12, a.starters.size()); j++) {
        Player p = a.starters.get(j);
        float left = x + 34 + (j / 6) * 405, y = 573 + (j % 6) * 63;
        if (d.pick == j && d.playerSide == i) {
          s.box(left - 9, y - 27, 384, 54, 17, blend(card, blue, .14f));
          ring(left - 9, y - 25, 384, 50, 16);
        }
        mid(p.number, left + 19, y, 42, 23, muted);
        playerLabel(p.en, left + 53, y, 331, 26, LEFT);
      }
      return;
    }
    int green = dark ? 0xff102e2d : 0xffe1f0eb, grid = dark ? 0xff34645b : 0xff91b7aa;
    s.box(x + 25, 543, 805, 387, 18, green);
    s.border(x + 39, 556, 777, 361, 5, 2, grid);
    s.line(x + 427, 556, x + 427, 917, 2, grid);
    s.border(x + 370, 680, 114, 114, 57, 2, grid);
    s.border(x + 39, 637, 123, 200, 1, 2, grid);
    s.border(x + 693, 637, 123, 200, 1, 2, grid);
    for (int k = 0; k < formation.length; k++) {
      int[] line = formation[k];
      float cx = x + 119 + 617f * k / (formation.length - 1);
      for (int j = 0; j < line.length; j++) {
        float cy = 722 + (j - (line.length - 1) * .5f) * Math.min(108, 373f / line.length);
        Player p = a.starters.get(line[j]);
        disc(cx, cy, 21, i == 0 ? 0xffa91d39 : 0xff13598a);
        mid(p.number, cx, cy, 39, 22, WHITE);
        s.box(cx - 77, cy + 23, 154, 27, 7, green);
        mid(p.shortEn, cx, cy + 36, 151, 21, ink);
      }
    }
  }

  private void court(int i) {
    Side side = detail.sides[i];
    int made = 0;
    for (Shot a : side.shots) if (a.made) made++;
    panel(
        i,
        game.team(i).name(en),
        side.shots.isEmpty() ? "" : made + " / " + side.shots.size(),
        true);
    if (side.shots.isEmpty()) {
      missing(i, t("暂无出手坐标", "Shot locations unavailable"));
      return;
    }
    s.chart(
        i == 0 ? Chart.HOME_SHOTS : Chart.AWAY_SHOTS,
        detail,
        game.period,
        dark,
        () -> drawShots(i, side));
  }

  void prepareShots(Match m, Detail data) {
    for (int i = 0; i < 2; i++) {
      final int index = i;
      Side side = data.sides[i];
      if (!side.shots.isEmpty())
        s.prepareChart(
            i == 0 ? Chart.HOME_SHOTS : Chart.AWAY_SHOTS,
            data,
            m.period,
            dark,
            () -> drawShots(index, side));
    }
  }

  private void drawShots(int i, Side side) {
    float x = xs[i] + 213, y = 536, unit = 8.55f;
    int grid = dark ? 0xff66778b : 0xff8d9dad;
    s.border(x, y, 50 * unit, 46 * unit, 1, 2, grid);
    s.border(x + 17 * unit, y, 16 * unit, 19 * unit, 0, 2, grid);
    s.border(x + 19 * unit, y + 13 * unit, 12 * unit, 12 * unit, 6 * unit, 2, grid);
    s.line(x + 22 * unit, y + 4 * unit, x + 28 * unit, y + 4 * unit, 2, grid);
    s.border(x + 24.2f * unit, y + 4.45f * unit, 1.6f * unit, 1.6f * unit, unit, 2, grid);
    float half = 25 * unit, baseY = y + 5.25f * unit;
    double arc = Math.acos(22 / 23.75);
    float px = x + 3 * unit, py = y;
    for (int k = 0; k <= 64; k++) {
      double angle = Math.PI - arc - k * (Math.PI - 2 * arc) / 64;
      float nx = x + half + (float) Math.cos(angle) * 23.75f * unit,
          ny = baseY + (float) Math.sin(angle) * 23.75f * unit;
      s.line(px, py, nx, ny, 1.9f, grid);
      px = nx;
      py = ny;
    }
    s.line(px, py, px, y, 1.9f, grid);
    for (Shot a : side.shots) {
      float cx = x + (float) a.x * unit, cy = baseY + (float) a.y * unit;
      if (cy < y - 4 || cy > y + 46 * unit + 3) continue;
      if (a.made) disc(cx, cy, 4.7f, blue);
      else {
        s.line(cx - 3, cy - 3, cx + 3, cy + 3, 2.4f, orange);
        s.line(cx + 3, cy - 3, cx - 3, cy + 3, 2.4f, orange);
      }
    }
  }

  private void players(int index) {
    if (detail.pairs() == 0) {
      empty(
          t("球员数据暂未发布", "Player stats unavailable"),
          t("保留本场比分，待数据源更新", "Scores remain available while we wait for stats"),
          960,
          658,
          1410);
      return;
    }
    boolean pre = game.state == State.PRE;
    panelBox(88, 443, 1744, 512, 34);
    Player[] pair = new Player[2];
    for (int i = 0; i < 2; i++) {
      List<Player> players = detail.sides[i].players;
      float x = i == 0 ? 410 : 1510;
      if (players.isEmpty()) {
        mid(t("暂无数据", "Unavailable"), x, 674, 495, 32, muted);
        continue;
      }
      Player p = players.get(index % players.size());
      pair[i] = p;
      Team team = game.team(i);
      disc(x, 623, 124, blend(soft, team.color, .13f));
      if (portrait(game.league, p, x, 623, 248) != Portrait.READY)
        mid(p.number.isEmpty() ? team.abbr : p.number, x, 623, 186, 89, ink);
      badge(team, x + 94, 714, 79);
      playerLabel(p.en, x, 808, 531, 38, CENTER);
      text(
          team.name(en) + (p.number.isEmpty() ? "" : "    #" + p.number),
          x,
          890,
          557,
          26,
          false,
          CENTER,
          muted);
    }
    String[] labels =
        pre
            ? new String[] {game.nba() ? t("场均得分", "PPG") : t("联赛进球", "League goals")}
            : (game.nba()
                    ? t(
                        "得分|篮板|助攻|投篮|三分球|正负值",
                        "Points|Rebounds|Assists|Field goals|3-pointers|Plus/minus")
                    : t("进球|助攻|射门|射正|被犯规|犯规", "Goals|Assists|Shots|On target|Fouls won|Fouls"))
                .split("[|]");
    mid(
        pre
            ? t("赛季领跑者", "Season Leaders")
            : t("本场对比", "Head to Head") + "    " + (index + 1) + " / " + detail.pairs(),
        960,
        507,
        462,
        26,
        muted);
    for (int i = 0; i < labels.length; i++) {
      float y = pre ? 692 : 575 + i * 63;
      mid(labels[i], 960, y, 214, 25, muted);
      for (int j = 0; j < 2; j++) {
        String value = pair[j] == null || i >= pair[j].stats.length ? "–" : pair[j].stats[i];
        mid(value, 762 + 396 * j, y, 153, pre ? 48 : 30, ink);
      }
      if (i + 1 < labels.length) s.line(713, y + 31, 1207, y + 31, 1, soft);
    }
  }
}
