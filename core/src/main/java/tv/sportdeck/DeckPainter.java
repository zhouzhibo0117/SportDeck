package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;
import static tv.sportdeck.FocusLabels.*;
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
    d.motion.begin(d, now);
    s.beginFrame(d.menu.active());
    boolean center = d.studio.atRoot();
    Match main = center ? d.studio.screen.game : d.hero();
    boolean photo =
        main != null
            && (center
                || (d.studio.screen == null
                    && d.directory.current == null
                    && d.page == HOME
                    && d.mode != 1));
    AtlasPainter map = AtlasPainter.forScreen(s, d, now);
    if (photo) {
      if (s.beginStadium(main, dark)) {
        stadium(main);
        s.endStadium();
      }
      s.box(0, 816, 1920, 264, 0, bg);
    } else if (map != null) {
      if (!s.separateAtlas()) s.map(map);
    } else s.box(0, 0, 1920, 1080, 0, bg);
    if (center) {
      if (photo) {
        s.gradient(
            0,
            0,
            1920,
            622,
            false,
            new int[] {alpha(bg, 0), alpha(bg, dark ? 40 : 68), bg},
            new float[] {0, .53f, 1});
        s.box(0, 622, 1920, 194, 0, bg);
      }
      header(photo);
      s.beginContent();
      new CenterPainter(s, d, now).draw(main);
    } else if (d.studio.screen != null) new StudioPainter(s, d, now).draw(map);
    else if (d.directory.current != null) new DirectoryPainter(s, d, now).draw();
    else if (d.page == DETAIL) new DetailPainter(s, d, now).draw(d.current(), map);
    else {
      header(photo);
      s.beginContent();
      if (d.page == DISCOVER) new DiscoverPainter(s, d, now).draw();
      else if (d.page == RANKINGS && d.data.view == DataHub.AWARDS)
        new AwardsPainter(s, d, now).draw();
      else if (d.page == RANKINGS && d.data.view == DataHub.BOOK)
        new SquadPainter(s, d, now).draw();
      else if (d.page == RANKINGS && d.data.view > DataHub.HUB) new DataPainter(s, d, now).draw();
      else if (d.page == RANKINGS) new BrowsePainter(s, d, now).draw();
      else if (d.page == HOME_FILTER) new HomePickerPainter(s, d, now).draw();
      else if (d.about.isOpen()) new AboutPainter(s, d, now).draw();
      else if (ViewerOptions.active(d.page)) new OptionsPainter(s, d, now).draw();
      else if (d.page == SCHEDULE) new MatchCards(s, d, now).schedule();
      else if (d.page == FOLLOWING || d.mode == 1) new MatchCards(s, d, now).wall();
      else if (main != null) hero(main);
      else new MatchCards(s, d, now).noGames(960, 515);
    }
    if (d.page == SCHEDULE
        && d.studio.screen == null
        && d.timeline.period != null
        && d.timeline.period.unit == GamePeriod.Unit.DAY) new BoardEffects(s, d, now).calendar();
    if (d.toastUntil > now) {
      s.box(642, 918, 636, 78, 39, ink);
      mid(d.toast, 960, 957, 588, 29, bg);
    }
    if (d.menu.active()) new MenuSheet(s, d, now).draw();
    s.endContent();
    d.motion.end();
  }

  private static final Icon[] NAV = {
    Icon.ARENA, Icon.CALENDAR, Icon.SPARK, Icon.INSIGHTS, Icon.STAR
  };

  private float navWidth() {
    return 2 * (960 - d.tabs.x(0)) + 12;
  }

  private void header(boolean over) {
    s.brand(ink, false);
    if (d.tabs.selected() >= 0) {
      control(343, 55, 76, 68, 34, over);
      Icon.UP.draw(s, 363, 89, 21, muted);
      Icon.SEARCH.draw(s, 390, 89, 30, ink);
    }
    boolean center = d.studio.atRoot();
    if ((d.page == HOME || d.page == SCHEDULE) && !center) {
      symbol(209, 89, Icon.LAYOUT, false, over);
      control(259, 55, 68, 68, 34, over);
      boolean filtered = !d.home.all();
      if (filtered) disc(293, 89, 34, ink);
      if (d.navigation) s.movable(Icon.FILTER, 293, 89, 35, filtered ? bg : ink);
      else Icon.FILTER.draw(s, 293, 89, 35, filtered ? bg : ink);
    }
    float width = navWidth();
    control(960 - width / 2, 50, width, 78, 39, over);
    for (int i : TabNavigation.TABS) {
      float step = d.tabs.w(i);
      float x = d.tabs.x(i) + step / 2;
      boolean chosen = d.tabs.active(d.tabs.selected()) == i;
      if (chosen) s.box(x - step / 2, 56, step, 66, 33, ink);
      caption(
          chosen && i == 4 ? Icon.STARRED : NAV[i],
          d.tabs.name(i),
          i == 0 ? x - 13 : x,
          89,
          step - (i == 0 ? 54 : 26),
          27,
          chosen ? bg : ink,
          CENTER,
          true,
          d.navigation);
      if (i == 0) Icon.DOWN.draw(s, x + 69, 89, 20, chosen ? bg : muted);
    }
    if (d.tabs.selected() >= 0) {
      int x = TabNavigation.CENTER_X, w = TabNavigation.CENTER_W;
      control(x, 55, w, 68, 34, over);
      if (center) s.box(x, 55, w, 68, 34, ink);
      caption(
          Icon.CENTER_HUB,
          d.tabs.name(TabNavigation.CENTER),
          x + w / 2f,
          89,
          w - 24,
          en ? 22 : 25,
          center ? bg : ink,
          CENTER,
          true,
          d.navigation);
    }
    Match m = center ? d.studio.screen.game : over ? d.hero() : null;
    String state = sync(m);
    boolean browse = d.page == RANKINGS;
    boolean stale =
        browse
            ? d.browse.failed > 0
            : d.page == SCHEDULE
                ? d.timeline.failed > 0
                : updateFailed() || m != null && d.boards.stale(m, now);
    // Screens without the global tools have space for the full update status.
    boolean fullStatus = d.tabs.selected() < 0 && !state.isEmpty();
    if (fullStatus) {
      int split = state.indexOf("  ");
      int tint = stale ? red : muted;
      caption(
          stale ? Icon.WARNING : Icon.SYNC,
          split < 0 ? state : state.substring(0, split),
          1590,
          split < 0 ? 89 : 71,
          187,
          20,
          tint,
          RIGHT,
          true,
          false);
      if (split >= 0) right(state.substring(split).trim(), 1590, 102, 187, 20, tint);
    }
    boolean warn = stale && !fullStatus;
    right(Dates.format(now, "HH:mm"), 1744, warn ? 72 : 89, 130, warn ? 29 : 34, ink);
    if (warn) {
      String warning = state.isEmpty() || state.contains("  ") ? t("更新延迟", "Delayed") : state;
      caption(Icon.WARNING, warning, 1744, 107, 139, 19, red, RIGHT, true, false);
    }
    symbol(1798, 89, Icon.GEAR, false, over);
    if (d.navigation) moveNavigationFocus();
  }

  void moveNavigationFocus() {
    if (!d.tabs.focused()) return;
    if (d.nav == TabNavigation.FIND) ring(343, 55, 76, 68, 34);
    else if (d.nav == Deck.FILTER) ring(259, 55, 68, 68, 34);
    else if (d.nav == Deck.LAYOUT) ring(175, 55, 68, 68, 34);
    else if (d.nav == TabNavigation.RECAP) ring(706, 176, 324, 66, 33);
    else if (d.nav == Deck.MANAGE_FOLLOWS) ring(1050, 176, 306, 66, 33);
    else if (d.nav == Deck.ALERTS) ring(1376, 176, 260, 66, 33);
    else if (d.nav == Deck.SECTIONS.size()) ring(1764, 55, 68, 68, 34);
    else ring(d.tabs.x(d.nav), 56, d.tabs.w(d.nav), 66, 33);
  }

  void moveRailFocus(int index) {
    float x = 88 + index % 4 * 442;
    ring(x, 788, 418, 230, 29);
    s.focusRail(x, 788, 418, 230);
  }

  private void stadium(Match m) {
    if (!s.image(m.background, 0, 0, 1920, 1035, Surface.ImageFit.BACKDROP)) ArenaArt.draw(s, m);

    s.gradient(
        0,
        0,
        1920,
        825,
        true,
        new int[] {alpha(m.teamAt(0).color, 70), 0x00000000, alpha(m.teamAt(1).color, 70)},
        new float[] {0, .5f, 1});
    float[] stops = {0, .20f, .43f, .57f, .73f, 1};
    int[] shades =
        dark ? new int[] {232, 167, 129, 167, 213, 255} : new int[] {247, 195, 155, 197, 230, 255};
    int[] colors = new int[shades.length];
    float contrast = dark ? s.stadiumLight() : 1 - s.stadiumLight();
    for (int i = 0; i < shades.length; i++) {
      int shade = shades[i];
      if (i > 0 && i < 5) shade += Math.round((255 - shade) * (.10f + .37f * contrast));
      colors[i] = alpha(bg, shade);
    }
    s.gradient(0, 0, 1920, 816, false, colors, stops);
    int veil = alpha(bg, Math.round(22 * contrast));
    s.gradient(
        0,
        0,
        1920,
        816,
        true,
        new int[] {alpha(bg, 0), veil, veil, alpha(bg, 0)},
        new float[] {0, .18f, .82f, 1});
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
    String league = m.league.label(en), venue = m.venue;
    float w = Math.min(460, s.measure(league, 30, true)),
        v = Math.min(650, s.measure(venue, 28, false));
    float start = 960 - (w + v + (venue.isEmpty() ? 70 : 164)) / 2;
    league(m, start + 25, 206, 49);
    left(league, start + 67, 206, w + 3, 30, ink);
    if (!venue.isEmpty()) {
      s.line(start + w + 96, 193, start + w + 96, 219, 2, alpha(ink, 170));
      caption(Icon.LOCATION, venue, start + w + 118, 206, v + 46, 28, ink, LEFT, false, false);
    }
    BoardEffects fx = new BoardEffects(s, d, now);
    fx.net(m, false);
    for (int i = 0; i < 2; i++) {
      Match.Team team = m.teamAt(i);
      float x = i == 0 ? 410 : 1510;
      badge(team, x, 358, 248, 184);
      teamLabel(team.name(en), x, 500, 522, 45, CENTER, ink);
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
      if (!d.inRail() && d.homeGames().size() > 1) {
        boolean edge = !d.navigation && (i == 0 ? d.action == 0 : d.action == (d.auto() ? 2 : 1));
        disc(side, 387, 31, alpha(bg, edge ? 124 : 47));
        arrow(side, 387, i == 0 ? -1 : 1, .91f, alpha(ink, edge ? 175 : 62));
      }
    }
    String score = m.state == Match.State.PRE ? Dates.format(m.start, "HH:mm") : m.displayScore();
    if (m.scored() && m.state != Match.State.PRE)
      s.scoreboard(m, 347, m.nba() ? 144 : 188, 570, ink);
    else mid(score, 960, 347, 570, 144, ink);
    boolean live = m.live() && !d.boards.stale(m, now);
    String status = (live ? "" : Dates.compact(m.start, now, en) + "   ") + phaseLabel(m);
    if (ViewerDesk.overdue(m, now))
      status = t("原定 ", "Due ") + Dates.format(m.start, "HH:mm") + " · " + phaseLabel(m);
    float statusW = Math.min(510, s.measure(status, 27, true) + 84);
    fx.status(m, status, statusW, live);
    HeroActions row = new HeroActions(d, m, now);
    MotionTimeline.Step entrance = d.motion.change("watch/" + m.key, row.watch, 180);
    float open = row.watch && Boolean.FALSE.equals(entrance.prior) ? entrance.ease() : 1;
    int shift = Math.round((1 - open) * (row.watchWidth + 18) / 2);
    int detailX = row.detailsX + shift;
    if (shift > 0) s.lockFocus();
    int cy = row.centerY, bw = row.detailsWidth, c = detailX + bw / 2;
    boolean active = !d.navigation && !d.inRail();
    boolean hot = !d.video.lost() && active && d.action == 0;
    if (d.video.lost()) ring(714, 268, 492, 180, 32);
    control(detailX, row.top(), bw, HeroActions.HEIGHT, 37, true);
    if (hot) {
      s.box(detailX, row.top(), bw, HeroActions.HEIGHT, 37, ink);
      ring(detailX, row.top(), bw, HeroActions.HEIGHT, 37);
    }
    caption(
        Icon.PULSE,
        t("比赛详情", "Game details"),
        c - 13,
        cy,
        bw - 58,
        29,
        hot ? bg : ink,
        CENTER,
        true,
        hot);
    arrow(c + bw / 2 - 32, cy, 1, .78f, hot ? bg : ink);
    if (row.watch) {
      float watchX = row.watchX + row.watchWidth * .5f;
      if (open < 1) {
        float width = row.watchWidth * open;
        s.clip(watchX - width / 2, cy - 38, width, 76);
        watchButton(watchX, cy, row.watchWidth, false);
        s.restoreClip();
      } else watchButton(watchX, cy, row.watchWidth, active && d.action == Deck.WATCH);
    }
    symbol(
        row.starX - shift + HeroActions.ICON / 2,
        cy,
        d.favorite(m) ? Icon.STARRED : Icon.STAR,
        active && d.action == 1,
        true);
    if (row.rotation) {
      symbol(
          row.rotationX - shift + HeroActions.ICON / 2,
          cy,
          d.paused ? Icon.PLAY : Icon.PAUSE,
          active && d.action == 2,
          true);
      director(m);
    } else new MatchCards(s, d, now).rail();
  }

  static int remaining(Deck deck, long time) {
    return deck.seconds() - (int) (deck.rotationElapsed(time) / 1000);
  }

  String timerLabel(int seconds) {
    if (seconds == -1) return t("决胜时刻 · 停留", "Close finish · Holding");
    return (d.paused ? t("已暂停  ", "Paused  ") : "") + seconds + t(" 秒", " s");
  }

  void countdown(String label) {
    heading(
        d.paused || label.equals(timerLabel(-1)) ? Icon.PAUSE : Icon.TIMER,
        label,
        90,
        961,
        360,
        24,
        muted);
  }

  private void director(Match m) {
    List<Match> others = d.others();
    heading(Icon.DIRECTOR, mode(2), 90, 825, 445, 29, muted);
    left(
        t("每 " + d.seconds() + " 秒切换", "Every " + d.seconds() + " Seconds"), 90, 894, 440, 40, ink);
    for (int i = 0; i < 2; i++) {
      badge(m.teamAt(i), 644, 831 + i * 65, 45);
      left(stat(m, m.teamAt(i)), 686, 831 + i * 65, 590, 28, ink);
    }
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
      right(
          d.paused
              ? t("已暂停", "Paused")
              : n.key.equals(m.key)
                  ? GameClock.close(m) ? t("比分胶着", "Close finish") : t("仅此一场直播", "Only live game")
                  : n.teamAt(0).name(en) + "  vs  " + n.teamAt(1).name(en),
          1830,
          894,
          520,
          33,
          ink);
    }
    boolean hold = d.motion.holding(d, now);
    if (!separateProgress) countdown(timerLabel(hold ? -1 : remaining(d, now)));
    s.box(90, 996, 1740, 8, 4, soft);
    if (!separateProgress)
      s.box(90, 996, (float) (1740 * (hold ? d.motion.heldProgress : d.progress(now))), 8, 4, ink);
  }
}
