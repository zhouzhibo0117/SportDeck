package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.League.*;

import java.util.*;
import org.json.*;

/** Real season aliases and deliberately contradictory fields, independent of live requests. */
final class FootballHistoryScenarios {
  private int assertions;

  private void check(boolean valid, String what) {
    if (!valid) throw new AssertionError(what);
    assertions++;
  }

  private JSONObject side(String id, String name, boolean home) throws Exception {
    return new JSONObject()
        .put("homeAway", home ? "home" : "away")
        .put("score", "0")
        .put("team", new JSONObject().put("id", id).put("displayName", name));
  }

  private JSONObject event(int year, String slug) throws Exception {
    JSONObject status =
        new JSONObject()
            .put(
                "type",
                new JSONObject()
                    .put("name", "STATUS_FINAL_PEN")
                    .put("state", "post")
                    .put("completed", true));
    JSONObject game =
        new JSONObject()
            .put("status", status)
            .put(
                "competitors",
                new JSONArray()
                    .put(side("111", "Juventus", false))
                    .put(side("103", "Milan", true)));
    return new JSONObject()
        .put("id", "98095")
        .put("date", "2003-05-28T18:45Z")
        .put("season", new JSONObject().put("year", year).put("slug", slug))
        .put("competitions", new JSONArray().put(game));
  }

  private Match match(EspnFeed feed, League league, JSONObject event) throws Exception {
    return feed.parseBoard(league, new JSONObject().put("events", new JSONArray().put(event)))
        .get(0);
  }

  private JSONObject archived(String key, String slug) throws Exception {
    String[] f = key.split(" ");
    JSONObject fixture =
        event(Integer.parseInt(f[0].substring(0, 4)), slug)
            .put("id", f[1])
            .put("date", f[0] + "T12:00Z");
    JSONObject c = fixture.getJSONArray("competitions").getJSONObject(0);
    c.getJSONObject("status").getJSONObject("type").put("name", "STATUS_FULL_TIME");
    c.put(
        "competitors",
        new JSONArray()
            .put(side(f[3], "Away", false).put("score", f[5]))
            .put(side(f[2], "Home", true).put("score", f[4])));
    return fixture;
  }

  private void corrections(EspnFeed feed) throws Exception {
    String regular = "regular-season-2004";
    Match west = match(feed, MLS, archived("2004-11-06 168949 186 187 2 0", regular));
    Match east = match(feed, MLS, archived("2004-11-07 168950 193 189 3 3", regular));
    Match cup = match(feed, MLS, archived("2004-11-14 168975 186 193 2 3", regular));
    Bracket draw = new Bracket(MLS, Arrays.asList(west, east, cup));
    check(
        draw.ties.size() == 3
            && draw.byGame.get(cup.key).sources.size() == 2
            && draw.byGame.get(cup.key).champion()
            && east.home.pens == 4
            && east.away.pens == 3,
        "MLS 2004 conference winners lead into MLS Cup");
    String semis = "western-conference-semi-finals";
    Match first = match(feed, MLS, archived("2005-10-22 190186 184 185 0 0", semis));
    Match second = match(feed, MLS, archived("2005-10-29 190189 185 184 2 2", semis));
    Bracket.Tie tie = new Bracket(MLS, Arrays.asList(second, first)).byGame.get(first.key);
    check(
        tie.aggregate && tie.penalties() && tie.winner.equals("184") && second.away.pens == 5,
        "MLS 2005 Colorado advances on penalties after two legs");
    for (String fixture :
        new String[] {
          "2007-07-21 221885 627 628 1 1 43",
          "2007-07-22 221887 469 451 0 0 24",
          "2007-07-25 222987 4375 451 0 0 43",
          "2007-07-28 223072 451 627 0 0 65"
        }) {
      Match m = match(feed, ASIAN, archived(fixture, "quarter-finals"));
      check(
          (m.home.pens + "" + m.away.pens).equals(fixture.substring(fixture.length() - 2)),
          "2007 shootout orientation " + m.id);
    }
    JSONObject third = archived("2007-07-28 223072 451 627 0 0", "third-place");
    check(
        match(feed, WORLD, third).home.pens < 0
            && match(feed, ASIAN, archived("2007-07-28 223072 627 451 0 0", "third-place"))
                    .home
                    .pens
                < 0
            && match(feed, ASIAN, archived("2007-07-28 223072 451 627 1 1", "third-place"))
                    .home
                    .pens
                < 0
            && match(feed, ASIAN, archived("2007-07-27 223072 451 627 0 0", "third-place"))
                    .home
                    .pens
                < 0,
        "shootout guard rejects wrong competition, sides, score or day");
    third
        .getJSONArray("competitions")
        .getJSONObject(0)
        .getJSONArray("competitors")
        .getJSONObject(1)
        .put("shootoutScore", 7);
    check(
        match(feed, ASIAN, third).home.pens == 7 && match(feed, ASIAN, third).away.pens < 0,
        "never mix a partial published tally with other records");
  }

  private void stages(TestData t) throws Exception {
    EspnFeed f = t.feed;
    JSONObject finalGame = event(2002, "final");
    Match result = match(f, CHAMPIONS, finalGame);
    check(
        result.home.pens == 3 && result.away.pens == 2 && result.context.advancing.equals("103"),
        "2003 UEFA report, away-first, recovered shootout");
    check(
        match(f, FA_CUP, finalGame).home.pens < 0
            && match(f, CHAMPIONS, event(2003, "final")).away.pens < 0
            && match(f, CHAMPIONS, event(2002, "final").put("id", "98094")).home.pens < 0,
        "competition, season and event guards");
    JSONArray sides =
        finalGame.getJSONArray("competitions").getJSONObject(0).getJSONArray("competitors");
    sides.getJSONObject(1).put("shootoutScore", 5).put("winner", false);
    sides.getJSONObject(0).put("shootoutScore", 4).put("winner", true);
    Match contradiction = match(f, CHAMPIONS, finalGame);
    check(
        contradiction.home.pens == 5 && contradiction.context.advancing.equals("103"),
        "published shootout scores override contradictory winner flag");
    JSONObject semi =
        event(2002, "quarter-finals").put("id", "97674").put("date", "2003-05-07T18:45Z");
    JSONArray pair = semi.getJSONArray("competitions").getJSONObject(0).getJSONArray("competitors");
    check(
        match(f, CHAMPIONS, semi).context.stage.equals("quarterfinals"),
        "mismatched pair cannot move");
    pair.put(0, side("110", "Inter", false));
    check(match(f, CHAMPIONS, semi).context.stage.equals("semifinals"), "2003 Milan derby stage");
    for (int year : new int[] {1974, 1978, 1982})
      check(
          !BracketSeason.knockout(match(f, WORLD, event(year, "second-round"))),
          "second group phase " + year);
    check(
        match(f, WORLD, event(1986, "second-round")).context.stage.equals("round-of-16")
            && match(f, WORLD, event(1934, "preliminary-round"))
                .context
                .stage
                .equals("round-of-16"),
        "world cup knockout rounds");
    check(
        match(f, FA_CUP, event(2002, "round-6")).context.label(false).equals("第六轮"),
        "historical FA Cup label");
    for (String raw :
        new String[] {
          "western-conference-semi-finals",
          "semi-finals---western-conf",
          "semifinals---western-conf",
          "western-conference-playoffs---semifinals"
        }) {
      Match m = match(f, MLS, event(2012, raw));
      check(
          BracketSeason.knockout(m)
              && m.context.stage.equals("western-conference-playoffs---semifinals"),
          "MLS conference aliases " + raw);
    }
    Match unknown = match(f, MLS, event(2009, "conference-semi-finals"));
    Bracket draw = new Bracket(MLS, Collections.singletonList(unknown));
    check(
        !draw.mirrored && draw.ties.size() == 1 && unknown.context.label(false).equals("分区半决赛"),
        "unknown MLS conference stays unspecified");
    check(
        !BracketSeason.knockout(match(f, MLS, event(2009, "regular-season-2009"))),
        "MLS regular season stays outside bracket");
    Match group = match(f, WORLD, event(1950, "final-stage").put("date", "1950-07-16T17:00Z"));
    Studio ui = t.deck.studio;
    BracketView.open(ui, WORLD, 1950, BracketView.TREE, "");
    ui.screen.data = new Explorer.Data();
    ui.screen.data.games.add(group);
    ui.rebuild();
    check(
        ui.screen.bracket.finalGroup() && ui.screen.bracket.graph.ties.isEmpty(),
        "1950 final group");
    ui.input(OK, t.now);
    check(
        ui.screen.bracket.mode == BracketView.ROUNDS && ui.rows.size() == 3,
        "1950 OK opens rounds");
  }

  private void team(TestData t) throws Exception {
    Subject milan = new Subject(CHAMPIONS, Subject.team("103", "AC Milan", "米兰", "MIL", ""), null);
    JSONObject game = event(2002, "").put("seasonType", new JSONObject().put("name", "Final"));
    JSONObject other =
        event(2002, "").put("id", "23").put("league", new JSONObject().put("slug", FA_CUP.key));
    JSONObject root =
        new JSONObject()
            .put("season", new JSONObject().put("year", 2026))
            .put(
                "events",
                new JSONArray()
                    .put(game)
                    .put(game)
                    .put(other)
                    .put(event(2003, "").put("id", "24")));
    List<Match> games = t.feed.explorer().schedule(milan, 2002, root);
    check(
        games.size() == 1 && games.get(0).context.stage.equals("final"),
        "team schedule uses event season, stage and competition, no duplicates");
    Studio ui = t.deck.studio;
    Subject france = new Subject(EURO, Subject.team("478", "France", "法国", "FRA", ""), null);
    ui.team(france, 2004);
    ui.input(LEFT, t.now);
    check(ui.screen.league == EURO && ui.screen.year == 2000, "team calendar skips non-editions");
    ui.screen.data = t.feed.explorer().team(france, 2000);
    ui.rebuild();
    check(
        ui.rows.size() == 6 && ui.selected().select == null && ui.caption.contains("2000"),
        "score-only team calendar");
    ui.input(RIGHT, t.now);
    check(ui.screen.year == 2004, "next held tournament");
    ui.screen.data = new Explorer.Data();
    ui.rebuild();
    check(
        ui.rows.size() == 1
            && ui.selected().name.contains(t.deck.english ? "No team fixtures" : "无球队赛程"),
        "empty season prompt");
  }

  private void euro(TestData t, DesktopSurface canvas) throws Exception {
    SeasonFeed local =
        new SeasonFeed(
            t.feed,
            (league, date, limit) -> {
              throw new AssertionError("offline archive");
            });
    String[] champions = {
      "6680", "164", "162", "6655", "6648", "6655", "478", "449", "479", "481", "478"
    };
    int[] totals = {4, 4, 5, 4, 4, 14, 15, 15, 15, 31, 31};
    Set<String> ids = new HashSet<>();
    int shootouts = 0;
    for (int i = 0; i < champions.length; i++) {
      int year = 1960 + i * 4;
      Explorer.Data data = local.load(EURO, year);
      check(!data.partial && data.games.size() == totals[i], "complete EURO " + year);
      int winners = 0;
      for (Bracket.Tie tie : data.tree.ties) {
        if (tie.champion() && tie.winner.equals(champions[i])) winners++;
        if (tie.penalties()) shootouts++;
      }
      check(winners == 1, "EURO champion " + year);
      for (Match m : data.games)
        check(
            ids.add(m.key)
                && m.context.year == year
                && BracketView.scoreOnly(m)
                && m.home.logo.isEmpty()
                && m.away.logo.isEmpty()
                && !m.home.abbr.isEmpty()
                && m.id.startsWith("eu-" + Dates.eventDate(m.start, 0)),
            "historical ID, civil date and crest " + m.id);
    }
    check(ids.size() == 142 && shootouts == 9, "archive match and shootout totals");
    Explorer.Data data = local.load(EURO, 1968);
    Bracket.Tie coin = data.tree.byGame.get("uefa.euro:eu-19680605-ITA-URS");
    check(
        coin.winner.equals("162")
            && coin.game.status(true).contains("Coin")
            && !coin.penalties()
            && coin.next.games.size() == 2
            && coin.next.champion(),
        "coin toss then replay, no invented shootout");
    check(local.load(EURO, 1996).games.get(30).status(false).contains("金球"), "golden goal");
    for (boolean en : new boolean[] {true, false}) {
      t.deck.english = en;
      t.deck.appearance = en ? 1 : 2;
      Studio ui = t.deck.studio;
      BracketView.open(ui, EURO, 1968, BracketView.TREE, coin.next.game.key);
      ui.screen.data = data;
      ui.rebuild();
      new DeckPainter(canvas, t.deck, t.now).draw();
      ui.input(OK, t.now);
      check(
          ui.rows.size() == 2
              && ui.selected().select == null
              && ui.selected().note.contains(en ? "Score only" : "仅有赛果"),
          "EURO replay expands without fake detail link");
      ui.input(BACK, t.now);
      check(ui.screen.bracket.selected == coin.next, "Back restores historical bracket selection");
    }
  }

  int run(DesktopSurface canvas) throws Exception {
    TestData t = new TestData();
    stages(t);
    corrections(t.feed);
    team(t);
    euro(t, canvas);
    return assertions;
  }
}
