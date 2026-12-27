package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;
import org.json.*;

final class MatchExtrasScenarios {
  private int checks;

  private void check(boolean ok, String reason) {
    if (!ok) throw new AssertionError("Match extras " + reason);
    checks++;
  }

  private void press(Deck d, Deck.Key... keys) {
    for (Deck.Key key : keys) check(d.input(key, System.currentTimeMillis()), "lost input " + key);
  }

  private void plot(DesktopSurface canvas) throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    t.choose("401910132");
    press(d, OK);
    Match m = d.current();
    Match.Detail v = d.boards.details(m);
    check(v.analysis.complete, "fixture complete");
    check(!MatchExtras.headline(d, m, v).isEmpty(), "scoring record opens from detail");
    press(d, OK, OK);
    check(d.studio.screen != null && d.studio.selected().play != null, "lead graph");
    press(d, RIGHT);
    Analysis.Play chosen = d.studio.selected().play;
    press(d, OK);
    check(chosen == d.studio.selected().play, "linked score");
    press(d, BACK);
    check(chosen == d.studio.selected().play, "return to turning point");
    for (boolean en : new boolean[] {true, false})
      for (int theme : new int[] {1, 2}) {
        d.english = en;
        d.appearance = theme;
        d.reduceMotion = en;
        new DeckPainter(canvas, d, t.now).draw();
        check(canvas.focusCount == 1 && canvas.balanced(), "plot focus");
        canvas.textBounds.check(145, 955);
      }
    press(d, BACK, BACK);
    check(!d.detailControls.periods && d.page == Deck.Page.DETAIL, "periods restore");
    check(MatchExtras.headline(d, m, new Match.Detail(m.key, t.now)).isEmpty(), "no records");
  }

  static Match.Team team(String id, int score) {
    return new Match.Team(
        id,
        "Team " + id,
        "球队 " + id,
        "Team " + id,
        "T" + id,
        "",
        "",
        0xff6289be,
        score,
        -1,
        Collections.emptyList(),
        Collections.emptyMap());
  }

  static Match game(
      League league,
      String id,
      Match.State state,
      long day,
      Match.Team home,
      Match.Team away,
      GameInfo context) {
    return new Match(
        league,
        id,
        day,
        state,
        "",
        league.basketball() ? "2:00" : "82′",
        league.basketball() ? 5 : 2,
        home,
        away,
        "",
        "",
        "",
        "",
        context);
  }

  private void play(
      Match.Detail detail, int period, String clock, int home, int away, int side, int points)
      throws Exception {
    JSONObject row = new JSONObject().put("clock", new JSONObject().put("displayValue", clock));
    int time = GameClock.end(period) - GameClock.remaining(clock, period);
    detail.analysis.plays.add(
        new Analysis.Play(
            row,
            period,
            time,
            side,
            home,
            away,
            points,
            "9",
            "Player with an unusually long Latin name",
            "Made",
            false));
    detail.analysis.duration = GameClock.end(period);
  }

  private void overtime() throws Exception {
    Match m =
        game(League.NBA, "112", Match.State.LIVE, 1, team("1", 4), team("2", 5), GameInfo.EMPTY);
    Match.Detail detail = new Match.Detail(m.key, 1);
    play(detail, 4, "1:00", 2, 0, 0, 2);
    play(detail, 4, "0:30", 2, 2, 1, 2);
    play(detail, 5, "4:30", 2, 5, 1, 3);
    play(detail, 5, "3:05", 4, 5, 0, 2);
    ScoreStory story = ScoreStory.create(m, detail);
    check(story != null && story.headline(true).contains("T2 3–2 T1"), "recent away-first score");
    Deck d = new Deck(new Boards());
    story.records(d);
    check(d.studio.rows.size() == 2 && d.studio.selected().play.period == 5, "linked OT scores");
    press(d, BACK);
    story.turns(d, 5);
    check(d.studio.selected().play.period == 5, "OT marker");
    press(d, LEFT);
    check(d.studio.selected().name.contains("追平"), "period tie before OT");
    press(d, RIGHT, OK, BACK);
    check(d.studio.selected().play.period == 5, "OT restored");
    play(detail, 5, "1:30", 5, 5, 0, 1);
    check(ScoreStory.create(m, detail) == null, "reject play ahead of scoreboard");
    Match mismatch =
        game(League.NBA, "112", Match.State.FINAL, 1, team("1", 6), team("2", 5), GameInfo.EMPTY);
    check(ScoreStory.create(mismatch, detail) == null, "mismatched final");
    play(detail, 5, "1:40", 6, 5, 0, 1);
    check(ScoreStory.create(mismatch, detail) == null, "reject regressing clock");
  }

  private JSONObject incident(String type, String time, String... ids) throws Exception {
    JSONArray players = new JSONArray();
    for (String id : ids)
      players.put(new JSONObject().put("athlete", new JSONObject().put("id", id)));
    return new JSONObject()
        .put("team", new JSONObject().put("id", "132"))
        .put("type", new JSONObject().put("text", type))
        .put("participants", players)
        .put(
            "clock",
            new JSONObject().put("displayValue", time).put("value", GameClock.minute(time) * 60));
  }

  private void field(DesktopSurface canvas) throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    t.choose("401884700");
    Match m = d.hero();
    check(d.boards.details(m).sides[0].field == null, "no invented changes");
    JSONObject data = new JSONObject(new String(TestData.bytes("detail-401884700"), "UTF-8"));
    JSONArray squad = EspnFeed.first(data, "rosters").getJSONArray("roster");
    squad.getJSONObject(1).put("subbedOut", true);
    squad.put(
        new JSONObject()
            .put("starter", false)
            .put("subbedIn", true)
            .put("athlete", new JSONObject().put("id", "10101").put("displayName", "Replacement")));
    squad
        .getJSONObject(9)
        .getJSONArray("stats")
        .put(new JSONObject().put("name", "minutesPlayed").put("displayValue", "41"));
    for (JSONObject stat :
        EspnFeed.list(EspnFeed.first(data.getJSONObject("boxscore"), "teams"), "statistics"))
      if ("redCards".equals(stat.optString("name"))) stat.put("displayValue", "1");
    JSONArray events = data.getJSONArray("keyEvents");
    events.put(incident("Red Card", "37'", "222793"));
    events.put(incident("Substitution", "18'", "10101", "157688"));
    Match.Detail detail =
        new SummaryParser(t.names).parse(m, data.toString().getBytes("UTF-8"), t.now);
    t.boards.put(detail);
    FieldList field = detail.sides[0].field;
    check(field != null && field.at.size() == 3, "validated milestones");
    check(
        field.at.floorEntry(1700).getValue().size() == 11
            && field.at.floorEntry(3700).getValue().size() == 10,
        "dismissal removed");
    Set<String> active = new HashSet<>();
    for (Match.Player p : field.at.lastEntry().getValue()) active.add(p.id);
    check(
        !active.contains("157688") && !active.contains("222793") && active.contains("10101"),
        "substitutions joined by ID");
    check(FieldList.mark("45'+3'") < FieldList.mark("46′"), "added time order");
    press(d, OK, RIGHT, OK);
    d.pick = 9;
    d.detailControls.savePlayer();
    for (boolean en : new boolean[] {true, false}) {
      d.english = en;
      canvas.labels.clear();
      new DeckPainter(canvas, d, System.currentTimeMillis() + 1000).draw();
      check(
          canvas.labels.contains("Luis Díaz")
              && canvas.labels.stream()
                  .anyMatch(x -> x.contains("41") && x.contains(en ? "Goal" : "进球")),
          "shirt presents minutes and goal after dwell " + canvas.labels);
      canvas.textBounds.check(445, 538);
    }
    press(d, OK);
    check(d.directory.current.athlete.id.equals("257390"), "open player from shirt");
    press(d, BACK);
    check(d.pick == 9 && d.playerSide == 0, "restore shirt");
    press(d, BACK, DOWN, DOWN);
    check(d.studio.screen.extra instanceof FieldView, "pitch to minutes");
    int rows = d.studio.rows.size();
    press(d, OK);
    d.menu.choose(17);
    check(d.studio.rows.size() == rows + 1 && d.studio.caption.contains("17′"), "17th minute");
    press(d, RIGHT);
    check(d.studio.caption.contains("18′"), "step one minute");
    press(d, BACK);
    events.getJSONObject(2).getJSONObject("clock").remove("displayValue");
    Match.Detail invalid =
        new SummaryParser(t.names).parse(m, data.toString().getBytes("UTF-8"), t.now);
    check(invalid.sides[0].field == null, "missing substitution time");
  }

  private void zones(DesktopSurface canvas) throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    t.choose("401910132");
    press(d, OK, RIGHT, DOWN);
    ShotZones map = (ShotZones) d.studio.screen.extra;
    for (int i = 0; i < 2; i++) {
      int mapped = 0, made = 0;
      for (Match.Shot shot : t.boards.details(d.current()).sides[i].shots)
        if (shot.visible()) {
          mapped++;
          if (shot.made) made++;
        }
      check(
          Arrays.stream(map.shots[i]).sum() == mapped && Arrays.stream(map.made[i]).sum() == made,
          "NBA zones partition all displayed attempts");
    }
    press(d, DOWN, DOWN);
    for (boolean en : new boolean[] {true, false}) {
      d.english = en;
      new DeckPainter(canvas, d, t.now).draw();
      canvas.textBounds.check(145, 955);
      check(canvas.focusCount == 1 && d.studio.selected().bucket == 2, "zone focus");
    }
    press(d, BACK);
    check(d.tab == 1, "shot chart restore");
    Match m = new CenterScenarios(t).game("mls", League.MLS);
    Match.Detail v = t.boards.details(m);
    ShotZones pitch = new ShotZones(m, v);
    check(pitch.dots.size() == v.analysis.attempts.size(), "football mapped attempts");
    check(
        pitch.dots.size() + pitch.missing[0] + pitch.missing[1] == v.analysis.recorded.size(),
        "football sample count");
    Match.Detail empty = new Match.Detail(m.key, t.now);
    empty.sides[0].stats = Collections.singletonMap("totalShots", "0");
    empty.sides[1].stats = Collections.singletonMap("totalShots", "4");
    ShotZones blank = new ShotZones(m, empty);
    check(
        blank.stat(0, 0, true).equals("0 shots")
            && blank.stat(1, 0, true).equals("Unmapped")
            && blank.missing[1] == 4,
        "zero vs unmapped");
  }

  private void qualification() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    d.english = true;
    CenterScenarios source = new CenterScenarios(t);
    Match pens = source.game("ucl", League.CHAMPIONS);
    Qualification q = Qualification.forGame(d, pens);
    check(q.winner.equals(pens.home.id) && q.score.contains("4–3"), "deciding shootout");
    Match nba = source.game("playoffs", League.NBA);
    q = Qualification.forGame(d, nba);
    check(q.line().contains("Series 3–2") && q.line().contains("match point"), "NBA away first");
    Match oldNba =
        game(
            League.NBA,
            "19",
            Match.State.LIVE,
            1,
            team("1", 4),
            team("2", 5),
            new GameInfo(1999, "east-first-round", 0, 2, 2, "", ""));
    check(Qualification.forGame(d, oldNba).outlook.contains("Both"), "historical best of five");
    for (int year : new int[] {2020, 2021, 0}) {
      Match first =
          game(
              League.CHAMPIONS,
              "100",
              Match.State.FINAL,
              1,
              team("1", 2),
              team("2", 1),
              new GameInfo(year, "semifinals", 1, -1, -1, "", ""));
      Match leg =
          game(
              League.CHAMPIONS,
              "101",
              Match.State.LIVE,
              2,
              team("2", 1),
              team("1", 0),
              new GameInfo(year, "semifinals", 2, -1, -1, "", ""));
      d = new Deck(new Boards());
      d.english = true;
      d.boards.replace(League.CHAMPIONS, Arrays.asList(leg, first), 123);
      q = Qualification.forGame(d, leg);
      check(q.score.equals("Aggregate 2–2"), "reversed hosts");
      check(
          year == 2020
              ? q.outlook.contains("T2") && q.outlook.contains("Away goals")
              : year == 2021 ? q.outlook.contains("extra time") : q.outlook.isEmpty(),
          "rule by edition");
      check(q.winner.isEmpty(), "projected winner is not confirmed");
      check(
          !Qualification.forGame(d, first).line().contains("Aggregate"),
          "first leg stays separate");
    }
  }

  int run(DesktopSurface canvas) throws Exception {
    plot(canvas);
    overtime();
    field(canvas);
    zones(canvas);
    qualification();
    return checks + new InterestScenarios().run(canvas);
  }
}
