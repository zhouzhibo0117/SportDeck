package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

/** Match collections share one set of card layouts and empty states. */
final class MatchCards extends Painter {
  MatchCards(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void rail() {
    List<Match> list = d.others();
    if (list.isEmpty()) {
      left(t("暂无其他比赛", "No other games"), 88, 780, 1200, 30, muted);
      return;
    }
    int sel = d.railIndex(list), start = sel / 4 * 4;
    heading(Icon.GRID, t("更多赛事", "More Games"), 88, 736, 880, 36, ink);
    right((start / 4 + 1) + "  /  " + ((list.size() + 3) / 4), 1829, 736, 190, 25, muted);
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
    if (d.glass()) {
      int team = blend(card, m.home.color, .085f);
      s.tint(x + 1, y + 1, w - 2, h - 2, 28, team, card);
    }

    if (active) ring(x, y, w, h, 29);
    league(m, x + pad + 16, top, large ? 41 : 34);
    boolean live = m.live() && !d.boards.stale(m, now);
    String label =
        m.live() || m.state == Match.State.PRE
            ? phase(m, true)
            : Dates.format(m.start, "MM/dd") + "  " + phase(m, false);
    float phaseW = Math.min(w * .46f, s.measure(label, large ? 26 : 23, true) + 4);
    float leagueW = w - pad * 2 - phaseW - 64 - ((large || live) ? 31 : 0);
    String comp = m.league.compact(en);
    if (en && !large && m.league == League.PREMIER) comp = "Premier L.";
    if (en && !large && m.league == League.WORLD) comp = "World Cup";
    if (en && !large && d.favorite(m)) {
      if (m.league == League.PREMIER) comp = "EPL";
      if (m.league == League.BUNDESLIGA) comp = "Bund.";
    }
    if (d.favorite(m)) {
      star(x + pad + 55, top, 12, true, orange);
      left(comp, x + pad + 78, top, leagueW - 26, 23, muted);
    } else left(comp, x + pad + 48, top, leagueW + 3, large ? 26 : 23, muted);
    if (large || live)
      caption(
          statusIcon(m),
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
    if (large && m.live()) stamp(m, x + w - pad, y + h - 26);
    for (int k = 0; k < 2; k++) {
      Match.Team team = m.team(k);
      float size = large ? 68 : 49, cy = y + (large ? 147 : 106) + k * (large ? 91 : 68);
      badge(team, x + pad + size / 2, cy, size);
      String score = m.scored() ? String.valueOf(team.score) : "";
      float scoreW =
          score.isEmpty() ? 0 : (Math.min(w * .216f, s.measure(score, large ? 53 : 38, true)) + 14);
      float nameWidth = w - pad * 2 - size - 18 - scoreW;
      String labelName = team.name(en);
      if (en
          && team.shortEn.length() < labelName.length()
          && s.measure(labelName, large ? 30 : 26, true) > nameWidth) labelName = team.shortEn;
      left(labelName, x + pad + size + 17, cy, nameWidth, large ? 38 : 31, ink);
      right(
          score,
          x + w - pad,
          cy,
          scoreW,
          large ? 53 : 38,
          team.score < m.team(1 - k).score ? muted : ink);
    }
  }

  void noGames(float x, float y) {
    if (d.filteredEmpty()) {
      empty(
          d.home.count() == 0
              ? t("尚未选择首页赛事", "No competitions selected")
              : t("所选赛事暂无比赛", "No games in your selection"),
          t("按确认键调整首页赛事", "Press OK to edit home competitions"),
          x,
          y,
          1200);
      if (!d.navigation)
        pill(x, y + 174, 380, 72, Icon.GRID, t("调整首页赛事", "Edit competitions"), true, true);
      return;
    }
    boolean waiting = updatePending();
    empty(
        waiting
            ? t("正在读取赛程", "Loading games")
            : updateFailed() ? t("暂时无法更新", "Update unavailable") : t("暂无比赛", "No games available"),
        waiting
            ? t("正在连接赛事数据源", "Connecting to the score provider")
            : t("按确认键重试", "Press OK to retry"),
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
      control(1050, 176, 306, 66, 33, false);
      centered(Icon.PEOPLE, t("管理关注", "Manage follows"), 1203, 209, 284, 26, ink);
      control(1376, 176, 260, 66, 33, false);
      centered(Icon.BELL, t("比赛提醒", "Game alerts"), 1506, 209, 235, 26, ink);
    }
    if (list.isEmpty() && d.page == FOLLOWING)
      empty(
          t("暂无可显示的关注比赛", "No followed games in this slate"),
          t("在比赛详情页点亮星标，或在上方管理关注", "Star a game in details or manage your follows above."),
          960,
          510,
          1400);
    else if (list.isEmpty()) noGames(960, 510);
    else
      right(
          (start / count + 1) + "   /   " + ((list.size() + count - 1) / count),
          1828,
          216,
          320,
          28,
          muted);
    if (count < 6) {
      for (int i = start; i < Math.min(list.size(), start + count); i++) {
        int slot = i - start;
        boolean main = count == 2 || slot == 0;
        float x = count == 2 ? 88 + slot * 887 : slot == 0 ? 88 : 1169;
        float y = count == 2 || slot < 2 ? 279 : 629;
        float width = count == 2 ? 856 : main ? 1050 : 662;
        if (main) featureCard(list.get(i), x, y, width, !d.navigation && sel == i);
        else card(list.get(i), x, y, width, 321, !d.navigation && sel == i, true);
      }
    } else
      for (int i = start; i < Math.min(list.size(), start + 6); i++)
        card(
            list.get(i),
            88 + i % 3 * 591,
            279 + (i - start) / 3 * 350,
            562,
            321,
            !d.navigation && sel == i,
            true);
    if (d.navigation) {
      footer(
          syncIcon(d.current()),
          sync(d.current()),
          hint(Icon.DPAD, "移动", "Move"),
          hint(Icon.OK, "打开", "Open"));
    } else if (list.isEmpty()) {
      footer(
          syncIcon(null),
          sync(null),
          hint(Icon.UP, "更多选项", "More options"),
          d.page == FOLLOWING
              ? hint(Icon.OK, "返回赛场", "Home")
              : d.filteredEmpty() ? hint(Icon.OK, "筛选", "Filter") : hint(Icon.OK, "重试", "Retry"));
    } else {
      footer(
          syncIcon(d.current()),
          sync(d.current()),
          hint(Icon.DPAD, "选择比赛", "Select game"),
          hint(Icon.OK, "比赛详情", "Game details"));
    }
  }

  private void stamp(Match m, float x, float y) {
    long at = d.boards.fetched(m.league);
    if (at > 0)
      caption(
          Icon.SYNC,
          Dates.format(at, "HH:mm:ss"),
          x,
          y,
          186,
          20,
          d.boards.stale(m, now) ? orange : muted,
          RIGHT,
          true,
          false);
  }

  private void featureCard(Match game, float x, float y, float w, boolean active) {
    panelBox(x, y, w, 671, 34);
    if (d.glass())
      s.tint(
          x + 1,
          y + 1,
          w - 2,
          669,
          33,
          blend(card, game.home.color, .19f),
          blend(card, game.away.color, .07f));
    if (active) ring(x, y, w, 671, 34);
    league(game, x + 65, y + 64, 55);
    left(game.league.label(en), x + 112, y + 64, w - 425, 31, ink);
    right(
        phase(game, true),
        x + w - 42,
        y + 64,
        305,
        28,
        game.live() && !d.boards.stale(game, now) ? red : muted);
    for (int i = 0; i < 2; i++) {
      Match.Team team = game.team(i);
      float cy = y + 242 + i * 217;
      badge(team, x + 112, cy, 136);
      playerLabel(team.name(en), x + 220, cy, w - 453, 44, LEFT);
      right(game.scored() ? "" + team.score : "–", x + w - 44, cy, 174, 86, ink);
    }
    if (game.live()) stamp(game, x + w - 42, y + 633);
    String notes = game.context.seriesLabel(game, en);
    mid(
        notes.isEmpty()
            ? Dates.format(game.start, "MM/dd  HH:mm")
                + "   ·   "
                + (en ? game.venue : game.venueZh)
            : notes,
        x + w / 2,
        y + 597,
        w - 84,
        28,
        muted);
  }

  void schedule(String area) {
    List<Match> list = d.list();
    int sel = d.selected(list), start = sel / 6 * 6;
    heading(Icon.CALENDAR, t("赛事日程", "Schedule"), 88, 208, 1080, 47, ink);
    if (!area.isEmpty()) heading(Icon.LOCATION, area, 504, 208, 890, 28, muted);
    if (!list.isEmpty())
      right((start / 6 + 1) + "   /   " + ((list.size() + 5) / 6), 1828, 208, 260, 27, muted);
    int begin = leagueWindow(d.filter, League.ALL.size() + 1, 9, 268, 9 * 77);
    for (int i = begin; i < begin + 9; i++) {
      League l = i == 0 ? null : League.ALL.get(i - 1);
      float y = 268 + (i - begin) * 77;
      if (i > begin && (i == 1 || l.startsGroup()))
        s.line(102, y - 5, 435, y - 5, 1.5f, alpha(muted, 48));
      if (d.filter == i) s.box(88, y, 369, 67, 19, soft);
      if (d.filter == i && d.filterFocus && !d.navigation) ring(88, y, 369, 67, 19);
      Match sample = l == null || d.boards.games(l).isEmpty() ? null : d.boards.games(l).get(0);
      if (sample != null) league(sample, 123, y + 33, 39);
      else
        (i == 0 ? Icon.GRID : l.basketball() ? Icon.BASKETBALL : Icon.BALL)
            .draw(s, 123, y + 33, 35, muted);
      left(
          i == 0 ? t("全部赛事", "All Games") : l.label(en),
          160,
          y + 33,
          275,
          27,
          l != null && d.boards.failed(l) ? red : ink);
    }
    if (list.isEmpty()) noGames(1160, 520);
    for (int i = start; i < Math.min(list.size(), start + 6); i++) {
      Match m = list.get(i);
      float y = 269 + (i - start) * 116;
      mapRow(495, y, 1337, 103, 23, false);
      if (i == sel && !d.filterFocus && !d.navigation) ring(495, y, 1337, 103, 23);
      left(m.league.compact(en), 521, y + 34, 175, 23, muted);
      heading(Icon.CALENDAR, Dates.format(m.start, "MM/dd"), 521, y + 69, 156, 22, muted);
      right(m.home.name(en), 1032, y + 52, 325, 29, ink);
      badge(m.home, 1080, y + 52, 60);
      mid(
          m.state == Match.State.PRE ? Dates.format(m.start, "HH:mm") : m.score(),
          1220,
          y + 36,
          195,
          37,
          ink);
      centered(statusIcon(m), phaseLabel(m), 1220, y + 75, 195, 21, m.live() ? red : muted);
      badge(m.away, 1361, y + 52, 60);
      left(m.away.name(en), 1410, y + 52, 336, 29, ink);
      if (d.favorite(m)) star(1785, y + 52, 16, true, orange);
      else arrow(1785, y + 52, 1, .83f, muted);
    }
    footer(
        syncIcon(d.current()) == Icon.WARNING ? Icon.WARNING : Icon.CLOCK,
        t("当地时间   ·   ", "Local time   ·   ") + sync(d.current()),
        hint(Icon.UPDOWN, "选择", "Select"),
        hint(Icon.LEFTRIGHT, "切换栏目", "Columns"),
        hint(Icon.OK, "查看", "Open"));
  }
}
