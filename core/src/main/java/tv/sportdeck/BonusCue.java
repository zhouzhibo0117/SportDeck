package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;
import org.json.JSONObject;

/** A single free throw, confirmed by the player, period, clock and score of the preceding basket. */
final class BonusCue {
  final Analysis.Play shot;
  final boolean made;
  final String event;

  private BonusCue(Analysis.Play play, boolean good, String id) {
    shot=play;
    made=good;
    event=id;
  }

  static BonusCue read(JSONObject row, Analysis.Play shot, int period, int elapsed, int h, int a) {
    if (shot==null || shot.period!=period || shot.elapsed!=elapsed || shot.athlete.isEmpty()
        || shot.points<2 || shot.points>3) return null;
    String description=row.optString("text").toLowerCase(java.util.Locale.US);
    if ((!description.contains("free throw 1 of 1") && !description.contains("free throw 1-of-1"))
        || description.contains("technical") || description.contains("flagrant")
        || !shot.athlete.equals(obj(first(row,"participants"),"athlete").optString("id"))) return null;
    boolean made=row.optBoolean("scoringPlay");
    if (!made && !description.contains("miss")) return null;
    if (h!=shot.home+(made && shot.side==0?1:0) || a!=shot.away+(made && shot.side==1?1:0)) return null;
    return new BonusCue(shot,made,row.optString("id",shot.id));
  }

  static void render(CueInk p, Match m, LiveMoments.Change c, MotionTimeline.Step score) {
    // Require the score change to have been seen on this card. The summary can arrive
    // after the score label fades, even while the game clock is stopped.
    if (score.start == Long.MIN_VALUE) {
      score.layout = null;
      return;
    }
    if (c != null && c.from.live() && c.from.displayScore().equals(score.prior)) score.layout = c;
    if (!(score.layout instanceof LiveMoments.Change)) return;
    LiveMoments.Change gain = (LiveMoments.Change) score.layout;
    if (p.now < gain.at || p.now - gain.at > 8000
        || gain.to.home.score != m.home.score || gain.to.away.score != m.away.score) {
      score.layout = null;
      return;
    }
    Match.Detail info = p.d.boards.details(m);
    if (info == null || DetailPanels.delayed(p.d, m, info, p.now) || !info.analysis.reliable()) return;
    BonusCue b = info.analysis.bonus;
    if (b == null || b.shot.period != m.period
        || m.home.score != b.shot.home + (b.made && b.shot.side == 0 ? 1 : 0)
        || m.away.score != b.shot.away + (b.made && b.shot.side == 1 ? 1 : 0)) return;
    int slot = m.sideAt(b.shot.side);
    // The basket and the extra point may be published together or in separate polls.
    int points = gain.delta(slot);
    if (gain.delta(1 - slot) != 0
        || points != b.shot.points + (b.made ? 1 : 0) && !(b.made && points == 1)) return;
    int left = GameClock.remaining(m.clock, m.period);
    int age = GameClock.end(m.period) - left - b.shot.elapsed;
    if (left < 0 || age < 0 || age > 8000) return;
    float t = p.cue(82, m.key + "/" + b.event, 865, true);
    if (t >= 1) {
      score.layout = null;
      return;
    }
    float u=CueInk.part(t,.12f,.58f);
    float x=960+(m.sideAt(0)==b.shot.side?-1:1)*153;
    float opacity=CueInk.part(t,0,.13f)*(1-CueInk.part(t,.74f,1));
    int hue=CueInk.fade(p.blue,opacity);
    if (u<1) {
      p.mid("+"+b.shot.points,x-23+23*u,540,40,22,hue);
      p.mid(b.made?"+1":"×",x+23-23*u,540,40,22,CueInk.fade(b.made?p.blue:p.muted,opacity*(1-u)));
    } else p.mid("+"+(b.shot.points+(b.made?1:0)),x,540,84,24,hue);
  }
}
