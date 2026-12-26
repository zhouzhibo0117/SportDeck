package tv.sportdeck;

import java.util.Locale;

/** Archives have their own scope, independent of current scores and season-to-date stats. */
final class RecordPainter extends Painter {
  final Directory.Entry e;

  RecordPainter(Surface s, Deck d, long now, Directory.Entry entry) {
    super(s, d, now);
    e = entry;
  }

  private String scope(Archive.Season row) {
    for (League l : League.ALL) if (row.competition.equals(l.key)) return l.compact(en);
    return row.competition;
  }

  void seasons() {
    boolean nba = e.league.basketball();
    boolean player = e.person();
    java.util.List<Archive.Season> rows = e.records();
    String[] labels = labels(d, e);
    float start = player ? 841 : 647, step = (1796 - start) / labels.length;
    heading(Icon.CALENDAR, t("赛季", "Season"), 128, 451, 186, 26, muted);
    heading(
        player ? Icon.JERSEY : Icon.ARENA,
        e.splitCareer()
            ? e.selectedSide().label(d)
            : player ? t("球队", "Team") : t("赛事", "Competition"),
        329,
        451,
        294,
        26,
        muted);
    if (player) left(t("赛事", "League"), 636, 451, 190, 24, muted);
    for (int i = 0; i < labels.length; i++)
      mid(labels[i], start + (i + .5f) * step, 451, step - 7, 24, muted);
    for (int i = e.offset(); i < Math.min(rows.size(), e.offset() + e.size()); i++) {
      Archive.Season row = rows.get(i);
      float y = 523 + 66 * (i - e.offset());
      s.line(125, y - 33, 1795, y - 33, 1.4f, soft);
      boolean selectedSeason = e.highlighted(row);
      if (selectedSeason) s.box(115, y - 31, 1687, 62, 14, alpha(blue, dark ? 50 : 26));
      left(row.label.split(" ", 2)[0], 128, y, 192, 27, selectedSeason ? blue : ink);
      if (player) {
        teamLabel(en ? row.team : row.zh, 329, y, 288, 26, ink);
        left(scope(row), 636, y, 196, 24, muted);
      } else left(scope(row), 329, y, 302, 27, ink);
      for (int j = 0; j < row.values.length; j++)
        mid(
            row.values[j],
            start + (j + .5f) * step,
            y,
            step - 9,
            27,
            j == (player && nba ? 2 : 1) ? blue : ink);
    }
    if (!player && rows.size() <= 2) compare(start, step, nba, rows);
    String[] career = e.careerStats();
    if (career != null) {
      s.box(115, 870, 1687, 68, 16, blend(card, blue, .10f));
      heading(
          Icon.INSIGHTS,
          e.totals && e.hasTotals() ? t("生涯累计", "Career totals") : t("生涯场均", "Career averages"),
          129,
          904,
          456,
          27,
          blue);
      left(t("常规赛", "Regular season"), 581, 904, 244, 24, muted);
      for (int j = 0; j < career.length; j++)
        mid(career[j], start + (j + .5f) * step, 904, step - 9, 27, j == 2 ? blue : ink);
      return;
    }
    String hint =
        player
            ? nba
                ? e.totals && e.hasTotals()
                    ? t("常规赛 · 累计与投篮命中率", "Regular season · Totals and FG%")
                    : t("常规赛 · 场均数据与投篮命中率", "Regular season · Per game and FG%")
                : t("确定 · 效力经历与走势", "OK · Teams and trends")
            : e.league.groups()
                    || e.league.knockoutOnly()
                    || e.league == League.CHAMPIONS
                    || e.league == League.EUROPA
                    || e.league == League.CONFERENCE
                ? t("积分阶段战绩", "Group and league phase")
                : t("确定 · 选择年份", "OK · Select years");
    heading(Icon.INFO, hint, 128, 905, 1624, 24, muted);
  }

  static String delta(Archive.Season newer, Archive.Season older, int j) {
    if (newer.competition.isEmpty()
        || newer.year != older.year + 1
        || !newer.competition.equals(older.competition)
        || j <= 0
        || j >= newer.values.length
        || j >= older.values.length
        || !newer.values[0].equals(older.values[0])) return "–";
    try {
      if (Integer.parseInt(newer.values[0]) < 1) return "–";
      double diff = Double.parseDouble(newer.values[j]) - Double.parseDouble(older.values[j]);
      if (Double.isNaN(diff) || Double.isInfinite(diff)) return "–";
      return String.format(Locale.US, diff == Math.rint(diff) ? "%+.0f" : "%+.1f", diff);
    } catch (NumberFormatException missing) {
      return "–";
    }
  }

  private void compare(float x, float step, boolean nba, java.util.List<Archive.Season> rows) {
    if (rows.isEmpty()) return;
    Archive.Season first = rows.get(0);
    String status =
        first.complete
            ? t("已完赛", "Complete")
            : first.active ? t("进行中", "In progress") : t("已公布场次", "Reported games");
    heading(Icon.CALENDAR, first.label + "   ·   " + status, 132, 684, 787, 26, muted);
    CareerPlot bars = new CareerPlot(s, d, now);
    bars.composition(first, nba, 140, 720);
    if (rows.size() != 2) return;
    Archive.Season second = rows.get(1);
    bars.composition(second, nba, 972, 720);
    String prior =
        second.complete
            ? t("已完赛", "Complete")
            : second.active ? t("进行中", "In progress") : t("已公布场次", "Reported games");
    heading(Icon.CALENDAR, second.label + "   ·   " + prior, 964, 684, 792, 26, muted);
    boolean same =
        !first.competition.isEmpty()
            && first.competition.equals(second.competition)
            && first.year == second.year + 1
            && first.values[0].equals(second.values[0]);
    if (!same) {
      heading(Icon.INFO, t("赛季或场次不可比", "Seasons or game totals differ"), 132, 770, 1540, 25, muted);
      return;
    }
    s.box(118, 738, 1679, 80, 19, soft);
    heading(Icon.INSIGHTS, t("同期差值", "Change vs previous season"), 146, 778, 477, 26, ink);
    for (int j = 1; j < first.values.length; j++)
      if (!nba || j != 5)
        mid(delta(first, second, j), x + (j + .5f) * step, 778, step - 9, 28, blue);
  }

  void honours() {
    heading(
        Icon.CUP,
        e.person() ? t("球员荣誉", "Player honours") : t("夺冠记录", "Championships"),
        128,
        451,
        802,
        30,
        ink);
    right(
        e.person()
            ? t("个人奖项与团队冠军", "Individual awards and team titles")
            : t("赛季结束年或届次", "Season end or edition"),
        1786,
        451,
        757,
        24,
        muted);
    for (int i = e.offset(); i < Math.min(e.count(), e.offset() + e.size()); i++) {
      Archive.Award item = e.awards.get(i);
      float y = 526 + (i - e.offset()) * 75;
      s.line(125, y - 37, 1792, y - 37, 1.4f, soft);
      Trophy trophy = Trophy.find(item.competition);
      HonourArt.draw(s, item, 161, y, 62, dark);
      String name = awardName(item, trophy);
      float width = Math.min(713, s.measure(name, 29, true) + 4);
      left(name, 221, y, width, 29, ink);
      float start = 221 + width + 48;
      left(
          item.years,
          start,
          y,
          (!e.person() && item.team.isEmpty() ? 1786 : 1370) - start,
          27,
          blue);
      right(
          e.person() && item.team.isEmpty() ? t("个人奖项", "Individual") : item.side(en),
          1786,
          y,
          378,
          25,
          muted);
    }
  }

  private String awardName(Archive.Award award, Trophy trophy) {
    if (!e.person() && trophy != null) return trophy.title(en, award.years);
    if (en || !award.titleZh.isEmpty()) return award.name(en);
    switch (award.title) {
      case "FIFA World Cup":
        return "世界杯";
      case "UEFA European Championship":
        return "欧洲杯";
      case "UEFA Champions League":
        return "欧冠";
      case "UEFA Europa League":
        return "欧联杯";
      case "Spanish Copa del Rey":
        return "西班牙国王杯";
      case "English Premier League":
        return "英超";
      case "German Bundesliga":
        return "德甲";
      case "All-NBA 1st Team":
        return "NBA 最佳阵容一阵";
      case "All-NBA 2nd Team":
        return "NBA 最佳阵容二阵";
      case "All-NBA 3rd Team":
        return "NBA 最佳阵容三阵";
      case "All-Rookie 1st Team":
        return "NBA 最佳新秀阵容一阵";
      case "All-Rookie 2nd Team":
        return "NBA 最佳新秀阵容二阵";
      case "Most Valuable Player":
        return "最有价值球员";
      case "NBA Champion":
        return "NBA 总冠军";
      default:
        return award.title;
    }
  }

  static String[] labels(Deck d, Directory.Entry e) {
    boolean nba = e.league.basketball(), player = e.person();
    return (player
            ? nba
                ? e.totals && e.hasTotals()
                    ? d.tr("出场|首发|得分|篮板|助攻|抢断|盖帽|命中率 %", "GP|GS|PTS|REB|AST|STL|BLK|FG %")
                    : d.tr("出场|分钟|得分|篮板|助攻|抢断|盖帽|命中率 %", "GP|MPG|PPG|RPG|APG|SPG|BPG|FG %")
                : d.tr(
                    "首发|进球|助攻|射门|射正|犯规|黄牌|红牌", "Starts|Goals|Assists|Shots|On target|Fouls|YC|RC")
            : nba
                ? e.totals && e.hasTotals()
                    ? d.tr("场次|胜|负|总得分|总失分|分区种子", "GP|W|L|PF|PA|Seed")
                    : d.tr("场次|胜|负|场均得分|场均失分|分区种子", "GP|W|L|PPG|Opp. PPG|Seed")
                : d.tr("场次|胜|平|负|进球|失球|积分", "GP|W|D|L|GF|GA|Pts"))
        .split("[|]");
  }
}
