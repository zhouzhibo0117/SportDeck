package tv.sportdeck;

import java.util.List;
import java.util.SortedSet;

/** Team titles only. Never treat personal honours or undated totals as wins in a season. */
final class HonourCues extends CueInk {
  private final Directory.Entry entry;
  private final List<List<Archive.Award>> rows;
  private final int cursor;
  private final String key;
  private final float grouped;

  HonourCues(Painter p, Directory.Entry entry) {
    super(p);
    this.entry = entry;
    rows = entry.honours.rows();
    cursor = entry.cursor[2];
    key = entry.key + "/" + HonourList.key(rows.get(cursor).get(0)) + "/" + cursor;
    grouped = entry.honours.grouped ? cue(40,key,825,true) : 1;
  }

  boolean editions(String labels, float y) {
    if (grouped >= 1) return false;
    String[] items = labels.split("   ·   ");
    float x = 1082;
    s.clip(x,y-24,665,48);
    for (int i=0;i<items.length;i++) {
      if (i>0) x+=s.measure("   ",ViewerType.size(d,25),true);
      String v = (i==0 ? "" : "·   ") + items[i];
      float offset=.08f + i*.41f/Math.max(1,items.length-1);
      float u=part(grouped,offset,offset+.255f);
      float width = s.measure(v,ViewerType.size(d,25),true);
      if (u>0 && x<1747) left(v,x-12*(1-u),y,Math.min(1747-x,width+2),25,fade(muted,u));
      x+=width;
    }
    s.restoreClip();
    return true;
  }

  void finish() {
    if (entry.honours.grouped) {
      if (entry.honours.active) plate();
    } else runs();
  }

  private void plate() {
    Archive.Award latest=rows.get(cursor).get(0);
    if (HonourList.year(latest.years).isEmpty()) return;
    float t = cue(20,key+"/"+latest.years,1041,true);
    if (t>=1)return;
    int rank=cursor-entry.offset();
    float y=526+rank*75, sign=rank==entry.size()-1 ? -1:1;
    float cy=y+sign*75, pen=part(t,.005f,.205f), a=1-part(t,.74f,.956f);
    int fill=blend(card,orange,dark?.13f:.08f);
    path(new float[]{161,y+sign*29,161,cy,186,cy},pen,2.3f,fade(orange,a));
    float u=part(t,.19f,.39f);
    if(u<=0)return;
    String date=HonourList.date(latest,en), team=entry.team.name(en);
    float col=Math.min(184,s.measure(date,ViewerType.size(d,25),true)+34);
    float width=col+Math.min(428,s.measure(team,ViewerType.size(d,25),true)+46);
    s.clip(185,cy-27,(width+2)*u,54);
    s.box(186,cy-25,width,50,9,fade(fill,a));
    s.border(186,cy-25,width,50,9,1.5f,fade(orange,a*.65f));
    s.line(186+col,cy-13,186+col,cy+13,1.6f,fade(orange,.48f*a));
    mid(date,186+col/2,cy,col-19,25,fade(orange,a));
    mid(team,186+(width+col)/2,cy,width-col-23,25,fade(ink,a));
    s.restoreClip();
  }

  private boolean consecutive(int i) {
    if (i<0 || i+1>=rows.size()) return false;
    Archive.Award first=rows.get(i).get(0),second=rows.get(i+1).get(0);
    if (!HonourList.key(first).equals(HonourList.key(second))) return false;
    String a=HonourList.year(first.years), b=HonourList.year(second.years);
    return !a.isEmpty() && !b.isEmpty() && Integer.parseInt(a)==Integer.parseInt(b)+1;
  }

  private void runs() {
    int begin=entry.offset(), end=Math.min(rows.size(),begin+entry.size());
    boolean any=false;
    for(int i=begin;i<end;i++)if(consecutive(i) || consecutive(i-1))any=true;
    if(!any)return;
    float t=cue(99,entry.key+"/"+begin,1110,true);
    if(t>=1)return;
    float a=1-part(t,.8f,1);
    for(int i=begin;i<end;i++) {
      int first=i,last=i;
      while(consecutive(first-1))first--;
      while(consecutive(last))last++;
      if(first==last)continue;
      float cy=526+75*(i-begin), delay=.08f*(Math.min(end-1,last)-i);
      float x=582;
      int count=Math.min(5,last-i+1);
      // Put the links in the free end of the title column, including localized long titles.
      Archive.Award item=rows.get(i).get(0);
      x=Math.min(1420,Math.max(x,491+s.measure(RecordPainter.awardName(item,en,false),
          ViewerType.size(d,28),true)));
      if (x==1420) continue;
      for(int j=0;j<count;j++) {
        float u=part(t,delay+j*.045f,delay+.18f+j*.045f);
        float center=x+j*16+20*(1-u);
        arc(center,cy,11,90,360*u,6,fade(card,a*u));
        arc(center,cy,11,90,360*u,3.5f,fade(orange,a*u));
        if(j>0)arc(center-16,cy,11,-57,47,3.5f,fade(orange,a*u));
      }
      if (first!=i) continue;
      int n=last-first+1;
      String title=en ? n+" in a row" : (n==2?"两":n==3?"三":Integer.toString(n))+"连冠";
      float u=part(t,.45f,.68f);
      left(title,x+16*count+24+10*(1-u),cy,145,22,fade(orange,a*u));
    }
  }

  /** The largest *actual* gap, measured on the shared scale. Return both ends. */
  static int[] longest(SortedSet<Integer> years) {
    int start=0,end=0,prev=0;
    for (int y:years) {
      if(prev>0 && y-prev>end-start) {
        start=prev;
        end=y;
      }
      prev=y;
    }
    return new int[]{start,end};
  }

  void axis(SortedSet<Integer> years, int start, float step, float y) {
    if(!entry.honours.grouped || years.size()<2)return;
    if(grouped<1) {
      int i=0;
      for (int year:years) {
        float offset=.19f+.42f*(years.size()-1-i++)/(years.size()-1);
        float u=part(grouped,offset,offset+.19f);
        if(u>0 && u<1)arc(226+(year-start)*step,y,Math.min(14,Math.max(5,step/3))+2+6*u,
            0,360,2.4f,fade(orange,(float)Math.sin(Math.PI*u)));
      }
    }
    int[] span=longest(years);
    int n=span[1]-span[0];
    if(n<=1 || n*step<132)return;
    float t=unit((cue(100,key+"/"+span[0]+"/"+span[1],1600,true)*1600-540)/1060);
    if(t<=0 || t>=1)return;
    float a=part(t,.026f,.28f),b=part(t,.175f,.601f),exit=1-part(t,.8f,1);
    float mid=226+((span[0]+span[1])/2f-start)*step;
    for(int i=0;i<2;i++) {
      float x=226+(span[i]-start)*step, sign=i==0?1:-1;
      arc(x,y,Math.min(14,Math.max(5,step/3))+4+7*(1-a),-90,360*a,3,fade(blue,exit));
      float v=lerp(y-15,y-46,a), z=lerp(x,mid-sign*62,b);
      path(new float[]{x,y-15,x,v,z,v},1,2.4f,fade(blue,a*exit));
      path(new float[]{x+sign*9,v-5,x+sign,v,x+sign*9,v+5},1,3,fade(blue,b*exit));
    }
    mid(n+t(" 年"," years"),mid,y-46,115,23,fade(blue,part(t,.464f,.638f)*exit));
  }
}
