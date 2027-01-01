package tv.sportdeck;

import static tv.sportdeck.Match.*;

import java.util.Locale;

/** Player-table annotations. All coordinates refer to the columns actually reported by the feed. */
final class PlayerCues extends CueInk {
  static final class Sheet {
    final String[] labels;
    final int[] order;
    final boolean shooting;
    final float step;

    Sheet(String[] labels, int[] order, boolean shooting) {
      this.labels = labels;
      this.order = order;
      this.shooting = shooting;
      step = 1060f / Math.max(1, order.length);
    }

    float center(int i) {
      return 743 + (i + .5f) * step;
    }

    float field(int k) {
      for (int j = 0; j < order.length; j++) if (order[j] == k) return center(j);
      return -1;
    }
  }

  private final Match game;
  private final Side data;
  private final int side, page;
  private final Sheet sheet;
  private final float change;
  private final String prefix;
  Sheet other;

  PlayerCues(Painter p, Match game, Side data, int side, int page, Sheet sheet) {
    super(p);
    this.game = game;
    this.data = data;
    this.side = side;
    this.page = page;
    this.sheet = sheet;
    prefix = game.key + "/" + game.team(side).id + "/" + page + "/";
    float t = game.nba() ? cue(102, prefix + sheet.shooting, 640, false) : 1;
    change = t < 1 && previousCue(102).equals(prefix + !sheet.shooting) ? t : 1;
  }

  boolean moving() {
    return change < 1;
  }

  private void cell(Sheet table, Player player, int j, float x, float y, int tone) {
    int k = table.order[j];
    if (player == null) mid(table.labels[j], x, y, table.step - 8, 23, muted);
    else if (BoxScore.missing(player, k))
      mid("—", x, y, table.step - 8, 24, blend(card, muted, .68f));
    else mid(table.shooting ? BoxScore.made(player.stats[k]) : player.stats[k], x, y,
        table.step - 8, 26, k == 0 ? tone : ink);
  }

  // Common cells move on the original row baseline. Only the changed cells cross the clip.
  void exchange(Player p, float y, boolean hot, int tone) {
    float horizontal = part(change, .04f, .96f), sign = sheet.shooting ? 1 : -1;
    float row = (y - 566) / 68, f = part(change, .27f + row * .014f, .61f + row * .014f);
    s.clip(743, y - 23, 1060, 46);
    for (int i = 0; i < other.order.length; i++)
      if (f < 1 && sheet.field(other.order[i]) < 0)
        cell(other, p, i, other.center(i), y - sign * 46 * f, tone);
    for (int i = 0; i < sheet.order.length; i++) {
      float x = sheet.center(i), from = other.field(sheet.order[i]);
      if (from < 0) {
        if (f > 0) cell(sheet, p, i, x, y + sign * 46 * (1 - f), tone);
      } else {
        x = lerp(from, x, horizontal);
        if (hot) {
          float a = part(change,0,.16f) * (1 - part(change,.8f,1));
          s.box(x-31,y-21,62,42,10,fade(blue,.1f*a));
          s.border(x-31,y-21,62,42,10,1.5f,fade(blue,.53f*a));
        }
        cell(sheet, p, i, x, y, tone);
      }
    }
    s.restoreClip();
  }

  private static int count(Player player, int k) {
    if (player == null || BoxScore.missing(player, k)) return -1;
    try {
      int v = Integer.parseInt(player.stats[k]);
      return v >= 0 && v < 1000 ? v : -1;
    } catch (NumberFormatException missing) {
      return -1;
    }
  }

  static int[] shots(Player player, int k) {
    if (player == null || BoxScore.missing(player, k)) return null;
    String row = BoxScore.made(player.stats[k]).replace('–', '/');
    int split = row.indexOf('/');
    if (split <= 0) return null;
    try {
      int hit = Integer.parseInt(row.substring(0, split));
      int attempts = Integer.parseInt(row.substring(split + 1));
      return hit >= 0 && hit <= attempts && attempts < 1000 ? new int[] {hit, attempts} : null;
    } catch (NumberFormatException invalid) {
      return null;
    }
  }

  static int[] scoring(Player p) {
    int[] fg = shots(p, 3), three = shots(p, 4), free = shots(p, 10);
    if (fg == null || three == null || free == null || fg[0] < three[0]
        || fg[1] < three[1] || fg[0] - three[0] > fg[1] - three[1]) return null;
    if (2 * fg[0] + three[0] + free[0] != count(p, 0)) return null;
    return new int[] {fg[0] - three[0], three[0], free[0]};
  }

  private static final int[] POSITIVE = {1, 2, 7, 8};

  static int second(Player p) {
    if (count(p,0) < 10) return -1;
    for (int k : POSITIVE) if (count(p, k) >= 10) return k;
    return -1;
  }

  static int doubles(Player p) {
    if (count(p, 0) < 10) return 0;
    int total = 1;
    for (int k : POSITIVE) if (count(p, k) >= 10) total++;
    return total;
  }

  private String key(Player p) {
    return prefix + p.id + "/" + d.pick;
  }

  void summary(Player p, float y, float start) {
    float end = start + s.measure(p.en, ViewerType.size(d,30), true);
    if (sheet.shooting) {
      int[] made = scoring(p);
      if (made != null && end < 510) addends(p,y,made);
    } else {
      int alternate = second(p);
      if (alternate >= 0 && end < 585) rings(p, y, sheet.field(alternate));
    }
  }

  private void rings(Player p, float y, float otherX) {
    float t = cue(101, key(p) + "/" + otherX, 1050, true);
    if (t >= 1) return;
    float a = part(t,0,.10f) * (1-part(t,.84f,1));
    int sea = dark ? 0xff5de2bf : 0xff087d68;
    for (int j=0; j<2; j++) {
      float from = j==0 ? sheet.field(0) : otherX;
      float u = part(t,.26f+j*.05f,.61f+j*.05f);
      float cy = y + (j==1 ? 20 : -20) * (1-part(u,.83f,1));
      int color = fade(j==0 ? blue : sea,a);
      arc(from,y,23,-90,360*part(t,.03f+j*.08f,.27f+j*.08f),1.85f,color);
      float x = lerp(from,609+j*19,u), r = 3.6f+10.4f*part(u,.9f,1);
      float sweep = 360*part(t,.23f+j*.06f,.3f+j*.06f);
      arc(x,cy,r,-117,sweep,5.5f,fade(card,a));
      arc(x,cy,r,-117,sweep,3.4f,color);
    }
    float merge = a*part(t,.62f,.74f);
    arc(609,y,14,-65,39,7,fade(card,merge));
    arc(609,y,14,-68,47,3.4f,fade(blue,merge));
    int total = doubles(p);
    String label = total == 2 ? t("两双", "DD") : total == 3 ? t("三双", "TD")
        : total == 4 ? t("四双", "QD") : t("五双", "5×10");
    mid(label, 684, y, 76, 22, fade(ink, merge));
  }

  private void addends(Player p, float y, int[] made) {
    float t = cue(103, key(p) + "/" + count(p,0),1120,true);
    if (t>=1) return;
    for (int k=0;k<3;k++) {
      float enter=part(t,.04f+k*.09f,.24f+k*.09f), out=part(t,.75f+k*.035f,.93f+k*.035f);
      float a=enter*(1-out), x=555+90*k, cy=y+6*(1-enter)-5*out;
      int color=k==0?blue:k==1?(dark?0xff5de2bf:0xff087d68):orange;
      s.box(x-34,cy-19,68,38,9,fade(color,.09f*a));
      s.border(x-34,cy-19,68,38,9,1.2f,fade(color,.4f*a));
      mid(k==0?"2×":k==1?"3×":"1×",x-15,cy,29,16,fade(color,a));
      mid(Integer.toString(made[k]),x+14,cy,34,22,fade(ink,a));
      if (k<2) mid("+",x+45,cy,18,17,fade(muted,a));
    }
  }

  boolean special(Player player, int column, float x, float y) {
    if (game.nba() && column == 11) {
      int n = count(player,11);
      if (n < 0 || n > 6) return false;
      float t = cue(104,key(player)+"/"+n,880,true);
      if (t >= 1) return false;
      // Clear the tick marks before the count moves back to the cell center.
      float a = part(t,.02f,.19f)*(1-part(t,.86f,1));
      float marks = part(t,.15f,.24f)*(1-part(t,.75f,.86f));
      mid(Integer.toString(n),x-38*a,y,45,26,n>=5 && a>.7f ? orange:ink);
      for (int i=0;i<6;i++) {
        float edge=part(t,i*.066f+.15f,i*.066f+.30f);
        float fill=part(t,.22f+i*.07f,.34f+i*.07f);
        float dx=x-16+12*i;
        if(edge>0)s.border(dx-4,y-12*edge,8,24*edge,3,1.4f,fade(muted,marks));
        if(i<n && fill>0)s.box(dx-4,y+12-24*fill,8,24*fill,3,fade(i<4 ? blue:orange,marks));
      }
      return true;
    }
    if (!game.nba() && column==8) {
      int n=count(player,8);
      boolean keeper=ArchiveTools.position(false,player.position)==1;
      if(n<0 || (n==0 && !keeper))return false;
      float t=cue(107,key(player)+"/"+n,914,true);
      if(t>=1)return false;
      float a=part(t,0,.15f)*(1-part(t,.83f,1));
      float close=n==0 ? 0:part(t,.30f,.50f)*(1-part(t,.68f,.85f));
      mid(Integer.toString(n),x-(n>0?44*a:0),y,31,26,ink);
      float center=x+(n>0?9:0)*a;
      for(int sign=-1;sign<=1;sign+=2) {
        float cx=center+sign*(34-12*close);
        float visible = n>0 ? part(t,.18f,.32f)*(1-part(t,.72f,.83f)) : a;
        glove(cx,y+3*close,-sign,fade(blue,visible));
      }
      if(n>0) {
        float k=part(t,.14f,.48f);
        Icon.BALL.draw(s,center,y-20+20*k+3*close,23,fade(blue,k*(1-part(t,.66f,.84f))));
      }
      return true;
    }
    return false;
  }

  private void glove(float x, float y, int dir, int color) {
    int[] h = {9,13,15,12};
    for (int j=0;j<4;j++) {
      float xx=x+dir*(-9+j*4);
      s.line(xx,y-h[j],xx,y-2,3.2f,color);
    }
    s.box(x-10,y-4,16,11,4,color);
    s.line(x+dir*5,y+5,x+dir*10,y-7,4.5f,color);
    s.box(x-8,y+9,14,4,1.8f,color);
  }

  static boolean percent(Painter p, Match game, Player[] pair, int index, float y) {
    int[] left=shots(pair[0],3), right=shots(pair[1],3);
    if(left==null || right==null || left[1]==0 || right[1]==0)return false;
    String key=game.key+"/"+index+"/"+pair[0].id+"/"+pair[1].id;
    float t=p.cue(105,key,1230,true);
    if(t>=1)return false;
    CueInk brush=new CueInk(p);
    float v=part(t,.02f,.35f)*(1-part(t,.68f,1)), u=part(v,.08f,.87f);
    for(int j=0;j<2;j++) {
      int[] stats=j==0?left:right;
      int ink=j==0?p.red:p.blue;
      float x=762+396*j;
      p.mid(pair[j].stats[3],x,y,153,30,fade(p.ink,1-part(v,.03f,.44f)));
      String label=String.format(Locale.ROOT,"%.1f",100d*stats[0]/stats[1]);
      p.mid(label,x-16,y,78,30,fade(ink,part(v,.36f,.9f)));
      int tone=fade(ink,part(v,.05f,.67f));
      x+=34*u;
      float dx=12*(float)Math.cos(-1.02*u),dy=12*(float)Math.sin(-1.02*u);
      p.s.line(x-dx,y-dy,x+dx,y+dy,3.2f,tone);
      for(int a=-1;a<=1;a+=2)brush.arc(x+7*a*u,y+7*a*u,3.3f*u,0,360,2.6f,tone);
    }
    return true;
  }

  // Match totals determine a unique assist only for a single goal by that side.
  void assist() {
    if (game.team(side).score != 1 || d.pick < 0 || sheet.field(1)<0 || sheet.field(0)<0) return;
    int scorer=-1, helper=-1;
    for (int i=0;i<data.players.size();i++) {
      Player p=data.players.get(i);
      int goals=count(p,0), assists=count(p,1);
      if (goals>1 || assists>1) return;
      if (goals==1) {
        if(scorer>=0)return;
        scorer=i;
      }
      if (assists==1) {
        if(helper>=0)return;
        helper=i;
      }
    }
    if (scorer<0 || helper<0 || scorer==helper || scorer/6!=page || helper/6!=page) return;
    int selected=page*BoxScore.PLAYER_ROWS+d.pick;
    if (scorer!=selected && helper!=selected) return;
    float t=cue(106,key(data.players.get(selected)),945,true);
    if (t>=1)return;
    float a=part(t,0,.10f)*(1-part(t,.89f,1));
    float gy=566+68*(scorer%6), ay=566+68*(helper%6);
    float x=sheet.field(0)-16, z=sheet.field(1)-25;
    float u=part(t,.14f,.79f);
    float v=scorer==selected?1-u:u;
    arc(sheet.field(1),ay,19,-90,360*part(t,.02f,.45f),2,fade(blue,a));
    for (int i=1;i<=10;i++) {
      float f=i==10?v:i/10f;
      float px=lerp(x,z,.05f*f+.95f*f*f),py=lerp(gy,ay,f)+14*f*(1-f);
      if(i<10)disc(px,py,2.25f,fade(ink,.58f*a*(1-part(Math.abs(v-f),.32f,.61f))));
      else {
        disc(px,py,12,fade(card,a));
        Icon.BALL.draw(s,px,py,21,fade(red,a));
      }
    }
  }
}
