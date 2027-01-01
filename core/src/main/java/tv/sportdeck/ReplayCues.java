package tv.sportdeck;

import java.util.*;
import static tv.sportdeck.ParallelDay.*;

/** Replay-only motion. Read the replay cursor, never move it or publish an observation. */
final class ReplayCues extends CueInk {
  private final ParallelDay day;
  private final boolean masked, projected;
  private final float tableTime, advance, goalTime;
  private final int oldTime;
  private Match scorer;
  private int side, lane;
  private Analysis.Play goal;

  ReplayCues(Painter base, ParallelDay day, boolean masked, boolean projected) {
    super(base);
    this.day = day;
    this.masked = masked;
    this.projected = projected;
    String clock = Integer.toString(day.elapsed);
    advance = masked ? cue(118, clock, 650, false) : cue(79, clock, 690, false);
    String old = previousCue(masked ? 118 : 79);
    oldTime = old.isEmpty() ? day.elapsed : Integer.parseInt(old);
    // Protection and delayed observations must discard the whole old scorer, even half-way.
    tableTime = masked || !day.canRank() || day.games.size() != 2
        ? 1 : cue(120, projected ? "table" : "cards", 815, false);
    goalTime = !masked && day.demo && !projected && !day.playing
        ? cue(119, Integer.toString(day.elapsed), 795, false) : 1;
    if (goalTime < 1) {
      String from = previousCue(119);
      if (!from.isEmpty()) findScorer(Integer.parseInt(from));
    }
  }

  private void findScorer(int from) {
    if (from >= day.elapsed) return;
    for (int i=0; i<day.games.size(); i++) {
      Track track = day.games.get(i);
      for (Analysis.Play play : track.data.plays) {
        if (play.elapsed != day.elapsed || play.side < 0 || play.side > 1) continue;
        if (play.elapsed > from) {
          scorer = track.game;
          side = play.side;
          lane = i;
          goal = play;
          return;
        }
      }
    }
  }

  int displayed(Match game, int slot, int score) {
    if (scorer == game && game.sideAt(slot) == side && goalTime < .666f)
      return day.games.get(lane).at(day.elapsed - 1)[side];
    return score;
  }

  // #119 follows a published, visible demo goal, not a guess from the score delta.
  void transfer() {
    if (scorer == null || goal == null) return;
    float k = part(goalTime, .11f, .692f), wave = (float) Math.sin(Math.PI*k);
    float a = part(goalTime, .08f, .23f) * (1-part(goalTime, .809f, .99f));
    float x = lerp(1497, 731 + 888 * lane, k) - 51 * wave;
    float y = lerp(853, 535 + 99 * scorer.sideAt(side), k) - 31 * wave;
    float w = lerp(256, 214, k);
    int text = fade(ink, a), tint = fade(blue, a);
    s.box(x-w/2, y-28, w, 56, 17, fade(blend(card, blue, .15f),a));
    s.border(x-w/2, y-28, w, 56, 17, 2, tint);
    disc(x-w/2+27, y, 18, fade(blend(card, blue, .29f),a));
    mid(String.valueOf(lane+1), x-w/2+27, y, 32, 21, tint);
    mid(scorer.team(side).name(en), x-9, y, w-124, 24, text);
    mid(goal.clock, x+w/2-39, y, 62, 24, tint);
  }

  static void align(Painter p, String label) {
    new ReplayCues(p).alignment(label);
  }

  private ReplayCues(Painter p) {
    super(p);
    day = null;
    masked = projected = false;
    tableTime = advance = goalTime = 1;
    oldTime = 0;
  }

  private void alignment(String label) {
    float t = cue(117,"final",900,true);
    if (t >= 1) return;
    float target = 413 - (Math.min(s.measure(label, ViewerType.size(d,27), true), 500) + 8.64f) / 2;
    float merge = part(t,.47f,.89f);
    int color = fade(blue,part(t,0,.14f)*(1-part(t,.87f,1)));
    for (int i=0; i<2; i++) {
      float y = 626 + i*118, edge = 691 - i*10;
      float step = part(t,.065f + .15f*i,.352f+.138f*i);
      float x = lerp(176,652,step);
      s.line(176,y,652,y,3,fade(color,.32f));
      s.line(176,y,x,y,3,color);
      if (merge > 0) {
        float[] path = {652,y, edge,y, edge,794, target,794, target,837};
        float length = edge - 652 + 794 - y + edge - target + 43;
        float remain = merge*length;
        for (int j=2; j<path.length && remain>0; j+=2) {
          float span = Math.abs(path[j]-x)+Math.abs(path[j+1]-y);
          float q = unit(remain/span);
          float u=lerp(x,path[j],q), v=lerp(y,path[j+1],q);
          s.line(x,y,u,Math.min(v,818),2.4f,fade(color,.76f));
          x=u; y=v;
          remain-=span;
        }
      }
      if (merge < .93f) {
        disc(x,y,8+4*merge,color);
        Icon.PLAY.draw(s,x,y,13,card);
      }
    }
    float end = part(t,.778f,.886f);
    arc(target,837,19,-90,180*end,2,color);
    arc(target,837,19,-90,-180*end,2,color);
  }

  // The time strip never samples a play or a team while in the protected branch.
  float cursor(float width) {
    float q = part(advance,.07f,.82f);
    float at = lerp(oldTime, day.elapsed, q);
    float x = 89 + width * at / day.duration;
    if (advance < 1 && !day.playing) {
      float a = part(advance,0,.13f)*(1-part(advance,.83f,1));
      if (masked) minutes(x,at/60000f,a);
      else {
        s.box(x-41,815,82,39,10,fade(card,a));
        mid(Math.round(at/60000f)+"′",x,835,73,23,fade(blue,a));
        s.line(x,854,x,878,2,fade(blue,a));
      }
    }
    return x;
  }

  private void minutes(float x, float at, float a) {
    float cx = Math.max(174,Math.min(1746,x));
    int accent=fade(blue,a);
    s.box(cx-123,770,246,108,21,fade(card,a));
    s.border(cx-123,770,246,108,21,1.6f,accent);
    s.clip(cx-116,778,232,83);
    for (int minute=Math.max(0,(int)at-2); minute<=Math.min(day.duration/60000,(int)at+2); minute++) {
      float tick=cx+(minute-at)*87;
      float amount=unit(1-Math.abs(minute-at));
      float visible = 1 - part(Math.abs(cx-tick), 74, 103);
      if (visible > 0)
        mid(minute+"′",tick,807,76,24+3*amount,fade(blend(muted,ink,amount),a*visible));
      s.line(tick,828,tick,842,2.6f,amount>.5f?accent:fade(muted,a));
      if (minute*60000<day.duration) for(int m=1;m<6;m++) {
        float sub=tick+14.5f*m;
        s.line(sub,834,sub,841,1.4f,fade(muted,a));
      }
    }
    s.restoreClip();
    s.polygon(new float[]{cx-7,859,cx,847,cx+7,859},accent);
    s.line(cx,878,x,900,2,accent);
  }

  void catchMark(float x, float y) {
    if (masked || advance>=1 || day.playing) return;
    float p=part(advance,.53f,.8f);
    int col=fade(ink,part(advance,0,.1f)*(1-part(advance,.72f,.94f)));
    s.border(x-8,y-8,16,16,8,2.8f,col);
    disc(x,lerp(y,913,p),4.5f,col);
  }

  // #80 uses the last rendered order so reverse seeks and tied rows travel correctly.
  void rankings(List<Points> ranking, List<Points> before) {
    StringBuilder order = new StringBuilder();
    for (Points r : ranking) order.append(r.team.id).append('|');
    float k = cue(80,order.toString(),591,false);
    String source = previousCue(80);
    List<String> previous=source.isEmpty()?Collections.emptyList():Arrays.asList(source.split("[|]"));
    float u=part(k,.095f,.838f), bend=(float)Math.sin(Math.PI*u);
    for(int pass=0; pass<2; pass++) {
      for(int i=0; i<ranking.size(); i++) {
        Points r=ranking.get(i);
        int prior=previous.indexOf(r.team.id);
        if (prior<0) prior=i;
        if ((prior>i)!=(pass==1)) continue;
        // Fold the descending row behind the ascending one instead of shearing its glyphs.
        if (prior<i && u>.10f && u<.90f) continue;
        float y=323+72*lerp(prior,i,u);
        float dx=Integer.signum(i-prior)*19*bend;
        s.box(88+dx,y-32,1742,65,16,card);
        if (pass==1 && bend>0) s.border(88+dx,y-32,1742,65,16,2,fade(blue,bend));
        badge(r.team,146+dx,y,48);
        ReplayTicks.teamTracks(this,day,r.team,y,dx);
        right(day.change(ranking,before,r.team.id,en),1042+dx,y,115,27,blue);
        right(r.scored+" / "+r.allowed,1350+dx,y,235,30,ink);
        right(String.format(Locale.US,"%+d",r.differential()),1555+dx,y,140,30,ink);
        right(""+r.points,1777+dx,y,150,35,blue);
      }
    }
  }

  // #120 composes the two visible cards into rows using team identity, including away-first games.
  boolean showTable() {
    return tableTime < .07f && day.standings().size()==4 ? !projected : projected;
  }

  boolean reshaping() {
    if (tableTime < .07f || tableTime > .95f || masked) return false;
    List<Points> rank=day.standings();
    if (rank.size()!=4) return false;
    float t=projected?tableTime:1-tableTime;

    for (int i=0;i<4;i++) {
      Points row=rank.get(i);
      for(int g=0;g<2;g++) {
        Track track=day.games.get(g);
        for(int slot=0;slot<2;slot++) {
          Match.Team team=track.game.teamAt(slot);
          if (!team.id.equals(row.team.id)) continue;
          float slide=part(t,.496f+slot*.032f,.82f+slot*.032f);
          float lift=part(t,.155f+slot*.032f,.476f+slot*.032f);
          float x=lerp(88+g*888,88,slide), y=lerp(535+slot*99,323+72*i,lift);
          float w=lerp(852,1742,slide), h=lerp(84,65,lift);
          s.box(x,y-h/2,w,h,16,card);
          s.border(x,y-h/2,w,h,16,1.5f,alpha(blue,65));
          badge(team,x+lerp(79,58,lift),y,lerp(70,48,lift));
          ReplayTicks.marker(this,g,x+133,y);
          left(team.name(en),x+169,y,477,lerp(36,30,lift),ink);
          if (slide<.88f) right(""+day.score(track)[track.game.sideAt(slot)],x+w-45,y,138,lerp(55,31,lift),ink);
          else {
            right(row.scored+" / "+row.allowed,1350,y,235,30,ink);
            right(String.format(Locale.US,"%+d",row.differential()),1555,y,140,30,ink);
            right(""+row.points,1777,y,150,35,blue);
          }
        }
      }
    }
    return true;
  }
}
