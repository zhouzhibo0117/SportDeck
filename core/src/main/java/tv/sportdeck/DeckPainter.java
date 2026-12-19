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
    s.beginFrame();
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
      if (!s.separateAtlas()) map.draw();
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
      if (d.page == HISTORY || d.page == RANKINGS) new BrowsePainter(s, d, now).draw(map);
      else if (d.page == HOME_FILTER) new HomePickerPainter(s, d, now).draw();
      else if (ViewerOptions.active(d.page)) new OptionsPainter(s, d, now).draw();
      else if (d.page == SCHEDULE) new MatchCards(s, d, now).schedule(map.regionLabel());
      else if (d.page == FOLLOWING || d.mode == 1) new MatchCards(s, d, now).wall();
      else if (main != null) hero(main);
      else new MatchCards(s, d, now).noGames(960, 515);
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
    if (d.page != HOME || d.studio.atRoot()) left("SportDeck", 161, 88, 255, 43, ink);
  }

  private static final Icon[] NAV = {
    Icon.ARENA, Icon.CALENDAR, Icon.HISTORY, Icon.PODIUM, Icon.STAR, Icon.CENTER_HUB
  };

  private float navWidth() {
    return en ? 1068 : 914;
  }

  private void header(boolean over) {
    brand();
    boolean center = d.studio.atRoot();
    if (d.page == HOME && !center) {
      symbol(209, 89, Icon.LAYOUT, false, over);
      control(259, 55, 68, 68, 34, over);
      boolean filtered = !d.home.all();
      if (filtered) disc(293, 89, 34, ink);
      if (d.navigation) s.movable(Icon.FILTER, 293, 89, 35, filtered ? bg : ink);
      else Icon.FILTER.draw(s, 293, 89, 35, filtered ? bg : ink);
    }
    float width = navWidth(), step = (width - 12) / Deck.SECTIONS.size();
    control(960 - width / 2, 50, width, 78, 39, over);
    String[] names = en ? NAV_EN : NAV_ZH;
    for (int i = 0; i < NAV.length; i++) {
      float x = 960 + (i - (NAV.length - 1) / 2f) * step;
      boolean chosen = (center ? STUDIO : d.page) == Deck.SECTIONS.get(i);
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
    Match m = center ? d.studio.screen.game : over ? d.hero() : null;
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
    if (d.nav == Deck.FILTER) ring(259, 55, 68, 68, 34);
    else if (d.nav == Deck.LAYOUT) ring(175, 55, 68, 68, 34);
    else if (d.nav == Deck.MANAGE_FOLLOWS) ring(1050, 176, 306, 66, 33);
    else if (d.nav == Deck.ALERTS) ring(1376, 176, 260, 66, 33);
    else if (d.nav == Deck.SECTIONS.size()) ring(1764, 55, 68, 68, 34);
    else {
      float step = (navWidth() - 12) / Deck.SECTIONS.size();
      ring(960 + (d.nav - NAV.length / 2f) * step, 56, step, 66, 33);
    }
  }

  void moveRailFocus(int index) {
    ring(88 + index % 4 * 442, 788, 418, 230, 29);
  }

  private void stadium(Match m) {
    if (!s.image(m.background, 0, 0, 1920, 1035, true, false)) ArenaArt.draw(s, m);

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
    boolean video = d.video.watchable(m, now);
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
    } else new MatchCards(s, d, now).rail();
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
}
