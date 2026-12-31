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

  boolean moveOnHome(Deck.Key key, long now) {
    int i = ui.screen.cursor;
    if (key == UP) {
      if (i == TOOLS || i < COLUMNS && ui.screen.game == null) {
        d.tabs.top(now);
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
        ui.t("查找", "Search"),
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
        ui.t("编辑同屏", "Edit multiview"),
        ui.t("固定场次，选择双场、主副屏或六格", "Pin games and choose a layout"),
        () -> ui.open(View.WALL));
    ui.row(
        Icon.PULSE,
        ui.t("赛场动态", "Game alerts"),
        ui.t("反超、决胜时刻、红牌与比分变化", "Scores, lead changes and red cards"),
        ui.personal.unread() + ui.t(" 未读", " new"),
        () -> ui.open(View.UPDATES));
    ui.row(
        Icon.DIRECTOR,
        ui.t("智能导播", "Smart rotation"),
        ui.t("直播优先 · 关键时段停留", "Live games first · Hold close finishes"),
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
    if (ui.replay.games.size() < 2) ParallelDemo.options(ui);
    if (ui.replay.games.size() < 2)
      ui.action(
          Icon.HISTORY,
          ui.t("添加已结束的比赛", "Add a completed game"),
          ui.replay.games.size() + " / 2",
          () -> {
            ui.close();
            d.go(1, System.currentTimeMillis());
            d.timeline.bar = 1;
          });
    else
      ui.action(
          Icon.PLAY,
          ui.t("同步开始", "Start together"),
          ui.t("比赛 → 比赛详情 → 观赛中心", "Games → Game details → Center"),
          () -> {
            if (ui.replay.games.size() < 2) {
              d.message(
                  ui.t("至少 2 场已完赛比赛", "Minimum 2 completed games"), System.currentTimeMillis());
              return;
            }
            ui.replay.reset();
            ui.open(View.PLAY);
          });
    if (ui.replay.games.size() >= 2) ParallelDemo.options(ui);
    for (ParallelDay.Track tr : ui.replay.games)
      ui.action(
                  Icon.DELETE,
                  ui.pair(tr.game),
                  ui.t("确认移除", "OK to remove"),
                  () -> {
                    ui.replay.toggle(tr.game, null);
                    ui.rebuild();
                  })
              .game =
          tr.game;
    if (ui.replay.canAdd(d, s.game))
      ui.action(
                  Icon.HISTORY,
                  ui.t("添加当前比赛", "Add this game"),
                  ui.pair(s.game),
                  () -> ui.addReplay(s.game))
              .game =
          s.game;
  }

  void addReplay(Match m) {
    boolean removed = ui.replay.index(m.key) >= 0;
    boolean success =
        (removed || ui.replay.canAdd(d, m)) && ui.replay.toggle(m, d.boards.details(m));
    d.message(
        success
            ? (removed ? ui.t("已移除", "Removed") : ui.t("已加入平行比赛日", "Added to parallel matchday"))
            : ui.replay.games.size() == 4
                ? ui.t("最多四场", "Four-game limit")
                : ui.t("得分记录不完整", "Incomplete scoring record"),
        System.currentTimeMillis());
    ui.rebuild();
  }

  void wall(Screen s) {
    if (s.view == View.SLOT) {
      ui.title = ui.t("选择场次", "Pick a game");
      ui.caption = ui.t("位置 ", "Slot ") + (s.option + 1);
      String pin = s.option < d.library.pins.size() ? d.library.pins.get(s.option) : "";
      Match replacing = d.boards.match(pin);
      if (replacing != null) ui.caption += "   ·   " + ui.pair(replacing);
      if (!pin.isEmpty())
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
        int from = d.library.pins.indexOf(m.key);
        ui.row(
                    Icon.ARENA,
                    ui.pair(m),
                    from >= 0
                        ? ui.t("已固定在 ", "Pinned in ") + (from + 1)
                        : m.league.label(d.english) + "   " + Dates.stamp(m.start, d.english),
                    m.displayScore(),
                    () -> {
                      Runnable assign =
                          () -> {
                            d.library.assign(s.option, m.key);
                            d.changed = true;
                            ui.back();
                          };
                      if (from >= 0 && from != s.option
                          || replacing != null && !pin.equals(m.key)) {
                        d.menu.start(Icon.LAYOUT, ui.pair(m));
                        d.menu.add(Icon.RETURN, ui.t("取消", "Cancel"), () -> {});
                        d.menu.add(
                                    Icon.SWAP,
                                    (from < 0
                                            ? ""
                                            : (from + 1) + (replacing == null ? " → " : " ⇄ "))
                                        + (s.option + 1)
                                        + "   "
                                        + (replacing == null
                                            ? ui.t("移动", "Move")
                                            : ui.pair(replacing)),
                                    assign)
                                .visual =
                            ViewingRows.slot(
                                from,
                                s.option,
                                replacing == null ? m : replacing,
                                (from >= 0 ? (from + 1) + (replacing == null ? " → " : " ⇄ ") : "")
                                    + (s.option + 1)
                                    + "   "
                                    + (from < 0
                                        ? ui.t("替换", "Replace")
                                        : replacing == null
                                            ? ui.t("移动", "Move")
                                            : ui.t("交换", "Swap")),
                                false);
                      } else assign.run();
                    })
                .game =
            m;
      }
      return;
    }
    ui.title = ui.t("编辑同屏", "Edit multiview");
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
        ui.t("本次打开", "Open once"),
        ui.t("保留默认首页", "Keep home layout"),
        () -> {
          ui.close();
          d.showWall();
        });
    for (int i = 0; i < d.library.capacity(); i++) {
      final int slot = i;
      Match m = i < d.library.pins.size() ? d.boards.match(d.library.pins.get(i)) : null;
      Row pinRow =
          ui.action(
              Icon.STAR,
              (i + 1) + "   " + (m == null ? ui.t("自动填充", "Auto") : ui.pair(m)),
              m == null ? ui.t("确认固定比赛", "OK to choose a game") : m.league.label(d.english),
              () -> {
                ui.open(View.SLOT);
                ui.screen.option = slot;
                ui.rebuild();
              });
      pinRow.game = m;
      pinRow.visual =
          ViewingRows.slot(
              -1,
              slot,
              m,
              (i + 1) + "   " + (m == null ? ui.t("自动填充", "Auto") : ui.t("已固定", "Pinned")),
              m == null);
    }
    ui.action(
        Icon.PIN,
        ui.t("设为首页", "Set as home"),
        ui.t("多场同屏", "Multiview"),
        () -> {
          d.setLayout(1, System.currentTimeMillis());
          d.changed = true;
          ui.rebuild();
        });
  }
}
