package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;
import org.json.*;

/** Formation and name changes between provider snapshots. */
final class SeasonScenarios {
  private int assertions;

  private void check(boolean valid, String what) {
    assertions++;
    if (!valid) throw new AssertionError(what);
  }

  private void newcastle(TestData t, DesktopSurface canvas) throws Exception {
    byte[] fixture = TestData.bytes("formation-401878732");
    Deck d = t.deck;
    boolean motion = d.reduceMotion;
    d.reduceMotion = true;
    for (Match.State state :
        new Match.State[] {Match.State.PRE, Match.State.LIVE, Match.State.FINAL}) {
      Match m =
          new Match(
              League.PREMIER,
              "401878732",
              t.now,
              state,
              "",
              "",
              1,
              Subject.team("361", "Newcastle United", "纽卡斯尔联", "NEW", ""),
              Subject.team("382", "Manchester City", "曼城", "MCI", ""),
              "",
              "",
              "");
      Match.Detail detail = new SummaryParser(t.names).parse(m, fixture);
      Match.Side home = detail.sides[0];
      int[][] line = Formation.positions(home);
      check(
          line != null
              && line.length == 5
              && line[1].length == 4
              && line[2].length == 1
              && line[3].length == 4
              && line[4].length == 1,
          "4-1-4-1 from real roles, away payload first");
      check(
          home.starters.get(line[2][0]).position.equals("DM")
              && home.starters.get(line[3][0]).en.contains("Barnes"),
          "pivot and left flank");
      check(Formation.positions(detail.sides[1]) != null, "other half remains a pitch");
      for (boolean en : new boolean[] {true, false}) {
        d.english = en;
        d.appearance = en ? 1 : 2;
        canvas.beginFrame(false);
        new DetailPanels(canvas, d, t.now, m, detail).tactics(false);
        canvas.textBounds.check(540, 940);
      }
      d.pick = line[2][0];
      d.playerSide = 0;
      d.extra = 0;
      check(
          Formation.move(d, detail, RIGHT) && d.pick == line[3][2],
          "move forward from single pivot");
      Formation.move(d, detail, RIGHT);
      Formation.move(d, detail, RIGHT);
      check(d.playerSide == 1 && d.extra == 0, "cross between different shapes");
      d.pick = -1;
      d.playerSide = 0;
      Collections.reverse(home.starters);
      home.formation = " 4 – 1 – 4 – 1 ";
      check(Formation.positions(home) != null, "feed reordering and dash normalization");
      home.starters.remove(0);
      check(Formation.positions(home) == null, "partial XI is a list");
    }
    d.reduceMotion = motion;
  }

  private void cards(TestData t, DesktopSurface canvas) {
    for (int id = 1; id <= 30; id++) {
      String key = "nba." + id;
      Match.Team team =
          Subject.team("" + id, t.names.get(key, 2, ""), t.names.get(key, 1, ""), "", "");
      check(
          CardNames.nba(team, false).equals(Catalog.NBA_NAMES[id]),
          "uniform Chinese NBA label " + id);
      String title = id == 22 ? "Trail Blazers" : team.en.substring(team.en.lastIndexOf(' ') + 1);
      check(CardNames.nba(team, true).equals(title), "uniform English NBA label " + id);
    }
    Match.Team old = EarlyBasketball.team(t.names, "30", 2012);
    check(
        CardNames.nba(old, true).equals("Bobcats") && CardNames.nba(old, false).equals("山猫"),
        "former nickname");
    check(
        TextFit.clean("Paris\nSaint\tGermain").equals("Paris Saint Germain"),
        "single physical line");
    Match.Team city = Subject.team("382", "Manchester City", "曼城", "MCI", "");
    Match.Team utd = Subject.team("360", "Manchester United", "曼联", "MUN", "");
    Match derby =
        new Match(League.PREMIER, "2", t.now, Match.State.FINAL, "", "", 2, city, utd, "", "", "");
    for (boolean large : new boolean[] {true, false}) {
      canvas.labels.clear();
      canvas.beginFrame(false);
      CardNames.draw(canvas, derby, true, large, 100, 122, 308, 0xffffffff);
      check(
          canvas.labels.contains("Man City") && canvas.labels.contains("Man United"),
          "avoid ambiguous Manchester labels");
      canvas.textBounds.check(80, 270);
    }
    Match.Team palace = Subject.team("384", "Crystal Palace", "水晶宫", "CRY", "");
    Match match =
        new Match(League.PREMIER, "3", t.now, Match.State.PRE, "", "", 0, city, palace, "", "", "");
    for (String expected : new String[] {"Crystal Palace", "Palace", "CRY"}) {
      canvas.labels.clear();
      canvas.beginFrame(false);
      CardNames.draw(
          canvas, match, true, false, 100, 122, canvas.measure(expected, 29, true) + 2, 0xffffffff);
      check(canvas.labels.contains(expected), "Palace width " + expected);
      check(
          canvas.labels.contains(expected.equals("Crystal Palace") ? "Man City" : "MCI"),
          "Both labels fit " + expected);
    }
    for (String[] row :
        new String[][] {
          {"Crystal Palace", "C Palace", "Palace"},
          {"Northern Ireland", "N Ireland", "Northern Ireland"},
          {"Dynamo Dresden", "D. Dresden", "Dynamo Dresden"},
          {"Paris Saint-Germain", "PSG", "PSG"}
        }) {
      Match.Team sample =
          new Match.Team(
              "384",
              row[0],
              "水晶宫",
              row[1],
              "CRY",
              "",
              "",
              0,
              -1,
              -1,
              Collections.emptyList(),
              Collections.emptyMap());
      check(
          CardNames.compact(sample, false, true).equals(row[2])
              && CardNames.compact(sample, false, false).equals("水晶宫"),
          "No feed initials " + row[1]);
    }
    for (int y = 2002; y <= 2009; y++) {
      String ref = EarlyBasketball.team(t.names, "3", y).logo;
      String svg = SeasonMarks.preferred(ref);
      check(SeasonMarks.HORNETS.equals(svg) == (y >= 2003 && y <= 2008), "Hornets artwork " + y);
    }
    check(
        SeasonMarks.vector(SeasonMarks.HORNETS)
            && CrestInk.adjust(SeasonMarks.HORNETS)
            && !Web.allowed(SeasonMarks.HORNETS + "?other", true)
            && MarkVector.hornetsInk(2, false) == 0xff00778b
            && MarkVector.hornetsInk(29, true) == 0xffffffff,
        "Pinned Hornets palettes");
    int[] ink = new int[32 * 32];
    for (int y = 5; y < 27; y++) for (int x = 5; x < 27; x++) ink[32 * y + x] = 0xff131421;
    int[] orig = ink.clone();
    check(
        NightContrast.apply(ink, 32, 32)
            && ink[5 * 32 + 5] != orig[5 * 32 + 5]
            && ink[16 * 32 + 16] == orig[16 * 32 + 16],
        "lift only low-contrast edges");
    for (int i = 0; i < ink.length; i++)
      if ((ink[i] >>> 24) != (orig[i] >>> 24)) throw new AssertionError("alpha changed");
    String url = SeasonMarks.preferred(EarlyBasketball.team(t.names, "14", 1998).logo);
    check(
        SeasonMarks.design(url).equals("MIA1989") && SeasonMarks.design(url + "?other").isEmpty(),
        "night ink matches a single pinned design");
    Arrays.fill(ink, 0);
    ink[28 * 32 + 14] = 0xa0161219;
    check(
        NightContrast.apply(ink, 32, 32, SeasonMarks.design(url))
            && ink[28 * 32 + 14] == 0xa0f6f7fa
            && ink[0] == 0,
        "vintage Heat lettering preserves partial alpha and negative space");
    Arrays.fill(ink, 0xfff9fafb);
    check(!NightContrast.apply(ink, 32, 32), "bright letters unchanged");
    for (String id : new String[] {"4", "14"}) {
      String key = EarlyBasketball.team(t.names, id, 2012).logo;
      String dark = SeasonMarks.night(key);
      check(
          SeasonMarks.vector(dark) && !dark.equals(SeasonMarks.preferred(key)),
          "separate dark design");
      try {
        MarkVector.draw(dark, new byte[] {1}, true, null);
        throw new AssertionError("bad vector accepted");
      } catch (java.io.IOException expected) {
      }
    }
    check(
        SeasonMarks.night(EarlyBasketball.team(t.names, "14", 1998).logo) == null,
        "no modern lettering on older Heat design");
  }

  private void records(TestData t) throws Exception {
    RankingArchive archive =
        new RankingArchive(
            t.names,
            url -> {
              throw new AssertionError("unexpected fallback " + url);
            });
    SquadFeed feed =
        new SquadFeed(
            t.names,
            url -> {
              throw new AssertionError("unexpected roster " + url);
            });
    for (int y = 1947; y <= 1989; y++) {
      Rankings table = archive.load(League.NBA, Rankings.Metric.TABLE, y);
      SquadFeed.Clubs league = SquadFeed.fromTable(League.NBA, y, table);
      SquadFeed.Stints stints = feed.historical(y, league);
      check(stints.total > 0 && stints.total == stints.ids.size(), "archive roster " + y);
      for (Match.Team tm : league.teams) {
        List<Match.Player> list = stints.byTeam.get(tm.id);
        check(
            !tm.en.isEmpty() && !tm.zh.isEmpty() && list.size() >= 5,
            "team membership " + y + " " + tm.id);
        for (Match.Player p : list)
          if (p.en.isEmpty() || p.id.startsWith("@") && !p.photo.isEmpty())
            throw new AssertionError("roster identity " + p.id);
      }
      if (y == 1950)
        check(league.teams.size() == 17 && table.pages.size() == 3, "Central Division");
      if (y == 1984) check(stints.byTeam.containsKey("25"), "Seattle restored");
    }
    Rankings.Row wilt =
        archive.load(League.NBA, Rankings.Metric.PTS_TOTAL, 1962).pages.get(0).rows.get(0);
    check(
        wilt.player.equals("Wilt Chamberlain")
            && wilt.cells[1].equals("4029")
            && wilt.cells[4].equals("–"),
        "historical totals, unavailable steals");
    check(
        archive
            .load(League.NBA, Rankings.Metric.PTS, 1962)
            .pages
            .get(0)
            .rows
            .get(0)
            .cells[1]
            .equals("50.4"),
        "per game from exact count");
    check(
        archive.load(League.NBA, Rankings.Metric.STL, 1973).pages.isEmpty()
            && !archive.load(League.NBA, Rankings.Metric.BLK_TOTAL, 1974).pages.isEmpty(),
        "first recorded blocks");
    Rankings.Row messi =
        archive.load(League.CHAMPIONS, Rankings.Metric.GOALS, 2012).pages.get(0).rows.get(0);
    check(
        messi.player.equals("Lionel Messi") && messi.cells[1].equals("14"),
        "verified UEFA edition");
    check(
        archive
            .load(League.AMERICAS, Rankings.Metric.ASSISTS, 2016)
            .pages
            .get(0)
            .rows
            .get(0)
            .cells[1]
            .equals("4"),
        "2016 Centenario assist total");
    List<Rankings.Row> assists =
        archive.load(League.WORLD, Rankings.Metric.ASSISTS, 1990).pages.get(0).rows;
    check(
        assists.size() == 3
            && assists.get(2).rank == 1
            && assists.get(0).team.id.equals("6655")
            && assists.get(1).team.id.equals("6648"),
        "FIFA shared assist leaders with contemporary nations");
    check(
        archive.load(League.WORLD, Rankings.Metric.ASSISTS, 1998).pages.get(0).rows.size() == 6,
        "six joint assist leaders in 1998");
    Rankings.Row piatek =
        archive.load(League.COPPA, Rankings.Metric.GOALS, 2019).pages.get(0).rows.get(0);
    check(
        piatek.team.id.equals("3263+103") && piatek.cells[1].equals("8"),
        "shared clubs not assigned to just one");
  }

  // A second provider repeats only the early years, with a different name for the same distinction.
  private void jordan(TestData t) throws Exception {
    League nba = League.NBA;
    List<Archive.Award> catalog = PlayerHonours.read(t.names, nba, "1035");
    JSONArray seasons = new JSONArray();
    JSONArray records = new JSONArray();
    for (int year : new int[] {1987, 1988, 1989, 1990, 1991, 1992, 1993, 1996, 1997, 1998}) {
      seasons.put(year);
      if (year <= 1991)
        records.put(
            new JSONObject()
                .put("idPlayer", "1")
                .put("strSport", "Basketball")
                .put("strTeam", "Chicago Bulls")
                .put("strHonour", "All NBA First Team")
                .put("strSeason", "" + year));
    }
    JSONObject row = new JSONObject().put("name", "All-NBA 1st Team").put("seasons", seasons);
    List<Archive.Award> bio =
        Archive.bio(new JSONObject().put("awards", new JSONArray().put(row)), nba, t.names).awards;
    JSONObject extra = new JSONObject().put("honours", records);
    Archive.Identity id = new Archive.Identity("1", "", "");
    List<Archive.Award> repeat = Archive.honours(extra, id, nba);
    check(
        repeat.size() == 5
            && bio.size() == 10
            && repeat.get(0).nba == AwardType.ALL1
            && bio.get(0).nba == AwardType.ALL1,
        "both player feeds assign the same award identity");
    check(
        Archive.honours(extra, id, League.LIGA).isEmpty()
            && Archive.honours(extra, new Archive.Identity("2", "", ""), nba).isEmpty(),
        "honours respect sport and player boundaries");
    List<Archive.Award> variant =
        Arrays.asList(
            new Archive.Award("ALL‑NBA  1st TEAM", "1990 / 91", "", ""),
            new Archive.Award("All NBA First Team", "1990–1991", "", ""),
            new Archive.Award("All NBA First Team", "", "", "", "", "", 5),
            new Archive.Award("All-NBA First Team", "", "", "", "", "", 10));
    for (boolean late : new boolean[] {true, false}) {
      Directory.Entry e =
          new Directory.Entry(
              nba,
              SeasonAwards.team(t.names, nba, "4", 1985),
              new Match.Player(
                  "1035", "Michael Jordan", "Michael Jordan", "", "SG", "", new String[0]));
      e.forEdition(1985);
      e.tab = 2;
      List<List<Archive.Award>> batches = Arrays.asList(catalog, bio, repeat, variant);
      if (late) Collections.reverse(batches);
      for (List<Archive.Award> items : batches) PlayerHonours.merge(e, items);
      check(
          e.honours.rows().size() == 37 && e.honours.total() == 37,
          "Jordan timeline after three sources");
      e.honours.toggle();
      for (List<Archive.Award> items : batches) PlayerHonours.merge(e, items);
      Map<AwardType, Integer> seen = new EnumMap<>(AwardType.class);
      for (List<Archive.Award> group : e.honours.rows()) {
        Archive.Award first = group.get(0);
        check(
            first.nba != null && seen.put(first.nba, HonourList.count(group)) == null,
            "one group per NBA honour");
        if (first.nba == AwardType.ALL1) {
          check(
              first.name(true).equals("All-NBA First Team")
                  && first.name(false).equals("最佳阵容 · 一阵"),
              "bilingual First Team");
          Set<String> years = new HashSet<>();
          for (Archive.Award a : group) years.add(HonourList.year(a.years));
          for (int i = 0; i < seasons.length(); i++)
            check(years.remove(seasons.optString(i)), "First Team year");
          check(years.isEmpty(), "only the ten verified editions");
        }
      }
      check(
          e.honours.total() == 37
              && seen.get(AwardType.ALL1) == 10
              && seen.get(AwardType.ALL2) == 1
              && seen.get(AwardType.STOP1) == 9
              && seen.get(AwardType.ROOK1) == 1,
          "tiers, defensive and rookie teams stay separate");
      e.changePeriod();
      check(e.honours.total() == 3, "1984/85 cutoff excludes later honours");
    }
    check(
        PlayerHonours.nbaType("All NBA Second Team") == AwardType.ALL2
            && PlayerHonours.nbaType("All-NBA 3rd Team") == AwardType.ALL3
            && PlayerHonours.nbaType("NBA All-Defensive 1st Team") == AwardType.STOP1
            && PlayerHonours.nbaType("NBA All Rookie 2nd Team") == AwardType.ROOK2
            && PlayerHonours.nbaType("NBA All-Star Game MVP") == AwardType.STAR
            && PlayerHonours.nbaType("NBA Finals MVP") == AwardType.FMVP,
        "recognised team and MVP aliases");
    Archive.Award soccer = new Archive.Award("MVP", "1998", "", "");
    check(
        PlayerHonours.nbaType("1st Team AP All-American") == null
            && PlayerHonours.nbaType("All NBA First Team votes") == null
            && PlayerHonours.canonical(League.LIGA, soccer) == soccer
            && PlayerHonours.canonical(nba, new Archive.Award("MVP", "1998", "", "nba")).nba
                == null,
        "preserve unrelated awards and club titles");
  }

  private void undatedAwards(TestData data) throws Exception {
    Archive.Bio incomplete =
        Archive.bio(
            new JSONObject("{\"awards\":[{\"name\":\"MVP\",\"displayCount\":\"3x\"}]}"),
            League.NBA,
            data.names);
    check(
        HonourList.count(incomplete.awards) == 3
            && HonourList.date(incomplete.awards.get(0), true).equals("Undated × 3"),
        "unknown award years stay undated");
    for (boolean late : new boolean[] {true, false}) {
      Directory.Entry awards = new Directory.Entry(League.NBA, data.deck.hero().home, null);
      List<Archive.Award> dated =
          Collections.singletonList(new Archive.Award("Most Valuable Player", "1998", "", ""));
      PlayerHonours.merge(awards, late ? incomplete.awards : dated);
      PlayerHonours.merge(awards, late ? dated : incomplete.awards);
      check(
          HonourList.count(awards.awards) == 3
              && awards.awards.size() == 2
              && awards.awards.get(1).count == 2,
          "same total with either reply order");
    }
  }

  int run(DesktopSurface canvas) throws Exception {
    TestData t = new TestData();
    newcastle(t, canvas);
    cards(t, canvas);
    records(t);
    undatedAwards(t);
    jordan(t);
    long now = t.now;
    Match m = t.deck.hero();
    Match prior = t.feed.parse(League.BUNDESLIGA, TestData.bytes("result-401884701")).get(0);
    Match.Detail added =
        new SummaryParser(t.names).parse(prior, TestData.bytes("formation-401884701"));
    int[][] home = Formation.positions(added.sides[0]);
    check(
        home != null
            && home.length == 5
            && home[1].length == 3
            && home[2].length == 1
            && home[3].length == 4
            && home[4].length == 2,
        "3-1-4-2 from provider roles");
    check(
        added.sides[0].starters.get(home[2][0]).en.equals("Santiago Castaneda"),
        "single screening player from the original roster");
    List<String> times = new ArrayList<>();
    for (Match.Moment e : added.events) times.add(e.time);
    check(
        times.equals(
            Arrays.asList(
                "90+2′", "90+1′", "81′", "51′", "49′", "45+5′", "45+2′", "45+2′", "45+1′", "43′")),
        "added minutes sorted within their halves, latest first: " + times);
    Match.Detail late = new SummaryParser(t.names).parse(m, TestData.bytes("formation-401884700"));
    Match.Side visitors = late.sides[1];
    int[][] shape = Formation.positions(visitors);
    check(
        shape != null && shape.length == 5 && shape[2].length == 5,
        "Five midfielders in a 3-5-1-1");
    check(
        visitors.starters.get(shape[3][0]).en.equals("Justin Njinmah"),
        "supporting forward from live roles");
    check(
        visitors.starters.get(shape[4][0]).en.equals("Niclas Füllkrug"),
        "centre forward from live roles");
    for (Match.Side side : late.sides) {
      check(Formation.positions(side) != null, "both teams have complete tactics");
      for (Match.Player p : side.players)
        check(!p.en.trim().isEmpty() && !p.shortEn.isEmpty(), "preserve English name for " + p.en);
    }
    t.boards.put(late);
    t.deck.input(OK, now);
    t.deck.input(RIGHT, now);
    for (boolean en : new boolean[] {true, false}) {
      t.deck.english = en;
      new DeckPainter(canvas, t.deck, now).draw();
      check(t.deck.tab == 1, "revised pitch renders in both languages");
    }
    Collections.reverse(visitors.starters);
    int[][] shuffled = Formation.positions(visitors);
    check(
        shuffled != null && visitors.starters.get(shuffled[4][0]).en.equals("Niclas Füllkrug"),
        "provider ordering does not move the striker");
    visitors.starters.set(0, visitors.starters.get(1));
    check(Formation.positions(visitors) == null, "ambiguous roles use the roster fallback");
    visitors.starters.remove(0);
    check(Formation.positions(visitors) == null, "no invented eleventh player");

    JSONObject slate = new JSONObject(new String(TestData.bytes("nba"), "UTF-8"));
    JSONObject game = EspnFeed.first(EspnFeed.first(slate, "events"), "competitions");
    for (JSONObject item : EspnFeed.list(game, "competitors")) {
      JSONObject team = item.getJSONObject("team");
      team.put("shortDisplayName", "25".equals(team.optString("id")) ? "Thunder" : "Hornets");
    }
    Match next = t.feed.parse(League.NBA, slate.toString().getBytes("UTF-8")).get(0);
    check(
        next.away.en.equals("Oklahoma City Thunder") && next.away.shortEn.equals("Thunder"),
        "short labels retain the full name");
    check(next.home.shortEn.equals("Hornets"), "source short label available");
    check(
        t.boards.match("nba:401910132").home.shortEn.equals("Denver Nuggets"),
        "missing short label keeps provider spelling");
    return assertions + new FootballHistoryScenarios().run(canvas);
  }
}
