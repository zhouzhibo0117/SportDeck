package tv.sportdeck;

import static tv.sportdeck.Discover.*;
import static tv.sportdeck.Surface.*;

/** The two games and all four profiles fit in one TV viewport. */
final class DiscoverPainter extends Painter {
  private static final Icon[] MARKS = {
    Icon.SYNC, Icon.PEOPLE, Icon.INSIGHTS, Icon.GRID, Icon.BALL, Icon.BASKETBALL, Icon.SPARK
  };
  private final Discover ui;

  DiscoverPainter(Surface s, Deck d, long now) {
    super(s, d, now);
    ui = d.discover;
  }

  private boolean selected(int i) {
    return !d.navigation && ui.cursor == i;
  }

  void draw() {
    if (ui.form != null) {
      form(ui.form);
      return;
    }
    heading(Icon.SPARK, t("精选比赛", "Game picks"), 88, 209, 247, 38, ink);
    for (int i = 0; i < FEATURE; i++) {
      int x = X[i], y = top(i), w = WIDTH[i], h = height(i);
      boolean active = selected(i), chosen = ui.filter == i;
      if (!chosen) {
        if (active) control(x, y, w, h, h / 2f, false);
        else s.box(x, y, w, h, h / 2f, card);
      }
      pill(x + w / 2f, y + h / 2f, w, h, MARKS[i], ui.control(i), chosen, active);
    }
    MotionTimeline.Step swap = d.motion.change("classic", ui.feature, 650);
    Classics.Entry prior = swap.prior instanceof Classics.Entry ? (Classics.Entry) swap.prior : null;
    if (prior != null && (ViewerPlayback.hidden(d, prior.game) || ViewerPlayback.hidden(d, ui.feature.game)))
      prior = null;
    float cut = prior == null ? 1 : swap.portion(0, .73f);
    float boundary = X[FEATURE] + WIDTH[FEATURE] * cut;
    if (cut < 1) {
      s.clip(boundary, top(FEATURE) - 10, 1146 - boundary, height(FEATURE) + 20);
      game(ViewerPlayback.visible(d, prior.game), FEATURE, prior.headline(en));
      s.restoreClip();
      s.clip(X[FEATURE] - 10, top(FEATURE) - 10, boundary - X[FEATURE] + 10, height(FEATURE) + 20);
    }
    game(ViewerPlayback.visible(d, ui.feature.game), FEATURE, ui.headline());
    if (cut < 1) {
      s.restoreClip();
      if (cut > .02f && cut < .98f) {
        s.clip(X[FEATURE]+3, top(FEATURE)+3, WIDTH[FEATURE]-6, height(FEATURE)-6);
        for (int side=0; side<2; side++) {
          float x=boundary + (side==0?-10:10);
          s.polygon(new float[]{x-19,273,x,273,x+38,599,x+19,599},
              alpha(blend(blue,ui.feature.game.teamAt(side).color,.68f),180));
        }
        s.restoreClip();
      }
    }
    game(ViewerPlayback.visible(d, ui.other), OTHER, "");
    heading(
        Icon.PEOPLE, t("经典之战 · 球队与球员", "Teams & players from the classic"), 90, 646, 890, 32, ink);
    Match m = ui.feature.game;
    right(m.teamAt(0).name(en) + "   ·   " + m.teamAt(1).name(en), 1830, 646, 820, 25, muted);
    for (int i = FIRST; i <= LAST; i++) {
      float k = .36f + (i-FIRST)*.105f;
      float u = prior == null ? 1 : swap.portion(k, k+.315f);
      if (u < 1) {
        s.clip(X[i]-8,top(i)-8,WIDTH[i]+16,height(i)*(1-u)+8);
        profile(prior.cards[i-FIRST],i);
        s.restoreClip();
        s.clip(X[i]-8,top(i)+height(i)*(1-u),WIDTH[i]+16,height(i)*u+8);
      }
      profile(ui.feature.cards[i-FIRST],i);
      if (u < 1) s.restoreClip();
    }
    int c = ui.cursor;
    footer(
        Icon.INFO,
        "",
        hint(Icon.DPAD, "选择", "Navigate"),
        c < FEATURE
            ? new Hint(Icon.OK, ui.control(c))
            : c >= FIRST
                ? hint(Icon.OK, "打开档案", "Open profile")
                : c == OTHER && ui.unavailable(now)
                    ? hint(Icon.OK, "刷新", "Refresh")
                    : hint(Icon.OK, "比赛详情", "Game details"),
        hint(Icon.LEFTRIGHT, "频道键换一批", "CH ± Shuffle"),
        c >= FIRST || c == OTHER && !ui.archivedOther() && !ui.unavailable(now)
            ? hint(Icon.STAR, "关注", "Follow")
            : null,
        hint(Icon.RETURN, "返回", "Back"));
  }

  private String edition(Match m) {
    String competition = m.league.label(en);
    if (m.context.stage.equals("nba-finals") && en) return m.context.label(true);
    if (m.context.stage.equals("regular-season")) return competition;
    return competition + m.context.suffix(en);
  }

  private void game(Match m, int i, String headline) {
    boolean main = i == FEATURE;
    int x = X[i], y = top(i), w = WIDTH[i], h = height(i), cx = x + w / 2;
    boolean archived = main || ui.archivedOther();
    boolean expired = !main && ui.unavailable(now);
    int accent = main ? blue : expired ? muted : !archived && m.live() ? red : orange;
    panelBox(x, y, w, h, 32);
    int tone = blend(card, accent, dark ? .12f : .07f);
    if (d.glass()) {
      s.tint(x, y, w, h, 32, tone, card);
      rays(x, y, w, h, m);
    }
    if (selected(i)) ring(x, y, w, h, 32);
    heading(
        main ? Icon.HISTORY : expired ? Icon.WARNING : Icon.SPARK,
        main ? t("经典回顾", "Classic") : ui.reason(now),
        x + 31,
        y + 43,
        main ? 210 : 308,
        26,
        accent);
    if (main) mid(edition(m), cx, y + 43, 450, 26, muted);
    right(
        archived ? Dates.full(m.start, en) : Dates.kickoff(m.start, now, en),
        x + w - 34,
        y + 43,
        main ? 250 : 274,
        25,
        muted);
    if (expired) {
      centered(Icon.SYNC, t("刷新推荐", "Refresh pick"), cx, y + 163, w - 72, 38, ink);
      mid(m.league.label(en), cx, y + 267, w - 72, 24, muted);
      return;
    }
    for (int side = 0; side < 2; side++) {
      Match.Team team = m.teamAt(side);
      float tx = cx + (side == 0 ? -1 : 1) * (main ? 333 : 220);
      float size = main ? 103 : 90;
      CrestBadges.game(this, m, side, selected(i), tx, y + 135, size * 1.24f, size);
      teamLabel(team.name(en), tx, y + 224, main ? 326 : 212, main ? 31 : 27, CENTER, ink);
    }
    String result =
        m.scored()
            ? m.displayScore()
            : m.state == Match.State.PRE ? Dates.format(m.start, "HH:mm") : "–";
    mid(result, cx, y + 135, main ? 310 : 205, main ? 100 : 75, ink);
    String status = archived && m.context.series() ? m.context.seriesLabel(m, en) : phaseLabel(m);
    if (archived && m.nba() && m.period > 4) status += t("  ·  加时", "  ·  OT");
    centered(statusIcon(m), status, cx, y + 217, main ? 302 : 214, 25, m.live() ? red : muted);
    if (main) centered(Icon.INSIGHTS, headline, cx, y + 287, w - 108, 33, accent);
    else {
      String title = archived ? edition(m) : m.league.label(en);
      float span = Math.min(493, s.measure(title, 28, true));
      league(m, cx - span / 2 - 20, y + 286, 39);
      left(title, cx - span / 2 + 14, y + 286, span + 4, 28, ink);
      if (!archived) favoriteMark(m, x + w - 47, y + 285, 14);
    }
    if (selected(i)) Icon.RIGHT.draw(s, x + w - 31, y + 137, 27, accent);
  }

  /** Broad diagonal kit stripes sit behind each team's crest. */
  private void rays(int x, int y, int w, int h, Match m) {
    for (int side = 0; side < 2; side++) {
      int color = blend(m.teamAt(side).color, blue, .24f);
      float offset = side == 0 ? x : x + w;
      float dir = side == 0 ? 1 : -1;
      float edge = offset + dir * 38;
      float band = dir * w * .19f;
      float skew = dir * w * .115f;
      for (int i = 0; i < 2; i++) {
        s.polygon(
            new float[] {edge, y, edge + band, y, edge + band + skew, y + h, edge + skew, y + h},
            alpha(color, dark ? 45 : 22));
        edge += band + 10 * dir;
        band = dir * 12;
      }
    }
  }

  private void profile(Subject item, int i) {
    int x = X[i], y = top(i), w = WIDTH[i], h = height(i), cx = x + w / 2;
    panelBox(x, y, w, h, 28);
    int tint = blend(item.team.color, blue, .28f);
    if (d.glass()) s.tint(x, y, w, h, 28, blend(card, tint, dark ? .22f : .13f), card);
    if (selected(i)) ring(x, y, w, h, 28);
    if (d.library.has(item)) star(x + w - 39, y + 36, 14, true, orange);
    else Icon.RIGHT.draw(s, x + w - 36, y + 36, 26, selected(i) ? blue : muted);
    if (item.player == null) {
      CrestBadges.team(this, item.league, item.team, 0,
          selected(i) && CrestTimeline.discovery(d, ui.feature.game), cx, y + 64, 128, 94);
      Icon.SHIELD.draw(s, x + 39, y + 36, 27, muted);
    } else {
      disc(cx, y + 64, 49, blend(soft, tint, .15f));
      ViewerType.player(this, item.league, item.player, cx, y + 64, 98);
      badge(item.team, x + 44, y + 43, 47);
    }
    mid(item.name(en), cx, y + 141, w - 46, 31, ink);
    if (ViewerPlayback.hidden(d, ui.feature.game))
      centered(Icon.SHIELD, t("已隐藏", "Hidden"), cx, y + 205, w - 46, 25, muted);
    else ProfileLabels.draw(this, ui.cardStats(item), x + 17, w - 34, y + 168, 72, true);
  }

  private void form(InForm form) {
    heading(
        Icon.INSIGHTS,
        t("近期焦点", "In form") + "   ·   " + ui.control(ui.filter),
        88,
        207,
        508,
        41,
        ink);
    if (form.refreshing()) heading(Icon.LOADING, form.coverage(), 623, 207, 844, 25, muted);
    else text(form.coverage(), 623, 207, 844, 25, false, LEFT, muted);
    control(1508, 177, 324, 65, 33, false);
    pill(1670, 209.5f, 324, 65, Icon.SYNC, form.label(-1), false, form.cursor < 0 && !d.navigation);
    heading(Icon.SHIELD, t("球队", "Teams"), 88, 269, 380, 30, ink);
    heading(Icon.JERSEY, t("球员", "Players"), 88, 623, 380, 30, ink);
    for (int i = 0; i < InForm.COUNT; i++) formCard(form, i);
    footer(
        Icon.INFO,
        "",
        hint(Icon.DPAD, "选择", "Navigate"),
        form.cursor < 0 ? hint(Icon.OK, "刷新推荐", "Refresh picks") : hint(Icon.OK, "档案", "Profile"),
        hint(Icon.LEFTRIGHT, "频道键换一批", "CH ± Shuffle"),
        form.cursor < 0 ? null : hint(Icon.STAR, "关注", "Follow"),
        hint(Icon.RETURN, "精选比赛", "Game picks"));
  }

  private void formCard(InForm form, int i) {
    int x = InForm.left(i), y = InForm.top(i), cx = x + 209;
    InForm.Pick p = form.picks[i];
    boolean masked = p != null && ViewerPlayback.hidden(d, p.game);
    if (p == null || masked) {
      panelBox(x, y, 418, 279, 28);
      if (i == form.cursor) ring(x, y, 418, 279, 28);
      if (p == null || p.who.player != null)
        centered(Icon.SHIELD, form.label(i), cx, y + 140, 376, 28, muted);
      else {
        centered(Icon.SHIELD, Dates.full(p.game.start, en), cx, y + 47, 370, 23, muted);
        for (int side = 0; side < 2; side++) {
          Match.Team team = p.game.teamAt(side);
          float tx = x + 112 + side * 194;
          badge(team, tx, y + 135, 94);
          mid(CardNames.compact(team, p.game.nba(), en), tx, y + 218, 175, 24, ink);
        }
        mid("vs", cx, y + 135, 48, 22, muted);
      }
      return;
    }
    Subject who = p.who;
    int accent = p.classic ? orange : p.game != null && p.game.live() ? red : blue;
    panelBox(x, y, 418, 279, 28);
    if (d.glass()) s.tint(x, y, 418, 279, 28, blend(card, accent, dark ? .13f : .08f), card);
    if (!d.navigation && i == form.cursor) ring(x, y, 418, 279, 28);
    heading(
        p.classic ? Icon.HISTORY : p.ranking != null ? Icon.PODIUM : Icon.PULSE,
        p.source(d),
        x + 22,
        y + 33,
        334,
        22,
        accent);
    if (d.library.has(who)) star(x + 383, y + 33, 13, true, orange);
    else Icon.RIGHT.draw(s, x + 383, y + 33, 24, muted);
    boolean stats = who.player != null && p.ranking == null;
    if (who.player == null)
      CrestBadges.team(this, who.league, who.team, 0,
          !d.navigation && i == form.cursor && CrestTimeline.discovery(d, p.game), cx, y + 103, 110, 87);
    else {
      int cy = y + (stats ? 91 : 103), r = stats ? 39 : 46;
      disc(cx, cy, r, blend(soft, who.team.color, .17f));
      ViewerType.player(this, who.league, who.player, cx, cy, r * 2);
      badgeBesidePortrait(who.team, cx, cy, r, 40);
    }
    mid(who.name(en), cx, y + (stats ? 154 : 175), 374, 30, ink);
    text(who.meta(en), cx, y + (stats ? 186 : 211), 374, 22, false, CENTER, muted);
    if (stats) ProfileLabels.draw(this, ProfileLabels.box(who), x + 17, 384, y + 204, 66, true);
    else if (who.player == null && p.game != null) opponent(p, x, y + 249);
    else mid(p.note(d), cx, y + 248, 374, 25, accent);
  }

  private void opponent(InForm.Pick pick, float x, float y) {
    Match m = pick.game;
    Match.Team club = pick.who.team;
    if (club.id.isEmpty() || !club.id.equals(m.home.id) && !club.id.equals(m.away.id)) return;
    Match.Team rival = club.id.equals(m.home.id) ? m.away : m.home;
    boolean pens = club.pens >= 0 && rival.pens >= 0;
    float room = pens ? 119 : 174;
    left("vs", x + 22, y, 28, 21, muted);
    badge(rival, x + 82, y, 41);
    left(CardNames.compact(rival, m.nba(), en), x + 112, y, room, 23, ink);
    String score = club.score + " – " + rival.score;
    if (pens) score += " (" + club.pens + "–" + rival.pens + ")";
    right(score, x + 397, y, 274 - room, 24, blue);
  }
}
