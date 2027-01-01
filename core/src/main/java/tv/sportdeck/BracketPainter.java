package tv.sportdeck;

import static tv.sportdeck.Surface.*;

import java.util.*;

/** The score strip carries full team names even at the densest early rounds. */
final class BracketPainter extends Painter {
  private BracketView view;
  private BracketLayout layout;
  private float progress, slide;
  private BracketCues cues;
  private BracketLayout prior;

  BracketPainter(Surface surface, Deck deck, long now) {
    super(surface, deck, now);
  }

  void draw(BracketView v) {
    view = v;
    Bracket.Tie current = v.selected;
    int accent = current == null ? blue : current.game.teamAt(0).color;
    if (d.glass()) {
      s.gradient(
          0,
          0,
          1920,
          302,
          false,
          new int[] {blend(bg, blue, dark ? .105f : .065f), bg},
          new float[] {0, 1});
      if (accent != 0)
        s.gradient(
            0,
            810,
            1920,
            270,
            false,
            new int[] {alpha(accent, 0), alpha(accent, dark ? 23 : 14)},
            new float[] {0, 1});
    }
    s.beginContent();
    header();
    if (current == null) {
      boolean loading = v.s.data == null && !v.s.error;
      String title =
          loading
              ? t("正在读取对阵", "Loading bracket")
              : v.incomplete() ? t("赛果未完整载入", "Results unavailable") : v.emptyTitle();
      Icon mark = loading ? Icon.LOADING : v.incomplete() ? Icon.WARNING : Icon.INFO;
      empty(mark, title, loading ? v.season() : "", 960, 535, 1320);
      if (!loading) {
        boolean hot = v.header < 0;
        control(774, 610, 372, 72, 36, false);
        pill(
            960,
            646,
            372,
            72,
            v.incomplete() ? Icon.SYNC : v.finalGroup() ? Icon.TABLE : Icon.CALENDAR,
            v.emptyAction(),
            hot,
            hot);
      }
    } else {
      layout = v.layout();
      MotionTimeline.Step movement = d.motion.change("draw/route", layout, 154);
      progress = movement.ease();
      prior = (BracketLayout) movement.prior;
      if (prior != null && prior.graph == layout.graph) {
        slide = Math.signum(layout.first - prior.first) * 56 * (1 - progress);
      } else prior = null;
      boolean moving = prior != null && !layout.sameWindow(prior);
      if (v.header < 0 && !current.incomplete)
        cues = new BracketCues(this, v, layout);
      if (moving) s.clip(40, 139, 1840, 710);
      for (int i = layout.first; i < layout.end; i++) column(i);
      for (int i = layout.first; i < layout.end; i++)
        for (Bracket.Tie tie : v.graph.columns.get(i).ties)
          if (layout.visible(tie)) {
            if (tie.next != null) link(tie, tie.next, false);
            if (tie.secondChance != null) link(tie, tie.secondChance, true);
          }
      for (int i = layout.first; i < layout.end; i++)
        for (Bracket.Tie tie : v.graph.columns.get(i).ties) if (layout.visible(tie)) card(tie);
      if (moving) {
        labels();
        s.restoreClip();
      } else s.panel(new PanelStamp(layout, d, s), this::labels);
      if (cues != null) cues.tree();
      strip(current);
    }
    footer(
        v.incomplete() ? Icon.WARNING : Icon.BRACKET,
        v.incomplete() ? t("赛果不全", "Partial data") : "",
        hint(Icon.DPAD, "移动", "Navigate"),
        hint(
            Icon.OK,
            v.header < 0 && current != null ? "全部场次" : "选择",
            v.header < 0 && current != null ? "Games" : "Select"),
        hint(Icon.UP, "顶部选项", "Options"),
        hint(Icon.CALENDAR, "频道键换季", "CH ± Season"),
        hint(Icon.RETURN, "返回", "Back"));
  }

  float x(int column) {
    return layout.x(column) + slide;
  }

  float y(Bracket.Tie tie) {
    float top = layout.y(tie);
    if (prior == null || tie.column < prior.first || tie.column >= prior.end) return top;
    float shift = Math.signum(prior.y(tie) - top) * 9 * (1 - progress);
    return top + shift;
  }

  private void header() {
    League l = view.s.league;
    heading(
        Icon.BRACKET,
        l.label(en) + (l.basketball() ? t(" 季后赛", " Playoffs") : t("  ·  对阵图", "  ·  Bracket")),
        84,
        81,
        824,
        43,
        ink);
    int start = view.headerLeft();
    for (int i = 0; i < view.controls(); i++) {
      float x = start + i * 231 + 111;
      Icon icon = i == 0 ? Icon.CALENDAR : i == 1 ? Icon.TABLE : i == 2 ? Icon.HISTORY : Icon.SYNC;
      boolean hot = view.header == i;
      s.box(x - 109, 47, 218, 68, 34, i == 3 ? blend(card, orange, .18f) : soft);
      pill(x, 81, 218, 68, icon, view.control(i), hot, hot);
    }
    s.line(86, 136, 1834, 136, 2, alpha(muted, 47));
  }

  private void column(int i) {
    Bracket.Round round = layout.graph.columns.get(i);
    float x = x(i);
    boolean focused = i == layout.focus.column;
    int color = focused ? blue : muted;
    int size = layout.size(i);
    String name = RoundName.name(round.stage, en);
    float room = layout.pitch - 20;
    float font = focused ? 27 : 25;
    if (size > layout.capacity) {
      int start = layout.offsets[i - layout.first], end = start + layout.capacity;
      String range = (start + 1) + "–" + end + "/" + size;
      Icon direction = start == 0 ? Icon.DOWN : end == size ? Icon.UP : Icon.UPDOWN;
      float width = Math.min(room * .43f, s.measure(range, 22, true) + 44);
      float nameWidth = Math.min(s.measure(name, font, true), room - width - 12);
      float left = x - (nameWidth + width + 12) / 2;
      left(name, left, 169, nameWidth, font, color);
      float edge = left + nameWidth + 12;
      s.box(edge, 151, width, 36, 18, blend(card, color, focused ? .17f : .09f));
      left(range, edge + 10, 169, width - 39, 22, color);
      direction.draw(s, edge + width - 17, 169, 23, color);
    } else mid(name, x, 169, room, font, color);
    if (focused) s.box(x - 22, 191, 44, 4, 2, blue);
    if (i == layout.first && i > 0) arrow(58, 516, -1, .9f, blue);
    if (i == layout.end - 1 && layout.end < layout.graph.columns.size())
      arrow(1862, 516, 1, .9f, blue);
    if (size == 0) {
      Icon.CUP.draw(s, x, 478, 69, muted);
      mid(t("待定", "TBD"), x, 550, layout.width, 25, muted);
    }
  }

  private void link(Bracket.Tie source, Bracket.Tie target, boolean playInLoser) {
    int dir = target.column > source.column ? 1 : -1;
    float x = x(source.column) + dir * layout.width / 2, y = y(source);
    boolean selected = !playInLoser && layout.onRoute(source);
    if (playInLoser)
      y +=
          layout.height(source.column)
              * (source.winner.equals(source.game.teamAt(0).id) ? .25f : -.25f);
    int color =
        selected ? blue : target == layout.focus ? alpha(blue, 190) : alpha(muted, dark ? 98 : 125);
    float stroke = selected ? 4 : 2.5f;
    if (!layout.visible(target)) {
      if (selected) arrow(x + dir * 14, y, dir, .62f, blue);
      return;
    }
    float tx = x(target.column) - dir * layout.width / 2, ty = y(target);
    if (selected && cues != null && cues.growing(source)) {
      color = alpha(muted, dark ? 98 : 125);
      stroke = 2;
      selected = false;
    }
    if (Math.abs(source.column - target.column) > 1) {
      // A bye or consolation round can sit between these columns. Route via the gutter.
      if (!selected && target != layout.focus && source.secondChance == null) return;
      float a = x + dir * 16, b = tx - dir * 16;
      s.line(x, y, a, y, stroke, color);
      s.line(a, y, a, 840, stroke, color);
      s.line(a, 840, b, 840, stroke, color);
      s.line(b, 840, b, ty, stroke, color);
      s.line(b, ty, tx, ty, stroke, color);
      return;
    }
    float mid = (x + tx) / 2;
    s.line(x, y, mid, y, stroke, color);
    s.line(mid, y, mid, ty, stroke, color);
    s.line(mid, ty, tx, ty, stroke, color);
    if (selected && progress < 1) disc(mid, y + (ty - y) * progress, 5, focus);
  }

  private void card(Bracket.Tie tie) {
    float x = x(tie.column), y = y(tie), w = layout.width, h = layout.height(tie.column);
    float left = x - w / 2, top = y - h / 2;
    boolean current = tie == layout.focus, route = layout.onRoute(tie);
    boolean last = tie.champion();
    float r = h < 100 ? 18 : 23;
    if (last) {
      Trophy trophy = Trophy.find(tie.game.league.key);
      if (trophy != null)
        trophy.drawForYear(s, x, y - h / 2 - 81, 112, dark, Integer.toString(view.s.year));
      else Icon.CUP.draw(s, x, y - h / 2 - 65, 62, orange);
      mid(t("冠军", "Champion"), x, y + h / 2 + 40, w, 25, orange);
    }
    if (tie.placement() && layout.graph.columns.get(tie.column).stage.equals("final"))
      mid(RoundName.name(tie.stage, en), x, top - 36, w, 24, muted);
    int fill =
        last ? blend(card, orange, .09f) : route ? blend(card, blue, current ? .18f : .08f) : card;
    if (current && d.glass()) s.box(left, top + 6, w, h, r, alpha(BLACK, dark ? 66 : 25));
    s.box(left, top, w, h, r, fill);
    s.border(
        left,
        top,
        w,
        h,
        r,
        route ? 2 : 1,
        last ? orange : route ? alpha(blue, 170) : alpha(muted, 45));
    if (current && view.header < 0) ring(left, top, w, h, r);
    float badgeSize = badgeSize(h);
    for (int i = 0; i < 2; i++)
      CrestBadges.tie(
          this, tie, i, current && view.header < 0,
          left + 14 + badgeSize / 2,
          top + h * (i == 0 ? .25f : .75f),
          badgeSize);
  }

  private float badgeSize(float height) {
    return height < 100 ? 33 : 40;
  }

  // Keep media, focus and route highlights live while reusing the visible text on Android TV.
  private void labels() {
    for (int i = layout.first; i < layout.end; i++)
      for (Bracket.Tie tie : layout.graph.columns.get(i).ties) if (layout.visible(tie)) label(tie);
  }

  static String nbaName(Match.Team team) {
    return CardNames.nba(team, false);
  }

  private void label(Bracket.Tie tie) {
    float y = y(tie), w = layout.width, h = layout.height(tie.column);
    float left = x(tie.column) - w / 2, top = y - h / 2;
    boolean last = tie.champion();
    s.line(left + 14, y, left + w - 14, y, 1, alpha(muted, 45));
    boolean dense = h < 100;
    float badgeSize = badgeSize(h);
    float scoreSize = dense ? 29 : 32;
    // Both rows share a fixed score column, even with a three-digit play-in score.
    String topScore = score(tie.score[0]), bottomScore = score(tie.score[1]);
    float scoreWidth =
        Math.min(
            63,
            Math.max(s.measure(topScore, scoreSize, true), s.measure(bottomScore, scoreSize, true))
                + 2);
    float tx = left + badgeSize + 24, right = left + w - 16;
    float room = right - scoreWidth - 13 - tx;
    // Labels are cached. Keep the penalty column clear before and during the reveal.
    if (tie.penalties() && tie.score[0] == tie.score[1] && tie.score[0] >= 0)
      room = Math.min(room, left + w - 94 - tx);
    for (int i = 0; i < 2; i++) {
      Match.Team team = tie.game.teamAt(i);
      float cy = top + h * (i == 0 ? .25f : .75f);
      boolean through = team.id.equals(tie.winner);
      int text = through || tie.winner.isEmpty() ? ink : muted;
      int signal = last ? orange : blue;
      if (through) {
        s.line(left + 3, cy - 6, left + 10, cy, 3, signal);
        s.line(left + 10, cy, left + 3, cy + 6, 3, signal);
      }
      String name = !en && tie.game.nba() ? nbaName(team) : team.name(en);
      float size = dense ? 25 : 26;
      if (en && s.measure(name, 22, true) > room) {
        String compact = CardNames.compact(team, tie.game.nba(), true);
        if (!compact.isEmpty() && s.measure(compact, 22, true) <= room) name = compact;
        else if (!team.abbr.isEmpty() && !team.abbr.equalsIgnoreCase(tie.game.teamAt(1 - i).abbr))
          name = team.abbr;
      }
      // Keep a localized name even in a dense draw. The score strip has room for the full label.
      if (!en)
        size = Math.max(20, Math.min(size, size * room / Math.max(1, s.measure(name, size, true))));
      left(name, tx, cy, room, size, text);
      right(
          i == 0 ? topScore : bottomScore,
          right,
          cy,
          scoreWidth,
          scoreSize,
          through ? signal : text);
    }
  }

  private static String score(int n) {
    return n < 0 ? "–" : Integer.toString(n);
  }

  private void strip(Bracket.Tie tie) {
    Match m = tie.game;
    control(86, 860, 1748, 105, 27, false);
    float x = 112;
    String name = RoundName.name(tie.stage, en);
    left(name, x, 890, 330, 26, ink);
    left(BracketView.date(m, en, false), x, 935, 330, 24, muted);
    String label = tie.result(en);
    float width = Math.max(144, Math.min(430, s.measure(label, 30, true) + 48));
    float side = (1000 - width) / 2;
    teamLabel(m.teamAt(0).name(en), 970 - width / 2, 912, side, 30, RIGHT, ink);
    mid(label, 970, 912, width - 36, 30, ink);
    teamLabel(m.teamAt(1).name(en), 970 + width / 2, 912, side, 30, LEFT, ink);
    int n = tie.games.size();
    String count = t(n + " 场", n + (n == 1 ? " game" : " games"));
    if (tie.champion() && m.phase.contains("GOLDEN_GOAL")) count = m.status(en);
    right(count, 1808, 890, 280, 26, muted);
    right(
        tie.champion()
            ? t("冠军", "Champion")
            : tie.penalties() ? t("点球决胜", "Shootout") : m.status(en),
        1808,
        935,
        280,
        24,
        muted);
  }

  void feature(BracketView v, Studio.Row row) {
    Match m = row == null ? null : row.game;
    if (m == null) {
      Trophy trophy = Trophy.find(v.s.league.key);
      boolean round = row != null && row.icon == Icon.CUP;
      if (row != null && (row.icon == Icon.BRACKET || row.icon == Icon.CUP) && trophy != null)
        trophy.drawForYear(s, 413, 513, 211, dark, Integer.toString(v.s.year));
      else (row == null ? Icon.BRACKET : row.icon).draw(s, 413, 531, 116, blue);
      mid(row == null ? v.season() : row.name, 413, 683, 575, 39, ink);
      String detail = row == null || row.note.isEmpty() ? v.s.league.label(en) : row.note;
      mid(detail, 413, 761, 572, 28, muted);
      if (round) tag(row.value, 838);
      return;
    }
    // Separate a series or aggregate result from the score of the selected game.
    String series = v.seriesScore(m);
    mid(v.subtitle(m), 413, series.isEmpty() ? 424 : 397, 575, 32, ink);
    if (!series.isEmpty()) tag(series, 461);
    float cy = series.isEmpty() ? 554 : 584;
    for (int i = 0; i < 2; i++) {
      float cx = i == 0 ? 248 : 578;
      CrestBadges.game(this, m, i, true, cx, cy, 134, 134);
      TextFit.twoLines(s, m.teamAt(i).name(en), cx, 705, 282, 32, CENTER, ink, 28);
    }
    mid(m.state == Match.State.PRE ? "VS" : m.displayScore(), 413, cy, 175, 52, ink);
    s.line(130, 772, 696, 772, 1, alpha(muted, 63));
    mid(BracketView.date(m, en, true), 413, 818, 559, 28, muted);
    mid(BracketView.resultLabel(m, en), 413, 878, 551, 28, blue);
    if (v.mode == BracketView.GAMES && v.graph != null && m.original == null)
      BracketCues.games(this, v.graph.byGame.get(m.key), m, !series.isEmpty());
  }

  private void tag(String text, float cy) {
    float width = Math.min(580, s.measure(text, 27, true) + 46);
    s.box(413 - width / 2, cy - 25, width, 50, 25, blend(card, blue, .13f));
    mid(text, 413, cy, width - 32, 27, ink);
  }
}
