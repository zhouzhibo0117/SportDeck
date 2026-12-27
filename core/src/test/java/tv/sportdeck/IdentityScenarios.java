package tv.sportdeck;

import static tv.sportdeck.League.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.json.*;

/** Identity, display and translation tests shared with the Android fixture suite. */
final class IdentityScenarios {
  private int checks;

  private void check(boolean pass, String what) {
    if (!pass) throw new AssertionError(what);
    checks++;
  }

  private Match.Player person(Catalog c, League l, String id, String name, int year) {
    return PlayerNames.at(l, c.player(l, id, name, name, "", "", "", new String[0]), year, 0);
  }

  private void change(Catalog c, String id, String old, String next, int year, String date) {
    Match.Player p = person(c, NBA, id, next, 0);
    long when = Dates.parse(date + "T00:00Z");
    check(
        when > 0
            && PlayerNames.at(NBA, p, year, when - 1).en.equals(old)
            && PlayerNames.at(NBA, p, year - 1, when).en.equals(next),
        "Match date " + id);
    check(
        person(c, NBA, id, next, year - 1).en.equals(old)
            && person(c, NBA, id, old, year).en.equals(next),
        "Season " + id);
  }

  int run(Catalog c) throws Exception {
    Set<String> countries = new HashSet<>(), flags = new HashSet<>(), keys = new HashSet<>();
    for (String line : Files.readAllLines(TestData.root.resolve("app/src/main/assets/names.tsv"))) {
      String[] f = line.split("\t", -1);
      check(keys.add(f[0]), "Duplicate catalog key " + f[0]);
      if (f[0].startsWith("national.soccer.")) {
        String id = f[0].substring("national.soccer.".length());
        check(countries.add(f[1]), "Shared country code " + f[1]);
        check(
            c.get("country." + f[1], 1, "").equals(c.get("soccer." + id, 1, "")),
            "Nationality " + id);
        String url = c.badge(WORLD, id, "");
        check(url.isEmpty() || flags.add(url), "Shared flag " + id);
      }
      if (f[0].startsWith("code.soccer."))
        check(f[1].matches("[A-Z0-9]{2,5}"), "Unsupported code " + f[1]);
      if (f[0].startsWith("spelling.")) {
        String[] k = f[0].split("[.]");
        for (int i = 2; i < f.length; i++)
          check(
              person(c, k[1].equals("nba") ? NBA : PREMIER, k[2], f[i], 0).en.equals(f[1]),
              "Spelling " + f[0] + " " + f[i]);
      }
    }
    check(
        ClubMarks.forDark("28", c.badge(NBA, "28", "")).endsWith("/500-dark/tor.png")
            && ClubMarks.forDark("28", EarlyBasketball.team(c, "28", 2015).logo)
                .equals(EarlyBasketball.team(c, "28", 2015).logo),
        "Dark assets limited to exact sources");
    check(
        SeasonAwards.team(c, League.BUNDESLIGA_2, "2997", 2010).logo.isEmpty()
            && SeasonAwards.team(c, League.BUNDESLIGA_2, "2997", 2011).logo.endsWith("8396.png"),
        "Aachen cutoff");
    change(c, "4145", "Lew Alcindor", "Kareem Abdul-Jabbar", 1972, "1971-07-01");
    change(c, "619", "Akeem Olajuwon", "Hakeem Olajuwon", 1991, "1991-03-09");
    change(c, "1", "Chris Jackson", "Mahmoud Abdul-Rauf", 1994, "1993-07-07");
    change(c, "25", "Ron Artest", "Metta World Peace", 2012, "2011-09-16");
    change(c, "6447", "Enes Kanter", "Enes Kanter Freedom", 2022, "2021-11-29");
    change(c, "4961", "Lloyd Free", "World B. Free", 1982, "1981-12-08");
    change(c, "3611", "Brian Williams", "Bison Dele", 1999, "1998-11-16");
    check(
        Catalog.full(PREMIER, "20874", "Olympique d\"Alès").equals("Olympique d'Alès"),
        "Apostrophe");
    check(
        c.clubBadge(PREMIER, "10232").isEmpty()
            && c.badge(PREMIER, "10232", "https://a.espncdn.com/i/teamlogos/soccer/500/10232.png")
                .isEmpty()
            && c.clubBadge(PREMIER, "384").endsWith("/384.png"),
        "Verified CDN");
    check(
        c.badge(WORLD, "446", "https://a.espncdn.com/i/teamlogos/countries/500/ser.png")
                .equals(FootballCrests.UNION)
            && c.code(WORLD, "446", "SER").equals("SCG"),
        "2006 Serbia and Montenegro");
    check(
        FootballAward.team(c, WORLD, "6647", 1930).logo.equals(FootballCrests.KINGDOM)
            && FootballAward.team(c, WORLD, "6647", 1990).logo.endsWith("/yug.png")
            && FootballAward.team(c, WORLD, "6647", 1998).logo.equals(FootballCrests.UNION),
        "Three flag periods");
    check(countries.size() >= 223, "Country inventory");
    check(
        c.badge(WORLD, "6680", "").endsWith("/ussr.png") && c.code(WORLD, "6680", "").equals("URS"),
        "USSR");
    check(c.badge(WORLD, "6648", "").endsWith("/czk.png"), "Czechoslovakia");
    check(
        c.code(CHAMPIONS, "132", "MUN").equals("FCB")
            && c.code(CHAMPIONS, "989", "FCB").equals("BAS"),
        "Bayern, Basel and Manchester United");
    check(
        c.code(NBA, "9", "GS").equals("GSW") && c.badge(NBA, "9", "").endsWith("/gs.png"),
        "GSW art and display code");
    check(
        person(c, NBA, "4145", "Kareem Abdul-Jabbar", 1971).en.equals("Lew Alcindor")
            && person(c, NBA, "4145", "Lew Alcindor", 1972).en.equals("Kareem Abdul-Jabbar"),
        "Alcindor boundary");
    check(
        person(c, PREMIER, "4145", "Kareem Abdul-Jabbar", 1971).en.equals("Kareem Abdul-Jabbar")
            && person(c, NBA, "4145", "Another Athlete", 1971).en.equals("Another Athlete"),
        "No cross-sport or ID-only change");
    check(
        person(c, NBA, "25", "Metta World Peace", 2009).en.equals("Ron Artest")
            && person(c, NBA, "25", "Ron Artest", 2012).shortEn.equals("World Peace"),
        "Artest timeline");
    check(
        person(c, PREMIER, "134947", "Kevin De Bruyne", 2025).shortEn.equals("De Bruyne")
            && person(c, NBA, "4277961", "Jaren Jackson Jr", 2024).shortEn.equals("Jackson"),
        "Compound names and suffix");
    check(
        SeasonAwards.team(c, NBA, "12", 2015).en.equals("Los Angeles Clippers")
            && SeasonAwards.team(c, NBA, "12", 2016).en.equals("LA Clippers"),
        "Clippers change");
    check(
        SeasonAwards.team(c, MLS, "190", 2005).en.equals("MetroStars")
            && SeasonAwards.team(c, MLS, "190", 2006).en.equals("New York Red Bulls"),
        "MLS change");
    check(
        StandingLanguage.group(" UEFA CHAMPIONS LEAGUE - GROUP A ", false).equals("A 组")
            && StandingLanguage.group(" GROUP A ", true).equals("Group A"),
        "Group variants");
    check(
        StandingLanguage.note("Relegation play-off", false, "").equals("保级附加赛")
            && StandingLanguage.note("Relegation play-off", true, "").equals("Relegation play-off"),
        "Play-off");
    check(
        AwardType.DEF.text(true, MLS).equals("Defender of the Year")
            && AwardType.DEF.text(true, NBA).equals("Defensive Player of the Year"),
        "Sport-specific awards");
    int inter = 0;
    for (int y : new int[] {2003, 2005, 2006})
      for (Rankings.Metric m :
          new Rankings.Metric[] {Rankings.Metric.GOALS, Rankings.Metric.ASSISTS}) {
        Rankings r = LeaderHistory.get(c, CHAMPIONS, m, y);
        if (r != null)
          for (Rankings.Page pg : r.pages)
            for (Rankings.Row a : pg.rows) {
              check(!a.team.id.equals("8258"), "Milan and Baku");
              if (a.team.id.equals("110")) inter++;
            }
      }
    check(inter >= 8, "Missing Inter records");
    return checks;
  }
}
