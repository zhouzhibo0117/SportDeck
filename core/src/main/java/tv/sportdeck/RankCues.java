package tv.sportdeck;

import static tv.sportdeck.Rankings.*;

/** Small, bounded annotations aligned to the *visible* columns of the selected row. */
final class RankCues extends CueInk {
  private final Browse b;
  private final Page page;
  private final Row row;
  private final int at;
  private final float y, rowH, step, first, base;
  private final String key;
  private final boolean settled;

  RankCues(TableEffects p, Page page, float step, float rowH, float y) {
    super(p);
    b = d.browse;
    this.page = page;
    at = d.pick;
    row = page.rows.get(at);
    first = p.start;
    settled = p.columns.prior == null && p.from == null;
    this.step = step;
    this.rowH = rowH;
    this.y = y;
    base = y + Math.min(rowH * .34f, b.large ? 29 : 22);
    key = b.league.key + "/" + b.season + "/" + b.metric() + "/" + page.group
        + "/" + row.team.id + "/" + (row.athlete == null ? "" : row.athlete.id);
  }

  private float column(int field) {
    RankColumns f = b.ranking.compact;
    int count = f.count();
    boolean slide = b.large && count > 4;
    int a = slide && b.more ? 4 : 0;
    int n = slide ? Math.min(4, count - a) : count;
    for (int j = 0; j < n; j++) {
      if (f.index(a + j) != field) continue;
      if (slide) return first + (j + .5f) * (1808 - first) / n;
      boolean grouped = b.metric() == Metric.TABLE && !b.league.basketball() && count == 8;
      return first + (j + .5f) * step + (!grouped ? 0 : j >= 7 ? 66 : j >= 4 ? 32 : 0);
    }
    return -1;
  }

  private static int stat(Row row, int field) {
    try {
      return Integer.parseInt(row.value(field, false));
    } catch (NumberFormatException unknown) {
      return Integer.MIN_VALUE;
    }
  }

  void draw() {
    if (b.metric() != Metric.TABLE) {
      ruler();
      return;
    }
    if (b.league.basketball()) {
      if (column(3) > 0) gap(column(3), row.value(3, false));
      if (column(6) > 0) streak(column(6), row.value(6, false));
      if (column(7) > 0) ten(column(7), row.value(7, false));
    } else {
      goals();
      if (d.data.ranks.mode() == 0) {
        points();
        tie();
      }
    }
  }

  private void goals() {
    int a = stat(row, 4), b = stat(row, 5);
    if (a < 0 || b < 0 || a - b != stat(row, 6)) return;
    float x = column(4), z = column(5), dest = column(6);
    if (x < 0 || z < 0 || dest < 0) return;
    float t = cue(51, key + "/" + a + "/" + b, 735, settled);
    if (!settled || t >= 1) return;
    float join = part(t, .22f, .5f), slide = part(t, .55f, .78f);
    float scale = Math.min(2.72f, 70f / Math.max(1, Math.max(a, b)));
    float cut = Math.min(a,b) * part(t, .32f, .58f), on = part(t, 0, .22f);
    float left = (a - cut) * scale * on, right = (b - cut) * scale * on;
    float mid = lerp((x + z) / 2, dest - (a - b) * scale / 2, slide);
    float dy = 4.2f * join * (1 - slide), alpha = on * (1 - part(t, .78f, 1));
    if (left > 0) s.box(lerp(x - left / 2, mid, join), base - dy - 2, left, 5, 2, fade(blue, alpha));
    if (right > 0) s.box(lerp(z - right / 2, mid - right, join), base + dy - 2,
        right, 5, 2, fade(orange, alpha));
    if (join > 0) s.line(mid,base - 7,mid,base + 7,1.5f,fade(ink,alpha * join * (1 - slide)));
    if (cut > 0 || a == b) disc(mid,base,2.6f,fade(ink,alpha * part(t,.42f,.57f)));
    float r = Math.max(6, Math.abs(a-b)*scale/2);
    for (int side = -1; side <= 1; side += 2)
      s.line(dest+side*r,base-4,dest+side*r,base+4,2,
          fade(a == b ? muted : a > b ? blue : orange,alpha*slide));
  }

  private void points() {
    int wins = stat(row,1), draws = stat(row,2), pts = stat(row,7);
    if (wins < 0 || draws < 0 || pts < 0 || 3L * wins + draws != pts) return;
    float x = column(1), z = column(2), end = column(7);
    if (x < 0 || z < 0 || end < 0) return;
    // Let the goal-difference bars settle before carrying points across the same row.
    float t = unit((cue(52, key + "/" + pts, 1515, settled) * 1515 - 735) / 780);
    if (!settled || t <= 0 || t >= 1) return;
    float a = part(t,0,.15f) * (1 - part(t,.78f,1));
    String formula = wins + " × 3 + " + draws + " = " + pts;
    float room = first - 691 - s.measure(row.team.name(en),ViewerType.size(d,b.large?34:27),true);
    // On a full-width team label the moving points still explain the calculation.
    if (s.measure(formula,ViewerType.size(d,22),true) > room) formula = formula.replace(" ", "");
    if (s.measure(formula,ViewerType.size(d,22),true) <= room)
      right(formula,first-23,y,room,22,fade(blue,a));
    for (int i=0;i<4;i++) {
      float q = part(t,.41f+(3-i)*.035f,.78f+(3-i)*.035f);
      float cx = lerp(i==3 ? z : x+(i-1)*10,end+(i-1.5f)*9.5f,q);
      disc(cx,base-4*(float)Math.sin(q*Math.PI),3.7f*part(t,i*.039f,i*.039f+.129f),fade(i==3?ink:blue,a));
    }
  }

  private void tie() {
    if (b.league != League.PREMIER || column(7)<0 || column(6)<0 || column(4)<0) return;
    int points = stat(row,7), delta = stat(row,6), lo=at, hi=at;
    if (points < 0 || delta == Integer.MIN_VALUE) return;
    while (lo>0 && stat(page.rows.get(lo-1),7)==points) lo--;
    while (hi+1<page.rows.size() && stat(page.rows.get(hi+1),7)==points) hi++;
    if (lo==hi) return;
    boolean same = true;
    for (int i=lo; i<=hi; i++) {
      if (stat(page.rows.get(i),6)==Integer.MIN_VALUE) return;
      if (stat(page.rows.get(i),6)!=delta) same = false;
    }
    int field = same ? 4 : 6;
    float t = unit((cue(53,key+"/"+points,1540, settled)*1540-610)/930);
    if (!settled || t <= 0 || t >= 1) return;
    float a = part(t,0,.17f)*(1-part(t,.81f,1));
    float x = lerp(column(7),column(6),part(t,.16f,.39f));
    if (same) x = lerp(x,column(4),part(t,.45f,.68f));
    float cy = y+((lo+hi)/2f-at)*rowH, r = (hi-lo)*rowH*.5f*a+17;
    for(int side=-1;side<=1;side+=2) {
      float edge=x+side*32;
      path(new float[]{edge-side*8,cy-r,edge,cy-r,edge,cy+r,edge-side*8,cy+r},1,2.4f,fade(blue,a));
    }
    float u = part(t,same?.65f:.46f,.8f);
    if(u<=0)return;
    for(int i=lo;i<=hi;i++) {
      int v=stat(page.rows.get(i),field);
      if(v==Integer.MIN_VALUE)continue;
      float w=Math.max(3,Math.min(50,Math.abs(v)*2.4f))*u;
      s.box(x-w/2,base+(i-at)*rowH-2,w,3,1.5f,fade(i==lo?blue:muted,a));
    }
  }

  /** The integer stays in the text; the rolling glyph shows only the half-game remainder. */
  static int halfUnits(String value) {
    try {
      double v = Double.parseDouble(value) * 2;
      return v >= 0 && v < 1000 && v == (int)v ? (int)v : -1;
    } catch (NumberFormatException missing) {
      return -1;
    }
  }

  private void gap(float x,String value) {
    int n = halfUnits(value);
    if (n<=0) return;
    float t = cue(54,key+"/"+n,620, settled);
    if (!settled || t >= 1) return;
    float roll=part(t,0,.39f), fill=part(t,.12f,.43f), r=8.45f;
    float a=part(t,0,.14f)*(1-part(t,.78f,1));
    x-=18*(1-roll);
    float phase=-18*(1-roll)/r, span=((n&1)==0?360:180)*fill;
    disc(x,base,r,fade(card,a));
    if(span>.02f){
      int pieces = Math.max(1,(int)Math.ceil(span/12));
      float[] wedge = new float[4+2*pieces];
      wedge[0]=x;
      wedge[1]=base;
      for(int j=0;j<=pieces;j++){
        double theta=phase+Math.toRadians(-90+span*j/pieces);
        wedge[2+2*j]=x+r*(float)Math.cos(theta);
        wedge[3+2*j]=base+r*(float)Math.sin(theta);
      }
      s.polygon(wedge,fade(blue,a));
      // Keep seams inside the filled half of the ball, even while rolling.
      float angle=phase-.27f;
      if(fill>.9f){
        seams(x,base,r,angle,fade(card,a), (n&1)==1);
        if((n&1)==1)s.line(x,base-r,x,base+r,1.25f,fade(ink,a));
      }
    }
    arc(x,base,r,0,360,1.25f,fade(blend(blue,ink,.35f),a));
  }

  private void seams(float x,float y,float r,float a,int color,boolean half) {
    if(half)s.clip(x,y-r,r+1,2*r);
    float cx = r*(float)Math.cos(a), cy=r*(float)Math.sin(a);
    s.line(x-cx,y-cy,x+cx,y+cy,1.25f,color);
    s.line(x-cy,y+cx,x+cy,y-cx,1.25f,color);
    for(int h=-1;h<=1;h+=2) {
      float dx = h*cy*.67f, dy = h*cx*.67f;
      path(new float[]{x+dx-cx*.67f,y-dy-cy*.67f,x+dx*.52f,y-dy*.52f,
              x+dx+cx*.67f,y-dy+cy*.67f},1,1.2f,color);
    }
    if(half)s.restoreClip();
  }

  static int runLength(String raw) {
    String v=raw.trim().toUpperCase(java.util.Locale.ROOT);
    if(v.length()<2 || (v.charAt(0)!='W' && v.charAt(0)!='L'))return 0;
    try{
      int n=Integer.parseInt(v.substring(1).trim());
      return n>0 && n<=999 ? (v.charAt(0)=='W'?n:-n) : 0;
    }catch(NumberFormatException unknown){return 0;}
  }

  private void streak(float x,String value) {
    int v = runLength(value);
    if(v==0)return;
    int n=Math.abs(v), dir=v>0?-1:1;
    float t=cue(55,key+"/"+v,715, settled);
    if (!settled || t >= 1) return;
    float a=part(t,0,.11f)*(1-part(t,.805f,1)),u=part(t,0,.685f);
    int col=fade(v>0?blue:orange,a);
    if(n<=7) steps(x-n*5.25f,base-dir*6,n,10.5f,dir*12f/n,u,col,a);
    else {
      steps(x-37.2f,base-dir*6.75f,3,9.4f,dir*2.25f,unit(u/.405f),col,a*(1-part(u,.39f,.48f)));
      int divider=fade(v>0?blue:orange,a*part(u,.33f,.52f));
      for(int i=-1;i<=1;i+=2) {
        float mid=x+i*2.5f;
        s.line(mid-1.55f,base+3.55f,mid+1.55f,base-3.55f,1.66f,divider);
      }
      steps(x+9,base,3,9.4f,dir*2.25f,unit((u-.595f)/.405f),col,a*part(u,.595f,.65f));
    }
  }

  private void steps(float x,float y,int count,float dx,float dy,float u,int color,float head) {
    if(u<=0)return;
    for(int i=0;i<count;i++) {
      float r=unit(u*count-i);
      if(r<=0)break;
      float next=x+dx*unit(1.5f*r), cy=y+dy*unit(3*r-2);
      s.line(x,y,next,y,2.55f,color);
      if(r>2f/3)s.line(next,y,next,cy,2.55f,color);
      x=next;
      y=cy;
    }
    disc(x,y,3.15f,fade(ink,head));
  }

  private void ten(float x,String value) {
    int i = value.indexOf('-');
    if(i<1)i=value.indexOf('–');
    if(i<1)return;
    int wins,loss;
    try {
      wins=Integer.parseInt(value.substring(0,i).trim());
      loss=Integer.parseInt(value.substring(i+1).trim());
    }catch(NumberFormatException missing){return;}
    if(wins<0 || loss<0 || wins+loss!=10 || wins>10)return;
    float t = cue(56,key+"/"+wins,700, settled);
    if (!settled || t >= 1) return;
    float a = part(t,0,.16f)*(1-part(t,.77f,1)), q=part(t,.09f,.61f);
    float pivot=x+(wins-5)*7*q;
    for(int j=0;j<10;j++){
      float dx=j-wins+.5f,k=part(t,Math.abs(dx)*.032f,.43f+Math.abs(dx)*.032f);
      float px=lerp(x,pivot+dx*7+(j<wins?-1:1),k);
      s.box(px-2.48f,base-4.75f*k,4.96f,9.5f*k,1.5f,fade(j<wins?blue:orange,a*k));
    }
    s.line(pivot,base-7,pivot,base+6,1.3f,fade(ink,a*q));
  }

  private void ruler() {
    int mode = d.data.ranks.mode(), k = b.ranking.compact.primary;
    if (mode==0 || !b.nbaPlayers() || at==0 || k<0) return;
    if(mode==1 && b.page>0 && page.group.equals(b.ranking.pages.get(b.page-1).group))return;
    int field = b.ranking.compact.index(k);
    float x = column(field);
    if(x<0 || !RankActions.present(d.data.ranks.gap(row,field)))return;
    float t = cue(57,key+"/"+mode,710, settled);
    if (!settled || t >= 1) return;
    x += step/2-5;
    float a=1-part(t,.81f,1), top=y-rowH*(mode==1?at:1), end=lerp(top,y,part(t,.02f,.59f));
    s.line(x,top,x,end,2.6f,fade(blue,a));
    for(float j=top;j<=end;j+=rowH)s.line(x-(j==top?8:3),j,x+1,j,2.3f,fade(blue,a));
    s.line(x-7,end,x,end,2.7f,fade(ink,a));
    disc(x,end,3,fade(ink,a));
  }

  // The live shortcut and its accessibility target stay fixed. Only its extra arrow travels.
  static void shortcut(Painter p, RankColumns.Header header) {
    float t = p.cue(58, Boolean.toString(p.d.pickTeam), 545, false);
    if (t >= 1) return;
    float u = p.d.pickTeam ? t : 1-t;
    float x = header.teamX - 26 - header.width, z = header.first - 22 - header.width;
    if (p.d.browse.ranking.pages.get(p.d.browse.page).group.startsWith("archive.")) x = z;
    float q = part(u,.18f,.826f), v = (float)Math.sin(q*Math.PI);
    if (v <= 0) return;
    float cx = lerp(x+44,z+23,q), y = 385+23*Math.min(1,3*v);
    float a = Math.min(1,3*v);
    swerve(p,cx,y,a,v);
    float pair = 1-part(u,.15f,.38f);
    if (pair>0) swerve(p,cx-24*pair,y,a*pair,v);
  }

  private static void swerve(Painter p,float x,float y,float a,float v) {
    int color = fade(p.blue,a);
    p.s.line(x-8-15*v,y,x+7,y,2,color);
    p.s.line(x+2,y-5,x+7,y,2,color);
    p.s.line(x+2,y+5,x+7,y,2,color);
  }
}
