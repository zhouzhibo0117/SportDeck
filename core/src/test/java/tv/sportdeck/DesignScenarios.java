package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** Exercise the visible instructions through both renderers, including the real menu targets. */
final class DesignScenarios {
  private int count;

  private void check(boolean ok, String label) {
    if (!ok) throw new AssertionError(label);
    count++;
  }

  private void frame(TestData data, DesktopSurface s, long at) {
    s.labels.clear();
    new DeckPainter(s, data.deck, at).draw();
  }

  static void leaders(TestData data, boolean large) throws Exception {
    Deck d = data.deck;
    d.page = Deck.Page.RANKINGS;
    d.navigation = false;
    d.largeRankings(large);
    Browse b = d.browse;
    b.enter(League.NBA);
    b.metricIndex = Rankings.Metric.forLeague(League.NBA).indexOf(Rankings.Metric.PTS);
    b.replaceRanking(
        d,
        new RankingParser(data.names)
            .parse(League.NBA, Rankings.Metric.PTS, TestData.bytes("leaders-nba")),
        data.now);
    b.page = 0;
    b.focus = Browse.Focus.OPTIONS;
    d.input(DOWN, data.now);
  }

  private void shortcut(Deck d, DesktopSurface s, long now) {
    String label = (d.pickTeam ? "→  " : "→ →  ") + d.tr("对比", "Compare");
    int pos = s.textBounds.text.indexOf(label);
    check(pos >= 0, "Visible shortcut in player table");
    for (SpokenControls.Item item : new SpokenControls(d, now).items) {
      if (!item.identity.startsWith("compare/")) continue;
      check(Math.abs(s.textBounds.boxes.get(pos).getCenterX() - item.x - item.w / 2f) < 2
          && Math.abs(s.textBounds.boxes.get(pos).getCenterY() - item.y - item.h / 2f) < 2
          && item.h == 43 && item.activate == RIGHT, "Shortcut focus follows the painted button");
      return;
    }
    throw new AssertionError("Missing comparison control");
  }

  private void rankings(DesktopSurface s, boolean en, boolean large) throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    d.english = en;
    d.appearance = en == large ? 1 : 2;
    d.effects = large ? 1 : 0;
    leaders(data, large);
    long t = data.now;
    frame(data, s, t);
    String menu = en ? "Compare menu" : "对比菜单";
    s.textBounds.check(982, 1026);
    check(d.pick == 0 && !d.pickTeam && s.labels.contains(menu), "Comparison from a name");
    shortcut(d, s, t);
    check(s.labels.contains(en ? "Columns" : "数据列") == d.browse.hasExtraColumns(), "Columns");
    check(FocusLabels.spokenAction(d).contains(en ? "Right twice" : "两次右键"), "Spoken comparison");
    String player = d.rankingRows().get(0).player;
    d.input(RIGHT, t + 130);
    check(d.pickTeam && !d.menu.active(), "First Right selects team");
    frame(data, s, t + 130);
    shortcut(d, s, t + 130);
    s.textBounds.check(982, 1026);
    check(s.labels.contains(menu) && FocusLabels.spokenAction(d).contains(en ? "Right for" : "按右键"),
        "One more Right from the team");
    String empty = d.data.comparison.hint();
    d.input(RIGHT, t + 260);
    check(d.menu.active() && d.menu.title.equals(player), "Second Right preserves player identity");
    check(d.menu.items.get(d.menu.cursor).icon == Icon.PEOPLE, "Comparison menu item");
    d.input(UP, t + 400);
    check(d.menu.items.get(d.menu.cursor).icon == Icon.SWAP, "Totals still reachable");
    d.input(BACK, t + 550);
    check(!d.menu.active() && d.pickTeam && d.pick == 0, "Return to same team cell");
    d.input(RIGHT, t + 700);
    check(d.data.comparison.hint().equals(empty), "Opening or cancelling does not add a player");
    d.input(OK, t + 850);
    check(d.data.comparison.hint().equals(player) && d.pickTeam, "OK adds the intended player");
    String next = en ? "Pick one more" : "再选一人";
    d.input(LEFT, t + 1000);
    d.input(DOWN, t + 1100);
    frame(data, s, t + 12000);
    s.textBounds.check(980, 1030);
    check(s.labels.contains(next) && FocusLabels.spokenAction(d).contains(player),
        "Persistent comparison after a long pause on another row");
    d.input(RIGHT, t + 12100);
    d.input(RIGHT, t + 12200);
    d.input(DOWN, t + 12300);
    check(d.menu.items.get(d.menu.cursor).label.equals(d.data.comparison.cancelLabel())
            && d.menu.items.get(d.menu.cursor).label.contains(player)
            && !d.menu.items.get(d.menu.cursor).detail.equals(d.menu.items.get(d.menu.cursor - 1).detail),
        "Can cancel from another row");
    d.input(BACK, t + 12400);
    check(d.data.comparison.pending() && d.pick == 1 && d.pickTeam, "Back keeps the first pick");
    d.input(RIGHT, t + 12500);
    d.input(DOWN, t + 12600);
    d.input(OK, t + 12700);
    frame(data, s, t + 13000);
    check(!s.labels.contains(next) && !d.data.comparison.pending() && d.pick == 1 && d.pickTeam,
        "Cancel in place without losing the current cell");

    // Android can activate Search directly while the table still remembers a player.
    SpokenControls.Item find = searchButton(d, t + 13200);
    find.focus.run();
    d.input(find.activate, t + 13200);
    d.input(BACK, t + 13400);
    d.input(LEFT, t + 13600);
    frame(data, s, t + 13600);
    check(d.tabs.focused() && d.nav == TabNavigation.FIND && s.focusCount == 1
        && s.focusBounds.x == find.x - 6 && FocusLabels.spokenAction(d).equals(find.text),
        "Search keeps focus without a second ring or hidden Home tools");
    check(new SpokenControls(d, t + 13600).items.stream().noneMatch(item ->
        item.identity.startsWith("compare/") || item.selected && item.identity.startsWith("rank/")),
        "No active ranking cell while Search owns focus");
    d.input(BACK, t + 13800);
    d.input(DOWN, t + 14000);
    check(!d.navigation && d.pick == 1 && d.pickTeam, "Return to the original ranking cell");
  }

  private SpokenControls.Item searchButton(Deck d, long now) {
    return new SpokenControls(d, now).items.stream()
        .filter(item -> item.identity.equals("main/find")).findFirst().get();
  }

  private void home(DesktopSurface s, boolean en, int look) throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    d.english = en;
    d.appearance = look;
    long t = data.now;
    d.input(UP, t);
    frame(data, s, t);
    check(d.tabs.focused() && d.nav == 0, "Games focused");
    String search = en ? "Search" : "查找";
    check(!s.labels.contains(search), "Search uses only its icon");
    check(
        s.textBounds.boxes.stream().noneMatch(box -> box.getCenterY() > 132 && box.getCenterY() < 183),
        "No shortcut row between Games and the match details");
    check(FocusLabels.spokenAction(d).contains(en ? "schedule" : "赛程"), "Spoken schedule");
    d.input(UP, t + 180);
    check(d.studio.screen.view == Studio.View.FIND, "Search from Games");
    d.input(BACK, t + 390);
    check(d.tabs.focused() && d.nav == 0, "Search restores Games");
    d.input(DOWN, t + 590);
    check(d.page == Deck.Page.SCHEDULE && d.timeline.bar == 0, "Schedule from Games");
    d.input(UP, t + 800);
    d.input(OK, t + 990);
    check(d.page == Deck.Page.HOME && !d.navigation, "Spotlight from Games");
    d.input(UP, t + 1200);
    d.input(LEFT, t + 1260);
    frame(data, s, t + 1260);
    check(d.nav == Deck.FILTER && s.focusBounds.x == 343 - 6, "Filter beside Games");
    d.input(LEFT, t + 1320);
    frame(data, s, t + 1320);
    check(d.nav == Deck.LAYOUT && s.focusBounds.x == 259 - 6, "Layout in the middle");
    d.input(LEFT, t + 1390);
    frame(data, s, t + 1390);
    check(d.tabs.focused() && d.nav == TabNavigation.FIND && !s.labels.contains(search)
        && FocusLabels.focusLabel(d).equals(search), "Icon-only Search retains its spoken name");
    SpokenControls.Item button = searchButton(d, t + 1390);
    check(button.text.equals(search) && button.activate == OK && button.x == 175
        && button.w == 68 && button.h == 68
        && s.focusCount == 1 && s.focusBounds.x == button.x - 6 && s.focusBounds.y == button.y - 6
        && s.focusBounds.width == button.w + 12 && s.focusBounds.height == button.h + 12,
        "Search focus surrounds the same square as the accessibility button");
    d.input(OK, t + 1580);
    check(!d.tabs.focused() && d.studio.screen != null && d.studio.screen.view == Studio.View.FIND,
        "OK opens Search");
    d.input(BACK, t + 1770);
    check(d.tabs.focused() && d.nav == TabNavigation.FIND, "Back restores the magnifier");
    d.input(BACK, t + 1960);
    check(d.tabs.focused() && d.nav == 0, "Back from the magnifier restores Games");
    t += 1960;
    for (int tab : new int[] {2, 3, 4}) {
      d.input(RIGHT, t += 220);
      SpokenControls.Item find = searchButton(d, t);
      check(d.nav == tab && find.x == button.x && find.y == button.y,
          "Search stays beside the logo on " + d.tabs.name(tab));
    }
    SpokenControls.Item find = searchButton(d, t);
    find.focus.run();
    frame(data, s, t);
    check(d.page == Deck.Page.FOLLOWING && d.nav == TabNavigation.FIND
        && s.focusCount == 1 && s.focusBounds.x == find.x - 6
        && FocusLabels.spokenAction(d).equals(search), "Following has one leftmost Search control");
    d.input(RIGHT, t + 220);
    check(d.tabs.focused() && d.nav == 0 && d.page == Deck.Page.HOME,
        "Right from Search skips hidden tools");
  }

  private void chart(DesktopSurface s, boolean en, int look) throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    d.english = en;
    d.appearance = look;
    data.choose("401910132");
    d.input(OK, data.now);
    d.input(RIGHT, data.now + 250);
    Painter p = new DeckPainter(s, d, data.now);
    check(
        GameChart.advantage(p, d.current(), 0, 1) == GameChart.advantage(p, d.current(), 1, -1)
            && GameChart.advantage(p, d.current(), 0, 0) == p.muted,
        "Swap reference without changing team tint");
    Set<Integer> colors =
        new HashSet<>(
            Arrays.asList(
                GameChart.team(p, d.current(), 0),
                GameChart.team(p, d.current(), 1),
                GameChart.result(p, false),
                GameChart.result(p, true)));
    check(colors.size() == 4, "Outcomes distinct from teams");
    check(
        GameChart.bySide(p, d.current(), 1) == GameChart.team(p, d.current(), 0)
            && GameChart.bySide(p, d.current(), 0) == GameChart.team(p, d.current(), 1),
        "NBA away first in every chart");
    TeamColorScenarios.run(p, d.current());
    for (int period : new int[] {0, 1, 63}) {
      d.choices.period = period;
      d.choices.shotTitle = "Q" + period;
      frame(data, s, data.now + period * 500 + 600);
      boolean dataPresent = period != 63;
      String insight = StatGaps.shots(d.current(), d.boards.details(d.current()), en);
      check(insight.contains("43") && insight.contains("8"), "Same makes, different attempts " + insight);
      check(s.labels.contains(insight) == (period == 0), "Full map summary only " + period);
      check(
          s.labels.contains(en ? "Made" : "命中") == dataPresent
              && s.labels.contains(en ? "Missed" : "未中") == dataPresent,
          "Shot key only for mapped shots " + period);
      if (!dataPresent)
        check(s.labels.contains(en ? "No locations for this filter" : "所选范围无坐标"), "Empty filter");
    }
  }

  private void differences() throws Exception {
    TestData data = new TestData();
    leaders(data, false);
    Rankings table = data.deck.browse.ranking;
    Rankings.Row a = table.pages.get(0).rows.get(0), b = table.pages.get(0).rows.get(1);
    Match.Player other = new Match.Player("60002", "Second", "Second", "", "", "", new String[0]);
    b = new Rankings.Row(2, b.team, other.en, new String[6], other);
    table = new Rankings(table.league, Rankings.Metric.PTS, "2011/12",
        Collections.singletonList(new Rankings.Page("", Arrays.asList(a, b))), 2012);
    Subject one = new Subject(table.league, a.team, a.athlete);
    Subject two = new Subject(table.league, b.team, b.athlete);
    PlayerCompare.Pair pair = new PlayerCompare.Pair(one, two, table.metric, table.edition);
    System.arraycopy(new String[] {"66", "28.0", "8.0", "3.5", "1.3", "1.2"}, 0, a.cells, 0, 6);
    System.arraycopy(new String[] {"58", "27.9", "5.4", "4.6", "1.2", "0.3"}, 0, b.cells, 0, 6);
    StatGaps gaps = StatGaps.compare(pair, table);
    check(gaps.note(true, false).startsWith("得分 +0.1") && gaps.note(true, true).contains("REB +2.6")
        && gaps.note(false, true).contains("AST +1.1") && gaps.note(false, false).contains("得分 −0.1"),
        "Direction and decimal precision");
    check(StatGaps.compare(new PlayerCompare.Pair(one, two, table.metric, 1999), table) == null
        && StatGaps.compare(new PlayerCompare.Pair(one, two, Rankings.Metric.PTS_TOTAL,
            table.edition), table) == null, "No cross-season or cross-basis delta");
    b.cells[1] = "28";
    check(StatGaps.compare(pair, table).note(false, true).startsWith("PTS tied"), "No signed zero");
    for (String missing : new String[] {"", "–", "NaN", "null", "10%", "-1"}) {
      b.cells[3] = missing;
      check(StatGaps.compare(pair, table) == null, "No partial comparison " + missing);
    }
    data = new TestData();
    data.choose("401910132");
    Match m = data.deck.hero();
    Match.Detail detail = data.boards.details(m);
    detail.sides[0].stats = Collections.emptyMap();
    check(StatGaps.shots(m, detail, true).isEmpty(), "Incomplete box score");
  }

  private void archivedLeaders(DesktopSurface s, boolean en, boolean large) throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    d.english = en;
    d.reduceMotion = true;
    d.page = Deck.Page.RANKINGS;
    d.navigation = false;
    d.largeRankings(large);
    Browse b = d.browse;
    b.enter(League.PREMIER);
    b.chooseSeason(2021);
    b.metricIndex = Rankings.Metric.forLeague(b.league).indexOf(Rankings.Metric.GOALS);
    Rankings r = LeaderHistory.get(data.names, b.league, b.metric(), b.season);
    b.replaceRanking(d, r, data.now);
    b.focus = Browse.Focus.OPTIONS;
    for (Deck.Key k : new Deck.Key[] {DOWN, RIGHT}) {
      d.input(k, data.now);
      frame(data, s, data.now);
      s.textBounds.check(164, 954);
      shortcut(d, s, data.now);
      check(d.pick == 0 && s.labels.contains(r.pages.get(0).title(en))
          && s.labels.contains(en ? "Compare menu" : "对比菜单"), "Archive qualifier and shortcut");
    }
  }

  int run(DesktopSurface s) throws Exception {
    differences();
    for (boolean en : new boolean[] {false, true}) {
      for (boolean large : new boolean[] {false, true}) {
        rankings(s, en, large);
        archivedLeaders(s, en, large);
      }
      for (int look : new int[] {1, 2}) {
        home(s, en, look);
        chart(s, en, look);
      }
    }
    return count;
  }
}
