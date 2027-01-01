package tv.sportdeck;

import static tv.sportdeck.CrestTimeline.Cue.*;
import static tv.sportdeck.League.*;
import static tv.sportdeck.Match.State.*;

import java.util.*;
import org.json.JSONArray;
import tv.sportdeck.CrestTimeline.Cue;
import tv.sportdeck.CrestTimeline.Play;

/** Fixed clock, real crest identities, and the same change-before-replace order as a live board. */
final class CrestTimelineScenarios {
  private static final long NOW = Dates.parse("2026-12-18T20:12Z");
  private int checks;
  private Catalog names;

  private void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
    checks++;
  }

  int run() throws Exception {
    names = TestData.catalog();
    focus();
    teams();
    restrictions();
    scores();
    football();
    privacy();
    finals();
    return checks;
  }

  private Deck board() {
    Deck d = new Deck(new Boards());
    d.catalog = names;
    return d;
  }

  private Match.Team team(League league, String id, int score) {
    String key = (league.basketball() ? "nba." : "soccer.") + id;
    String en = names.get(key, 2, "");
    String logo = league.basketball() ? names.badge(league, id, "") : names.clubBadge(league, id);
    return new Match.Team(
        id, en, names.get(key, 1, ""), en, names.code(league, id, ""), logo, "", 0, score, -1,
        Collections.emptyList(), Collections.emptyMap());
  }

  private Match game(League league, Match.State state, int home, int away, GameInfo context) {
    return new Match(
        league, "991701", NOW, state, "", "", state == PRE ? 0 : 1,
        team(league, league.basketball() ? "13" : "359", home),
        team(league, league.basketball() ? "2" : "382", away),
        "", "", "", "", context);
  }

  private Match game(League league, Match.State state, int home, int away) {
    return game(league, state, home, away, GameInfo.EMPTY);
  }

  private void update(Deck d, Match m, int at) {
    List<Match> slate = Collections.singletonList(m);
    d.moments.change(m.league, slate, NOW + at);
    d.boards.replace(m.league, slate, NOW + at);
  }

  // The painter may visit both slots in one frame. The renderer owns the monotonic playback clock.
  private Play[] frame(Deck d, Match m, int at, boolean focus, Bracket.Tie tie) {
    d.motion.begin(d, NOW + at);
    Play[] pair = new Play[2];
    for (int side = 0; side < 2; side++) {
      Play p = d.motion.crests.game(d, m, side, focus, d.page == Deck.Page.DETAIL, tie);
      if (p != null) {
        check(p.id.equals(m.teamAt(side).id) && p.nba == m.nba(), "Cue follows display-side ID");
        p.phase(at, p.duration(900, 500, false));
      }
      pair[side] = p;
    }
    d.motion.end();
    return pair;
  }

  private Play[] frame(Deck d, Match m, int at, boolean focus) {
    return frame(d, m, at, focus, null);
  }

  private Play[] publish(Deck d, Match m, int at) {
    update(d, m, at);
    return frame(d, m, at, false);
  }

  private void expect(Play[] pair, Cue left, Cue right, String label) {
    Cue first = pair[0] == null ? null : pair[0].cue;
    Cue second = pair[1] == null ? null : pair[1].cue;
    check(first == left && second == right, label + " got " + first + " / " + second);
  }

  private void focus() {
    Deck d = board();
    Match game = game(NBA, LIVE, 78, 76);
    expect(publish(d, game, 0), null, null, "No score from a cold snapshot");
    Play[] first = frame(d, game, 10, true);
    expect(first, FOCUS, FOCUS, "First focus arms both teams");
    check(first[0].wait == 200 && first[1].wait == 300, "200 ms dwell and 100 ms stagger");
    check(first[0].id.equals("2") && first[1].id.equals("13"), "NBA displays away first");
    check(first[0].phase(209, 900) == 0, "No motion while passing the card");
    expect(frame(d, game, 209, false), null, null, "Losing focus before dwell cancels");
    Play[] second = frame(d, game, 300, true);
    expect(second, FOCUS, FOCUS, "Passing the card did not consume its turn");
    check(first[0] != second[0] && second[0].phase(499, 900) == 0, "Fresh dwell on return");
    Play[] running = frame(d, game, 501, true);
    check(running[0] == second[0] && running[1] == second[1], "Redraw retains both clocks");
    check(running[0].phase(501, 900) > 0 && running[1].phase(501, 900) == 0, "Staggered start");
    check(running[0].duration(900, 500, true) <= 550, "Short focus for a small crest");
    frame(d, game, 1500, true);
    expect(frame(d, game, 1501, true), null, null, "Held focus does not loop");
    frame(d, game, 1520, false);
    expect(frame(d, game, 1540, true), null, null, "Same section does not replay on return");
    d.page = Deck.Page.DETAIL;
    Play[] detail = frame(d, game, 1700, true);
    expect(detail, DETAIL, DETAIL, "Detail starts its own presentation");
    check(detail[0].duration(900, 500, false) >= 1200, "Longer detail play");
    d.motion.reset();
    expect(frame(d, game, 1800, true), DETAIL, DETAIL, "Board reset clears pending slots");
  }

  private Play teamFrame(Deck d, Subject club, int at, boolean focus) {
    d.motion.begin(d, NOW + at);
    Play p = d.motion.crests.team(d, club.league, club.team, 2027, focus, false);
    if (p != null) p.phase(at, 900);
    d.motion.end();
    return p;
  }

  private void teams() {
    Deck d = board();
    Subject club = new Subject(PREMIER, team(PREMIER, "359", -1), null);
    d.motion.begin(d, NOW);
    Play pending = d.motion.crests.team(d, PREMIER, club.team, 2027, true, false);
    d.motion.end(); // No phase call until the image is available.
    Play ready = teamFrame(d, club, 1200, true);
    check(ready != null && ready == pending && ready.cue == FOCUS, "Late crest keeps first play");
    check(ready.phase(1399, 900) == 0, "Image loading does not consume the dwell");
    teamFrame(d, club, 1401, true);
    check(teamFrame(d, club, 1450, false) == null, "Blur cancels team motion");
    check(teamFrame(d, club, 1500, true) == null, "Interrupted team play is not restarted");
    d.studio.toggle(club);
    Play star = teamFrame(d, club, 1600, true);
    check(star != null && star.cue == FOLLOW && star.id.equals("359"), "New follow takes priority");
    check(teamFrame(d, club, 1700, true) == star, "One follow cue survives redraw");
    teamFrame(d, club, 2700, true);
    d.studio.toggle(club);
    check(!d.library.has(club) && teamFrame(d, club, 2800, true) == null, "Unfollow stays quiet");
    check(!CrestTimeline.supported(names, PREMIER, club.team, 2025), "Historical table is static");
    check(!CrestTimeline.supported(names, WORLD, club.team, 0), "No club motion on national flags");
    check(CrestTimeline.supported(names, CLUB_WORLD, club.team, 0), "Club World Cup uses clubs");
    check(CrestTimeline.discovery(d, game(PREMIER, LIVE, 1, 0)), "Dated match, no edition");
    check(!CrestTimeline.discovery(d, game(PREMIER, FINAL, 1, 0,
        new GameInfo(2019, "regular-season", 0, -1, -1, "", ""))), "No archival motion");
    d.motion.reset();
    d.motion.begin(d, NOW + 3000);
    check(d.motion.crests.subject(d, PREMIER, club.team, 2027, true, TITLE).cue == TITLE,
        "Only a current championship can raise a trophy");
    check(d.motion.crests.subject(d, PREMIER, club.team, 2025, true, TITLE) == null,
        "Past champions use period art");
    d.motion.end();
    check(!CrestTimeline.supported(names, NBA, club.team, 0), "Sport is part of crest identity");
    Match.Team wrong = Subject.team("382", "Manchester City", "曼城", "MCI", club.team.logo);
    check(!CrestTimeline.supported(names, PREMIER, wrong, 0), "Reject another team's art");
    Match.Team former = new Match.Team("13", "", "", "", "", team(NBA, "13", 0).logo, "",
        0, -1, -1, Collections.emptyList(), Collections.emptyMap(), true);
    check(!CrestTimeline.supported(names, NBA, former, 0), "Former mark sharing the franchise ID");
    check(!CrestTimeline.supported(null, PREMIER, club.team, 0), "Missing catalog falls back");
    Match.Team noArt = Subject.team("359", "Arsenal", "阿森纳", "ARS", "");
    check(!CrestTimeline.supported(names, PREMIER, noArt, 0), "Offline placeholder is static");
  }

  private void restrictions() {
    Match game = game(NBA, LIVE, 10, 12);
    Deck profile = board();
    profile.studio.screen = new Studio.Screen(Studio.View.PERSON);
    profile.motion.crests.followed(new Subject(NBA, game.away, null), true);
    expect(frame(profile, game, 0, false), FOLLOW, null, "Followed from a match preview");
    expect(frame(profile, game, 80, false), FOLLOW, null, "Follow cue survives a redraw");
    for (int mode = 0; mode < 6; mode++) {
      Deck d = board();
      if (mode == 0) d.logoMotion = false;
      if (mode == 1) d.reduceMotion = true;
      if (mode == 2 || mode == 3) d.effects = mode - 1;
      if (mode == 4) d.menu.add("Overlay", () -> {});
      if (mode == 5) d.studio.screen = new Studio.Screen(Studio.View.PLAY);
      update(d, game, 0);
      expect(frame(d, game, 0, true), null, null, "Disabled focus " + mode);
      expect(publish(d, game(NBA, LIVE, 12, 12), 100), null, null, "Disabled score " + mode);
      Subject team = new Subject(NBA, game.home, null);
      d.motion.crests.followed(team, true);
      check(teamFrame(d, team, 200, true) == null, "Disabled follow " + mode);
    }
    GameInfo old = new GameInfo(2016, "regular-season", 0, -1, -1, "", "");
    expect(frame(board(), game(NBA, FINAL, 90, 86, old), 0, true), null, null, "Archive result");
    expect(frame(board(), game(PREMIER, LIVE, 1, 0, old), 0, true), null, null, "Old club season");
    Match duplicate = new Match(
        NBA, game.id, NOW, LIVE, "", "", 1, game.home, game.home, "", "", "");
    expect(frame(board(), duplicate, 0, true), null, null, "Two copies of the same team");
    Match undated = new Match(
        NBA, game.id, 0, FINAL, "", "", 4, game.home, game.away, "", "", "");
    expect(frame(board(), undated, 0, true), null, null, "Unknown season is not a current game");
  }

  private void scores() {
    Deck d = board();
    publish(d, game(NBA, LIVE, 42, 41), 0);
    Match away = game(NBA, LIVE, 42, 44);
    Play[] three = publish(d, away, 1000);
    expect(three, SCORE, null, "Away three-pointer");
    check(three[0].wait == 0 && three[0].duration(900, 800, false) <= 550, "Short NBA response");
    check(frame(d, away, 1070, false)[0] == three[0], "A repeated draw does not restart the score");
    Deck late = board();
    publish(late, game(NBA, LIVE, 42, 41), 0);
    update(late, away, 1000);
    late.motion.begin(late, NOW + 1000);
    check(late.motion.crests.game(late, away, 0, false, false, null) != null, "Pending score");
    late.motion.end();
    expect(frame(late, away, 3000, false), null, null, "Slow image cannot replay an old score");
    expect(publish(d, game(NBA, LIVE, 44, 44), 1200), null, SCORE, "Independent home cooldown");
    expect(publish(d, game(NBA, LIVE, 44, 45), 4799), null, null, "Inside NBA cooldown");
    expect(publish(d, game(NBA, LIVE, 44, 46), 4800), SCORE, null, "NBA cooldown elapsed");
    expect(publish(d, game(NBA, LIVE, 45, 48), 9000), null, null, "Both scores changed");
    expect(publish(d, game(NBA, LIVE, 52, 48), 13000), null, null, "Large jump is ambiguous");
    expect(publish(d, game(NBA, LIVE, 51, 48), 14000), null, null, "Downward correction");
    expect(publish(d, game(NBA, LIVE, 52, 48), 15000), null, null, "Reinstatement after correction");
    expect(publish(d, game(NBA, LIVE, 54, 48), 65000), null, null, "Stale baseline");
    d.moments.failed(NBA);
    expect(publish(d, game(NBA, LIVE, 56, 48), 66000), null, null, "Reconnect only establishes state");
    publish(d, game(NBA, LIVE, 58, 48), 67000);
    d.motion.begin(d, NOW + 67100);
    d.motion.end(); // The card is no longer among the visible records.
    expect(publish(d, game(NBA, LIVE, 60, 48), 72000), null, null, "No off-screen backlog");
    d = board();
    Match baseline = game(NBA, LIVE, 62, 48);
    publish(d, baseline, 1000);
    update(d, game(NBA, LIVE, 64, 48), 500);
    check(d.boards.match(baseline.key) == baseline, "Late callback cannot overwrite the board");
    expect(frame(d, baseline, 1100, false), null, null, "Late data cannot arm score motion");
    Match swapped = new Match(
        NBA, baseline.id, NOW, LIVE, "", "", 1, baseline.away, baseline.home, "", "", "");
    expect(publish(d, swapped, 1500), null, null, "Changed participant order is not a score");
  }

  private void football() {
    Deck d = board();
    publish(d, game(PREMIER, PRE, -1, -1), 0);
    Match start = game(PREMIER, LIVE, 0, 0);
    Play[] kick = publish(d, start, 500);
    expect(kick, START, START, "Kickoff with a visible pre-match baseline");
    check(kick[0].wait < kick[1].wait && d.moments.recent(start, NOW + 500) == null,
        "Staggered kickoff is independent of scoreboard motion");
    Play[] goal = publish(d, game(PREMIER, LIVE, 1, 0), 1800);
    expect(goal, SCORE, null, "Football puts the home scorer first");
    check(goal[0].id.equals("359") && !goal[0].nba, "Correct club badge");
    expect(publish(d, game(PREMIER, LIVE, 2, 0), 2600), null, null, "Football cooldown");
    expect(publish(d, game(PREMIER, LIVE, 3, 0), 3000), SCORE, null, "Next goal after cooldown");
    expect(publish(d, game(PREMIER, LIVE, 3, 2), 5300), null, null, "Two-goal jump stays static");
    expect(publish(d, game(PREMIER, LIVE, 3, 3), 6200), null, SCORE, "Away equalizer");
    expect(publish(d, game(PREMIER, FINAL, 3, 3), 7000), null, null, "No winner in a draw");
    for (int period : new int[] {4, 5}) {
      d = board();
      publish(d, game(CHAMPIONS, LIVE, 1, 1), 0);
      Match shot = new Match(
          CHAMPIONS, start.id, NOW, LIVE, period == 4 ? "STATUS_IN_PENALTIES" : "", "", period,
          team(CHAMPIONS, "359", 2), team(CHAMPIONS, "382", 1), "", "", "");
      expect(publish(d, shot, 1000), null, null, "Shootout indicated by phase or period");
    }
  }

  private void privacy() {
    Match game = game(PREMIER, LIVE, 1, 0);
    for (boolean delayed : new boolean[] {false, true}) {
      Deck d = board();
      publish(d, game(PREMIER, LIVE, 0, 0), 0);
      ViewerPlayback playback = d.library.playback;
      if (delayed) playback.delay = 30;
      else playback.restore(new JSONArray().put(new JSONArray().put(game.key)));
      update(d, game, 500);
      check(delayed ? playback.delayed(game) : playback.protectedScore(game), "Privacy active");
      expect(frame(d, game, 500, true), null, null, "Raw score cannot animate through protection");
      expect(frame(d, new Match(game, delayed), 600, true), null, null, "Masked card stays static");
      expect(publish(d, game(PREMIER, FINAL, 1, 0), 1000), null, null, "No winner spoiler");
    }
  }

  private void finals() {
    Deck d = board();
    publish(d, game(NBA, LIVE, 115, 111), 0);
    Match win = game(NBA, FINAL, 115, 111);
    expect(publish(d, win, 500), null, WIN, "Final without a last-second score");
    frame(d, win, 1500, false);
    expect(publish(d, game(NBA, FINAL, 115, 111), 2000), null, null, "Repeated final");
    for (String stage : new String[] {"west-finals", "nba-finals"}) {
      d = board();
      publish(d, game(NBA, LIVE, 115, 111), 0);
      GameInfo series = new GameInfo(2027, stage, 0, 4, 2, "13", "");
      Match finalGame = game(NBA, FINAL, 115, 111, series);
      Cue result = stage.equals("nba-finals") ? TITLE : ADVANCE;
      expect(publish(d, finalGame, 500), null, result, "Series result " + stage);
      Bracket.Tie tie = new Bracket.Tie("series", finalGame);
      tie.games.add(finalGame);
      tie.finish(false);
      d = board();
      expect(frame(d, finalGame, 0, false, tie), null, null, "No other bracket celebration");
      expect(frame(d, finalGame, 1, true, tie), null, result, "Selected bracket winner");
      tie.incomplete = true;
      expect(frame(d, finalGame, 2, true, tie), null, null, "Incomplete bracket");
    }
    GameInfo aggregate = new GameInfo(2026, "quarterfinals", 2, 2, 3, "382", "");
    Match leg = game(CHAMPIONS, FINAL, 1, 0, aggregate);
    d = board();
    publish(d, game(CHAMPIONS, LIVE, 1, 0), 0);
    expect(publish(d, leg, 500), null, ADVANCE, "Aggregate overrides second-leg score");
    d = board();
    d.library.toggle(new Subject(CHAMPIONS, leg.away, null));
    update(d, leg, 0);
    expect(frame(d, leg, 0, true), null, ADVANCE, "Followed team advances despite losing this leg");
    // A RenderNode can play without the parent board receiving another paint before leaving.
    d.motion.begin(d, NOW + 50);
    Play selected = d.motion.crests.game(d, leg, 1, true, false, null);
    d.motion.end();
    selected.phase(250, 900);
    d.page = Deck.Page.FOLLOWING;
    Play[] revisit = frame(d, leg, 2000, true);
    check(revisit[1] == null || revisit[1].cue == FOCUS, "No second celebration across sections");
    d = board();
    d.library.toggle(new Subject(CHAMPIONS, leg.home, null));
    update(d, leg, 0);
    Play[] eliminated = frame(d, leg, 0, true);
    for (Play p : eliminated)
      check(p == null || p.cue == FOCUS, "Following the eliminated side cannot trigger a win");
  }
}
