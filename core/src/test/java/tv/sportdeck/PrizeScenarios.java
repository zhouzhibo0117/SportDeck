package tv.sportdeck;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** One record per competition, award and season. Winners sharing a prize use the same edition. */
final class PrizeScenarios {
  private int checks;
  private final Set<String> seen = new TreeSet<>();

  private void check(boolean ok, String name) {
    if (!ok) throw new AssertionError(name);
    checks++;
  }

  private void edition(League league, AwardType type, int year, PrintStream report) {
    String key = league.key + "/" + type + "/" + year;
    if (!seen.add(key)) return;
    String url = PrizeArt.image(league, type, year);
    Archive.Award a = Archive.Award.season(league, type, year);
    check(HonourArt.image(a).equals(url) && (url.isEmpty() || PrizeArt.lookup(url) != null), key);
    check((type == AwardType.TITLE) == !a.competition.isEmpty(), "Personal/team " + key);
    if (report != null)
      report.println(
          String.join(
              "\t",
              league.key,
              league.zh,
              league.en,
              type.name(),
              type.text(false, league),
              type.text(true, league),
              Integer.toString(year),
              url.isEmpty() ? "" : PrizeArt.lookup(url).resource,
              url));
  }

  int run(PrintStream report) throws Exception {
    Catalog c = TestData.catalog();
    Set<PrizeArt> pack = EnumSet.noneOf(PrizeArt.class);
    for (String line : Files.readAllLines(TestData.root.resolve("tools/beta_prizes.tsv"))) {
      String[] cols = line.split("\t");
      PrizeArt p = PrizeArt.lookup(cols[2]);
      check(
          p != null && pack.add(p) && p.resource.equals(cols[0]) && p.digest.equals(cols[1]),
          cols[0]);
      check(
          Web.allowed(p.url, true)
              && !Web.allowed(p.url, false)
              && LogoCache.accepts(p.url)
              && !Web.allowed(p.url + "?other", true),
          p.name());
      CrestIndex index = new CrestIndex(n -> p.resource.equals(n) ? 89 : 0);
      check(index.id(p.url, false) == 89 && index.id(p.url, true) == 89, p.name());
      index.unavailable(p.url, 89);
      check(index.id(p.url, true) == 0 && index.id(p.url, false) == 0, "Offline fallback");
      try {
        SeasonMarks.verify(p.url, new byte[] {2, 4});
        throw new AssertionError("Unverified " + p.name());
      } catch (Web.MissingImage expected) {
        checks++;
      }
    }
    check(pack.size() == PrizeArt.values().length, "Missing private trophy");
    for (League league : League.ALL) {
      for (DataIndex.Entry e : c.champions(league))
        edition(league, AwardType.TITLE, Integer.parseInt(e.year), report);
      for (int year : c.awardYears(league)) {
        String[] fields = c.awards(league, year);
        for (int i = 1; i < fields.length; i++)
          edition(
              league,
              AwardType.valueOf(fields[i].substring(0, fields[i].indexOf('='))),
              year,
              report);
      }
    }
    check(seen.size() == 3753, "Review coverage and update PRIZES.md when records change");
    expect(League.NBA, AwardType.MVP, 1985, null);
    expect(League.NBA, AwardType.MVP, 1998, PrizeArt.NBA_MVP_CLASSIC);
    expect(League.NBA, AwardType.MVP, 2022, PrizeArt.NBA_MVP_CLASSIC);
    expect(League.NBA, AwardType.MVP, 2023, PrizeArt.NBA_MVP);
    expect(League.NBA, AwardType.TITLE, 1976, null);
    expect(League.NBA, AwardType.TITLE, 2021, PrizeArt.NBA_CLASSIC);
    expect(League.NBA, AwardType.TITLE, 2022, PrizeArt.NBA);
    expect(League.NBA, AwardType.FMVP, 2021, null);
    expect(League.NBA, AwardType.FMVP, 2022, PrizeArt.NBA_FMVP);
    expect(League.NBA, AwardType.STOP1, 1998, null);
    expect(League.NBA, AwardType.CUP, 2024, PrizeArt.NBA_CUP);
    expect(League.WORLD, AwardType.TITLE, 1970, null);
    expect(League.WORLD, AwardType.TITLE, 1974, PrizeArt.WORLD);
    expect(League.CLUB_WORLD, AwardType.BALL, 2022, null);
    expect(League.LIGUE_1, AwardType.TITLE, 2024, PrizeArt.LIGUE_1_HEXAGOAL);
    expect(League.LIGUE_1, AwardType.TITLE, 2025, PrizeArt.LIGUE_1);
    expect(League.LIGUE_2, AwardType.TITLE, 2024, null);
    expect(League.LIGUE_2, AwardType.TITLE, 2025, PrizeArt.LIGUE_2);
    expect(League.SERIE_B, AwardType.TITLE, 2025, null);
    expect(League.AMERICAS, AwardType.TITLE, 2016, null);
    expect(League.AMERICAS, AwardType.TITLE, 2019, PrizeArt.AMERICAS_CLASSIC);
    expect(League.EURO, AwardType.BEST, 2020, null);
    expect(League.EURO, AwardType.BEST, 2024, PrizeArt.EURO_BEST);
    expect(League.LIGA, AwardType.BEST, 0, null);
    check(
        HonourArt.image(new Archive.Award(AwardType.MVP, "2022/23", "", "", 1))
            .equals(PrizeArt.NBA_MVP.url),
        "Use season end");
    check(
        HonourArt.image(new Archive.Award(AwardType.MVP, "", "", "", 1)).isEmpty(), "Unknown year");
    check(
        HonourArt.image(new Archive.Award("Ballon d’Or", "2024", "", "")).equals(HonourArt.BALLON),
        "Independent honour");
    check(
        HonourArt.image(new Archive.Award("Golden Ball", "2024", "", "")).isEmpty(),
        "Ambiguous prize");
    return checks;
  }

  private void expect(League league, AwardType kind, int year, PrizeArt prize) {
    check(
        PrizeArt.image(league, kind, year).equals(prize == null ? "" : prize.url),
        league + "/" + kind + "/" + year);
  }

  public static void main(String[] args) throws Exception {
    new PrizeScenarios().run(System.out);
  }
}
