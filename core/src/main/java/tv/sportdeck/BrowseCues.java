package tv.sportdeck;

import java.util.Locale;
import static tv.sportdeck.Surface.*;

/** Small controls in search and the classic-game picker. */
final class BrowseCues extends CueInk {
  BrowseCues(Painter p) { super(p); }

  void hit(String name, String query, float x, float y, float room, float t, int row) {
    if (t>=1 || query.isEmpty()) return;
    int index=name.toLowerCase(Locale.ROOT).indexOf(query.toLowerCase(Locale.ROOT));
    if(index<0 || index+query.length()>name.length())return;
    float size=ViewerType.size(d,32), w=s.measure(name,size,true);
    for (int k=0;k<3 && w>room && size>20;k++) {
      size=Math.max(20,size*room/w*.993f);
      w=s.measure(name,size,true);
    }
    float l=x+s.measure(name.substring(0,index),size,true);
    float r=x+s.measure(name.substring(0,index+query.length()),size,true);
    if (r>x+room || r<=l) return;
    float u=part(t,.059f*row,.059f*row+.39f);
    float k=u*(1-part(t,.77f,1)),h=size*.56f;
    int color=fade(blue,k);
    if(k<=0)return;
    for(int a=-1;a<=1;a+=2){
      float edge=(a<0?l:r)+a*(4+(1-u)*9);
      for(int b=-1;b<=1;b+=2)
        path(new float[]{edge-a*7,y+h*b,edge,y+h*b,edge,y+(h-6)*b},1,2,color);
    }
  }

  boolean bell(float x,float y,int color) {
    float t=cue(46,String.valueOf(d.library.alerts),640,false);
    if(t>=1)return false;
    float amplitude=d.library.alerts?1:.43f;
    float wave=(float)Math.sin(t*4*Math.PI)*amplitude*(1-t);
    float rim=x+wave*5;
    float tongue=x+(float)Math.sin(4*Math.PI*(t-.098f))*9*amplitude*(1-t);
    disc(x,y-15,2.5f,color);
    arc(lerp(x,rim,.52f),y-3,10,180,180,2.8f,color);
    path(new float[]{lerp(x,rim,.52f)-10,y-3,rim-14,y+9,rim+14,y+9,
        lerp(x,rim,.52f)+10,y-3},1,2.8f,color);
    disc(tongue,y+14,3,color);
    if (!d.library.alerts) s.line(x-15,y-15,x+15,y+15,2.8f,color);
    return true;
  }

  boolean lens(float x,float y,int color) {
    float t=cue(111,"finder",850,true);
    if (t>=1)return false;
    float k=part(t,.05f,.43f)*(1-part(t,.64f,.97f));
    float cx=x+24-49*k,cy=y-16+24*k;
    s.line(cx+22,cy+19,cx+49,cy+50,13,color);
    disc(cx,cy,37,card);
    s.border(cx-37,cy-37,74,74,37,7,color);
    if(k<.65f)Icon.BALL.draw(s,cx,cy,49,fade(color,1-part(k,.33f,.65f)));
    if(k>.36f)Icon.JERSEY.draw(s,cx,cy,50,fade(color,part(k,.36f,.71f)));
    return true;
  }

  void selection(int count) {
    boolean rare=d.library.extras.rare;
    MotionTimeline.Step step=d.motion.change("rare-games",rare,770);
    if(!(step.layout instanceof int[])) step.layout=new int[]{count,count};
    int[] n=(int[])step.layout;
    if(step.part>=1){n[0]=n[1]=count;return;}
    if(n[1]!=count)n[1]=count;
    int max=Math.max(n[0],n[1]), min=Math.min(n[0],n[1]);
    if(max==0)return;
    int shown=Math.min(30,max);
    float t=step.part;
    for(int i=0;i<shown;i++){
      float dir=(i%2==0?-1:1), col=(i/2)%5;
      float u=part(t,.009f*i,.009f*i+.51f);
      if(n[1]>n[0])u=1-u;
      boolean keep=i<min;
      float x=413+dir*(98+29*col+(keep?-30:32)*u);
      float y=477+28*(i/10);
      int color=fade(keep?blue:muted,part(t,0,.14f)*(1-part(t,.81f,1))*(keep?1:1-u));
      s.border(x-10,y-7,20,14,2,1.5f,color);
      s.line(x,y-7,x,y+7,1.3f,color);
    }
  }

  void history(Match game,boolean watched) {
    float t=d.motion.change("watched/"+game.key,watched,560).part;
    String label=watched?t("已看过 · 可撤销","Watched · Undo available"):t("当前比赛","Current game");
    int color=watched?blue:muted;
    if(t>=1) {
      centered(watched?Icon.CHECK:Icon.HISTORY,label,413,663,540,25,color);
      return;
    }
    float u=ease(watched?t:1-t);
    float x=413-(Math.min(506,s.measure(label,ViewerType.size(d,25),true))+8)/2;
    arc(x,663,11,-90,360*(1-u),2.3f,color);
    path(new float[]{lerp(x,x-10,u),lerp(655,663,u),x-u*3,663+7*u,
        lerp(x+6,x+11,u),lerp(666,656,u)},1,2.7f,color);
    text(label,x+21,663,506,25,true,LEFT,color);
  }
}
