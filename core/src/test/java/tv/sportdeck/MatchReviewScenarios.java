package tv.sportdeck;

import java.util.HashSet;
import java.util.Set;
import org.json.JSONObject;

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
        scoreTimes(t, surface, nba);
        scores(t, surface, nba);
      }
    }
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
    draw(t, surface);
    t.deck.input(Deck.Key.BACK, t.now);
    check(ui.rows.size() == story.markers.size(), "Back returns to the turning points");
    ui.close();
    ui.match(game);
    ui.open(Studio.View.NBA);
    draw(t, surface);
    check(grouped(ui, 1) && !grouped(ui, 2), "newest-first log shares scoring labels");
    Set<String> previewStyles = new HashSet<>();
    for (int i = 0; i < 3; i++) {
      Studio.Row row = ui.rows.get(i);
      ClockSurface preview = new ClockSurface(surface, MatchVisuals.playTime(game, row.play));
      new PlayPanel(preview, t.deck, t.now).play(game, row);
      check(preview.matches == 1 && preview.y == 416, "steady preview clock through both free throws");
      previewStyles.add(preview.type);
    }
    check(previewStyles.size() == 1, "one preview clock style for single and repeated times");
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

  private void scoreTimes(TestData t, DesktopSurface surface, Match game) throws Exception {
    Studio ui = t.deck.studio;
    ui.close();
    ui.match(game);
    ui.open(Studio.View.NBA);
    Set<String> styles = new HashSet<>();
    for (String clock : new String[] {"Q1 10:45", "Q4 33.1", "OT60 04:59.999"}) {
      ui.rows.clear();
      Analysis.Play prior = null;
      for (int i = 0; i < 6; i++) {
        int period = clock.startsWith("OT") ? 64 : clock.startsWith("Q4") ? 4 : 1;
        JSONObject source = new JSONObject().put("clock",
            new JSONObject().put("displayValue", clock.substring(clock.indexOf(' ') + 1)));
        Analysis.Play play = new Analysis.Play(source, period, 75, Math.min(1, i / 2),
            Math.min(2, i + 1), i < 4 ? Math.max(0, i - 1) : i - 3, i == 4 ? 0 : 1, "",
            i < 2 ? "" : "Shai Gilgeous-Alexander", i == 4 ? "Correction" : "Free Throw", false);
        ui.row(Icon.PULSE, "", "", "", null);
        MatchVisuals.score(ui, game, play, prior, MatchVisuals.playTime(game, play), false);
        prior = play;
      }
      ClockSurface probe = new ClockSurface(surface, clock);
      Painter p = new StudioPainter(probe, t.deck, t.now);
      for (int i = 0; i < 6; i++) {
        boolean continuation = i == 1 || i == 3;
        check(grouped(ui, i) == continuation, "corrections split named and unnamed scoring groups");
        float x = 784, y = 148 + i * 113, h = 99;
        probe.matches = probe.badges = 0;
        ui.rows.get(i).visual.draw(p, x, y, 1046, h, i == 1 || i == 2);
        check(probe.matches == 1 && probe.y == y + h / 2 && probe.x > x + 93 && probe.x < x + 320,
            "expected full clock " + clock + " at row centre on row " + i);
        styles.add(probe.x + "/" + probe.type);
        check(styles.size() == 1, "clock x, alignment, size, weight and colour stay uniform");
        check(probe.badges == (continuation ? 0 : 1), "only the first score repeats the team badge");
      }
      check(probe.corrections == 1, "one localized adjustment, separate from the points column");
    }
  }

  /** Observe final labels after text fitting, using the platform's own font measurements. */
  private static final class ClockSurface implements Surface {
    final Surface metrics;
    final String clock;
    String type;
    float x, y;
    int matches, badges, corrections;

    ClockSurface(Surface metrics, String clock) {
      this.metrics = metrics;
      this.clock = clock;
    }

    public void label(String text, float x, float y, float size, boolean bold, int align, int color) {
      if (text.equals("+0")) throw new AssertionError("correction looks like a score");
      if (text.equals("Correction") || text.equals("比分调整")) corrections++;
      if (!text.equals(clock)) return;
      matches++;
      this.x = x;
      this.y = y;
      type = size + "/" + bold + "/" + align + "/" + color;
    }

    public float measure(String text, float size, boolean bold) { return metrics.measure(text, size, bold); }
    public boolean image(String url, float x, float y, float w, float h, ImageFit fit) {
      badges++;
      return true;
    }
    public void polygon(float[] xy, int color) {}
    public void box(float x, float y, float w, float h, float r, int color) {}
    public void border(float x, float y, float w, float h, float r, float t, int color) {}
    public void line(float x, float y, float a, float b, float size, int color) {}
    public void vector(VectorPath path, float x, float y, float edge, float stroke, int c, float angle) {}
    public void gradient(float x, float y, float w, float h, boolean horizontal, int[] colors, float[] stops) {}
  }
}
