package tv.sportdeck;

import static tv.sportdeck.Studio.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

/** The selected row and the feature panel share one focus target. */
final class StudioPainter extends Painter {
  private final Studio ui;
  private final Screen screen;

  StudioPainter(Surface surface, Deck deck, long now) {
    super(surface, deck, now);
    ui = d.studio;
    screen = ui.screen;
  }

  void draw(AtlasPainter map) {
    if (map == null)
      s.gradient(
          0,
          0,
          1920,
          720,
          false,
          new int[] {blend(bg, blue, dark ? .09f : .08f), bg},
          new float[] {0, 1});
    heading(Icon.CENTER_HUB, t("观赛中心", "Game Center"), 88, 84, 520, 30, blue);
    right(Dates.format(now, "HH:mm"), 1832, 84, 165, 36, ink);
    s.beginContent();
    if (ui.replaying()) {
      parallel();
      return;
    }
    playerLabel(ui.title, 88, 188, 655, 57, LEFT);
    left(ui.caption, 88, 278, 666, 29, muted);
    int begin = screen.cursor / 7 * 7;
    right(
        (begin / 7 + 1) + "  /  " + Math.max(1, (ui.rows.size() + 6) / 7),
        1628,
        84,
        287,
        26,
        muted);
    panelBox(88, 344, 650, 580, 38);
    feature(ui.selected());
    for (int i = begin; i < Math.min(ui.rows.size(), begin + 7); i++) {
      Row r = ui.rows.get(i);
      float x = 784, y = 145 + (i - begin) * 116, w = 1046;
      boolean active = i == screen.cursor;
      if (active) {
        control(x, y, w, 99, 26, false);
        ring(x, y, w, 99, 26);
        s.movable(r.icon, x + 53, y + 50, 41, blue);
      } else {
        s.box(x, y, w, 99, 26, card);
        r.icon.draw(s, x + 53, y + 50, 38, muted);
      }
      float valueW = r.value.isEmpty() ? 0 : Math.min(294, s.measure(r.value, 31, true) + 10);
      float textW = w - 142 - (valueW == 0 ? 10 : valueW + 32);
      left(r.name, x + 100, y + (r.note.isEmpty() ? 50 : 34), textW, 32, ink);
      if (!r.note.isEmpty()) text(r.note, x + 100, y + 71, textW, 24, false, LEFT, muted);
      if (valueW > 0) right(r.value, x + w - 34, y + 50, valueW, 31, active ? blue : ink);
      else if (r.select != null) Icon.RIGHT.draw(s, x + w - 37, y + 50, 27, active ? blue : muted);
    }
    footer(
        ui.tip.isEmpty() ? Icon.INFO : Icon.LEFTRIGHT,
        ui.tip.isEmpty() ? "SportDeck   ·   ESPN" : ui.tip,
        hint(Icon.UPDOWN, "选择", "Select"),
        hint(Icon.LEFTRIGHT, ui.tip.isEmpty() ? "翻页" : "切换", ui.tip.isEmpty() ? "Page" : "Switch"),
        ui.selected() != null && ui.selected().select != null ? hint(Icon.OK, "打开", "Open") : null,
        hint(Icon.RETURN, "返回", "Back"));
  }

  private void feature(Row row) {
    Match.Detail detail = d.boards.details(screen.game);
    if (detail == null && screen.data != null) detail = screen.data.detail;
    if (screen.view == View.FOOT && screen.option == 0 && detail != null) {
      pitch(detail.analysis);
      return;
    }
    if (screen.view == View.BRACKET && row != null && row.game != null) {
      bracket(row.game);
      return;
    }
    Subject who =
        screen.view == View.PERSON || screen.view == View.RECENT || screen.view == View.TARGET
            ? screen.subject
            : row == null ? null : row.subject;
    if (who != null) {
      disc(413, 542, 138, blend(soft, blue, .1f));
      if (who.player != null) {
        if (portrait(who.league, who.player, 413, 542, 264) != Portrait.READY)
          Icon.JERSEY.draw(s, 413, 542, 136, muted);
      } else if (who.team != null) badge(who.team, 413, 542, 208);
      else {
        Trophy trophy = Trophy.find(who.league.key);
        if (trophy == null) Icon.BALL.draw(s, 413, 542, 131, blue);
        else if (who.league == League.LIGUE_1) Trophy.modernCup(s, 413, 542, 214, dark);
        else trophy.draw(s, 413, 542, 214, dark);
      }
      playerLabel(who.name(en), 413, 756, 568, 42, CENTER);
      mid(d.library.has(who) ? t("已关注", "Following") : who.meta(en), 413, 854, 563, 29, blue);
      return;
    }
    Match m =
        row != null && row.game != null
            ? row.game
            : screen.view == View.SEARCH
                    || screen.view == View.UPDATES
                    || screen.view == View.MONTH
                    || screen.view == View.SLOT
                    || screen.view == View.TEAM
                    || screen.view == View.BRACKET
                    || screen.view == View.WALL
                ? null
                : screen.game;
    if (m != null
        && screen.view != View.FIND
        && screen.view != View.FOLLOW
        && screen.view != View.LEAGUES) {
      mid(m.league.label(en), 413, 420, 548, 30, blue);
      badge(m.home, 251, 557, 144);
      badge(m.away, 576, 557, 144);
      playerLabel(m.home.name(en), 251, 681, 270, 32, CENTER);
      playerLabel(m.away.name(en), 576, 681, 270, 32, CENTER);
      mid(m.scored() ? m.score() : Dates.format(m.start, "HH:mm"), 413, 770, 563, 62, ink);
      String series = m.context.seriesLabel(m, en);
      mid(
          series.isEmpty() ? Dates.format(m.start, "MM/dd") + "   ·   " + m.status(en) : series,
          413,
          859,
          572,
          26,
          muted);
      return;
    }
    if (row == null) return;
    disc(413, 540, 123, blend(soft, blue, .15f));
    row.icon.draw(s, 413, 540, 126, blue);
    playerLabel(row.name, 413, 745, 558, 40, CENTER);
    mid(row.note, 413, 846, 565, 25, muted);
  }

  private void pitch(Analysis a) {
    int bucket = ui.selected() == null ? -1 : ui.selected().bucket;
    mid(bucket < 0 ? t("射门位置", "Shot locations") : ui.selected().name, 413, 404, 574, 32, ink);
    if (!a.mapAvailable || a.attempts.isEmpty()) {
      Icon.TACTICS.draw(s, 413, 566, 122, muted);
      mid(t("没有可靠坐标", "Positions unavailable"), 413, 714, 548, 31, muted);
      return;
    }
    float x = 135, y = 472, w = 556, h = 324;
    s.box(x, y, w, h, 8, blend(card, blue, .07f));
    s.border(x, y, w, h, 8, 2, muted);
    s.line(x + w / 2, y, x + w / 2, y + h, 2, muted);
    s.border(x + w / 2 - 43, y + h / 2 - 43, 86, 86, 43, 2, muted);
    for (int i = 0; i < 2; i++) s.border(x + (w - 88) * i, y + 62, 88, h - 124, 1, 2, muted);
    int[] count = new int[2];
    for (Analysis.Attempt p : a.attempts) {
      if (bucket >= 0 && p.bucket != bucket) continue;
      float cx = x + (float) p.x * w / 100, cy = y + (float) p.y * h / 100;
      int color = p.side == 0 ? blue : orange;
      count[p.side]++;
      if (p.side == 0) disc(cx, cy, 7, color);
      else s.box(cx - 6, cy - 6, 12, 12, 1, color);
      if (p.kind.equals("Goal") || p.kind.equals("Penalty - Scored"))
        s.border(cx - 11, cy - 11, 22, 22, 11, 2, ink);
    }
    left("●  " + screen.game.home.abbr + "   " + count[0], 136, 859, 224, 26, blue);
    right("■  " + screen.game.away.abbr + "   " + count[1], 690, 859, 224, 26, orange);
    mid(t("有坐标", "Located"), 413, 859, 160, 22, muted);
  }

  private void bracket(Match g) {
    mid(g.context.label(en), 413, 410, 559, 33, blue);
    Match next = null;
    if (screen.data != null)
      for (Match n : screen.data.games) {
        if (n.start <= g.start || n.context.stage.equals(g.context.stage)) continue;
        boolean linked = false;
        for (int i = 0; i < 2; i++)
          for (int j = 0; j < 2; j++) if (n.team(i).id.equals(g.team(j).id)) linked = true;
        if (linked && n.context.stage.indexOf("3rd-place") < 0) {
          next = n;
          break;
        }
      }
    for (int i = 0; i < 2; i++) {
      float y = 504 + 132 * i;
      s.box(122, y - 45, 430, 90, 21, soft);
      badge(g.team(i), 170, y, 60);
      left(g.team(i).name(en), 215, y, 260, 26, ink);
      String value =
          g.context.series()
              ? "" + (i == 0 ? g.context.home : g.context.away)
              : g.scored() ? "" + g.team(i).score : "–";
      right(value, 529, y, 48, 29, ink);
      s.line(553, y, 652, y, 3, muted);
    }
    s.line(652, 504, 652, 775, 3, muted);
    s.line(601, 775, 652, 775, 3, muted);
    s.box(122, 713, 481, 124, 26, blend(soft, blue, .12f));
    mid(next == null ? t("下一轮", "Next round") : next.context.label(en), 363, 750, 428, 24, blue);
    mid(
        next == null
            ? (g.context.stage.equals("final")
                ? t("决赛", "Final")
                : t("对阵待确认", "Pairing unconfirmed"))
            : ui.pair(next),
        363,
        799,
        439,
        29,
        ink);
    mid(g.context.seriesLabel(g, en), 411, 883, 547, 26, muted);
  }

  private void parallel() {
    ParallelDay day = ui.replay;
    left(ui.title, 88, 181, 730, 49, ink);
    caption(
        day.playing ? Icon.PLAY : Icon.PAUSE,
        t("按比赛分钟对齐", "Aligned by game clock") + "    ·    " + (day.elapsed / 60000) + "′",
        1831,
        181,
        1000,
        32,
        blue,
        RIGHT,
        true,
        false);
    if (day.showPoints && day.canRank()) {
      left(
          t("仅计算所选场次   ·   胜 3 平 1 负 0", "Selected games only   ·   Win 3, draw 1, loss 0"),
          90,
          258,
          1110,
          27,
          muted);
      right(t("进球  /  失球", "Goals for  /  against"), 1350, 258, 440, 26, muted);
      right(t("净胜球", "GD"), 1555, 258, 165, 26, muted);
      right(t("积分", "Points"), 1777, 258, 160, 26, blue);
      float cy = 328;
      for (ParallelDay.Points p : day.standings()) {
        s.box(88, cy - 32, 1742, 65, 16, card);
        badge(p.team, 146, cy, 48);
        left(p.team.name(en), 223, cy, 705, 30, ink);
        right(p.scored + " / " + p.allowed, 1350, cy, 235, 30, ink);
        right(String.format(Locale.US, "%+d", p.differential()), 1555, cy, 140, 30, ink);
        right("" + p.points, 1777, cy, 150, 35, blue);
        cy += 74;
      }
    } else
      for (int i = 0; i < day.games.size(); i++) {
        ParallelDay.Track track = day.games.get(i);
        Match m = track.game;
        int[] score = track.at(day.elapsed);
        float x = 88 + i % 2 * 888, y = 258 + i / 2 * 318;
        panelBox(x, y, 852, 292, 32);
        left(m.league.label(en), x + 37, y + 44, 495, 26, muted);
        right(Dates.format(m.start, "yyyy/MM/dd"), x + 813, y + 44, 250, 25, muted);
        for (int side = 0; side < 2; side++) {
          float cy = y + 123 + side * 99;
          badge(m.team(side), x + 79, cy, 72);
          left(m.team(side).name(en), x + 149, cy, 487, 36, ink);
          right("" + score[side], x + 807, cy, 135, 55, ink);
        }
      }
    s.box(89, 913, 1740, 8, 4, soft);
    if (day.duration > 0) s.box(89, 913, 1740f * day.elapsed / day.duration, 8, 4, blue);
    footer(
        day.playing ? Icon.PLAY : Icon.PAUSE,
        day.playing ? t("播放中", "Playing") : t("已暂停", "Paused"),
        hint(Icon.LEFTRIGHT, "得分节点", "Scoring play"),
        hint(Icon.OK, "播放或暂停", "Play / pause"),
        hint(Icon.UP, "从头开始", "Restart"),
        day.canRank()
            ? hint(
                Icon.UPDOWN,
                day.showPoints ? "下键比分" : "下键积分",
                day.showPoints ? "Down · Scores" : "Down · Points")
            : null,
        hint(Icon.RETURN, "返回", "Back"));
  }
}
