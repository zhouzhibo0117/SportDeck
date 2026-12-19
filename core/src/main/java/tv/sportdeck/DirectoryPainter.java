package tv.sportdeck;

import static tv.sportdeck.Surface.*;

import java.util.*;

/** One consistent header and navigation model for team and individual dossiers. */
final class DirectoryPainter extends Painter {
  private static final Icon[] TABS = {Icon.INFO, Icon.TABLE, Icon.CUP, Icon.PEOPLE};
  private final Directory.Entry e;
  private final Profile p;

  DirectoryPainter(Surface s, Deck d, long now) {
    super(s, d, now);
    e = d.directory.current;
    p = e.person() ? d.profileCache.get(e.key) : null;
  }

  void draw() {
    header();
    int n = e.person() ? 3 : 4;
    control(960 - 129 * n, 287, 258 * n, 80, 40, false);
    boolean squad = e.tab == 3 && e.count() > 0;
    for (int i = 0; i < n; i++)
      pill(
          960 + (i - (n - 1) / 2f) * 258,
          327,
          239,
          62,
          TABS[i],
          e.title(d, i),
          i == e.tab,
          i == e.tab && !squad);
    if (e.pages() > 1)
      right((e.offset() / e.size() + 1) + " / " + e.pages(), 1828, 327, 268, 26, muted);
    s.beginContent();
    if (e.tab == 0) overview();
    else {
      panelBox(88, 405, 1744, 546, 32);
      if (e.count() == 0) blank();
      else if (e.tab == 1) seasons();
      else if (e.tab == 2) honours();
      else squad();
    }
    String source = "ESPN";
    if (e.tab == 0 && e.club != null) source += "  ·  TheSportsDB";
    if (e.tab == 2)
      source =
          e.person() ? "ESPN  ·  TheSportsDB" : t("近十届冠军索引", "Title index  ·  Last ten editions");
    if (e.busy()) source += "   ·   " + t("读取中", "Loading");
    else if (!e.errors.isEmpty()) source += "   ·   " + t("部分资料暂不可用", "Some data unavailable");
    footer(
        e.busy()
            ? Icon.SYNC
            : !e.errors.isEmpty() ? Icon.WARNING : e.tab == 2 ? Icon.CUP : Icon.INFO,
        source,
        hint(Icon.LEFTRIGHT, "切换栏目", "Tabs"),
        squad
            ? hint(Icon.UPDOWN, "选择球员", "Select player")
            : e.pages() > 1 ? hint(Icon.UPDOWN, "翻页", "Pages") : null,
        squad
            ? hint(Icon.OK, "个人档案", "Open player")
            : e.tab == 0
                ? hint(Icon.OK, "关注与近况", "Follow & form")
                : !e.errors.isEmpty() ? hint(Icon.OK, "重试", "Retry") : null,
        hint(Icon.RETURN, "返回", "Back"));
  }

  private void header() {
    int color = blend(bg, e.team.color, dark ? .32f : .20f);
    s.gradient(
        0,
        0,
        1920,
        1080,
        true,
        new int[] {color, alpha(bg, 0), alpha(bg, 0)},
        new float[] {0, .7f, 1});
    s.gradient(
        0,
        0,
        1920,
        1080,
        false,
        new int[] {alpha(bg, 0), alpha(bg, 0), alpha(bg, 158), bg},
        new float[] {0, .16f, .43f, 1});
    String sub = "";
    if (e.person()) {
      disc(187, 150, 99, blend(soft, e.team.color, .13f));
      Portrait status = portrait(e.league, e.athlete, 187, 150, 198);
      if (status != Portrait.READY) {
        Icon.JERSEY.draw(s, 187, 147, 119, muted);
        String number = e.athlete.number;
        if (!number.isEmpty()) mid(number, 187, 157, 56, 29, muted);
        boolean loading =
            status == Portrait.LOADING
                || e.pending.contains("profile")
                || e.pending.contains("identity");
        heading(
            loading ? Icon.SYNC : Icon.PHOTO,
            loading
                ? t("头像加载中", "Loading photo")
                : status == Portrait.FAILED
                    ? t("头像加载失败", "Photo unavailable")
                    : t("暂无可核实头像", "No verified photo"),
            1476,
            77,
            345,
            24,
            muted);
      }
      if (!e.team.logo.isEmpty() || !e.team.abbr.isEmpty()) badge(e.team, 262, 221, 68);
      sub = e.team.name(en);
      if (!e.athlete.number.isEmpty()) sub += "     #" + e.athlete.number;
      if (!e.athlete.position.isEmpty()) sub += "     ·     " + e.athlete.position;
    } else {
      badge(e.team, 187, 151, 192);
      sub = e.team.en;
      if (sub.equals(e.name(en))) sub = e.league.label(en) + "     ·     " + e.team.abbr;
    }
    heading(
        e.person() ? Icon.PEOPLE : Icon.SHIELD,
        (e.person() ? t("球员档案", "Player profile") : t("球队档案", "Team profile"))
            + "     /     "
            + e.league.label(en),
        340,
        72,
        1090,
        26,
        muted);
    playerLabel(e.name(en), 340, 151, 1460, 56, LEFT);
    heading(e.person() ? Icon.JERSEY : Icon.ARENA, sub, 340, 233, 1460, 28, muted);
  }

  private String value(String input) {
    return input == null || input.isEmpty() ? "–" : input;
  }

  private void fact(int i, Icon icon, String title, String v) {
    float y = 531 + i * 72;
    if (i > 0) s.line(126, y - 35, 751, y - 35, 1.4f, soft);
    heading(icon, title, 129, y, 211, 25, muted);
    right(value(v), 748, y, 398, 29, ink);
  }

  private void overview() {
    panelBox(88, 405, 699, 546, 32);
    panelBox(811, 405, 1021, 546, 32);
    heading(
        e.person() ? Icon.INFO : Icon.SHIELD,
        e.person() ? t("个人信息", "Personal details") : t("球队信息", "Team details"),
        128,
        459,
        596,
        31,
        ink);
    if (e.person()) {
      fact(
          0,
          Icon.JERSEY,
          t("位置", "Position"),
          p != null && !p.position.isEmpty() ? p.position : e.athlete.position);
      fact(1, Icon.LOCATION, t("国籍 / 出生地", "Origin"), p == null ? "" : en ? p.origin : p.originZh);
      fact(
          2,
          Icon.CALENDAR,
          t("出生日期", "Born"),
          p == null ? "" : p.birthday.isEmpty() ? p.birth : p.birthday);
      fact(3, Icon.HEIGHT, t("身高", "Height"), p == null ? "" : p.height);
      fact(4, Icon.WEIGHT, t("体重", "Weight"), p == null ? "" : p.weight);
      fact(5, Icon.SHIELD, t("当前球队", "Current team"), p == null ? "" : en ? p.team : p.teamZh);
      heading(Icon.HISTORY, t("效力经历", "Team history"), 853, 459, 876, 31, ink);
      if (e.count() == 0) {
        mid(
            e.busy() ? t("正在读取经历", "Loading history") : t("暂无效力经历", "No team history available"),
            1321,
            681,
            884,
            31,
            muted);
      } else
        for (int i = e.offset(); i < Math.min(e.offset() + e.size(), e.count()); i++) {
          String[] team = e.bio.clubs.get(i);
          float y = 546 + (i - e.offset()) * 82;
          disc(869, y, 7, blue);
          if (i + 1 < Math.min(e.offset() + e.size(), e.count()))
            s.line(869, y + 12, 869, y + 70, 2, soft);
          teamLabel(team[en ? 0 : 1], 902, y, 476, 30, ink);
          right(team[2].replace("CURRENT", t("至今", "present")), 1788, y, 396, 25, muted);
        }
      if (p != null) {
        if (e.count() > 0 && e.count() <= 2 && !p.metrics.isEmpty()) {
          for (int i = 0; i < p.metrics.size(); i++) {
            String[] metric = p.metrics.get(i);
            float x = 963 + 237 * i;
            mid(metric[2], x, 747, 214, 37, blue);
            mid(InsightsPainter.metric(metric, en), x, 794, 218, 23, muted);
          }
        }
        String extra =
            !p.draft.isEmpty()
                ? t("选秀   ", "Draft   ") + p.draft
                : !p.college.isEmpty()
                    ? p.college
                    : e.count() > 0 && e.count() <= 2 ? scopeLabel() : seasonSummary();
        if (!extra.isEmpty()) heading(Icon.INSIGHTS, extra, 852, 892, 934, 25, blue);
      }
    } else {
      Archive.Roster r = e.roster;
      fact(0, Icon.ARENA, t("所选赛事", "Competition"), e.league.label(en));
      if (e.club != null && !e.club.year.isEmpty())
        fact(1, Icon.HISTORY, t("创立年份", "Founded"), e.club.year);
      else fact(1, Icon.SHIELD, t("简称", "Code"), e.team.abbr);
      if (e.club != null && !e.club.city.isEmpty())
        fact(2, Icon.LOCATION, t("所在地", "Location"), e.club.city);
      else
        fact(
            2,
            Icon.CALENDAR,
            t("名单赛季", "Roster year"),
            r == null || r.year == 0 ? "" : "" + r.year);
      fact(
          3,
          Icon.PEOPLE,
          t("在册人数", "Squad size"),
          r == null || r.players.isEmpty() ? "" : "" + r.players.size());
      if (e.club != null && !e.club.stadium.isEmpty())
        fact(4, Icon.ARENA, t("主场", "Home venue"), e.club.stadium);
      else fact(4, Icon.TABLE, t("名单所列战绩", "Listed record"), r == null ? "" : r.record);
      fact(
          5,
          Icon.CUP,
          t("已收录冠军", "Indexed titles"),
          e.awards.isEmpty() ? "" : String.valueOf(e.awards.size()));
      heading(Icon.JERSEY, t("阵容构成", "Squad by position"), 853, 459, 833, 31, ink);
      if (r == null || r.players.isEmpty()) {
        mid(
            e.busy()
                ? t("正在读取名单", "Loading squad")
                : t("本赛事暂无可用名单", "No squad for this competition"),
            1321,
            673,
            887,
            31,
            muted);
      } else {
        Map<String, Integer> groups = new LinkedHashMap<>();
        for (Match.Player a : r.players) {
          String role = group(a.position);
          Integer previous = groups.get(role);
          groups.put(role, previous == null ? 1 : previous + 1);
        }
        int j = 0;
        for (Map.Entry<String, Integer> part : groups.entrySet()) {
          float y = 548 + j++ * 70;
          left(part.getKey(), 854, y, 192, 27, ink);
          s.box(1058, y - 8, 619, 16, 8, soft);
          s.tint(
              1058,
              y - 8,
              619f * part.getValue() / r.players.size(),
              16,
              8,
              blue,
              blend(blue, e.team.color, .32f));
          right("" + part.getValue(), 1782, y, 92, 28, ink);
        }
        heading(
            Icon.PEOPLE,
            t("切换至球员名单，选择球员查看档案", "Open Squad to explore individual players"),
            853,
            901,
            924,
            25,
            blue);
      }
    }
  }

  private String scopeLabel() {
    return en
        ? p.season
        : p.season
            .replace("regular season stats", "常规赛")
            .replace("LALIGA Stats", "西甲")
            .replace("Serie A Stats", "意甲")
            .replace("Bundesliga Stats", "德甲")
            .replace("Premier League Stats", "英超")
            .replace("Ligue 1 Stats", "法甲")
            .replace(" Stats", " 数据");
  }

  private String seasonSummary() {
    if (p.metrics.isEmpty()) return "";
    StringBuilder note = new StringBuilder(scopeLabel());
    for (String[] stat : p.metrics)
      note.append("    ").append(InsightsPainter.metric(stat, en)).append("  ").append(stat[2]);
    return note.toString();
  }

  private String group(String pos) {
    if (e.league.basketball()) {
      if (pos.contains("G")) return t("后卫", "Guards");
      if (pos.contains("F")) return t("前锋", "Forwards");
      if (pos.contains("C")) return t("中锋", "Centers");
    } else {
      if (pos.equals("GK") || pos.equals("G")) return t("门将", "Goalkeepers");
      if (pos.startsWith("D") || pos.endsWith("B")) return t("后卫", "Defenders");
      if (pos.startsWith("M") || pos.endsWith("M")) return t("中场", "Midfielders");
      if (pos.startsWith("F") || pos.endsWith("W") || pos.equals("ST")) return t("前锋", "Forwards");
    }
    return t("其他", "Other");
  }

  private void blank() {
    String title =
        e.tab == 1
            ? t("暂无历年统计", "No season records available")
            : e.tab == 2
                ? t("暂无已收录荣誉", "No honours in this source")
                : t("尚未公布名单", "Squad unavailable");
    String note =
        e.tab == 2
            ? t("只列出来源明确记录的荣誉", "Only honours reported by the source are listed")
            : t("数据覆盖因赛事与赛季而异", "Availability varies by competition and season");
    if (e.busy()) empty(t("正在获取资料", "Loading records"), e.name(en), 960, 677, 1500);
    else if (!e.errors.isEmpty())
      empty(
          t("部分来源暂时无法访问", "Some sources are unavailable"),
          t("按确定重试", "Press OK to retry"),
          960,
          677,
          1500);
    else empty(title, note, 960, 677, 1500);
  }

  private String scope(Archive.Season row) {
    for (League l : League.ALL) if (row.competition.equals(l.key)) return l.compact(en);
    return row.competition;
  }

  private void seasons() {
    boolean nba = e.league.basketball();
    boolean player = e.person();
    String[] labels =
        (player
                ? nba
                    ? t("出场|分钟|得分|篮板|助攻|抢断|盖帽|命中率 %", "GP|MIN|PTS|REB|AST|STL|BLK|FG %")
                    : t(
                        "首发|进球|助攻|射门|射正|犯规|黄牌|红牌",
                        "Starts|Goals|Assists|Shots|On target|Fouls|YC|RC")
                : nba
                    ? t("场次|胜|负|场均得分|场均失分|分区种子", "GP|W|L|PPG|Opp. PPG|Seed")
                    : t("场次|胜|平|负|进球|失球|积分", "GP|W|D|L|GF|GA|Pts"))
            .split("[|]");
    float start = player ? 841 : 647, step = (1796 - start) / labels.length;
    heading(Icon.CALENDAR, t("赛季", "Season"), 128, 451, 186, 26, muted);
    heading(
        player ? Icon.JERSEY : Icon.ARENA,
        player ? t("球队", "Team") : t("赛事", "Competition"),
        329,
        451,
        294,
        26,
        muted);
    if (player) left(t("赛事", "League"), 636, 451, 190, 24, muted);
    for (int i = 0; i < labels.length; i++)
      mid(labels[i], start + (i + .5f) * step, 451, step - 7, 24, muted);
    for (int i = e.offset(); i < Math.min(e.count(), e.offset() + e.size()); i++) {
      Archive.Season row = e.history.get(i);
      float y = 523 + 66 * (i - e.offset());
      s.line(125, y - 33, 1795, y - 33, 1.4f, soft);
      left(row.label.split(" ", 2)[0], 128, y, 192, 27, ink);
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
    String hint =
        player
            ? nba
                ? t("除出场数外为常规赛场均数据及投篮命中率", "Regular season  ·  Per-game averages and FG percentage")
                : t("默认赛事与所选赛事的赛季累计数据", "Season totals for the primary and selected competitions")
            : e.league.groups()
                    || e.league.knockoutOnly()
                    || e.league == League.CHAMPIONS
                    || e.league == League.EUROPA
                    || e.league == League.CONFERENCE
                ? t(
                    "仅含来源提供的积分阶段战绩，可能不含淘汰赛",
                    "Published standings only  ·  Knockout rounds may be excluded")
                : t("按最近五个赛季查询，仅列出有战绩的赛季", "Last five seasons queried  ·  Available records only");
    heading(Icon.INFO, hint, 128, 905, 1624, 24, muted);
  }

  private void honours() {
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
            ? t("仅列出来源收录的个人记录", "Individual records reported by the source")
            : t("各赛事近十届", "Last ten editions of each competition"),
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
      if (trophy == null) Icon.PODIUM.draw(s, 161, y, 45, orange);
      else if (Trophy.modernFrench(item.competition, item.years))
        Trophy.modernCup(s, 161, y, 58, dark);
      else trophy.drawForYear(s, 161, y, 62, dark, item.years);
      left(awardName(item, trophy), 221, y, 738, 29, ink);
      left(item.team, 972, y, 354, 26, muted);
      right(item.years, 1786, y, item.team.isEmpty() ? 772 : 447, 28, blue);
    }
  }

  private String awardName(Archive.Award award, Trophy trophy) {
    if (!e.person() && trophy != null) return trophy.title(en);
    if (en) return award.title;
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

  private void squad() {
    heading(Icon.PEOPLE, t("当前名单", "Current squad"), 127, 453, 702, 30, ink);
    right(e.team.name(en), 1786, 453, 744, 26, muted);
    for (int i = e.offset(); i < Math.min(e.count(), e.offset() + e.size()); i++) {
      Match.Player a = e.roster.players.get(i);
      float y = 524 + 75 * (i - e.offset());
      boolean hot = i == e.cursor[3];
      if (hot) {
        s.box(111, y - 32, 1698, 64, 18, blend(card, blue, .14f));
        ring(113, y - 29, 1694, 58, 16);
      }
      mid(a.number.isEmpty() ? "–" : a.number, 173, y, 83, 26, muted);
      disc(264, y, 29, soft);
      Portrait status = portrait(e.league, a, 264, y, 58);
      if (status != Portrait.READY) {
        Icon mark =
            status == Portrait.LOADING
                ? Icon.SYNC
                : status == Portrait.FAILED ? Icon.PHOTO : Icon.JERSEY;
        mark.draw(s, 264, y, 34, status == Portrait.LOADING ? blue : muted);
      }
      playerLabel(a.en, 330, y, 975, 30, LEFT);
      left(value(a.position), 1340, y, 114, 27, muted);
      left(group(a.position), 1460, y, 233, 26, ink);
      if (hot) s.movable(Icon.RIGHT, 1751, y, 30, blue);
      else Icon.RIGHT.draw(s, 1751, y, 30, muted);
    }
  }
}
