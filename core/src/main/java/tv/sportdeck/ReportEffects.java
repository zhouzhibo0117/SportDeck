package tv.sportdeck;

import static tv.sportdeck.Surface.*;

import java.util.*;

final class ReportEffects extends Painter {
  ReportEffects(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  static final class Lineup {
    final Rotation.Unit unit;
    final String[] before, current;

    Lineup(Rotation.Unit target, Lineup prior) {
      unit = target;
      before = prior == null || prior.unit.side != target.side ? target.ids : prior.current;
      current = new String[5];
      List<String> pending = new ArrayList<>(Arrays.asList(target.ids));
      for (int i = 0; i < 5; i++) if (pending.remove(before[i])) current[i] = before[i];
      for (int i = 0; i < 5; i++) if (current[i] == null) current[i] = pending.remove(0);
    }
  }

  void unit(Match m, Rotation.Unit unit, Match.Detail detail) {
    MotionTimeline.Step step = d.motion.change("unit/" + m.key, unit, 290);
    Lineup layout = (Lineup) step.layout;
    if (layout == null || layout.unit != unit) step.layout = layout = new Lineup(unit, layout);
    for (int i = 0; i < 5; i++) {
      String id = layout.current[i], prev = layout.before[i];
      boolean changed = !id.equals(prev);
      float y = 436 + i * 101, t = changed ? step.ease() : 1;
      if (changed) s.box(115, y - 41, 595, 82, 19, blend(card, blue, .10f));
      s.clip(115, y - 42, 595, 84);
      if (t < 1) label(detail, unit.side, prev, y - t * 82, muted);
      label(detail, unit.side, id, y + (1 - t) * 82, changed ? blue : ink);
      s.restoreClip();
      if (changed) Icon.SWAP.draw(s, 681, y, 26, blue);
    }
  }

  private void label(Match.Detail detail, int side, String id, float y, int color) {
    for (Match.Player p : detail.sides[side].players)
      if (p.id.equals(id) && !p.number.isEmpty()) {
        mid(p.number, 162, y, 63, 27, color);
        break;
      }
    String name = detail.analysis.names.get(id);
    if (name != null) left(name, 209, y, 445, 31, color);
  }

  void route(Match g, Match next) {
    if (next == null
        || !g.context.confirmed(g)
        || g.context.year <= 0
        || g.context.year != next.context.year
        || g.league != next.league
        || !g.context.advancing.equals(next.home.id) && !g.context.advancing.equals(next.away.id))
      return;
    boolean first = g.context.advancing.equals(g.teamAt(0).id);
    if (!first && !g.context.advancing.equals(g.teamAt(1).id)) return;
    float y = first ? 504 : 636;
    MotionTimeline.Step step =
        d.motion.reveal("path", g.key + "/" + next.key + "/" + g.context.advancing, 380);
    float t = step.portion(0, .26f), v = step.portion(.26f, .81f), u = step.portion(.81f, 1);
    s.line(554, y, 554 + 98 * t, y, 5, blue);
    if (v > 0) s.line(652, y, 652, y + (775 - y) * v, 5, blue);
    if (u > 0) s.line(652, 775, 652 - u * 50, 775, 5, blue);
    if (u > .8f) {
      s.border(122, 713, 481, 124, 26, 3, blue);
      String abbr = g.teamAt(first ? 0 : 1).abbr;
      mid(abbr, 654, 812, 103, 21, blue);
    }
  }

  boolean milestone(Studio.Screen screen, Match.Detail detail) {
    Subject who = screen.subject;
    Match game = screen.game;
    if (who == null
        || who.player == null
        || !who.valid()
        || game == null
        || game.state == Match.State.PRE
        || !game.league.sport().equals(who.league.sport())
        || !game.key.equals(detail.key)) return false;
    String target = d.library.goals.get(who.key);
    if (target == null) return false;
    Match.Player actual = null;
    for (int i = 0; i < 2; i++)
      for (Match.Player p : detail.sides[i].players) {
        if (!p.id.equals(who.player.id)) continue;
        if (actual != null || who.team != null && !game.team(i).id.equals(who.team.id))
          return false;
        actual = p;
      }
    if (actual == null) return false;
    int value = Milestone.progress(game.nba(), actual, target), goal = Milestone.required(target);
    if (value < 0) return false;
    boolean reached = value >= goal;
    float progress = 1;
    if (game.live()
        && !d.boards.stale(game, now)
        && now >= detail.fetched
        && now - detail.fetched < 90000) {
      MotionTimeline.Step step =
          d.motion.change("target/" + game.key + "/" + who.key + "/" + target, reached, 270);
      if (Boolean.FALSE.equals(step.prior) && reached) progress = step.ease();
    }
    if (portrait(game.league, actual, 413, 477, 125) != Portrait.READY)
      Icon.TARGET.draw(s, 413, 477, 85, blue);
    mid(Milestone.label(target, en), 413, 589, 421, 35, ink);
    mid(value + " / " + goal, 413, 679, 357, 59, ink);
    if (reached) Icon.CHECK.draw(s, 609, 679, 42, blue);
    float width = 520f / goal;
    for (int j = 0; j < goal; j++) {
      float x = 153 + width * j;
      s.border(x, 755, width - 4, 29, 4, 2, muted);
      if (j < value) {
        float u = j == goal - 1 ? progress : 1;
        if (u > 0) s.box(x, 755 + 29 * (1 - u), width - 4, 29 * u, 4, blue);
      }
    }
    mid(Milestone.gap(actual, target, game.nba(), en), 413, 849, 523, 30, reached ? blue : muted);
    return true;
  }

  static String extra(String time) {
    int at = time.indexOf('+');
    return at > 0 ? time.substring(0, at) : "";
  }

  float time(Match m, List<Match.Moment> list, int i, int start) {
    String time = list.get(i).time, base = extra(time);
    float target = 577 + (i - start) * 76;
    if (base.isEmpty()) {
      if (i > start) s.line(122, target - 38, 905, target - 38, 1, soft);
      left(time, 121, target, 113, 27, ink);
      return target;
    }
    int first = i;
    while (first > start && extra(list.get(first - 1).time).equals(base)) first--;
    MotionTimeline.Step unfold =
        d.motion.reveal("added/" + m.key + "/" + base + "/" + start, list.get(first).id, 270);
    float progress = unfold.ease();
    float y = target - (i - first) * 34 * (1 - progress);
    if (i > start) s.line(122, y - 38, 905, y - 38, first == i ? 3 : 1, first == i ? blue : soft);
    s.box(109, y - 24, 119, 48, 12, blend(card, blue, .12f));
    left(base, 119, y, 49, 25, blue);
    float off = Math.min(52, s.measure(base, 25, true));
    s.clip(119 + off, y - 23, (108 - off) * progress, 46);
    left(time.substring(base.length()), 119 + off, y, 108 - off, 25, blue);
    s.restoreClip();
    return y;
  }

  void histogram(Analysis a, int selected) {
    int last = selected >= 18 ? 24 : 18, max = 1;
    for (Analysis.Attempt shot : a.recorded) if (shot.bucket >= 18) last = 24;
    for (int i = 0; i < last; i++) max = Math.max(max, a.shots[i][0] + a.shots[i][1]);
    float width = 552f / last;
    for (int i = 0; i < last; i++) {
      float x = 137 + i * width, h = (a.shots[i][0] + a.shots[i][1]) * 29f / max;
      s.box(
          x,
          459 - Math.max(2, h),
          width - 6,
          Math.max(2, h),
          3,
          selected == i ? blue : alpha(muted, 105));
      if (selected == i) s.border(x - 2, 425, width - 2, 37, 5, 2, blue);
    }
  }
}
