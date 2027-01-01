package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;

import java.util.*;

/** Reproducible transition frames with a fixed board clock and no network requests. */
final class MotionScenarios {
  private final DesktopSurface s;
  private int checks;

  MotionScenarios(DesktopSurface s) {
    this.s = s;
  }

  private void check(boolean ok, String label) {
    if (!ok) throw new AssertionError(label);
    checks++;
  }

  private void draw(Deck d, long at) {
    s.labels.clear();
    new DeckPainter(s, d, at).draw();
    check(s.balanced(), "Every clip restored");
  }

  private void frames(Deck d, long at) {
    for (int delta : new int[] {0, 95, 190, 301, 501, 735, 1100}) draw(d, at + delta);
    check(!d.motion.running, "Animation stops at the final frame");
  }

  private void timeline() throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    long t = data.now;
    MotionTimeline m = d.motion;
    m.begin(d, t);
    check(m.change("x", 1, 200).part == 1, "No motion on first snapshot");
    m.end();
    m.begin(d, t + 1);
    check(m.change("x", 2, 200).part == 0 && m.running, "Change starts once");
    m.end();
    m.begin(d, t + 101);
    check(m.change("x", 2, 200).ease() == .5f, "Midpoint");
    m.end();
    m.input(d, LEFT, t + 103);
    m.begin(d, t + 103);
    check(m.change("x", 2, 200).part == 1, "New key cancels transition");
    m.end();
    m.input(d, RIGHT, t + 129);
    m.begin(d, t + 130);
    check(m.change("x", 3, 200).part == 1 && !m.running, "Rapid reversal skips animation");
    m.end();
    m.begin(d, t + 1000);
    check(m.formation("match") == 0, "Lineup entry");
    m.end();
    m.begin(d, t + 1500);
    m.end();
    m.begin(d, t + 1600);
    check(m.formation("match") == 1, "Published XI revealed once");
    m.end();
    for (int mode : new int[] {0, 1, 2}) {
      d.reduceMotion = mode == 0;
      d.effects = mode;
      m.begin(d, t + 2000 + mode);
      check(
          m.reveal("a", mode, 300).part == 1 && !m.running, "Respect system or app motion setting");
      m.end();
    }
    FocusMotion cursor = new FocusMotion();
    cursor.move(120, 160, 550, 70, 18, 0, t, true);
    check(cursor.pulse(t + 320) > .7f && cursor.pulse(t + 680) == 0, "One short focus pulse");
    cursor.move(120, 260, 550, 70, 18, 0, t + 160, true);
    cursor.sample(t + 216);
    float y = cursor.bounds[1];
    check(y > 210 && y < 260, "Ease to a nearby row");
    cursor.move(120, 160, 550, 70, 18, 0, t + 216, true);
    check(
        cursor.bounds[1] == y && cursor.pulse(t + 270) == 0 && cursor.pulse(t + 430) > 0,
        "Retarget and settle once");
    cursor.sample(t + 600);
    check(cursor.bounds[1] == 160 && cursor.pulse(t + 600) == 0, "No queued pulses");
    check(!cursor.settling(t + 286), "Rapid focus does not schedule unused glyph frames");

    Deck bar = new TestData().deck;
    bar.input(UP, t);
    bar.motion.begin(bar, t);
    bar.motion.change("sections", 0, 180);
    bar.motion.end();
    bar.input(RIGHT, t + 80);
    check(!bar.motion.rapidTab, "Up into the bar is not a horizontal repeat");
    bar.input(RIGHT, t + 148);
    check(bar.motion.rapidTab && bar.nav == 3, "Hold arrives at Data");
    bar.motion.begin(bar, t + 148 + 155);
    check(bar.motion.change("sections", 3, 180).part == 1, "No queued animation on release");
    bar.motion.end();
    bar.input(LEFT, t + 1000);
    bar.motion.begin(bar, t + 1115);
    check(bar.motion.change("sections", 2, 180).part == 0, "A later tap still animates");
    bar.motion.end();
  }

  private void standings() throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    long t = data.now;
    d.page = RANKINGS;
    Browse b = d.browse;
    b.enter(League.NBA);
    b.focus = Browse.Focus.RESULTS;
    Rankings r =
        new RankingParser(data.names)
            .parse(League.NBA, Rankings.Metric.TABLE, TestData.bytes("standings-nba"));
    b.replaceRanking(d, r, t);
    d.pick = 1;
    Rankings.Page old = r.pages.get(0);
    List<Rankings.Row> rows = new ArrayList<>(old.rows);
    Collections.swap(rows, 0, 1);
    Rankings.Page next = new Rankings.Page(old.group, rows);
    check(TableEffects.positions(old, next)[1] == 0, "Same conference exchange");
    draw(d, t);
    b.replaceRanking(
        d, new Rankings(r.league, r.metric, r.season, Collections.singletonList(next)), t + 1);
    check(d.pick == 0 && d.rankingRows().get(d.pick) == old.rows.get(1), "Anchor follows team");
    frames(d, t + 1);
    Collections.reverse(rows);
    check(
        TableEffects.positions(old, new Rankings.Page(old.group, rows)) == null,
        "Large reorder skips");
    check(
        TableEffects.positions(old, new Rankings.Page("Other", old.rows)) == null,
        "No cross-group paths");
    d.largeRankings(true);
    draw(d, t + 600);
    b.more = true;
    frames(d, t + 650);
    check(s.labels.contains("近十场"), "Column header and cells change together");

    d.pick = -1;
    new DatePicker(d, League.NBA, t).days();
    d.menu.cursor = 1;
    draw(d, t + 1300);
    d.input(OK, t + 1500);
    d.timeline.publish(League.NBA, Collections.emptyList(), t + 1500);
    frames(d, t + 1500);
    check(
        d.page == SCHEDULE && d.timeline.period.key.endsWith("01") && s.labels.contains("暂无比赛"),
        "Selected local day with no games");
    d.input(BACK, t + 2300);
    check(d.page == RANKINGS && b.ranking != null && b.more, "Back restores the prior ranking");
  }

  private void matches() throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    long t = data.now;
    data.choose("401910132");
    Match m = d.hero();
    Match.Detail detail = d.boards.details(m);
    int[][] points = Advanced.breakdown(m, detail);
    check(
        points != null
            && Arrays.equals(points[0], new int[] {58, 42, 22})
            && Arrays.equals(points[1], new int[] {64, 33, 18}),
        "Reconciled away-first breakdown");
    check(Advanced.breakdown(m, new Match.Detail(m.key, t)) == null, "Missing box score");
    check(Advanced.breakdown(m, new Match.Detail("another", t)) == null, "Different event");
    String key = "freeThrowsMade-freeThrowsAttempted";
    String saved = detail.sides[0].stats.put(key, "9-8");
    check(Advanced.breakdown(m, detail) == null, "Rejected contradictory attempts");
    detail.sides[0].stats.put(key, saved);
    List<PlayerMotion.Score> other = PlayerMotion.companions(d, m);
    check(
        other.size() == 2
            && !other.get(0).match.key.equals(m.key)
            && !other.get(0).accepts(other.get(1).match),
        "Exactly two distinct companions");
    draw(d, t);
    d.input(OK, t + 250);
    d.tab = 3;
    d.extra = 2;
    frames(d, t + 250);
    check(
        s.labels.contains("ATL    +7")
            && s.labels.contains("-6")
            && s.labels.contains("+9")
            && s.labels.contains("+4"),
        "Three components equal seven");
    d.input(OK, t + 890);
    frames(d, t + 890);
    check(s.labels.contains("DEN    -7") && s.labels.contains("-9"), "Reverse perspective");
    d.studio.match(m);
    d.studio.open(Studio.View.NBA);
    draw(d, t + 1600);
    d.input(DOWN, t + 1900);
    frames(d, t + 1900);
    check(
        s.labels.contains("121 – 115") && s.labels.contains("122 – 115"),
        "Two selectable shots at one game clock");
    d.studio.screen.option = Math.max(4, m.period) + 2;
    d.studio.rebuild();
    frames(d, t + 2600);
    Rotation.Unit one =
        new Rotation.Unit(new LinkedHashSet<>(Arrays.asList("1", "2", "3", "4", "5")), 0);
    Rotation.Unit two =
        new Rotation.Unit(new LinkedHashSet<>(Arrays.asList("3", "5", "6", "2", "7")), 0);
    ReportEffects.Lineup slots = new ReportEffects.Lineup(two, new ReportEffects.Lineup(one, null));
    check(
        Arrays.equals(slots.current, new String[] {"6", "2", "3", "7", "5"}),
        "Retain shared players");
    CenterScenarios examples = new CenterScenarios(data);
    for (String example : new String[] {"ucl", "mls"}) {
      Match game = examples.game(example, example.equals("ucl") ? League.CHAMPIONS : League.MLS);
      d.studio.match(game);
      d.studio.open(Studio.View.FOOT);
      d.studio.screen.option = example.equals("ucl") ? 1 : 0;
      d.studio.rebuild();
      draw(d, t + 3200);
      if (example.equals("ucl")) {
        List<Analysis.Play> kicks = d.boards.details(game).analysis.shootout;
        check(PlayPanel.ordered(kicks), "Confirmed shootout sequence");
        check(
            !PlayPanel.ordered(Arrays.asList(kicks.get(0), kicks.get(0))),
            "Ambiguous sequence stays a list");
        check(d.studio.rows.get(1).value.equals("—"), "Hide future kicks");
      }
      d.input(DOWN, t + 3600);
      frames(d, t + 3600);
      if (example.equals("ucl"))
        check(!d.studio.rows.get(1).value.equals("—"), "Reveal only selected kick");
      d.input(UP, t + 4300);
      frames(d, t + 4300);
      if (example.equals("ucl"))
        check(d.studio.rows.get(1).value.equals("—"), "Hide future kicks on rewind");
    }
  }

  private void boards() throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    long t = data.now;
    data.choose("401884700");
    Match match = d.hero();
    d.motion.reset();
    draw(d, t);
    d.input(STAR, t + 200);
    draw(d, t + 200);
    check(d.favorite(match) && d.motion.running, "Star is immediately selected");
    d.input(STAR, t + 220);
    draw(d, t + 220);
    check(!d.favorite(match) && !d.motion.running, "Rapid undo");
    d.video.available(match.key);
    frames(d, t + 600);
    check(s.labels.contains("看直播"), "Verified live button");
    d.video.available("");
    draw(d, t + 1160);
    check(!s.labels.contains("看直播"), "No stale live control");
    d.mode = 1;
    d.library.layout = 2;
    d.focusGame(d.list().get(0));
    Match old = d.list().get(0), side = d.list().get(1);
    draw(d, t + 1700);
    d.input(RIGHT, t + 1900);
    d.input(OK, t + 2100);
    check(d.menu.active(), "Three-way chooser");
    d.input(DOWN, t + 2300);
    d.input(OK, t + 2500);
    check(
        d.list().get(0).key.equals(side.key) && d.list().get(1).key.equals(old.key),
        "Swap by event key");
    draw(d, t + 2500);
    check(d.motion.running && s.focusCount == 1, "One highlighted path during exchange");
    frames(d, t + 2650);
    d.library.assign(0, side.key);
    frames(d, t + 3250);
    d.page = SCHEDULE;
    d.focusGame(match);
    draw(d, t + 3900);
    d.input(OK, t + 4200);
    draw(d, t + 4200);
    d.input(BACK, t + 4700);
    draw(d, t + 4700);
    check(d.page == SCHEDULE && d.motion.restore(match.key) == 0, "Return to the exact event");
    d.input(DOWN, t + 4950);
    draw(d, t + 4950);
    check(d.motion.restore(match.key) == 1, "New key cancels return marker");
    d.openMatch(match);
    d.tab = 1;
    d.extra = 0;
    frames(d, t + 5600);
    d.input(OK, t + 6300);
    d.input(RIGHT, t + 6600);
    d.input(BACK, t + 6900);
    draw(d, t + 6900);
    d.input(DOWN, t + 7200);
    frames(d, t + 7200);
    check(d.extra == 1 && s.labels.contains("Dayot Upamecano"), "Roster destination");
    check(
        ReportEffects.extra("45+2′").equals("45") && ReportEffects.extra("46′").isEmpty(),
        "Separate added-time sections");
  }

  private void archives() throws Exception {
    TestData data = new TestData();
    Deck deck = data.deck;
    long now = data.now;
    data.choose("401910132");
    Match match = deck.hero();
    Match.Player p = deck.boards.details(match).sides[0].players.get(0);
    Subject who = new Subject(match.league, match.home, p);
    deck.library.goals.put(who.key, "PTS 20");
    deck.studio.match(match);
    deck.studio.open(Studio.View.RECENT);
    deck.studio.screen.subject = who;
    deck.studio.rebuild();
    frames(deck, now);
    check(s.labels.contains(Milestone.progress(true, p, "PTS 20") + " / 20"), "Live record only");
    deck.studio.close();
    Directory.Entry e = deck.directory.current = new Directory.Entry(match.league, match.home, p);
    e.tab = 1;
    e.trend = 0;
    for (int year : new int[] {2026, 2025, 2023})
      e.history.add(
          new Archive.Season(year, "" + year, "Denver", "丹佛", "nba", new String[] {"12"}));
    frames(deck, now + 700);
    check(
        s.labels.contains("暂无") && !CareerPlot.connected(e.history.get(2), e.history.get(1), 0),
        "Missing year stays open");
    e.tab = 2;
    e.trend = -1;
    e.awards.add(new Archive.Award("MVP", "2025", "", ""));
    e.awards.add(new Archive.Award("Team title", "2025", "Denver", "nba"));
    draw(deck, now + 1300);
    e.honours.input(deck, Deck.Key.DOWN);
    e.honours.input(deck, Deck.Key.OK);
    check(
        deck.menu.yearAwards
            && deck.menu.items.size() == 2
            && deck.menu.items.get(0).icon == Icon.MEDAL
            && deck.menu.items.get(1).icon == Icon.CUP,
        "Two sources, one year");
    frames(deck, now + 1600);
    check(s.labels.contains("个人奖项") && s.labels.contains("球队冠军"), "Different honour labels");
  }

  private void player() {
    check(
        PlayerMotion.strip(0, true) == 0
            && PlayerMotion.strip(75, true) == .5f
            && PlayerMotion.strip(150, true) == 1,
        "Score entry");
    check(
        PlayerMotion.strip(2850, true) == 1
            && PlayerMotion.strip(2925, true) == .5f
            && PlayerMotion.strip(3000, true) == 0,
        "Score exit");
    check(
        PlayerMotion.strip(0, false) == 1
            && PlayerMotion.strip(2999, false) == 1
            && PlayerMotion.strip(3000, false) == 0,
        "Reduced motion duration");
    for (int w : new int[] {960, 1280, 1366, 1920, 3840}) {
      int h = Math.round(w * 9f / 16);
      for (int[] source : new int[][] {{0, 0}, {1280, 720}, {640, 480}, {1920, 800}, {720, 1280}}) {
        for (boolean split : new boolean[] {true, false}) {
          PlayerLayout p = new PlayerLayout(w, h, source[0], source[1], split);
          check(
              p.x >= 0 && p.y >= 0 && p.x + p.width <= p.column && p.y + p.height <= h,
              "Bounded playback surface");
          check(
              split ? p.column < w - p.inset - p.panelWidth : p.column == w,
              "Disjoint scores or full-screen playback");
          PlayerLayout left = new PlayerLayout(w, h, source[0], source[1], split, true);
          check(
              left.offset == w - p.column && left.x == left.offset + p.x
                  && left.width == p.width && left.height == p.height
                  && left.x + left.width <= w && (!split || left.x > p.inset + p.panelWidth),
              "Mirrored current game column leaves the full video visible");
          check(
              Math.abs(p.width * source[1] - p.height * source[0])
                  <= Math.max(source[0], source[1]),
              "Decoded aspect ratio");
        }
      }
    }
    for (int count = 8; count <= 40; count++) {
      int end = 0;
      for (int i = 0; i < count; i++) {
        int y = PlayerLayout.barTop(574, 120, VideoSelection.firstVisible(i, count), count);
        check(y >= end && y <= 454 && (i != 0 || y == 0), "Scrollbar stays on its track");
        end = y;
      }
      check(end == 454, "Last feed reaches the bottom");
    }
    check(
        PlayerMotion.dockAlpha(.5f) == 0
            && PlayerMotion.dockAlpha(0) == 1
            && PlayerMotion.dockAlpha(1) == 1,
        "Dock changes sides at zero opacity");
    check(PlayerMotion.fraction(1100, 1000, 200) == .5f, "First frame handoff");
  }

  private void kickoff() throws Exception {
    TestData data = new TestData();
    long at = TestData.evening();
    Match game = data.kickoff(at);
    Deck d = data.deck;
    for (boolean en : new boolean[] {false, true}) {
      d.english = en;
      for (int mode : new int[] {0, 2}) {
        d.mode = mode;
        d.appearance = 1 + mode / 2;
        d.reduceMotion = mode == 2;
        for (boolean saved : new boolean[] {false, true}) {
          if (saved != d.favorite(game)) {
            d.focusHero(1);
            d.input(OK, at);
            d.focusHero(0);
          }
          draw(d, at + 1800);
          check(d.hero().key.equals(game.key) && d.favorite(game) == saved, "kickoff fixture");
          check(
              s.labels.contains("19:30")
                  && s.labels.contains(d.tr("比赛详情", "Game details"))
                  && s.labels.stream().anyMatch(i -> i.contains("12-5-1")),
              "time, records and action remain visible");
          check(
              !s.labels.contains(d.tr("一小时内开赛", "Starts within the hour"))
                  && !s.labels.contains(d.tr("你关注了这场比赛", "You follow this game")),
              "no second status line");
          HeroActions row = new HeroActions(d, game, at);
          check(
              row.top() - 10 >= 563 + 18 + 12
                  && row.top() + HeroActions.HEIGHT + 10 <= 736 - 22 - 12,
              "focus ring clears records and next rail");
          check(
              new SpokenControls(d, at)
                  .items.stream()
                      .anyMatch(
                          i ->
                              i.identity.equals(game.key + "/open")
                                  && i.y == row.top()
                                  && i.x == row.detailsX
                                  && i.h == HeroActions.HEIGHT),
              "action accessibility and drawing share bounds");
        }
      }
    }
  }

  int run() throws Exception {
    kickoff();
    timeline();
    checks += new LiveMotionScenarios().run(s);
    checks += new CrestTimelineScenarios().run();
    checks += new DesignScenarios().run(s);
    standings();
    matches();
    boards();
    archives();
    player();
    return checks;
  }
}
