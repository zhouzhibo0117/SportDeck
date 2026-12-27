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
    int n = e.tabs();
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
          i == e.tab && !squad && !e.career.active() && !(e.tab == 2 && e.honours.active));
    if (e.person() && e.league.basketball() && e.tab == 1)
      heading(
          Icon.INSIGHTS,
          e.totals && e.hasTotals()
              ? t("常规赛 · 赛季累计", "Regular season · Totals")
              : t("常规赛 · 场均", "Regular season · Per game"),
          100,
          327,
          455,
          26,
          blue);
    if (!e.person() && e.tab == 1 && e.rangeEnd > 0)
      left(e.rangeLabel(d), 100, 327, 325, 22, e.busy() ? muted : blue);
    if (e.pages() > 1)
      right((e.offset() / e.size() + 1) + " / " + e.pages(), 1828, 327, 268, 26, muted);
    s.beginContent();
    if (e.trend >= 0 && e.count() > 0) {
      new CareerPlot(s, d, now).draw(e);
      return;
    }
    if (e.tab == 0) overview();
    else {
      panelBox(88, 405, 1744, 546, 32);
      if (e.count() == 0) blank();
      else if (e.tab == 1) new RecordPainter(s, d, now, e).seasons();
      else if (e.tab == 2) new RecordPainter(s, d, now, e).honours();
      else new RosterPainter(s, d, now).draw(e);
    }
    if (e.tab == 2 && e.count() > 0) {
      boolean rows = e.honours.active;
      footer(
          Icon.CUP,
          e.honours.mode(d),
          hint(Icon.LEFTRIGHT, "切换栏目", "Tabs"),
          rows
              ? hint(Icon.UPDOWN, "选择记录", "Select record")
              : hint(Icon.DOWN, "浏览荣誉", "Select honour"),
          rows
              ? hint(Icon.OK, "展开详情", "View details")
              : e.honours.grouped
                  ? hint(Icon.OK, "按时间显示", "Show timeline")
                  : hint(Icon.OK, "合并同一荣誉", "Group by honour"),
          rows ? hint(Icon.RETURN, "返回栏目", "Tabs") : new Hint(Icon.RETURN, backLabel()));
      return;
    }
    if (e.career.active()) {
      boolean linked = e.career.destination(d) != null;
      footer(
          Icon.HISTORY,
          !linked ? t("暂无球队档案", "Team profile unavailable") : e.career.column.label(d),
          hint(Icon.UPDOWN, "选球队", "Choose team"),
          hint(Icon.LEFTRIGHT, "切换栏目", "Columns"),
          linked ? hint(Icon.OK, "球队档案", "Team profile") : null,
          hint(Icon.RETURN, "概览", "Overview"));
      return;
    }
    String source = e.dataSource(d);
    if (e.busy()) source += "   ·   " + t("读取中", "Loading");
    else if (e.failed()) source += "   ·   " + t("部分资料暂不可用", "Some data unavailable");
    footer(
        e.busy() ? Icon.SYNC : e.failed() ? Icon.WARNING : e.tab == 2 ? Icon.CUP : Icon.INFO,
        source,
        e.career.available()
            ? hint(Icon.RIGHT, "效力经历", "Team history")
            : hint(Icon.LEFTRIGHT, "切换栏目", "Tabs"),
        squad
            ? hint(Icon.UPDOWN, "选择球员", "Select player")
            : e.career.available()
                ? hint(Icon.LEFT, "荣誉", "Honours")
                : e.pages() > 1 ? hint(Icon.UPDOWN, "翻页", "Pages") : null,
        squad
            ? hint(Icon.OK, "个人档案", "Open player")
            : e.tab == 0 && e.era != null
                ? hint(Icon.OK, "历年数据", "Seasons")
                : e.tab == 0
                    ? hint(Icon.OK, "关注与近况", "Follow & form")
                    : e.tab == 1 && !e.person()
                        ? hint(Icon.OK, "选年份与走势", "Years & trends")
                        : e.failed() && e.count() == 0
                            ? hint(Icon.OK, "重试", "Retry")
                            : e.tab == 1
                                ? e.hasTotals()
                                    ? hint(Icon.OK, "场均 / 累计与走势", "Per game / Totals & trends")
                                    : hint(Icon.OK, "筛选与走势", "Filters & trends")
                                : e.tab == 2 ? hint(Icon.OK, "展开荣誉", "Explore honours") : null,
        new Hint(Icon.RETURN, backLabel()));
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
      d.directory.photoFailed = status == Portrait.FAILED;
      if (status != Portrait.READY) {
        if (status != Portrait.LOADING) {
          Icon.JERSEY.draw(s, 187, 147, 119, muted);
          String number = e.athlete.number;
          if (!number.isEmpty()) mid(number, 187, 157, 56, 29, muted);
        }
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
                    : t("暂无头像", "No photo"),
            1476,
            77,
            345,
            24,
            muted);
      }
      if (!e.team.logo.isEmpty() || !e.team.abbr.isEmpty()) badge(e.team, 262, 221, 68);
      sub =
          (e.careerYear > 0
                  ? RankingSeason.label(e.league, e.careerYear) + "    ·    "
                  : d.page == Deck.Page.DETAIL ? t("本场代表  ", "Selected  ") : t("关联球队  ", "Team  "))
              + e.team.name(en);
      if (!e.athlete.number.isEmpty()) sub += "     #" + e.athlete.number;
      if (!e.athlete.position.isEmpty())
        sub +=
            "    ·    "
                + (e.league.basketball()
                    ? e.athlete.position
                    : Formation.role(e.athlete, en).replaceFirst("^#[^ ]+ +", ""));
      if (e.careerYear == 0 && p != null && !p.team.isEmpty() && !p.team.equals(e.team.en))
        sub +=
            t("    ·    当前所属  ", "    ·    Current  ")
                + (en ? p.team : p.teamZh)
                + (p.jersey.isEmpty() ? "" : " #" + p.jersey);
    } else {
      badge(e.team, 187, 151, 222, 192);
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
          e.careerYear > 0 && !e.athlete.position.isEmpty()
              ? e.athlete.position
              : p != null && !p.position.isEmpty() ? p.position : e.athlete.position);
      fact(1, Icon.LOCATION, t("国籍 / 出生地", "Origin"), p == null ? "" : en ? p.origin : p.originZh);
      fact(2, Icon.CALENDAR, t("出生日期", "Born"), p == null ? "" : p.born(en));
      fact(3, Icon.HEIGHT, t("身高", "Height"), p == null ? "" : p.height);
      fact(4, Icon.WEIGHT, t("体重", "Weight"), p == null ? "" : p.weight);
      if (e.careerYear > 0) fact(5, Icon.SHIELD, t("所选球队", "Selected team"), e.team.name(en));
      else fact(5, Icon.SHIELD, t("档案球队", "Listed team"), p == null ? "" : en ? p.team : p.teamZh);
      if (e.leader != null) {
        e.leader.draw(this, e, p);
        return;
      }
      if (e.count() == 0 && p != null && !p.metrics.isEmpty()) {
        heading(Icon.INSIGHTS, statScope(), 853, 459, 917, 31, ink);
        float width = 930f / p.metrics.size();
        for (int i = 0; i < p.metrics.size(); i++) {
          float x = 854 + (i + .5f) * width;
          String[] stat = p.metrics.get(i);
          mid(stat[2], x, 631, width - 10, 51, blue);
          mid(InsightsPainter.metric(stat, en), x, 701, width - 10, 26, ink);
        }
        String extra = p.draft.isEmpty() ? p.college : t("选秀  ", "Draft  ") + p.draft;
        if (!extra.isEmpty()) heading(Icon.JERSEY, extra, 854, 799, 926, 25, ink);
        heading(
            Icon.HISTORY,
            e.busy() ? t("加载中…", "Loading…") : t("暂无效力经历", "No team history available"),
            854,
            892,
            919,
            24,
            muted);
        return;
      }
      if (e.splitCareer() && e.count() > 0) {
        new CareerPainter(s, d, now, e).football();
        if (p != null && !p.metrics.isEmpty())
          heading(Icon.INSIGHTS, seasonSummary(), 852, 898, 934, 25, blue);
        return;
      }
      heading(Icon.HISTORY, t("效力经历", "Team history"), 853, 459, 876, 31, ink);
      if (e.count() == 0) {
        mid(
            e.busy() ? t("加载中…", "Loading…") : t("暂无效力经历", "No team history available"),
            1321,
            681,
            884,
            31,
            muted);
      } else new CareerPainter(s, d, now, e).basketball();
      if (p != null) {
        if (e.count() > 0 && e.count() <= 2 && !p.metrics.isEmpty()) {
          mid(statScope(), 1321, 683, 922, 25, muted);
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
    } else if (e.era != null) {
      former();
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
            e.squadEdition > 0
                ? RankingSeason.label(e.league, e.squadEdition)
                : r == null || r.year == 0 ? "" : "" + r.year);
      fact(
          3,
          Icon.PEOPLE,
          e.squadEdition > 0 && e.league.basketball()
              ? t("出场人数", "Participants")
              : t("在册人数", "Squad size"),
          r == null || r.players.isEmpty() ? "" : "" + r.players.size());
      if (e.club != null && !e.club.stadium.isEmpty())
        fact(4, Icon.ARENA, t("主场", "Home venue"), e.club.stadium);
      else if (e.squadEdition > 0)
        fact(
            4,
            Icon.JERSEY,
            t("名单范围", "Coverage"),
            e.league.basketball() ? t("常规赛出场", "Regular season") : t("该届赛事", "This edition"));
      else fact(4, Icon.TABLE, t("名单所列战绩", "Listed record"), r == null ? "" : r.record);
      fact(
          5,
          Icon.CUP,
          t("已收录冠军", "Indexed titles"),
          e.awards.isEmpty() ? "" : String.valueOf(HonourList.count(e.awards)));
      heading(Icon.JERSEY, t("阵容构成", "Squad by position"), 853, 459, 833, 31, ink);
      if (r == null || r.players.isEmpty()) {
        mid(
            e.busy() ? t("正在读取名单", "Loading squad") : t("暂无名单", "No squad data"),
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
            Icon.PEOPLE, t("↓ 按位置查看球员名单", "↓ Explore squad by position"), 853, 901, 924, 25, blue);
      }
    }
  }

  private void former() {
    fact(0, Icon.ARENA, t("赛事", "Competition"), e.league.label(en));
    fact(1, Icon.SHIELD, t("简称", "Code"), e.team.abbr);
    fact(2, Icon.CALENDAR, t("首个赛季", "First season"), RankingSeason.label(e.league, e.era.first));
    fact(3, Icon.CALENDAR, t("最后赛季", "Last season"), RankingSeason.label(e.league, e.era.last));
    fact(4, Icon.CUP, t("收录冠军", "Indexed titles"), "" + e.awards.size());
    String season = e.badgeYear > 0 ? RankingSeason.label(e.league, e.badgeYear) : "";
    fact(5, Icon.HISTORY, t("所选赛季", "Selected year"), season);
    heading(Icon.TABLE, t("常规赛战绩", "Regular season"), 853, 459, 620, 31, ink);
    right(season, 1782, 459, 284, 30, blue);
    Archive.Season selected = null;
    for (Archive.Season row : e.history) if (row.year == e.badgeYear) selected = row;
    if (selected == null) {
      mid(
          e.busy() ? t("正在读取战绩", "Loading record") : t("暂无该赛季战绩", "Season record unavailable"),
          1321,
          673,
          887,
          31,
          muted);
    } else {
      String[] labels = {
        t("胜", "Wins"),
        t("负", "Losses"),
        e.totals && e.hasTotals() ? t("总得分", "Points for") : t("场均得分", "PPG"),
        e.totals && e.hasTotals() ? t("总失分", "Points against") : t("场均失分", "Opp. PPG")
      };
      if (e.totals && e.hasTotals()) selected = TeamScoring.view(selected);
      for (int i = 0; i < labels.length; i++) {
        int x = 967 + i * 235;
        mid(selected.values[i + 1], x, 605, 216, 56, i == 0 ? blue : i == 1 ? orange : ink);
        mid(labels[i], x, 679, 216, 25, muted);
      }
      new CareerPlot(s, d, now).composition(selected, true, 1000, 769);
    }
    heading(
        Icon.HISTORY,
        t("仅展示该队名使用期间的赛季和冠军", "Seasons and titles under this team name"),
        853,
        901,
        924,
        25,
        blue);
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
    return ArchiveTools.group(
        d, e.league.basketball(), ArchiveTools.position(e.league.basketball(), pos));
  }

  private void blank() {
    String title =
        e.tab == 1
            ? t("暂无赛季统计", "No season stats")
            : e.tab == 2 ? t("暂无荣誉记录", "No honours recorded") : t("尚未公布名单", "Squad unavailable");
    if (e.busy()) empty(t("正在获取资料", "Loading records"), e.name(en), 960, 677, 1500);
    else if (e.tab == 1 && !e.person())
      empty(
          e.failed() ? t("赛季数据读取失败", "Could not load seasons") : title,
          e.rangeEnd == 0
              ? t("确定 · 选择年份", "OK · Select years")
              : e.rangeLabel(d) + t("   ·   确定换年份", "   ·   OK to change years"),
          960,
          677,
          1500);
    else if (e.tab == 3 && e.squadEdition > 0)
      empty(
          e.squadLabel(d),
          t("该赛季名单暂不可用 · 确定重试", "Squad unavailable for this season · OK to retry"),
          960,
          677,
          1500);
    else if (e.failed())
      empty(t("资料加载失败", "Couldn’t load profile"), t("确定 · 重试", "OK · Retry"), 960, 677, 1500);
    else empty(title, e.name(en), 960, 677, 1500);
  }

  String backLabel() {
    if (e.tab == 3 && e.position != 0) return t("全部位置", "All positions");
    if (d.directory.parent != null) return d.directory.parent.name(en);
    if (d.page == Deck.Page.RANKINGS && d.data.view > DataHub.HUB)
      return d.data.label(d.data.cursor);
    if (d.page == Deck.Page.RANKINGS) return d.browse.metric().title(en, d.browse.league);
    if (d.page == Deck.Page.DETAIL) return tab(d.tab);
    return t("返回", "Back");
  }

  private String statScope() {
    String title = scopeLabel();
    if (e.league.basketball() && title.equalsIgnoreCase("Stats")) title = t("档案统计", "Player stats");
    if (title.isEmpty()) title = t("个人统计", "Player statistics");
    String count = p.games;
    if (e.league.basketball()) {
      title += t("  ·  场均", "  ·  Per game");
      if (count.isEmpty()) count = p.sample(e.history);
    }
    return title + (count.isEmpty() ? "" : "    " + count + t(" 场", " GP"));
  }
}
