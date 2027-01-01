package tv.sportdeck;

import java.util.*;

/** Geometry and lifecycle checks for the same day, strip and loading painters used on TV. */
final class ReviewPolishScenarios implements Surface {
  private final List<String> text = new ArrayList<>();
  private final List<Float> xs = new ArrayList<>(), ys = new ArrayList<>();
  private final List<Float> spins = new ArrayList<>();
  private final List<String> urls = new ArrayList<>();
  private final LivePulse layer = new LivePulse();
  private int checks;

  private void check(boolean valid, String name) {
    if (!valid) throw new AssertionError(name);
    checks++;
  }

  int run(PlaybackScenarios fixture) {
    Match[] games = new Match[101];
    for (int i = 0; i < games.length; ++i) games[i] = fixture.match("91" + i, 52, 51);
    Deck d = fixture.board(games);
    for (int theme = 1; theme <= 2; theme++) {
      d.appearance = theme;
      for (boolean english : new boolean[] {false, true}) {
        d.english = english;
        d.browse.large = theme == 2;
        Painter painter = new DeckPainter(this, d, fixture.at);
        DatePicker pop = new DatePicker(d, null, games[0].start);
        pop.days();
        MenuLayout bounds = new MenuLayout(d.menu);
        boolean capped = false;
        for (int i = 1; i < d.menu.items.size(); i++) {
          text.clear();
          xs.clear();
          ys.clear();
          int x = bounds.x(i), y = bounds.y(i);
          d.menu.items.get(i).visual.draw(painter, x, y, bounds.width, bounds.height, i % 2 == 0);
          check(
              text.get(0).equals(Integer.toString(i))
                  && xs.get(0) == x + bounds.width * .5f
                  && ys.get(0) == y + bounds.height * .5f,
              "Fixed day centre");
          if (text.size() > 1) {
            check(xs.get(1) > xs.get(0) + 30 && ys.get(1) < ys.get(0), "Badge in upper right");
            capped |= text.get(1).equals("99+") && d.menu.items.get(i).label.contains("101");
          }
        }
        check(capped, "Capped day count preserves exact spoken total");
        d.menu.close();
        d.effects = 0;
        d.reduceMotion = false;
        layer.begin();
        painter.empty(Icon.LOADING, "Reading", "", 960, 540, 900);
        check(layer.count() == 1, "Only the ring moves");
        spins.clear();
        layer.draw(this, 0);
        layer.draw(this, LivePulse.SPIN_MS / 4);
        check(spins.equals(Arrays.asList(0f, 90f)), "Quarter-turn in a quarter period");
        layer.begin();
        painter.empty(Icon.WARNING, "Retry", "", 960, 540, 900);
        check(layer.count() == 0, "Failure replaces pending state");
        d.reduceMotion = true;
        spins.clear();
        painter.empty(Icon.LOADING, "Reading", "", 960, 540, 900);
        check(
            layer.count() == 0 && spins.equals(Collections.singletonList(0f)), "Static busy state");
        d.mode = 2;
        text.clear();
        new DeckPainter(this, d, fixture.at).draw();
        for (String v : text)
          if (v.startsWith("Every ") || v.contains("秒切换"))
            throw new AssertionError("Redundant rotation interval");
        Match raw = games[0];
        String url = "https://a.espncdn.com/i/teamlogos/leagues/500/nba.png";
        Match withArt =
            new Match(
                raw.league,
                raw.id,
                raw.start,
                raw.state,
                raw.phase,
                raw.clock,
                raw.period,
                raw.home,
                raw.away,
                "",
                "",
                url,
                "",
                raw.context);
        ScoreStrip strip =
            new ScoreStrip(
                new WatchSession(fixture.board(withArt), withArt, fixture.at),
                english,
                fixture.at,
                true);
        urls.clear();
        strip.draw(this);
        check(
            Collections.frequency(urls, CompetitionMarks.fallback(League.NBA, true)) == 1
                && !urls.contains(url) && strip.spoken().contains("NBA"),
            "Competition shown and announced once");
      }
    }
    return checks;
  }

  public void live(Icon icon, float x, float y, float edge, int color) {
    layer.add(icon, x, y, edge, color);
  }

  public void vector(
      VectorPath path, float x, float y, float edge, float stroke, int color, float angle) {
    if (path == Icon.LOADING.path) spins.add(angle);
  }

  public void label(String v, float x, float y, float size, boolean bold, int align, int color) {
    text.add(v);
    xs.add(x);
    ys.add(y);
  }

  public float measure(String v, float size, boolean bold) {
    return v.length() * size * .6f;
  }

  public boolean image(String url, float x, float y, float w, float h, ImageFit fit) {
    urls.add(url);
    return true;
  }

  public void polygon(float[] xy, int color) {}

  public void box(float x, float y, float w, float h, float r, int color) {}

  public void border(float x, float y, float w, float h, float r, float t, int color) {}

  public void line(float x, float y, float a, float b, float size, int color) {}

  public void gradient(
      float x, float y, float w, float h, boolean horizontal, int[] colors, float[] stops) {}
}
