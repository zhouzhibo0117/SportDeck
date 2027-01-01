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
    int selectedX = 960 + (2 * e.tab - n + 1) * 129;
    choiceFill(selectedX - 119.5f, 296, 239, 62);
    for (int i = 0; i < n; i++)
      pill(
          960 + (i - (n - 1) / 2f) * 258,
          327,
          239,
          62,
          TABS[i],
          e.title(d, i),
          false,
          i == e.tab && !squad && !e.career.active() && !(e.tab == 2 && e.honours.active));
    Brand.tab(this, "profileTabs", selectedX, 360);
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
          muted);
    if (!e.person() && e.tab == 1 && e.rangeEnd > 0)
      left(e.rangeLabel(d), 100, 327, 325, 22, muted);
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
          linked
              ? e.careerYear > 0
                  ? hint(Icon.OK, "球队 / 队友", "Team / teammates")
                  : hint(Icon.OK, "球队档案", "Team profile")
              : null,
          hint(Icon.RETURN, "概览", "Overview"));
      return;
    }
    String source = e.dataSource(d);
    if (e.busy()) source += "   ·   " + t("读取中", "Loading");
    else if (e.failed()) source += "   ·   " + t("部分资料暂不可用", "Some data unavailable");
    footer(
        e.busy() ? Icon.LOADING : e.failed() ? Icon.WARNING : e.tab == 2 ? Icon.CUP : Icon.INFO,
        source,
        e.tab != 0
            ? null
            : e.person()
                ? hint(Icon.UP, "生涯与队友", "Career / teammates")
                : hint(Icon.UP, "队史", "History"),
        e.career.available()
            ? hint(Icon.RIGHT, "效力经历", "Team history")
            : hint(Icon.LEFTRIGHT, "切换栏目", "Tabs"),
        squad
            ? hint(Icon.UPDOWN, "选择球员", "Select player")
            : e.career.available()
                ? hint(Icon.LEFT, "荣誉", "Honours")
                : e.pages() > 1 ? hint(Icon.UPDOWN, "翻页", "Page") : null,
        squad
            ? hint(Icon.OK, "个人档案", "Open player")
            : e.tab == 0 && e.era != null
                ? hint(Icon.OK, "历年数据", "Seasons")
                : e.tab == 0
                    ? hint(Icon.OK, "档案操作", "Profile actions")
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

  private boolean listedNumber() {
    return e.careerYear == 0
        && p != null
        && !p.teamId.isEmpty()
        && p.teamId.equals(e.team.id)
        && p.sport.equals(e.league.sport())
        && !p.jersey.isEmpty();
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
      Portrait status = ViewerType.player(this, e.league, e.athlete, 187, 150, 198);
      d.directory.photoFailed = status == Portrait.FAILED;
      if (status != Portrait.READY) {
        boolean loading =
            status == Portrait.LOADING
                || e.pending.contains("profile")
                || e.pending.contains("identity");
        heading(
            loading ? Icon.LOADING : Icon.PHOTO,
            loading
                ? t("头像加载中", "Loading photo")
                : status == Portrait.FAILED
                    ? t("头像失败 · 档案操作可重试", "Photo failed · Retry via actions")
                    : t("暂无头像", "No photo"),
            1476,
            77,
            345,
            24,
            muted);
      }
      sub =
          (e.careerYear > 0
                  ? RankingSeason.label(e.league, e.careerYear) + "    ·    "
                  : d.page == Deck.Page.DETAIL ? t("本场代表  ", "Selected  ") : t("关联球队  ", "Team  "))
              + e.team.name(en);
      if (!e.athlete.number.isEmpty()
          && (e.tab != 0 || !listedNumber() || !p.jersey.equals(e.athlete.number)))
        sub += "     #" + e.athlete.number;
      if (!e.athlete.position.isEmpty())
        sub +=
            "    ·    "
                + (e.league.basketball()
                    ? e.athlete.position
                    : Formation.role(e.athlete, en).replaceFirst("^#[^ ]+ +", ""));
      if (e.careerYear > 0) sub += "   ·   " + ProfilePeriod.mode(d, e);
    } else {
      CrestBadges.team(this, e.league, e.team, e.squadEdition, true, 187, 151, 222, 192);
      sub = e.team.en;
      if (sub.equals(e.name(en)))
        sub = e.league.label(en) + (e.team.abbr.isEmpty() ? "" : "     ·     " + e.team.abbr);
      if (e.squadEdition > 0) sub += "   ·   " + RankingSeason.label(e.league, e.squadEdition);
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
    if (e.person() && (!e.team.logo.isEmpty() || !e.team.abbr.isEmpty())) {
      badge(e.team, 370, 233, 60);
      left(sub, 414, 233, 1386, 28, muted);
    } else heading(e.person() ? Icon.JERSEY : Icon.ARENA, sub, 340, 233, 1460, 28, muted);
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
      String role =
          e.careerYear == 0 && p != null && !p.position.isEmpty() ? p.position : e.athlete.position;
      fact(
          0,
          Icon.JERSEY,
          t("位置", "Position"),
          e.league.basketball() ? role : Formation.role(role, en));
      fact(1, Icon.LOCATION, t("国籍 / 出生地", "Origin"), p == null ? "" : en ? p.origin : p.originZh);
      fact(2, Icon.CALENDAR, t("出生日期", "Born"), p == null ? "" : p.born(en));
      if (e.careerYear > 0)
        fact(3, Icon.CALENDAR, t("年龄基准日", "Age at"), ProfilePeriod.age(d, e, p));
      else fact(3, Icon.HEIGHT, t("身高", "Height"), p == null ? "" : p.height);
      fact(
          4,
          Icon.WEIGHT,
          e.careerYear > 0 ? t("档案体重", "Listed weight") : t("体重", "Weight"),
          p == null ? "" : p.weight);
      if (e.careerYear > 0) fact(5, Icon.SHIELD, t("所选球队", "Selected team"), e.team.name(en));
      else if (listedNumber()) fact(5, Icon.JERSEY, t("档案号码", "Listed number"), "#" + p.jersey);
      else fact(5, Icon.SHIELD, t("档案球队", "Listed team"), p == null ? "" : en ? p.team : p.teamZh);
      if (e.leader != null) {
        e.leader.draw(this, e, p);
        return;
      }
      boolean current = p != null && e.careerYear == 0;
      boolean stats = current && !p.columns.isEmpty();
      String extra = !current ? "" : p.draft.isEmpty() ? p.college : t("选秀  ", "Draft  ") + p.draft;
      if (e.count() == 0 && stats) {
        heading(Icon.INSIGHTS, ProfileLabels.overview(p, e, en), 853, 459, 917, 31, ink);
        ProfileLabels.draw(this, p.columns, 845, 950, 573, 160, false);
        if (!extra.isEmpty()) heading(Icon.JERSEY, extra, 854, 799, 926, 25, ink);
        heading(
            e.busy() ? Icon.LOADING : Icon.HISTORY,
            e.busy() ? t("加载中…", "Loading…") : t("暂无效力经历", "No team history available"),
            854,
            892,
            919,
            24,
            muted);
        return;
      }
      CareerPainter career = new CareerPainter(s, d, now, e);
      if (e.splitCareer() && e.count() > 0) career.football(stats);
      else {
        heading(Icon.HISTORY, t("效力经历", "Team history"), 853, 459, 876, 31, ink);
        if (e.count() == 0)
          statusCenter(
              e.busy(),
              e.busy() ? t("加载中…", "Loading…") : t("暂无效力经历", "No team history available"),
              1321,
              681,
              884,
              31,
              muted);
        else career.basketball(stats);
      }
      if (stats) ProfileLabels.footer(this, e, p, extra);
      else if (!extra.isEmpty()) heading(Icon.JERSEY, extra, 852, 892, 934, 25, muted);
    } else if (e.era != null) {
      former();
    } else {
      Archive.Roster r = e.roster;
      fact(0, Icon.ARENA, t("所选赛事", "Competition"), e.league.label(en));
      if (e.club != null && !e.club.year.isEmpty())
        fact(1, Icon.HISTORY, t("创立年份", "Founded"), e.club.year);
      else fact(1, Icon.SHIELD, t("球队代码", "Team code"), e.team.abbr.isEmpty() ? "–" : e.team.abbr);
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
          t("夺冠记录", "Title records"),
          e.awards.isEmpty() ? "" : String.valueOf(HonourList.count(e.awards)));
      heading(Icon.JERSEY, t("阵容构成", "Squad by position"), 853, 459, 833, 31, ink);
      if (r == null || r.players.isEmpty()) {
        statusCenter(
            e.busy(),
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
      }
    }
  }

  private void former() {
    fact(0, Icon.ARENA, t("赛事", "Competition"), e.league.label(en));
    fact(1, Icon.SHIELD, t("球队代码", "Team code"), e.team.abbr.isEmpty() ? "–" : e.team.abbr);
    fact(2, Icon.CALENDAR, t("首个赛季", "First season"), RankingSeason.label(e.league, e.era.first));
    fact(3, Icon.CALENDAR, t("最后赛季", "Last season"), RankingSeason.label(e.league, e.era.last));
    fact(
        4,
        Icon.CUP,
        t("夺冠记录", "Title records"),
        e.awards.isEmpty() ? "" : String.valueOf(HonourList.count(e.awards)));
    String season = e.badgeYear > 0 ? RankingSeason.label(e.league, e.badgeYear) : "";
    fact(5, Icon.HISTORY, t("所选赛季", "Selected year"), season);
    heading(Icon.TABLE, t("常规赛战绩", "Regular season"), 853, 459, 620, 31, ink);
    right(season, 1782, 459, 284, 30, blue);
    Archive.Season selected = null;
    for (Archive.Season row : e.history) if (row.year == e.badgeYear) selected = row;
    if (selected == null) {
      statusCenter(
          e.busy(),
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
        muted);
  }

  private String group(String pos) {
    return ArchiveTools.group(
        d, e.league.basketball(), ArchiveTools.position(e.league.basketball(), pos));
  }

  private void blank() {
    String title =
        e.tab == 1
            ? t("暂无赛季统计", "No season stats")
            : e.tab == 2 ? t("暂无荣誉记录", "No honours available") : t("阵容资料暂缺", "Squad unavailable");
    if (e.busy()) empty(Icon.LOADING, t("正在获取资料", "Loading records"), e.name(en), 960, 677, 1500);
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
          !e.teammateOf.isEmpty() && e.roster != null
              ? t("暂无同季队友资料", "No teammate data for this season")
              : t("该赛季名单暂不可用 · 确定重试", "Squad unavailable for this season · OK to retry"),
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
}
