package tv.sportdeck;

import static tv.sportdeck.Match.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

/** Charts, lineups and comparison panels for a single match snapshot. */
final class DetailPanels extends Painter {
  private final Match game;
  private final Detail detail;
  private final int[] xs = {88, 977};

  DetailPanels(Surface s, Deck d, long now, Match game, Detail detail) {
    super(s, d, now);
    this.game = game;
    this.detail = detail;
  }

  private void panel(int side, String title, String subtitle, boolean team) {
    int x = xs[side];
    panelBox(x, 443, 855, 512, 30);
    if (team && !(game.nba() && d.tab == 1)) badge(game.teamAt(side), x + 52, 496, 45);
    float w = Math.min(370, s.measure(subtitle, 24, false));
    if (team)
      left(
          title,
          x + 90,
          496,
          d.tab == 1
                  && !game.nba()
                  && d.pick >= 0
                  && d.playerSide == side
                  && now >= d.detailControls.revealAt
              ? 88
              : 700 - w,
          31,
          ink);
    else
      heading(
          side == 0
              ? (game.nba() ? Icon.INSIGHTS : Icon.PULSE)
              : (game.nba() && d.extra == 0 ? Icon.TABLE : Icon.PODIUM),
          title,
          x + 33,
          496,
          760 - w,
          31,
          ink);

    text(subtitle, x + 820, 496, 376, 24, false, RIGHT, muted);
  }

  static boolean delayed(Deck deck, Match match, Detail detail, long time) {
    return detail != null
        && (deck.boards.detailError.equals(match.key)
            || match.live() && time - detail.fetched > 60000);
  }

  void warning(float x, float y) {
    String time = detail.fetched > 0 ? Dates.format(detail.fetched, "HH:mm:ss") : "–";
    heading(Icon.WARNING, t("统计延迟", "Stats delayed"), x - 344, y, 216, 23, orange);
    right(time, x, y, 115, 23, orange);
  }

  private void missing(int i, String msg) {
    mid(msg, xs[i] + 427, 727, 748, 29, muted);
  }

  void moments(int page) {
    List<Moment> shown = d.detailControls.events(detail);
    panel(
        0,
        t("关键事件", "Key Events"),
        d.detailControls.focusEvents ? t("进球与红牌", "Goals & red cards") : t("最新在前", "Latest first"),
        false);
    if (shown.isEmpty()) {
      missing(0, t("暂未记录关键事件", "No key events recorded"));
      return;
    }
    ReportEffects events = new ReportEffects(s, d, now);
    int first = page * 5;
    for (int i = first; i < Math.min(first + 5, shown.size()); i++) {
      Moment e = shown.get(i);
      float y = events.time(game, shown, i, first);
      badge(game.team(e.side), 266, y, 38);
      playerLabel(e.en.isEmpty() ? game.team(e.side).name(en) : e.en, 306, y, 366, 27, LEFT);
      int color = e.kind.contains("Red") ? red : e.kind.contains("Yellow") ? orange : muted;
      Icon mark =
          e.kind.contains("Card")
              ? Icon.CARD
              : e.kind.equals("Substitution")
                  ? Icon.SWAP
                  : e.scoring
                      ? Icon.BALL
                      : e.kind.contains("Saved") || e.kind.contains("Blocked")
                          ? Icon.SHIELD
                          : Icon.TARGET;
      String score = mark == Icon.BALL ? goalScore(e) : "";
      if (score.isEmpty())
        caption(mark, eventName(e.kind), 906, y, 222, 24, color, RIGHT, false, false);
      else {
        s.box(726, y - 25, 180, 50, 18, blend(card, blue, .13f));
        centered(Icon.BALL, score, 816, y, 166, 27, blue);
      }
    }
  }

  private String goalScore(Moment event) {
    List<Analysis.Play> plays = detail.analysis.plays;
    if (!event.id.isEmpty() && !plays.isEmpty()) {
      Analysis.Play end = plays.get(plays.size() - 1);
      if (end.home == game.home.score && end.away == game.away.score) {
        for (Analysis.Play play : plays)
          if (play.id.equals(event.id) && play.side == event.side) return play.score();
      }
    }
    // Some key-event feeds omit both the ID and period. Accept the descending clock
    // only if every goal is ordered unambiguously and the complete tally agrees.
    int home = game.home.score, away = game.away.score;
    String score = "";
    long previous = Long.MAX_VALUE;
    for (Moment row : detail.events) {
      if (!row.scoring) continue;
      if (row.order <= 0 || row.order >= previous) return "";
      previous = row.order;
      if (row == event) score = home + " – " + away;
      if (row.side == 0) home--;
      else away--;
    }
    return home == 0 && away == 0 ? score : "";
  }

  private String eventName(String type) {
    return EventNames.event(type, en);
  }

  private String stat(int side, String key) {
    String v = detail.sides[side].stats.get(key);
    return v != null ? v : value(game.team(side), key);
  }

  private static float number(String value) {
    try {
      return Float.parseFloat(value.replace("%", ""));
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  void stats() {
    panel(
        1,
        t("球队数据", "Team Stats"),
        game.teamAt(0).scoreLabel(en) + "  /  " + game.teamAt(1).scoreLabel(en),
        false);
    String[] keys =
        game.nba()
            ? new String[] {
              "fieldGoalPct",
              "threePointFieldGoalPct",
              "totalRebounds",
              "assists",
              "turnovers",
              "pointsInPaint"
            }
            : new String[] {
              "possessionPct",
              "totalShots",
              "shotsOnTarget",
              "wonCorners",
              "foulsCommitted",
              "accuratePasses"
            };
    String[] labels =
        (game.nba()
                ? t(
                    "投篮命中率|三分命中率|篮板|助攻|失误|内线得分",
                    "FG%|3PT%|Rebounds|Assists|Turnovers|Points in paint")
                : t(
                    "控球率|射门|射正|角球|犯规|成功传球",
                    "Possession|Shots|On target|Corners|Fouls|Passes completed"))
            .split("[|]");
    for (int i = 0; i < keys.length; i++) {
      float y = 571 + 63 * i;
      String a = stat(game.sideAt(0), keys[i]), b = stat(game.sideAt(1), keys[i]);
      float x = number(a), z = number(b);
      float total = keys[i].endsWith("Pct") ? 100 : Math.max(1, x + z);
      left(a, 1012, y, 103, 27, ink);
      right(b, 1797, y, 103, 27, ink);
      mid(labels[i], 1404, y, 178, 25, muted);
      s.box(1120, y - 4, 186, 8, 4, soft);
      s.box(1503, y - 4, 186, 8, 4, soft);
      float aw = 186 * Math.min(1, x / total), bw = 186 * Math.min(1, z / total);
      if (aw > 0) s.box(1306 - aw, y - 4, aw, 8, 4, orange);
      if (bw > 0) s.box(1503, y - 4, bw, 8, 4, blue);
    }
  }

  void recent(int i) {
    Team team = game.teamAt(i);
    int x = xs[i];
    List<String[]> rows = detail.sides[game.sideAt(i)].recent;
    panel(i, team.name(en), t("近五场 · 本队在前", "Last five · Team first"), true);
    if (rows.isEmpty()) {
      missing(i, t("暂无近期比赛", "No recent results"));
      return;
    }
    for (int j = 0; j < rows.size(); j++) {
      float cx = x + 115 + 156 * j;
      String[] a = rows.get(j);
      boolean win = "W".equals(a[0]), lost = "L".equals(a[0]);
      int color = win ? (dark ? 0xff7debc2 : 0xff00664c) : lost ? red : muted;
      disc(cx, 633, 33, blend(card, color, .17f));
      mid(en ? a[0] : win ? "胜" : lost ? "负" : "平", cx, 633, 57, 27, color);
      mid(a[1], cx, 715, 133, 24, muted);
      mid(a[2], cx, 769, 145, 31, ink);
    }
    left(
        game.nba() ? t("赛季胜负", "Season W / L") : t("胜 / 平 / 负", "Wins / Draws / Losses"),
        x + 39,
        893,
        525,
        25,
        muted);
    right(team.record, x + 814, 893, 247, 28, ink);
  }

  void periods() {
    panel(1, t("分节比分", "Period Scores"), t("球队数据", "Team stats"), false);
    int count = Math.max(game.home.periods.size(), game.away.periods.size());
    if (count == 0) {
      missing(1, t("暂无分节数据", "Period scores unavailable"));
      return;
    }
    float step = 535f / (count + 1);
    for (int i = 0; i <= count; i++) {
      float cx = 1226 + i * step;
      mid(
          i == count ? t("总分", "Total") : i < 4 ? "Q" + (i + 1) : "OT" + (i - 3),
          cx,
          607,
          step - 6,
          23,
          muted);
      for (int j = 0; j < 2; j++) {
        Team team = game.teamAt(j);
        String v =
            i == count
                ? (team.score < 0 ? "–" : String.valueOf(team.score))
                : i < team.periods.size() ? team.periods.get(i) : "–";
        mid(v, cx, 705 + 109 * j, step - 8, i == count ? 38 : 31, ink);
      }
    }
    for (int i = 0; i < 2; i++) {

      left(game.teamAt(i).scoreLabel(en), 1084, 705 + i * 109, 99, 25, ink);
    }
    s.line(1013, 650, 1798, 650, 1.5f, soft);
    s.line(1013, 760, 1798, 760, 1.5f, soft);
  }

  void lead() {
    panel(0, t("比分走势", "Lead Tracker"), t("上方为客队领先", "Away team leads above zero"), false);
    if (detail.lead.isEmpty()) {
      missing(0, t("暂无逐球记录", "No play-by-play yet"));
      return;
    }
    new LeadPlot(s, d, now).draw(game, detail);
  }

  private MotionTimeline.Step view;

  void tactics(boolean roster) {
    view = d.motion.change("lineup/" + game.key, roster, 260);
    for (int i = 0; i < 2; i++) pitch(i, roster);
    if (roster) return;
    new PitchLayer(s, d, now, xs).draw(game, detail);
  }

  private void pitch(int i, boolean roster) {
    Side a = detail.sides[i];
    int x = xs[i];
    Player chosen =
        d.playerSide == i && d.pick >= 0 && d.pick < a.starters.size()
            ? a.starters.get(d.pick)
            : null;
    boolean reveal = chosen != null && now >= d.detailControls.revealAt;
    panel(
        i,
        reveal ? game.team(i).scoreLabel(en) : game.teamAt(i).name(en),
        reveal ? Formation.role(chosen, en) : a.formation,
        true);
    if (reveal) {
      playerLabel(chosen.en, x + 189, 496, 447, 30, LEFT);
      if (!ViewerPlayback.hidden(d, game)) {
        String facts = a.appearances.contribution(chosen.id, a.field, en);
        if (!facts.isEmpty()) left(facts, x + 90, 526, 723, 22, blue);
      }
    }
    int[][] formation = Formation.positions(a);
    if (a.starters.isEmpty()) {
      missing(i, t("暂无首发名单", "Lineup unavailable"));
      return;
    }
    // An unrecognized formation gets a roster, never guessed coordinates.
    if (roster || formation == null || a.starters.size() != 11) {
      new PitchLayer(s, d, now, xs).roster(game, a, i, formation, view, roster);
      return;
    }
  }

  void court(int i) {
    Side side = detail.sides[game.sideAt(i)];
    int made = 0;
    int located = 0;
    for (Shot a : side.shots)
      if (a.visible()
          && (!d.choices.filtered(game.sideAt(i)) || d.choices.include(game.sideAt(i), a))) {
        located++;
        if (a.made) made++;
      }
    panel(
        i,
        game.teamAt(i).name(en),
        d.choices.filtered(game.sideAt(i))
            ? d.choices.shotTitle + (located > 0 ? "    " + made + "/" + located : "")
            : side.shots.isEmpty()
                ? ""
                : Advanced.locations(side, en) + t("  ·  ● 命中 ", "  ·  ● Made ") + made,
        true);
    if (d.choices.filtered(game.sideAt(i))) {
      if (located == 0) missing(i, t("所选范围无坐标", "No locations for this filter"));
      else drawShots(i, side, true);
      return;
    }
    if (located == 0) {
      missing(
          i,
          "0-0".equals(side.stats.get("fieldGoalsMade-fieldGoalsAttempted"))
              ? t("暂无出手", "No attempts")
              : t("暂无出手坐标", "Shot locations unavailable"));
      return;
    }
    s.chart(
        game.sideAt(i) == 0 ? Chart.HOME_SHOTS : Chart.AWAY_SHOTS,
        detail,
        game.period,
        dark,
        () -> drawShots(i, side, false));
  }

  void prepareShots() {
    for (int i = 0; i < 2; i++) {
      final int index = i;
      Side side = detail.sides[game.sideAt(i)];
      if (!side.shots.isEmpty())
        s.prepareChart(
            game.sideAt(i) == 0 ? Chart.HOME_SHOTS : Chart.AWAY_SHOTS,
            detail,
            game.period,
            dark,
            () -> drawShots(index, side, false));
    }
  }

  private void drawShots(int i, Side side, boolean filter) {
    float x = xs[i] + 213, y = 536, unit = 8.55f;
    int grid = dark ? 0xff66778b : 0xff8d9dad;
    s.border(x, y, 50 * unit, 46 * unit, 1, 2, grid);
    s.border(x + 17 * unit, y, 16 * unit, 19 * unit, 0, 2, grid);
    s.border(x + 19 * unit, y + 13 * unit, 12 * unit, 12 * unit, 6 * unit, 2, grid);
    s.line(x + 22 * unit, y + 4 * unit, x + 28 * unit, y + 4 * unit, 2, grid);
    s.border(x + 24.2f * unit, y + 4.45f * unit, 1.6f * unit, 1.6f * unit, unit, 2, grid);
    float half = 25 * unit, baseY = y + 5.25f * unit;
    double arc = Math.acos(22 / 23.75);
    float px = x + 3 * unit, py = y;
    for (int k = 0; k <= 64; k++) {
      double angle = Math.PI - arc - k * (Math.PI - 2 * arc) / 64;
      float nx = x + half + (float) Math.cos(angle) * 23.75f * unit,
          ny = baseY + (float) Math.sin(angle) * 23.75f * unit;
      s.line(px, py, nx, ny, 1.9f, grid);
      px = nx;
      py = ny;
    }
    s.line(px, py, px, y, 1.9f, grid);
    float p =
        filter
            ? d.motion
                .reveal(
                    "court/" + game.key + "/" + i,
                    d.choices.athlete + "/" + d.choices.side + "/" + d.choices.period,
                    210)
                .ease()
            : 1;
    for (Shot a : side.shots) {
      if (!a.visible()) continue;
      boolean selected = !filter || d.choices.include(game.sideAt(i), a);
      if (!selected && !d.animated()) continue;
      float cx = x + (float) a.x * unit, cy = baseY + (float) a.y * unit;
      if (cy < y - 4 || cy > y + 46 * unit + 3) continue;
      float scale = !filter ? 1 : selected ? 1 + .32f * p : 1 - .2f * p;
      int color = blend(a.made ? blue : orange, card, selected ? 0 : .79f * p);
      if (a.made) disc(cx, cy, 4.7f * scale, color);
      else {
        s.line(cx - 3 * scale, cy - 3 * scale, cx + 3 * scale, cy + 3 * scale, 2.4f * scale, color);
        s.line(cx + 3 * scale, cy - 3 * scale, cx - 3 * scale, cy + 3 * scale, 2.4f * scale, color);
      }
    }
  }

  void players(int index) {
    if (detail.pairs() == 0) {
      empty(t("暂无球员统计", "No player stats"), "", 960, 658, 1410);
      return;
    }
    boolean pre = game.state == State.PRE;
    panelBox(88, 443, 1744, 512, 34);
    Player[] pair = new Player[2];
    for (int i = 0; i < 2; i++) {
      float x = i == 0 ? 410 : 1510;
      Player p = d.choices.player(detail, game.sideAt(i), index);
      if (p == null) {
        mid(t("暂无数据", "Unavailable"), x, 674, 495, 32, muted);
        continue;
      }
      pair[i] = p;
      Team team = game.teamAt(i);
      disc(x, 623, 124, blend(soft, team.color, .13f));
      ViewerType.player(this, game.league, p, x, 623, 248);
      badgeBesidePortrait(team, x, 623, 124, 79);
      playerLabel(p.en, x, 808, 531, 38, CENTER);
      text(
          team.name(en) + (p.number.isEmpty() ? "" : "    #" + p.number),
          x,
          890,
          557,
          26,
          false,
          CENTER,
          muted);
    }
    String[] labels =
        pre
            ? new String[] {game.nba() ? t("场均得分", "PPG") : t("联赛进球", "League goals")}
            : (game.nba()
                    ? t(
                        "得分|篮板|助攻|投篮|三分球|正负值",
                        "Points|Rebounds|Assists|Field goals|3-pointers|Plus/minus")
                    : t("进球|助攻|射门|射正|被犯规|犯规", "Goals|Assists|Shots|On target|Fouls won|Fouls"))
                .split("[|]");
    mid(
        pre
            ? t("赛季领跑者", "Season Leaders")
            : t("本场对比", "Head to Head") + "    " + (index + 1) + " / " + detail.pairs(),
        960,
        507,
        462,
        26,
        muted);
    for (int i = 0; i < labels.length; i++) {
      float y = pre ? 692 : 575 + i * 63;
      mid(labels[i], 960, y, 214, 25, muted);
      for (int j = 0; j < 2; j++) {
        String value = pair[j] == null || i >= pair[j].stats.length ? "–" : pair[j].stats[i];
        mid(value, 762 + 396 * j, y, 153, pre ? 48 : 30, ink);
      }
      if (i + 1 < labels.length) s.line(713, y + 31, 1207, y + 31, 1, soft);
    }
  }
}
