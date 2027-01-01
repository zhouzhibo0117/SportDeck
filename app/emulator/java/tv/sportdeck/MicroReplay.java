package tv.sportdeck;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.SystemClock;
import android.view.View;
import java.lang.reflect.Field;
import java.util.*;

/** Exercise the installed Activity and sample the composited TV window, not a desktop copy. */
final class MicroReplay {
  private final RemoteWalk walk;
  private final EmulatorSuite suite;
  private final CrestGallery gallery;
  private final View board;
  private final Deck d;
  private final TestData data;
  private final Match fixture;

  MicroReplay(RemoteWalk walk) throws Exception {
    this.walk=walk;
    suite=walk.suite;
    gallery=new CrestGallery(suite,walk.folder);
    MainActivity activity=read(walk,"activity",MainActivity.class);
    board=read(activity,"stage",View.class);
    d=read(activity,"deck",Deck.class);
    data=new TestData();
    data.choose("401910132");
    fixture=data.deck.hero();
    LiveEngine live=read(activity,"live",LiveEngine.class);
    WatchDiscovery video=read(activity,"video",WatchDiscovery.class);
    runFrame(()->{
      live.stop();
      video.stop();
      d.english=false;
      d.appearance=2;
      d.logoMotion=true;
      d.mode=0;
      d.interacted=true;
      d.effects=0;
      d.paused=true;
      d.navigation=false;
      d.reduceMotion=false;
      d.cursor.leaveRail();
      d.page=Deck.Page.HOME;
      d.motion.reset();
      d.moments.resume();
      for(League l:League.values())
        d.boards.replace(l,Collections.emptyList(),System.currentTimeMillis());
      publish(liveGame(97,99,"0:18"));
      d.focusHero(0);
    });
  }

  private static <T> T read(Object parent,String key,Class<T> type) throws Exception {
    Field f=parent.getClass().getDeclaredField(key);
    f.setAccessible(true);
    return type.cast(f.get(parent));
  }

  private void runFrame(Runnable action){
    suite.runOnMainSync(()->{action.run();board.invalidate();});
  }

  private static Match.Team scored(Match.Team t,int score){
    return new Match.Team(t.id,t.en,t.zh,t.shortEn,t.abbr,t.logo,t.record,t.color,score,-1,
        Collections.emptyList(),Collections.emptyMap());
  }

  private Match liveGame(int left,int right,String clock){
    return new Match(League.NBA,"99171111",fixture.start,Match.State.LIVE,
        "STATUS_IN_PROGRESS",clock,4,scored(fixture.home,right),scored(fixture.away,left),
        fixture.venue,fixture.background,fixture.logo);
  }

  private void publish(Match m){
    long now=System.currentTimeMillis();
    List<Match> list=Collections.singletonList(m);
    d.moments.change(m.league,list,now);
    d.boards.replace(m.league,list,now);
    d.reconcile(now);
    d.focusGame(m);
  }

  private Bitmap grab(String name) throws Exception {
    Bitmap image=walk.capture(name);
    if (image.getWidth()!=1920 || image.getHeight()!=1080)
      throw new AssertionError("Use 1920x1080 TV display");
    return image;
  }

  private void save(Bitmap image,String name) throws Exception {
    if(!walk.folder.isEmpty())gallery.save(image,name);
    image.recycle();
  }

  private void sample(String name,Runnable apply,int after) throws Exception {
    runFrame(apply);
    SystemClock.sleep(after);
    save(grab(name),name);
  }

  private int changes(Bitmap a,Bitmap b,int x,int y,int w,int h){
    int[] first=new int[w*h],last=new int[w*h];
    a.getPixels(first,0,w,x,y,w,h);
    b.getPixels(last,0,w,x,y,w,h);
    int count=0;
    for(int i=0;i<first.length;i++){
      int c=first[i],e=last[i];
      if(Math.abs(Color.red(c)-Color.red(e))+Math.abs(Color.green(c)-Color.green(e))
          +Math.abs(Color.blue(c)-Color.blue(e))>68)count++;
    }
    return count;
  }

  private void shot() throws Exception {
    Match.Detail full=data.boards.details(fixture);
    Match.Detail first=new Match.Detail(fixture.key,full.fetched-1);
    for(int j=0;j<2;j++){
      first.sides[j].shots.addAll(full.sides[j].shots);
      first.sides[j].stats=full.sides[j].stats;
    }
    first.sides[1].shots.remove(97);
    sample("06-before",()->{
      publish(fixture);
      d.boards.put(first);
      d.openMatch(fixture);
      d.tab=1;
    },1000);
    runFrame(()->d.boards.put(full));
    SystemClock.sleep(155);
    Bitmap mid=grab("06-motion");
    SystemClock.sleep(740);
    Bitmap end=grab("06-settled");
    int change=changes(mid,end,394,663,88,89);
    suite.report.append("shot moving pixels ").append(change).append('\n');
    save(mid,"06-motion");save(end,"06-settled");
    if (change<8) throw new AssertionError("Missing new NBA shot");
    runFrame(()->{
      if (!d.choices.shotMenu(full)) throw new AssertionError("Missing shot filters");
      d.menu.cursor=2;
    });
    SystemClock.sleep(320);
    walk.key(RemoteWalk.OK);
    walk.expect("Quarter two shot filter",deck->deck.choices.period==2 && !deck.menu.active());
    SystemClock.sleep(160);
    Bitmap filtered=grab("26-period");
    SystemClock.sleep(530);
    Bitmap settled=grab("26-end");
    int moved=changes(filtered,settled,290,535,1340,391);
    suite.report.append("filtered shot pixels ").append(moved).append('\n');
    save(filtered,"26-period");
    save(settled,"26-end");
    if(moved<30)throw new AssertionError("No visible shot filter transition");
    walk.key(RemoteWalk.BACK);
    walk.expect("Back from shot chart",deck -> deck.page==Deck.Page.HOME);
  }

  private static Rankings simulation(Rankings original) {
    // Keep the reviewed examples out of the production feed. Figures are internally consistent.
    int[][] wl={{56,8},{52,12},{47,16},{40,23},{36,28},{33,31},{32,31},{26,39}};
    String[] form={"W33","W20","W10","W1","L3","W2","L1","L20"};
    String[] last={"10-0","10-0","10-0","6-4","5-5","4-6","4-6","0-10"};
    Rankings.Page source=original.pages.get(0);
    List<Rankings.Row> result=new ArrayList<>();
    for(int i=0;i<8;i++){
      Rankings.Row row=source.rows.get(i);
      String[] values=row.cells.clone();
      int w=wl[i][0],l=wl[i][1],n=48-w+l;
      values[0]=""+w;values[1]=""+l;
      values[2]=String.format(Locale.US,"%.3f",w/(double)(w+l)).substring(1);
      values[3]=i==0?"–":n/2+(n%2==1?".5":"");
      values[6]=form[i];values[7]=last[i];
      result.add(new Rankings.Row(i+1,row.team,row.player,values));
    }
    return new Rankings(original.league,original.metric,original.season,
        Collections.singletonList(new Rankings.Page(source.group,result)));
  }

  private void rank(int row,boolean reduced) throws Exception {
    runFrame(()->{d.pick=row;d.reduceMotion=reduced;});
    SystemClock.sleep(400);
    String key="rank-"+row+(reduced?"-reduced":"");
    Bitmap mid=grab(key);
    SystemClock.sleep(705);
    Bitmap end=grab(key+"-end");
    int y=450+68*row;
    int gap=changes(mid,end,1329,y+9,63,24), streak=changes(mid,end,1616,y+9,87,24);
    suite.report.append(key+" gap "+gap+" streak "+streak+"\n");
    save(mid,key);save(end,key+"-end");
    if(reduced?gap+streak>0:gap<14 || streak<22)throw new AssertionError(key+" gap "+gap+" streak "+streak);
  }

  int run() throws Exception {
    if (!board.isHardwareAccelerated())throw new AssertionError("Hardware acceleration");
    SystemClock.sleep(1100);
    sample("03-tie",()->publish(liveGame(99,99,"0:16")),265);
    SystemClock.sleep(650);
    sample("02-flip",()->publish(liveGame(99,100,"0:14")),213);
    SystemClock.sleep(690);
    sample("81-overtake",()->publish(liveGame(102,100,"0:07")),430);
    SystemClock.sleep(730);
    sample("87-reverse",()->publish(liveGame(101,100,"0:07")),139);
    SystemClock.sleep(2450);
    sample("83-clock",()->publish(liveGame(101,100,"0:00")),168);
    SystemClock.sleep(960);
    shot();
    Rankings target=simulation(new RankingParser(data.names)
        .parse(League.NBA,Rankings.Metric.TABLE,TestData.bytes("standings-nba")));
    runFrame(()->{
      d.page=Deck.Page.RANKINGS;
      d.navigation=false;
      d.browse.enter(League.NBA);
      d.largeRankings(false);
      d.browse.replaceRanking(d,target,System.currentTimeMillis());
      d.browse.focus=Browse.Focus.RESULTS;
      d.pick=0;
    });
    SystemClock.sleep(990);
    rank(3,false);
    rank(4,false);
    rank(7,false);
    rank(1,false);
    rank(3,true);
    sample("55-w33",()->{d.english=true;d.appearance=1;d.reduceMotion=false;d.pick=0;},410);
    SystemClock.sleep(920);
    walk.key(RemoteWalk.D);
    walk.expect("Keyboard can still change row",deck->deck.pick==1);
    return 11;
  }
}
