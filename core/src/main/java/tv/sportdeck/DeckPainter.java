package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

/** Home, multiview, schedule and preferences. No image is requested outside the visible scene. */
public final class DeckPainter extends Painter {
  public DeckPainter(Surface s, Deck d, long now) {
    this(s, d, now, false);
  }

  private final boolean separateProgress;

  public DeckPainter(Surface s, Deck d, long now, boolean separateProgress) {
    super(s, d, now);
    this.separateProgress = separateProgress;
  }

  public void draw() {
    s.beginFrame();
    Match main = d.hero();
    boolean photo =
        d.studio.screen == null
            && d.directory.current == null
            && d.page == HOME
            && d.mode != 1
            && main != null;
    if (photo) {
      if (s.beginStadium(main, dark)) {
        stadium(main);
        s.endStadium();
      }
      s.box(0, 816, 1920, 264, 0, bg);
    } else s.box(0, 0, 1920, 1080, 0, bg);
    if (d.studio.screen != null) new StudioPainter(s, d, now).draw();
    else if (d.directory.current != null) new DirectoryPainter(s, d, now).draw();
    else if (d.page == DETAIL) new DetailPainter(s, d, now).draw(d.current());
    else {
      header(photo);
      s.beginContent();
      if (d.page == HISTORY || d.page == RANKINGS) new BrowsePainter(s, d, now).draw();
      else if (d.page == SETTINGS) settings();
      else if (d.page == SCHEDULE) schedule();
      else if (d.page == FOLLOWING || d.mode == 1) wall();
      else if (main != null) hero(main);
      else noGames(960, 515);
    }
    if (d.toastUntil > now) {
      s.box(642, 918, 636, 78, 39, ink);
      mid(d.toast, 960, 957, 588, 29, bg);
    }
    s.endContent();
  }

  private void brand() {
    float[] mark = {13, 4, 56, 4, 45, 15, 19, 15, 13, 21, 1, 21};
    float[] lower = {
      16, 18, 56, 18, 62, 20, 65, 25, 63, 31, 49, 46, 5, 46, 16, 35, 43, 35, 48, 30, 15, 30, 10, 27,
      9, 23
    };
    float[] dash = {54, 15, 65, 4, 60, 4, 49, 15};
    for (float[] a : new float[][] {mark, lower, dash}) {
      for (int i = 0; i < a.length; i += 2) {
        a[i] += 88;
        a[i + 1] += 64;
      }
      s.polygon(a, a == dash ? 0xffff375e : ink);
    }
    left("SportDeck", 161, 88, 255, 43, ink);
  }

  private static final String[] NAV_ZH = {"赛场", "赛程", "历史", "排行", "关注", "中心", "设置"};
  private static final String[] NAV_EN = {
    "Home", "Schedule", "Results", "Rankings", "Following", "Center", "Settings"
  };
  private static final Icon[] NAV = {
    Icon.ARENA, Icon.CALENDAR, Icon.HISTORY, Icon.PODIUM, Icon.STAR, Icon.CENTER_HUB
  };

  static String focusLabel(Deck d) {
    if (d.studio.screen != null) return d.studio.focus();
    if (d.directory.current != null) return d.directory.current.focus(d);
    if (d.pick >= 0 && d.page == RANKINGS && d.browse.page < d.browse.pages()) {
      List<Rankings.Row> rows = d.browse.ranking.pages.get(d.browse.page).rows;
      if (d.pick < rows.size()) {
        Rankings.Row r = rows.get(d.pick);
        return d.pickTeam || r.athlete == null ? r.team.name(d.english) : r.player;
      }
    }
    if (d.page == SETTINGS && d.home.open()) return d.home.focus(d);
    if (d.page == SETTINGS && d.row == 1)
      return d.tr("首页赛事", "Home competitions") + "  " + d.home.count();
    if (d.navigation) return (d.english ? NAV_EN : NAV_ZH)[d.nav];
    if (d.filteredEmpty()) return d.tr("调整首页赛事", "Edit home competitions");
    if (d.page == DETAIL) {
      Match.Detail detail = d.boards.details(d.current());
      if (!d.tools && detail != null) {
        if (d.profiles && detail.player(d.playerSide, d.extra) != null)
          return detail.player(d.playerSide, d.extra).en;
        if (d.pick >= 0) {
          List<Match.Player> rows =
              d.tab == 1
                  ? detail.sides[d.playerSide].starters
                  : BoxScore.visible(detail, d.extra % BoxScore.pages(detail));
          if (d.pick < rows.size()) return rows.get(d.pick).en;
        }
      }
      if (!d.tools) return tabLabel(d, d.tab);
      if (d.col == 1 || d.col == 2) return d.current().team(d.col - 1).name(d.english);
      if (d.col == Deck.WATCH_TOOL) return d.tr("看直播", "Watch live");
      if (d.col == 0) return d.tr("返回", "Back");
      if (d.col == 4) return d.tr("比赛中心", "Match center");
    } else if (d.page == HOME && d.mode != 1 && !d.inRail()) {
      if (d.action == Deck.WATCH) return d.tr("看直播", "Watch live");
      if (d.action == 0) return d.tr("比赛详情", "Game details");
      if (d.action == 2)
        return d.paused ? d.tr("继续轮播", "Resume rotation") : d.tr("暂停轮播", "Pause rotation");
    } else if (d.page == RANKINGS || d.page == HISTORY) {
      Browse b = d.browse;
      return b.league.label(d.english)
          + (d.page == RANKINGS ? "  " + b.metric().title(d.english, b.league) : "");
    } else if (d.page == SCHEDULE && d.filterFocus) {
      return d.filter == 0
          ? d.tr("全部赛事", "All Games")
          : League.ALL.get(d.filter - 1).label(d.english);
    } else return "";
    return d.favorite(d.current()) ? d.tr("取消关注", "Unfollow") : d.tr("关注比赛", "Follow game");
  }

  private float navWidth() {
    return en ? 1068 : 914;
  }

  private void header(boolean over) {
    brand();
    float width = navWidth(), step = (width - 12) / Deck.SECTIONS.size();
    control(960 - width / 2, 50, width, 78, 39, over);
    String[] names = en ? NAV_EN : NAV_ZH;
    for (int i = 0; i < NAV.length; i++) {
      float x = 960 + (i - (NAV.length - 1) / 2f) * step;
      boolean chosen = d.page == Deck.SECTIONS.get(i);
      if (chosen) s.box(x - step / 2, 56, step, 66, 33, ink);
      caption(
          chosen && i == 4 ? Icon.STARRED : NAV[i],
          names[i],
          x,
          89,
          step - 15,
          27,
          chosen ? bg : ink,
          CENTER,
          true,
          d.navigation);
    }
    Match m = over ? d.hero() : null;
    String state = sync(m);
    boolean browse = d.page == HISTORY || d.page == RANKINGS;
    boolean stale =
        browse ? d.browse.failed > 0 : updateFailed() || m != null && d.boards.stale(m, now);
    // The right cluster keeps the time at a fixed position in either language.
    if (!state.isEmpty()) {
      int syncX = en ? 1632 : 1590;
      float widthLeft = syncX - (960 + width / 2) - (en ? 10 : 18);
      int color = stale ? red : muted;
      Icon mark = stale ? Icon.WARNING : Icon.SYNC;
      int pos = state.indexOf("  ");
      if (pos > 0) {
        caption(
            mark,
            state.substring(0, pos),
            syncX,
            71,
            widthLeft,
            en ? 18 : 20,
            color,
            RIGHT,
            true,
            false);
        text(state.substring(pos).trim(), syncX, 101, widthLeft, 20, false, RIGHT, color);
      } else caption(mark, state, syncX, 89, widthLeft, en ? 18 : 21, color, RIGHT, true, false);
    }
    right(Dates.format(now, "HH:mm"), 1744, 89, en ? 99 : 130, en ? 31 : 35, ink);
    symbol(1798, 89, Icon.GEAR, false, over);
    if (d.navigation) moveNavigationFocus();
  }

  void moveNavigationFocus() {
    if (d.nav == Deck.SECTIONS.size()) ring(1764, 55, 68, 68, 34);
    else {
      float step = (navWidth() - 12) / Deck.SECTIONS.size();
      ring(960 + (d.nav - NAV.length / 2f) * step, 56, step, 66, 33);
    }
  }

  void moveRailFocus(int index) {
    ring(88 + index % 4 * 442, 788, 418, 230, 29);
  }

  private void stadium(Match m) {
    if (!s.image(m.background, 0, 0, 1920, 1035, true, false))
      s.gradient(
          0,
          0,
          1920,
          820,
          true,
          new int[] {blend(bg, m.home.color, .68f), blend(bg, m.away.color, .58f)},
          new float[] {0, 1});

    s.gradient(
        0,
        0,
        1920,
        825,
        true,
        new int[] {alpha(m.home.color, 70), 0x00000000, alpha(m.away.color, 70)},
        new float[] {0, .5f, 1});
    float[] stops = {0, .20f, .43f, .57f, .73f, 1};
    int[] shades =
        dark ? new int[] {232, 167, 129, 167, 213, 255} : new int[] {247, 195, 155, 197, 230, 255};
    int[] colors = new int[shades.length];
    for (int i = 0; i < shades.length; i++) colors[i] = alpha(bg, shades[i]);
    s.gradient(0, 0, 1920, 816, false, colors, stops);
  }

  private String stat(Match m, Match.Team team) {
    if (m.state == Match.State.PRE)
      return team.record.isEmpty() ? "" : t("赛季战绩  ", "Record  ") + team.record;
    if (!m.scored()) return "";
    String a = value(team, m.nba() ? "fieldGoalPct" : "possessionPct"),
        b = value(team, m.nba() ? "rebounds" : "totalShots");
    if (a.equals("–") && b.equals("–")) return "";
    return (m.nba() ? t("命中率 ", "FG ") : t("控球率 ", "Possession "))
        + a
        + "   ·   "
        + (m.nba() ? t("篮板 ", "REB ") : t("射门 ", "Shots "))
        + b;
  }

  private void hero(Match m) {
    String league = m.league.label(en), venue = en ? m.venue : m.venueZh;
    float w = Math.min(460, s.measure(league, 30, true)),
        v = Math.min(650, s.measure(venue, 28, false));
    float start = 960 - (w + v + (venue.isEmpty() ? 70 : 164)) / 2;
    league(m, start + 25, 206, 49);
    left(league, start + 67, 206, w + 3, 30, ink);
    if (!venue.isEmpty()) {
      s.line(start + w + 96, 193, start + w + 96, 219, 2, alpha(ink, 170));
      caption(Icon.LOCATION, venue, start + w + 118, 206, v + 46, 28, ink, LEFT, false, false);
    }
    for (int i = 0; i < 2; i++) {
      Match.Team team = m.team(i);
      float x = i == 0 ? 410 : 1510;
      badge(team, x, 358, 184);
      mid(team.name(en), x, 500, 522, 45, ink);
      if (!d.auto())
        caption(
            m.scored() ? Icon.INSIGHTS : Icon.PODIUM,
            stat(m, team),
            x,
            563,
            530,
            27,
            ink,
            CENTER,
            false,
            false);
      float side = i == 0 ? 117 : 1803;
      control(side - 32, 355, 64, 64, 32, true);
      arrow(side, 387, i == 0 ? -1 : 1, 1, ink);
    }
    String score = m.state == Match.State.PRE ? Dates.format(m.start, "HH:mm") : m.score();
    mid(score, 960, 347, 570, m.nba() || !m.scored() ? 144 : 188, ink);
    boolean live = m.live() && !d.boards.stale(m, now);
    String status = (live ? "" : Dates.format(m.start, "MM/dd") + "   ") + phaseLabel(m);
    float statusW = Math.min(510, s.measure(status, 27, true) + 84);
    s.box(960 - statusW / 2, 469, statusW, 54, 27, live ? 0xffbe1639 : card);
    centered(statusIcon(m), status, 960, 496, statusW - 34, 27, live ? WHITE : ink);
    float cy = d.auto() ? 644 : 610;
    boolean video = d.watchable(m, now);
    float slot = video ? (en ? 258 : 216) : 0;
    float c = (d.auto() ? 866 : 915) - slot / 2;
    boolean hot = !d.navigation && !d.inRail() && d.action == 0;
    float bw = en ? 324 : 262;
    control(c - bw / 2, cy - 37, bw, 74, 37, true);
    if (hot) {
      s.box(c - bw / 2, cy - 37, bw, 74, 37, ink);
      ring(c - bw / 2, cy - 37, bw, 74, 37);
    }
    caption(
        Icon.PULSE,
        t("比赛详情", "Game Details"),
        c - 13,
        cy,
        bw - 58,
        29,
        hot ? bg : ink,
        CENTER,
        true,
        hot);
    arrow(c + bw / 2 - 32, cy, 1, .78f, hot ? bg : ink);
    if (video) {
      watchButton(
          c + bw / 2 + slot / 2 + 8,
          cy,
          slot - 16,
          !d.navigation && !d.inRail() && d.action == Deck.WATCH);
      c += slot;
    }
    symbol(
        c + bw / 2 + 54,
        cy,
        d.favorite(m) ? Icon.STARRED : Icon.STAR,
        !d.navigation && !d.inRail() && d.action == 1,
        true);
    if (d.auto()) {
      symbol(
          c + bw / 2 + 141,
          cy,
          d.paused ? Icon.PLAY : Icon.PAUSE,
          !d.navigation && d.action == 2,
          true);
      director(m);
    } else rail();
  }

  private String phaseLabel(Match m) {
    if (m.state == Match.State.PRE) return m.status(en);
    return phase(m, false);
  }

  private void director(Match m) {
    List<Match> others = d.others();
    heading(Icon.DIRECTOR, mode(2), 90, 825, 445, 29, muted);
    left(
        d.paused
            ? t("轮播已暂停", "Rotation Paused")
            : t("每 " + d.seconds() + " 秒切换", "Every " + d.seconds() + " Seconds"),
        90,
        894,
        440,
        40,
        ink);
    for (int i = 0; i < 2; i++) mid(stat(m, m.team(i)), 920, 831 + i * 65, 680, 28, ink);
    if (!others.isEmpty()) {
      Match n = d.moments.next(now);
      caption(
          Icon.NEXT,
          n.key.equals(m.key) ? t("留在本场", "Holding") : t("下一场", "Up Next"),
          1830,
          825,
          480,
          26,
          muted,
          RIGHT,
          true,
          false);
      right(n.home.name(en) + "  vs  " + n.away.name(en), 1830, 894, 520, 33, ink);
    }
    s.box(90, 996, 1740, 8, 4, soft);
    if (!separateProgress) s.box(90, 996, (float) (1740 * d.progress(now)), 8, 4, ink);
  }

  private void rail() {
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

  private void noGames(float x, float y) {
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

  private void wall() {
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
    if (list.isEmpty() && d.page == FOLLOWING)
      empty(
          t("暂无可显示的关注比赛", "No followed games in this slate"),
          t("在比赛详情页点亮星标，按确认键返回赛场", "Star a game in details. Press OK to browse games."),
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
    footer(
        sync(d.current()),
        hint(Icon.DPAD, "选择比赛", "Select game"),
        hint(Icon.OK, "比赛详情", "Game details"));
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

  private void schedule() {
    List<Match> list = d.list();
    int sel = d.selected(list), start = sel / 6 * 6;
    heading(Icon.CALENDAR, t("赛事日程", "Schedule"), 88, 208, 1080, 47, ink);
    if (!list.isEmpty())
      right((start / 6 + 1) + "   /   " + ((list.size() + 5) / 6), 1828, 208, 260, 27, muted);
    int begin = leagueWindow(d.filter, League.ALL.size() + 1, 9, 268, 9 * 77);
    for (int i = begin; i < begin + 9; i++) {
      League l = i == 0 ? null : League.ALL.get(i - 1);
      float y = 268 + (i - begin) * 77;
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
      s.box(495, y, 1337, 103, 23, card);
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
        t("当地时间   ·   ", "Local time   ·   ") + sync(d.current()),
        hint(Icon.UPDOWN, "选择", "Select"),
        hint(Icon.LEFTRIGHT, "切换栏目", "Columns"),
        hint(Icon.OK, "查看", "Open"));
  }

  private static final Icon[] SETTING = {
    Icon.TABLE, Icon.LANGUAGE, Icon.CONTRAST, Icon.TIMER, Icon.SPARK, Icon.PHOTO
  };

  private void settings() {
    if (d.home.open()) {
      new HomePickerPainter(s, d, now).draw();
      return;
    }
    heading(Icon.SCREEN, t("首页模式", "Home Layout"), 88, 196, 900, 46, ink);
    for (int i = 0; i < 3; i++) {
      float x = 88 + i * 591;
      s.box(x, 256, 562, 223, 28, card);
      if (d.row == 0 && d.col == i) ring(x, 256, 562, 223, 28);
      s.box(x + 10, 266, 542, 142, 22, blend(bg, blue, .09f));
      if (i == 1)
        for (int cell = 0; cell < 6; cell++) {
          float l = x + 26 + cell % 3 * 173, top = 280 + cell / 3 * 61;
          s.box(l, top, 161, 51, 11, soft);
          disc(l + 24, top + 26, 12, blue);
          disc(l + 136, top + 26, 12, orange);
          mid("–", l + 80, top + 25, 52, 24, ink);
        }
      else {
        Match game = d.hero();
        if (game != null) {
          badge(game.home, x + 126, 332, 82);
          badge(game.away, x + 436, 332, 82);
        }
        mid(
            game == null ? "vs" : game.scored() ? game.score() : Dates.format(game.start, "HH:mm"),
            x + 281,
            332,
            216,
            55,
            ink);
        if (i == 2) {
          s.box(x + 55, 388, 450, 5, 2, muted);
          s.box(x + 55, 388, 164, 5, 2, ink);
        }
      }
      heading(MODES[i], mode(i), x + 29, 443, 430, 30, ink);
      if (d.mode == i) Icon.CHECK.draw(s, x + 508, 443, 31, ink);
    }
    String[] captions = {
      t("单场默认页", "Default Game Tab"),
      t("界面语言", "Language"),
      t("外观", "Appearance"),
      t("导播切换间隔", "Rotation Interval"),
      t("视觉效果", "Visual effects"),
      t("图片缓存", "Image Cache")
    };
    String[][] items = {
      {tab(0), tab(1), tab(2), tab(3), tab(4)},
      {"简体中文", "English"},
      {t("跟随系统", "System"), t("浅色", "Light"), t("深色", "Dark")},
      {t("8 秒", "8 sec"), t("15 秒", "15 sec"), t("30 秒", "30 sec")},
      {t("完整", "Full"), t("减少动态", "Less Motion"), t("简洁高对比", "Solid")},
      {t("清理缓存", "Clear Cache")}
    };
    panelBox(88, 498, 1744, 462, 30);
    heading(Icon.GRID, t("首页赛事", "Home competitions"), 120, 532, 475, 29, ink);
    text(
        d.home.all()
            ? t("全部赛事", "All competitions")
            : d.home.count() + " / " + League.ALL.size() + t(" 项已选", " selected"),
        1511,
        532,
        720,
        25,
        false,
        RIGHT,
        muted);
    pill(1690, 532, 204, 50, Icon.RIGHT, t("选择", "Choose"), false, d.row == 1);
    for (int i = 0; i < 6; i++) {
      float y = 598 + i * 66;
      s.line(119, y - 33, 1800, y - 33, 1.5f, soft);
      heading(SETTING[i], captions[i], 120, y, 475, 29, ink);
      if (i == 5)
        text(
            t("仅按需加载 · 磁盘上限 48 MB", "On demand · 48 MB disk limit"),
            1511,
            y,
            690,
            24,
            false,
            RIGHT,
            muted);
      for (int j = 0; j < items[i].length; j++) {
        float cx = 1690 - (items[i].length - 1 - j) * 226;
        boolean selected = i != 5 && d.choice(i + 2) == j, hot = d.row == i + 2 && d.col == j;
        if (selected || hot) s.box(cx - 102, y - 26, 204, 52, 26, soft);
        if (hot) ring(cx - 102, y - 26, 204, 52, 26);
        if (selected) Icon.CHECK.draw(s, cx - 73, y, 26, ink);
        if (i == 5) {
          centered(Icon.DELETE, items[i][j], cx, y, 187, 25, hot ? ink : muted);
          continue;
        }
        mid(
            items[i][j],
            cx + (selected ? 13 : 0),
            y,
            selected ? 143 : 185,
            26,
            selected || hot ? ink : muted);
      }
    }
    footer(
        t("选择后自动保存", "Changes save automatically"),
        hint(Icon.DPAD, "选择", "Select"),
        hint(Icon.OK, "应用", "Apply"),
        hint(Icon.RETURN, "完成", "Done"));
  }
}
