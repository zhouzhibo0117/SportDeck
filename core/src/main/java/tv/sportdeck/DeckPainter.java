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
    if (d.toastUntil > now && !MomentBanner.draw(this)) {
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
    if (d.tabs.selected() >= 0)
      symbol(TabNavigation.FIND_X + TabNavigation.FIND_W / 2, 89, Icon.SEARCH, false, over);
    boolean center = d.studio.atRoot();
    if (d.tabs.homeTools()) {
      symbol(d.tabs.x(Deck.LAYOUT) + 34, 89, Icon.LAYOUT, false, over);
      int x = d.tabs.x(Deck.FILTER);
      control(x, 55, 68, 68, 34, over);
      if (!d.home.all()) selected(x, 55, 68, 68);
      if (d.navigation) s.movable(Icon.FILTER, x + 34, 89, 35, ink);
      else Icon.FILTER.draw(s, x + 34, 89, 35, ink);
    }
    float width = navWidth();
    control(960 - width / 2, 50, width, 78, 39, over);
    for (int i : TabNavigation.TABS) {
      float step = d.tabs.w(i);
      float x = d.tabs.x(i) + step / 2;
      boolean chosen = d.tabs.active(d.tabs.selected()) == i;
      if (chosen) {
        choiceFill(x - step / 2, 56, step, 66);
        Brand.tab(this, "sections", (int) x, 115);
      }
      caption(
          chosen && i == 4 ? Icon.STARRED : NAV[i],
          d.tabs.name(i),
          i == 0 ? x - 13 : x,
          89,
          step - (i == 0 ? 54 : 26),
          27,
          chosen ? ink : muted,
          CENTER,
          true,
          d.navigation);
      if (i == 0) Icon.DOWN.draw(s, x + 69, 89, 20, chosen ? ink : muted);
    }
    if (d.tabs.selected() >= 0) {
      int x = TabNavigation.CENTER_X, w = TabNavigation.CENTER_W;
      control(x, 55, w, 68, 34, over);
      if (center) {
        choiceFill(x, 55, w, 68);
        Brand.tab(this, "sections", x + w / 2, 115);
      }
      caption(
          Icon.CENTER_HUB,
          d.tabs.name(TabNavigation.CENTER),
          x + w / 2f,
          89,
          w - 24,
          en ? 22 : 25,
          center ? ink : muted,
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
          stale
              ? Icon.WARNING
              : (browse
                      ? d.browse.pending > 0
                      : d.page == SCHEDULE && d.timeline.period != null
                          ? d.timeline.pending > 0
                          : updatePending())
                  ? Icon.LOADING
                  : Icon.SYNC,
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
    if (d.nav == TabNavigation.FIND || d.nav == Deck.FILTER || d.nav == Deck.LAYOUT)
      ring(d.tabs.x(d.nav), 55, TabNavigation.FIND_W, 68, 34);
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
    VenuePhoto frame = VenuePhoto.find(m.background);
    boolean photo = frame != null && frame.draw(s);
    if (!photo) ArenaArt.draw(s, m);
    int height = photo ? frame.displayHeight : VenuePhoto.HEIGHT;
    if (height < VenuePhoto.HEIGHT) s.box(0, height, 1920, VenuePhoto.HEIGHT - height, 0, bg);
    float[] stops = {0, .20f, .43f, .57f, .73f, 1};
    int[] shades =
        dark ? new int[] {232, 167, 129, 167, 213, 255} : new int[] {237, 176, 135, 172, 213, 255};
    int[] colors = new int[shades.length];
    float contrast = dark ? s.stadiumLight() : 1 - s.stadiumLight();
    for (int i = 0; i < shades.length; i++) {
      int shade = shades[i];
      if (i > 0 && i < 5)
        shade +=
            Math.round((255 - shade) * (dark ? .10f + .37f * contrast : .06f + .31f * contrast));
      colors[i] = alpha(bg, shade);
    }
    s.gradient(0, 0, 1920, height, false, colors, stops);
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
    HeroCues cues = new HeroCues(this, m);
    String league = m.league.label(en), venue = m.venue;
    float w = Math.min(460, s.measure(league, 30, true)),
        v = Math.min(650, s.measure(venue, 28, false));
    float start = 960 - (w + v + (venue.isEmpty() ? 70 : 164)) / 2;
    league(m, start + 25, 206, 49);
    left(league, start + 67, 206, w + 3, 30, ink);
    if (!venue.isEmpty()) {
      s.line(start + w + 96, 193, start + w + 96, 219, 2, alpha(ink, 170));
      cues.location(venue, start + w + 118, v + 46);
    }
    BoardEffects fx = new BoardEffects(s, d, now);
    fx.net(m, false);
    float share = cues.shares();
    for (int i = 0; i < 2; i++) {
      Match.Team team = m.teamAt(i);
      float x = i == 0 ? 410 : 1510;
      CrestBadges.game(this, m, i, !d.navigation && !d.inRail(), x, 358, 248, 184);
      teamLabel(team.name(en), x, 500, 522, 45, CENTER, ink);
      if (!d.auto() && cues.showStats() && !cues.possession(team, stat(m, team), x, i, share))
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
    if (!cues.score()) {
      if (m.scored() && m.state != Match.State.PRE) {
        s.scoreboard(m, 347, m.nba() ? 144 : 188, 570, ink, cues.nativeDash());
      } else mid(score, 960, 347, 570, 144, ink);
    }
    boolean live = m.live() && !d.boards.stale(m, now);
    String status = (live ? "" : Dates.compact(m.start, now, en) + "   ") + phaseLabel(m);
    if (ViewerDesk.overdue(m, now))
      status = t("原定 ", "Due ") + Dates.format(m.start, "HH:mm") + " · " + phaseLabel(m);
    if (m.live() && d.boards.stale(m, now) && !ViewerPlayback.hidden(d, m)) {
      long fetched = d.boards.observedAt(m);
      status =
          fetched > 0
              ? t("上次更新  ", "Last sync  ") + Dates.kickoff(fetched, now, en)
              : t("暂未刷新", "Awaiting update");
    }
    fx.status(m, status, live);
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
    cues.details(c - 13, cy, bw - 58, hot ? bg : ink, hot);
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
    float starX = row.starX - shift + HeroActions.ICON / 2;
    if (!cues.star(starX, cy, active && d.action == 1))
      symbol(starX, cy, d.favorite(m) ? Icon.STARRED : Icon.STAR, active && d.action == 1, true);
    if (row.rotation) {
      symbol(
          row.rotationX - shift + HeroActions.ICON / 2,
          cy,
          d.paused ? Icon.PLAY : Icon.PAUSE,
          active && d.action == 2,
          true);
      director(m, cues);
    } else new MatchCards(s, d, now).rail();
  }

  static int remaining(Deck deck, long time) {
    return deck.seconds() - (int) (deck.rotationElapsed(time) / 1000);
  }

  private void director(Match m, HeroCues cues) {
    List<Match> others = d.others();
    boolean hold = d.motion.holding(d, now);
    boolean stopped = hold || d.paused;
    heading(Icon.DIRECTOR, mode(2), 90, stopped ? 830 : 866, 440, 37, ink);
    if (stopped)
      heading(
          Icon.PAUSE,
          d.paused ? t("已暂停", "Paused") : t("决胜时刻，停留本场", "Holding a close finish"),
          91,
          902,
          440,
          26,
          muted);
    boolean pre = m.state == Match.State.PRE;
    if (pre || m.scored() && cues.showStats()) {
      for (int i = 0; i < 2; i++) badge(m.teamAt(i), 604 + i * 517, 866, 75);
      if (pre) {
        mid(t("赛季战绩", "Record"), 862, 867, 143, 24, muted);
        for (int i = 0; i < 2; i++) {
          String record = m.teamAt(i).record;
          mid(record.isEmpty() ? "–" : record, 714 + i * 293, 867, 136, 27, ink);
        }
      } else {
        metric(
            m,
            m.nba() ? "fieldGoalPct" : "possessionPct",
            m.nba() ? t("命中率", "FG %") : t("控球率", "Possession"),
            828);
        metric(
            m,
            m.nba() ? "rebounds" : "totalShots",
            m.nba() ? t("篮板", "Rebounds") : t("射门", "Shots"),
            907);
      }
    } else centered(Icon.SHIELD, m.status(en), 862, 867, 482, 31, muted);
    if (!others.isEmpty()) {
      Match n = d.moments.next(now);
      heading(
          Icon.NEXT,
          n.key.equals(m.key) ? t("留在本场", "Holding") : t("下一场", "Up next"),
          1280,
          821,
          530,
          26,
          muted);
      for (int i = 0; i < 2; i++) {
        int cx = 1308 + i * 282;
        badge(n.teamAt(i), cx, 902, 64);
        teamLabel(n.teamAt(i).name(en), cx + 44, 902, 191, 27, ink);
      }
    } else heading(Icon.ARENA, t("暂无其他比赛", "No other games"), 1280, 872, 535, 28, muted);
    s.box(90, 996, 1740, 8, 4, soft);
    double progress = hold ? d.motion.heldProgress : d.progress(now);
    if (!separateProgress) s.box(90, 996, (float) (1740 * progress), 8, 4, ink);
    cues.paused(progress, stopped);
  }

  private void metric(Match m, String key, String label, int y) {
    String a = value(m.teamAt(0), key), b = value(m.teamAt(1), key);
    mid(a, 711, y, 103, 31, ink);
    mid(b, 1013, y, 103, 31, ink);
    mid(label, 862, y, 177, 25, muted);
    if (!a.matches("[0-9]+(?:[.][0-9]+)?%?") || !b.matches("[0-9]+(?:[.][0-9]+)?%?")) return;
    double l = Double.parseDouble(a.replace("%", "")), r = Double.parseDouble(b.replace("%", ""));
    if (!(l + r > 0 && l + r < Double.MAX_VALUE)) return;
    float split = (float) (382 * l / (l + r));
    if (split > 0) s.box(669, y + 25, split, 8, 4, GameChart.team(this, m, 0));
    if (split < 382) s.box(673 + split, y + 25, 382 - split, 8, 4, GameChart.team(this, m, 1));
  }
}
