package tv.sportdeck;

import static tv.sportdeck.Surface.*;

import java.util.*;

/** The score strip carries full team names even at the densest early rounds. */
final class BracketPainter extends Painter {
  private BracketView view;
  private BracketLayout layout;
  private float progress, slide;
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
              : v.incomplete()
                  ? t("赛果未完整载入", "Results unavailable")
                  : t("本赛季暂无淘汰赛对阵", "No knockout fixtures this season");
      String action =
          loading
              ? v.season()
              : v.incomplete()
                  ? t("按确认键重试", "Press OK to retry")
                  : t("按确认键选择其他赛季", "Press OK to choose a season");
      empty(title, action, 960, 550, 1320);
    } else {
      layout = v.layout();
      MotionTimeline.Step movement = d.motion.change("draw/route", layout, 154);
      progress = movement.ease();
      prior = (BracketLayout) movement.prior;
      if (prior != null && prior.graph == layout.graph) {
        slide = Math.signum(layout.first - prior.first) * 56 * (1 - progress);
      } else prior = null;
      boolean moving = prior != null && !layout.sameWindow(prior);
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

  private float x(int column) {
    return layout.x(column) + slide;
  }

  private float y(Bracket.Tie tie) {
    float top = layout.y(tie);
    if (prior == null || tie.column < prior.first || tie.column >= prior.end) return top;
    float shift = Math.signum(prior.y(tie) - top) * 18 * (1 - progress);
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
    if (size > layout.capacity) {
      int begin = layout.offsets[i - layout.first] + 1;
      name += "   " + begin + "–" + (begin + layout.capacity - 1) + "/" + size;
    }
    mid(name, x, 171, layout.pitch - 15, focused ? 26 : 24, color);
    if (focused) s.box(x - 22, 193, 44, 4, 2, blue);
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
    float r = h < 86 ? 16 : 23;
    if (last) {
      Trophy trophy = Trophy.find(tie.game.league.key);
      if (trophy != null) trophy.draw(s, x, y - h / 2 - 81, 112, dark);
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
    float badgeSize = h < 95 ? 27 : 38;
    for (int i = 0; i < 2; i++)
      badge(
          tie.game.teamAt(i),
          left + 14 + badgeSize / 2,
          top + h * (i == 0 ? .25f : .75f),
          badgeSize);
  }

  // Keep media, focus and route highlights live while reusing the visible text on Android TV.
  private void labels() {
    for (int i = layout.first; i < layout.end; i++)
      for (Bracket.Tie tie : layout.graph.columns.get(i).ties) if (layout.visible(tie)) label(tie);
  }

  private void label(Bracket.Tie tie) {
    float y = y(tie), w = layout.width, h = layout.height(tie.column);
    float left = x(tie.column) - w / 2, top = y - h / 2;
    boolean last = tie.champion();
    s.line(left + 14, y, left + w - 14, y, 1, alpha(muted, 45));
    boolean dense = h < 95;
    float badgeSize = dense ? 27 : 38;
    for (int i = 0; i < 2; i++) {
      Match.Team team = tie.game.teamAt(i);
      float cy = top + h * (i == 0 ? .25f : .75f);
      boolean through = team.id.equals(tie.winner);
      int text = through || tie.winner.isEmpty() ? ink : muted;
      int signal = last ? orange : blue;
      if (through) s.box(left + 4, cy - h * .117f, 4, h * .234f, 2, signal);
      float tx = left + badgeSize + 22;
      String name = !en && tie.game.nba() ? Catalog.basketballLabel(team) : team.name(en);
      float max = left + w - tx - (tie.score[i] >= 100 ? 61 : tie.score[i] >= 10 ? 50 : 39);
      float size = dense ? 23 : 26;
      if (s.measure(name, size, true) > max) {
        if (!team.shortEn.isEmpty() && en && s.measure(team.shortEn, size, true) <= max)
          name = team.shortEn;
        else if (!team.abbr.isEmpty()) name = team.abbr;
      }
      left(name, tx, cy, max, size, text);
      right(
          tie.score[i] < 0 ? "–" : Integer.toString(tie.score[i]),
          left + w - 15,
          cy,
          49,
          dense ? 26 : 31,
          through ? signal : text);
    }
  }

  private void strip(Bracket.Tie tie) {
    Match m = tie.game;
    control(86, 860, 1748, 105, 27, false);
    float x = 112;
    String name = RoundName.name(tie.stage, en);
    left(name, x, 895, 340, 25, blue);
    left(Dates.full(m.start, en), x, 933, 334, 23, muted);
    String label = tie.result(en);
    float width = Math.max(218, Math.min(440, s.measure(label, 28, true) + 39));
    float side = (1004 - width) / 2;
    teamLabel(m.teamAt(0).name(en), 964 - width / 2, 912, side, 29, RIGHT, ink);
    mid(label, 964, 912, width - 12, 29, ink);
    teamLabel(m.teamAt(1).name(en), 964 + width / 2, 912, side, 29, LEFT, ink);
    int n = tie.games.size();
    String count = t(n + " 场", n + (n == 1 ? " game" : " games"));
    right(count, 1796, 895, 280, 25, blue);
    right(
        tie.champion()
            ? t("冠军", "Champion")
            : tie.penalties() ? t("点球决胜", "Shootout") : m.status(en),
        1796,
        933,
        280,
        23,
        muted);
  }

  void feature(BracketView v, Studio.Row row) {
    Match m = row == null ? null : row.game;
    if (m == null) {
      Trophy trophy = Trophy.find(v.s.league.key);
      if (row != null && (row.icon == Icon.BRACKET || row.icon == Icon.CUP) && trophy != null)
        trophy.draw(s, 413, 522, 214, dark);
      else (row == null ? Icon.BRACKET : row.icon).draw(s, 413, 557, 96, blue);
      mid(row == null ? v.season() : row.name, 413, 685, 534, 37, ink);
      mid(v.s.league.label(en), 413, 752, 565, 28, muted);
      return;
    }
    String line = v.subtitle(m);
    mid(line.isEmpty() ? m.context.label(en) : line, 413, 419, 579, 28, blue);
    for (int i = 0; i < 2; i++) {
      float cx = i == 0 ? 248 : 578;
      badge(m.teamAt(i), cx, 565, 132);
      teamLabel(m.teamAt(i).name(en), cx, 717, 285, 28, CENTER, ink);
    }
    mid(m.displayScore(), 413, 566, 184, 44, ink);
    mid(Dates.stamp(m.start, en), 413, 814, 559, 27, muted);
    mid(m.status(en), 413, 866, 551, 26, blue);
  }
}
