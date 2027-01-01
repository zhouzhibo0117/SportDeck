package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

/** Match collections share one set of card layouts and empty states. */
final class MatchCards extends Painter {
  static final int FOLLOW_X = 706, FOLLOW_Y = 665, FOLLOW_W = 508, FOLLOW_H = 76;

  MatchCards(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void rail() {
    boolean canBrowse = !d.inRail() && !d.navigation && !d.menu.active() && !d.video.lost();
    List<Match> list = d.others();
    if (list.isEmpty()) {
      // The empty rail has no focusable items. Keep its hint by the active match.
      String empty = t("暂无其他比赛", "No other games");
      if (canBrowse) {
        right(empty, 931, 768, 440, 30, muted);
        s.line(959, 751, 959, 785, 2, alpha(muted, 126));
        heading(Icon.UP, t("赛程与查找", "Schedule & search"), 986, 768, 460, 27, ink);
      } else mid(empty, 960, 768, 900, 30, muted);
      return;
    }
    if (canBrowse)
      caption(
          Icon.UP, t("赛程与查找", "Schedule & search"), 1829, 736, 345, 25, muted, RIGHT, true, false);
    int sel = d.railIndex(list), start = sel / 4 * 4;
    boolean later = d.desk.priority(list.get(start), now) == 3;
    heading(
        Icon.GRID, later ? t("之后", "Later") : t("现在与今晚", "Now & tonight"), 88, 736, 315, 34, ink);
    if (d.inRail() && !d.navigation)
      caption(Icon.DOWN, t("比赛工具", "Game tools"), 1829, 736, 222, 25, muted, RIGHT, true, false);
    if (d.inRail() && !d.navigation && list.size() > 4) {
      if (start > 0) arrow(1550, 736, -1, .85f, ink);
      if (start + 4 < list.size()) arrow(1588, 736, 1, .85f, ink);
    }
    if (d.inRail() && !d.navigation) {
      Match selected = d.current();
      String fact = now >= d.railReveal ? selected.context.seriesLabel(selected, en) : "";
      if (fact.isEmpty() && now >= d.railReveal && !selected.context.cards.isEmpty())
        fact = t("有红牌记录", "Red card recorded");
      mid(
          selected.teamAt(0).name(en) + "   ·   " + selected.teamAt(1).name(en),
          fact.isEmpty() ? 949 : 793,
          736,
          fact.isEmpty() ? 1070 : 805,
          28,
          ink);
      if (!fact.isEmpty()) right(fact, 1518, 736, 299, 24, muted);
    }
    for (int k = start; k < Math.min(start + 4, list.size()); k++)
      card(
          list.get(k),
          88 + (k - start) * 442,
          788,
          418,
          230,
          d.inRail() && !d.navigation && k == sel,
          false);
  }

  private void card(Match m, float x, float y, float w, float h, boolean active, boolean large) {
    float pad = large ? 32 : 27, off = large ? 51 : 40, top = y + off;
    panelBox(x, y, w, h, 29);
    if (!large && d.glass()) {
      int team = blend(card, m.teamAt(0).color, .085f);
      s.tint(x + 1, y + 1, w - 2, h - 2, 28, team, card);
    }

    if (active) ring(x, y, w, h, 29);
    league(m, x + pad + 16, top, large ? 41 : 34);
    boolean live = m.live() && !d.boards.stale(m, now);
    String label =
        m.live() || m.state == Match.State.PRE
            ? phase(m, true)
            : Dates.compact(m.start, now, en) + "  " + phase(m, false);
    boolean finish = live && GameClock.late(m);
    if (finish && large)
      label = (m.nba() ? t("最后两分钟", "Final 2′") : t("补时", "Added time")) + "  " + label;
    boolean starred = d.favorite(m);
    String comp = m.league.compact(en);
    float minName = s.measure(comp, large ? 23 : 20, true);
    float budget = w - pad * 2 - 58 - ((large || live) ? 31 : 0) - (starred ? 26 : 0);
    float limit = Math.min(w * .46f, budget - s.measure(m.league.tile(en), 20, true) - 8);
    int phaseSize = large ? 26 : 23;
    if (en && !m.live() && m.start > 0) {
      // A local day change can turn "Today" into "Tomorrow" on the same fixture.
      float withName = Math.min(limit, budget - minName - 1);
      float inset = large ? 4 : 0;
      if (s.measure(label, 20, true) + inset > withName) {
        String dated = Dates.shortDate(m.start, true) + "  " + phase(m, false);
        if (s.measure(dated, 20, true) < s.measure(label, 20, true)) label = dated;
      }
      if (s.measure(label, 20, true) + inset <= withName) limit = withName;
    }
    float phaseW = Math.min(limit, s.measure(label, phaseSize, true) + 4);
    float available = budget - phaseW;
    if (minName > available) comp = m.league.tile(en);
    if (active && !large) new BoardEffects(s, d, now).restore(m, x + 24, y + h - 12, w - 48);
    favoriteMark(m, x + pad + 55, top, 12);
    if (starred) {
      left(comp, x + pad + 78, top, available, 23, muted);
    } else left(comp, x + pad + 48, top, available, large ? 26 : 23, muted);
    if (finish)
      s.border(x + w - pad - phaseW - 44, top - 24, phaseW + 57, 48, 24, 2, alpha(red, 191));
    if (live) s.liveEmphasis(active);
    if (large || live)
      caption(
          d.video.verified(m, now)
              ? Icon.WATCH
              : d.video.checking(m, now) ? Icon.LOADING : statusIcon(m),
          label,
          x + w - pad,
          top,
          phaseW + 32,
          large ? 26 : 23,
          live ? red : muted,
          RIGHT,
          true,
          false);
    else right(label, x + w - pad, top, phaseW, 23, muted);
    s.liveEmphasis(true);
    if (large && m.live()) stamp(m, x + w - pad, y + h - 26);
    float size = large ? 68 : 49;
    float firstY = y + (large ? 147 : 106);
    float font = large ? 53 : 38;
    LiveMoments.Change pulse = large ? d.moments.recent(m, now) : null;
    float scoreW =
        m.scored()
            ? Math.min(
                    w * .216f,
                    Math.max(
                        s.measure(String.valueOf(m.home.score), font, true),
                        s.measure(String.valueOf(m.away.score), font, true)))
                + 14
            : 0;
    float room =
        w
            - pad * 2
            - size
            - 18
            - scoreW
            - (pulse != null && (pulse.delta(0) != 0 || pulse.delta(1) != 0) ? 64 : 0);
    CardNames.draw(s, m, en, large, x + pad + size + 17, firstY, room, ink, d.browse.large);
    for (int k = 0; k < 2; k++) {
      Match.Team team = m.teamAt(k);
      float cy = firstY + k * (large ? 91 : 68);
      CrestBadges.game(this, m, k, active, x + pad + size / 2, cy, size + 14, size);
      String score = m.scored() ? String.valueOf(team.score) : "";
      right(
          score,
          x + w - pad,
          cy,
          scoreW,
          large ? 53 : 38,
          team.score < m.teamAt(1 - k).score ? muted : ink);
    }
  }

  void noGames(float x, float y) {
    if (d.filteredEmpty()) {
      empty(Icon.FILTER,
          d.home.count() == 0
              ? t("尚未选择首页赛事", "No competitions selected")
              : t("所选赛事暂无比赛", "No games in your selection"),
          d.home.count() > 0
              ? t("右键 · 全部赛程", "Right · Full schedule")
              : t("确定 · 选择赛事", "OK · Choose competitions"),
          x,
          y,
          1200);
      if (!d.navigation)
        pill(x, y + 174, 380, 72, Icon.GRID, t("调整首页赛事", "Edit competitions"), true, true);
      return;
    }
    League league = d.page == SCHEDULE && d.filter > 0 ? League.ALL.get(d.filter - 1) : null;
    boolean waiting = league == null ? updatePending() : d.boards.pending(league);
    boolean failed = league == null ? updateFailed() : d.boards.failed(league);
    if (d.page == SCHEDULE && d.timeline.period != null) {
      waiting = d.timeline.pending > 0 || d.timeline.received == 0 && d.timeline.failed == 0;
      failed = d.timeline.failed > 0;
    }
    if (d.page == SCHEDULE && d.timeline.followingOnly && !waiting && !failed) {
      empty(Icon.STAR,
          t("这段时间没有关注的比赛", "No followed games in this period"),
          t("在筛选中关闭只看关注", "Turn off Only following in Filter"),
          x,
          y,
          1080);
      return;
    }
    if (d.page == SCHEDULE && d.timeline.archiveYear() > 0) {
      String year = BracketSeason.label(league, d.timeline.archiveYear());
      String open = t("查看 " + year + " 各轮赛果", "View " + year + " results by round");
      empty(Icon.CALENDAR,
          t("当前日期暂无开球记录", "No timed games for these dates"),
          d.timeline.bar >= 0
              ? t("向下选择赛事，再按确认", "Down to competition, then OK")
              : t("确定 · ", "OK · ") + open,
          x,
          y,
          1080);
      return;
    }
    Match adjacent = d.page == SCHEDULE ? d.timeline.nearby() : null;
    empty(waiting ? Icon.LOADING : failed ? Icon.WARNING : Icon.CALENDAR,
        waiting
            ? t("正在读取赛程", "Loading games")
            : failed ? t("更新失败", "Update failed") : t("暂无比赛", "No games available"),
        waiting
            ? ""
            : adjacent != null
                ? t("确定 · 跳至 ", "OK · Go to ") + Dates.full(adjacent.start, en)
                : !failed && d.page == SCHEDULE
                    ? t("切换日期或赛事", "Try another date or competition")
                    : failed ? t("确定 · 重试", "OK · Retry") : t("确定 · 查看赛程", "OK · View schedule"),
        x,
        y,
        990);
  }

  void wall() {
    List<Match> list = d.list();
    int count = d.page == FOLLOWING ? 6 : d.library.capacity();
    int sel = d.selected(list), start = sel / count * count;
    heading(
        d.page == FOLLOWING ? Icon.STARRED : Icon.GRID,
        d.page == FOLLOWING ? t("关注", "Following") : mode(1),
        88,
        211,
        1260,
        48,
        ink);
    if (d.page == FOLLOWING) {
      control(706, 176, 324, 66, 33, false);
      centered(Icon.HISTORY, t("我错过了什么", "Catch up"), 868, 209, 294, 26, ink);
      control(1050, 176, 306, 66, 33, false);
      centered(Icon.PEOPLE, t("管理关注", "Manage follows"), 1203, 209, 284, 26, ink);
      control(1376, 176, 260, 66, 33, false);
      centered(Icon.BELL, t("比赛提醒", "Game alerts"), 1506, 209, 235, 26, ink);
    }
    if (list.isEmpty() && d.page == FOLLOWING) {
      boolean known = !d.library.following.isEmpty();
      String next = known ? nextFollow() : "";
      boolean pending = next == null && d.boards.pending();
      String names = known ? d.library.following.values().iterator().next().name(en)
          + "   ·   " + d.library.following.size() + t(" 项关注", " followed")
          : t("暂无关注比赛", "No games from followed teams");
      String sub = !known
          ? t("在比赛详情页点亮星标，或在上方管理关注", "Star a game in details or manage your follows above.")
          : next == null ? t("暂无赛程", "No scheduled games") : next;
      empty(pending ? Icon.LOADING : Icon.STARRED,
          pending ? t("正在更新赛程", "Schedule updating") : names,
          pending ? names : sub, 960, 510, 1400);
      pill(
          FOLLOW_X + FOLLOW_W / 2,
          FOLLOW_Y + FOLLOW_H / 2,
          FOLLOW_W, FOLLOW_H,
          known ? Icon.STARRED : Icon.SEARCH,
          FocusLabels.emptyFollowing(d),
          !d.navigation,
          !d.navigation);
    } else if (list.isEmpty()) noGames(960, 510);
    else
      right(
          (start / count + 1) + "   /   " + ((list.size() + count - 1) / count),
          1828,
          216,
          320,
          28,
          muted);
    BoardEffects fx = new BoardEffects(s, d, now);
    for (int i = start; i < Math.min(list.size(), start + count); i++) {
      if (count == 3 && fx.exchange(list, start, i - start)) continue;
      WallLayout box = new WallLayout(count, i - start);
      boolean active = !d.navigation && sel == i;
      if (box.height == 671) featureCard(list.get(i), box.x, box.y, box.width, active);
      else card(list.get(i), box.x, box.y, box.width, box.height, active, true);
      Match m = list.get(i);
      if (active) new GuideCues(this).wall(m, box);
      fx.corner(m, box);
      fx.delta(m, box, active);
      if (active) fx.restore(m, box.x + 40, box.y + box.height - 12, box.width - 80);
    }
    if (d.navigation) {
      footer(syncIcon(d.current()), sync(d.current()));
    } else if (list.isEmpty()) {
      footer(
          syncIcon(null),
          sync(null),
          hint(Icon.UP, "更多选项", "More options"),
          d.page == FOLLOWING
              ? d.library.following.isEmpty()
                  ? hint(Icon.OK, "搜索", "Search")
                  : hint(Icon.OK, "管理关注", "Manage follows")
              : d.filteredEmpty() ? hint(Icon.OK, "筛选", "Filter") : updatePending() ? null : updateFailed() ? hint(Icon.OK, "重试", "Retry") : hint(Icon.OK, "赛程", "Schedule"));
    } else {
      footer(
          syncIcon(d.current()),
          sync(d.current()),
          hint(Icon.DPAD, "选择比赛", "Select game"),
          count == 3 && sel % 3 > 0
              ? hint(Icon.OK, "详情或交换主画面", "Details / swap")
              : hint(Icon.OK, "比赛详情", "Game details"),
          d.cursor.deepWall() ? hint(Icon.RETURN, "回到顶栏", "Tabs") : null);
    }
  }

  private void stamp(Match m, float x, float y) {
    long at = d.boards.fetched(m.league);
    if (at <= 0 || !d.boards.stale(m, now)) return;
    long lag = (now - at) / 60000;
    caption(
        Icon.CLOCK,
        lag < 1 ? t("延迟 <1 分钟", "<1 min late") : lag + t(" 分钟前", " min ago"),
        x,
        y,
        205,
        21,
        orange,
        RIGHT,
        true,
        false);
  }

  private void featureCard(Match game, float x, float y, float w, boolean active) {
    panelBox(x, y, w, 671, 34);
    if (active) s.box(x + 2, y + 2, w - 4, 667, 32, alpha(blue, 22));
    for (int i = 0; i < 2; i++)
      s.box(x + 11, y + 182 + i * 217, 6, 120, 3, GameChart.team(this, game, i));
    if (active) ring(x, y, w, 671, 34);
    league(game, x + 65, y + 64, 55);
    boolean finish = GameClock.late(game) && !d.boards.stale(game, now);
    left(game.league.label(en), x + 112, y + 64, w - (finish ? 510 : 425), 31, ink);
    if (finish) s.border(x + w - 411, y + 33, 387, 62, 31, 2, alpha(red, 192));
    s.liveEmphasis(active);
    caption(
        statusIcon(game),
        (finish ? (game.nba() ? t("最后两分钟  ", "Final 2′  ") : t("补时  ", "Added time  ")) : "")
            + phase(game, true),
        x + w - 42,
        y + 64,
        finish ? 352 : 305,
        28,
        game.live() && !d.boards.stale(game, now) ? red : muted,
        RIGHT,
        true,
        false);
    s.liveEmphasis(true);
    for (int i = 0; i < 2; i++) {
      Match.Team team = game.teamAt(i);
      float cy = y + 242 + i * 217;
      CrestBadges.game(this, game, i, active, x + 112, cy, 174, 136);
      LiveMoments.Change pulse = d.moments.recent(game, now);
      playerLabel(
          team.name(en),
          x + 220,
          cy,
          w - 453 - (pulse != null && pulse.delta(i) != 0 ? 64 : 0),
          44,
          LEFT);
      right(game.scored() ? "" + team.score : "–", x + w - 44, cy, 174, 86, ink);
    }
    if (game.live()) stamp(game, x + w - 42, y + 633);
    String notes = game.context.seriesLabel(game, en);
    mid(
        notes.isEmpty()
            ? Dates.kickoff(game.start, now, en)
                + (game.venue.isEmpty() ? "" : "   ·   " + game.venue)
            : notes,
        x + w / 2,
        y + 597,
        w - 84,
        28,
        muted);
  }

  void schedule() {
    List<Match> list = d.list();
    int sel = d.selected(list), start = sel / 6 * 6;
    CompetitionRail rail = new CompetitionRail(s, d, now);
    rail.timeBar();
    rail.draw(d.filterFocus && d.timeline.bar < 0);

    if (!list.isEmpty())
      right((start / 6 + 1) + "   /   " + ((list.size() + 5) / 6), 1828, 208, 128, 24, muted);
    if (list.isEmpty()) noGames(1160, 520);
    int here =
        d.timeline.period != null && d.timeline.period.contains(now)
            ? GameTimeline.boundary(list, now)
            : -1;
    GuideCues guide = new GuideCues(this);
    guide.schedule(list, start, sel, here);
    if (guide.folding()) s.clip(479, 255, 1370, 715);
    for (int i = start; i < Math.min(list.size(), start + 6); i++) {
      Match m = list.get(i);
      float y = guide.position(i);
      mapRow(495, y, 1337, 103, 23, false);
      boolean hot = i == sel && !d.filterFocus && !d.navigation && d.timeline.bar < 0;
      if (hot) {
        ring(495, y, 1337, 103, 23);
        new BoardEffects(s, d, now).restore(m, 528, y + 94, 1270);
      }
      if (i == here || here == i + 1 && (here == list.size() || here == start + 6)) {
        float line = i == here ? y - 6 : y + 109;
        guide.boundary(line);
      }
      Match after = d.timeline.moved(m);
      boolean all = d.filter == 0;
      float teamWidth = 325;
      if (all) left(m.league.compact(en), 521, y + 34, 175, 23, muted);
      if (d.timeline.period != null
          && d.timeline.period.unit == GamePeriod.Unit.DAY
          && m.state != Match.State.PRE) {
        String time = Dates.format(m.start, "HH:mm");
        if (all) left(time, 521, y + 69, 175, 23, blue);
        else heading(Icon.CLOCK, time, 521, y + 52, 175, 27, blue);
      } else if (i == start
          || !Dates.format(m.start, "yyyyMMdd")
              .equals(Dates.format(list.get(i - 1).start, "yyyyMMdd"))) {
        String date = Dates.relative(m.start, now, en);
        float x = all ? 521 : 510;
        float minimum = s.measure(date, 20, true) + (all ? 2 : 34);
        float width = Math.min(224, Math.max(all ? 180 : 190, minimum));
        if (i == start)
          new BoardEffects(s, d, now)
              .date(
                  "schedule/" + d.filter + "/" + en,
                  date,
                  x,
                  y + (all ? 69 : 52),
                  width,
                  all ? 22 : 23,
                  !all);
        else if (all) left(date, x, y + 69, width, 22, blue);
        else heading(Icon.CALENDAR, date, x, y + 52, width, 23, blue);
        teamWidth = Math.min(teamWidth, 1032 - x - width - 10);
      } else s.line(546, y + (all ? 60 : 30), 546, y + (all ? 78 : 74), 2, soft);
      teamLabel(m.teamAt(0).name(en), 1032, y + 52, teamWidth, 29, RIGHT, ink);
      CrestBadges.game(this, m, 0, hot, 1080, y + 52, 72, 60);
      String center = after != null ? Dates.format(after.start, "MM/dd HH:mm")
          : m.state == Match.State.PRE ? Dates.format(m.start, "HH:mm") : m.displayScore();
      mid(center, 1220, y + 36, 195, 37, ink);
      if (!(hot && after == null && guide.clock(m, y + 75))) centered(
          after != null
              ? Icon.CALENDAR
              : d.video.verified(m, now)
                  ? Icon.WATCH
                  : d.video.checking(m, now) ? Icon.LOADING : statusIcon(m),
          after != null ? t("改期至 · 确认跳转", "Moved · OK") : phaseLabel(m),
          1220,
          y + 75,
          195,
          21,
          m.live() ? red : muted);
      CrestBadges.game(this, m, 1, hot, 1361, y + 52, 72, 60);
      teamLabel(m.teamAt(1).name(en), 1410, y + 52, 336, 29, ink);
      favoriteMark(m, 1785, y + 52, 16);
      if (!d.favorite(m)) arrow(1785, y + 52, 1, .83f, muted);
    }
    guide.simultaneous(list);
    if (guide.folding()) s.restoreClip();
    if (d.timeline.bar >= 0) rail.hints();
    else if (d.filterFocus)
      footer(
          Icon.CLOCK,
          t("当地时间", "Local time"),
          hint(Icon.UPDOWN, "选赛事", "League"),
          hint(Icon.LEFT, "分类", "Groups"),
          BoardCursor.scheduleFailed(d) ? hint(Icon.OK, "重试", "Retry") : null,
          !list.isEmpty() ? hint(Icon.RIGHT, "选比赛", "Games") : null,
          hint(Icon.RETURN, "页签", "Tabs"));
    else
      footer(
          Icon.CLOCK,
          t("当地时间", "Local time"),
          hint(Icon.UPDOWN, "选比赛", "Game"),
          hint(Icon.LEFT, "赛事", "Competitions"),
          hint(Icon.RIGHT, "比赛工具", "Game tools"),
          hint(Icon.OK, "详情", "Details"));
  }

  private String nextFollow() {
    Match next = null;
    for (Match m : d.boards.games())
      if (m.start > now && d.library.match(m) && (next == null || next.start > m.start)) next = m;
    return next == null
        ? null
        : Dates.kickoff(next.start, now, en) + "    "
            + next.teamAt(0).name(en) + " – " + next.teamAt(1).name(en);
  }
}
