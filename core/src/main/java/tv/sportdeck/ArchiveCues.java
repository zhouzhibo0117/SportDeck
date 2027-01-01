package tv.sportdeck;

import static tv.sportdeck.Archive.Side.*;
import static tv.sportdeck.CareerTeams.Stint;

import java.util.Calendar;
import java.util.List;

/** Roster and player history. The mapped position and shirt number belong to the selected row. */
final class ArchiveCues extends CueInk {
  private ArchiveCues(Painter painter) {
    super(painter);
  }

  static boolean jersey(Painter p, String key, String number, float y) {
    if (!number.matches("[0-9]{1,2}")) return false;
    float t=p.cue(109,key+"/"+number,960,true);
    if(t>=1)return false;
    float f=part(t,.17f,.51f)*(1-part(t,.74f,.96f));
    float a=part(t,0,.20f)*(1-part(t,.82f,1));
    int background=blend(p.card,p.blue,.12f);
    p.disc(264,y,28,fade(background,a));
    float q=.71f+.29f*a;
    float[] shape={-6,-19,-23,-12,-19,-1,-12,-4,-12,17,12,17,12,-4,19,-1,23,-12,6,-19,
        4,-15,0,-14,-4,-15,-6,-19};
    for(int i=0;i<shape.length;i+=2) {
      shape[i]=264+q*shape[i];
      shape[i+1]=y+q*shape[i+1];
    }
    p.s.polygon(shape,fade(background,a));
    new ArchiveCues(p).path(shape,1,2.3f,fade(p.ink,a));
    for(int i=-1;i<=1;i+=2)p.s.line(264+21*i,y-7,264+15*i,y-10,2.2f,fade(p.blue,f));
    p.mid(number,lerp(173,264,f),y+2.5f*f-8*(float)Math.sin(Math.PI*f),44-22*f,
        lerp(26,number.length()>1?16:20,f),blend(p.muted,p.ink,f));
    return true;
  }

  static void pitch(Painter p,String key,int group,float y) {
    if(group<1 || group>4)return;
    float t=p.cue(108,key+"/"+group,870,true);
    if(t>=1)return;
    float a=part(t,0,.15f)*(1-part(t,.8f,1)),u=part(t,.01f,.35f)*(1-part(t,.76f,1));
    float x=1140,w=134;
    int sea=p.dark ? 0xff80c5c5:0xff1e7070;
    int line=fade(sea,a);
    ArchiveCues c=new ArchiveCues(p);
    p.s.clip(x+w*(1-u)-5,y-24,w*u+9,48);
    p.s.box(x,y-22,w,44,4,fade(blend(p.card,sea,.18f),a));
    p.s.border(x,y-22,w,44,4,1.8f,line);
    p.s.line(x+67,y-22,x+67,y+22,1.4f,line);
    c.arc(x+67,y,8.5f,0,360,1.3f,line);
    for(int j=0;j<2;j++)p.s.border(x+(w-17)*j,y-13,17,26,1.5f,1.6f,line);
    float dx=lerp(125,group==1?10:group==2?37:group==3?67:103,part(t,.21f,.55f));
    int color=fade(group==1?p.orange:p.ink,a);
    p.disc(x+dx,y,6,color);
    c.arc(x+dx,y,10,-90,360*part(t,.37f,.65f),1.9f,color);
    p.s.restoreClip();
  }

  private static int end(Stint row,int year) {
    return row.active() ? year : Math.min(row.end,year);
  }

  // Prefer the longest overlapping stint. Never join two spells through a gap or unknown date.
  static Stint overlap(Stint picked, List<Stint> others, int year) {
    if (picked.start<=0 || picked.start>year || picked.term.contains("*")) return null;
    int longest=0;
    Stint match=null;
    for(Stint other:others) {
      if(other.start<=0 || other.start>year || other.term.contains("*"))continue;
      int years=Math.min(end(picked,year),end(other,year))-Math.max(picked.start,other.start)+1;
      if(years>longest) {
        match=other;
        longest=years;
      }
    }
    return match;
  }

  static float timelineTop(boolean stats, int row) {
    int first = row >= 2 ? 0 : 2;
    return CareerPainter.stintCenter(stats, first) - CareerPainter.stintHeight(stats) / 2;
  }

  static void spells(Painter p, Directory.Entry e, Archive.Bio bio, boolean stats) {
    boolean club=e.career.column==CLUB;
    if (!club && e.career.column!=NATIONAL || bio.clubs.isEmpty() || bio.national.isEmpty())return;
    Stint current=e.career.selected();
    float t=p.cue(110,e.key+"/"+e.career.column+"/"+e.cursor[0]+"/"+current.term,1150,true);
    if(t>=1)return;
    Calendar calendar=Calendar.getInstance();
    calendar.setTimeInMillis(p.now);
    int year=calendar.get(Calendar.YEAR);
    if(e.careerYear>0)year=Math.min(year,e.careerYear);
    Stint other=overlap(current,club?bio.national:bio.clubs,year);
    if(other==null)return;
    int start=Math.min(current.start,other.start),last=Math.max(end(current,year),end(other,year));
    int span=Math.max(1,last-start);
    // Cover exactly the two unfocused rows. A missing summary gives both rows more height.
    float step = 654f / span, a = part(t,.08f,.2f) * (1 - part(t,.75f,.91f));
    float top = timelineTop(stats, e.cursor[0] - e.offset());
    float height = 2 * CareerPainter.stintHeight(stats);
    float mask = part(t,0,.08f) * (1 - part(t,.91f,1));
    p.s.box(842,top,958,height,16,fade(p.soft,mask));
    top += (height - 136) / 2;
    int stride=Math.max(1,(int)Math.ceil(85/step));
    for(int i=0;i<=last-start;i++) {
      if(i!=last-start && (i%stride!=0 || i>0 && last-start-i<stride))continue;
      float x=1051+i*step;
      p.mid(Integer.toString(start+i),x,top+22,77,21,fade(p.muted,a));
      p.s.line(x,top+42,x,top+121,1.3f,fade(p.muted,.32f*a));
    }
    for(int j=0;j<2;j++) {
      boolean hot=club==(j==0);
      Stint row=hot?current:other;
      float k=part(t,hot?.17f:.04f,hot?.63f:.5f),cy=top+65+j*42;
      int color=fade(j==0?p.blue:p.orange,a);
      p.mid(j==0?p.t("俱乐部","Club"):p.t("国家队","National"),940,cy,150,23,
          hot?color:fade(p.ink,a));
      float x=1051+(row.start-start)*step,dx=1051+(end(row,year)-start)*step;
      float px=lerp(x,dx,k);
      p.s.line(x,cy,px,cy,hot?7:5,color);
      for(int i=row.start;i<=end(row,year);i++) {
        float z=1051+(i-start)*step;
        if(z<=px)p.disc(z,cy,hot?6.6f:4.3f,color);
      }
      if(row.active() && k==1) {
        p.s.line(px,cy,px+29,cy,2.5f,color);
        for(int sign=-1;sign<=1;sign+=2)p.s.line(px+21,cy+6*sign,px+29,cy,2.5f,color);
      }
    }
  }
}
