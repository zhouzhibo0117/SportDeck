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
    return CareerVisuals.competition(row.competition, en);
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
    if (player) left(t("赛事", "Competition"), 636, 451, 190, 24, muted);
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
        boolean changed = i == e.offset() || CareerVisuals.change(rows.get(i - 1), row);
        if (changed && i != e.offset()) s.line(126, y - 33, 818, y - 33, 2, blue);
        Match.Team team = changed ? CareerVisuals.club(d.catalog, e, row) : null;
        if (team != null) badge(team, 347, y, 43);
        left(en ? row.team : row.zh, 381, y, 242, 26, ink);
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
    if (player && e.careerYear > 0) {
      boolean seen = false;
      for (Archive.Season row : rows) if (e.highlighted(row)) seen = true;
      if (!seen)
        right(
            t("该季暂无记录，以下为其他赛季", "No record this season · other years below"),
            e.pages() > 1 ? 1657 : 1828,
            327,
            e.pages() > 1 ? 304 : 451,
            21,
            muted);
    }
    if (!player && rows.size() <= 2) compare(start, step, nba, rows);
    String[] career = e.careerStats();
    if (career != null) {
      s.box(115, 870, 1687, 68, 16, blend(card, blue, .10f));
      heading(
          Icon.INSIGHTS,
          e.through
              ? t("累计至 ", "Totals through ") + e.careerYear
              : e.totals && e.hasTotals()
                  ? t("生涯累计", "Career totals")
                  : t("生涯场均", "Career averages"),
          129,
          904,
          456,
          27,
          ink);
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
    HonourList list = e.honours;
    boolean grouped = list.grouped;
    heading(
        Icon.CUP,
        e.person() ? t("球员荣誉", "Player honours") : t("球队荣誉", "Team honours"),
        128,
        451,
        430,
        30,
        ink);
    int entries = list.total();
    String count = t("共 " + entries + " 项", entries + (entries == 1 ? " record" : " records"));
    if (e.busy()) count += t("   ·   正在补充", "   ·   Loading more");
    else if (e.failed()) count += t("   ·   部分资料暂不可用", "   ·   Some records unavailable");
    if (e.busy()) heading(Icon.LOADING, count, 562, 451, 680, 25, muted);
    else left(count, 562, 451, 680, 25, muted);
    s.box(1298, 421, 494, 59, 30, soft);
    for (int k = 0; k < 2; k++) {
      float x = 1423 + k * 244;
      boolean on = grouped == (k == 1);
      if (on) selected(x - 119, 425, 238, 51);
      mid(k == 0 ? t("按时间", "Timeline") : t("按荣誉", "By honour"), x, 451, 222, 25, on ? ink : muted);
    }
    HonourCues motion = e.person() ? null : new HonourCues(this, e);
    for (int i = e.offset(); i < Math.min(e.count(), e.offset() + e.size()); i++) {
      java.util.List<Archive.Award> row = list.rows().get(i);
      Archive.Award item = row.get(0);
      float y = 526 + (i - e.offset()) * 75;
      boolean focus = list.active && i == e.cursor[2];
      if (focus) {
        s.box(109, y - 34, 1694, 68, 16, blend(card, blue, .14f));
        ring(109, y - 34, 1694, 68, 16);
      } else s.line(125, y - 37, 1792, y - 37, 1.4f, soft);
      HonourArt.draw(s, item, 161, y, 59, dark);
      if (grouped) {
        left(awardName(item, en, true), 216, y, 692, 28, ink);
        mid("× " + HonourList.count(row), 989, y, 126, 29, blue);
        String editions = editionList(row, 665);
        if (motion == null || i != e.cursor[2] || !motion.editions(editions,y))
          left(editions, 1082, y, 665, 25, muted);
      } else {
        left(edition(item), 216, y, 233, 27, blue);
        left(awardName(item, en, false), 465, y, e.person() ? 749 : 1244, 28, ink);
        if (e.person())
          right(
              item.team.isEmpty()
                  ? (item.competition.isEmpty() ? t("个人奖项", "Individual") : t("球队冠军", "Team title"))
                  : CareerVisuals.side(d, e, item),
              1745,
              y,
              497,
              25,
              muted);
      }
      Icon.RIGHT.draw(s, 1774, y, 25, focus ? blue : muted);
    }
    if (e.count() <= 3) timeline(list.rows().get(e.cursor[2]), motion);
    if (motion != null) motion.finish();
  }

  private void timeline(java.util.List<Archive.Award> group, HonourCues motion) {
    java.util.SortedSet<Integer> years = new java.util.TreeSet<>();
    String key = HonourList.key(group.get(0));
    for (java.util.List<Archive.Award> batch : e.honours.rows())
      for (Archive.Award award : batch) {
        String stamp = HonourList.year(award.years);
        if (!stamp.isEmpty() && HonourList.key(award).equals(key))
          years.add(Integer.parseInt(stamp));
      }
    if (years.isEmpty()) return;
    int start = years.first(), end = years.last();
    int span = Math.max(4, end - start);
    int first = start - (span - (end - start)) / 2;
    float step = 1450f / span;
    float y = 832;
    heading(Icon.HISTORY, awardName(group.get(0), en, true), 130, y - 86, 780, 27, ink);
    right(t("年份按实际间隔排列", "Years shown to scale"), 1785, y - 86, 660, 24, muted);
    s.line(226, y, 1676, y, 3, soft);
    int stride = Math.max(1, (int) Math.ceil(90 / step));
    for (int i = 0; i <= span; i++) {
      float x = 226 + i * step;
      int year = first + i;
      boolean win = years.contains(year);
      if (win && years.contains(year - 1)) s.line(x - step, y, x, y, 9, orange);
      s.line(x, y - 9, x, y + 9, 2, muted);
      if (win) disc(x, y, Math.min(14, Math.max(5, step / 3)), orange);
      if (i % stride == 0 && (span - i >= stride || i == span) || i == span)
        mid(String.valueOf(year), x, y + 50, 97, 25, win ? ink : muted);
    }
    if (motion != null) motion.axis(years, first, step, y);
  }

  private String edition(Archive.Award a) {
    return HonourList.date(a, en);
  }

  private String editionList(java.util.List<Archive.Award> rows, float width) {
    String result = "";
    for (int i = 0; i < rows.size(); i++) {
      String next = result + (i == 0 ? "" : "   ·   ") + edition(rows.get(i));
      int left = rows.size() - i - 1;
      if (s.measure(next + (left == 0 ? "" : "   +" + left), 25, true) > width)
        return i == 0 ? edition(rows.get(0)) : result + "   +" + (left + 1);
      result = next;
    }
    return result;
  }

  static String awardName(Archive.Award award, boolean en, boolean grouped) {
    Trophy trophy = Trophy.find(award.competition);
    if (trophy != null && (award.title.isEmpty() || grouped))
      return grouped ? trophy.historyTitle(en) : trophy.title(en, award.years);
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
      case "AP Player of the Year":
        return "美联社年度最佳球员";
      case "NABC Player of the Year":
        return "全美篮球教练协会年度最佳球员";
      case "Wooden Award":
        return "伍登奖";
      case "Naismith Award":
        return "奈史密斯奖";
      case "1st Team AP All-American":
        return "美联社全美最佳阵容一阵";
      case "2nd Team AP All-American":
        return "美联社全美最佳阵容二阵";
      case "3rd Team AP All-American":
        return "美联社全美最佳阵容三阵";
      case "Final Four Most Outstanding Player":
        return "四强赛最杰出球员";
      case "NBA Champion":
        return "NBA 总冠军";
      default:
        AwardType type = PlayerHonours.nbaType(award.title);
        return type == null ? award.title : type.text(false);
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
