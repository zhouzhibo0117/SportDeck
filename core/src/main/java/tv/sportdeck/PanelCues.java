package tv.sportdeck;

import static tv.sportdeck.CueInk.*;

/** One current match, one short presentation per visible state change. */
final class PanelCues {
  private static final VectorPath SHIELD = new VectorPath(
      "M12 2 L21 5 20 13 Q19 18 12 22 Q5 18 4 13 L3 5 Z");

  private String game = "", player = "";
  private int page, slot, kind;
  private boolean revealed, players;
  private long start, selectedAt = -1;
  private int duration;

  void reset() {
    game = player = "";
    duration = kind = 0;
    selectedAt = -1;
  }

  int bind(long now, CompanionScore score, int nextPage, PlayerStatsPanel panel) {
    String id = score.game.key;
    boolean nextPlayers = panel.active() && score.revealed;
    boolean changed = page != nextPage;
    if (!game.equals(id) || revealed != score.revealed) {
      reset();
      if (!score.revealed) play(72, now, 674);
    } else if (players != nextPlayers) play(16, now, 462);
    else if (!players && changed) play(score.revealed ? 74 : 72, now, score.revealed ? 515 : 674);
    String selected = nextPlayers ? panel.focusKey() : "";
    if (!selected.equals(player)) {
      selectedAt = selected.isEmpty() ? -1 : now;
      if (nextPlayers && players) kind = duration = 0;
    }
    player = selected;
    game = id;
    page = nextPage;
    players = nextPlayers;
    if (players) slot = panel.slot();
    revealed = score.revealed;
    return now-start < duration ? kind : 0;
  }

  private void play(int id, long time, int ms) {
    kind = id;
    start = time;
    duration = ms;
  }

  float partFor(int id, long now) {
    return kind == id && duration > 0 && now >= start && now - start < duration
        ? (now-start) / (float)duration : 1;
  }

  float shots(long now) {
    return selectedAt < 0 || now < selectedAt || now-selectedAt >= 784 ? 1 : (now-selectedAt)/784f;
  }

  boolean running(long now) {
    return partFor(kind,now)<1 || shots(now)<1;
  }

  /** #16. Keep a single score visible. Preserve each crest's aspect ratio. */
  void relay(Surface s, float t, CompanionScore score, Catalog names, boolean dark, int ink, int muted) {
    float move = part(t,.10f,.74f);
    if (!players) move = 1 - move;
    for (int i=0;i<2;i++) {
      float k = i == slot ? part(t,0,.82f) : part(t,.12f,.96f);
      if (!players) k=1-k;
      float x=lerp(i==0?87:413,i==0?50:352,k);
      float y=lerp(128,56,k);
      float size=lerp(86,48,k);
      if (!BadgePainter.crest(s,names,dark,score.game.teamAt(i),x,y,lerp(92,48,k),size))
        Icon.JERSEY.draw(s,x,y,lerp(59,40,k),muted);
    }
    TextFit.line(s,score.center,250,lerp(131,44,move),lerp(196,118,move),
        lerp(56,34,move),true,Surface.CENTER,ink);
  }

  /** #72. Two halves close before the checkmark is stroked. */
  static void shield(Surface s,float y,float size,float t,int color,int accent) {
    if (t<=0 || t>=1) {
      Icon.SHIELD.draw(s,250,y,size,color);
      return;
    }
    float distance = 7 * (float)Math.sin(Math.PI*part(t,0,.55f));
    for (int side=-1;side<=1;side+=2) {
      float x=250+side*distance;
      s.clip(side<0 ? x-size : x,y-size,size,2*size);
      s.vector(SHIELD,x,y,size,1.95f,Painter.blend(accent,color,part(t,.27f,.6f)),0);
      s.restoreClip();
    }
    float k=part(t,.45f,.85f), r=size/24;
    if (k<=0) return;
    float f=unit(k*2.7f);
    s.line(250-4*r,y,250+(-4+3*f)*r,y+3*f*r,1.95f*r,color);
    if (f==1) {
      float b=unit((k-.37f)/.63f);
      s.line(250-r,y+3*r,250+(-1+5*b)*r,y+(3-6*b)*r,1.95f*r,color);
    }
  }

  /** #73. Draw one tick per published attempt. A missing or malformed fraction gets no ring. */
  static void attempts(Surface s, String value, float x, float y, float t, int track, int color) {
    if (t<=0 || t>=1) return;
    int sep=value.indexOf('/');
    if (sep<1 || sep==value.length()-1) return;
    int made, total;
    try {
      made=Integer.parseInt(value.substring(0,sep));
      total=Integer.parseInt(value.substring(sep+1));
    } catch (NumberFormatException invalid) {
      return;
    }
    if (total<=0 || total>128 || made<0 || made>total) return;
    float space=s.measure(value,30,true)*.5f+5;
    float r=Math.min(16, (68-space)/2);
    if (r<8) return;
    float cx=x+space+r;
    float hit=part(t,.1f,.56f)*made;
    float a=part(t,0,.14f)*(1-part(t,.735f,1));
    float line=Math.min(2.35f,75f/total);
    for (int i=0; i<total;i++) {
      float u=(float)Math.sin(i*Math.PI*2/total), v=-(float)Math.cos(i*Math.PI*2/total);
      float amount=unit(hit-i);
      s.line(cx+(r-3)*u,y+(r-3)*v,cx+(r+1)*u,y+(r+1)*v,line,fade(track,a));
      if (amount>0) {
        float length=(r-3)+6*amount;
        s.line(cx+(r-3)*u,y+(r-3)*v,cx+length*u,y+length*v,line,fade(color,a));
      }
    }
  }
}
