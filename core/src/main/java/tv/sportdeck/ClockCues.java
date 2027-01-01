package tv.sportdeck;

import static tv.sportdeck.Surface.*;

/** Edges on the displayed game clock, separate from score changes. */
final class ClockCues extends CueInk {
  private final Match m;
  private final String id;

  ClockCues(Painter p, Match game) {
    super(p);
    m = game;
    id = game.key + "/" + game.home.id + "/" + game.away.id;
  }

  boolean paint(String status, float width, boolean live) {
    if (m.state == Match.State.PRE) return date(status, width);
    if (ViewerPlayback.hidden(d, m) || d.library.playback.delayed(m) || d.archived()
        || d.boards.stale(m, now) || !m.scored()) return false;
    if (live) {
      if (m.nba()) quarters(width);
      else halves(width);
    }
    MotionTimeline.Step finish = d.motion.change("flag/" + id, m.state, 550);
    if (m.state != Match.State.FINAL || finish.prior != Match.State.LIVE
        || d.moments.recent(m,now) == null) return false;
    float p = finish.part;
    float x = captionText(status,width), h = part(p,0,.44f), w = 19*part(p,.24f,.82f);
    for(int i=-1;i<=1;i++){
      float dx=x-8*h+i*7*(1-h), dy=lerp(i==0 ? 11 : 6, 13, h);
      s.line(dx,496-dy,dx,496+dy,2.8f,ink);
    }
    if(w>0){
      float a=x-8;
      s.polygon(new float[]{a,484,a+w,484,a+w*.76f,490,a+w,496,a,496},ink);
    }
    return true;
  }

  private float captionText(String label,float width) {
    float avail=width-34-36.72f;
    float x=960-(36.72f+Math.min(avail,s.measure(label,ViewerType.size(d,27),true)))/2;
    text(label,x+36.72f,496,avail,27,true,LEFT,ink);
    return x+14;
  }

  private boolean date(String status, float width) {
    String today=Dates.compact(m.start,now,en);
    MotionTimeline.Step step=d.motion.change("midnight/"+id+"/"+m.start,today,615);
    if (!status.startsWith(today) || !t("明天","Tomorrow").equals(step.prior)
        || !today.equals(t("今天","Today"))) return false;
    float p=step.part;
    String old=t("明天","Tomorrow")+status.substring(today.length());
    float x=captionText(p<.45f?old:status,width);
    float corner=9*(float)Math.sin(Math.PI*part(p,0,.85f));
    s.border(x-11,485,22,22,4,2,ink);
    s.line(x-11,491,x+11,491,2,ink);
    if(corner>0)s.polygon(new float[]{x+11-corner,507,x+11,507-corner,x+11,507},blue);
    if(p>.65f)Icon.CLOCK.draw(s,x,496,22,fade(ink,part(p,.65f,1)));
    return true;
  }

  private void quarters(float width) {
    int q=m.period;
    if(q<=0 || q>64)return;
    boolean expired=GameClock.remaining(m.clock,q)==0 || m.phase.contains("END_PERIOD") || m.halftime();
    MotionTimeline.Step boundary=d.motion.change("buzzer/"+id,expired?q:0,980);
    if (expired && Integer.valueOf(0).equals(boundary.prior)) {
      float t=boundary.part;
      if(t<.58f) s.border(959-width/2,468,width+2,56,28,4,fade(0xffff614e,
          part(t,0,.09f)*(1-part(t,.25f,.58f))));
      if (m.teamAt(0).periods.size()>=q && m.teamAt(1).periods.size()>=q) {
        float a=part(t,.07f,.52f),f=part(t,.03f,.23f)*(1-part(t,.78f,1));
        LiveMoments.Change change = d.moments.recent(m, now);
        boolean scoring = change != null && (change.delta(0) != 0 || change.delta(1) != 0);
        for (int side=0;side<2;side++) {
          String score=m.teamAt(side).periods.get(q-1);
          if (score==null || !score.matches("[0-9]{1,3}"))continue;
          float x=960+(side==0?-1:1)*(58+84*a);
          mid(score, x, (scoring ? 545 : 451) - a * 3, 77, 26, fade(blue, f));
        }
      }
    }
    MotionTimeline.Step extra=d.motion.change("overtime/"+id,q,690);
    if (q<=4 || !Integer.valueOf(q-1).equals(extra.prior)) return;
    int n=Math.min(q,9);
    for(int i=0;i<n;i++) {
      float u=i==n-1?part(extra.part,.2f,.72f):1;
      if(u>0)s.box(960-n*15+i*30,534,24*u,6,3,fade(i<4?muted:orange,1-part(extra.part,.78f,1)));
    }
  }

  static int added(String clock) {
    int i=clock.indexOf('+');
    if (i<1) return -1;
    String base=clock.substring(0,i).replace("′","").replace("'","").trim();
    if (!base.equals("45") && !base.equals("90") && !base.equals("105") && !base.equals("120"))
      return -1;
    String extra = clock.substring(i + 1).trim();
    if (!extra.matches("[0-9]{1,2}['′]?")) return -1;
    int n = GameClock.minute(extra);
    return n>0 && n<=99?n:-1;
  }

  private void halves(float width) {
    int add=added(m.clock);
    float f=cue(85,id+"/"+add,700,true);
    if (add>0 && f<1) {
      float k=part(f,0,.33f)*(1-part(f,.74f,1));
      float x=960+width/2+40,y=511-15*k;
      s.box(x-33,y-18,66,36,7,fade(card,k));
      s.border(x-33,y-18,66,36,7,2,fade(orange,k));
      mid("+"+add,x,y,61,24,fade(orange,k));
    }
    int phase=m.halftime()?1:m.period;
    MotionTimeline.Step restart=d.motion.change("ends/"+id,phase,740);
    if (phase!=2 || !Integer.valueOf(1).equals(restart.prior)) return;
    float t=restart.part, k=part(t,0,.14f)*(1-part(t,.82f,1));
    float angle=part(t,.13f,.83f)*(float)Math.PI;
    s.box(906,310,108,74,10,fade(card,k));
    s.border(906,310,108,74,10,2,fade(muted,k));
    s.line(960,310,960,384,2,fade(muted,k));
    arc(960,347,18,0,360,2,fade(muted,k));
    for(int i:new int[]{-1,1})
      disc(960+i*31*(float)Math.cos(angle),347+i*24*(float)Math.sin(angle),5,fade(i<0?orange:blue,k));
  }
}
