package tv.sportdeck;

import java.util.*;
import static tv.sportdeck.Surface.*;

/** Schedule, menu and wall accents. All positions refer to the six currently visible slots. */
final class GuideCues extends CueInk {
  GuideCues(Painter p) {
    super(p);
  }

  // 24. A batch is distinct from toggling the last unchecked competition.
  float batch() {
    int n = d.home.count();
    MotionTimeline.Step step = d.motion.change("competition-count", n, 590);
    return step.prior instanceof Integer && (n == 0 || n == League.ALL.size())
        && Math.abs((int)step.prior - n) > 1 ? step.part : 1;
  }

  void check(float time, int index, boolean checked, float x, float y) {
    int i = checked ? index : League.ALL.size() - 1 - index;
    float u = part(time, i * .024f, i * .024f + .28f);
    if (!checked) u = 1 - u;
    s.border(x-17,y-17,34,34,17,2,muted);
    if (u==0) return;
    disc(x,y,18,fade(blue,part(u,0,.38f)));
    path(new float[] {x-9,y,x-2,y+7,x+10,y-7},part(u,.15f,1),3,bg);
  }

  // 25. The whole cell (day and badges) turns over in one clipped band.
  void day(QuickMenu.Choice item, float x, float y, float w, float h, boolean hot, float u) {
    if (u==1) {
      item.visual.draw(this,x,y,w,h,hot);
      return;
    }
    float edge=y+h*u;
    if (u>0) {
      s.clip(x,y,w,h*u);
      item.visual.draw(this,x,y-(1-u)*13,w,h,hot);
      s.restoreClip();
    }
    if (u>0 && u<1) {
      s.box(x+9,edge-2,w-18,3,1.5f,fade(ink,.24f));
      s.polygon(new float[]{x+w-20,edge,x+w-9,edge,x+w-9,Math.min(edge+8,y+h)},fade(ink,.22f));
    }
  }

  // 47. Retain the exact count in the badge; the ticks have a fixed maximum width.
  void ticks(int day,int count,int color,float x,float y,float w,float h) {
    float t=cue(47,d.menu.title+"/"+day+"/"+count,630,true);
    if(t==1)return;
    int n=Math.min(count,12);
    for(int i=0;i<n;i++) {
      float f=part(t,i*.038f,i*.038f+.24f)*(1-part(t,.75f,1));
      float px=x+w/2+(i-(n-1)*.5f)*7;
      if(f>0)s.line(px,y+h-7,px,y+h-7-7*f,3,fade(color,f));
    }
  }

  private static final class Rows {
    final String[] keys = new String[6], prior = new String[6];
    boolean folded;
  }

  private Rows rows;
  private float fold=1, marker=1;
  private int begin, end;
  private long group;
  private float together=1;
  private final float[] offsets=new float[6];

  void schedule(List<Match> list,int start,int selected,int boundary) {
    begin=start;end=Math.min(list.size(),start+6);
    GamePeriod p=d.timeline.period;
    if (boundary>=0 && p!=null)
      marker=cue(43,p.key+"/"+p.unit+"/"+boundary+"/"+start,530,true);
    if (end==begin) return;
    // Keep only visible identities for the fold. An off-page match has no former position here.
    MotionTimeline.Step step=d.motion.change("schedule-fold/"+d.filter+(p==null?"":p.key),
        d.timeline.followingOnly,430);
    if (!(step.layout instanceof Rows)) step.layout=new Rows();
    rows=(Rows)step.layout;
    if(rows.folded!=d.timeline.followingOnly){
      System.arraycopy(rows.keys,0,rows.prior,0,6);
      rows.folded=d.timeline.followingOnly;
    }
    fold=rows.folded?step.part:1;
    int spaces=0;
    for(int i=0;i<6;i++){
      String key=i<end-start?list.get(i+start).key:null;
      rows.keys[i]=key;
      if(key==null || fold>=1)continue;
      for(int j=i;j<6;j++)if(key.equals(rows.prior[j]))spaces=Math.max(spaces,j-i);
      offsets[i]=spaces*116*(1-ease(fold));
    }
    if(selected<begin || selected>=end || d.navigation || d.filterFocus || d.timeline.bar>=0)return;
    Match m=list.get(selected);
    if(m.state!=Match.State.PRE || m.start<=0)return;
    int n=0;
    for(int i=begin;i<end;i++)
      if(list.get(i).state==Match.State.PRE && list.get(i).start==m.start)n++;
    if(n>=2){
      group=m.start;
      together=cue(48,m.key+"/"+group,780,true);
    }
  }

  boolean folding(){return fold<1;}

  float position(int i){return 269+(i-begin)*116+offsets[i-begin];}

  void boundary(float y) {
    float x=lerp(728,1712,part(marker,0,.78f));
    if (x>728)s.line(728,y,x,y,3,blue);
    float f=part(marker,.65f,1);
    if (f>0) {
      s.box(1708,y-14,110*f,28,14*f,blue);
      if(f>.7f)mid(t("现在","Now"),1763,y,90,20,fade(bg,part(f,.7f,1)));
    }
  }

  void simultaneous(List<Match> list) {
    if(together>=1)return;
    float prev=0;
    int j=0;
    for(int i=begin;i<end;i++){
      if(list.get(i).start!=group || list.get(i).state!=Match.State.PRE)continue;
      float y=position(i)+36, t=part(together,.082f*j,.082f*j+.25f);
      int color=fade(blue,(1-part(together,.74f,1))*t);
      if(j>0)s.line(1142,prev,1142,lerp(prev,y,t),2,color);
      if(t>0){
        disc(1142,y,4*t,color);
        s.line(1142,y,1142+12*t,y,2,color);
      }
      j++;prev=y;
    }
  }

  boolean clock(Match m, float y) {
    if(m.state!=Match.State.PRE || m.start<=0)return false;
    float t=cue(41,m.key+"/"+m.start,690,true);
    if(t>=1)return false;
    Calendar c=Calendar.getInstance();
    c.setTimeInMillis(m.start);
    float min=c.get(Calendar.MINUTE), hours=c.get(Calendar.HOUR)+min/60;
    String label=phaseLabel(m);
    float length=Math.min(166,s.measure(label,ViewerType.size(d,21),true));
    float x=1220-(length+29)/2+11;
    arc(x,y,9,-90,360,2,muted);
    hand(x,y,lerp(-90,30*hours-90,part(t,0,.68f)),5,muted);
    hand(x,y,lerp(-90,6*min-90,part(t,.07f,.68f)),7,blue);
    left(label,x+18,y,166,21,muted);
    return true;
  }

  private void hand(float x,float y,float angle,float r,int color) {
    double a=Math.toRadians(angle);
    s.line(x,y,x+r*(float)Math.cos(a),y+r*(float)Math.sin(a),1.9f,color);
  }

  void night(GamePeriod period,float x,float y,float w,float size) {
    float t=cue(42,period.key,780,true);
    if(t>=1)return;
    String label=period.label(en);
    float span=Math.min(s.measure(label,ViewerType.size(d,size),true),w);
    float a=part(t,0,.78f),k=part(t,0,.15f)*(1-part(t,.74f,1));
    float cx=x-27,cy=y;
    int color=fade(blue,k);
    arc(cx,cy,10,-90+65*a,360-130*a,2.4f,color);
    if(a>0)arc(cx+10,cy,10,115,130*a,2,color);
    if(t<.4f)hand(cx,cy,-90+180*a,7,fade(color,1-part(t,0,.4f)));
    float x1=x+span*.39f,x2=x+span*.92f;
    s.line(x1,y+20,x2,y+20,1.7f,fade(color,.5f));
    float px=lerp(x1,x2,a);
    s.line(px,y+16,px,y+24,2.5f,color);
  }

  void wall(Match m, WallLayout b) {
    boolean main=b.height==671;
    float x=b.x+(main?112:66);
    float y=b.y+(main?242:147)+(m.nba()?1:0)*(main?217:91);
    roof(m,x,y-(main?92:42),main);
    difference(m,b.x+b.width-58,b.y+192.5f);
  }

  void roof(Match m,float x,float y,boolean big) {
    if(d.page!=Deck.Page.HOME || d.mode!=1)return;
    float t=cue(49,m.key+"/"+m.home.id,640,true);
    if(t>=1)return;
    float r=big?29:19;
    path(new float[]{x-r,y,x,y-r*.47f,x+r,y},part(t,.12f,.6f),3,fade(blue,1-part(t,.78f,1)));
  }

  void difference(Match m,float x,float y) {
    if(d.page!=Deck.Page.FOLLOWING || !m.scored() || m.state!=Match.State.FINAL
        || ViewerPlayback.hidden(d,m))return;
    int delta=m.teamAt(0).score-m.teamAt(1).score;
    float t=cue(50,m.key+"/"+delta,815,true);
    if(t==1)return;
    float f=part(t,.03f,.25f)*(1-part(t,.75f,1));
    int c=fade(blue,f);
    mid(String.valueOf(Math.abs(delta)),x,y,49,20,c);
    if(delta!=0){
      float cy=y+(delta>0?-1:1)*6, v=delta>0?6:-6;
      path(new float[]{x-35,cy+v,x-29,cy,x-23,cy+v},f,2.4f,c);
    }
  }
}
