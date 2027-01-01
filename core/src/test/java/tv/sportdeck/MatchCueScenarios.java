package tv.sportdeck;

import static tv.sportdeck.Match.*;
import static tv.sportdeck.Studio.*;

import java.util.*;

/** Compare motion and settled frames through the actual shared drawing paths. */
final class MatchCueScenarios {
  private final TestData data;
  private final Deck d;
  private final DesktopSurface canvas;
  private long clock;
  private int checks;
  private final Match nba, soccer;
  private final Detail basketball, football;

  private MatchCueScenarios() throws Exception {
    data = new TestData();
    d = data.deck;
    clock = data.now + 3200;
    data.choose("401910132");
    nba = d.hero();
    data.choose("401884700");
    soccer = d.hero();
    basketball = data.boards.details(nba);
    football = data.boards.details(soccer);
    canvas = new DesktopSurface();
    d.motion.reset();
    frame(p -> {});
  }

  static int run() throws Exception {
    MatchCueScenarios t = new MatchCueScenarios();
    t.courts();
    t.history();
    t.events();
    t.formation();
    t.center();
    return t.checks;
  }

  private void check(boolean ok, String name) {
    if (!ok) throw new AssertionError(name);
    checks++;
  }

  private interface Frame {
    void paint(Painter p);
  }

  private void frame(Frame f) {
    d.motion.begin(d, clock);
    canvas.beginFrame(false);
    canvas.labels.clear();
    Painter p = new DeckPainter(canvas, d, clock);
    canvas.box(0, 0, 1920, 1080, 0, p.bg);
    f.paint(p);
    d.motion.end();
    check(canvas.balanced(), "Unbalanced match clip");
  }

  private long hash(int x, int y, int width, int height) {
    long result = 1;
    for (int i = x; i < x + width; i += 2)
      for (int j = y; j < y + height; j += 2)
        result = 31 * result + canvas.frame.getRGB(i, j);
    return result;
  }

  private void compare(int id, Frame f, int delay, int x, int y, int w, int h) {
    clock += 1150;
    frame(f);
    clock += delay;
    frame(f);
    long active = hash(x, y, w, h);
    clock += 1200;
    frame(f);
    long end = hash(x, y, w, h);
    check(active != end, "No transient pixels in " + id);
    clock += 1100;
    frame(f);
    check(!d.motion.running && end == hash(x, y, w, h), "Repeated or unsettled cue " + id);
  }

  private Detail copy(Detail src) {
    Detail result = new Detail(src.key, clock);
    for (int i = 0; i < 2; i++) {
      result.sides[i].shots.addAll(src.sides[i].shots);
      result.sides[i].stats = new HashMap<>(src.sides[i].stats);
    }
    result.lead.addAll(src.lead);
    return result;
  }

  private Frame court(Detail detail) {
    return p -> {
      DetailPanels view = new DetailPanels(canvas, d, clock, nba, detail);
      view.movingShots();
      view.court(0);
      view.court(1);
    };
  }

  private void courts() {
    d.tab = 1;
    Detail before = copy(basketball);
    for (int i = 0; i < 2; i++) before.sides[i].shots.remove(4);
    frame(court(before));
    Detail after = copy(basketball);
    compare(6, court(after), 154, 280, 510, 1360, 432);
    Detail repeated = copy(basketball);
    frame(court(repeated));
    check(!d.motion.running, "Identical shots must not restart");
    d.choices.period = 2;
    d.choices.shotTitle = "Q2";
    compare(26, court(repeated), 227, 280, 510, 1360, 432);
    d.choices.period = 0;
    d.choices.shotTitle = "";
    d.tab = 0;
    Detail shorter = copy(basketball);
    shorter.lead.subList(shorter.lead.size() - 8, shorter.lead.size()).clear();
    Detail finalLine = copy(basketball);
    Frame old = p -> {
      DetailPanels view = new DetailPanels(canvas, d, clock, nba, shorter);
      view.movingLead();
      view.lead();
    };
    Frame fresh = p -> {
      DetailPanels view = new DetailPanels(canvas, d, clock, nba, finalLine);
      view.movingLead();
      view.lead();
    };
    frame(old);
    compare(7, fresh, 298, 638, 550, 279, 274);
    check(MatchCueState.extension(finalLine, shorter) < 0, "No replay for a shortened chart");
    shorter.lead.set(0, new int[] {111, 1});
    check(MatchCueState.extension(shorter, finalLine) < 0, "No replay over a scoring correction");
    d.leadPeriod = 2;
    compare(27, p -> new LeadPlot(canvas, d, clock).draw(nba, basketball), 176,
        180, 541, 744, 295);
    d.leadPeriod = 0;
    ShotZones zones = new ShotZones(nba, basketball);
    Row row = new Row(Icon.TARGET, "Q", "", "", null);
    for (int k = 1; k <= 2; k++) {
      row.bucket = k;
      compare(63, p -> new ExtraPainter(canvas, d, clock).map(zones, row), 212,
          225, 428, 350, 356);
    }
  }

  private static Team quarter(Team team, int first) {
    return new Team(team.id, team.en, team.zh, team.shortEn, team.abbr, team.logo, team.record,
        team.color, first, 0, Collections.singletonList("" + first), team.stats);
  }

  private Match score(int a) {
    return new Match(nba.league, nba.id, nba.start, State.LIVE, "", "", 1, quarter(nba.home, 9),
        quarter(nba.away, a), nba.venue, nba.background, nba.logo);
  }

  private Frame periods(Match m) {
    return p -> {
      DetailPanels view = new DetailPanels(canvas, d, clock, m, basketball);
      view.movingPoints();
      view.periods();
    };
  }

  private void history() {
    frame(periods(score(7)));
    compare(28, periods(score(9)), 273, 1180, 727, 414, 22);
    check(MatchCueState.changed(score(11).away, score(8).away) < 0, "No line for a correction");
    Detail old = copy(football);
    old.sides[0].stats.put("possessionPct", "45%");
    old.sides[1].stats.put("possessionPct", "55%");
    Detail next = copy(old);
    next.sides[0].stats.put("possessionPct", "54%");
    next.sides[1].stats.put("possessionPct", "46%");
    frame(p -> new DetailPanels(canvas, d, clock, soccer, old).stats());
    compare(8, p -> new DetailPanels(canvas, d, clock, soccer, next).stats(), 253,
        1103, 552, 600, 45);
    for (Match m : new Match[] {nba, soccer}) {
      frame(p -> {});
      compare(m.nba() ? 66 : 69, p -> {
        InsightsPainter rates = new InsightsPainter(canvas, d, clock, m, data.boards.details(m));
        rates.moving();
        rates.rates();
      }, 305, 100, 438, 1700, 351);
    }
    data.choose(nba.id);
    d.input(Deck.Key.OK, clock + 100);
    d.tab = 3;
    d.extra = 2;
    Frame diff = p -> new InsightsPainter(canvas, d, clock, nba, basketball).difference();
    frame(diff);
    d.input(Deck.Key.OK, clock + 200);
    compare(65, diff, 693, 1315, 456, 335, 129);
    d.page = Deck.Page.HOME;
    d.extra = 0;
    d.tab = 0;
  }

  private void events() {
    String[] kinds = {"Yellow Card", "Red Card", "Second Yellow Card", "Substitution",
        "Goal", "Goal - Header", "Shot Blocked", "Penalty - Saved", "Shot On Target",
        "Shot Hit Woodwork", "Shot Off Target", "Own Goal"};
    int[] ids = {11, 11, 12, 13, 31, 31, 32, 32, 33, 35, 67, 68};
    for (int i = 0; i < kinds.length; i++) {
      d.english = (i & 1) == 1;
      d.appearance = (i & 1) + 1;
      String kind = kinds[i];
      Moment event = new Moment("57′", i % 2, kind, "", "case" + i,
          EventNames.scored(kind) || kind.equals("Own Goal"), 1234);
      check(FootballCue.effect(event) == ids[i], "Incorrect event route " + kind);
      Detail test = new Detail(soccer.key, clock);
      test.events.add(event);
      Frame f = p -> new DetailPanels(canvas, d, clock, soccer, test).moments(0);
      compare(ids[i], f, 218, 207, 533, 81, 82);
    }
    d.reduceMotion = true;
    frame(p -> new FootballCue(p).header(soccer, football,
        new Moment("34′", 0, "Red Card", ""), 577, p.red, true));
    check(!d.motion.running, "Reduced motion must not schedule a card");
    d.reduceMotion = false;
    d.english = false;
    d.appearance = 2;
  }

  private void formation() {
    d.tab = 1;
    Frame pitch = p -> new DetailPanels(canvas, d, clock, soccer, football).tactics(false);
    Frame list = p -> new DetailPanels(canvas, d, clock, soccer, football).tactics(true);
    frame(pitch);
    compare(9, list, 303, 108, 539, 1684, 387);
    compare(9, pitch, 318, 108, 539, 1684, 387);
    d.pick = 0;
    d.playerSide = 0;
    frame(pitch);
    d.pick = 3;
    compare(29, pitch, 171, 91, 522, 828, 425);
    d.pick = -1;
    d.tab = 0;
  }

  private void center() throws Exception {
    Studio ui = d.studio;
    Frame draw = p -> new StudioPainter(canvas, d, clock).draw(null);
    ui.match(nba);
    ui.open(View.NBA);
    frame(draw);
    ui.screen.cursor = 1;
    compare(61, draw, 220, 112, 472, 89, 315);
    ui.screen.option = Math.max(4, nba.period) + 2;
    ui.screen.cursor = 0;
    ui.rebuild();
    compare(62, draw, 521, 130, 453, 554, 47);
    ScoreStory story = ScoreStory.create(nba, basketball);
    check(story != null && !story.markers.isEmpty(), "Missing turning points fixture");
    story.turns(d, 1);
    frame(draw);
    ui.selected().select.run();
    compare(64, draw, 233, 784, 138, 1047, 768);
    CenterScenarios samples = new CenterScenarios(data);
    Match ucl = samples.game("ucl", League.CHAMPIONS);
    ui.match(ucl);
    ui.open(View.FOOT);
    ui.screen.option = 1;
    ui.rebuild();
    frame(draw);
    ui.screen.cursor = 1;
    ui.rebuild();
    compare(15, draw, 142, 225, 502, 151, 177);
    check(ui.rows.get(2).value.equals("—"), "Do not disclose an unselected kick");
    Match mls = samples.game("mls", League.MLS);
    ui.match(mls);
    ui.open(View.FOOT);
    ui.screen.cursor = 1;
    frame(draw);
    ui.screen.cursor = 2;
    compare(34, draw, 284, 449, 364, 228, 60);
    data.boards.details(mls).analysis.corners[1][0]++;
    ui.rebuild();
    compare(14, draw, 230, 836, 416, 263, 61);
    boolean mapped = false;
    for (int k = 1; k < ui.rows.size(); k++)
      if (ui.rows.get(k).bucket == 1 && ui.rows.get(k).select != null) {
        ui.screen.cursor = k;
        ui.selected().select.run();
        for (int j = 0; j < ui.rows.size(); j++) {
          if (!data.boards.details(mls).analysis.attempts.contains(ui.rows.get(j).attempt)) continue;
          ui.screen.cursor = j;
          compare(70, draw, 520, 120, 454, 594, 361);
          mapped = true;
          break;
        }
        break;
      }
    check(mapped, "Missing shot with a known location");
    List<Player> players = basketball.sides[0].players;
    for (int j = 0; j < 2; j++) {
      Set<String> ids = new LinkedHashSet<>();
      for (int i = j; i < j + 5; i++) ids.add(players.get(i).id);
      Rotation.Unit unit = new Rotation.Unit(ids, 0);
      unit.net = j == 0 ? 6 : -11;
      unit.millis = 60000;
      basketball.analysis.units.add(unit);
    }
    ui.match(nba);
    ui.open(View.UNITS);
    frame(draw);
    ui.screen.cursor = 1;
    compare(10, draw, 208, 883, 178, 689, 182);
    ui.screen.option = 1;
    ui.rebuild();
    compare(30, draw, 217, 1481, 145, 340, 722);
  }
}
