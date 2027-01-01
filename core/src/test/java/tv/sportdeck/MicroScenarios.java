package tv.sportdeck;

import java.util.Collections;
import org.json.JSONArray;
import org.json.JSONObject;

/** The desktop suite uses a deterministic clock. No simulated events enter the app. */
final class MicroScenarios {
  private int checks;

  static int run() throws Exception {
    MicroScenarios test = new MicroScenarios();
    test.clocks();
    test.bonus();
    test.bonusFrames();
    test.lifetime();
    for (boolean english : new boolean[] {false, true}) {
      test.board(english, false);
      test.board(english, true);
    }
    return test.checks + MatchCueScenarios.run() + TableCueScenarios.run() + VideoCueScenarios.run();
  }

  private void check(boolean ok, String label) {
    if (!ok) throw new AssertionError(label);
    checks++;
  }

  private void clocks() {
    for (String base : new String[] {"45", "90′", "105'", "120"}) {
      check(ClockCues.added(base + " + 12′") == 12, "Actual added time");
    }
    for (String invalid : new String[] {"HT", "90", "45+", "4+2", "90+0", "90+4+3", "45+112"}) {
      check(ClockCues.added(invalid) == -1, "No guessed added time from " + invalid);
    }
  }

  private void bonus() throws Exception {
    for (int side = 0; side < 2; side++) {
      for (int value = 2; value <= 3; value++) {
        JSONObject athlete = new JSONObject().put("id", "123");
        JSONObject row = new JSONObject().put("id", "event").put("participants",
            new JSONArray().put(new JSONObject().put("athlete", athlete)));
        Analysis.Play shot = new Analysis.Play(new JSONObject(), 3, 1699000, side, 70, 72,
            value, "123", "A", "Field Goal", false);
        int home = 70 + (1 - side), away = 72 + side;
        row.put("text", "A makes free throw 1 of 1").put("scoringPlay", true);
        BonusCue made = BonusCue.read(row, shot, 3, 1699000, home, away);
        check(made != null && made.made && made.shot == shot, "Basket plus one");
        check(BonusCue.read(row, shot, 3, 1699000, 70, 72) == null, "Wait for matching score");
        check(BonusCue.read(row, shot, 2, 1699000, home, away) == null, "Wrong period");
        check(BonusCue.read(row, shot, 3, 1699999, home, away) == null, "Unrelated clock");
        athlete.put("id", "456");
        check(BonusCue.read(row, shot, 3, 1699000, home, away) == null, "Different shooter");
        athlete.put("id", "123");
        for (String other : new String[] {"technical free throw 1 of 1", "free throw 1 of 2",
            "makes three point shot", "flagrant free throw 1 of 1"}) {
          row.put("text", other);
          check(BonusCue.read(row, shot, 3, 1699000, home, away) == null, "Reject " + other);
        }
        row.put("text", "A misses free throw 1-of-1").put("scoringPlay", false);
        BonusCue miss = BonusCue.read(row, shot, 3, 1699000, 70, 72);
        check(miss != null && !miss.made, "Keep original score after miss");
      }
    }
  }

  private static Match.Team team(String id, int score) {
    return new Match.Team(id, id, id, id, id, "", "", 0, score, -1,
        Collections.emptyList(), Collections.emptyMap());
  }

  private static Match game(int home, int away) {
    return new Match(League.NBA, "bonus", 1000, Match.State.LIVE, "", "7:41", 3,
        team("host", home), team("visitor", away), "", "", "");
  }

  private static void publish(Deck d, Match m, long at) {
    d.moments.change(m.league, Collections.singletonList(m), at);
    d.boards.replace(m.league, Collections.singletonList(m), at);
  }

  private boolean bonusFrame(Deck d, DesktopSurface s, Match m, long at) {
    s.labels.clear();
    d.motion.begin(d, at);
    if (m != null) new HeroCues(new DeckPainter(s, d, at), m).nativeDash();
    d.motion.end();
    return s.labels.contains("+1") || s.labels.contains("×") || s.labels.contains("+3");
  }

  private void bonusFrames() throws Exception {
    TestData data = new TestData();
    DesktopSurface s = new DesktopSurface();
    long at = data.now;
    for (boolean made : new boolean[] {true, false}) {
      for (String mode : new String[] {"cold", "live", "return", "delayed", "stale", "expired",
          "correction", "opponent", "reduced", "protected", "late"}) {
        Deck d = new Deck(new Boards());
        d.reduceMotion = mode.equals("reduced");
        Match after = game(70, made ? 73 : 72);
        Match first = mode.equals("cold") ? after : mode.equals("opponent") ? game(68, after.away.score)
            : game(70, mode.equals("correction") ? 74 : 70);
        Match.Detail detail = new Match.Detail(after.key, mode.equals("stale") ? at-65000 : at+100);
        Analysis.Play shot = new Analysis.Play(new JSONObject(), 3, 1699000, 1, 70, 72,
            2, "123", "A", "Field Goal", false);
        JSONObject row = new JSONObject().put("id", "event").put("participants",
            new JSONArray().put(new JSONObject().put("athlete", new JSONObject().put("id", "123"))))
            .put("text", made ? "A makes free throw 1 of 1" : "A misses free throw 1 of 1")
            .put("scoringPlay", made);
        detail.analysis.bonus = BonusCue.read(row, shot, 3, 1699000, 70, after.away.score);
        publish(d, first, at);
        bonusFrame(d, s, first, at);
        if (!mode.equals("cold")) publish(d, after, at+100);
        if (mode.equals("delayed")) d.library.playback.delay = 10;
        if (mode.equals("protected")) after = new Match(after, false);
        boolean later = mode.equals("late") || mode.equals("expired");
        if (!later) d.boards.put(detail);
        bonusFrame(d, s, after, at+100);
        long start = at+100;
        if (later) {
          start += mode.equals("late") ? 2800 : 10000;
          d.boards.put(detail);
          bonusFrame(d, s, after, start);
        } else if (mode.equals("return")) {
          bonusFrame(d, s, null, at+140);
          bonusFrame(d, s, after, start += 90);
        }
        check(bonusFrame(d, s, after, start+150) == (mode.equals("live") || mode.equals("late")),
            "Only a visible scoring change starts a bonus: " + mode + "/" + made);
        check(!bonusFrame(d, s, after, start+1100), "A stopped clock cannot repeat a bonus");
      }
    }
  }

  private void lifetime() throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    MotionTimeline m = d.motion;
    long t = data.now;
    String[] keys = {"a", "b", "b", "b", "b"};
    for (int i = 0; i < keys.length; i++) {
      m.begin(d, t + 100 * i);
      float f = m.cue(43, keys[i], 200, true);
      check(f == (i == 1 ? 0 : i == 2 ? .5f : 1), "Only the changed boundary moves");
      check(m.running == (i == 1 || i == 2), "No idle animation");
      check(m.previousCue(43).equals(i == 1 || i == 2 ? "a" : ""), "Previous visible boundary");
      m.end();
    }
    m.begin(d, t + 600);
    m.end();
    check(m.previousCue(43).isEmpty(), "No off-screen state");
    m.begin(d, t + 700);
    check(m.cue(43, "c", 200, false) == 1, "Cold data on return");
    m.end();
  }

  private void board(boolean en, boolean reduced) throws Exception {
    TestData data = new TestData();
    data.choose("401910132");
    Deck d = data.deck;
    d.english = en;
    d.appearance = en ? 1 : 2;
    d.reduceMotion = reduced;
    DesktopSurface s = new DesktopSurface();
    long time = data.now;
    Match fixture = d.hero();
    for (int step = 0; step < 8; step++) {
      switch (step) {
        case 1: d.favoriteToggle(fixture, time); break;
        case 2: d.options(Deck.Page.HOME_FILTER); break;
        case 3:
        case 4:
          d.home.cursor = step == 3 ? HomeCompetitions.CLEAR : HomeCompetitions.ALL;
          d.home.toggle(time);
          break;
        case 5: d.page = Deck.Page.HOME; d.mode = 1; break;
        case 6: d.page = Deck.Page.DISCOVER; d.discover.enter(time); break;
        case 7: new DatePicker(d, League.NBA, time).days(); d.menu.cursor = 1; break;
      }
      for (int elapsed : new int[] {0, 125, 320, 570, 1190}) {
        s.labels.clear();
        new DeckPainter(s, d, time + elapsed).draw();
        check(s.balanced(), "Balanced clips in view " + step);
        if (reduced || elapsed == 1190) check(!d.motion.running, "No residual cue in view " + step);
        if (!reduced && elapsed == 125 && (step == 3 || step == 4 || step == 7))
          check(d.motion.running, "Batch and calendar should animate " + step);
      }
      time += 1400;
    }
  }
}
