package tv.sportdeck;

import java.util.Locale;

/** Game Center records use the same side order and colours as the scoreboard and charts. */
final class MatchVisuals {
  private MatchVisuals() {}

  static SemanticRow race(Match.Team team) {
    return (p, x, y, w, h, active) -> {
      p.badge(team, x + 60, y + h / 2, 70);
      p.left(team.name(p.en), x + 120, y + 34, w - 202, 32, p.ink);
      p.heading(Icon.PODIUM, p.t("晋级形势 · 当前赛季", "Standings · Current season"),
          x + 120, y + 70, w - 202, 23, p.muted);
      Icon.RIGHT.draw(p.s, x + w - 40, y + h / 2, 32, active ? p.blue : p.muted);
      return true;
    };
  }

  private static void teams(Painter p, Match m, float y, int highlighted) {
    for (int i = 0; i < 2; i++) {
      float x = 258 + i * 310;
      Match.Team t = m.teamAt(i);
      int color = GameChart.team(p, m, i);
      p.badge(t, x, y, 137, 106);
      p.teamLabel(t.name(p.en), x, y + 88, 270, 26, Surface.CENTER,
          highlighted == m.sideAt(i) ? color : p.ink);
      if (highlighted == m.sideAt(i))
        p.s.box(x - 40, y + 124, 80, 5, 2, color);
    }
  }

  static SemanticAside qualification(Qualification q) {
    Match m = q.game;
    return p -> {
      if (ViewerPlayback.hidden(p.d, m)) return false;
      p.mid(m.context.label(p.en), 413, 403, 564, 30, p.muted);
      teams(p, m, 514, q.beneficiary);
      p.mid(m.displayScore(), 413, 514, 172, 43, p.ink);
      if (q.seriesTarget > 0) {
        // Cumulative wins only. A series tally does not identify the order of prior games.
        p.mid(q.score, 413, 677, 510, 29, p.ink);
        for (int i = 0; i < 2; i++) {
          int wins = m.sideAt(i) == 0 ? m.context.home : m.context.away;
          float step = 216f / q.seriesTarget;
          int tone = GameChart.team(p, m, i);
          for (int j = 0; j < q.seriesTarget; j++)
            p.s.box(150 + i * 310 + j * step, 715, step - 7, 13, 6,
                j < wins ? tone : Painter.alpha(tone, 44));
        }
      } else if (!q.score.isEmpty()) {
        p.s.box(143, 663, 540, 68, 20, Painter.alpha(p.blue, 24));
        p.mid(q.score, 413, 697, 510, 31, p.ink);
      }
      if (!q.outlook.isEmpty()) {
        boolean title = !q.winner.isEmpty() && Qualification.titleRound(m.context.stage);
        int accent = q.beneficiary < 0 ? p.blue : GameChart.bySide(p, m, q.beneficiary);
        p.centered(title ? Icon.CUP : Icon.BRACKET, q.outlook, 413, 793, 554, 34, accent);
      }
      if (!q.reason.isEmpty()) p.mid(q.reason, 413, 865, 554, 25, p.muted);
      return true;
    };
  }

  static void kick(Studio u, Match m, Analysis.Play play, int i, boolean ordered, boolean shown) {
    Studio.Row row = u.rows.get(u.rows.size() - 1);
    row.visual = (p, x, y, w, h, active) -> {
      float cy = y + h / 2;
      int accent = GameChart.bySide(p, m, play.side);
      if (ordered) p.mid(Integer.toString(i / 2 + 1), x + 43, cy, 56, 27, p.muted);
      p.badge(m.team(play.side), x + 111, cy, 58);
      p.left(row.name, x + 168, cy - 17, w - 584, 30, p.ink);
      p.left(shown ? m.team(play.side).name(p.en) : row.note,
          x + 168, cy + 18, w - 584, 23, p.muted);
      float cx = x + w - 364;
      if (active) p.s.border(cx - 26, cy - 26, 52, 52, 26, 2, p.ink);
      if (!shown) {
        p.s.border(cx - 16, cy - 16, 32, 32, 16, 3, p.muted);
        p.left(p.t("待揭晓", "Pending"), cx + 44, cy, 147, 25, p.muted);
      } else {
        boolean goal = play.points > 0;
        if (goal) {
          p.disc(cx, cy, 18, accent);
          Icon.CHECK.draw(p.s, cx, cy, 25, p.bg);
        } else p.mid("×", cx, cy, 38, 42, p.red);
        p.left(goal ? p.t("命中", "Scored") : p.t("未进", "Missed"),
            cx + 44, cy, 147, 26, goal ? accent : p.red);
      }
      if (ordered) p.mid(row.value, x + w - 105, cy, 150, 33, shown ? p.ink : p.muted);
      return true;
    };
  }

  static float zoneColumn(float right, int slot) {
    return right - 536 + slot * 344;
  }

  static void zoneHeader(Painter p, Match game) {
    p.s.box(784, 137, 1046, 69, 22, Painter.blend(p.card, p.blue, .09f));
    p.heading(Icon.TARGET, p.t("区域", "Zone"), 816, 172, 255, 26, p.muted);
    for (int i = 0; i < 2; i++) {
      Match.Team team = game.teamAt(i);
      float cx = zoneColumn(1830, i);
      p.badge(team, cx - 120, 172, 54);
      p.teamLabel(team.name(p.en), cx - 76, 172, 233, 26, p.ink);
    }
  }

  static SemanticRow zone(ShotZones zones, int zone, String name) {
    Match m = zones.game;
    String[] percentages = new String[2];
    for (int side = 0; side < 2; side++) {
      int n = zones.shots[side][zone];
      if (n > 0) percentages[side] =
          String.format(Locale.US, "%.1f%%", 100.0 * zones.made[side][zone] / n);
    }
    return (p, x, y, w, h, active) -> {
      p.left(name, x + 32, y + h / 2, w - 760, 28, p.ink);
      for (int i = 0; i < 2; i++) {
        int side = m.sideAt(i);
        int total = zones.shots[side][zone], made = zones.made[side][zone];
        float cx = zoneColumn(x + w, i);
        if (total == 0) {
          p.mid(zones.stat(side, zone, p.en), cx, y + h / 2, 268, 25, p.muted);
          continue;
        }
        int tone = GameChart.team(p, m, i);
        p.left(made + "/" + total, cx - 134, y + 39, 128, 29, p.ink);
        p.right(percentages[side], cx + 134, y + 39, 128, 27, tone);
        bar(p, cx - 134, y + 69, 268, made, total, tone);
      }
      return true;
    };
  }

  private static void bar(Painter p, float x, float y, float w, int n, int max, int tone) {
    p.s.box(x, y - 4, w, 8, 4, Painter.alpha(tone, 43));
    if (n > 0) p.s.box(x, y - 4, w * n / max, 8, 4, tone);
  }

  static SemanticRow interval(Match m, Analysis a, Studio.Row row) {
    int[] shots = a.shots[row.bucket];
    int max = 1;
    for (int[] sample : a.shots) max = Math.max(max, Math.max(sample[0], sample[1]));
    final int scale = max;
    return (p, x, y, w, h, active) -> {
      p.left(row.name, x + 35, y + 33, 300, 31, p.ink);
      p.left(row.note, x + 35, y + 69, 300, 24, p.muted);
      if (p instanceof CenterRows)
        ((CenterRows) p).cues().corner(m, row, a.corners[row.bucket], x, y);
      for (int i = 0; i < 2; i++) {
        float cy = y + 29 + 40 * i;
        int side = m.sideAt(i);
        int color = GameChart.team(p, m, i);
        p.mid(m.team(side).scoreLabel(p.en), x + 371, cy, 92, 22, color);
        bar(p, x + 431, cy, w - 703, shots[side], scale, color);
      }
      p.mid(row.value, x + w - 148, y + h / 2, 203, 28, p.ink);
      if (row.select != null) Icon.RIGHT.draw(p.s, x + w - 32, y + h / 2, 27, p.muted);
      return true;
    };
  }

  static String playTime(Match game, Analysis.Play play) {
    return game.nba() ? LeadPlot.label(play.period) + " " + play.clock.trim() : play.clock;
  }

  /** A run can share a label, but each free throw stays independently selectable. */
  static final class ScoreRow implements SemanticRow {
    final Match game;
    final Analysis.Play play;
    final String time;
    final boolean continuation;
    boolean more;

    ScoreRow(Studio ui, Match game, Analysis.Play play, Analysis.Play adjacent, String time) {
      this.game = game;
      this.play = play;
      this.time = time;
      int i = ui.rows.size() - 1;
      // Always start with an identity at the top of the visible page. A filter can
      // hide an intervening opponent score, so compare with the source neighbour too.
      Studio.Row prior = i % ui.pageSize() == 0 ? null : ui.rows.get(i - 1);
      continuation = play.points > 0 && adjacent != null && adjacent.points > 0
          && prior != null && prior.visual instanceof ScoreRow && prior.play == adjacent
          && adjacent.period == play.period && adjacent.side == play.side;
      if (continuation) ((ScoreRow) prior.visual).more = true;
    }

    public boolean draw(Painter p, float x, float y, float w, float h, boolean active) {
      float cy = y + h / 2, cx = x + 60;
      int tone = GameChart.bySide(p, game, play.side), track = Painter.alpha(tone, 138);
      if (continuation) {
        p.s.line(cx, y + 3, cx, cy, 3, track);
        p.s.line(cx, cy, cx + 25, cy, 3, track);
        p.disc(cx, cy, active ? 10 : 7, tone);
      } else {
        p.badge(game.team(play.side), cx, cy, 66);
      }
      if (more) p.s.line(cx, continuation ? cy : cy + 35, cx, y + h - 3, 3, track);
      // Keep the clock independent of names, focus, and the number of lines of event detail.
      TextFit.fixed(p.s, time, x + 108, cy, 252, ViewerType.size(p.d, 27), Surface.LEFT, p.muted);
      p.mid(game.displayScore(play), x + w - 113, cy, 180, 32, p.ink);
      float nameX = x + 376, room = w - 716;
      if (play.points <= 0) {
        p.heading(Icon.SYNC, p.t("比分调整", "Correction"), nameX, cy, room, 27, p.ink);
        return true;
      }
      String team = continuation ? "" : game.team(play.side).name(p.en);
      String who = play.player.isEmpty() ? team : play.player;
      String event = game.nba() ? "" : EventNames.event(play.label, p.en);
      if (!play.player.isEmpty() && !team.isEmpty())
        event = event.isEmpty() ? team : team + "   ·   " + event;
      if (who.isEmpty()) p.left(event, nameX, cy, room, 26, p.muted);
      else if (event.isEmpty()) p.left(who, nameX, cy, room, 30, p.ink);
      else {
        p.left(who, nameX, cy - 18, room, 30, p.ink);
        p.left(event, nameX, cy + 19, room, 24, p.muted);
      }
      p.s.box(x + w - 318, cy - 25, 94, 50, 15, Painter.alpha(tone, 35));
      p.mid("+" + play.points, x + w - 271, cy, 83, 32, tone);
      return true;
    }
  }

  static void score(Studio ui, Match m, Analysis.Play play, Analysis.Play adjacent,
      String time, boolean preview) {
    Studio.Row row = ui.rows.get(ui.rows.size() - 1);
    row.play = play;
    int side = play.side;
    if (side < 0 || side > 1) return;
    row.visual = new ScoreRow(ui, m, play, adjacent, time);
    if (preview && play.points > 0) row.aside = p -> {
      if (ViewerPlayback.hidden(p.d, m)) return false;
      int left = m.sideAt(0) == 0 ? play.home : play.away;
      int right = m.sideAt(1) == 0 ? play.home : play.away;
      int beforeLeft = left - (side == m.sideAt(0) ? play.points : 0);
      int beforeRight = right - (side == m.sideAt(1) ? play.points : 0);
      if (Math.min(beforeLeft, beforeRight) < 0) return false;
      p.mid(time, 413, 400, 545, 31, p.muted);
      teams(p, m, 502, side);
      p.mid("+" + play.points, 413, 502, 140, 53, GameChart.bySide(p, m, side));
      scoreLine(p, m, 693, beforeLeft, beforeRight, false);
      scoreLine(p, m, 808, left, right, true);
      return true;
    };
  }

  private static void scoreLine(Painter p, Match m, int cy, int a, int b, boolean after) {
    if (after) p.s.box(112, cy - 47, 602, 94, 24, Painter.alpha(p.blue, 24));
    p.left(after ? p.t("得分后", "After") : p.t("得分前", "Before"), 139, cy, 109, 25, p.muted);
    p.mid(a + " – " + b, 373, cy, 218, 36, after ? p.ink : p.muted);
    String lead = a == b ? p.t("平局", "Tied")
        : m.teamAt(a > b ? 0 : 1).scoreLabel(p.en) + " +" + Math.abs(a - b);
    p.mid(lead, 599, cy, 191, 27, GameChart.advantage(p, m, 0, a - b));
  }

  static SemanticRow run(Match m, Studio.Row row, int points, int[] peak) {
    peak[0] = Math.max(peak[0], points);
    return (p, x, y, w, h, active) -> {
      Match.Team t = m.team(row.play.side);
      int tone = GameChart.bySide(p, m, row.play.side);
      p.badge(t, x + 61, y + h / 2, 65);
      p.left(t.name(p.en), x + 121, y + 33, w - 663, 29, p.ink);
      p.left(row.note, x + 121, y + 69, w - 663, 24, p.muted);
      p.mid(points + "–0", x + w - 389, y + 35, 226, 32, tone);
      bar(p, x + w - 508, y + 68, 238, points, peak[0], tone);
      p.mid(row.value, x + w - 135, y + h / 2, 202, 32, p.ink);
      return true;
    };
  }

  static void unitHeader(Painter p, boolean players) {
    if (p.d.studio.rows.isEmpty() || p.d.studio.rows.get(0).visual == null) return;
    if (players) {
      p.mid(p.t("时间", "Time"), 1410, 117, 144, 23, p.muted);
      p.mid(p.t("在场", "On"), 1570, 117, 143, 23, p.muted);
      p.mid(p.t("离场", "Off"), 1730, 117, 143, 23, p.muted);
    } else {
      p.mid(p.t("时间", "Time"), 1587, 117, 149, 23, p.muted);
      p.mid(p.t("净胜分", "+/−"), 1741, 117, 137, 23, p.muted);
    }
  }

  static SemanticRow unit(Match m, Match.Detail detail, ReportEffects.Lineup lineup) {
    Rotation.Unit unit = lineup.unit;
    String[] labels = new String[5];
    boolean[] added = new boolean[5];
    for (int i = 0; i < 5; i++) {
      String id = lineup.current[i];
      labels[i] = detail.analysis.names.get(id);
      for (Match.Player player : detail.sides[unit.side].players)
        if (id.equals(player.id) && !player.number.isEmpty()) labels[i] = "#" + player.number;
      added[i] = !id.equals(lineup.before[i]);
    }
    String duration = String.format(Locale.US, "%d:%02d", unit.millis / 60000, unit.millis / 1000 % 60);
    return (p, x, y, w, h, active) -> {
      int tone = GameChart.bySide(p, m, unit.side);
      p.badge(m.team(unit.side), x + 57, y + h / 2, 62);
      for (int i = 0; i < 5; i++) {
        float cx = x + 167 + 122 * i;
        if (added[i]) {
          p.s.box(cx - 55, y + 18, 110, 63, 18, Painter.alpha(tone, 35));
          p.s.box(cx - 20, y + 72, 40, 4, 2, tone);
        }
        p.mid(labels[i], cx, y + h / 2, 104, 26, added[i] ? tone : p.ink);
      }
      if (active && p instanceof CenterRows)
        ((CenterRows) p).cues().lineup(m, lineup, x, y, tone);
      p.mid(duration, x + w - 243, y + h / 2, 134, 29, p.ink);
      p.mid(signed(unit.net), x + w - 89, y + h / 2, 115, 30, signColor(p, unit.net));
      return true;
    };
  }

  static SemanticRow onOff(Match m, Match.Player player, int side, String duration, int net,
      int[] span) {
    int off = m.team(side).score - m.team(1 - side).score - net;
    span[0] = Math.max(span[0], Math.max(Math.abs(net), Math.abs(off)));
    return (p, x, y, w, h, active) -> {
      ViewerType.player(p, m.league, player, x + 49, y + h / 2, 71);
      p.badgeBesidePortrait(m.team(side), x + 49, y + h / 2, 35, 30);
      p.left(player.en, x + 142, y + h / 2, w - 652, 29, p.ink);
      p.mid(duration, x + w - 420, y + h / 2, 136, 28, p.muted);
      float progress = p instanceof CenterRows ? ((CenterRows) p).cues().onOff(y) : 1;
      net(p, x + w - 260, y, net, span[0], progress);
      net(p, x + w - 100, y, off, span[0], progress);
      return true;
    };
  }

  private static String signed(int n) {
    return n > 0 ? "+" + n : Integer.toString(n);
  }

  private static int signColor(Painter p, int n) {
    return n < 0 ? p.red : n > 0 ? p.blue : p.muted;
  }

  private static void net(Painter p, float x, float y, int net, int span, float progress) {
    int tone = signColor(p, net);
    p.mid(signed(net), x, y + 36, 130, 29, tone);
    p.s.box(x - 61, y + 64, 122, 7, 3, Painter.alpha(p.muted, 49));
    float width = 61f * net * progress / span;
    if (net != 0 && progress < 1) {
      float h = 6 * (float) Math.sin(progress * Math.PI);
      p.s.line(x + width, y + 67 - h, x + width, y + 67 + h, 3, tone);
    }
    if (net != 0) p.s.box(x + Math.min(0, width), y + 64, Math.abs(width), 7, 3, tone);
    p.s.line(x, y + 59, x, y + 76, 2, p.ink);
  }

  static void meeting(Studio u, Match m, Analysis.Record r) {
    boolean hidden = u.d.library.playback.hideMeeting(r);
    String date = Dates.full(r.date, u.d.english);
    Studio.Row row = u.row(Icon.HISTORY, hidden ? date : r.title, hidden ? "" : date,
        hidden ? u.t("已隐藏", "Hidden") : r.detail, null);
    if (!hidden && (r.homeClubScore < 0 || r.awayClubScore < 0)) return;
    row.visual = (p, x, y, w, h, active) -> {
      float cy = y + h / 2;
      p.heading(Icon.CALENDAR, date, x + 36, cy, 342, 28, p.ink);
      if (hidden) {
        p.caption(Icon.SHIELD, row.value, x + w - 38, cy, 244, 25, p.muted,
            Surface.RIGHT, true, false);
        return true;
      }
      int a = m.nba() ? r.awayClubScore : r.homeClubScore;
      int b = m.nba() ? r.homeClubScore : r.awayClubScore;
      boolean home = r.side == m.sideAt(0);
      p.badge(m.teamAt(0), x + 435, cy, 60);
      p.left(home ? p.t("主场", "Home") : p.t("客场", "Away"), x + 497, cy, 109, 26, p.muted);
      int tone = a == b ? p.muted : a > b ? p.blue : p.red;
      String result = a == b ? p.t("平", "Draw") : a > b ? p.t("胜", "Win") : p.t("负", "Loss");
      p.s.box(x + w - 376, cy - 24, 119, 48, 15, Painter.alpha(tone, 30));
      p.mid(result, x + w - 316, cy, 100, 25, tone);
      p.mid(a + " – " + b, x + w - 132, cy, 196, 32, p.ink);
      return true;
    };
  }
}
