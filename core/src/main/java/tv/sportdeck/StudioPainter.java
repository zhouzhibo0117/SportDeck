package tv.sportdeck;

import static tv.sportdeck.Studio.*;
import static tv.sportdeck.Surface.*;

import java.util.*;

/** The selected row and the feature panel share one focus target. */
final class StudioPainter extends Painter {
  private final Studio ui;
  private final Screen screen;
  private final CenterRows rows;

  StudioPainter(Surface surface, Deck deck, long now) {
    super(surface, deck, now);
    ui = d.studio;
    screen = ui.screen;
    rows = new CenterRows(surface, deck, now);
  }

  void draw(AtlasPainter map) {
    if (screen.bracket != null && screen.bracket.mode == BracketView.TREE) {
      new BracketPainter(s, d, now).draw(screen.bracket);
      return;
    }
    if (map == null)
      s.gradient(
          0,
          0,
          1920,
          720,
          false,
          new int[] {blend(bg, blue, dark ? .09f : .08f), bg},
          new float[] {0, 1});
    rows.heading();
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
    if (screen.view == View.FIND) heading(Icon.SEARCH, ui.title, 88, 188, 655, 54, ink);
    else playerLabel(ui.title, 88, 188, 655, 57, LEFT);
    boolean header = CenterRows.hasHeader(ui);
    boolean filtered = screen.view == View.NBA && header;
    if (filtered) {
      String label =
          screen.option == 0
              ? t("全部得分", "All scoring plays")
              : screen.option == 1
                  ? t("关键回合", "Clutch")
                  : screen.option > Math.max(4, screen.game.period) + 1
                      ? t("连续得分", "Runs")
                      : LeadPlot.label(screen.option - 1);
      s.box(783, 137, 1048, 69, 22, blend(card, blue, .09f));
      heading(Icon.LEFTRIGHT, label, 809, 172, 228, 25, ink);
      mid(screen.option == 0 ? t("全场", "Full game") : ui.caption, 1343, 172, 561, 24, ink);
      right(
          screen.matches + t(" 条", screen.matches == 1 ? " play" : " plays"),
          1805,
          172,
          149,
          25,
          muted);
      heading(
          Icon.FILTER,
          t("左右切换 · 含全场", "Left / right · Includes full game"),
          88,
          278,
          636,
          26,
          muted);
    } else if (screen.view == View.FIND) {
      left(t("球队、球员和比赛", "Teams, players and games"), 88, 269, 655, 29, muted);
    } else if (screen.view == View.SEARCH) {
      FindPanels.filters(this, ui.personal.searchCounts, screen.option, screen.error);
    } else left(rows.caption(), 88, 278, 666, 29, muted);
    if (screen.view == View.UNITS) MatchVisuals.unitHeader(this, screen.option == 1);
    if (header && screen.extra instanceof ShotZones)
      MatchVisuals.zoneHeader(this, ((ShotZones) screen.extra).game);
    int count = ui.pageSize(), begin = screen.cursor / count * count;
    right(
        (begin / count + 1) + "  /  " + Math.max(1, (ui.rows.size() + count - 1) / count),
        1628,
        84,
        287,
        26,
        muted);
    panelBox(88, 344, 650, 580, 38);
    feature(ui.selected());
    rows.draw(begin, header);
    footer(
        ui.tip.isEmpty() ? Icon.INFO : Icon.LEFTRIGHT,
        ui.tip.isEmpty() || screen.view == View.FOLLOW && screen.cursor == 0
            ? ""
            : filtered ? t("切换节次", "Change period") : ui.tip,
        ui.rows.size() > 1 ? hint(Icon.UPDOWN, "选择", "Select") : null,
        horizontalHint(),
        screen.bracket != null && screen.bracket.mode != BracketView.GAMES && ui.rows.size() > count
            ? hint(Icon.GRID, "频道键翻页", "CH ± Page")
            : null,
        confirmHint(ui.selected()),
        hint(Icon.RETURN, "返回", "Back"));
  }

  private Hint horizontalHint() {
    if (screen.view == View.FOLLOW && screen.cursor == 0)
      return hint(Icon.LEFTRIGHT, "选择操作", "Choose tool");
    if (screen.view == View.FIND && screen.cursor == 0 && !ui.personal.shelf.isEmpty())
      return ui.personal.shelf.size() > 1 ? hint(Icon.LEFTRIGHT, "最近浏览", "Recent") : null;
    if (screen.bracket != null && screen.bracket.mode != BracketView.GAMES)
      return hint(Icon.LEFTRIGHT, "切换赛季", "Season");
    if (!ui.tip.isEmpty()) return hint(Icon.LEFTRIGHT, "切换", "Switch");
    return ui.rows.size() > ui.pageSize() ? hint(Icon.LEFTRIGHT, "翻页", "Page") : null;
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
    if (row != null && row.aside != null && row.aside.draw(this)) return;
    if (screen.view == View.COMPARE && screen.query instanceof PlayerCompare.Pair) {
      new ComparisonPanel(s, d, now).draw(screen);
      return;
    }
    if (screen.view == View.TITLE_PATH
        && screen.subject != null
        && screen.subject.team != null
        && row != null
        && row.icon != Icon.SHIELD
        && row.icon != Icon.LOADING
        && row.icon != Icon.SYNC) {
      CrestBadges.champion(this, screen.league, screen.subject.team, screen.year,
          !d.navigation, 413, 548, 218);
      teamLabel(screen.subject.team.name(en), 413, 717, 552, 37, CENTER, ink);
      centered(row.icon, row.name, 413, 814, 552, 29, ink);
      mid(row.note, 413, 870, 558, 24, muted);
      return;
    }
    if (screen.extra != null && screen.extra.preview(new ExtraPainter(s, d, now), row)) return;
    if (screen.view == View.TONIGHT && (row == null || row.game == null)) {
      FindPanels.evening(this, screen.window);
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
    if (detail == null && screen.data != null)
      detail = d.library.playback.detail(screen.game, screen.data.detail);
    if (screen.view == View.PREVIEW && detail != null) {
      for (int i = 0; i < 2; i++) {
        Match.Team team = screen.game.teamAt(i);
        float x = 260 + 310 * i;
        badge(team, x, 469, 104);
        teamLabel(team.name(en), x, 563, 286, 29, CENTER, ink);
        Integer rest = screen.data == null ? null : screen.data.rest.get(team.id);
        mid(rest == null ? "—" : rest + t(" 天休息", " rest days"), x, 679, 260, 29, ink);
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
    if (screen.bracket != null) {
      new BracketPainter(s, d, now).feature(screen.bracket, row);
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
    if (new CenterAside(s, d, now, rows).preview(row)) return;
    if (row == null) return;
    disc(413, 540, 123, blend(soft, blue, .15f));
    if (row.icon == Icon.LOADING) loadingGlyph(413, 540, 126, blue);
    else row.icon.draw(s, 413, 540, 126, blue);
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
      int color = GameChart.bySide(this, screen.game, p.side);
      if (bucket >= 0 && p.bucket != bucket) {
        disc(cx, cy, 4, alpha(muted, 75));
        continue;
      }
      if (bucket >= 0 && halo < 1) {
        float r = 10 + 17 * halo;
        s.border(cx - r, cy - r, 2 * r, 2 * r, r, 3, alpha(color, (int) (255 * (1 - halo))));
      }
      if (ui.selected() != null && ui.selected().attempt == p)
        s.border(cx - 18, cy - 18, 36, 36, 5, 3, ink);
      count[p.side]++;
      if (p.side == 0) disc(cx, cy, 7, color);
      else s.box(cx - 6, cy - 6, 12, 12, 1, color);
      if (EventNames.scored(p.kind))
        s.border(cx - 11, cy - 11, 22, 22, 11, 2, ink);
    }
    left(
        "●  " + screen.game.teamAt(0).scoreLabel(en) + "   " + count[0],
        136,
        843,
        224,
        26,
        GameChart.team(this, screen.game, 0));
    right(
        "■  " + screen.game.teamAt(1).scoreLabel(en) + "   " + count[1],
        690,
        843,
        224,
        26,
        GameChart.team(this, screen.game, 1));
    mid(t("有坐标", "Mapped"), 413, 843, 160, 22, muted);
    mid(t("外圈表示进球", "Ring = goal"), 413, 883, 520, 23, muted);
  }

  private void parallel() {
    ParallelDay day = ui.replay;
    left(
        day.demo
            ? t("末轮争冠演示 · 仅四队", "Title race demo · 4 teams")
            : t("历史模拟", "Historical simulation"),
        88,
        181,
        730,
        49,
        ink);
    boolean protectedGame = day.masked(d);
    boolean projected = !protectedGame && day.showPoints && day.canRank();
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
            : (day.demo ? t("虚构数据", "Fictional data") : t("历史模拟", "Historical simulation"))
                + "    ·    "
                + (day.elapsed / 60000)
                + "′",
        1831,
        181,
        1000,
        32,
        muted,
        RIGHT,
        true,
        false);
    if (projected) {
      left(
          day.demo
              ? t("模拟初始积分 · A、B 各 70，C、D 各 40", "Demo · A & B start on 70, C & D on 40")
              : t("所选场次   ·   胜 3 平 1 负 0", "Selected games   ·   W 3, D 1, L 0"),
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
        ReplayTicks.teamTracks(this, day, p.team, cy);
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
        float x = 88 + i % 2 * 888, y = (day.games.size() <= 2 ? 412 : 258) + i / 2 * 318;
        panelBox(x, y, 852, 292, 32);
        ReplayTicks.marker(this, i, x + 50, y + 44);
        boolean protectedScore = ViewerPlayback.hidden(d, m);
        String clock = protectedScore ? t("防剧透", "Score hidden") : day.displayClock(track, en);
        left(
            (day.demo ? t("末轮", "Final day") : m.league.label(en)) + "   ·   " + clock,
            x + 90,
            y + 44,
            455,
            26,
            muted);
        right(
            day.demo ? t("数据演示", "Demo") : Dates.full(m.start, en),
            x + 813,
            y + 44,
            250,
            25,
            muted);
        for (int side = 0; side < 2; side++) {
          float cy = y + 123 + side * 99;
          badge(m.teamAt(side), x + 79, cy, 88, 72);
          left(m.teamAt(side).name(en), x + 149, cy, 487, 36, ink);
          right(protectedScore ? "–" : "" + score[m.sideAt(side)], x + 807, cy, 135, 55, ink);
        }
      }
    new ReplayTicks(s, d, now).draw(day, protectedGame);
    footer(
        day.playing ? Icon.PLAY : Icon.PAUSE,
        day.playing ? t("播放中", "Playing") : t("已暂停", "Paused"),
        protectedGame ? hint(Icon.LEFTRIGHT, "前后一分钟", "Skip 1 min") : hint(Icon.LEFTRIGHT, "得分节点", "Scoring play"),
        hint(Icon.OK, "播放或暂停", "Play / pause"),
        hint(Icon.UP, "从头开始", "Restart"),
        !protectedGame && day.canRank()
            ? hint(
                Icon.UPDOWN,
                day.showPoints ? "下键比分" : "下键积分",
                day.showPoints ? "Down · Scores" : "Down · Points")
            : null,
        hint(Icon.RETURN, "返回", "Back"));
  }
}
