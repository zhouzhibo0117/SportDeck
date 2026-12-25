package tv.sportdeck;

import static tv.sportdeck.Match.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

/** Deeper context is one step away, leaving the primary scoreboard unchanged. */
final class InsightsPainter extends Painter {
  private final Match m;
  private final Detail detail;

  InsightsPainter(Surface s, Deck d, long now, Match m, Detail detail) {
    super(s, d, now);
    this.m = m;
    this.detail = detail;
  }

  private static final Icon[] BASKET = {
    Icon.RIM, Icon.TARGET, Icon.REBOUND, Icon.PERCENT, Icon.SWAP, Icon.INSIGHTS
  };
  private static final Icon[] FOOTBALL = {
    Icon.TARGET, Icon.BALL, Icon.PASS, Icon.INSIGHTS, Icon.SWAP, Icon.SHIELD
  };
  private static final Icon[] PROFILE = {Icon.JERSEY, Icon.CALENDAR, Icon.HEIGHT, Icon.WEIGHT};

  void rates() {
    Advanced a = new Advanced(m, detail);
    String[] names =
        (m.nba()
                ? t(
                    "有效命中率|真实命中率|进攻篮板率|罚球出手率|估算回合|百回合得分 · 估算",
                    "Effective FG %|True shooting %|Off. rebound %|Free throw rate|Est."
                        + " possessions|Est. points / 100")
                : t(
                    "射正率|进球转化率|传球成功率|长传成功率|传中成功率|抢断成功率",
                    "Shot accuracy|Goal conversion|Pass completion|Long ball accuracy|Cross"
                        + " accuracy|Tackle success"))
            .split("[|]");
    String[] note =
        (m.nba()
                ? t(
                    "(命中 + 0.5 × 三分命中) / 出手|得分 / [2 × (出手 + 0.44 × 罚球出手)]|占可争抢前场篮板|罚球出手 / 投篮出手|投篮 +"
                        + " 0.44 × 罚球 − 前场篮板 + 失误|本场得分 / 估算回合 × 100",
                    "(FGM + 0.5 × 3PM) / FGA|PTS / [2 × (FGA + 0.44 × FTA)]|OREB / (OREB"
                        + " + opp. DREB)|FTA / FGA|FGA + 0.44 × FTA − OREB + TO|Points /"
                        + " estimated possessions × 100")
                : t(
                    "射正 / 射门|进球 / 射门|成功传球 / 尝试|成功长传 / 尝试|成功传中 / 尝试|成功抢断 / 尝试",
                    "On target / shots|Goals / shots|Completed / attempted|Accurate /"
                        + " attempted|Accurate / attempted|Successful / attempted"))
            .split("[|]");
    int firstColor = orange, secondColor = blue;
    for (int i = 0; i < 6; i++) {
      float x = 88 + i % 3 * 587, y = 444 + i / 3 * 258f;
      panelBox(x, y, 569, 242, 28);
      centered((m.nba() ? BASKET : FOOTBALL)[i], names[i], x + 284, y + 42, 378, 28, ink);
      left(m.teamAt(0).abbr, x + 31, y + 42, 65, 21, firstColor);
      right(m.teamAt(1).abbr, x + 538, y + 42, 65, 21, secondColor);
      left(a.display(m.sideAt(0), i), x + 31, y + 108, 245, 45, firstColor);
      right(a.display(m.sideAt(1), i), x + 538, y + 108, 245, 45, secondColor);
      double v = a.values[m.sideAt(0)][i], w = a.values[m.sideAt(1)][i];
      double scale = m.nba() && i >= 4 ? 150 : 100;
      if (v > scale) scale = v;
      if (w > scale) scale = w;
      for (int side = 0; side < 2; side++) {
        float yBar = y + 146 + side * 18;
        double amount = side == 0 ? v : w;
        s.box(x + 31, yBar, 507, 9, 4, soft);
        if (amount > 0)
          s.box(
              x + 31,
              yBar,
              (float) (507 * amount / scale),
              9,
              4,
              side == 0 ? firstColor : secondColor);
      }
      String first = a.samples[m.sideAt(0)][i], second = a.samples[m.sideAt(1)][i];
      float room = 532;
      if (first != null) {
        float edge =
            Math.min(125, Math.max(s.measure(first, 23, true), s.measure(second, 23, true)));
        left(first, x + 31, y + 202, edge, 23, firstColor);
        right(second, x + 538, y + 202, edge, 23, secondColor);
        room = 506 - 2 * (edge + 12);
      }
      text(note[i], x + 284, y + 202, room, 22, false, CENTER, muted);
    }
  }

  void difference() {
    int[][] scores = Advanced.breakdown(m, detail);
    if (scores == null) return;
    int side = d.detailControls.homePerspective(m) ? 1 : 0;
    MotionTimeline.Step change =
        d.motion.reveal("breakdown/" + m.key + "/" + m.displayScore(), side, 360);
    float p = change.ease();
    if (change.prior != null)
      p = change.part < .35f ? -(1 - change.portion(0, .35f)) : change.portion(.35f, 1);
    if (side == 1) {
      int[] first = scores[0];
      scores[0] = scores[1];
      scores[1] = first;
    }
    panelBox(88, 443, 1744, 512, 30);
    heading(Icon.INSIGHTS, t("分差拆解", "Scoring breakdown"), 139, 502, 515, 31, ink);
    mid(
        m.teamAt(0).abbr + "    " + m.displayScore() + "    " + m.teamAt(1).abbr,
        1034,
        503,
        589,
        37,
        ink);
    int total = m.teamAt(side).score - m.teamAt(1 - side).score, max = 1;
    for (int i = 0; i < 3; i++) max = Math.max(max, Math.abs(scores[0][i] - scores[1][i]));
    right(m.teamAt(side).abbr + "    " + (total > 0 ? "+" : "") + total, 1766, 504, 326, 36, blue);
    s.line(1060, 562, 1060, 884, 2, muted);
    for (int i = 0; i < 3; i++) {
      int diff = scores[0][i] - scores[1][i];
      int tint = diff < 0 ? orange : blue;
      float y = 612 + i * 112, w = 485f * Math.abs(diff * p) / max;
      left(
          i == 0 ? t("两分球", "2PT") : i == 1 ? t("三分球", "3PT") : t("罚球", "FT"),
          146,
          y,
          179,
          29,
          ink);
      mid(scores[0][i] + "   /   " + scores[1][i], 410, y, 216, 31, muted);
      s.box(diff * p < 0 ? 1060 - w : 1060, y - 15, w, 30, 8, diff * p < 0 ? orange : blue);
      right((diff > 0 ? "+" : "") + diff, 1766, y, 170, 37, tint);
    }
    mid(
        m.teamAt(side).abbr
            + "  −  "
            + m.teamAt(1 - side).abbr
            + t("    ·    确认切换视角", "    ·    OK to switch sides"),
        960,
        913,
        1510,
        24,
        muted);
  }

  void honors() {
    for (int i = 0; i < 2; i++) {
      float x = 88 + 889 * i;
      Team team = m.teamAt(i);
      panelBox(x, 443, 855, 512, 30);
      badge(team, x + 69, 518, 84);
      teamLabel(team.name(en), x + 132, 508, 681, 35, ink);
      left(t("历届冠军", "Titles"), x + 132, 553, 680, 23, muted);
      String data = detail.sides[m.sideAt(i)].honors;
      if (data.isEmpty()) {
        mid(t("暂无夺冠记录", "No titles recorded"), x + 427, 726, 750, 30, muted);
        continue;
      }
      String[] items = data.split("[|]");
      float step = 349f / items.length;
      for (int j = 0; j < items.length; j++) {
        String[] fields = items[j].split("=");
        String[] years = fields[1].split(",");
        Trophy trophy = Trophy.find(fields[0]);
        String title = trophy == null ? fields[0] : trophy.historyTitle(en);
        boolean modern = Trophy.modernFrench(fields[0], years[0]);
        boolean earlier = modern && !Trophy.modernFrench(fields[0], years[years.length - 1]);
        float y = 587 + step * j;
        s.line(x + 35, y, x + 820, y, 1.45f, soft);
        boolean single = items.length == 1;
        float cy = y + step / 2;
        float side = single ? 200 : Math.min(121, step - 14);
        float cx = x + (single ? 165 : 99);
        if (modern) {
          if (earlier && trophy != null) trophy.draw(s, cx - side * .23f, cy, side * .74f, dark);
          Trophy.modernCup(
              s, cx + (earlier ? side * .21f : 0), cy, side * (earlier ? .83f : 1f), dark);
        } else if (trophy != null) trophy.drawForYear(s, cx, cy, side, dark, years[0]);
        else Icon.CUP.draw(s, cx, cy, side * .68f, muted);
        float start = x + (single ? 312 : 181), offset = single ? 38 : Math.min(22, step * .215f);
        int countColor = dark ? 0xffffce77 : 0xff935309;
        if (items.length >= 6) {
          left(title, x + 151, cy, 387, 25, ink);
          String range = years.length == 1 ? years[0] : years[0] + " … " + years[years.length - 1];
          right(range, x + 710, cy, 163, 22, muted);
          right("×" + years.length, x + 810, cy, 86, 27, countColor);
          continue;
        }
        left(title, start, cy - offset, single ? 389 : 496, single ? 34 : step < 80 ? 25 : 29, ink);
        right("×" + years.length, x + 810, cy - offset, 92, single ? 40 : 29, countColor);
        text(
            years.length > 5
                ? years[0]
                    + "   "
                    + years[1]
                    + "   "
                    + years[2]
                    + "    …    "
                    + years[years.length - 1]
                : fields[1].replace(",", "   "),
            start,
            cy + offset,
            x + 811 - start,
            single ? 27 : step < 80 ? 21 : 23,
            false,
            LEFT,
            muted);
      }
    }
  }

  private String metric(String[] stat) {
    return metric(stat, en);
  }

  static String metric(String[] stat, boolean en) {
    if (en) return stat[1];
    switch (stat[0]) {
      case "avgPoints":
        return "场均得分";
      case "avgRebounds":
        return "场均篮板";
      case "avgAssists":
        return "场均助攻";
      case "fieldGoalPct":
        return "命中率 %";
      case "starts-subIns":
        return "首发 (替补)";
      case "goals":
      case "totalGoals":
        return "进球";
      case "goalAssists":
      case "assists":
        return "助攻";
      case "shots":
      case "totalShots":
        return "射门";
      case "saves":
        return "扑救";
      case "cleanSheet":
        return "零封";
      case "goalsConceded":
        return "失球";
      case "foulsCommitted":
        return "犯规";
      case "yellowCards":
        return "黄牌";
      default:
        return stat[1];
    }
  }

  void profiles(int index) {
    for (int i = 0; i < 2; i++) {
      float x = 88 + i * 889;
      panelBox(x, 443, 855, 512, 30);
      Player athlete = d.choices.player(detail, m.sideAt(i), index);
      if (athlete == null) {
        mid(t("暂无球员", "No player"), x + 428, 685, 670, 32, muted);
        continue;
      }
      Team team = m.teamAt(i);
      String key = m.league.sport() + "." + athlete.id;
      Profile p = d.profileCache.get(key);
      disc(x + 114, 561, 81, blend(soft, team.color, .15f));
      if (!d.tools && d.playerSide == m.sideAt(i)) ring(x, 443, 855, 512, 30);
      if (portrait(m.league, athlete, x + 114, 561, 162) != Portrait.READY)
        mid(athlete.number, x + 114, 561, 130, 54, ink);
      badge(team, x + 171, 613, 57);
      playerLabel(athlete.en, x + 224, 530, 589, 36, LEFT);
      left(
          team.name(en) + (athlete.number.isEmpty() ? "" : "    #" + athlete.number),
          x + 224,
          600,
          591,
          25,
          muted);
      if (p == null) {
        mid(
            d.profilePending.contains(key)
                ? t("正在读取球员资料", "Loading profile")
                : t("暂无资料", "No profile"),
            x + 427,
            774,
            754,
            28,
            muted);
        continue;
      }
      String role = p.position.isEmpty() ? athlete.position : p.position;
      String[] facts = {role, p.born(en), p.height, p.weight};
      String[] fields = t("位置|出生日期|身高|体重", "Position|Born|Height|Weight").split("[|]");
      for (int j = 0; j < 4; j++) {
        float cx = x + (j == 0 ? 108 : j == 1 ? 332 : j == 2 ? 556 : 741);
        float width = j == 1 ? 252 : 168;
        centered(PROFILE[j], fields[j], cx, 657, width, 22, muted);
        mid(facts[j].isEmpty() ? "–" : facts[j], cx, 698, width, 29, ink);
      }
      String origin = en ? p.origin : p.originZh;
      String info =
          origin.isEmpty()
              ? ""
              : (m.nba() ? t("出生地  ", "Born in  ") : t("国籍  ", "Nationality  ")) + origin;
      String draft = p.draft.isEmpty() ? p.college : t("选秀  ", "Draft  ") + p.draft;
      if (!info.isEmpty()) {
        (m.nba() ? Icon.LOCATION : Icon.LANGUAGE).draw(s, x + 48, 756, 24, muted);
        teamLabel(info, x + 73, 756, 741, 23, muted);
      }
      heading(Icon.JERSEY, draft, x + 36, 799, 778, 23, muted);
      s.line(x + 35, 821, x + 820, 821, 1.5f, soft);
      if (!p.metrics.isEmpty()) {
        String scope = p.season;
        if (!en)
          scope =
              scope
                  .replace("regular season stats", "常规赛")
                  .replace("LALIGA Stats", "西甲")
                  .replace("Serie A Stats", "意甲")
                  .replace("Ligue 1 Stats", "法甲")
                  .replace("Bundesliga Stats", "德甲")
                  .replace("Premier League Stats", "英超")
                  .replace(" Stats", " 数据");
        if (m.nba()) scope += t(" · 场均", " · Per game");
        if (!p.games.isEmpty()) scope += "   " + p.games + t(" 场", " GP");
        heading(Icon.INSIGHTS, scope, x + 36, 844, 783, 22, muted);
        float cell = 788f / p.metrics.size();
        for (int j = 0; j < p.metrics.size(); j++) {
          String[] stat = p.metrics.get(j);
          float cx = x + 34 + (j + .5f) * cell;
          mid(stat[2], cx, 882, cell - 9, 32, blue);
          mid(metric(stat), cx, 922, cell - 8, 21, muted);
        }
      } else mid(t("暂无赛季数据", "Season statistics unavailable"), x + 427, 873, 742, 24, muted);
    }
  }
}
