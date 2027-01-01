package tv.sportdeck;

import static tv.sportdeck.Surface.*;

import java.util.*;
import tv.sportdeck.Match.*;

/** The playing match and its player lines use the same observation for speech and drawing. */
final class StatsPanel {
  private final WatchSession session;
  private final boolean en, dark;
  private final int ink, muted, base, top, track, accent;
  private int page;
  private final PlayerStatsPanel players;
  private final PanelCues cues = new PanelCues();
  private StatsPanel outgoing;
  private CompanionScore score;
  private TeamColors colors;
  private String heading, notice, empty;
  private final List<String[]> comparisons = new ArrayList<>(6);
  private final List<Incident> incidents = new ArrayList<>(4);

  private static final class Incident {
    final String time, result, player, team;
    final int slot;

    Incident(String time, String result, String player, String team, int slot) {
      this.time = time;
      this.result = result;
      this.player = player;
      this.team = team;
      this.slot = slot;
    }
  }

  private int periods;

  StatsPanel(WatchSession session, boolean en, boolean dark) {
    this.session = session;
    this.en = en;
    this.dark = dark;
    ink = dark ? 0xfff7fbff : 0xff101e35;
    muted = dark ? 0xffb9cee4 : 0xff415a76;
    base = dark ? 0xff111f34 : 0xfff4f8fd;
    top = dark ? 0xff193659 : 0xffddecfc;
    track = dark ? 0xff344862 : 0xffd6e1ee;
    accent = dark ? 0xff88d9ff : 0xff075da7;
    players = new PlayerStatsPanel(en, dark, ink, muted, track);
  }

  void reset() {
    cues.reset();
    outgoing = null;
    page = 0;
    players.close();
  }

  void move(int by) {
    if (players.active()) players.move(by);
    else page = Deck.clamp(page + by, 2);
  }

  boolean inPlayers() {
    return players.active();
  }

  void players() {
    if (score != null && score.revealed && score.game.state != State.PRE) players.open();
  }

  void team(int by) {
    if (players.active()) players.team(by);
  }

  boolean back() {
    return players.close();
  }

  private String t(String zh, String english) {
    return en ? english : zh;
  }

  String bind(long now, boolean failed) {
    score = new CompanionScore(session, session.current, now, en);
    Match m = score.game;
    colors = m.chartColors(dark);
    heading = page == 0 ? t("球队统计", "Team stats") : t("比赛详情", "Game details");
    comparisons.clear();
    incidents.clear();
    periods = 0;
    notice = "";
    StringBuilder spoken =
        new StringBuilder(heading)
            .append("  ")
            .append(score.league)
            .append("  ")
            .append(m.teamAt(0).name(en))
            .append("  ")
            .append(score.center)
            .append("  ")
            .append(m.teamAt(1).name(en))
            .append("  ")
            .append(score.status);
    if (!score.revealed) {
      players.close();
      empty =
          session.viewer.protectedScore(m)
              ? t("已隐藏比分与统计", "Score and stats hidden")
              : t("等待延迟数据", "Waiting for delayed data");
      return spoken.append("  ").append(empty).toString();
    }
    Detail detail = session.stats(now);
    long cutoff = now - session.delay * 1000L;
    if (failed || detail != null && m.live() && cutoff - detail.fetched > 60000)
      notice = t("统计延迟", "Stats delayed");
    else if (session.delay > 0) notice = t("延迟 ", "Delay ") + session.delay + " s";
    else if (m.live() && cutoff - session.current.at > 60000) notice = t("比分待更新", "Score delayed");
    empty =
        failed
            ? t("数据暂不可用", "Data unavailable")
            : detail == null && session.delay > 0
                ? t("等待延迟数据", "Waiting for delayed data")
                : detail == null
                    ? t("正在更新…", "Updating…")
                    : players.active()
                        ? t("暂无球员统计", "No player stats")
                        : page == 0
                            ? t("暂无技术统计", "No team stats yet")
                            : t("暂无比赛事件", "No events yet");
    if (players.active()) return players.bind(m, detail, empty) + "  " + notice;
    if (page == 0) {
      boolean available = false;
      for (TeamStats stat : TeamStats.forGame(m)) {
        String a = stat.value(m, detail, 0), b = stat.value(m, detail, 1);
        if (!a.equals("–") || !b.equals("–")) available = true;
        comparisons.add(new String[] {a, stat.label(en), b});
      }
      if (!available) comparisons.clear();
    } else if (m.nba()) {
      periods = Math.max(m.home.periods.size(), m.away.periods.size());
      for (int i = Math.max(0, periods - 5); i < periods; i++)
        spoken
            .append("  ")
            .append(LeadPlot.label(i + 1))
            .append("  ")
            .append(period(0, i))
            .append("  ")
            .append(period(1, i));
      if (detail != null) scoring(m, detail.analysis.plays);
    } else if (detail != null) {
      for (Moment event : detail.events) {
        if (event.side < 0 || event.side > 1) continue;
        incidents.add(
            new Incident(
                event.time,
                EventNames.compact(event.kind, en),
                event.en,
                m.team(event.side).scoreLabel(en),
                event.side));
        if (incidents.size() == 4) break;
      }
    }
    spoken.append("  ").append(notice);
    if (comparisons.isEmpty() && incidents.isEmpty()) spoken.append("  ").append(empty);
    for (String[] row : comparisons) for (String text : row) spoken.append("  ").append(text);
    for (Incident play : incidents)
      spoken
          .append("  ")
          .append(play.time)
          .append("  ")
          .append(play.team)
          .append("  ")
          .append(play.player)
          .append("  ")
          .append(play.result);
    return spoken.toString();
  }

  private String period(int slot, int index) {
    List<String> values = score.game.teamAt(slot).periods;
    return index < values.size() ? values.get(index) : "–";
  }

  private void scoring(Match m, List<Analysis.Play> plays) {
    for (int i = plays.size() - 1; i >= 0 && incidents.size() < (periods > 0 ? 3 : 4); i--) {
      Analysis.Play p = plays.get(i);
      if (p.points <= 0
          || p.side < 0
          || p.side > 1
          || !m.scored()
          || p.home > m.home.score
          || p.away > m.away.score) continue;
      incidents.add(
          new Incident(
              MatchVisuals.playTime(m, p),
              m.displayScore(p),
              p.player,
              m.team(p.side).scoreLabel(en) + "  +" + p.points,
              m.sideAt(p.side)));
    }
  }

  String bind(long now, boolean failed, long animTime) {
    String spoken = bind(now, failed);
    int kind = cues.bind(animTime, score, page, players);
    // For #74 render both sheets from the same eligible observation under one fixed header.
    outgoing = null;
    if (kind == 74 && score.revealed) {
      outgoing = new StatsPanel(session, en, dark);
      outgoing.page = 1 - page;
      outgoing.bind(now, failed);
    }
    return spoken;
  }

  void draw(Surface s) {
    draw(s, Long.MAX_VALUE);
  }

  boolean draw(Surface s, long now) {
    drawPage(s, now);
    return cues.running(now);
  }

  private void drawPage(Surface s, long now) {
    float relay = cues.partFor(16, now);
    float shield = cues.partFor(72, now);
    float slide = cues.partFor(74, now);
    s.tint(3, 3, 494, 678, 30, top, base);
    s.border(3, 3, 494, 678, 30, 2, dark ? 0xff365679 : 0xffb8cce0);
    if (players.active()) {
      if (relay < 1) {
        float edge = CueInk.lerp(157, 97, CueInk.part(relay, .39f, .70f));
        s.clip(0, edge, 500, 780-edge);
      }
      players.draw(s, score, session.names, colors, notice, empty, relay<1, cues.shots(now));
      if (relay < 1) {
        s.restoreClip();
        cues.relay(s, relay, score, session.names, dark, ink, muted);
      }
      return;
    }
    Match m = score.game;
    if (relay<1) cues.relay(s, relay, score, session.names, dark, ink, muted);
    else {
      if (!BadgePainter.leagueImage(s, dark, m.league, m, 49, 45, 43))
        (m.nba() ? Icon.BASKETBALL : Icon.BALL).draw(s, 49, 45, 33, ink);
      line(s, score.league, 81, 45, 156, 25, LEFT, ink);
      int status = score.revealed && m.live() ? (dark ? 0xffffafbb : 0xffab1734) : accent;
      float width = Math.min(234, s.measure(score.status, 23, true) + 53);
      s.box(470 - width, 24, width, 42, 21, Painter.blend(top, status, .13f));
      (score.revealed ? Icon.CLOCK : Icon.SHIELD).draw(s, 492 - width, 45, 23, status);
      line(s, score.status, 510 - width, 45, width - 50, 23, LEFT, status);
      for (int slot = 0; slot < 2; slot++) {
        int x = slot == 0 ? 87 : 413;
        if (!BadgePainter.crest(s, session.names, dark, m.teamAt(slot), x, 128, 92, 86))
          Icon.JERSEY.draw(s, x, 128, 59, muted);
        line(s, slot == 0 ? score.left : score.right, x, 199, 139, 27, CENTER, colors.slot(slot));
      }
      if (score.revealed) {
        line(s, score.center, 250, 131, 196, 56, CENTER, ink);
        if (!score.updated.isEmpty()) {
          Icon.SYNC.draw(s, 193, 189, 22, muted);
          line(s, score.updated, 213, 189, 119, 22, LEFT, muted);
        }
      } else PanelCues.shield(s,146,54,CueInk.unit(shield/.66f),muted,accent);
    }
    s.line(29, 232, 471, 232, 1.5f, Painter.alpha(muted, 78));
    if (slide < 1 && outgoing != null && score.revealed) {
      float direction = page == 1 ? -1 : 1;
      float y = direction * 436 * CueInk.ease(slide);
      s.clip(22, 235, 456, 436);
      outgoing.sheet(s, y, 1);
      sheet(s, y - direction * 436, 1);
      s.restoreClip();
    } else {
      outgoing = null;
      sheet(s, 0, shield);
    }
    footer(s);
  }

  private void sheet(Surface s, float dy, float shield) {
    Match m = score.game;
    line(s, heading, 30, 268+dy, 230, 28, LEFT, ink);
    line(s, notice, 470, 268+dy, 197, 22, RIGHT, muted);
    if (comparisons.isEmpty() && incidents.isEmpty() && periods == 0) {
      if (score.revealed) Icon.TABLE.draw(s,250,416+dy,65,muted);
      else PanelCues.shield(s,416+dy,65,CueInk.unit((shield-.258f)/.742f),muted,accent);
      line(s, empty, 250, 499+dy, 435, 28, CENTER, ink);
      if (m.start > 0) line(s, Dates.stamp(m.start, en), 250, 553+dy, 438, 23, CENTER, muted);
      if (!m.venue.isEmpty()) line(s, m.venue, 250, 596+dy, 438, 23, CENTER, muted);
    } else if (page == 0) stats(s,dy);
    else details(s,dy);
  }

  private void stats(Surface s,float dy) {
    TeamStats[] metrics = TeamStats.forGame(score.game);
    for (int i = 0; i < comparisons.size(); i++) {
      String[] row = comparisons.get(i);
      float y = 318 + dy + i * 60;
      line(s, row[0], 30, y, 107, 29, LEFT, colors.left);
      line(s, row[1], 250, y, 214, 24, CENTER, ink);
      line(s, row[2], 470, y, 107, 29, RIGHT, colors.right);
      s.box(30, y + 21, 215, 7, 4, track);
      s.box(255, y + 21, 215, 7, 4, track);
      float a = 215 * metrics[i].fraction(row[0], row[2]);
      float b = 215 * metrics[i].fraction(row[2], row[0]);
      if (a > 0) s.box(245 - a, y + 21, a, 7, 4, colors.left);
      if (b > 0) s.box(255, y + 21, b, 7, 4, colors.right);
    }
  }

  private void details(Surface s,float dy) {
    if (periods > 0) {
      int start = Math.max(0, periods - 5);
      float step = 339f / Math.min(5, Math.max(4, periods));
      for (int slot = 0; slot < 2; slot++) {
        line(
            s,
            slot == 0 ? score.left : score.right,
            30,
            351 + dy + 38 * slot,
            93,
            23,
            LEFT,
            colors.slot(slot));
      }
      for (int i = start; i < Math.max(4, periods); i++) {
        float x = 131 + (i - start + .5f) * step;
        line(s, LeadPlot.label(i + 1), x, 314+dy, step - 6, 21, CENTER, muted);
        for (int slot = 0; slot < 2; slot++)
          line(s, period(slot, i), x, 351 + dy + 38 * slot, step - 6, 25, CENTER, colors.slot(slot));
      }
      if (incidents.isEmpty()) line(s, empty, 250, 530+dy, 435, 26, CENTER, muted);
    }
    for (int i = 0; i < incidents.size(); i++) {
      Incident r = incidents.get(i);
      float y = dy + (periods > 0 ? 442 + i * 80 : 320 + i * 92);
      int color = colors.slot(r.slot);
      s.line(30, y - 26, 470, y - 26, 1, track);
      line(s, r.time, 30, y, 185, 23, LEFT, muted);
      line(s, r.result, 470, y, 237, 24, RIGHT, ink);
      line(s, r.team, 30, y + 33, 117, 24, LEFT, color);
      line(s, PlayerNames.onAir(r.player, null), 470, y + 33, 313, 26, RIGHT, ink);
    }
  }

  private void footer(Surface s) {
    if (score.revealed && score.game.state != State.PRE) {
      Icon.LEFT.draw(s, 25, 724, 26, 0xffbad6f3);
      line(s, t("球员", "Players"), 43, 724, 101, 23, LEFT, 0xffe7f1ff);
    }
    (page == 0 ? Icon.DOWN : Icon.UP).draw(s, 169, 724, 26, 0xffbad6f3);
    line(
        s,
        page == 0 ? t("比赛详情", "Game details") : t("球队统计", "Team stats"),
        191,
        724,
        162,
        23,
        LEFT,
        0xffe7f1ff);
    Icon.RETURN.draw(s, 385, 724, 27, 0xffbad6f3);
    line(s, t("收起", "Close"), 410, 724, 80, 23, LEFT, 0xffe7f1ff);
  }

  private static void line(
      Surface s, String text, float x, float y, float width, float size, int align, int ink) {
    TextFit.line(s, text, x, y, width, size, true, align, ink);
  }
}
