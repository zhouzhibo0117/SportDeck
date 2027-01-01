package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Rankings.*;

import java.util.*;

/** Check source identity, fixed-size cues and final native frames with an injected clock. */
final class TableCueScenarios {
  private int checks;
  private final DesktopSurface s = new DesktopSurface();

  private TableCueScenarios() throws Exception {}

  static int run() throws Exception {
    TableCueScenarios tests = new TableCueScenarios();
    tests.formats();
    tests.rows();
    tests.players();
    tests.awards();
    tests.legs();
    return tests.checks;
  }

  private void expect(boolean pass, String label) {
    if (!pass) throw new AssertionError(label);
    checks++;
  }

  private void frame(Deck d, long time) {
    s.labels.clear();
    new DeckPainter(s,d,time).draw();
    expect(s.balanced(), "No leaked ranking or box score clips");
  }

  private void formats() {
    expect(RankCues.halfUnits("0.5")==1 && RankCues.halfUnits("30.5")==61
        && RankCues.halfUnits("20")==40, "Integer and half-game gaps");
    for (String bad : new String[] {"–","null","NaN","-0.5","20.75","Infinity"})
      expect(RankCues.halfUnits(bad)<0, "Invalid gap " + bad);
    expect(RankCues.runLength("L20")==-20 && RankCues.runLength("W33")==33
        && RankCues.runLength("W 7")==7, "Winning and losing streaks");
    expect(RankCues.runLength("L-1")==0 && RankCues.runLength("–")==0, "No fake form");
    int[] gap=HonourCues.longest(new TreeSet<>(Arrays.asList(1947,1956,1975,2015,2017,2018,2022)));
    expect(Arrays.equals(gap,new int[] {1975,2015}), "Separate titles with an exact 40-year gap");
  }

  private int[] band() {
    return s.frame.getRGB(1270,450,540,34,null,0,540);
  }

  private int changed(int[] a, int[] b, int left, int right) {
    int count=0;
    for(int i=0;i<a.length;i++) {
      int x=i%540+1270;
      if (x>=left && x<=right && a[i]!=b[i]) count++;
    }
    return count;
  }

  private void rows() throws Exception {
    TestData sample=new TestData();
    Deck d=sample.deck;
    long t=sample.now;
    d.page=Deck.Page.RANKINGS;
    d.navigation=false;
    Browse b=d.browse;
    b.enter(League.NBA);
    Rankings source=new RankingParser(sample.names)
        .parse(League.NBA,Metric.TABLE,TestData.bytes("standings-nba"));
    Page original=source.pages.get(0);
    Row old=original.rows.get(0);
    for (String[] values:new String[][] {
        {"15.5","W20","10-0"},{"20","L20","0-10"},{"30.5","W33","10-0"},{"1.5","W7","7-3"}}) {
      List<Row> rows=new ArrayList<>(original.rows);
      String[] stats=old.cells.clone();
      stats[3]=values[0];
      stats[6]=values[1];
      stats[7]=values[2];
      rows.set(0,new Row(old.rank,old.team,old.player,stats));
      b.replaceRanking(d,new Rankings(source.league,source.metric,source.season,
          Collections.singletonList(new Page(original.group,rows))),t);
      b.focus=Browse.Focus.RESULTS;
      d.pick=-1;
      frame(d,t);
      d.pick=0;
      frame(d,t+50);
      frame(d,t+486);
      int[] motion=band();
      expect(d.motion.running, "Focused ranking runs once");
      frame(d,t+950);
      int[] settled=band();
      expect(!d.motion.running,"Settled ranking releases frame clock");
      expect(changed(motion,settled,1350,1372)>40,"Single ball for "+stats[3]);
      expect(changed(motion,settled,1618,1700)>35,"Streak direction for "+stats[6]);
      expect(changed(motion,settled,1720,1799)>50,"Last-ten markers");
      expect(changed(motion,settled,1270,1332)==0 && changed(motion,settled,1373,1617)==0
          && changed(motion,settled,1701,1716)==0,"Annotations stay in their own columns");
      d.pick=1;
      d.reduceMotion=true;
      frame(d,t+1080);
      d.pick=0;
      frame(d,t+1220);
      expect(!d.motion.running && Arrays.equals(settled,band()),"Reduced motion uses native cells");
      d.reduceMotion=false;
      t+=2000;
    }
  }

  private static Match.Player player(String... line) {
    return new Match.Player("probe","Player","Player","3","G","",line);
  }

  private void players() throws Exception {
    Match.Player line=player("33","8","10","11-27","4-9","-2","32","0","0","1","7-7","5");
    expect(Arrays.equals(PlayerCues.scoring(line),new int[]{7,4,7}), "Basket types reconcile");
    expect(PlayerCues.second(line)==2, "Assists count towards a double-double");
    expect(PlayerCues.second(player("20","2","8","-","-","12","41","1","0","11"))<0,
        "Minutes, turnovers and plus/minus do not complete a double-double");
    expect(PlayerCues.doubles(line) == 2, "Points and assists reach double digits");
    expect(PlayerCues.doubles(player("30","12","11")) == 3,
        "Do not label a triple-double as a double-double");
    expect(PlayerCues.doubles(player("30","12","11","-","-","12","41","10","–","11")) == 4,
        "Count steals but ignore unreported blocks and unrelated double-digit values");
    expect(PlayerCues.doubles(player("30","12","11","-","-","-","-","10","10")) == 5,
        "All five positive categories reach double digits");
    expect(PlayerCues.doubles(player("9","10","10")) == 0,
        "The points-linked cue requires ten points");
    line.stats[3]="3-4";
    expect(PlayerCues.scoring(line)==null, "Reject more threes than field goals");
    line.stats[3]="11-27";
    line.stats[10]="6/7";
    expect(PlayerCues.scoring(line)==null, "Never reconstruct missing points");
    expect(PlayerCues.shots(player("3-1"),0)==null && PlayerCues.shots(player("–"),0)==null,
        "No invented attempts");
    TestData sample=new TestData();
    Deck d=sample.deck;
    long t=sample.now;
    sample.choose("401910132");
    d.input(OK,t);
    d.tab=4;
    d.extra=4;
    d.pick=0;
    frame(d,t+100);
    d.input(RIGHT,t+410);
    frame(d,t+410);
    frame(d,t+725);
    expect(d.shooting && d.pick==0 && d.motion.running, "Same player through sheet switch");
    frame(d,t+1320);
    frame(d,t+2710);
    expect(!d.motion.running && s.labels.contains("投篮"),"Shooting page finishes");
    d.input(LEFT,t+2840);
    frame(d,t+2840);
    frame(d,t+3150);
    expect(!d.shooting && d.pick==0, "Reverse sheet transition");
    d.reduceMotion=true;
    frame(d,t+3300);
    expect(!d.motion.running && s.labels.contains("基础"),"Reduce motion during handoff");
    d.input(BACK,t+3500);
    expect(d.pick==-1 && d.page==Deck.Page.DETAIL, "Back releases the row, keeps detail");
  }

  private void awards() throws Exception {
    TestData sample=new TestData();
    Deck d=sample.deck;
    long t=sample.now;
    sample.choose("401910132");
    d.directory.open(League.NBA,d.hero().teamAt(0),null);
    Directory.Entry entry=d.directory.current;
    entry.tab=2;
    entry.awards.clear();
    for(int year:new int[]{2000,2001,2002,2005,2006})
      entry.awards.add(Archive.Award.season(League.NBA,AwardType.TITLE,year));
    entry.honours.refresh();
    frame(d,t);
    entry.honours.toggle();
    frame(d,t+110);
    frame(d,t+1400);
    expect(s.labels.contains("3 年"),"Title ruler uses the gap between runs");
    entry.honours.toggle();
    frame(d,t+1850);
    frame(d,t+2650);
    expect(s.labels.contains("两连冠") && s.labels.contains("三连冠"),"Separate runs");
    frame(d,t+3100);
    expect(!d.motion.running && !s.labels.contains("两连冠"),"No perpetual title draw");
  }

  private void legs() throws Exception {
    TestData sample=new TestData();
    sample.choose("401884700");
    Match live=sample.deck.hero();
    expect(BracketCues.scoreFor(live,live.away.id)<0,"A live leg is not a final result");
    Match game = new Match(live.league,live.id,live.start,Match.State.FINAL,"","",0,
        live.home,live.away,"","","");
    expect(BracketCues.scoreFor(game,game.away.id)==game.away.score
        && BracketCues.scoreFor(game,game.home.id)==game.home.score,"Score follows the team ID");
    expect(BracketCues.scoreFor(game,"unrelated")<0 && BracketCues.scoreFor(game,"")<0,
        "No goals from another tie");
    Match.Team team=game.teamAt(0);
    CareerTeams.Stint club=new CareerTeams.Stint(team,"2020-CURRENT",game.league);
    CareerTeams.Stint known=new CareerTeams.Stint(team,"2022-2024",game.league);
    CareerTeams.Stint inactive=new CareerTeams.Stint(team,"2016-2017",game.league);
    for (boolean stats : new boolean[]{false, true}) {
      for (int focus = 0; focus < Directory.STINTS; focus++) {
        float top = ArchiveCues.timelineTop(stats, focus);
        float bottom = top + 2 * CareerPainter.stintHeight(stats);
        expect(top >= 486 && bottom <= (stats ? 789 : 862), "Timeline within career panel");
        for (int i = 0; i < Directory.STINTS; i++) {
          float center = CareerPainter.stintCenter(stats, i), half = stats ? 34 : 39;
          boolean outside = center - half >= bottom || center + half <= top;
          boolean inside = center - half >= top && center + half <= bottom;
          expect(i / 2 == focus / 2 ? outside : inside, "Never split a history row");
        }
      }
    }
    expect(ArchiveCues.overlap(club,Arrays.asList(inactive,known),2026)==known,
        "Only overlapping career spells");
    expect(ArchiveCues.overlap(club,Collections.singletonList(known),2021)==null,
        "Do not cross a historical cutoff");
  }
}
