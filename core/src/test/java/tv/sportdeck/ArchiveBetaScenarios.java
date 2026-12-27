package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Rankings.*;

import java.util.*;

class ArchiveBetaScenarios {
  final Deck d = new Deck(new Boards());
  final Browse b = d.browse;
  final DesktopSurface surface;
  final TestData f;
  int checks;

  ArchiveBetaScenarios(TestData f, DesktopSurface surface) {
    this.f = f;
    this.surface = surface;
    d.catalog = f.names;
    d.page = Deck.Page.RANKINGS;
    d.reduceMotion = true;
  }

  void check(boolean valid, String name) {
    if (!valid) throw new AssertionError(name + " / " + FocusLabels.focusLabel(d));
    checks++;
  }

  void keys(Deck.Key... keys) {
    for (Deck.Key k : keys) check(d.input(k, f.now), "unexpected exit");
  }

  void draw() {
    surface.labels.clear();
    new DeckPainter(surface, d, f.now + 900).draw();
    check(surface.focusCount == 1 && surface.balanced(), "one visible focus");
    if (d.menu.active()) {
      // The modal intentionally covers the underlying table. Measure its own foreground separately.
      surface.textBounds.clear();
      new MenuSheet(surface, d, f.now + 900).draw();
    }
    surface.textBounds.check(164, 954);
  }

  Rankings leaders(boolean omit) {
    List<Row> rows = new ArrayList<>();
    for (int i = 0; i < 14; i++) {
      int id = (b.totals ? (i + 5) % 14 : i) + 1;
      if (omit && id == 2) continue;
      Match.Team t = Subject.team("13", "Los Angeles Lakers", "湖人", "LAL", "");
      String name = "Same Name";
      Match.Player p = f.names.player(League.NBA, "" + id, name, name, "", "", "", new String[0]);
      String[] cells = {
        id == 1 ? "–" : "" + (40 + id), "" + (100 - Math.max(1, i)), "0", "3", "4", "2"
      };
      rows.add(new Row(i == 1 ? 1 : i + 1, t, name, cells, p));
    }
    List<Page> pages = new ArrayList<>();
    Rankings.paginate(pages, "", rows);
    return new Rankings(League.NBA, b.metric(), "2023/24", pages, b.season);
  }

  void rankRoutes() {
    for (boolean large : new boolean[] {false, true}) {
      b.enter(League.NBA);
      b.totals = false;
      b.large = d.english = large;
      d.appearance = large ? 1 : 2;
      b.chooseSeason(2024);
      d.data.table(1);
      b.replaceRanking(d, leaders(false), f.now);
      keys(DOWN, DOWN, BACK, OK);
      b.replaceRanking(d, leaders(false), f.now);
      check(
          b.page > 0 && d.pick >= 0 && d.rankingRows().get(d.pick).athlete.id.equals("2"),
          "follow athlete across pages and identical names");
      draw();
      keys(BACK, OK);
      b.replaceRanking(d, leaders(true), f.now);
      check(d.pick < 0 && d.toast.contains("Same Name"), "no false substitute");
    }
  }

  void rankTools() {
    b.enter(League.NBA);
    b.large = b.totals = false;
    b.chooseSeason(2024);
    d.data.table(1);
    b.replaceRanking(d, leaders(false), f.now);
    keys(DOWN, LEFT, DOWN, OK);
    check(d.data.comparison.hint().contains("Same Name"), "first player");
    keys(DOWN, LEFT, DOWN, OK);
    check(
        d.studio.screen.view == Studio.View.COMPARE
            && d.studio.rows.size() == 5
            && d.studio.rows.get(1).note.contains("–")
            && d.studio.rows.get(2).note.contains("42"),
        "like-for-like comparison, unknown sample");
    draw();
    keys(OK, LEFT, OK);
    check(
        d.studio.screen.year == 2025 && d.studio.screen.data == null,
        "new comparison season waits for its own response");
    keys(BACK, LEFT, DOWN, DOWN, DOWN, OK, DOWN, OK);
    check(
        d.data.index.list().size() == 13 && d.data.index.list().get(0).rank() == 1,
        "custom GP filter excludes missing sample and preserves ranks");
    draw();
    keys(UP, RIGHT, RIGHT, OK, DOWN, DOWN, OK, UP, OK);
    check(
        d.data.index.list().size() == 14 && d.data.index.at == 1,
        "undo minimum and retain athlete");
    keys(BACK);
    check(d.data.view == DataHub.TABLE && d.pick == 1, "return after filter");
    for (int i = 0; i < 6; i++) keys(DOWN);
    keys(DOWN);
    check(d.data.view == DataHub.PLAYERS && d.data.index.at == 7, "expand at eighth player");
    keys(DOWN);
    check(d.data.index.at == 8, "ninth player without channel key");
    keys(BACK);
    check(d.pick == 7 && b.page == 0, "restore before expansion");
    Row x = d.rankingRows().get(0), y = d.rankingRows().get(1);
    check(RankActions.difference(x, y, 1, false).equals("0"), "shared leader");
    check(
        RankActions.difference(
                new Row(1, x.team, "", new String[] {".760"}),
                new Row(2, y.team, "", new String[] {".755"}),
                0,
                true)
            .equals("0.5 pp"),
        "percentage points");
    keys(BACK);
  }

  void editions() {
    b.enter(League.NBA);
    b.chooseSeason(1962);
    d.data.table(4);
    b.replaceRanking(d, LeaderHistory.get(d.catalog, b.league, b.metric(), b.season), f.now);
    keys(UP, OK);
    check(
        d.menu.title.endsWith(b.metric().title(d.english, b.league))
            && d.menu.items.get(d.menu.cursor).detail.isEmpty()
            && d.menu.items.get(d.menu.cursor).current,
        "season picker shows the active ranking and year");
    draw();
    keys(BACK, DOWN, OK);
    check(b.season == 1974, "jump to earliest steals");
    keys(BACK);
    check(b.season == 1962 && !b.hasRows(), "return to original year");
    b.enter(League.WORLD);
    b.chooseSeason(1998);
    d.data.table(2);
    b.replaceRanking(d, LeaderHistory.get(d.catalog, b.league, b.metric(), b.season), f.now);
    draw();
    check(
        !surface.labels.contains(d.tr("出场", "GP"))
            && surface.labels.stream().anyMatch(s -> s.contains(d.tr("仅列助攻王", "Joint leaders"))),
        "no empty column, retain coverage");
    keys(DOWN, LEFT, DOWN, OK);
    draw();
    for (int i = 0; i < surface.textBounds.text.size(); i++)
      if (surface.textBounds.boxes.get(i).getCenterY() > 260)
        check(
            !surface.textBounds.text.get(i).equals(d.tr("出场", "Games")),
            "expanded table suppresses GP outside the top navigation");
    keys(BACK, BACK);
  }

  void changePlayer() {
    d.data.comparison.clear();
    b.enter(League.NBA);
    b.totals = false;
    b.large = false;
    b.chooseSeason(2024);
    d.data.table(1);
    b.replaceRanking(d, leaders(false), f.now);
    keys(DOWN, OK, UP, DOWN, OK, BACK);
    check(d.data.comparison.hint().contains("Same Name"), "join from profile");
    keys(DOWN, LEFT, DOWN, OK);
    check(d.studio.rows.get(1).note.contains("–"), "profile and ranking use the same edition");
    keys(BACK, DOWN, LEFT, DOWN, OK, OK);
    check(
        d.studio.screen.year == 2024
            && d.studio.rows.get(1).note.contains("43")
            && d.studio.rows.get(2).note.contains("42")
            && d.studio.rows.get(0).note.contains(d.tr("常规赛场均", "Regular season per game")),
        "replace one player, preserve scope and units");
    keys(BACK, BACK);
  }

  private void pickers() {
    long at = Dates.parse(SeasonCoverage.SNAPSHOT + "T12:00Z");
    Deck page = new Deck(new Boards());
    page.page = Deck.Page.RANKINGS;
    page.catalog = f.names;
    for (boolean english : new boolean[] {false, true}) {
      page.english = english;
      int choices = 0;
      for (League league : League.ALL) {
        List<Integer> years = RankingSeason.years(league, at);
        List<Metric> metrics = Metric.forLeague(league);
        for (int i = 0; i < metrics.size(); i++) {
          for (boolean totals : new boolean[] {false, true}) {
            if (totals && (!league.basketball() || i == 0)) continue;
            page.browse.enter(league);
            page.browse.totals = totals;
            page.data.table(i);
            page.data.guide.seasons(at);
            QuickMenu q = page.menu;
            String title =
                league.label(english) + "   ·   " + page.browse.metric().title(english, league);
            check(
                q.title.equals(title) && q.items.size() == years.size() + 1, "year range " + title);
            for (int j = 0; j < q.items.size(); j++) {
              q.cursor = j;
              String label =
                  j == 0 ? page.tr("最新", "Latest") : RankingSeason.label(league, years.get(j - 1));
              QuickMenu.Choice item = q.items.get(j);
              check(
                  item.label.equals(label)
                      && item.current == (j == 0)
                      && item.detail.isEmpty()
                      && item.value.isEmpty(),
                  "unexpected status in " + title + " " + label);
              if (j % 20 == 0) {
                MenuLayout box = new MenuLayout(q);
                List<SpokenControls.Item> buttons = new SpokenControls(page, at).items;
                int rows = Math.max(2, (box.count + 3) / 4);
                check(
                    box.bottom - box.top == 208 + 90 * rows && buttons.size() == box.count,
                    "no extra status band");
                for (int n = 0; n < buttons.size(); n++) {
                  String spoken = q.items.get(j + n).label;
                  if (j + n == 0) spoken += page.tr("  当前", "  Current");
                  check(
                      buttons.get(n).text.equals(spoken) && buttons.get(n).y == box.y(n),
                      "spoken season and focus bounds");
                }
              }
              choices++;
            }
            page.input(BACK, at);
            check(!q.active() && page.browse.season == 0, "Back preserves latest");
          }
        }
      }
      check(choices == 2420, "season choices including Latest " + choices);
    }
  }

  void snapshot() {
    int valid = 0, missing = 0, unverified = 0;
    for (League l : League.ALL) {
      long at = Dates.parse("2026-12-27T12:00Z");
      for (int y : RankingSeason.years(l, at)) {
        List<Metric> stats = new ArrayList<>(Metric.forLeague(l));
        if (l == League.NBA)
          for (Metric m : Metric.forLeague(l)) if (m != Metric.TABLE) stats.add(m.total());
        for (Metric m : stats) {
          if (SeasonCoverage.verified(l, y, m)) valid++;
          else if (!SeasonCoverage.applicable(l, y, m)) missing++;
          else unverified++;
        }
      }
    }
    check(
        valid == 2095 && missing == 140 && unverified == 96,
        "edition audit " + valid + "/" + missing + "/" + unverified);
    check(
        !SeasonCoverage.verified(League.SERIE_B, 2012, Metric.ASSISTS)
            && !SeasonCoverage.verified(League.NBA, 2030, Metric.PTS),
        "unknown seasons remain unverified");
    b.enter(League.AMERICAS);
    b.chooseSeason(2007);
    d.data.table(2);
    b.replaceRanking(
        d, new Rankings(b.league, b.metric(), "2007", Collections.emptyList(), 2007), f.now);
    keys(OK);
    check(
        d.menu.title.contains(d.tr("其他数据", "More stats"))
            && d.menu.items.stream()
                .allMatch(
                    i -> i.detail.isEmpty() && (i.value.isEmpty() || i.value.matches("[0-9/]+")))
            && d.menu.items.stream()
                .anyMatch(i -> i.label.equals(Metric.GOALS.title(d.english, b.league))),
        "unverified assist response offers other verified records");
    keys(BACK);
    b.failed = 1;
    keys(OK);
    check(
        b.retry && !d.menu.active(),
        "network failure retries even if the same entry is unverified");
    b.enter(League.CLUB_WORLD);
    b.chooseSeason(2018);
    d.data.table(0);
    b.replaceRanking(
        d, new Rankings(b.league, b.metric(), "2018", Collections.emptyList(), 2018), f.now);
    keys(OK);
    check(
        d.studio.screen.bracket != null && d.studio.screen.year == 2018,
        "draw for knockout-only edition");
    keys(BACK);
  }

  void columns() {
    b.enter(League.NBA);
    b.large = true;
    b.totals = false;
    b.chooseSeason(1962);
    d.data.table(1);
    b.replaceRanking(d, LeaderHistory.get(d.catalog, b.league, b.metric(), b.season), f.now);
    draw();
    check(
        !b.hasExtraColumns()
            && b.ranking.compact.count() == 4
            && !surface.labels.contains(d.tr("断/场", "SPG")),
        "historical NBA hides untracked columns");
    keys(DOWN, DOWN, DOWN, DOWN, DOWN, DOWN, DOWN);
    check(
        d.data.view == DataHub.PLAYERS && d.data.index.at == 5,
        "large mode retains bottom player while expanding");
    keys(DOWN);
    draw();
    check(d.data.index.at == 6, "continue to next row in large mode");
    keys(BACK);
    check(d.pick == 5, "large mode restores row");
    keys(BACK);
    b.chooseSeason(2024);
    Rankings full = leaders(false);
    for (Page page : full.pages) for (Row row : page.rows) row.cells[4] = "–";
    full.pages.get(1).rows.get(1).cells[4] = "0";
    b.replaceRanking(
        d, new Rankings(b.league, b.metric(), full.season, full.pages, b.season), f.now);
    check(
        b.ranking.compact.count() == 6 && b.ranking.compact.index(4) == 4,
        "one zero on another page keeps the column");
    b.large = false;
  }

  void awardTools() {
    SeasonAwards a = d.data.awards;
    for (boolean en : new boolean[] {false, true}) {
      d.english = en;
      d.appearance = en ? 1 : 2;
      b.enter(League.NBA);
      b.chooseSeason(2024);
      a.open();
      draw();
      keys(UP, RIGHT, RIGHT, RIGHT, OK);
      check(
          d.menu.items.stream().allMatch(i -> i.detail.isEmpty() && i.value.matches("[0-9]+"))
              && d.menu.items.stream().anyMatch(i -> i.label.equals(AwardType.ALL2.label(d))),
          "counts and distinct award categories");
      draw();
      SquadBook book = d.data.book;
      book.league = League.NBA;
      book.edition = 2024;
      for (SeasonAwards.Row row : a.rows) {
        if (row.type != AwardType.ALL1) continue;
        Match.Player p = row.subject.player;
        String position = p.id.equals("3112335") ? "C" : "F";
        book.squads.put(
            row.subject.team.id,
            Collections.singletonList(
                new Match.Player(p.id, p.en, p.shortEn, "", position, "", new String[0])));
      }
      keys(BACK, RIGHT, OK);
      check(a.lineup != null && a.lineup.type() == AwardType.ALL1, "first All-NBA team");
      draw();
      check(
          surface.labels.contains(d.tr("按当季名单位置", "Grouped by season roster position"))
              && surface.labels.contains(d.tr("中锋", "Centers")),
          "verified season position groups");
      book.squads.clear();
      keys(RIGHT, RIGHT, DOWN);
      check(
          a.lineup.type() == AwardType.ALL3 && a.rows.get(a.at).name.equals("Stephen Curry"),
          "third team navigation");
      draw();
      int original = a.at;
      keys(OK);
      check(
          d.directory.current.careerYear == 2024 && d.directory.current.athlete.id.equals("3975"),
          "linked person in season");
      keys(BACK, BACK);
      check(
          a.at == original && a.lineup == null && a.rows.get(a.at).type == AwardType.ALL3,
          "return to same selection");
      b.enter(League.CHAMPIONS);
      b.chooseSeason(2026);
      a.open();
      keys(UP, RIGHT, RIGHT, RIGHT, RIGHT, OK);
      draw();
      check(
          a.lineup.type() == AwardType.XI
              && new SpokenControls(d, f.now)
                      .items.stream().filter(i -> i.identity.startsWith("award-team/")).count()
                  == 11,
          "whole football XI in one view");
      check(
          surface.labels.contains(d.tr("位置未齐，按奖项原名单排列", "Positions incomplete · source order")),
          "no invented football formation");
      keys(BACK, BACK);
      b.enter(League.SEGUNDA);
      int sole = 0;
      for (DataIndex.Entry row : d.data.index.winners()) {
        int year = Integer.parseInt(row.year);
        if (d.catalog.awards(b.league, year).length < 2) sole = year;
      }
      check(sole != 0, "edition with title and no individual records");
      b.chooseSeason(sole);
      a.open();
      keys(UP, RIGHT, RIGHT, OK);
      check(
          d.menu.items.size() == 1
              && d.menu.items.get(0).label.equals(AwardType.TITLE.label(d))
              && d.menu.items.get(0).value.equals("1"),
          "one title links directly to its winner");
      keys(BACK, BACK);
    }
  }

  int run() throws Exception {
    rankRoutes();
    rankTools();
    editions();
    changePlayer();
    pickers();
    snapshot();
    columns();
    awardTools();
    return checks + new ArchiveHistoryScenarios(f, surface).run();
  }
}
