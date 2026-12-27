package tv.sportdeck;

import static tv.sportdeck.Studio.*;

import java.util.*;

final class PersonalTools {
  final Studio u;
  final Deck d;

  PersonalTools(Studio u) {
    this.u = u;
    d = u.d;
  }

  String t(String cn, String en) {
    return d.tr(cn, en);
  }

  List<Subject> shelf = Collections.emptyList();

  void find() {
    u.title = t("查找", "Search");
    u.caption = t("最近浏览", "Recently viewed");
    List<Subject> history = new ArrayList<>(d.library.recent.values());
    Collections.reverse(history);
    if (!history.isEmpty()) {
      shelf = new ArrayList<>(history.subList(0, Math.min(3, history.size())));
      u.screen.option = Math.min(u.screen.option, shelf.size() - 1);
      Subject recent = shelf.get(u.screen.option);
      u.action(
                  Icon.HISTORY,
                  t("最近浏览", "Recent") + "   ·   " + recent.name(d.english),
                  shelf.size() > 1
                      ? t("左右选择 · 确认打开或移除", "Left / right to choose · OK for actions")
                      : t("确认打开或移除", "OK to open or remove"),
                  () -> {
                    d.menu.start(Icon.HISTORY, recent.name(d.english));
                    d.menu.add(Icon.PLAY, t("打开", "Open"), () -> u.person(recent));
                    d.menu.add(
                        Icon.DELETE,
                        t("从最近浏览移除", "Remove from recent"),
                        () -> {
                          d.library.recent.remove(recent.key);
                          d.changed = true;
                          u.rebuild();
                        });
                  })
              .subject =
          recent;
    } else shelf = Collections.emptyList();
    u.action(
        Icon.SEARCH,
        t("输入名称或日期", "Find a name or date"),
        t("球员、球队、赛事、年月或日期", "Player, team, competition or YYYYMMDD"),
        () -> u.wantsKeyboard = true);
    u.action(
        Icon.CALENDAR,
        t("选择日期", "Choose date"),
        t("最近七天或指定日期", "Past week or calendar"),
        this::recent);
    u.action(
        Icon.CLOCK,
        t("今晚至明早", "Tonight"),
        t("当地时间 18:00 至次日 12:00", "6 pm to noon · Local time"),
        () -> u.open(View.TONIGHT));
    u.action(
        Icon.CUP,
        t("所有赛事", "All competitions"),
        t("赛程、对阵与关注", "Schedule, bracket and follows"),
        () -> u.open(View.LEAGUES));
    if (!d.desk.previous.isEmpty())
      u.action(
          Icon.HISTORY,
          t("回到刚才那场", "Last game"),
          Dates.stamp(d.desk.start, d.english),
          () -> {
            d.menu.start(Icon.HISTORY, t("上次比赛", "Last game"));
            d.desk.recent(System.currentTimeMillis());
          });
    u.action(
        Icon.PEOPLE,
        t("选球队 · 找球员", "Find by squad"),
        t("看阵容，再按号码找人", "Open a roster and filter by shirt number"),
        () -> SearchChoices.book(d));
    if (!history.isEmpty())
      u.action(
          Icon.DELETE,
          t("清空最近浏览", "Clear recent history"),
          t("保留关注", "Keeps follows"),
          () -> {
            d.menu.start(Icon.WARNING, t("清空最近浏览？", "Clear recent history?"));
            d.menu.add(Icon.RETURN, t("取消", "Cancel"), () -> {});
            d.menu.add(
                Icon.DELETE,
                t("清空", "Clear"),
                () -> {
                  d.library.recent.clear();
                  d.changed = true;
                  u.screen.cursor = 0;
                  u.rebuild();
                });
          });
  }

  void recent() {
    long now = System.currentTimeMillis();
    d.menu.start(Icon.CALENDAR, t("选择日期", "Choose date"));
    Calendar c = Calendar.getInstance();
    for (int i = 0; i < 7; i++) {
      long at = c.getTimeInMillis();
      String date = Dates.format(at, "yyyyMMdd");
      d.menu.add(Icon.CALENDAR, Dates.pretty(date, d.english), () -> u.results(date));
      c.add(Calendar.DATE, -1);
    }
    d.menu.add(Icon.HISTORY, t("其他日期", "More dates"), () -> new DatePicker(d, null, now).year());
  }

  void follows(Screen s) {
    u.title = t("长期关注", "Following");
    boolean grouped = d.library.following.size() > 6;
    if (!grouped) s.option = 0;
    String[] labels = {
      t("全部", "All"), t("球队", "Teams"), t("球员", "Players"), t("赛事", "Competitions")
    };
    int[] count = new int[4];
    for (Subject item : d.library.following.values()) {
      count[0]++;
      count[kind(item)]++;
    }
    u.caption =
        grouped
            ? labels[s.option] + "   " + count[s.option] + " / " + count[0]
            : t("球队、球员与赛事", "Teams, players and competitions");
    if (grouped) u.tip = t("左右切换类型", "Left / right · Type");
    u.action(
        Icon.SEARCH,
        t("添加关注", "Find more"),
        t("搜索或浏览赛事", "Search or browse competitions"),
        () -> u.open(View.FIND));
    u.action(
        Icon.HISTORY,
        t("我错过了什么", "While you were away"),
        t("赛果、球员出场与下一场", "Results, appearances and next fixtures"),
        () -> MatchExtras.recap(d));
    u.action(
        Icon.CLOCK,
        t("临时关注", "Temporary follows"),
        t("管理本轮、本队或本届杯赛", "Manage round, team or tournament"),
        () -> ShortFollow.manage(d));
    for (Subject h : d.library.following.values())
      if (s.option == 0 || kind(h) == s.option) u.entity(h);
  }

  int kind(Subject h) {
    return h.player != null ? 2 : h.team != null ? 1 : 3;
  }

  final Set<LiveMoments.Notice> seen = new HashSet<>();

  void readVisible() {
    if (u.screen == null || u.screen.view != View.UPDATES) return;
    seen.retainAll(d.moments.entries);
    int first = u.screen.cursor / 7 * 7;
    for (int j = first; j < Math.min(first + 7, u.rows.size()); j++)
      if (u.rows.get(j).notice != null) seen.add(u.rows.get(j).notice);
  }

  int unread() {
    int n = 0;
    for (LiveMoments.Notice e : d.moments.entries) if (!seen.contains(e)) n++;
    return n;
  }

  void updates(Screen s) {
    u.title = t("赛场动态", "Updates");
    u.caption = t("应用运行期间", "While SportDeck is open");
    u.row(
        Icon.BELL,
        t("关注场次提醒", "Alerts for followed games"),
        t("关闭弹窗仍记录动态", "Logging continues without pop-ups"),
        u.on(d.library.alerts),
        () -> {
          d.library.alerts = !d.library.alerts;
          d.changed = true;
          u.rebuild();
        });
    u.action(
        Icon.BELL,
        t("提醒类型", "Alert types"),
        t("独立选择事件和本场静音", "Choose events and mute the current game"),
        () -> d.library.playback.alertMenu(d, 0));
    u.action(
        Icon.SHIELD,
        t("防剧透与播放", "Spoilers and playback"),
        t("今晚、比分延迟、线路偏好", "Tonight, score delay and feeds"),
        () -> ViewerPlayback.menu(d, s.game));
    boolean marked = false;
    if (d.moments.entries.isEmpty()) u.info(Icon.INFO, t("暂无新动态", "No changes yet"), u.caption, "");
    for (LiveMoments.Notice n : d.moments.entries) {
      Match m = n.game;
      String prefix = "";
      if (!marked && seen.contains(n)) {
        prefix = t("上次看到这里  ·  ", "Last seen  ·  ");
        marked = true;
      }
      Row notice =
          u.row(
              Icon.LIVE,
              n.title(d.english) + "   ·   " + u.pair(m),
              prefix + Dates.format(n.at, "HH:mm:ss") + "   " + m.status(d.english),
              m.displayScore(),
              () -> d.visit(m));
      notice.game = m;
      notice.notice = n;
    }
  }

  void tonight() {
    GamePeriod tonight = GamePeriod.night(System.currentTimeMillis());
    if (u.screen.window == null) u.screen.window = tonight;
    GamePeriod selected = u.screen.window;
    u.title =
        selected.start == tonight.start
            ? t("今晚至明早", "Tonight")
            : selected.start == tonight.next(-1).start
                ? t("昨晚至今早", "Last night")
                : selected.start == tonight.next(1).start
                    ? t("明晚", "Tomorrow night")
                    : Dates.full(selected.start, d.english);
    u.tip = t("左右切换前后晚", "Left / Right · Change evening");
    long[] range = {selected.start, selected.end};
    u.caption =
        Dates.shortDate(range[0], d.english)
            + "  "
            + Dates.format(range[0], "HH:mm")
            + "   –   "
            + Dates.shortDate(range[1], d.english)
            + "  "
            + Dates.format(range[1], "HH:mm");
    List<Match> slate = new ArrayList<>(d.boards.games());
    Collections.sort(slate, (a, b) -> Long.compare(a.start, b.start));
    for (Match m : slate) if (m.start >= range[0] && m.start < range[1]) u.game(m);
    if (u.rows.isEmpty()
        || d.boards.pending()
        || d.boards.failures() != 0
        || selected.start != tonight.start)
      u.action(
          Icon.CALENDAR,
          d.boards.pending()
              ? t("查询中 · 打开本晚赛程", "Updating · Open evening")
              : d.boards.failures() > 0
                  ? t("部分赛事未同步 · 查看赛程", "Partial results · Open schedule")
                  : t("查询本晚完整赛程", "Load this evening"),
          u.coverage(),
          () -> {
            u.close();
            long now = System.currentTimeMillis();
            d.go(1, now);
            d.timeline.showPeriod(selected, now);
          });
  }

  static String coverage(Deck d) {
    int ready = 0;
    for (League l : League.ALL) if (!d.boards.failed(l) && !d.boards.pending(l)) ready++;
    return ready
        + " / "
        + League.ALL.size()
        + "    "
        + (d.boards.pending()
            ? d.tr("正在更新", "Updating")
            : ready < League.ALL.size()
                ? d.tr("部分赛事不可用", "Partial coverage")
                : d.tr("该时段暂无比赛", "No games in this window"));
  }
}
