package tv.sportdeck;

import java.util.HashSet;
import java.util.Set;

/** Shared presentation of attempts and scoring plays in both directions of the event log. */
final class MatchReviewScenarios {
  private int checks;

  private void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
    checks++;
  }

  int run(DesktopSurface surface) throws Exception {
    TestData t = new TestData();
    Match football = new CenterScenarios(t).game("mls", League.MLS);
    t.choose("401910132");
    Match nba = t.deck.hero();
    for (int theme : new int[] {1, 2}) {
      t.deck.appearance = theme;
      t.deck.reduceMotion = theme == 2;
      t.deck.browse.large = theme == 1;
      for (boolean en : new boolean[] {true, false}) {
        t.deck.english = en;
        zones(t, surface, nba);
        zones(t, surface, football);
        attempts(t, surface, football);
      }
    }
    scores(t, surface, nba);
    return checks;
  }

  private void draw(TestData t, DesktopSurface surface) {
    new DeckPainter(surface, t.deck, t.now).draw();
    surface.textBounds.check(140, 955);
    check(surface.focusCount == 1 && surface.balanced(), "one focused match row");
  }

  private void zones(TestData t, DesktopSurface surface, Match game) {
    Studio ui = t.deck.studio;
    ui.close();
    ShotZones zones = new ShotZones(game, t.boards.details(game));
    MatchExtras.open(t.deck, zones, 0);
    check(CenterRows.hasHeader(ui), "location table keeps a single header");
    for (int row : new int[] {0, ui.rows.size() - 1}) {
      ui.screen.cursor = row;
      draw(t, surface);
      Set<Integer> columns = new HashSet<>();
      for (DesktopSurface.Rect box : surface.crests) {
        if (box.getCenterX() < 784) continue;
        check(box.getCenterY() < 206, "no repeated team mark within location rows");
        columns.add(Math.round((float) box.getCenterX()));
      }
      check(columns.size() == 2, "one visible badge position per team");
      String note = ui.selected().note;
      for (int slot = 0; slot < 2; slot++) {
        Match.Team team = game.teamAt(slot);
        check(note.contains(row == 0 ? team.scoreLabel(t.deck.english) : team.name(t.deck.english)),
            "both sides remain available to the screen reader");
      }
    }
  }

  private void attempts(TestData t, DesktopSurface surface, Match game) {
    Studio ui = t.deck.studio;
    ui.close();
    ui.match(game);
    ui.open(Studio.View.FOOT);
    ui.screen.interval = 15;
    ui.rebuild();
    draw(t, surface);
    Painter p = new StudioPainter(surface, t.deck, t.now);
    Set<Integer> palette = new HashSet<>();
    for (String type : new String[] {
        "Shot On Target", "Shot Off Target", "Shot Blocked", "Shot Hit Woodwork", "Goal"}) {
      check(palette.add(EventNames.tint(p, type)), "distinct shot outcome " + type);
    }
    check(EventNames.mark("Shot Off Target") != EventNames.mark("Shot On Target"),
        "off/on target differ without colour");
    check(EventNames.scored("Goal - Header") && EventNames.scored("Penalty - Scored")
        && !EventNames.scored("Penalty - Missed"), "goal rings include different kinds of finish");
    check(ui.rows.size() == 4 && ui.rows.get(0).icon == Icon.PASS && ui.rows.get(1).icon == Icon.TARGET,
        "75–80 minute sample contains distinct outcomes");
  }

  private void scores(TestData t, DesktopSurface surface, Match game) {
    Studio ui = t.deck.studio;
    ui.close();
    ScoreStory story = ScoreStory.create(game, t.boards.details(game));
    story.turns(t.deck, 1);
    ui.selected().select.run();
    check(ui.rows.size() == story.plays.size(), "no event removed by grouping");
    check(grouped(ui, 3) && grouped(ui, 4) && grouped(ui, 5) && !grouped(ui, 6),
        "same-side group ends at change of possession on scoring log");
    int page = ui.pageSize();
    for (int i = 0; i < ui.rows.size(); i += page)
      check(!grouped(ui, i), "first visible score always identifies the team");
    ui.screen.cursor = 4;
    draw(t, surface);
    Analysis.Play first = ui.selected().play;
    t.deck.input(Deck.Key.DOWN, t.now);
    check(ui.selected().play != first && ui.selected().play.elapsed == first.elapsed,
        "individual same-clock free throws are accessible");
    ui.close();
    ui.match(game);
    ui.open(Studio.View.NBA);
    draw(t, surface);
    check(grouped(ui, 1) && !grouped(ui, 2), "newest-first log shares scoring labels");
    ui.screen.option = 1;
    ui.rebuild();
    for (int i = 1; i < ui.rows.size(); i++) {
      if (!grouped(ui, i)) continue;
      Analysis.Play prior = ui.rows.get(i - 1).play, current = ui.rows.get(i).play;
      check(prior.period == current.period && prior.side == current.side
          && story.plays.indexOf(prior) == story.plays.indexOf(current) + 1,
          "do not group across a filtered-out scoring play or a period boundary");
    }
  }

  private boolean grouped(Studio ui, int i) {
    SemanticRow row = ui.rows.get(i).visual;
    return row instanceof MatchVisuals.ScoreRow && ((MatchVisuals.ScoreRow) row).continuation;
  }
}
