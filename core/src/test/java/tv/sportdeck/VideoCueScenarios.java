package tv.sportdeck;

import java.util.*;

/** Real drawing and visibility changes under a deterministic playback clock. */
final class VideoCueScenarios {
  private final DesktopSurface s;
  private int checks;

  private VideoCueScenarios(DesktopSurface s) {
    this.s = s;
  }

  private void check(boolean pass, String reason) {
    if (!pass) throw new AssertionError(reason);
    checks++;
  }

  static int run() throws Exception {
    VideoCueScenarios test = new VideoCueScenarios(new DesktopSurface());
    test.panels();
    test.editor();
    test.replay();
    return test.checks;
  }

  private long frame(StatsPanel panel, long time, boolean moving) {
    s.beginFrame(false);
    s.labels.clear();
    s.g.clearRect(0, 0, 500, 780);
    check(panel.draw(s, time) == moving, "Stats presentation lifetime " + time);
    check(s.balanced(), "Stats clipping");
    return hash(0, 0, 500, 680);
  }

  private long hash(int x, int y, int w, int h) {
    long result = 37;
    for (int j=y; j<y+h; j+=2)
      for (int i=x; i<x+w; i+=2) result = 31*result + s.frame.getRGB(i,j);
    return result;
  }

  private void panels() throws Exception {
    TestData data = new TestData();
    Match m = data.feed.parse(League.NBA, TestData.bytes("nbaPrev")).get(0);
    Match.Detail detail = new SummaryParser(data.names).parse(m, TestData.bytes("detail-"+m.id), data.now);
    Deck deck = new Deck(new Boards());
    deck.catalog = data.names;
    deck.boards.replace(m.league, Collections.singletonList(m), data.now);
    deck.boards.put(detail);
    deck.reconcile(data.now);
    WatchSession session = new WatchSession(deck,m,data.now);
    for (boolean english : new boolean[] {false,true}) {
      for (boolean dark : new boolean[] {true,false}) {
        StatsPanel panel = new StatsPanel(session,english,dark);
        panel.bind(data.now,false,1000);
        long home = frame(panel,1000,false);
        panel.move(1);
        panel.bind(data.now,false,1200);
        long slide = frame(panel,1430,true);
        long next = frame(panel,1800,false);
        check(home!=slide && next!=slide && next!=home,"Only the sheet moves below the current score");
        panel.players();
        panel.bind(data.now,false,2000);
        long relay = frame(panel,2210,true);
        check(s.labels.contains(m.displayScore()), "One real score during the crest relay");
        long rings = frame(panel,2500,true);
        long still = frame(panel,2900,false);
        check(relay!=rings && rings!=still,"Crests arrive, shooting ticks settle");
        panel.bind(data.now,false,3200);
        check(frame(panel,3250,false)==still,"Same athlete does not replay the ring");
        panel.move(1);
        panel.bind(data.now,false,3300);
        frame(panel,3500,true);
        panel.team(1);
        panel.bind(data.now,false,3580);
        frame(panel,3810,true);
        panel.back();
        panel.bind(data.now,false,4000);
        frame(panel,4110,true);
        check(frame(panel,4630,false)==next, "Back returns to the same detail sheet");
        ScoreStrip strip = new ScoreStrip(session, english, data.now,false);
        s.labels.clear();
        strip.draw(s,.17f,0,1);
        check(s.labels.contains(m.displayScore()) && s.labels.size()==1,"Score opens first");
        strip.draw(s,1,0,1);
        check(s.labels.size()>3,"Teams and clock follow");
        session.adjust(120,data.now);
        ScoreStrip delay = new ScoreStrip(session,english,data.now,true);
        s.labels.clear();
        delay.draw(s,1,119,.4f);
        check(!s.labels.contains(m.displayScore()) && s.balanced(),"Changing digits keep delayed score hidden");
        session.adjust(-120,data.now);
      }
    }

    StatsPanel guarded = new StatsPanel(session,true,true);
    guarded.bind(data.now,false,5000);
    guarded.players();
    guarded.bind(data.now,false,5050);
    frame(guarded,5150,true);
    ViewerPlayback.menu(deck,m);
    deck.input(Deck.Key.OK,data.now);
    guarded.bind(data.now,false,5160);
    long split=frame(guarded,5380,true);
    check(!guarded.inPlayers() && !s.labels.contains(m.displayScore()),"No protected header or player");
    check(frame(guarded,6200,false)!=split,"Shields close once");
    guarded.move(1);
    guarded.bind(data.now,false,6300);
    frame(guarded,6650,true);
    check(!s.labels.contains(m.displayScore()),"Changing protected pages stays protected");
    VideoSelection feeds = new VideoSelection(Arrays.asList("A","B"));
    feeds.missing(1,100);
    long at = feeds.retryDeadline(1);
    check(feeds.unavailable(1,at-1) && !feeds.unavailable(1,at),"Retry arrow uses the actual deadline");
  }

  private void draw(Deck d,long time) {
    s.labels.clear();
    new DeckPainter(s,d,time).draw();
    check(s.balanced(), "Multiview and replay restore clipping");
  }

  private void editor() throws Exception {
    TestData data = new TestData();
    Deck d=data.deck;
    d.library.layout=1;
    d.studio.root();
    draw(d,1000);
    d.library.smart=!d.library.smart;
    draw(d,1200);
    draw(d,1420);
    check(d.motion.running,"Director switch");
    d.studio.open(Studio.View.WALL);
    draw(d,2100);
    for (int layout : new int[]{2,0,1}) {
      long time = layout==2 ? 3000 : layout==0 ? 4000 : 5000;
      d.library.layout=layout;
      d.studio.rebuild();
      draw(d,time);
      draw(d,time+280);
      check(d.motion.running,"Native editor layout split");
      draw(d,time+810);
    }
    List<Match> games=d.homeGames();
    check(games.size()>=2,"Two real fixture identities");
    d.library.assign(0,games.get(0).key);
    d.library.assign(1,games.get(1).key);
    d.studio.rebuild();
    draw(d,6000);
    draw(d,6250);
    check(d.motion.running,"Pinning an edited slot");
    draw(d,6800);
    d.library.assign(0,games.get(1).key);
    d.studio.rebuild();
    draw(d,7000);
    draw(d,7270);
    check(d.motion.running && d.library.pins.get(1).equals(games.get(0).key),
        "Exchanging two slots uses their real game keys");
    d.reduceMotion=true;
    draw(d,7300);
    check(!d.motion.running,"Reduced motion settles immediately");
  }

  private void replay() throws Exception {
    TestData data = new TestData();
    Deck d=data.deck;
    d.english=true;
    ParallelDay day=ParallelDemo.sample();
    d.studio.replay=day;
    d.studio.open(Studio.View.PLAY);
    draw(d,1000);
    day.step(1);
    draw(d,1200);
    draw(d,1530);
    check(d.motion.running && day.elapsed==83*60000,"Demo seeks to a real scoring play");
    draw(d,2110);
    day.showPoints=true;
    draw(d,2300);
    draw(d,2670);
    check(d.motion.running && day.standings().size()==4,"Two cards to four rows");
    draw(d,3200);
    day.step(1);
    draw(d,3400);
    draw(d,3760);
    check(d.motion.running && day.standings().get(0).team.id.equals("sample-B"),
        "Ranking transition preserves the new leader");
    draw(d,4300);
    day.showPoints=false;
    draw(d,4550);
    draw(d,4910);
    draw(d,5450);
    ViewerPlayback.menu(d,day.games.get(0).game);
    d.input(Deck.Key.OK,5600);
    check(day.masked(d),"Protected match in a shared clock");
    draw(d,5750);
    int from=day.elapsed;
    day.move(d,-1);
    draw(d,6000);
    draw(d,6290);
    check(day.elapsed==from-60000 && !s.labels.contains("Next score"),
        "Protected one-minute step has no scoring preview");
    draw(d,6900);
    check(!d.motion.running,"No permanent replay frame loop");
  }
}
