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
                    "三分命中加权|计入罚球出手|占可争抢前场篮板|罚球出手 / 投篮出手|投篮 + 0.44 × 罚球 − 前场篮板 + 失误|本场得分 / 估算回合 ×"
                        + " 100",
                    "3-pointers weighted at 1.5|Includes free throw attempts|Share of available"
                        + " offensive rebounds|FTA / FGA|FGA + 0.44 × FTA − OREB + TO|Points /"
                        + " estimated possessions × 100")
                : t(
                    "射正 / 射门|进球 / 射门|成功传球 / 尝试|成功长传 / 尝试|成功传中 / 尝试|成功抢断 / 尝试",
                    "On target / shots|Goals / shots|Completed / attempted|Accurate /"
                        + " attempted|Accurate / attempted|Successful / attempted"))
            .split("[|]");
    int home = dark ? 0xff73c6ff : 0xff1262ac, away = dark ? 0xffffb16a : 0xffa23e0a;
    for (int i = 0; i < 6; i++) {
      float x = 88 + i % 3 * 587, y = 444 + i / 3 * 258f;
      panelBox(x, y, 569, 242, 28);
      centered((m.nba() ? BASKET : FOOTBALL)[i], names[i], x + 284, y + 42, 514, 28, ink);
      left(a.display(0, i), x + 31, y + 108, 245, 45, home);
      right(a.display(1, i), x + 538, y + 108, 245, 45, away);
      double v = a.values[0][i], w = a.values[1][i];
      s.box(x + 31, y + 153, 507, 10, 5, soft);
      if (v >= 0 && w >= 0 && v + w > 0) {
        float middle = (float) (501 * v / (v + w));
        s.box(x + 31, y + 153, middle, 10, 5, home);
        s.box(x + 37 + middle, y + 153, 501 - middle, 10, 5, away);
      }
      text(note[i], x + 284, y + 202, 532, 22, false, CENTER, muted);
    }
  }

  void honors() {
    for (int i = 0; i < 2; i++) {
      float x = 88 + 889 * i;
      Team team = m.team(i);
      panelBox(x, 443, 855, 512, 30);
      badge(team, x + 69, 518, 84);
      teamLabel(team.name(en), x + 132, 508, 681, 35, ink);
      left(t("冠军记录", "Championships") + "    2017 – 2026", x + 132, 553, 680, 23, muted);
      String data = detail.sides[i].honors;
      if (data.isEmpty()) {
        mid(t("收录范围内暂无冠军", "No titles in this selection"), x + 427, 726, 750, 30, muted);
        continue;
      }
      String[] items = data.split("[|]");
      float step = 349f / items.length;
      for (int j = 0; j < items.length; j++) {
        String[] fields = items[j].split("=");
        String[] years = fields[1].split(",");
        Trophy trophy = Trophy.find(fields[0]);
        String title = trophy == null ? fields[0] : trophy.title(en);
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
        left(title, start, cy - offset, single ? 389 : 496, single ? 34 : step < 80 ? 25 : 29, ink);
        right("×" + years.length, x + 810, cy - offset, 92, single ? 40 : 29, countColor);
        text(
            fields[1].replace(",", "   "),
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
      Player athlete = detail.player(i, index);
      if (athlete == null) {
        mid(t("暂无球员", "No player"), x + 428, 685, 670, 32, muted);
        continue;
      }
      Team team = m.team(i);
      String key = m.league.sport() + "." + athlete.id;
      Profile p = d.profileCache.get(key);
      disc(x + 114, 561, 81, blend(soft, team.color, .15f));
      if (!d.tools && d.playerSide == i) ring(x, 443, 855, 512, 30);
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
                : t("暂无更多资料", "Profile unavailable"),
            x + 427,
            774,
            754,
            28,
            muted);
        continue;
      }
      String role = p.position.isEmpty() ? athlete.position : p.position;
      String[] facts = {role, p.birth, p.height, p.weight};
      String[] fields = t("位置|出生年份|身高|体重", "Position|Born|Height|Weight").split("[|]");
      for (int j = 0; j < 4; j++) {
        float cx = x + 125 + j * 201;
        centered(PROFILE[j], fields[j], cx, 672, 185, 22, muted);
        mid(facts[j].isEmpty() ? "–" : facts[j], cx, 714, 185, 29, ink);
      }
      String origin = en ? p.origin : p.originZh;
      String info =
          origin.isEmpty()
              ? ""
              : (m.nba() ? t("出生地  ", "Born in  ") : t("国籍  ", "Nationality  ")) + origin;
      String draft = p.draft.isEmpty() ? p.college : t("选秀  ", "Draft  ") + p.draft;
      heading(
          m.nba() ? Icon.LOCATION : Icon.LANGUAGE,
          info,
          x + 36,
          771,
          draft.isEmpty() ? 778 : 367,
          23,
          muted);
      caption(Icon.JERSEY, draft, x + 815, 771, 405, 23, muted, RIGHT, true, false);
      s.line(x + 35, 804, x + 820, 804, 1.5f, soft);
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
        heading(Icon.INSIGHTS, scope, x + 36, 836, 783, 22, muted);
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
