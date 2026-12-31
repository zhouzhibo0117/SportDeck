package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.*;

/** Remote contracts that span a painter, a focus transition and the next content refresh. */
final class VisualUpgradeScenarios {
  private int count;

  private void check(boolean condition, String reason) {
    count++;
    if (!condition) throw new AssertionError(reason);
  }

  private void headerStatus() throws Exception {
    TestData data = new TestData();
    Deck deck = data.deck;
    deck.english = true;
    deck.options(Deck.Page.HOME_FILTER);
    DesktopSurface screen = new DesktopSurface();
    for (int appearance : new int[] {1, 2}) {
      deck.appearance = appearance;
      screen.labels.clear();
      new DeckPainter(screen, deck, data.now + 1000).draw();
      check(
          screen.labels.contains("Just now"),
          "show the whole English sync status beside the clock");
      screen.labels.clear();
      new DeckPainter(screen, deck, data.now + 700000).draw();
      check(
          screen.labels.contains("Updated")
              && screen.labels.contains(Dates.format(data.now, "HH:mm")),
          "keep the last sync time visible");
    }
    screen.g.dispose();
  }

  private void venueBackdrop() throws Exception {
    TestData data = new TestData();
    Match game = data.toronto();
    Deck d = data.deck;
    DesktopSurface s = new DesktopSurface();
    long at = game.start - 7 * 3600000L;
    VenuePhoto view = VenuePhoto.find(game.background);
    check(view != null && game.background.endsWith("/Toronto_Raptors_Court.jpg"),
        "Use the pregame court in Toronto");
    check(!view.matches(new byte[] {1, 2}), "Reject unreviewed replacement bytes");
    // Equal light/dark features on the stands and behind the score must survive the same
    // vertical fade. An opaque patch at centre or a blanket wash fails in either theme.
    BufferedImage photo = new BufferedImage(view.width, view.height, BufferedImage.TYPE_INT_RGB);
    // Project the two fixed screen probes back into the approved source viewport.
    float ratio = view.span / 1920f;
    for (int y = Math.round(270 * ratio); y < Math.round(300 * ratio); y++)
      for (int x = 0; x < Math.round(40 * ratio); x++) {
        photo.setRGB(view.left + Math.round(130 * ratio) + x, view.top + y, -1);
        photo.setRGB(view.left + Math.round(740 * ratio) + x, view.top + y, -1);
      }
    s.supply(game.background, photo);
    for (boolean center : new boolean[] {false, true}) {
      if (center) d.studio.root();
      for (int theme : new int[] {1, 2}) {
        d.appearance = theme;
        d.english = theme == 1;
        s.labels.clear();
        new DeckPainter(s, d, at).draw();
        check(s.labels.contains("08:30"), "Scheduled tipoff survives venue treatment");
        int edge = (s.frame.getRGB(150, 282) & 255) - (s.frame.getRGB(190, 282) & 255);
        int middle = (s.frame.getRGB(760, 282) & 255) - (s.frame.getRGB(795, 282) & 255);
        check(edge > 24, "Stands remain visible after vertical crop: " + edge);
        check(middle > 24 && middle >= edge * .8f, "Preserve court texture: " + middle);
        check(s.balanced(), "Restore venue clipping before drawing the score");
      }
    }
    s.g.dispose();
  }

  int run(DesktopSurface surface) throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    long now = data.now;
    headerStatus();
    venueBackdrop();
    portraitSpacing(false);
    portraitSpacing(true);
    settings(d, now);
    d.mode = 2;
    d.rotatedAt = now;
    d.pause(now + 5000);
    check(
        d.paused && DeckPainter.remaining(d, now + 60000) == d.seconds() - 5,
        "Freeze at the exact second");
    d.pause(now + 60000);
    check(
        DeckPainter.remaining(d, now + 60999) == d.seconds() - 5
            && DeckPainter.remaining(d, now + 61000) == d.seconds() - 6,
        "Countdown resumes at a whole second");
    d.mode = 0;
    d.rotatedAt = now;
    seasons();
    video(now);
    scores(surface, now);
    artwork(surface, now);
    data.choose("401884700");
    Match soccer = d.hero();
    Match.Detail info = d.boards.details(soccer);
    check(!DetailPanels.delayed(d, soccer, info, info.fetched + 59999), "Fresh match stats");
    check(DetailPanels.delayed(d, soccer, info, info.fetched + 60001), "Old stats remain marked");
    d.boards.detailError = soccer.key;
    check(DetailPanels.delayed(d, soccer, info, now), "Summary failure");
    d.boards.detailError = "";
    d.input(OK, now);
    d.input(DOWN, now);
    surface.labels.clear();
    new DeckPainter(surface, d, now).draw();
    check(surface.labels.contains("1 – 0"), "Goal without provider ID, complete tally");
    surface.labels.clear();
    Match changed = match(soccer.home.score + 1, soccer.away.score);
    for (int i = 0; i < (info.events.size() + 4) / 5; i++)
      new DetailPanels(surface, d, now, changed, info).moments(i);
    check(
        !surface.labels.contains("1 – 0") && !surface.labels.contains("2 – 0"),
        "Stale summary cannot invent a goal");
    d.input(RIGHT, now);
    d.input(OK, now);
    check(d.tab == 1 && d.extra == 0 && d.pick >= 0, "Enter the pitch");
    int original = d.pick;
    d.input(RIGHT, now + 1);
    check(
        d.pick != original && d.detailControls.revealAt == now + 161,
        "Move by formation and defer details");
    String selected = info.sides[d.playerSide].starters.get(d.pick).en;
    surface.labels.clear();
    new DeckPainter(surface, d, now + 68).draw();
    check(!surface.labels.contains(selected), "No new title mid-flight");
    surface.labels.clear();
    new DeckPainter(surface, d, now + 162).draw();
    check(surface.labels.contains(selected), "Show full name on dwell");
    d.input(BACK, now);
    d.input(DOWN, now);
    check(d.pick < 0 && d.extra == 1, "Full roster remains reachable");
    d.input(BACK, now);
    data.choose("401910132");
    d.input(OK, now);
    d.input(NEXT, now);
    check(d.tab == 0 && d.leadPeriod == 1, "First quarter");
    d.input(PREV, now);
    check(d.leadPeriod == 0, "Whole game");
    for (int i = 0; i < 48; i++)
      check(d.input(i % 8 < 4 ? RIGHT : LEFT, now + i * 68), "Repeated remote input");
    check(
        d.page == Deck.Page.DETAIL && d.tab == 0 && d.current().id.equals("401910132"),
        "No tab drift");
    d.input(LEFT, now);
    d.input(DOWN, now);
    d.input(DOWN, now);
    d.input(OK, now);
    int row = d.pick;
    check(row >= 0 && d.tab == 4 && !d.shooting, "Select a box-score row");
    for (boolean en : new boolean[] {false, true})
      for (int theme : new int[] {1, 2}) {
        d.english = en;
        d.appearance = theme;
        surface.compact = theme == 1;
        d.input(RIGHT, now);
        surface.labels.clear();
        new DeckPainter(surface, d, now).draw();
        check(
            d.pick == row && d.shooting && surface.labels.contains(en ? "Shooting" : "投篮"),
            "Stable shooting row");
        d.input(LEFT, now);
        check(d.pick == row && !d.shooting, "Stable basic row");
      }
    surface.compact = false;
    d.input(BACK, now);
    d.input(BACK, now);
    check(d.page == Deck.Page.HOME, "Return to selected game");
    return count;
  }

  private void settings(Deck d, long now) {
    HomeCompetitions home = d.home;
    Set<String> subset = new HashSet<>(Arrays.asList(League.NBA.key, League.PREMIER.key));
    for (Set<String> saved : Arrays.asList(subset, null, Collections.<String>emptySet())) {
      home.restore(saved);
      d.options(Deck.Page.HOME_FILTER);
      home.cursor = HomeCompetitions.CLEAR;
      d.input(OK, now);
      check(home.save().isEmpty(), "Clear");
      check(
          home.canUndo(now + 4999) == (saved == null || !saved.isEmpty()),
          "Empty selection has no undo");
      d.input(OK, now + 4999);
      check(Objects.equals(saved, home.save()), "Undo restores the exact set");
      d.input(BACK, now + 5001);
    }
    home.restore(subset);
    home.cursor = HomeCompetitions.CLEAR;
    home.toggle(now);
    home.toggle(now + 5000);
    check(home.save().isEmpty() && !home.canUndo(now + 5000), "Undo expires");
    home.restore(null);
    boolean language = d.english;
    d.input(MENU, now);
    d.input(language ? LEFT : RIGHT, now);
    check(d.col != ViewerOptions.at(d).choice(d), "Focus differs from applied value");
    d.input(BACK, now);
    check(d.english == language && d.page == Deck.Page.HOME, "Back keeps language");
    RuleState rules = new RuleState();
    rules.verified = now - 80000;
    rules.finish(null, false, now);
    check(
        rules.verified == now - 80000
            && rules.checked == now
            && rules.result == RuleState.Result.OFFLINE,
        "Failed check retains last verification");
  }

  private void video(long now) {
    LiveTuning tuning = new LiveTuning(10);
    VideoSelection selection = new VideoSelection(Collections.nCopies(10, "中文高清"));
    tuning.remember(1, "test", now);
    check(
        "Available".equals(selection.status(tuning, 1, 0, false, true, now)),
        "Preflight never claims playback");
    check(
        selection.status(tuning, 1, 0, false, false, now + LiveTuning.TTL).isEmpty(),
        "Expired verification");
    tuning.begin(2);
    check("检查中…".equals(selection.status(tuning, 2, 0, false, false, now)), "Dwell lookup");
    check(selection.status(tuning, 0, 0, true, true, now).startsWith("Paused"), "Paused line");
    check(
        "00:20".equals(VideoSelection.pauseTime(20999))
            && "1:01:02".equals(VideoSelection.pauseTime(3662000)),
        "Elapsed time, no live edge estimate");
    for (int n = 1; n <= 10; n++)
      for (int i = 0; i < n; i++) {
        int start = VideoSelection.firstVisible(i, n);
        check(
            start <= i && i < start + 7 && start <= Math.max(0, n - 7),
            "Keep selection in feed window");
      }
  }

  private Archive.Season season(int year, String league, String count, String value) {
    return new Archive.Season(year, "", "", "", league, new String[] {count, value});
  }

  private void seasons() {
    Archive.Season last = season(2025, "nba", "82", "10");
    check(
        "+3".equals(RecordPainter.delta(season(2026, "nba", "82", "13"), last, 1)),
        "Comparable seasons");
    for (Archive.Season row :
        Arrays.asList(
            season(2027, "nba", "82", "13"),
            season(2026, "nba", "50", "13"),
            season(2026, "other", "82", "13"),
            season(2026, "nba", "82", "–"),
            season(2026, "nba", "82", "NaN")))
      check(
          "–".equals(RecordPainter.delta(row, last, 1)),
          "No comparison for absent or mismatched data");
  }

  private Match.Team team(String id, int points) {
    return new Match.Team(
        id, id, id, id, id, "", "", 0, points, -1, Collections.emptyList(), Collections.emptyMap());
  }

  private Match match(int h, int a) {
    return new Match(
        League.PREMIER,
        "game",
        0,
        Match.State.LIVE,
        "",
        "",
        1,
        team("H", h),
        team("A", a),
        "",
        "",
        "");
  }

  private void scores(DesktopSurface s, long t) {
    ScoreMotion cue = new ScoreMotion();
    cue.bind(s, match(0, 0), 344, 80, 430, -1, t);
    check(!cue.visible(), "No score animation on entry");
    cue.bind(s, match(1, 0), 344, 80, 430, -1, t + 1);
    check(cue.delta[0] == 1 && cue.delta[1] == 0, "Home goal");
    cue.bind(s, match(1, 1), 344, 80, 430, -1, t + 2);
    check(cue.delta[0] == 0 && cue.delta[1] == 1, "Visitor equalizer");
    cue.bind(s, match(1, 0), 344, 80, 430, -1, t + 3);
    s.labels.clear();
    cue.draw(s, t + 50, false);
    check(cue.delta[1] == -1 && s.labels.contains("-1"), "Reduced-motion correction");
    check(cue.remaining(t + ScoreMotion.HOLD + 3) == 1350, "Correction outlives a regular score");
    check(cue.remaining(t + ScoreMotion.CORRECTION + 3) == 0, "Correction expiry");
    cue.bind(s, match(2, 0), 217, 80, 430, -1, t + 88);
    check(!cue.visible(), "Changing page cannot trigger a score cue");
  }

  private void portraitSpacing(boolean offline) throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    DesktopSurface screen = new DesktopSurface();
    Match.Team team = SeasonAwards.team(data.names, League.PREMIER, "364", 2025);
    Match.Player salah =
        new Match.Player("173896", "Mohamed Salah", "Salah", "11", "F", "photo", new String[0]);
    d.directory.open(League.PREMIER, team, salah);
    d.directory.current.careerYear = 2025;
    // An opaque white photograph cannot be the backing for a white night crest.
    BufferedImage white = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
    for (int i = 0; i < 16; i++) white.setRGB(i % 4, i / 4, -1);
    screen.supply("photo", white);
    // Exercise the downloaded crest and the intentional code inside an empty
    // slot independently of the machine's optional screenshot media cache.
    for (String url :
        new String[] {
          team.logo, ClubMarks.forDark(team.id, team.logo), data.names.footballBadge(team.id)
        }) {
      if (offline) screen.unavailable.add(url);
      else screen.supply(url, white);
    }
    for (boolean en : new boolean[] {false, true})
      for (boolean large : new boolean[] {false, true})
        for (int theme : new int[] {1, 2}) {
          d.english = en;
          d.browse.large = large;
          d.appearance = theme;
          new DeckPainter(screen, d, data.now).draw();
          check(
              !screen.portraits.isEmpty() && screen.crests.stream().anyMatch(box -> box.y < 287),
              "Salah and Liverpool");
          for (Rectangle2D crest : screen.crests) {
            if (crest.getY() >= 287) continue;
            check(crest.getMaxY() < 287, "Crest above tabs");
            for (Rectangle2D photo : screen.portraits)
              check(!photo.intersects(crest), "Crest clear of portrait");
            int codes = 0;
            for (int i = 0; i < screen.textBounds.boxes.size(); i++) {
              Rectangle2D text = screen.textBounds.boxes.get(i);
              if (offline
                  && team.abbr.equals(screen.textBounds.text.get(i))
                  && crest.contains(text)) codes++;
              else check(!text.intersects(crest), "Crest clear of player and team text");
            }
            check(codes == (offline ? 1 : 0), "Team code fits inside missing crest only");
          }
        }
    screen.g.dispose();
  }

  private void artwork(DesktopSurface s, long now) {
    Artwork full = Artwork.backdrop(120, 120, (x, y) -> -1);
    Artwork slim = Artwork.backdrop(60, 160, (x, y) -> 0xff000000);
    check(full.light > .98f && slim.light < .01f, "Backdrop luminance");
    MapMotion motion = new MapMotion();
    motion.move(new MapMotion.Pose(1, 1, 15), now, false);
    motion.move(new MapMotion.Pose(40, 10, 16), now + 10, true);
    MapMotion.Pose held = motion.sample(now + 85);
    motion.freeze(now + 85);
    check(
        !motion.moving(now + 100) && held.same(motion.sample(now + 170)),
        "Map freezes at its visible point");
    MapMotion.Pose city = new MapMotion.Pose(3, 10, 28);
    motion.move(city, now + 200, true);
    check(
        motion.sample(now + 200).same(held) && motion.sample(now + 600).same(city),
        "Pan to final destination");
    for (boolean en : new boolean[] {false, true})
      for (League league : League.ALL) {
        String tile = league.tile(en);
        check(
            !tile.isEmpty() && !tile.contains("…") && s.measure(tile, 20, true) <= 109,
            "Narrow tile: " + tile);
      }
  }
}
