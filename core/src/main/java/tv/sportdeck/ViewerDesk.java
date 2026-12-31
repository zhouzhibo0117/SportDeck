package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;

import java.util.*;

/** Shortcuts keep a competition plus event ID. Never retain a video address or a score. */
final class ViewerDesk {
  private final Deck d;
  String previous = "";
  long start;
  private List<String> priorPins;
  private List<String> savedPins;

  ViewerDesk(Deck d) {
    this.d = d;
  }

  String t(String cn, String en) {
    return d.tr(cn, en);
  }

  void restore(String key, long time) {
    if (key == null
        || !key.matches("[a-z0-9._]+:[0-9]{1,16}")
        || time <= 0
        || League.of(key.substring(0, key.indexOf(':'))) == null) return;
    previous = key;
    start = time;
  }

  void remember(Match game) {
    if (game == null || game.start <= 0) return;
    restore(game.key, game.start);
    d.changed = true;
  }

  static boolean overdue(Match m, long now) {
    return m.state == Match.State.PRE && m.start > 0 && now >= m.start;
  }

  int priority(Match m, long now) {
    if (m.live() && !d.boards.stale(m, now)) return 0;
    if (m.state == Match.State.PRE && m.start >= now - 3600000L && m.start <= now + 43200000L)
      return 1;
    if (m.state == Match.State.FINAL && m.start >= now - 64800000L && m.start <= now) return 2;
    return 3;
  }

  int order(Match m, long now) {
    return 2 * priority(m, now) + (d.favorite(m) || d.library.match(m) ? 0 : 1);
  }

  String pair(Match m) {
    return m.teamAt(0).name(d.english) + "  ·  " + m.teamAt(1).name(d.english);
  }

  void all(long now) {
    List<Match> games = new ArrayList<>(d.homeGames());
    Collections.sort(
        games,
        (a, b) -> {
          int phase = Integer.compare(priority(a, now), priority(b, now));
          if (phase != 0) return phase;
          if (a.state == Match.State.FINAL && b.state == Match.State.FINAL)
            return Long.compare(b.start, a.start);
          if (a.state == Match.State.FINAL || b.state == Match.State.FINAL)
            return a.state == Match.State.FINAL ? 1 : -1;
          return Long.compare(a.start, b.start);
        });
    if (games.isEmpty()) {
      schedule(now);
      return;
    }
    if (games.size() <= 8) {
      group(t("全部比赛", "All games"), games, now);
      return;
    }
    Map<String, List<Match>> groups = new LinkedHashMap<>();
    for (Match m : games) {
      String day =
          Dates.format(m.start, "yyyy").equals(Dates.format(now, "yyyy"))
              ? Dates.relative(m.start, now, d.english)
              : Dates.full(m.start, d.english);
      day += "   ·   " + m.league.label(d.english);
      List<Match> rows = groups.get(day);
      if (rows == null) groups.put(day, rows = new ArrayList<>());
      rows.add(m);
    }
    d.menu.start(Icon.CALENDAR, t("全部比赛", "All games") + "   ·   " + games.size());
    for (Map.Entry<String, List<Match>> entry : groups.entrySet()) {
      List<Match> rows = entry.getValue();
      d.menu
          .add(entry.getKey(), () -> group(entry.getKey(), rows, now))
          .value("" + rows.size())
          .league(rows.get(0).league);
    }
  }

  private void group(String title, List<Match> games, long now) {
    d.menu.start(Icon.GRID, title);
    for (Match m : games) {
      String status =
          ViewerPlayback.hidden(d, m)
              ? m.status(d.english)
              : m.state == Match.State.PRE && !overdue(m, now)
                  ? Dates.format(m.start, "HH:mm")
                  : m.status(d.english) + (m.scored() ? "  " + m.displayScore() : "");
      QuickMenu.Choice choice =
          d.menu
              .add(
                  pair(m),
                  () -> {
                    Match selected = d.boards.match(m.key);
                    if (selected == null || !d.home.includes(m.league)) {
                      d.message(t("赛程已更新，请重新选择", "Schedule changed · select again"), now);
                      return;
                    }
                    d.cursor.selectHero(m.key);
                    d.cursor.leaveRail();
                    d.navigation = false;
                    d.action = 0;
                    d.resetTime(now);
                  })
              .detail(Dates.stamp(m.start, d.english) + "   ·   " + m.league.compact(d.english))
              .value(status)
              .current(d.current() != null && d.current().key.equals(m.key));
      ViewingRows.game(choice, m, status);
    }
    if (d.homeGames().size() > 8)
      d.menu.add(Icon.RETURN, t("重新选择日期或赛事", "Other days and competitions"), () -> all(now));
  }

  void schedule(long now) {
    d.tabs.games(now);
    d.nav = 0;
    d.navigation = false;
    d.timeline.bar = 0;
  }

  void tools(Match target, long now) {
    d.menu.start(Icon.GRID, target == null ? t("看球工具", "Game tools") : pair(target));
    if (d.page == HOME)
      d.menu.add(
          Icon.TABLE,
          t("全部 ", "All ") + d.homeGames().size() + t(" 场比赛", " games"),
          () -> all(now));
    if (target != null) {
      d.menu.add(Icon.ARENA, t("比赛详情", "Game details"), () -> d.openMatch(target));
      if (d.boards.match(target.key) != null && d.home.includes(target.league))
        d.menu.add(Icon.GRID, t("加入同屏", "Pin in multiview"), () -> slots(target, now));
      d.menu.add(
          Icon.WATCH, t("防剧透与播放", "Spoilers & playback"), () -> ViewerPlayback.menu(d, target));
      d.menu.add(
          Icon.INSIGHTS,
          t("比赛解读与关注", "Game insights and follows"),
          () -> MatchExtras.menu(d, target));
      if (d.studio.replay.index(target.key) >= 0 || d.studio.replay.canAdd(d, target))
        d.menu.add(
            Icon.TIMER,
            d.studio.replay.index(target.key) < 0
                ? t("加入平行比赛日", "Add to parallel matchday")
                : t("移出平行比赛日", "Remove from parallel matchday"),
            () -> d.studio.addReplay(target));
    }
    if (d.page == HOME) {
      d.menu.add(Icon.CALENDAR, t("前后赛程", "Schedule and results"), () -> schedule(now));
    }
    d.menu.add(Icon.BELL, t("错过了什么", "Catch up"), () -> MatchExtras.recap(d));
    d.menu.add(Icon.SEARCH, t("查找", "Search"), () -> d.studio.open(Studio.View.FIND));
    d.menu.add(Icon.CENTER_HUB, t("观赛中心", "Game Center"), d.studio::root);
    recent(now);
  }

  void recent(long now) {
    if (previous.isEmpty()) return;
    Match game = d.boards.match(previous);
    d.menu
        .add(Icon.HISTORY, t("回到刚才那场", "Last game"), () -> resume(now))
        .detail(game == null ? Dates.stamp(start, d.english) : pair(game));
    d.menu.add(
        Icon.DELETE,
        t("清除上次比赛", "Forget last game"),
        () -> {
          start = 0;
          previous = "";
          d.changed = true;
        });
  }

  void resume(long now) {
    if (previous.isEmpty()) return;
    Match game = d.boards.match(previous);
    if (game != null) {
      d.visit(game);
      return;
    }
    League league = League.of(previous.substring(0, previous.indexOf(':')));
    d.timeline.jump(league, Dates.format(start, "yyyyMMdd"), now);
    d.timeline.wanted = previous;
    d.message(t("正在查找之前的比赛", "Looking up your previous game"), now);
  }

  void slots(Match m, long now) {
    List<String> pins = d.library.pins;
    d.menu.start(Icon.PIN, t("选择同屏位置", "Select a multiview slot"));
    for (int i = 0; i < d.library.capacity(); i++) {
      final int slot = i;
      String key = i < pins.size() ? pins.get(i) : "";
      Match old = d.boards.match(key);
      d.menu
              .add(
                  (i + 1)
                      + "   "
                      + (key.isEmpty()
                          ? t("空位", "Empty")
                          : old == null ? t("原场次已离开赛程", "Off board") : pair(old)),
                  () -> {
                    if (d.boards.match(m.key) == null || !d.home.includes(m.league)) {
                      d.message(t("比赛不在当前首页", "Game no longer on Home"), now);
                      return;
                    }
                    priorPins = new ArrayList<>(pins);
                    d.library.assign(slot, m.key);
                    savedPins = new ArrayList<>(pins);
                    d.changed = true;
                    d.menu.start(Icon.CHECK, t("已加入同屏", "Pinned in multiview"));
                    d.menu.add(Icon.CHECK, t("完成", "Done"), () -> {});
                    d.menu.add(Icon.RETURN, t("撤销", "Undo"), this::undo);
                  })
              .current(m.key.equals(key))
              .visual =
          ViewingRows.slot(
              pins.indexOf(m.key),
              i,
              old,
              (i + 1)
                  + "   "
                  + (key.isEmpty()
                      ? t("空位", "Empty")
                      : old == null
                          ? t("已离开赛程", "Off board")
                          : m.key.equals(key) ? t("当前", "Current") : t("已固定", "Pinned")),
              key.isEmpty());
    }
    if (priorPins != null && pins.equals(savedPins))
      d.menu.add(Icon.RETURN, t("撤销上次调整", "Undo last pin"), this::undo);
  }

  private void undo() {
    if (priorPins == null || !d.library.pins.equals(savedPins)) return;
    d.library.pins.clear();
    d.library.pins.addAll(priorPins);
    savedPins = priorPins = null;
    d.changed = true;
  }

  boolean atOrigin() {
    if (d.directory.current == null && d.studio.screen == null) return false;
    if (d.page == DETAIL && d.held != null) return true;
    for (Visit v : d.visits) if (v.base == DETAIL && v.game != null) return true;
    return false;
  }

  void origin(long now) {
    if (!atOrigin()) return;
    Visit root = null;
    for (Visit v : d.visits) if (v.base == DETAIL && v.game != null) root = v;
    if (root != null) {
      while (d.visits.pop() != root) {
        /* discard only descendants */
      }
      root.restore(d);
    }
    d.studio.close();
    d.directory.current = d.directory.parent = null;
    d.navigation = false;
    d.pick = -1;
    d.reconcile(now);
  }
}
