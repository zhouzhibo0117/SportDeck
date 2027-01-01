package tv.sportdeck;

import static tv.sportdeck.Match.*;

import java.util.*;

/**
 * A visible court or chart keeps just its last published sample. A new game, a hidden
 * score or a different page disposes the lane before another comparison can run.
 */
final class MatchCueState {
  private Match priorGame;
  private Detail priorDetail;
  private final List<Shot> incoming = new ArrayList<>();
  private int leadFrom = -1;
  private int shotKey, leadKey, periodKey, barsKey;
  private final int[] updated = {-1, -1};
  private float shots = 1, lead = 1, periods = 1, bars = 1;
  private float[] widths, previous;

  static MatchCueState lane(Painter p, Match m, String section) {
    String key = "samples/" + m.key + "/" + m.home.id + "/" + m.away.id + "/" + section;
    MotionTimeline.Step step = p.d.motion.change(key, 0, 0);
    if (step.layout == null) step.layout = new MatchCueState();
    return (MatchCueState) step.layout;
  }

  private static boolean same(Shot a, Shot b) {
    return a.x == b.x && a.y == b.y && a.made == b.made
        && a.period == b.period && a.player.equals(b.player);
  }

  // A feed can backfill a coordinate in the middle of a quarter. Require the entire
  // previous sequence to survive, including duplicate shots from the same location.
  private void added(List<Shot> old, List<Shot> next) {
    if (next.size() <= old.size()) return;
    int cursor = 0, before = incoming.size();
    for (Shot shot : next) {
      if (cursor < old.size() && same(old.get(cursor), shot)) cursor++;
      else if (shot.visible()) incoming.add(shot);
    }
    if (cursor != old.size()) incoming.subList(before, incoming.size()).clear();
  }

  boolean court(Painter p, Detail detail) {
    if (detail != priorDetail) {
      incoming.clear();
      if (priorDetail != null && detail.fetched >= priorDetail.fetched) {
        for (int i = 0; i < 2; i++) added(priorDetail.sides[i].shots, detail.sides[i].shots);
        if (!incoming.isEmpty()) shotKey++;
      }
      priorDetail = detail;
    }
    shots = p.cue(6, detail.key + "/" + shotKey, 450, false);
    return shots < 1 && !incoming.isEmpty();
  }

  float shot(Shot shot) {
    return shots < 1 && incoming.contains(shot) ? shots : 1;
  }

  static int extension(Detail old, Detail next) {
    if (old == null || !old.key.equals(next.key) || old.fetched > next.fetched
        || old.lead.size() >= next.lead.size() || old.lead.isEmpty()) return -1;
    for (int i = 0; i < old.lead.size(); i++)
      if (!Arrays.equals(old.lead.get(i), next.lead.get(i))) return -1;
    return old.lead.size();
  }

  boolean trace(Painter p, Detail detail) {
    if (detail != priorDetail) {
      leadFrom = extension(priorDetail, detail);
      if (leadFrom >= 0) leadKey++;
      priorDetail = detail;
    }
    lead = p.cue(7, detail.key + "/" + leadKey, 610, false);
    return lead < 1 && leadFrom >= 0;
  }

  private static float distance(int[] prior, int[] next, float xs, float ys) {
    return Math.abs(next[0] - prior[0]) * xs + Math.abs(next[1] - prior[1]) * ys;
  }

  void extend(Painter p, Match game, Detail detail, float max, float duration) {
    float xs = 717f / duration, ys = 115f / max;
    float length = 0;
    for (int i = leadFrom; i < detail.lead.size(); i++)
      length += distance(detail.lead.get(i - 1), detail.lead.get(i), xs, ys);
    float left = length * CueInk.part(lead, 0, .9f);
    float x = 180, y = 686;
    for (int i = 0; i < detail.lead.size(); i++) {
      int[] point = detail.lead.get(i);
      float nx = 180 + Math.min(717, point[0] * xs), ny = 686 + point[1] * ys;
      if (i >= leadFrom) {
        float width = Math.abs(nx - x);
        nx = x + Math.copySign(Math.min(left, width), nx - x);
        left = Math.max(0, left - width);
        float height = Math.abs(ny - y);
        ny = y + Math.copySign(Math.min(left, height), ny - y);
        left = Math.max(0, left - height);
      }
      GameChart.step(p, game, x, y, nx, ny, 686, 4);
      x = nx;
      y = ny;
      if (i >= leadFrom && left == 0) break;
    }
    int tone = y == 686 ? p.muted : GameChart.team(p, game, y < 686 ? 0 : 1);
    float a = CueInk.part(lead, 0, .09f) * (1 - CueInk.part(lead, .78f, 1));
    p.disc(x, y, 9.2f, CueInk.fade(p.card, a));
    p.disc(x, y, 7.5f, CueInk.fade(tone, a));
    p.disc(x, y, 3.4f, CueInk.fade(p.ink, a));
  }

  static int changed(Team a, Team b) {
    if (!a.id.equals(b.id) || a.score < 0 || a.score >= b.score
        || a.periods.size() > b.periods.size()) return -1;
    int selected = -1;
    for (int i = 0; i < b.periods.size(); i++) {
      String x = i < a.periods.size() ? a.periods.get(i) : "0", y = b.periods.get(i);
      if (Objects.equals(x, y)) continue;
      try {
        if (selected >= 0 || Integer.parseInt(y) - Integer.parseInt(x) != b.score - a.score)
          return -1;
      } catch (NumberFormatException e) {
        return -1;
      }
      selected = i;
    }
    return selected;
  }

  boolean score(Painter p, Match m) {
    if (priorGame != m) {
      for (int j = 0; j < 2; j++)
        updated[j] = priorGame == null ? -1 : changed(priorGame.teamAt(j), m.teamAt(j));
      if (updated[0] >= 0 || updated[1] >= 0) periodKey++;
      priorGame = m;
    }
    periods = p.cue(28, m.key + "/" + periodKey, 530, false);
    return periods < 1 && (updated[0] >= 0 || updated[1] >= 0);
  }

  void underline(Painter p, Match m, int count, float step) {
    if (periods >= 1) return;
    for (int j = 0; j < 2; j++) {
      if (updated[j] < 0 || updated[j] >= count) continue;
      float x = 1226 + updated[j] * step, end = 1226 + count * step;
      float r = Math.min(20, step * .38f), y = 738 + j * 109;
      float a = CueInk.lerp(x - r, end - r, CueInk.part(periods, .42f, .87f));
      float b = CueInk.lerp(x + r, end + r, CueInk.part(periods, .06f, .57f));
      int color = CueInk.fade(GameChart.team(p, m, j),
          CueInk.part(periods, 0, .12f) * (1 - CueInk.part(periods, .77f, 1)));
      p.s.line(a, y, b, y, 3, color);
      p.s.line(a, y, Math.min(b, a + 36), y, 5, color);
      p.s.line(Math.max(a, b - 36), y, b, y, 5, color);
    }
  }

  void balance(Painter p, Match m, Detail detail, TeamStats[] metrics) {
    if (priorDetail != detail || priorGame != m) {
      float[] next = new float[metrics.length * 2];
      for (int i = 0; i < metrics.length; i++) {
        TeamStats metric = metrics[i];
        String a = metric.value(m, detail, 0), b = metric.value(m, detail, 1);
        boolean missing = "–".equals(a) || "–".equals(b);
        next[i * 2] = missing ? -1 : 186 * metric.fraction(a, b);
        next[i * 2 + 1] = missing ? -1 : 186 * metric.fraction(b, a);
      }
      if (!Arrays.equals(next, widths)) {
        previous = widths;
        widths = next;
        barsKey++;
      }
      priorDetail = detail;
      priorGame = m;
    }
    bars = p.cue(8, m.key + "/" + barsKey, 590, false);
  }

  float extent(Painter p, int cell, float target, float x, float y, int tone) {
    if (bars >= 1 || previous == null || previous[cell] < 0 || widths[cell] < 0
        || previous[cell] == target) return target;
    float k = CueInk.ease(bars);
    float before = previous[cell];
    if ((before - 93) * (target - 93) < 0) k += .044f * (float) Math.sin(k * 2 * Math.PI);
    float width = CueInk.lerp(before, target, k), sign = cell % 2 == 0 ? -1 : 1;
    float a = (float) Math.sin(Math.PI * bars);
    p.s.line(x + sign * before, y - 7, x + sign * before, y + 7, 2, CueInk.fade(tone, a));
    p.s.line(x + sign * width, y - 7, x + sign * width, y + 7, 3, CueInk.fade(p.ink, a));
    return width;
  }
}
