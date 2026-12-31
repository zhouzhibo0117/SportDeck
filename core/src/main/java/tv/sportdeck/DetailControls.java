package tv.sportdeck;

import static tv.sportdeck.Deck.*;

import java.util.*;

/** Detail tabs and selectable player or team rows, including ranking tables. */
final class DetailControls {
  private final Deck d;
  long revealAt;
  boolean periods;
  private String homePerspective = "";
  private Match storyGame;
  private Match.Detail storyDetail;
  private ScoreStory scoreStory;

  ScoreStory story(Match game, Match.Detail detail) {
    if (storyGame != game || storyDetail != detail) {
      storyGame = game;
      storyDetail = detail;
      scoreStory = ScoreStory.create(game, detail);
    }
    return scoreStory;
  }

  boolean homePerspective(Match game) {
    return homePerspective.equals(game.key);
  }

  boolean period(Key key) {
    Match m = d.current();
    Match.Detail v = d.boards.details(m);
    if (key == Key.OK && MatchExtras.graph(d, m, v)) return true;
    if (key == Key.BACK || key == Key.OK || v == null || v.lead.isEmpty()) {
      periods = false;
      return true;
    }
    if (key == Key.DOWN || key == Key.UP) {
      periods = false;
      return false;
    }
    d.leadPeriod =
        wrap(
            d.leadPeriod
                + ((key == Key.LEFT || key == Key.PREV)
                    ? -1
                    : (key == Key.RIGHT || key == Key.NEXT) ? 1 : 0),
            LeadPlot.lastPeriod(m, v) + 1);
    return true;
  }

  DetailControls(Deck d) {
    this.d = d;
  }

  void selectRow(Key key, long now) {
    if (d.page == Page.DETAIL && d.tab == 1 && key != Key.OK && key != Key.BACK)
      revealAt = now + (d.animated() ? 160 : 0);
    if (d.page == Page.RANKINGS && (key == Key.PREV || key == Key.NEXT) && d.browse.pages() > 0) {
      d.browse.page = clamp(d.browse.page + (key == Key.PREV ? -1 : 1), d.browse.pages());
      d.pick = Math.min(d.pick, d.rankingRows().size() - 1);
      return;
    }
    if (key == Key.BACK) {
      if (d.page == Page.DETAIL && d.tab == 1) savePlayer();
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
      if (d.extra == 0 && Formation.move(d, detail, key)) return;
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
      int pos = d.pick + change;
      Browse b = d.browse;
      if ((pos < 0 && b.page > 0) || (pos >= rows.size() && b.page + 1 < b.pages())) {
        String before = b.ranking.pages.get(b.page).group;
        b.page += pos < 0 ? -1 : 1;
        rows = d.rankingRows();
        pos = pos < 0 ? rows.size() - 1 : 0;
        Rankings.Page page = b.ranking.pages.get(b.page);
        if (!before.equals(page.group)) d.message(page.title(d.english), now);
      }
      d.pick = clamp(pos, rows.size());
      Rankings.Row selected = rows.get(d.pick);
      if (key == Key.RIGHT || key == Key.LEFT) d.pickTeam = key == Key.RIGHT;
      if (key == Key.OK) {
        if (LeaderHistory.open(
            d,
            new Subject(b.league, selected.team, d.pickTeam ? null : selected.athlete),
            selected,
            false,
            now)) return;
        d.openDirectory(d.browse.league, selected.team, d.pickTeam ? null : selected.athlete);
        d.data.carrySeason(b.season);
      }
    } else {
      Match.Detail info = d.boards.details(d.current());
      if (info == null) {
        d.pick = -1;
        return;
      }
      int index = d.extra % BoxScore.pages(info);
      List<Match.Player> players = BoxScore.visible(d.current(), info, index);
      if (players.isEmpty()) {
        d.pick = -1;
        return;
      }
      if (d.current().nba() && (key == Key.LEFT || key == Key.RIGHT)) d.shooting = key == Key.RIGHT;
      d.pick = clamp(d.pick + change, players.size());
      if (key == Key.OK)
        d.openDirectory(
            d.current().league,
            d.current().team(BoxScore.side(d.current(), info, index)),
            players.get(d.pick));
    }
  }

  int infoCount(Match m) {
    Match.Detail data = d.boards.details(m);
    if (data == null) return 1;
    if (d.tab == 2) return Math.max(1, data.pairs());
    if (d.tab == 1
        && !m.nba()
        && (Formation.positions(data.sides[0]) != null
            || Formation.positions(data.sides[1]) != null)) return 2;
    if (d.tab == 3) return !m.scored() ? 1 : Advanced.breakdown(m, data) != null ? 3 : 2;
    if (d.tab == 4 && m.state != Match.State.PRE) return BoxScore.pages(data);
    if (d.tab != 0 || m.state == Match.State.PRE) return 1;
    return m.nba() ? 2 : Math.max(1, (events(data).size() + 4) / 5);
  }

  boolean input(int dx, int dy, int pg, boolean ok, long now) {
    if (!d.tools && ok && d.current().original != null) {
      ViewerPlayback.menu(d, d.current());
      return true;
    }
    if (!d.tools
        && d.tab == 0
        && !d.current().nba()
        && d.current().state != Match.State.PRE
        && hasEvents(d.boards.details(d.current()))
        && ok) {
      if (focusEvents) exitEvents();
      else {
        eventPage = d.extra;
        focusEvents = true;
        d.extra = 0;
      }
      return true;
    }
    if (!d.tools && ok && d.tab == 3 && d.extra == 0 && d.current().scored()
        && d.boards.details(d.current()) != null) {
      InsightsPainter.definitions(d, d.current());
      return true;
    }
    if (!d.tools && ok && d.tab == 3 && d.extra == 2 && infoCount(d.current()) == 3) {
      homePerspective = homePerspective(d.current()) ? "" : d.current().key;
      return true;
    }
    if (dx != 0 && !d.tools) focusEvents = false;

    if (!d.tools) {
      Match.Detail data = d.boards.details(d.current());
      if (d.tab == 1
          && d.current().nba()
          && dy > 0
          && data != null
          && d.current().state != Match.State.PRE
          && !ViewerPlayback.hidden(d, d.current())) {
        MatchExtras.open(d, new ShotZones(d.current(), data), 0);
        return true;
      }
      if (d.tab == 1 && d.current().nba() && ok && d.choices.shotMenu(data)) return true;
      if (d.tab == 1
          && !d.current().nba()
          && dy > 0
          && d.extra == infoCount(d.current()) - 1
          && d.choices.field(data)) return true;
      if (d.tab == 2 && d.profiles && dy > 0 && d.choices.pairMenu(data)) return true;
      if (d.tab == 2 && !d.profiles && (dy > 0 || pg != 0))
        d.choices.pair[0] = d.choices.pair[1] = "";
    }
    if (d.tools) {
      if (dx != 0) d.col = d.video.nextControl(d.col, dx, true, now);
      if (dy > 0) d.tools = false;
      if (ok) {
        if (d.col == 0) return d.back(now);
        if (d.col == DEFAULT_TOOL) {
          d.defaultTab = d.tab;
          d.changed = true;
          d.message(d.tr("默认打开", "Default view · ") + Painter.tabLabel(d, d.tab), now);
        } else if (d.col == WATCH_TOOL) {
          d.video.request(d.current(), now);
        } else if (d.col == 4) d.studio.root();
        else if (d.col == 3) d.favoriteToggle(d.current(), now);
        else d.openDirectory(d.current().league, d.current().teamAt(d.col - 1), null);
      }
    } else if ((pg != 0 || ok)
        && d.tab == 0
        && d.current().nba()
        && d.current().state != Match.State.PRE
        && d.boards.details(d.current()) != null
        && !d.boards.details(d.current()).lead.isEmpty()) {
      if (ok) {
        periods = true;
        return true;
      }
      d.leadPeriod =
          wrap(
              d.leadPeriod + pg,
              LeadPlot.lastPeriod(d.current(), d.boards.details(d.current())) + 1);
    } else if (ok && d.tab == 1 && !d.current().nba() && d.boards.details(d.current()) != null) {
      Match.Detail detail = d.boards.details(d.current());
      d.playerSide = detail.sides[0].starters.isEmpty() ? 1 : 0;
      if (!detail.sides[d.playerSide].starters.isEmpty()) {
        d.pick = 0;
        revealAt = now + (d.animated() ? 160 : 0);
        int[][] shape = Formation.positions(detail.sides[d.playerSide]);
        if (d.extra == 0 && shape != null) d.pick = shape[0][0];
        else d.extra = infoCount(d.current()) - 1;
        restoreStarter(detail);
      }
    } else if (ok && d.tab == 4 && d.extra % infoCount(d.current()) < 2) boxMenu();
    else if (ok && d.tab == 4 && d.extra % infoCount(d.current()) >= 2) {
      d.pick = 0;
    } else if (d.profiles && dx != 0) {
      Match.Detail info = d.boards.details(d.current());
      if (info != null && d.choices.player(info, 1 - d.playerSide, d.extra) != null)
        d.playerSide = 1 - d.playerSide;
    } else if (ok
        && d.tab == 2
        && d.boards.details(d.current()) != null
        && d.boards.details(d.current()).pairs() > 0) {
      Match.Detail info = d.boards.details(d.current());
      if (!d.profiles) {
        d.profiles = true;
        int first = d.current().sideAt(0);
        d.playerSide = d.choices.player(info, first, d.extra) == null ? 1 - first : first;
      } else {
        if (d.choices.player(info, d.playerSide, d.extra) == null) d.playerSide = 1 - d.playerSide;
        Match.Player choice = d.choices.player(info, d.playerSide, d.extra);
        if (choice != null)
          d.openDirectory(d.current().league, d.current().team(d.playerSide), choice);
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

  private String selectedPlayer = "", selectedTeam = "", selectedGame = "";
  private Match.Detail bound;

  private String lineupGame = "", starter = "", starterTeam = "";
  private Match.Detail lineup;

  boolean remembered(Match m, int side, Match.Player p) {
    return m.key.equals(lineupGame)
        && !starter.isEmpty()
        && starter.equals(p.id)
        && m.team(side).id.equals(starterTeam);
  }

  private boolean restoreStarter(Match.Detail detail) {
    Match game = d.current();
    if (detail == null || !lineupGame.equals(game.key) || starter.isEmpty()) return false;
    for (int j = 0; j < 2; j++)
      if (starterTeam.equals(game.team(j).id)) {
        List<Match.Player> list = detail.sides[j].starters;
        for (int i = 0; i < list.size() && i < 12; i++)
          if (list.get(i).id.equals(starter)) {
            d.playerSide = j;
            d.pick = i;
            lineup = detail;
            return true;
          }
      }
    return false;
  }

  void savePlayer() {
    if (d.page == Page.DETAIL && d.tab == 1 && d.pick >= 0 && !d.current().nba()) {
      Match m = d.current();
      lineup = d.boards.details(m);
      if (lineup != null && d.pick < lineup.sides[d.playerSide].starters.size()) {
        starter = lineup.sides[d.playerSide].starters.get(d.pick).id;
        starterTeam = m.team(d.playerSide).id;
        lineupGame = m.key;
      }
    }
    if (d.page != Page.DETAIL || d.tab != 4 || d.pick < 0) {
      if (d.directory.current == null) bound = null;
      return;
    }
    Match m = d.current();
    Match.Detail current = d.boards.details(m);
    if (current == null || d.extra < 2 || d.extra >= BoxScore.pages(current)) return;
    List<Match.Player> visible = BoxScore.visible(m, current, d.extra);
    if (d.pick >= visible.size()) return;
    bound = current;
    selectedGame = m.key;
    selectedTeam = m.team(BoxScore.side(m, current, d.extra)).id;
    selectedPlayer = visible.get(d.pick).id;
  }

  void restorePlayer() {
    if (d.page == Page.DETAIL
        && d.tab == 1
        && d.pick >= 0
        && lineup != null
        && d.current() != null
        && !d.current().nba()) {
      Match.Detail latest = d.boards.details(d.current());
      if (latest != lineup && !restoreStarter(latest)) d.pick = -1;
    }
    if (bound == null || d.tab != 4 || d.pick < 0 || d.page != Page.DETAIL) return;
    Match m = d.current();
    Match.Detail next = d.boards.details(m);
    if (bound == next) return;
    bound = null;
    if (next != null && m.key.equals(selectedGame) && !selectedPlayer.isEmpty()) {
      for (int side = 0; side < 2; side++)
        if (m.team(side).id.equals(selectedTeam)) {
          List<Match.Player> players = next.sides[side].players;
          for (int i = 0; i < players.size(); i++)
            if (selectedPlayer.equals(players.get(i).id)) {
              d.extra = BoxScore.start(m, next, side) + i / BoxScore.PLAYER_ROWS;
              d.pick = i % BoxScore.PLAYER_ROWS;
              bound = next;
              return;
            }
        }
    }
    d.pick = -1;
    d.extra = 0;
    d.shooting = false;
  }

  void boxMenu() {
    Match game = d.current();
    Match.Detail detail = d.boards.details(game);
    if (detail == null || game.state == Match.State.PRE) return;
    d.menu.start(Icon.TABLE, d.tr("技术统计", "Box Score"));
    d.menu.add(Icon.TABLE, d.tr("球队数据", "Team stats"), () -> d.extra = 0).current(d.extra == 0);
    for (int slot = 0; slot < 2; slot++) {
      final int i = game.sideAt(slot);
      if (!detail.sides[i].players.isEmpty())
        d.menu
            .add(
                Icon.SHIELD,
                game.team(i).name(d.english),
                () -> {
                  Match.Detail latest = d.boards.details(d.current());
                  if (latest == null || latest.sides[i].players.isEmpty()) return;
                  d.extra = BoxScore.start(game, latest, i);
                  d.pick = 0;
                  savePlayer();
                })
            .team(game.team(i))
            .value(i == 0 ? d.tr("主队", "Home") : d.tr("客队", "Away"));
    }
  }

  boolean focusEvents;
  int eventPage;

  void exitEvents() {
    focusEvents = false;
    d.extra = clamp(eventPage, infoCount(d.current()));
  }

  List<Match.Moment> events(Match.Detail detail) {
    if (!focusEvents) return detail.events;
    List<Match.Moment> list = new ArrayList<>();
    for (Match.Moment e : detail.events)
      if (e.scoring || e.kind.contains("Red") || e.kind.contains("Second Yellow")) list.add(e);
    return list;
  }

  boolean hasEvents(Match.Detail data) {
    if (focusEvents) return true;
    if (data != null)
      for (Match.Moment e : data.events)
        if (e.scoring || e.kind.contains("Red") || e.kind.contains("Second Yellow")) return true;
    return false;
  }
}
