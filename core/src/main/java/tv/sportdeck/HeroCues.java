package tv.sportdeck;

import static tv.sportdeck.Surface.*;

/** One foreground match at a time. Never derive an outcome from an unprojected fixture. */
final class HeroCues extends CueInk {
  private final Match m;
  private final boolean safe;
  private final float shutter;
  private final String identity;

  HeroCues(Painter p, Match match) {
    super(p);
    m = match;
    identity = m.key + "/" + m.home.id + "/" + m.away.id;
    safe = !ViewerPlayback.hidden(d, m) && !d.library.playback.delayed(m)
        && !d.boards.stale(m, now) && !d.archived();
    // 18. Only the mask itself can survive the act of hiding a score.
    shutter = d.motion.change("shutter/" + identity, m.original != null, 460).part;
  }

  // 22. The eye of the pin lands just after the point.
  void location(String venue, float x, float width) {
    float f = cue(22, identity + venue, 540, true);
    if (f == 1) {
      caption(Icon.LOCATION, venue, x, 206, width, 28, ink, LEFT, false, false);
      return;
    }
    float cx = x + 14.56f, h = part(f, 0, .5f);
    float y = 202 - 12 * (1 - h) - 2.4f * (float) Math.sin(Math.PI * part(f, .5f, .9f));
    arc(cx, y, 8.5f, 140, 260, 2.6f, ink);
    path(new float[]{cx-6.5f,y+5,cx,y+14,cx+6.5f,y+5}, 1, 2.5f, ink);
    disc(cx, y - 3 * (1 - part(f,.4f,.83f)), 2.6f, ink);
    text(venue, x + 38.08f, 206, width - 38.08f, 28, false, LEFT, ink);
  }

  boolean showStats() {
    return m.original == null && shutter > .67f;
  }

  // 88. Use the displayed value from this particular team, including provider rounding.
  boolean possession(Match.Team team, String label, float x, int slot, float t) {
    if (t == 1 || !safe || !m.scored() || m.nba() || label.isEmpty()) return false;
    String raw = team.stats.get("possessionPct");
    if (raw == null || !raw.matches("[0-9]{1,3}([.][0-9]+)?%?")) return false;
    float share = Float.parseFloat(raw.replace("%", "")) / 100;
    if (share > 1) return false;
    float left = x - Math.min(530, 36.72f + s.measure(label, ViewerType.size(d, 27), false)) / 2;
    float cx = left + 14, cy = 563, sweep = 360 * share * part(t, .02f, .72f);
    arc(cx, cy, 11, -90, 360, 2, muted);
    s.line(cx, cy - 10, cx, cy + 10, 1.4f, muted);
    arc(cx, cy, 11, -90, sweep, 3, blue);
    double angle = Math.toRadians(sweep);
    disc(cx + 11 * (float)Math.sin(angle), cy - 11 * (float)Math.cos(angle), 3.4f, ink);
    text(label, left + 36.72f, cy, 493.28f, 27, false, LEFT, ink);
    return true;
  }

  float shares() {
    return !d.auto() && safe && !m.nba() && showStats() && m.scored()
        ? cue(88, identity + value(m.home,"possessionPct") + "/" + value(m.away,"possessionPct"), 745, true)
        : 1;
  }

  boolean score() {
    if (shutter < 1 && m.state != Match.State.PRE) {
      boolean hiding = m.original != null;
      float p = hiding ? 1 - shutter : shutter;
      float w = 304 * part(p, .15f, .91f);
      if (!hiding && m.scored() && w > 0) {
        s.clip(960-w, 233, 2*w, 221);
        s.scoreboard(m,347,m.nba() ? 144 : 188,570,ink);
        s.restoreClip();
      }
      float length = (1 - part(p,.45f,1)) * 38;
      if (length > 0)
        for (int side : new int[]{-1,1}) {
          float x = 960 + side * w;
          s.line(x,347,x+side*length,347,10,ink);
        }
      return true;
    }
    // 01. A cold board and a resumed match must never look like kickoff.
    if (!safe) return false;
    float t = d.motion.change("kick/" + identity, m.state, 610).part;
    LiveMoments.Change start = d.moments.crest(m, now);
    if (t == 1 || start == null || start.from.state != Match.State.PRE
        || !m.live() || !m.scored() || m.start <= 0) return false;
    String clock = Dates.format(m.start, "HH:mm");
    float a = part(t,0,.5f), b = part(t,.35f,.95f);
    for (int i=0;i<2;i++) {
      float sign = i==0 ? -1 : 1;
      if (a<1) mid(clock.substring(3*i,3*i+2),960+sign*(95+52*a),347,210,144,fade(ink,1-a));
      if (b>0) mid(String.valueOf(m.teamAt(i).score),960+sign*116,325+22*b,207,144,fade(ink,b));
    }
    float join = part(t,.04f,.55f);
    disc(960,347-25*(1-join),7,ink);
    disc(960,347+25*(1-join),7,ink);
    s.box(953-31*join,340,14+62*join,14,7,ink);
    return true;
  }

  // A pulse is local to the button; the focus ring and its hit geometry stay put.
  void details(float x, float y, float width, int color, boolean hot) {
    String label = t("比赛详情","Game details");
    float f = hot && m.live() && safe ? cue(4,identity + m.displayScore(),680,true) : 1;
    if (f>=1 || f<.21f) {
      caption(Icon.PULSE,label,x,y,width,29,color,CENTER,true,hot);
      return;
    }
    float side=30.16f, gap=9.28f, avail=width-side-gap;
    float left=x-(Math.min(avail,s.measure(label,ViewerType.size(d,29),true))+side+gap)/2;
    float a=part(f,.21f,.94f), beat=(float)Math.sin(Math.PI*a);
    float h=9+beat*(d.moments.recent(m,now)!=null?5:2);
    float cx=left+15, offset=(a-.5f)*5;
    path(new float[]{cx-14,y,cx-7+offset,y,cx-4+offset,y-h,cx+1+offset,y+h,
        cx+6+offset,y,cx+14,y},1,2.7f,color);
    text(label,left+side+gap,y,avail,29,true,LEFT,color);
  }

  // 21. Keep the original pending-star workflow until the favorite has actually changed.
  boolean star(float x, float y, boolean hot) {
    boolean on=d.favorite(m);
    if (d.motion.pendingStars.contains(m.key)) return false;
    float t=d.motion.change("outline/" + identity,on,455).part;
    if (t==1) return false;
    control(x-34,y-34,68,68,34,true);
    if (hot) ring(x-34,y-34,68,68,34);
    float p=on?t:1-t;
    float[] pts=new float[22];
    for(int i=0;i<=10;i++){
      double a=-Math.PI/2+i*Math.PI/5;
      float r=i%2==0?15:7.6f;
      pts[2*i]=x+(float)Math.cos(a)*r;
      pts[2*i+1]=y+(float)Math.sin(a)*r;
    }
    path(pts,1,2,fade(ink,.55f));
    path(pts,part(p,0,.77f),2.8f,orange);
    if(p>.62f) s.polygon(pts,fade(orange,part(p,.62f,1)));
    return true;
  }

  void paused(double fraction, boolean stopped) {
    float t=d.motion.change("pause/" + identity,stopped,480).part;
    if (t>=1) return;
    float x=Math.max(102,Math.min(1818,90+1740*(float)fraction));
    float p=stopped?t:1-t;
    for (int i=0;i<2;i++){
      float h=22*(float)Math.sin(part(p,i*.09f,.9f+i*.09f)*Math.PI);
      if (h>0) s.box(x-7+i*9,998-h,5,h+3,2.5f,ink);
    }
  }

  // 03 / 81. Replace the native en dash only for the duration of the transition.
  boolean nativeDash() {
    if (!safe || !m.scored() || shutter < 1) return true;
    LiveMoments.Change c=d.moments.recent(m,now);
    MotionTimeline.Step score = d.motion.change("lead/" + identity, m.displayScore(), 640);
    if (m.nba() && m.live()) BonusCue.render(this, m, c, score);
    float t = score.part;
    if (c!=null && t<1 && c.delta(0)>=0 && c.delta(1)>=0 && c.from.scored()) {
      int old=Integer.compare(c.from.teamAt(0).score,c.from.teamAt(1).score);
      int lead=Integer.compare(m.teamAt(0).score,m.teamAt(1).score);
      float p = part(t, 0, .32f) * (1 - part(t, .66f, 1));
      float half = m.nba() ? 24 : 31;
      float y = 347 + (m.nba() ? 12 : 15) * (1 - p);
      float h = 10 - 6 * p;
      if (lead == 0 && old != 0) {
        for (int sign = -1; sign <= 1; sign += 2) {
          s.box(960 - half, y + sign * 11 * p - h, 2 * half, 2 * h, 3, ink);
        }
        return false;
      }
      if (lead * old < 0) {
        float dx = -lead * (17 * part(t, .18f, .58f) - 11 * (1 - part(t, .12f, .41f))) * p;
        float arrow = part(t, .31f, .55f) * (1 - part(t, .68f, .92f));
        float tip = 960 + dx - lead * half;
        s.box(960 + dx - half, y - h, 2 * half, 2 * h, h, ink);
        if (arrow > 0) {
          for (int sign = -1; sign <= 1; sign += 2) {
            s.line(tip + lead * 2, y, tip + lead * (2 + 14 * arrow), y + sign * 14 * arrow, 7, ink);
          }
        }
        return false;
      }
    }
    return true;
  }
}
