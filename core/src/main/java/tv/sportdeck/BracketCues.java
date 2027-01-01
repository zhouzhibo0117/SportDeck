package tv.sportdeck;

import static tv.sportdeck.Bracket.Tie;

/** Annotations drawn after cached labels. Series and aggregate scores always follow team IDs. */
final class BracketCues extends CueInk {
  private final BracketPainter painter;
  private final BracketLayout layout;
  private final Tie selected, previous;
  private final String key;
  private final float growing;

  BracketCues(BracketPainter p, BracketView view, BracketLayout layout) {
    super(p);
    painter = p;
    this.layout = layout;
    selected = layout.focus;
    previous = view.previous;
    key = selected.game.key + "/" + selected.edition + "/" + selected.winner;
    Tie next = selected.next;
    growing = next != null && !next.incomplete && next.has(selected.winner) && layout.visible(next)
        ? cue(19,key,696,true) : 1;
  }

  boolean growing(Tie source) {
    return source == selected && growing < 1;
  }

  private float[] route(Tie a, Tie b) {
    float dir = a.column < b.column ? 1 : -1;
    float x = painter.x(a.column) + dir * layout.width / 2;
    float z = painter.x(b.column) - dir * layout.width / 2;
    float y = painter.y(a), h = painter.y(b), mid = (x+z)/2;
    if (Math.abs(a.column-b.column) > 1) {
      float u = x + dir*16, v = z - dir*16;
      return new float[] {x,y,u,y,u,840,v,840,v,h,z,h};
    }
    return new float[] {x,y,mid,y,mid,h,z,h};
  }

  private void underline(Tie node, String id, float part, int color, boolean reverse) {
    float h = layout.height(node.column), w = layout.width;
    int side = node.game.teamAt(0).id.equals(id) ? -1 : 1;
    float x = painter.x(node.column) - w / 2 + (h < 100 ? 57 : 64);
    float y = painter.y(node) + side * h / 4 + Math.min(19,h / 4 - 2);
    float end = x + Math.max(12,w - (h < 100 ? 57 : 64) - 70);
    if (reverse) s.line(end,y,lerp(end,x,part),y,2.6f,color);
    else s.line(x,y,lerp(x,end,part),y,2.6f,color);
  }

  void tree() {
    if (growing < 1) {
      float u = part(growing,0,.64f);
      path(route(selected,selected.next),u,4,blend(blue,ink,.36f*(float)Math.sin(u*Math.PI)));
      underline(selected.next,selected.winner,part(growing,.55f,.75f),
          fade(blue,1-part(growing,.78f,1)),false);
    }
    if (selected.champion()) trace();
    if (!selected.has(selected.winner)) return;
    int top = selected.score[0], bottom = selected.score[1];
    if (selected.game.nba() && selected.series && Math.max(top,bottom)==4) {
      if (Math.min(top,bottom)==0) sweep();
      if (Math.min(top,bottom)==3) seventh(top==4 ? -1 : 1);
    } else if (selected.penalties() && top==bottom && top>=0) shootout();
  }

  private static Tie from(Tie node, String id) {
    for (Tie parent : node.sources)
      if (!parent.incomplete && parent.winner.equals(id) && parent.has(id)) return parent;
    return null;
  }

  private void trace() {
    String id = previous != null && previous.next == selected && selected.has(previous.winner)
        ? previous.winner : selected.winner;
    Tie node = selected;
    int count = 1;
    while ((node=from(node,id))!=null && layout.visible(node)) count++;
    if (count==1) return;
    float t = cue(39,key+"/"+id,911,true);
    if (t>=1) return;
    int color = fade(orange,1-part(t,.76f,1));
    float u = unit(t/.73f)*count;
    node = selected;
    for (int j=0;j<count && u>j;j++) {
      underline(node,id,part(u-j,0,.69f),color,true);
      if (j+1==count) break;
      Tie next = from(node,id);
      if (u-j>.6f) path(route(node,next),part(u-j,.6f,1.11f),3.4f,color);
      node = next;
    }
  }

  private static float opacity(float t) {
    return part(t,0,.1f)*(1-part(t,.8f,1));
  }

  private void ball(float x, float y, float r, float spin, int color, float a) {
    if (r <= .1f || a <= 0) return;
    disc(x,y,r+1,fade(card,a));
    disc(x,y,r,fade(color,a));
    float dx=r*.9f*(float)Math.cos(spin), dy=r*.9f*(float)Math.sin(spin);
    s.line(x-dx,y-dy,x+dx,y+dy,2,fade(card,a));
    s.line(x+dy,y-dx,x-dy,y+dx,2,fade(card,a));
  }

  private void sweep() {
    float t=cue(93,key,860,true);
    if (t>=1) return;
    float x=painter.x(selected.column), y=painter.y(selected);
    float a=opacity(t), b=part(t,.35f,.62f);
    for(int i=0;i<4;i++) {
      float u=part(t,.02f+i*.052f,.28f+i*.052f);
      float px=x+(i-1.5f)*lerp(34,20,b)+20*(1-u);
      ball(px,y+7*(1-u),9*u,(1-u)*3.14f+.45f,blue,a);
    }
    for(int side=-1;side<=1;side+=2)
      s.line(x+side*46,y,x+side*(46+28*b),y,3.8f,fade(blue,a*b));
  }

  private void seventh(int dir) {
    float t=cue(94,key,1060,true);
    if(t>=1)return;
    float x=painter.x(selected.column),y=painter.y(selected);
    float a=opacity(t), z=x+layout.width/2-26;
    for(int i=0;i<3;i++) {
      float u=part(t,.045f*i,.22f+.045f*i)*(1-part(t,.376f,.484f));
      if (u>0) for(int j=-1;j<=1;j+=2)
        s.box(x+j*(28+14*i)-4,y-6*u,8,12*u,3,fade(j<0?blue:orange,a));
    }
    float f=part(t,.37f,.653f), land=part(t,.56f,.72f);
    ball(lerp(x,z,f),y+dir*(14*land-2*(float)Math.sin(f*Math.PI)),
        10*(1-land),.8f*part(t,.1f,.39f)+f*3.7f,orange,a);
    arc(z,y+dir*layout.height(selected.column)/4,19,-dir*90,
        360*part(t,.605f,.751f),3,fade(dir<0?blue:orange,a));
  }

  private void shootout() {
    float t=cue(96,key,841,true);
    if(t>=1)return;
    float x=painter.x(selected.column)+layout.width/2-63;
    float h=layout.height(selected.column);
    for(int i=0;i<2;i++) {
      Match.Team team=selected.game.teamAt(i);
      float u=part(t,i*.12f,.38f+i*.12f),y=painter.y(selected)+(i==0?-h:h)/4;
      int color=team.id.equals(selected.winner)?orange:muted;
      float a=opacity(t)*u;
      s.box(x-23,y-16,46,32,9,fade(blend(card,blue,.16f),a));
      for(int side=-1;side<=1;side+=2)
        arc(x+side*(10*u-8),y,17,side<0?139:-41,82,2,fade(color,a));
      mid(Integer.toString(team.pens),x,y-6*(1-u),28,22,fade(color,a));
    }
  }

  // No path from a spoiler-protected presentation copy to the actual series.
  static void games(Painter p, Tie tie, Match m, boolean grouped) {
    if (tie==null || tie.incomplete || m.original!=null || m.state!=Match.State.FINAL
        || !m.scored() || !tie.has(m.teamAt(0).id) || !tie.has(m.teamAt(1).id)) return;
    CueInk c = new CueInk(p);
    if (m.nba()) {
      if (grouped && tie.series && NbaPlayoffs.toWin(tie.edition,tie.stage)==4)
        gamesWon(c,tie,m);
      return;
    }
    if (grouped && tie.aggregate && tie.games.size()==2) {
      goals(c,tie,m);
      if (m.context.leg==2 && m.home.score!=m.away.score && tie.has(tie.winner)) {
        String winner = m.home.score>m.away.score ? m.home.id:m.away.id;
        if (!winner.equals(tie.winner))
          decision(c,m,m.teamAt(0).id.equals(winner)?0:1);
      }
    }
    if (m.phase.contains("AET") && !m.phase.contains("GOLDEN_GOAL")) extraTime(c,m);
  }

  private static void gamesWon(CueInk c, Tie tie, Match shown) {
    int games=tie.games.size();
    if(games>7 || tie.score[0]<0 || tie.score[1]<0) return;
    float t=c.cue(91,shown.key+"/"+tie.score[0]+"/"+tie.score[1],1120,true);
    if(t>=1) return;
    int[] slots = new int[2];
    float a = opacity(t);
    for(int side=0;side<2;side++)for(int j=0;j<4;j++)
      c.s.border(413+(side==0?-1:1)*(147+j*28)-10,447,20,28,5,1.8f,fade(c.muted,a*.7f));
    for(int i=0;i<games;i++) {
      Match g=tie.games.get(i);
      if(g.state!=Match.State.FINAL || !g.scored() || g.home.score==g.away.score)continue;
      String id=g.home.score>g.away.score?g.home.id:g.away.id;
      if(!tie.has(id))continue;
      int side=id.equals(shown.teamAt(0).id)?0:1, n=slots[side]++;
      if(n>=4)continue;
      float q=part(t,.065f+i*.078f,.22f+i*.078f);
      float x=413+(side==0?-1:1)*(147+n*28),y=461+30*(1-q);
      c.s.box(x-10,y-14,20,28,5,fade(side==0?c.blue:c.orange,a*q));
      if(n==3 && id.equals(tie.winner))c.path(new float[]{x-6,y,x-2,y+4,x+6,y-5},q,2.7f,fade(c.card,a*q));
    }
  }

  // Only annotate close final scores on the currently visible, non-protected games list.
  static void margin(Painter p, Tie tie, Match game, float x, float y, float w, float meta,
      String label, float dateWidth, String detail) {
    BracketView view = p.d.studio.screen == null ? null : p.d.studio.screen.bracket;
    if (view==null || view.mode!=BracketView.GAMES || !tie.series || tie.incomplete
        || game.state!=Match.State.FINAL || !game.scored())return;
    int diff=Math.abs(game.home.score-game.away.score);
    if(diff<1 || diff>3)return;
    float t=p.cue(92,tie.key+"/"+view.frame(),920,true);
    if(t>=1)return;
    float left=x+55+dateWidth+Math.min(w-534-dateWidth,p.s.measure(label,ViewerType.size(p.d,22),true));
    float right=x+w-59-Math.min(400,p.s.measure(detail,ViewerType.size(p.d,22),true));
    float width=Math.min(124,right-left-12);
    if(width<42)return;
    float cx=Math.max(left+width/2+6,Math.min(right-width/2-6,x+w*.48f));
    float offset=(y-145)/116*.072f;
    float a=part(t,.03f+offset,.285f+offset)*(1-part(t,.82f,1));
    int color=diff==1?p.orange:p.blue;
    p.s.box(cx-width*a/2,meta-16,width*a,32,16,fade(p.soft,a));
    p.s.border(cx-width*a/2,meta-16,width*a,32,16,1.5f,fade(color,a*.6f));
    boolean text=width>=94;
    for(int i=0;i<diff;i++)
      p.disc(cx+(text?-width*.2f:0)+12*(i-(diff-1)/2f),meta,3.8f,fade(color,a));
    if(text)p.mid(diff+p.t(" 分"," pts"),cx+22,meta,50,20,fade(color,a));
  }

  static int scoreFor(Match game, String team) {
    if(team.isEmpty() || game.state!=Match.State.FINAL || !game.scored())return -1;
    if(game.home.id.equals(team))return game.home.score;
    return game.away.id.equals(team)?game.away.score:-1;
  }

  private static void goals(CueInk c, Tie tie, Match m) {
    Match first=tie.games.get(0), second=tie.games.get(1);
    if(first.context.leg!=1 || second.context.leg!=2)return;
    float t=c.cue(95,m.key,1060,true);
    if(t>=1)return;
    for(int j=0;j<2;j++) {
      String id=m.teamAt(j).id;
      int a=scoreFor(first,id), b=scoreFor(second,id);
      int total=tie.score[tie.game.teamAt(0).id.equals(id)?0:1];
      if(a<0 || b<0 || total!=a+b)continue;
      float x=j==0?202:624;
      int color=j==0?c.blue:c.orange;
      float u=part(t,.1f,.45f),alpha=opacity(t);
      c.mid(Integer.toString(a),x-30,461,38,29,fade(color,alpha));
      c.mid("+",x,461,22,24,fade(c.muted,alpha*u));
      c.mid(Integer.toString(b),x+30,lerp(493,461,u),38,29,fade(c.ink,alpha*u));
      int count=Math.min(12,total);
      for(int k=0;k<count;k++) {
        float q=part(t,.33f+.028f*k,.51f+.028f*k);
        float px=lerp(x+(k<a?-30:30),x+11*(k-(count-1)/2f),q);
        if(total<=12)c.disc(px,492+4*(float)Math.sin(q*Math.PI),4*q,fade(k<a?color:c.ink,alpha));
      }
    }
  }

  private static void decision(CueInk c, Match m, int winner) {
    float t=c.cue(97,m.key,1030,true);
    if(t>=1)return;
    for(int j=0;j<2;j++) {
      boolean through=j!=winner;
      float x=j==0?248:578, u=through?part(t,.21f,.61f):part(t,0,.36f);
      int color=through?c.orange:c.blue;
      c.disc(lerp(413,x,u),lerp(through?492:615,749,u),6,fade(color,opacity(t)*(1-u)));
      float a=part(u,.52f,.94f)*opacity(t);
      c.centered(through?Icon.RIGHT:Icon.CHECK,through?c.t("晋级","Advanced"):c.t("本场胜","Leg win"),
          x,751+8*(1-u),225,22,fade(color,a));
    }
  }

  private static void extraTime(CueInk c, Match m) {
    float t=c.cue(98,m.key,988,true);
    if(t>=1)return;
    float a=opacity(t),u=part(t,.026f,.375f),v=part(t,.398f,.731f);
    float r=Math.min(137,c.s.measure(BracketView.resultLabel(m,c.en),ViewerType.size(c.d,28),true)/2);
    float x=413-r-39, y=878;
    c.arc(x,y,18,0,360,3,fade(c.muted,a*.5f));
    c.arc(x,y,18,-84,168*u,4.5f,fade(c.blue,a));
    c.arc(x,y,18,96,168*v,4.5f,fade(c.orange,a));
    double angle=Math.PI*(u+v-.5f);
    c.s.line(x,y,x+11*(float)Math.cos(angle),y+11*(float)Math.sin(angle),2.7f,fade(c.ink,a));
    c.disc(x,y,2.6f,fade(c.ink,a));
    c.mid("15′",413+r+39,y,44,23,fade(c.blue,u*a));
    c.mid("+",413+r+70,y,18,22,fade(c.muted,v*a));
    c.mid("15′",413+r+101,y,44,23,fade(c.orange,v*a));
  }
}
