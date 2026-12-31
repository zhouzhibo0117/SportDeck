package tv.sportdeck;

import java.util.*;

/**
 * Counts and previews refer only to cached, selectable records. An empty cache proves no absence.
 */
final class FindPanels {
  static void filters(Painter p, int[] totals, int selected, boolean failed) {
    String[] names = SearchChoices.categories(p.en);
    float x = 88;
    for (int i = 0; i < names.length; i++) {
      boolean chosen = selected == i;
      float w = i == 0 ? 104 : 131;
      p.s.box(x, 249, w, 58, 29, chosen ? p.ink : p.card);
      p.mid(names[i] + " " + totals[i], x + w / 2, 278, w - 14, 23, chosen ? p.bg : p.muted);
      x += w + 5;
    }
    if (failed) {
      boolean cached = p.d.studio.screen.data != null;
      p.heading(
          Icon.WARNING,
          cached ? p.t("上次结果", "Cached") : p.t("仅本地结果", "Local only"),
          453,
          189,
          277,
          26,
          p.orange);
    }
  }

  static void empty(Painter p, Studio.Screen screen) {
    boolean loading = screen.query != null && screen.data == null && !screen.error;
    boolean filtered = screen.option != 0 && p.d.studio.personal.searchCounts[0] > 0;
    p.centered(
        loading ? Icon.SYNC : Icon.SEARCH,
        loading
            ? p.t("正在查询网络", "Searching online")
            : filtered
                ? p.t("此分类没有匹配项", "No results in this category")
                : screen.error ? p.t("未找到本地匹配项", "No local matches") : p.t("未找到匹配项", "No matches"),
        413,
        445,
        560,
        35,
        p.ink);
    p.mid(
        filtered
            ? p.t("左右切换分类", "Try another category")
            : p.t("试试球队名或日期", "Try a team name or date"),
        413,
        520,
        555,
        27,
        p.muted);
    example(p, Icon.BASKETBALL, "NBA 2016", p.t("历史赛季", "Season"), 630);
    example(p, Icon.CALENDAR, Dates.format(p.now, "yyyyMMdd"), p.t("今天", "Today"), 743);
    p.centered(
        Icon.OK, p.t("选择“编辑原词”修改搜索", "Select Edit search to try again"), 413, 853, 552, 26, p.blue);
  }

  private static void example(Painter p, Icon icon, String name, String label, float y) {
    p.s.box(128, y - 45, 570, 90, 22, p.soft);
    p.heading(icon, name, 161, y, 304, 30, p.ink);
    p.right(label, 663, y, 178, 25, p.muted);
  }

  static void last(Painter p, Match m) {
    p.centered(Icon.HISTORY, p.t("上次比赛", "Last game"), 413, 427, 546, 32, p.ink);
    for (int i = 0; i < 2; i++) {
      float x = 253 + i * 320;
      p.badge(m.teamAt(i), x, 580, 170, 133);
      p.playerLabel(m.teamAt(i).name(p.en), x, 712, 247, 30, Surface.CENTER);
    }
    p.mid("vs", 413, 580, 81, 33, p.muted);
    p.centered(Icon.CLOCK, Dates.stamp(m.start, p.en), 413, 839, 553, 30, p.blue);
  }

  static void evening(Painter p, GamePeriod selected) {
    if (selected == null) selected = GamePeriod.night(p.now);
    int count = 0;
    Match first = null, later = null;
    for (Match m : p.d.boards.games()) {
      if (selected.contains(m.start)) {
        count++;
        if (first == null || m.start < first.start) first = m;
      } else if (m.start >= selected.end && (later == null || m.start < later.start)) later = m;
    }
    boolean pending = p.d.boards.pending(), partial = p.d.boards.failures() > 0;
    p.centered(
        Icon.CLOCK,
        count > 0
            ? p.t("已载入 " + count + " 场比赛", count + (count == 1 ? " game loaded" : " games loaded"))
            : p.t("已载入的赛程中暂无比赛", "No games in the loaded schedule"),
        413,
        443,
        567,
        33,
        p.ink);
    boolean inSchedule = p.d.studio.screen.view == Studio.View.TONIGHT;
    if (!inSchedule) p.mid(selected.label(p.en), 413, 515, 564, 28, p.muted);
    else p.centered(Icon.LEFTRIGHT, p.t("切换前后晚", "Change evening"), 413, 515, 564, 26, p.muted);
    Match m = first != null ? first : later;
    if (m != null) {
      p.s.box(127, 577, 572, 191, 22, p.soft);
      p.mid(
          first == null ? p.t("后续已载入比赛", "Next loaded game") : p.t("首场比赛", "First game"),
          413,
          616,
          510,
          23,
          p.muted);
      p.badge(m.teamAt(0), 201, 697, 93);
      p.badge(m.teamAt(1), 625, 697, 93);
      p.mid(Dates.stamp(m.start, p.en), 413, 697, 296, 26, p.ink);
    } else if (inSchedule) {
      for (int delta = -1; delta <= 1; delta++) {
        GamePeriod day = selected.next(delta);
        float cx = 413 + delta * 192;
        boolean current = delta == 0;
        p.s.box(cx - 89, 577, 178, 192, 23, current ? Painter.blend(p.soft, p.blue, .2f) : p.soft);
        if (current) p.s.border(cx - 89, 577, 178, 192, 23, 2, p.blue);
        p.mid(
            p.en ? Dates.format(day.start, "MMM") : Dates.format(day.start, "M") + "月",
            cx,
            628,
            156,
            25,
            current ? p.blue : p.muted);
        p.mid(Dates.format(day.start, "d"), cx, 699, 149, 55, current ? p.ink : p.muted);
      }
    } else Icon.CALENDAR.draw(p.s, 413, 667, 103, p.blue);
    p.centered(
        pending ? Icon.SYNC : partial ? Icon.WARNING : Icon.CALENDAR,
        pending
            ? p.t("正在同步", "Updating")
            : partial
                ? p.t("部分赛事未同步", "Partial coverage")
                : p.t("查看本晚赛程", "Browse evening schedule"),
        413,
        847,
        550,
        26,
        partial ? p.orange : p.blue);
  }

  static void squads(Painter p) {
    List<Subject> items = new ArrayList<>(p.d.library.recent.values());
    Collections.reverse(items);
    items.addAll(p.d.library.following.values());
    Set<String> known = new HashSet<>();
    int count = 0;
    for (Subject item : items) {
      if (item.team == null
          || item.team.id.isEmpty()
          || !known.add(item.league.sport() + "/" + item.team.id)) continue;
      float cy = 543 + count * 110;
      p.badge(item.team, 188, cy, 81);
      p.left(item.team.name(p.en), 255, cy, 427, 30, p.ink);
      if (++count == 3) break;
    }
    p.centered(
        Icon.PEOPLE,
        count > 0
            ? p.t("最近浏览与关注的球队", "Recent and followed teams")
            : p.t("从球队阵容查找球员", "Find a player by squad"),
        413,
        422,
        563,
        32,
        p.ink);
    if (count == 0) {
      Icon.CUP.draw(p.s, 210, 633, 85, p.blue);
      Icon.SHIELD.draw(p.s, 413, 633, 85, p.blue);
      Icon.JERSEY.draw(p.s, 616, 633, 85, p.blue);
      Icon.RIGHT.draw(p.s, 311, 633, 38, p.muted);
      Icon.RIGHT.draw(p.s, 515, 633, 38, p.muted);
    }
    p.centered(Icon.OK, p.t("选择赛事", "Choose competition"), 413, 866, 556, 27, p.blue);
  }
}
