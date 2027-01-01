package tv.sportdeck;

import static tv.sportdeck.League.*;
import static tv.sportdeck.Rankings.Metric.*;

import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Club names, tournament labels and team identities must remain independent. */
final class FootballCrestScenarios {
  private int checks;

  private void check(boolean value, String message) {
    if (!value) throw new AssertionError(message);
    checks++;
  }

  private Match.Team team(Catalog names, String id) {
    String name = names.get("soccer." + id, 2, "");
    return Subject.team(
        id,
        name,
        names.get("soccer." + id, 1, name),
        "",
        "https://a.espncdn.com/i/teamlogos/soccer/500/" + id + ".png");
  }

  private void cutoff(Catalog names, String id, String name, int year) {
    Match.Team original = team(names, id);
    check(original.en.equals(name), "wrong ESPN team ID " + id);
    Match.Team earlier = FootballCrests.season(original, year - 1);
    check(
        earlier.id.equals(id)
            && ClubMarks.matches(earlier.logo, id)
            && LogoCache.accepts(earlier.logo)
            && !earlier.abbr.isEmpty()
            && !earlier.former,
        "use the matching historical design for " + name);
    check(
        FootballCrests.season(original, year) == original
            && FootballCrests.season(original, 0) == original,
        "retain verified or undated " + name);
  }

  private Match.Team find(Rankings table, String id) {
    for (Rankings.Page page : table.pages)
      for (Rankings.Row row : page.rows) if (row.team.id.equals(id)) return row.team;
    throw new AssertionError("missing team " + id);
  }

  private void secondDivisions(TestData t) throws Exception {
    for (League l : League.ALL)
      if (l.key.endsWith(".2")) {
        String url = CompetitionMarks.fallback(l, false);
        check(
            LogoCache.accepts(url)
                && url.startsWith("https://")
                && url.equals(
                    t.cupWithLogos(new JSONObject().put("href", url.replace("https:", "http:")))
                        .logo),
            "upgrade competition image " + l);
        check(
            CompetitionMarks.resource(CompetitionMarks.fallback(l, true)) != null,
            "dark competition backup " + l);
      }
    for (String suffix : new String[] {"../2.png", "2.png?rewrite=1", "3.svg", "22.png#id"})
      check(
          CompetitionMarks.secure("http://a.espncdn.com/i/leaguelogos/soccer/500/" + suffix)
              .isEmpty(),
          "strict path");
    check(
        ClubMarks.forDark("318", ClubMarks.current("318")).endsWith("/500-dark/318.png"),
        "Swansea dark");
    check(
        ClubMarks.forDark("119", ClubMarks.current("119")).endsWith("/500-dark/119.png"),
        "Verona dark");
    CrestInk ink = CrestInk.find(ClubMarks.current("334"));
    int[] pixels = {0xff2452a7, 0x002452a7, 0xffeecc00, 0x7f2452a7};
    ink.apply(pixels, 4, 1);
    check(
        !ink.matches(new byte[8])
            && pixels[0] == 0xff91bcff
            && pixels[1] == 0x002452a7
            && pixels[2] == 0xffeecc00
            && pixels[3] == 0x7f91bcff,
        "identity, contrast and alpha");
  }

  int run(Catalog names) throws Exception {
    secondDivisions(new TestData());
    conferenceBadges(names, "7922", "62169", "Jablonec");
    conferenceBadges(names, "20025", "2605905", "Iberia 1999");
    cutoff(names, "382", "Manchester City", 2017);
    cutoff(names, "363", "Chelsea", 2007);
    cutoff(names, "111", "Juventus", 2021);
    cutoff(names, "110", "Internazionale", 2022);
    cutoff(names, "185", "FC Dallas", 2005);
    cutoff(names, "186", "Sporting Kansas City", 2011);
    cutoff(names, "9720", "CF Montréal", 2023);
    for (String id : new String[] {"111", "382", "185", "186", "9720"}) {
      Match.Team old = FootballCrests.season(team(names, id), 2003);
      League league = id.equals("111") ? SERIE_A : id.equals("382") ? PREMIER : MLS;
      Subject restored = Subject.decode(new Subject(league, old, null).encode(), names);
      check(
          restored != null
              && restored.team.en.equals(old.en)
              && restored.team.zh.equals(old.zh)
              && restored.team.logo.equals(old.logo),
          "preserve saved era in both languages for " + id);
    }
    Match.Team juve = team(names, "111");
    check(
        FootballCrests.game(SERIE_A, juve, Dates.parse("2020-07-26T19:45Z"))
                .logo
                .equals(ClubMarks.season("111", 2020))
            && FootballCrests.game(SERIE_A, juve, Dates.parse("2020-08-01T18:45Z")) == juve,
        "extended Italian season");
    check(
        FootballCrests.game(WORLD, juve, Dates.parse("2010-07-01T12:00Z")) == juve,
        "national teams do not borrow club mappings");
    check(
        FootballCrests.season(team(names, "185"), 2003).en.equals("Dallas Burn")
            && FootballCrests.season(team(names, "186"), 2009).en.equals("Kansas City Wizards")
            && FootballCrests.season(team(names, "9720"), 2019).en.equals("Montreal Impact"),
        "historical MLS names");
    check(
        FootballCrests.season(team(names, "9720"), 2021).en.equals("CF Montréal"),
        "Montréal changed its name before the current badge");

    RankingParser parser = new RankingParser(names);
    for (Rankings.Metric metric : new Rankings.Metric[] {TABLE, GOALS}) {
      JSONObject data =
          Archive.json(TestData.bytes(metric == TABLE ? "standings-eng" : "leaders-eng"));
      check(
          find(parser.parse(PREMIER, metric, data, 2016, null), "382")
              .logo
              .equals(ClubMarks.season("382", 2016)),
          "same protection for standings and leaders");
      check(
          !find(parser.parse(PREMIER, metric, data, 2017, null), "382").logo.isEmpty(),
          "new season keeps the badge");
    }
    boolean classic = false, winner = false;
    for (Classics.Entry e : new Classics(names).entries)
      if (e.game.key.equals("eng.1:318011"))
        classic =
            e.game.home.id.equals("382")
                && e.game.home.logo.equals(ClubMarks.season("382", 2012))
                && e.game.home.score == 3;
    for (DataIndex.Entry e : names.champions(PREMIER))
      if (e.year.equals("2012"))
        winner =
            e.subject.team.id.equals("382")
                && e.subject.team.logo.equals(ClubMarks.season("382", 2012));
    check(classic && winner, "classic game and title agree");
    JSONObject stint =
        new JSONObject()
            .put("id", "186")
            .put("displayName", "Sporting Kansas City")
            .put("leagueSlug", "usa.1")
            .put("seasons", "2007-2010");
    Archive.Bio bio =
        Archive.bio(new JSONObject().put("teamHistory", new JSONArray().put(stint)), MLS, names);
    check(
        bio.clubs.get(0).team.en.equals("Kansas City Wizards")
            && bio.clubs.get(0).team.logo.equals(ClubMarks.season("186", 2010)),
        "completed club stint");
    check(FootballCrests.stint(juve, "2017-CURRENT") == juve, "open stint has no closing year");
    checkArtwork(names);
    checkArchive(names);
    return checks;
  }

  private void conferenceBadges(Catalog names, String id, String uefa, String name) {
    Match.Team old = team(names, id);
    String current = "https://img.uefa.com/imgml/TP/teams/logos/700x700/" + uefa + ".png";
    check(
        old.en.equals(name)
            && names.clubBadge(CONFERENCE, id).equals(current)
            && names.badge(CONFERENCE, id, old.logo).equals(current)
            && names.badge(CONFERENCE, id, "").equals(current)
            && names.badge(CONFERENCE, "382", current).isEmpty()
            && names.badge(NBA, id, current).isEmpty()
            && names.badge(WORLD, id, current).isEmpty(),
        "UEFA replacement belongs to the exact club " + id);
    check(
        ClubMarks.matches(current, id)
            && ClubMarks.digest(current) != null
            && LogoCache.accepts(current)
            && !LogoCache.accepts(current + "?year=2026")
            && !ClubMarks.mapped(old.logo),
        "keep provider snapshot and pinned UEFA image distinct " + id);
    Match.Team now = FootballCrests.season(old, 2027);
    check(
        now.logo.equals(current)
            && FootballCrests.season(now, 2026).logo.equals(old.logo)
            && FootballCrests.season(now, 2027) == now
            && FootballCrests.season(now, 2028) == now
            && FootballCrests.game(CONFERENCE, now, Dates.parse("2026-06-30T20:00Z"), 2025)
                .logo.equals(old.logo)
            && FootballCrests.game(CONFERENCE, old, Dates.parse("2026-06-30T20:00Z"), 2026)
                .logo.equals(current)
            && FootballCrests.game(CONFERENCE, now, Dates.parse("2026-06-30T20:00Z"))
                .logo.equals(old.logo)
            && FootballCrests.game(CONFERENCE, old, Dates.parse("2026-07-01T00:00Z"))
                .logo.equals(current)
            && FootballCrests.game(WORLD, old, Dates.parse("2026-08-01T00:00Z")) == old,
        "UEFA closing year and calendar fallback " + id);
    CrestIndex index =
        new CrestIndex(
            key ->
                key.equals("crest_club_" + id) ? 1 : key.equals("snapshot_soccer_" + id) ? 2 : 0);
    for (boolean dark : new boolean[] {false, true})
      check(
          index.id(ClubMarks.forDark(id, current), dark) == 1 && index.id(old.logo, dark) == 2,
          "offline current and previous logos " + id + " dark=" + dark);
    for (Match.Team side : new Match.Team[] {old, now}) {
      Subject saved = Subject.decode(new Subject(CONFERENCE, side, null).encode(), names);
      check(
          saved != null && saved.team.id.equals(id) && saved.team.logo.equals(side.logo),
          "saved football crest retains its edition " + side.logo);
    }
    Match.Team undated = Subject.team(id, name, old.zh, old.abbr, "");
    Subject missing = Subject.decode(new Subject(CONFERENCE, undated, null).encode(), names);
    check(missing != null && missing.team.logo.isEmpty(), "undated favorite " + id);
  }

  private void checkArtwork(Catalog names) throws Exception {
    Match.Team city = team(names, "382");
    for (String slug : new String[] {"playoff-round", "play-off-round"}) {
      String stage =
          FootballStages.read(
              CHAMPIONS,
              new JSONObject(),
              new JSONObject().put("slug", slug),
              city,
              team(names, "111"));
      check(
          stage.equals("playoffs") && RoundName.label(stage, false).equals("附加赛"),
          "translate both qualifying round spellings");
    }
    check(
        names.get("soccer.", 1, "Malmo FF").equals("马尔默")
            && names.get("soccer.", 1, "Malmo FF U19").equals("Malmo FF U19")
            && names.get("soccer.9999999", 1, "Malmo FF").equals("Malmo FF")
            && names.get("nba.", 1, "Malmo FF").equals("Malmo FF"),
        "name-only football history can translate a full name without guessing an identity");
    Catalog ambiguous =
        new Catalog(
            new java.io.ByteArrayInputStream(
                "soccer.1\t红队\tUnited\nsoccer.2\t蓝队\tUnited\n".getBytes("UTF-8")));
    check(ambiguous.get("soccer.", 1, "United").equals("United"), "avoid ambiguous subtitles");
    String old = FootballCrests.season(city, 2016).logo;
    check(
        "club_382_1998".equals(SeasonMarks.resource(old))
            && "club_382".equals(SeasonMarks.resource(FootballCrests.season(city, 2026).logo))
            && !old.equals(city.logo),
        "eagle and round City badges use different resources");
    check(
        FootballCrests.game(CHAMPIONS, city, Dates.parse("2016-05-04T18:45Z"), 2015)
                .logo
                .equals(old)
            && FootballCrests.game(CHAMPIONS, city, Dates.parse("2016-06-29T18:45Z"), 2016)
                .logo
                .equals(city.logo),
        "a June qualifier uses the competition season");
    check(
        ClubMarks.matches(FootballCrests.season(team(names, "110"), 2016).logo, "110")
            && !ClubMarks.season("111", 2017).equals(ClubMarks.season("111", 2018))
            && !ClubMarks.season("363", 2005).equals(ClubMarks.season("363", 2006)),
        "Inter, Juventus and Chelsea historical marks");
    check(
        FootballCrests.season(city, 1960).logo.isEmpty(),
        "unknown era does not borrow modern artwork");
    check(
        Web.allowed(old, true)
            && !Web.allowed(old, false)
            && !Web.allowed(old + "?swap", true)
            && !LogoCache.accepts(old + "/x")
            && !Web.allowed(old.replace("https:", "http:"), true),
        "allow only reviewed remote images");
    boolean rejected = false;
    try {
      SeasonMarks.verify(old, new byte[] {0});
    } catch (Web.MissingImage invalid) {
      rejected = true;
    }
    check(rejected, "a changed football badge fails validation");
    check(
        names.badge(CHAMPIONS, "110", old).isEmpty()
            && names.badge(NBA, "382", old).isEmpty()
            && names.badge(WORLD, "382", old).isEmpty(),
        "reject misattributed historical badges");
    check(
        names.badge(CHAMPIONS, "382", "").equals(city.logo)
            && names.badge(WORLD, "382", "").isEmpty()
            && names.badge(CHAMPIONS, "999999999", "").isEmpty(),
        "missing art restored only from a known club id");
    check(
        SeasonMarks.resource(city.logo + "?p=1") == null
            && SeasonMarks.resource(city.logo.replace("soccer", "nba")) == null
            && "club_111_dark"
                .equals(
                    SeasonMarks.resource(team(names, "111").logo.replace("/500/", "/500-dark/"))),
        "resource names cannot escape their sport or style");
    check(
        Subject.decode(
                new Subject(CHAMPIONS, FootballCrests.season(city, 2016), null).encode(), names)
            .team
            .logo
            .equals(old),
        "a stored European season retains its original badge");
    check(
        Subject.decode(new Subject(CHAMPIONS, city, null).encode().put(5, ""), names)
            .team
            .logo
            .isEmpty(),
        "undated legacy City favorite does not guess a season");
    Match.Team kansas = FootballCrests.season(team(names, "186"), 1996);
    check(
        Subject.decode(new Subject(MLS, kansas, null).encode(), names).team.zh.equals("堪萨斯城奇才"),
        "original Kansas name survives a reload");
    check(
        names.get("soccer.440", 1, "").equals("基辅迪纳摩")
            && names.get("soccer.2720", 1, "").equals("马尔默")
            && names.get("soccer.10414", 1, "").equals("卡拉巴赫")
            && names.get("soccer.6648", 1, "").equals("捷克斯洛伐克")
            && names.nationalTeam("6648"),
        "translated opponents and historical national teams");
    check(
        names.searchText("基辅迪纳摩").equals("Dynamo Kyiv")
            && names.get("soccer.99999999", 1, "New club").equals("New club"),
        "Chinese lookup and unknown club fallback");
    for (String id :
        new String[] {"363", "382", "186", "185", "111", "110", "9720", "104", "1068", "83", "86"})
      for (int y = 1996; y <= 2026; y++) {
        String logo = ClubMarks.season(id, y);
        if (logo == null) continue;
        check(
            ClubMarks.matches(logo, id)
                && SeasonMarks.resource(logo).startsWith("club_" + id + "_")
                && LogoCache.accepts(logo)
                && (Web.allowed(logo, true) || logo.equals("crest:club_185_1996")),
            "mapped season " + id + "/" + y);
      }
  }

  private void checkArchive(Catalog names) throws Exception {
    Match.Team club = team(names, "515");
    Match.Team tirana = FootballCrests.competition(CHAMPIONS, club, 2006);
    Match.Team dinamo = FootballCrests.competition(CHAMPIONS, club, 2009);
    check(
        tirana.zh.equals("地拉那")
            && dinamo.zh.equals("地拉那迪纳摩")
            && !dinamo.logo.equals(tirana.logo)
            && FootballCrests.competition(EUROPA, club, 2006) == club
            && FootballCrests.competition(CHAMPIONS, club, 2008) == club,
        "same provider ID in different qualifying ties");
    check(
        Subject.decode(new Subject(CHAMPIONS, tirana, null).encode(), names)
                .team
                .en
                .equals("KF Tirana")
            && names.badge(PREMIER, "515", tirana.logo).isEmpty(),
        "restore only the matching competition");
    Match.Team borac = team(names, "6948");
    check(
        FootballCrests.game(CHAMPIONS, borac, Dates.parse("2011-07-20T17:00Z"), 2011)
                .zh
                .equals("巴尼亚卢卡战士")
            && FootballCrests.competition(CHAMPIONS, borac, 2013) == borac,
        "preserve the correct Borac");
    String city = ClubMarks.season("382", 2016);
    check(
        FootballCrests.game(CHAMPIONS, team(names, "382"), Dates.parse("2016-06-30T18:00Z"), 2016)
                .logo
                .equals(ClubMarks.current("382"))
            && !FootballCrests.game(
                    CHAMPIONS, team(names, "382"), Dates.parse("2016-08-01T00:00Z"), 2015)
                .logo
                .equals(ClubMarks.current("382"))
            && city.equals(
                FootballCrests.game(
                        CHAMPIONS, team(names, "382"), Dates.parse("2016-03-15T19:45Z"), 2015)
                    .logo),
        "UEFA edition boundaries use the opening year including early qualifiers");
    Set<String> keys = new HashSet<>();
    int archive = 0;
    for (String line : Files.readAllLines(TestData.root.resolve("tools/beta_crests.tsv"))) {
      String[] field = line.split("\\t");
      String key = field[0];
      check(
          keys.add(key) && field[2].matches("[0-9a-f]{64}") && field[3].startsWith("https://"),
          "unique source " + key);
      if (key.startsWith("flag_")) {
        check(
            key.equals(SeasonMarks.resource(field[3]))
                && LogoCache.accepts(field[3])
                && !LogoCache.accepts(field[3] + "?unexpected=1"),
            "Dated flag " + key);
        continue;
      }
      if (key.startsWith("league_")) {
        check(
            key.equals(CompetitionMarks.resource(field[3])) && LogoCache.accepts(field[3]),
            "competition emblem " + key);
        continue;
      }
      if (key.startsWith("nba_")) {
        int begin = Integer.parseInt(key.substring(8));
        for (int y = begin + 1; y <= Integer.parseInt(field[1]); y++)
          if (!keys.add(key.substring(0, 8) + y))
            throw new AssertionError("overlapping season " + key);
        continue;
      }
      String[] parts = key.split("_");
      String id = parts[1];
      String ref = ClubMarks.current(id);
      if (parts.length == 3) {
        if (parts[2].equals("dark")) ref = ref.replace("/500/", "/500-dark/");
        else ref = ClubMarks.season(id, Integer.parseInt(parts[2]));
      }
      check(
          key.equals(SeasonMarks.resource(ref)) && LogoCache.accepts(ref),
          "resolve exact club and edition " + key);
      if (ClubMarks.championsOnly(ref)) {
        check(
            field[3].equals(ref)
                && field[2].equals(ClubMarks.digest(ref))
                && Web.allowed(ref, true)
                && !LogoCache.accepts(ref + "?unexpected=1"),
            "bind missing badge to reviewed file " + key);
        archive++;
      }
    }
    Set<String> competitions = new HashSet<>();
    for (League league : League.values()) {
      String key = CompetitionMarks.resource(CompetitionMarks.fallback(league, false));
      check(competitions.add(key), "unique artwork per competition " + league);
      for (boolean dark : new boolean[] {false, true}) {
        String url = CompetitionMarks.fallback(league, dark);
        String resource = SeasonMarks.resource(url);
        check(
            LogoCache.accepts(url)
                && keys.contains(resource)
                && (key.equals(resource) || dark && (key + "_dark").equals(resource))
                && CompetitionMarks.resource(url + "&unexpected=1") == null,
            "packaged, exact competition artwork " + league + " " + dark);
      }
    }
    check(archive >= 63, "archived qualifying and group badges included");
    for (String opaque : new String[] {"2712", "5252", "6733", "303"}) {
      String original = team(names, opaque).logo;
      String replacement = names.badge(CHAMPIONS, opaque, original);
      check(
          !original.equals(replacement)
              && Web.allowed(replacement, true)
              && LogoCache.accepts(replacement)
              && ClubMarks.digest(replacement) != null
              && SeasonMarks.resource(replacement).equals(SeasonMarks.resource(original))
              && names.badge(CHAMPIONS, "382", replacement).isEmpty()
              && names.badge(NBA, opaque, replacement).isEmpty()
              && names.badge(CHAMPIONS, opaque, city).isEmpty(),
          "transparent replacement tied to the correct club " + opaque);
    }
    for (int id = 1; id <= 30; id++) {
      Match.Team t = Subject.team(String.valueOf(id), "Team", "球队", "T", "");
      for (int y = 1984; y <= 2026; y++) {
        String ref = HistoricalTeams.season(t, y).logo;
        if (!ref.isEmpty())
          check(keys.contains(SeasonMarks.resource(ref)), "omitted NBA mark " + id + " " + y);
      }
    }
  }
}
