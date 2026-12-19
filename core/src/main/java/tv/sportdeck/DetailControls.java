package tv.sportdeck;

import static tv.sportdeck.Deck.*;

import java.util.*;

/** Detail tabs and selectable player or team rows, including ranking tables. */
final class DetailControls {
  private final Deck d;

  DetailControls(Deck d) {
    this.d = d;
  }

  void selectRow(Key key) {
    if (key == Key.BACK) {
      d.pick = -1;
      return;
    }
    int change = key == Key.UP ? -1 : key == Key.DOWN ? 1 : 0;
    if (d.page == Page.DETAIL && d.tab == 1) {
      Match.Detail detail = d.boards.details(d.current());
      if (detail == null) {
        d.pick = -1;
        return;
      }
      int column = d.playerSide * 2 + d.pick / 6;
      int lateral = key == Key.LEFT ? -1 : key == Key.RIGHT ? 1 : 0;
      column = clamp(column + lateral, 4);
      int count = Math.min(12, detail.sides[column / 2].starters.size());
      int start = (column % 2) * 6;
      if (start >= count) return;
      d.playerSide = column / 2;
      d.pick = start + clamp(d.pick % 6 + change, Math.min(6, count - start));
      if (key == Key.OK)
        d.openDirectory(
            d.current().league,
            d.current().team(d.playerSide),
            detail.sides[d.playerSide].starters.get(d.pick));
    } else if (d.page == Page.RANKINGS) {
      List<Rankings.Row> rows = d.rankingRows();
      if (rows.isEmpty()) {
        d.pick = -1;
        return;
      }
      d.pick = clamp(d.pick + change, rows.size());
      Rankings.Row selected = rows.get(d.pick);
      if (key == Key.RIGHT || key == Key.LEFT) d.pickTeam = key == Key.RIGHT;
      if (key == Key.OK)
        d.openDirectory(d.browse.league, selected.team, d.pickTeam ? null : selected.athlete);
    } else {
      Match.Detail info = d.boards.details(d.current());
      if (info == null) {
        d.pick = -1;
        return;
      }
      int index = d.extra % BoxScore.pages(info);
      List<Match.Player> players = BoxScore.visible(info, index);
      if (players.isEmpty()) {
        d.pick = -1;
        return;
      }
      d.pick = clamp(d.pick + change, players.size());
      if (key == Key.OK)
        d.openDirectory(
            d.current().league, d.current().team(BoxScore.side(info, index)), players.get(d.pick));
    }
  }

  int infoCount(Match m) {
    Match.Detail data = d.boards.details(m);
    if (data == null) return 1;
    if (d.tab == 2) return Math.max(1, data.pairs());
    if (d.tab == 1
        && !m.nba()
        && m.state != Match.State.PRE
        && (Formation.positions(data.sides[0]) != null
            || Formation.positions(data.sides[1]) != null)) return 2;
    if (d.tab == 3) return m.scored() ? 2 : 1;
    if (d.tab == 4 && m.state != Match.State.PRE) return BoxScore.pages(data);
    if (d.tab != 0 || m.state == Match.State.PRE) return 1;
    return m.nba() ? 2 : Math.max(1, (data.events.size() + 4) / 5);
  }

  boolean input(int dx, int dy, int pg, boolean ok, long now) {
    if (d.tools) {
      if (dx != 0) d.col = d.video.nextControl(d.col, dx, true, now);
      if (dy > 0) d.tools = false;
      if (ok) {
        if (d.col == 0) return d.back(now);
        if (d.col == DEFAULT_TOOL) {
          d.defaultTab = d.tab;
          d.changed = true;
          d.message(d.tr("单场默认页 · ", "Default tab · ") + Painter.tabLabel(d, d.tab), now);
        } else if (d.col == WATCH_TOOL) {
          d.video.request(d.current(), now);
        } else if (d.col == 4) d.studio.root();
        else if (d.col == 3) d.favoriteToggle(d.current(), now);
        else d.openDirectory(d.current().league, d.current().team(d.col - 1), null);
      }
    } else if (ok
        && d.tab == 1
        && !d.current().nba()
        && d.current().state != Match.State.PRE
        && d.boards.details(d.current()) != null) {
      Match.Detail detail = d.boards.details(d.current());
      d.playerSide = detail.sides[0].starters.isEmpty() ? 1 : 0;
      if (!detail.sides[d.playerSide].starters.isEmpty()) {
        d.pick = 0;
        d.extra = infoCount(d.current()) - 1;
      }
    } else if (ok && d.tab == 4 && d.extra % infoCount(d.current()) >= 2) {
      d.pick = 0;
    } else if (d.profiles && dx != 0) {
      Match.Detail info = d.boards.details(d.current());
      if (info != null && info.player(1 - d.playerSide, d.extra) != null)
        d.playerSide = 1 - d.playerSide;
    } else if (ok
        && d.tab == 2
        && d.boards.details(d.current()) != null
        && d.boards.details(d.current()).pairs() > 0) {
      Match.Detail info = d.boards.details(d.current());
      if (!d.profiles) {
        d.profiles = true;
        d.playerSide = info.player(0, d.extra) == null ? 1 : 0;
      } else {
        if (info.player(d.playerSide, d.extra) == null) d.playerSide = 1 - d.playerSide;
        d.openDirectory(
            d.current().league, d.current().team(d.playerSide), info.player(d.playerSide, d.extra));
      }
    } else if (dy < 0 && (d.tab == 4 || d.tab == 3 || d.profiles) && d.extra > 0) d.extra--;
    else if (dy < 0) {
      d.tools = true;
      d.col = 1;
    } else if (dx != 0) {
      d.profiles = false;
      d.tab = wrap(d.tab + dx, DETAIL_TABS);
      d.extra = 0;
    } else if (ok || dy > 0 || pg != 0)
      d.extra = wrap(d.extra + (pg < 0 ? -1 : 1), infoCount(d.current()));
    return true;
  }
}
