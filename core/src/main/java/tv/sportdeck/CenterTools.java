package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Studio.*;

/** Game Center grid, multiview slots and parallel replay controls. */
final class CenterTools {
  private final Studio ui;
  private final Deck d;

  CenterTools(Studio ui) {
    this.ui = ui;
    d = ui.d;
  }

  boolean moveOnHome(Deck.Key key) {
    int i = ui.screen.cursor;
    if (key == UP) {
      if (i == TOOLS || i < COLUMNS && ui.screen.game == null) {
        d.nav = Deck.SECTIONS.indexOf(Deck.Page.STUDIO);
        d.navigation = true;
      } else if (i < COLUMNS) {
        ui.screen.option = i;
        ui.screen.cursor = TOOLS;
      } else ui.screen.cursor = i - COLUMNS;
    } else if (key == DOWN) {
      if (i == TOOLS) ui.screen.cursor = ui.screen.option;
      else if (i < COLUMNS) ui.screen.cursor = i + COLUMNS;
    } else if (key == LEFT || key == RIGHT) {
      int step = key == RIGHT ? 1 : -1;
      if (i < TOOLS && i % COLUMNS + step >= 0 && i % COLUMNS + step < COLUMNS)
        ui.screen.cursor += step;
    } else if (key == NEXT || key == PREV) {
      ui.screen.cursor = key == NEXT ? TOOLS - 1 : 0;
    } else return false;
    return true;
  }

  void home() {
    ui.title = ui.t("观赛中心", "Game Center");
    ui.caption = ui.t("我的赛场", "My games");
    ui.action(
        Icon.SEARCH,
        ui.t("搜索", "Search"),
        ui.t("球队、球员、赛事和历史比赛", "Teams, players, leagues and results"),
        () -> ui.open(View.FIND));
    ui.row(
        Icon.STAR,
        ui.t("管理关注", "Following"),
        ui.t("跨赛事跟队，追踪喜欢的球员", "Manage teams and players"),
        "" + d.library.following.size(),
        () -> ui.open(View.FOLLOW));
    ui.action(
        Icon.GRID,
        ui.t("编辑同屏", "Customize multiview"),
        ui.t("固定场次，选择双场、主副屏或六格", "Pin games and choose a layout"),
        () -> ui.open(View.WALL));
    ui.row(
        Icon.PULSE,
        ui.t("赛场动态", "Game alerts"),
        ui.t("反超、决胜时刻、红牌与比分变化", "Scores, lead changes and red cards"),
        "" + d.moments.entries.size(),
        () -> ui.open(View.UPDATES));
    ui.row(
        Icon.DIRECTOR,
        ui.t("智能导播", "Smart rotation"),
        ui.t("自动导播模式下优先直播，决胜时停留", "Stay with close finishes"),
        ui.on(d.library.smart),
        () -> {
          d.library.smart = !d.library.smart;
          d.changed = true;
          ui.rebuild();
        });
    ui.action(
        Icon.HISTORY,
        ui.t("平行比赛日", "Parallel matchday"),
        ui.t("按比赛分钟同步回看 2–4 场", "Replay 2–4 games in sync"),
        () -> ui.open(View.REPLAY));
    if (ui.screen.game != null) {
      Match m = ui.screen.game;
      ui.action(Icon.INSIGHTS, ui.t("比赛分析", "Match center"), ui.pair(m), () -> ui.match(m));
    }
  }

  void replay(Screen s) {
    ui.title = ui.t("平行比赛日", "Parallel matchday");
    ui.caption = ui.t("按比赛分钟对齐", "Aligned by elapsed game time");
    ui.action(
        Icon.PLAY,
        ui.t("同步开始", "Start together"),
        ui.t("从历史比赛详情的观赛中心添加场次", "Add games from the Game Center in a past match"),
        () -> {
          if (ui.replay.games.size() < 2) {
            d.message(
                ui.t("请至少添加两场已完赛比赛", "Add at least two finished games"),
                System.currentTimeMillis());
            return;
          }
          ui.replay.reset();
          ui.open(View.PLAY);
        });
    for (ParallelDay.Track tr : ui.replay.games)
      ui.action(
          Icon.DELETE,
          ui.pair(tr.game),
          ui.t("确认移除", "OK to remove"),
          () -> {
            ui.replay.toggle(tr.game, null);
            ui.rebuild();
          });
    if (s.game != null && s.game.state == Match.State.FINAL && ui.replay.index(s.game.key) < 0)
      ui.action(
          Icon.HISTORY,
          ui.t("添加当前比赛", "Add this game"),
          ui.pair(s.game),
          () -> ui.addReplay(s.game));
  }

  void wall(Screen s) {
    if (s.view == View.SLOT) {
      ui.title = ui.t("选择场次", "Pick a game");
      ui.caption = ui.t("位置 ", "Slot ") + (s.option + 1);
      ui.action(
          Icon.DELETE,
          ui.t("释放位置", "Unpin this slot"),
          ui.t("按赛程自动填充", "Fill automatically"),
          () -> {
            d.library.assign(s.option, "");
            d.changed = true;
            ui.back();
          });
      for (Match m : d.homeGames()) {
        ui.row(
                    Icon.ARENA,
                    ui.pair(m),
                    m.league.label(d.english) + "   " + Dates.format(m.start, "MM/dd HH:mm"),
                    m.score(),
                    () -> {
                      d.library.assign(s.option, m.key);
                      d.changed = true;
                      ui.back();
                    })
                .game =
            m;
      }
      return;
    }
    ui.title = ui.t("编辑同屏", "Multiview");
    ui.caption = ui.t("选中位置更换比赛", "Choose a slot to pin a game");
    String[] layouts = {
      ui.t("六场", "Six games"), ui.t("双场", "Side by side"), ui.t("一大两小", "One + two")
    };
    ui.row(
        Icon.GRID,
        ui.t("更换布局", "Switch layout"),
        ui.t("切换布局保留已固定比赛", "Keep pins when changing layouts"),
        layouts[d.library.layout],
        () -> {
          d.library.layout = (d.library.layout + 1) % 3;
          d.changed = true;
          ui.rebuild();
        });
    ui.action(
        Icon.SCREEN,
        ui.t("打开同屏", "Show multiview"),
        ui.t("设为默认首页", "Set as home layout"),
        () -> {
          ui.close();
          d.showWall();
        });
    for (int i = 0; i < d.library.capacity(); i++) {
      final int slot = i;
      Match m = i < d.library.pins.size() ? d.boards.match(d.library.pins.get(i)) : null;
      ui.action(
                  Icon.STAR,
                  (i + 1) + "   " + (m == null ? ui.t("自动填充", "Auto") : ui.pair(m)),
                  m == null ? ui.t("确认固定比赛", "OK to choose a game") : m.league.label(d.english),
                  () -> {
                    ui.open(View.SLOT);
                    ui.screen.option = slot;
                    ui.rebuild();
                  })
              .game =
          m;
    }
  }
}
