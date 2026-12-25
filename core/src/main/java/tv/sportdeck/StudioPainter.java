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
    if (screen.view == View.AVAILABILITY
        && ui.selected() != null
        && ui.selected().reports != null) {
      new AvailabilityPanel(s, d, now).draw(ui);
      return;
    }
    if (ui.replaying()) {
      parallel();
      return;
    }
    playerLabel(ui.title, 88, 188, 655, 57, LEFT);
    boolean filtered = screen.view == View.NBA && screen.matches >= 0;
    if (filtered) {
      String label =
          screen.option == 0
              ? t("全部得分", "All plays")
              : screen.option == 1
                  ? t("关键回合", "Clutch")
                  : screen.option > Math.max(4, screen.game.period) + 1
                      ? t("连续得分", "Runs")
                      : LeadPlot.label(screen.option - 1);
      s.box(783, 137, 1048, 69, 22, blend(card, blue, .09f));
      heading(Icon.LEFTRIGHT, label, 809, 172, 228, 25, blue);
      mid(screen.option == 0 ? t("全场", "Full game") : ui.caption, 1343, 172, 561, 24, ink);
      right(
          screen.matches + t(" 条", screen.matches == 1 ? " play" : " plays"),
          1805,
          172,
          149,
          25,
          blue);
      heading(Icon.FILTER, t("左右切换 · 含全场", "Left / right · All plays"), 88, 278, 636, 26, muted);
    } else left(ui.caption, 88, 278, 666, 29, muted);
    if (screen.view == View.UNITS)
      right(
          screen.option == 1 ? t("在场 / 离场", "On / Off") : t("时间    净胜", "Time    +/-"),
          1810,
          121,
          456,
          20,
          muted);
    if (screen.view == View.MATCH && ui.selected() != null)
      mid(ui.selected().section, 415, 372, 536, 23, blue);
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
      float x = 784, y = filtered ? 224 + (i - begin) * 105 : 145 + (i - begin) * 116, w = 1046;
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
        ui.tip.isEmpty() ? "" : filtered ? t("切换节次", "Change period") : ui.tip,
        ui.rows.size() > 1 ? hint(Icon.UPDOWN, "选择", "Select") : null,
        horizontalHint(),
        confirmHint(ui.selected()),
        hint(Icon.RETURN, "返回", "Back"));
  }

  private Hint horizontalHint() {
    if (screen.view == View.FIND && screen.cursor == 0 && !ui.personal.shelf.isEmpty())
      return ui.personal.shelf.size() > 1 ? hint(Icon.LEFTRIGHT, "最近浏览", "Recent") : null;
    if (!ui.tip.isEmpty()) return hint(Icon.LEFTRIGHT, "切换", "Switch");
    return ui.rows.size() > 7 ? hint(Icon.LEFTRIGHT, "翻页", "Page") : null;
  }

  private Hint confirmHint(Row row) {
    if (row == null || row.select == null) return null;
    if (screen.view == View.TARGET) {
      if (row.icon == Icon.CHECK) return hint(Icon.OK, "取消追踪", "Stop tracking");
      if (d.library.goals.containsKey(screen.subject.key))
        return hint(Icon.OK, "更换目标", "Switch target");
      return hint(Icon.OK, "追踪", "Track");
    }
    if (screen.view == View.FIND && row.subject != null) return hint(Icon.OK, "操作", "Actions");
    return hint(Icon.OK, "打开", "Open");
  }

  private void feature(Row row) {
    if (screen.view == View.TONIGHT) {
      Icon.CLOCK.draw(s, 413, 497, 93, blue);
      mid(ui.caption, 413, 643, 572, 34, ink);
      mid(ui.coverage(), 413, 737, 558, 27, muted);
      return;
    }

    if (screen.view == View.FIND && !ui.personal.shelf.isEmpty()) {
      for (int j = 0; j < ui.personal.shelf.size(); j++) {
        Subject item = ui.personal.shelf.get(j);
        float x = 211 + j * 202;
        boolean chosen = screen.cursor == 0 && screen.option == j;
        s.box(x - 92, 489, 184, 217, 25, chosen ? blend(card, blue, .32f) : soft);
        if (item.player != null) {
          if (portrait(item.league, item.player, x, 563, 111) != Portrait.READY)
            Icon.JERSEY.draw(s, x, 563, 68, muted);
        } else if (item.team != null) badge(item.team, x, 563, 99);
        else Icon.CUP.draw(s, x, 563, 67, muted);
        playerLabel(item.name(en), x, 660, 165, 24, CENTER);
      }
      if (row != null) mid(row.name, 413, 803, 567, 28, ink);
      return;
    }
    if (screen.view == View.WALL) {
      int n = d.library.capacity();
      for (int i = 0; i < n; i++) {
        WallLayout slot = new WallLayout(n, i);
        float x = 121 + (slot.x - 88) * .335f, y = 489 + (slot.y - 279) * .335f;
        float width = slot.width * .335f, height = slot.height * .335f;
        boolean chosen = i == screen.cursor - 2;
        s.box(x, y, width, height, 15, chosen ? blue : soft);
        boolean pinned = i < d.library.pins.size() && !d.library.pins.get(i).isEmpty();
        centered(
            pinned ? Icon.PIN : Icon.GRID,
            String.valueOf(i + 1),
            x + width / 2,
            y + height / 2,
            width - 16,
            30,
            chosen ? bg : ink);
      }
      mid(ui.rows.get(0).value, 413, 807, 544, 31, ink);
      return;
    }
    Match.Detail detail = d.boards.details(screen.game);
    if (detail == null && screen.data != null) detail = screen.data.detail;
    if (screen.view == View.PREVIEW && detail != null) {
      for (int i = 0; i < 2; i++) {
        Match.Team team = screen.game.teamAt(i);
        float x = 260 + 310 * i;
        badge(team, x, 469, 104);
        teamLabel(team.name(en), x, 563, 286, 29, CENTER, ink);
        Integer rest = screen.data == null ? null : screen.data.rest.get(team.id);
        mid(rest == null ? "—" : rest + t(" 天休息", " rest days"), x, 679, 260, 29, blue);
        mid(
            detail.sides[screen.game.sideAt(i)].starters.size() == (screen.game.nba() ? 5 : 11)
                ? t("首发已公布", "Starters listed")
                : t("首发待定", "Lineup pending"),
            x,
            761,
            275,
            26,
            muted);
      }
      mid(t("同赛事 · 完整休息日", "Full rest days in this competition"), 413, 862, 548, 23, muted);
      return;
    }
    if ((screen.view == View.RECENT || screen.view == View.TARGET)
        && detail != null
        && new ReportEffects(s, d, now).milestone(screen, detail)) return;
    if (row != null && row.unit != null && detail != null) {
      new ReportEffects(s, d, now).unit(screen.game, row.unit, detail);
      return;
    }
    if (screen.view == View.FOOT
        && (screen.option == 0 || screen.interval >= 0)
        && detail != null) {
      pitch(detail.analysis);
      return;
    }
    if (screen.view == View.BRACKET && row != null && row.game != null) {
      bracket(row.game);
      return;
    }
    if (screen.view == View.NBA && row != null && row.play != null) {
      new PlayPanel(s, d, now).play(screen.game, row);
      return;
    }
    if (screen.view == View.FOOT
        && screen.option == 1
        && detail != null
        && PlayPanel.ordered(detail.analysis.shootout)) {
      new PlayPanel(s, d, now).penalties(screen.game, detail.analysis.shootout, screen.cursor);
      return;
    }
    Subject who =
        screen.view == View.RACE
                || screen.view == View.PERSON
                || screen.view == View.RECENT
                || screen.view == View.TARGET
            ? screen.subject
            : row == null ? null : row.subject;
    if (who != null) {
      disc(413, 542, 138, blend(soft, blue, .1f));
      if (who.player != null) {
        if (portrait(who.league, who.player, 413, 542, 264) != Portrait.READY)
          Icon.JERSEY.draw(s, 413, 542, 136, muted);
      } else if (who.team != null) badge(who.team, 413, 542, 274, 208);
      else {
        Trophy trophy = Trophy.find(who.league.key);
        if (trophy == null) Icon.BALL.draw(s, 413, 542, 131, blue);
        else if (who.league == League.LIGUE_1) Trophy.modernCup(s, 413, 542, 214, dark);
        else trophy.draw(s, 413, 542, 214, dark);
      }
      String identity = screen.view == View.SEARCH ? who.meta(en) : who.name(en);
      playerLabel(identity, 413, 756, 568, 42, CENTER);
      mid(
          screen.view == View.RACE
              ? screen.data == null || ui.rows.isEmpty()
                  ? who.meta(en)
                  : who.league.label(en) + "    " + ui.rows.get(0).value
              : d.library.has(who)
                  ? t("已关注", "Following")
                  : screen.view == View.SEARCH ? t("确认查看", "OK for details") : who.meta(en),
          413,
          854,
          563,
          29,
          blue);
      return;
    }
    Match m =
        row != null && row.game != null
            ? row.game
            : screen.view == View.SEARCH
                    || screen.view == View.RACE
                    || screen.view == View.TONIGHT
                    || screen.view == View.REPLAY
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
      badge(m.teamAt(0), 251, 557, 184, 144);
      badge(m.teamAt(1), 576, 557, 184, 144);
      playerLabel(m.teamAt(0).name(en), 251, 681, 270, 32, CENTER);
      playerLabel(m.teamAt(1).name(en), 576, 681, 270, 32, CENTER);
      mid(m.scored() ? m.displayScore() : Dates.format(m.start, "HH:mm"), 413, 770, 563, 62, ink);
      String series = m.context.seriesLabel(m, en);
      mid(
          series.isEmpty() ? Dates.full(m.start, en) + "   ·   " + m.status(en) : series,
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
    new ReportEffects(s, d, now).histogram(a, bucket);
    float halo = d.motion.change("bucket/" + screen.game.key, bucket, 230).ease();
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

      float cx = x + (float) p.x * w / 100, cy = y + (float) p.y * h / 100;
      int color = p.side == 0 ? orange : blue;
      if (bucket >= 0 && p.bucket != bucket) {
        disc(cx, cy, 4, alpha(muted, 75));
        continue;
      }
      if (bucket >= 0 && halo < 1) {
        float r = 10 + 17 * halo;
        s.border(cx - r, cy - r, 2 * r, 2 * r, r, 3, alpha(color, (int) (255 * (1 - halo))));
      }
      if (ui.selected() != null && ui.selected().attempt == p)
        s.border(cx - 20, cy - 20, 40, 40, 20, 3, ink);
      count[p.side]++;
      if (p.side == 0) disc(cx, cy, 7, color);
      else s.box(cx - 6, cy - 6, 12, 12, 1, color);
      if (p.kind.equals("Goal") || p.kind.equals("Penalty - Scored"))
        s.border(cx - 11, cy - 11, 22, 22, 11, 2, ink);
    }
    left("●  " + screen.game.teamAt(0).abbr + "   " + count[0], 136, 859, 224, 26, orange);
    right("■  " + screen.game.teamAt(1).abbr + "   " + count[1], 690, 859, 224, 26, blue);
    mid(t("有坐标", "Located"), 413, 859, 160, 22, muted);
  }

  private void bracket(Match g) {
    mid(g.context.label(en), 413, 410, 559, 33, blue);
    Match next = screen.data == null ? null : CompetitionReports.next(g, screen.data.games);
    for (int i = 0; i < 2; i++) {
      float y = 504 + 132 * i;
      s.box(122, y - 45, 430, 90, 21, soft);
      badge(g.teamAt(i), 170, y, 60);
      left(g.teamAt(i).name(en), 215, y, 260, 26, ink);
      String value =
          g.context.series()
              ? "" + (g.sideAt(i) == 0 ? g.context.home : g.context.away)
              : g.scored() ? "" + g.teamAt(i).score : "–";
      right(value, 529, y, 48, 29, ink);
    }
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
    new ReportEffects(s, d, now).route(g, next);
    if (g.context.series()) mid(g.context.seriesLabel(g, en), 363, 883, 474, 26, blue);
  }

  private void parallel() {
    ParallelDay day = ui.replay;
    left(t("历史模拟", "Historical simulation"), 88, 181, 730, 49, ink);
    boolean projected = day.showPoints && day.canRank();
    if (projected) {
      s.box(844, 147, 445, 67, 13, blend(card, orange, .16f));
      centered(
          Icon.TABLE,
          t("模拟积分", "Simulated points") + "   " + day.elapsed / 60000 + "′",
          1066,
          181,
          415,
          29,
          orange);
    }
    caption(
        day.playing ? Icon.PLAY : Icon.PAUSE,
        projected
            ? (day.playing ? t("回放中", "Playing") : t("已暂停", "Paused"))
            : t("历史模拟", "Historical simulation") + "    ·    " + (day.elapsed / 60000) + "′",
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
          t("所选场次   ·   胜 3 平 1 负 0", "Selected games   ·   W 3, D 1, L 0"),
          90,
          258,
          1110,
          27,
          muted);
      right(t("进球  /  失球", "Goals for  /  against"), 1350, 258, 440, 26, muted);
      right(t("净胜球", "GD"), 1555, 258, 165, 26, muted);
      right(t("积分", "Points"), 1777, 258, 160, 26, blue);
      float cy = 323;
      java.util.List<ParallelDay.Points> ranking = day.standings(), before = day.previous();
      for (ParallelDay.Points p : ranking) {
        s.box(88, cy - 32, 1742, 65, 16, card);
        badge(p.team, 146, cy, 48);
        left(p.team.name(en), 223, cy, 705, 30, ink);
        right(day.change(ranking, before, p.team.id, en), 1042, cy, 115, 27, blue);
        right(p.scored + " / " + p.allowed, 1350, cy, 235, 30, ink);
        right(String.format(Locale.US, "%+d", p.differential()), 1555, cy, 140, 30, ink);
        right("" + p.points, 1777, cy, 150, 35, blue);
        cy += 72;
      }
    } else
      for (int i = 0; i < day.games.size(); i++) {
        ParallelDay.Track track = day.games.get(i);
        Match m = track.game;
        int[] score = day.score(track);
        float x = 88 + i % 2 * 888, y = 258 + i / 2 * 318;
        panelBox(x, y, 852, 292, 32);
        String clock = day.displayClock(track, en);
        left(m.league.label(en) + "   ·   " + clock, x + 37, y + 44, 495, 26, muted);
        right(Dates.full(m.start, en), x + 813, y + 44, 250, 25, muted);
        for (int side = 0; side < 2; side++) {
          float cy = y + 123 + side * 99;
          badge(m.teamAt(side), x + 79, cy, 88, 72);
          left(m.teamAt(side).name(en), x + 149, cy, 487, 36, ink);
          right("" + score[m.sideAt(side)], x + 807, cy, 135, 55, ink);
        }
      }
    new ReplayTicks(s, d, now).draw(day);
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
