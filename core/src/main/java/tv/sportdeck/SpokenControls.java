package tv.sportdeck;

import static tv.sportdeck.Deck.*;
import static tv.sportdeck.Deck.Page.*;

import java.util.*;

/** Virtual controls for Android accessibility queries. */
final class SpokenControls {
  static final class Item {
    String identity;
    final String text;
    final boolean selected;
    final int x, y, w, h;
    final Runnable focus;
    final boolean toggle;
    Key activate = Key.OK;

    Item(
        String name, int x, int y, int w, int h, boolean selected, boolean toggle, Runnable focus) {
      this.text = name;
      identity = name;
      this.x = x;
      this.y = y;
      this.w = w;
      this.h = h;
      this.selected = selected;
      this.toggle = toggle;
      this.focus = focus;
    }
  }

  final List<Item> items = new ArrayList<>();

  void button(String text, int x, int y, int w, int h, boolean active, Runnable action) {
    items.add(new Item(text, x, y, w, h, active, false, action));
  }

  private void follow(Deck d, int id, String label, int x, int width) {
    button(
        label,
        x,
        176,
        width,
        66,
        d.navigation && d.nav == id,
        () -> {
          d.navigation = true;
          d.nav = id;
        });
    identify("following/" + id);
  }

  void identify(String id) {
    items.get(items.size() - 1).identity = id;
  }

  SpokenControls(Deck d, long now) {
    QuickMenu q = d.menu;
    if (q.active()) {
      MenuLayout layout = new MenuLayout(q);
      for (int j = 0; j < layout.count; j++) {
        final int i = layout.first + j;
        button(
            q.items.get(i).spoken(d.english),
            layout.x(j),
            layout.y(j),
            layout.width(j),
            layout.height,
            i == q.cursor,
            () -> q.cursor = i);
        identify("menu/" + q.revision + "/" + i);
      }
      return;
    }
    Studio u = d.studio;
    if ((u.screen == null || u.atRoot()) && d.directory.current == null && d.tabs.selected() >= 0) {
      String[] nav = d.english ? FocusLabels.NAV_EN : FocusLabels.NAV_ZH;
      for (int i = 0; i < nav.length; i++) {
        if (i == 1) continue;
        final int j = i;
        button(
            d.tabs.name(i),
            i == 6 ? 1750 : d.tabs.x(i),
            48,
            i == 6 ? 80 : d.tabs.w(i),
            82,
            d.tabs.active(d.tabs.selected()) == i,
            () -> {
              d.pick = -1;
              d.navigation = true;
              d.nav = j;
            });
      }
      button(
          d.tr("查找", "Search"),
          TabNavigation.FIND_X,
          55,
          TabNavigation.FIND_W,
          68,
          false,
          () -> {
            d.navigation = true;
            d.nav = TabNavigation.FIND;
          });
      identify("main/find");
      if (d.page == FOLLOWING && !u.atRoot()) {
        follow(d, TabNavigation.RECAP, d.tr("我错过了什么", "Catch up"), 706, 324);
        follow(d, MANAGE_FOLLOWS, d.tr("管理关注", "Manage follows"), 1050, 306);
        follow(d, ALERTS, d.tr("比赛提醒", "Game alerts"), 1376, 260);
      }
    }
    if (u.screen == null && d.directory.current == null) {
      if (d.page == SCHEDULE
          || d.page == RANKINGS && (d.data.view == DataHub.HUB || d.data.view == DataHub.TABLE))
        CompetitionRail.controls(this, d, now);
      if (d.page == SCHEDULE) d.timeline.controls(this);
      if (d.page == DISCOVER) {
        d.discover.controls(this);
        return;
      }
      if (d.page == RANKINGS) {
        if (d.data.view == DataHub.AWARDS) {
          d.data.awards.controls(this);
          return;
        }
        if (d.data.view == DataHub.BOOK) {
          d.data.book.controls(this);
          return;
        }
        if (d.data.view > DataHub.HUB) {
          directory(d);
          return;
        }
        new DataBar(d.data).controls(this);
        if (d.rankingRows().isEmpty()) return;
      }
    }
    if (u.screen != null && !u.atRoot()) {
      if (u.screen.bracket != null && u.screen.bracket.mode == BracketView.TREE) {
        u.screen.bracket.controls(this);
        return;
      }
      int size = u.pageSize(), first = u.screen.cursor / size * size;
      boolean header = CenterRows.hasHeader(u);
      for (int i = first; i < Math.min(first + size, u.rows.size()); i++) {
        final int j = i;
        Studio.Row r = u.rows.get(i);
        StringBuilder info = new StringBuilder(r.name).append(" ")
            .append(r.spokenNote == null ? r.note : r.spokenNote);
        if (r.metrics != null) info.append(" ").append(ProfileLabels.spoken(r.metrics, d.english));
        button(
            info.append(" ").append(r.value).toString(),
            r.reports != null ? 88 : 784,
            r.reports != null
                ? 306 + (i - first) * 93
                : CenterRows.top(size, i - first, header),
            r.reports != null ? 1744 : 1046,
            r.reports != null ? 83 : CenterRows.height(size),
            j == u.screen.cursor,
            r.select == null ? null : () -> u.screen.cursor = j);
        identify(
            "studio/"
                + u.screen.view
                + "/"
                + (r.game != null ? r.game.key : r.subject != null ? r.subject.key : "")
                + "/"
                + r.name);
      }
    } else if (u.atRoot()) {
      for (int j = 0; j < u.rows.size(); j++) {
        final int index = j;
        Studio.Row r = u.rows.get(j);
        boolean header = j == Studio.TOOLS;
        button(
            r.name + " " + r.value,
            header ? 440 : 88 + j % 3 * 590,
            header
                ? 146
                : (u.screen.game == null ? 292 : 490) + j / 3 * (u.screen.game == null ? 336 : 241),
            header ? 1040 : 564,
            header ? 290 : u.screen.game == null ? 310 : 217,
            u.screen.cursor == j,
            () -> {
              d.navigation = false;
              u.screen.cursor = index;
            });
        identify("center/" + index + "/" + (header ? u.screen.game.key : ""));
      }
    } else if (d.about.isOpen()) {
      d.about.controls(d, this);
    } else if (d.directory.current == null && ViewerOptions.active(d.page)) {
      ViewerOptions[] rows = ViewerOptions.rows(d);
      for (int i = 0; i < rows.length; i++) {
        final int j = i;
        ViewerOptions option = rows[i];
        int top =
            d.video.service.open
                ? 444 + i * 159
                : d.page == HOME_LAYOUT
                    ? (i == 0 ? OptionsPainter.LAYOUT_Y : OptionsPainter.OPTIONS_Y + 142 * (i - 1))
                    : OptionsPainter.rowTop(i);
        for (int c = 0; c < option.size; c++) {
          final int col = c;
          items.add(
              new Item(
                  option.spoken(d, c),
                  option == ViewerOptions.MODE
                      ? OptionsPainter.layoutX(c)
                      : option.size == 1 ? 92 : 1516 - (option.size - 1 - c) * 282,
                  top,
                  option == ViewerOptions.MODE ? 562 : option.size == 1 ? 1732 : 264,
                  option == ViewerOptions.MODE
                      ? OptionsPainter.LAYOUT_H
                      : d.video.service.open
                          ? 159
                          : d.page == HOME_LAYOUT ? 142 : OptionsPainter.HEIGHT,
                  option.size > 1 && option.choice(d) == c,
                  option == ViewerOptions.SMART
                      || option == ViewerOptions.AUTO
                      || option == ViewerOptions.LOGO_MOTION,
                  () -> {
                    if (d.row != j) d.video.service.confirm = false;
                    d.row = j;
                    d.col = col;
                    if (option == ViewerOptions.MODE) d.previewMode = col;
                  }));
          if (option == ViewerOptions.LOGO_MOTION) identify("settings/logoMotion/" + c);
        }
      }
    } else if (d.directory.current == null
        && u.screen == null
        && d.page == RANKINGS
        && !d.rankingRows().isEmpty()) {
      int i = 0;
      Browse b = d.browse;
      int rowHeight = b.rowHeight();
      boolean teamTotals = b.totals && b.hasTeamScores();
      for (Rankings.Row row : d.rankingRows()) {
        boolean teams = b.metric() == Rankings.Metric.TABLE;
        String[] labels = RankColumns.headings(d, teams, b.totals);
        StringBuilder values = new StringBuilder();
        for (int k = 0; k < labels.length && k < row.cells.length; k++) {
          String value = row.value(k, teamTotals);
          if (RankActions.present(value)) values.append("  ").append(labels[k]).append(" ").append(value);
        }
        final int j = i++;
        String name = row.athlete == null ? "" : row.player + "  ";
        String rank = row.rank > 0 ? (d.english ? "Rank " + row.rank : "第 " + row.rank + " 名") : "";
        boolean focused = !d.navigation && d.pick == j;
        String context = focused && d.data.comparison.showProgress()
            ? "  " + d.data.comparison.progress() : "";
        button(
            name + rank + "  " + row.team.name(d.english) + context + "  "
                + (b.nbaPlayers() || teamTotals ? b.basis(d.english) + "  " : "")
                + values,
            493,
            416 + j * rowHeight,
            1339,
            rowHeight,
            focused,
            () -> {
              d.navigation = false;
              d.data.view = DataHub.TABLE;
              d.browse.focus = Browse.Focus.RESULTS;
              d.pick = j;
              d.pickTeam = false;
            });
        identify(
            "rank/"
                + d.browse.league.key
                + "/"
                + row.team.id
                + "/"
                + (row.athlete == null ? "" : row.athlete.id));
        if (focused && d.data.ranks.canCompare()) {
          RankColumns.Header header = new RankColumns.Header(d);
          button(
              d.tr("对比菜单", "Compare menu") + "  " + row.player,
              header.x, RankColumns.Header.Y, header.width, RankColumns.Header.HEIGHT, false,
              () -> d.pickTeam = true);
          Item shortcut = items.get(items.size() - 1);
          shortcut.activate = Key.RIGHT;
          identify("compare/" + b.league.key + "/" + row.athlete.id);
        }
      }
    } else if (d.directory.current == null
        && u.screen == null
        && (d.page == SCHEDULE || d.page == FOLLOWING || d.page == HOME && d.mode == 1)) {
      List<Match> games = d.list();
      boolean grid = d.page == HOME || d.page == FOLLOWING;
      int n = d.page == HOME ? d.library.capacity() : 6;
      int selected = d.selected(games);
      int start = selected / n * n;
      for (int i = start; i < Math.min(games.size(), start + n); i++) {
        Match m = games.get(i);
        WallLayout box = new WallLayout(n, i - start);
        button(
            m.spoken(d.english),
            grid ? box.x : 493,
            grid ? box.y : 274 + 115 * (i - start),
            grid ? box.width : 1339,
            grid ? box.height : 103,
            selected == i,
            () -> {
              d.timeline.bar = -1;
              d.focusGame(m);
            });
        identify("game/" + m.key);
      }
      if (games.isEmpty() && d.page == FOLLOWING) {
        button(
            FocusLabels.emptyFollowing(d),
            MatchCards.FOLLOW_X, MatchCards.FOLLOW_Y, MatchCards.FOLLOW_W, MatchCards.FOLLOW_H,
            !d.navigation,
            () -> d.navigation = false);
        identify("following/empty");
      } else if (games.isEmpty())
        button(FocusLabels.focusLabel(d), 493, 340, 1339, 480, true, () -> d.navigation = false);
    } else if (u.screen == null
        && d.directory.current == null
        && d.page == HOME
        && d.mode != 1
        && d.hero() != null) {
      Match m = d.hero();
      button(m.spoken(d.english), 400, 200, 1120, 362, false, null);
      HeroActions row = new HeroActions(d, m, now);
      button(
          d.tr("比赛详情", "Game details"),
          row.detailsX,
          row.top(),
          row.detailsWidth,
          HeroActions.HEIGHT,
          d.action == 0,
          () -> d.focusHero(0));
      identify(m.key + "/open");
      if (row.watch) {
        button(
            d.tr("看直播", "Watch live"),
            row.watchX,
            row.top(),
            row.watchWidth,
            HeroActions.HEIGHT,
            d.action == WATCH,
            () -> d.focusHero(WATCH));
        identify(m.key + "/watch");
      }
      button(
          d.tr("收藏", "Star"),
          row.starX,
          row.iconTop(),
          HeroActions.ICON,
          HeroActions.ICON,
          d.favorite(m),
          () -> d.focusHero(1));
      identify(m.key + "/star");
      if (row.rotation) {
        button(
            d.paused ? d.tr("继续轮播", "Resume rotation") : d.tr("暂停轮播", "Pause rotation"),
            row.rotationX,
            row.iconTop(),
            HeroActions.ICON,
            HeroActions.ICON,
            d.action == 2,
            () -> d.focusHero(2));
        identify(m.key + "/rotation");
      }
    } else if (d.directory.current != null
        && d.directory.current.tab == 2
        && d.directory.current.count() > 0) {
      d.directory.current.honours.controls(d, this);
    } else button(FocusLabels.focusLabel(d), 90, 190, 1740, 730, true, () -> {});
    if (u.screen != null || d.directory.current != null || d.tabs.selected() < 0)
      button(d.tr("返回", "Back"), 78, 34, 131, 81, false, BACK);
  }

  private void directory(Deck d) {
    DataHub hub = d.data;
    List<DataIndex.Entry> list = hub.index.list();
    if (hub.view != DataHub.CHAMPIONS) {
      boolean mode = hub.basisControl();
      button(
          hub.t("榜单工具", "Ranking tools"),
          1662,
          170,
          168,
          76,
          !d.navigation && hub.header == 3,
          () -> hub.select(3));
      identify("ranking-tools");
      button(
          hub.label(DataHub.SEASON),
          mode ? 782 : 990,
          170,
          mode ? 313 : 324,
          76,
          !d.navigation && hub.header == 0,
          () -> hub.select(0));
      button(
          hub.filter(),
          mode ? 1113 : 1334,
          170,
          mode ? 240 : 310,
          76,
          !d.navigation && hub.header == 1,
          () -> hub.select(1));
      if (mode) {
        button(
            d.browse.basis(d.english) + hub.t("  确认切换统计方式", "  OK to switch basis"),
            1371,
            170,
            273,
            76,
            !d.navigation && hub.header == 2,
            () -> hub.select(2));
        identify("directory/nba/basis");
      }
    }
    if (list.isEmpty())
      button(
          hub.t("重试", "Retry"),
          788,
          653,
          344,
          76,
          !d.navigation && hub.header < 0,
          () -> hub.select(-1));
    int end = hub.index.limit();
    for (int i = hub.index.first(); i < end; i++) {
      int n = i;
      DataIndex.Entry entry = list.get(i);
      button(
          entry.label(d) + (hub.index.at == i && hub.header < 0 && hub.comparison.showProgress()
              ? "  " + hub.comparison.progress() : ""),
          DataHub.LIST_X,
          hub.rowTop(i),
          DataHub.LIST_WIDTH,
          hub.rowHeight(),
          !d.navigation && hub.index.at == i && hub.header < 0,
          () -> {
            hub.select(-1);
            hub.index.at = n;
          });
      identify("directory/" + entry.key());
    }
  }

  static final Runnable BACK = () -> {};
}
