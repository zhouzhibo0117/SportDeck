package tv.sportdeck;

import java.util.*;
import org.json.*;

/** Live changes and Auto Director with deterministic game clocks. */
final class LiveMotionScenarios {
  private int checks;

  private void check(boolean ok, String label) {
    if (!ok) throw new AssertionError(label);
    checks++;
  }

  static Match soccer(TestData data, int score, String id, boolean own) throws Exception {
    JSONObject payload = new JSONObject(new String(TestData.bytes("ger.1"), "UTF-8"));
    JSONObject game = EspnFeed.first(EspnFeed.first(payload, "events"), "competitions");
    JSONObject team = EspnFeed.first(game, "competitors");
    team.put("score", Integer.toString(score));
    JSONArray events = new JSONArray();
    if (!id.isEmpty())
      events.put(
          new JSONObject()
              .put("scoringPlay", true)
              .put("team", team.get("team"))
              .put("id", id)
              .put("type", new JSONObject().put("text", own ? "Own Goal" : "Goal")));
    game.put("details", events);
    JSONArray sides = game.getJSONArray("competitors");
    game.put("competitors", new JSONArray().put(sides.get(1)).put(team));
    return data.feed.parse(League.BUNDESLIGA, payload.toString().getBytes("UTF-8")).get(0);
  }

  static Match phase(Match m, String name, String clock, int period) {
    return new Match(
        m.league, m.id, m.start, Match.State.LIVE, name, clock, period, m.home, m.away, "", "", "");
  }

  private void footballDirector() throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    long t = data.now;
    Match first = soccer(data, 0, "", false);
    Match other =
        new Match(
            first.league,
            "other",
            first.start,
            Match.State.LIVE,
            "STATUS_FIRST_HALF",
            "40′",
            1,
            first.home,
            first.away,
            "",
            "",
            "");
    Match early = phase(first, "STATUS_SECOND_HALF", "79′", 2);
    Match late = phase(first, "STATUS_SECOND_HALF", "90+3′", 2);
    check(!GameClock.close(early), "Before the late window");
    check(
        GameClock.close(phase(first, "STATUS_SECOND_HALF", "80′", 2)),
        "Active second half at 80 minutes");
    check(GameClock.close(late) && GameClock.late(late), "Tied in stoppage time");
    check(
        !GameClock.close(phase(soccer(data, 2, "", false), late.phase, late.clock, 2)),
        "Two goal margin");
    d.setLayout(2, t);
    d.library.smart = true;
    d.pace = 0;
    d.boards.replace(first.league, Arrays.asList(late, other), t);
    d.focusGame(late);
    d.tick(t + 8500);
    check(
        d.hero() == late && d.motion.holding(d, t + 8500),
        "Keep a close finish with another live game");
    d.library.smart = false;
    d.tick(t + 9000);
    check(d.hero() == other, "Manual rotation overrides hold");
    d.library.smart = true;
    for (String name : new String[] {"STATUS_HALFTIME", "STATUS_HALF_TIME"}) {
      t += 15000;
      Match rest = phase(first, name, "45′", 1);
      check(!GameClock.close(phase(first, name, "90′", 2)), "Break with a stale clock");
      check(
          rest.status(true).equals("Halftime") && rest.status(false).equals("中场休息"), "Break label");
      d.moments.resume();
      d.moments.entries.clear();
      d.boards.replace(first.league, Arrays.asList(rest, other), t);
      d.moments.change(first.league, Arrays.asList(rest, other), t);
      d.focusGame(rest);
      d.resetTime(t);
      d.tick(t + 8500);
      check(d.hero() == other, "Switch from halftime to an active half");
      d.moments.change(first.league, Arrays.asList(early, other), t + 9000);
      check(
          d.moments.entries.size() == 1 && d.moments.entries.get(0).en.equals("Play resumed"),
          "Resumption from a break into the second half");
      d.boards.replace(first.league, Arrays.asList(early, other), t + 9000);
      d.moments.change(first.league, Arrays.asList(late, other), t + 10000);
      check(
          d.moments.entries.size() == 2 && d.moments.entries.get(0).en.equals("Close finish"),
          "Notice on entering the late window");
    }
  }

  private void moments(DesktopSurface s) throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    long t = data.now;
    Match a = soccer(data, 0, "", false),
        b = soccer(data, 1, "goal1", false),
        c = soccer(data, 2, "goal1", false);
    check(new LiveMoments.Change(a, b, t).goal() == 0, "Confirmed team after away-first payload");
    check(new LiveMoments.Change(b, c, t).goal() < 0, "Duplicate event");
    check(new LiveMoments.Change(a, soccer(data, 1, "", false), t).goal() < 0, "Score alone");
    check(
        new LiveMoments.Change(a, soccer(data, 1, "own", true), t).goal() < 0,
        "Uncertain scoring team");
    d.moments.change(a.league, Collections.singletonList(a), t);
    d.boards.replace(a.league, Collections.singletonList(a), t);
    check(d.moments.recent(a, t) == null, "Cold board");
    d.moments.change(b.league, Collections.singletonList(b), t + 10);
    LiveMoments.Change change = d.moments.recent(b, t + 10);
    check(change != null && change.goal() == 0, "One live scoring event");
    check(d.moments.recent(b, t + 10 + ScoreMotion.HOLD) == null, "Expired");
    d.boards.replace(b.league, Collections.singletonList(b), t + 10);
    check(
        Refresh.nextPaint(d, t + 10) <= t + 10 + ScoreMotion.HOLD,
        "Transient labels expire even with no later feed");
    d.mode = 2;
    d.library.smart = true;
    Match close =
        new Match(
            b.league,
            b.id,
            b.start,
            Match.State.LIVE,
            "IN_PROGRESS",
            "87′",
            2,
            b.home,
            b.away,
            "",
            "",
            "");
    d.boards.replace(b.league, Collections.singletonList(close), t + 11);
    d.focusGame(close);
    d.resetTime(t);
    check(d.motion.holding(d, t + 1000), "Close match holds director");
    check(MatchAccent.forGame(d, close, t + 1100) == MatchAccent.CLOSE, "Close finish");
    check(
        MatchAccent.forGame(d, new Match(close, false), t + 1200) == MatchAccent.NONE,
        "No special phase under score protection");
    check(
        MatchAccent.forGame(d, new Match(close, true), t + 1200) == MatchAccent.NONE,
        "No special phase before delay fills");
    check(MatchAccent.forGame(d, close, t + 50000) == MatchAccent.NONE, "No stale drama");
    check(
        MatchAccent.forGame(
                d, phase(soccer(data, 2, "", false), "IN_PROGRESS", "102′", 3), t + 1100)
            == MatchAccent.EXTRA,
        "Extra time outside close range");
    check(
        MatchAccent.forGame(d, phase(close, "PENALTIES", "", 5), t + 1000) == MatchAccent.SHOOTOUT,
        "Live shootout");
    check(
        MatchAccent.forGame(d, phase(close, "HALFTIME", "90", 2), t + 1000) == MatchAccent.NONE,
        "No close cue during a break");
    double frozen = d.motion.heldProgress;
    d.tick(t + 20000);
    check(d.current() == close && frozen == d.motion.heldProgress, "Progress remains held");
    d.paused = true;
    check(!d.motion.holding(d, t + 20001), "Manual pause takes priority");
    d.mode = 0;
    d.paused = false;
    d.boards.replace(b.league, Collections.singletonList(b), t + 12);
    d.moments.change(a.league, Collections.singletonList(a), t + 20);
    check(
        d.moments.recent(a, t + 20).delta(0) == -1 && d.moments.recent(a, t + 20).goal() < 0,
        "Correction");
    LiveMoments.Change correction = d.moments.recent(a, t + 20);
    check(
        d.moments.recent(a, t + 2519) == correction && d.moments.recent(a, t + 2520) == null,
        "Correction clock");
    d.moments.failed(a.league);
    d.moments.change(c.league, Collections.singletonList(c), t + 30);
    check(d.moments.recent(c, t + 30) == null, "Reconnect establishes baseline");
    ScoreMotion roll = new ScoreMotion();
    roll.source(null);
    roll.bind(s, a, 347, 155, 550, 0, t);
    roll.source(change);
    roll.bind(s, b, 347, 155, 550, 0, t + 1);
    check(roll.visible(), "Confirmed digit transition");
    roll.draw(s, t + 91, true);
    check(roll.remaining(t + 1151) == 0, "Ordinary score stays brief");
    roll.source(correction);
    roll.bind(s, a, 347, 155, 550, 0, t + 1200);
    check(
        roll.nextFrame(t + 1300, true) == 0
            && roll.nextFrame(t + 1700, true) > 1700
            && roll.nextFrame(t + 1700, false) == 2000
            && roll.nextFrame(t + 3600, true) == 0,
        "Sleep through the steady hold and resume for fade");
    for (boolean en : new boolean[] {true, false}) {
      roll.english = en;
      s.labels.clear();
      roll.draw(s, t + 3200, en);
      check(
          s.labels.contains("-1") && s.labels.contains(en ? "Correction" : "比分更正"),
          "Rollback stays visible at two seconds");
      s.labels.clear();
      roll.draw(s, t + 3700, en);
      check(!s.labels.contains("-1") && roll.remaining(t + 3700) == 0, "Rollback ends");
    }
    roll.source(null);
    roll.bind(s, c, 347, 155, 550, 0, t + 3701);
    check(!roll.visible(), "Suppress changes after failure");
  }

  int run(DesktopSurface s) throws Exception {
    footballDirector();
    moments(s);
    return checks;
  }
}
