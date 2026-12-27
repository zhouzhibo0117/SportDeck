package tv.sportdeck;

import java.nio.file.*;
import java.util.*;

/** Exercise season boundaries, warm-cache theme changes, and private packs missing a variant. */
final class CrestIndexScenarios {
  private int checks;

  private void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
    checks++;
  }

  private static Match.Team season(int id, int end) {
    return HistoricalTeams.season(Subject.team(String.valueOf(id), "Team", "球队", "", ""), end);
  }

  int run() throws Exception {
    Map<String, String[]> base = new HashMap<>();
    for (String row : Files.readAllLines(TestData.root.resolve("tools/beta_crests.tsv"))) {
      String[] parts = row.split("\t");
      base.put(parts[0], parts);
    }
    Set<String> local = new HashSet<>();
    for (String[] spec : base.values()) {
      if (!spec[0].startsWith("nba_")) continue;
      for (int y = Integer.parseInt(spec[0].substring(8)); y <= Integer.parseInt(spec[1]); y++)
        check(local.add(spec[0].substring(0, 8) + y), "Overlapping season " + spec[0] + " " + y);
    }
    for (int id = 1; id <= 30; id++)
      for (HistoricalTeams.Era era : HistoricalTeams.eras("" + id))
        for (int year = era.first; year <= era.last; year++) {
          String key = SeasonMarks.resource(season(id, year).logo);
          check(local.remove(key), "No local artwork for " + key);
        }
    check(local.isEmpty(), "Artwork outside historical periods " + local);
    Set<String> names = new HashSet<>();
    for (String row : Files.readAllLines(TestData.root.resolve("tools/beta_night.tsv"))) {
      String[] parts = row.split("\t");
      String name = parts[0];
      String[] art = base.get(name);
      check(
          art != null && names.add(name) && parts[1].matches("[a-f0-9]{64}"), "Night key " + name);
      String source = parts[2];
      if (source.startsWith("https://")) {
        check(
            name.startsWith("nba_")
                && art[1].equals("2026")
                && source.matches(
                    "https://cdn[.]nba[.]com/logos/nba/16106127[0-9]{2}/global/D/logo[.]svg"),
            "Only a matching, still-used NBA design may take the league dark SVG");
      } else if (source.startsWith("ink:")) {
        check(
            art[3].endsWith(".png")
                && art[2].equals(parts[1])
                && source.matches("ink:[a-f0-9]{6}=[a-f0-9]{6}@[0-9]{1,2}"),
            "Pinned club ink " + name);
      } else {
        check(
            art[3].endsWith(".svg")
                && source.matches("[0-9,-]+=[a-f0-9]{6}( [0-9,-]+=[a-f0-9]{6})*"),
            "Pinned period palette " + name);
      }
    }
    check(
        names.containsAll(
            Arrays.asList(
                "nba_chi_1967", "nba_cha_2005", "nba_cha_2008", "nba_uta_2023", "club_363_2000")),
        "Night editions for dark wordmarks and monochrome silhouettes");
    for (int id : new int[] {10, 12, 22, 4, 14}) {
      String ref = season(id, 2016).logo;
      String verified = SeasonMarks.preferred(ref);
      check(verified != null && !verified.equals(ref), "transparent source for " + id);
      check(
          SeasonMarks.source(ref, false, s -> false).equals(verified), "no white thumbnail " + id);
      check(
          SeasonMarks.source(ref, true, s -> true).equals(verified),
          "no downgrade on network failure " + id);
      String night = SeasonMarks.night(ref);
      check(
          SeasonMarks.source(ref, true, s -> false).equals(night == null ? verified : night),
          "dark priority " + id);
    }
    List<String> requests = new ArrayList<>();
    CrestIndex index =
        new CrestIndex(
            name -> {
              requests.add(name);
              switch (name) {
                case "crest_nba_cha_2012_night":
                  return 101;
                case "crest_nba_cha_2012":
                  return 102;
                case "crest_nba_cho_2015":
                  return 103;
                case "crest_club_363_2000_night":
                  return 104;
                default:
                  return 0;
              }
            });
    String cats = season(30, 2012).logo, hornets = season(30, 2015).logo;
    check(
        index.id(cats, false) == 102
            && index.id(cats, true) == 101
            && index.id(cats, false) == 102
            && index.id(cats, true) == 101
            && requests.size() == 2,
        "Cache the two resources independently");
    Set<String> sizes = new HashSet<>();
    for (int id : new int[] {101, 102})
      for (int w : new int[] {128, 512}) sizes.add(index.key(cats, id, w));
    check(sizes.size() == 4, "Separate night and ordinary rows and profiles");
    check(
        index.id(hornets, true) == 103
            && index.id(hornets, false) == 103
            && index.id(hornets, true) == 103
            && requests.size() == 4,
        "Share normal Hornets art when night variant is absent");
    check(
        index.id(ClubMarks.season("363", 2002), true) == 104
            && index.id(ClubMarks.season("363", 2004), true) == 0,
        "Keep the historical Chelsea design within its edition");
    index.unavailable(cats, 101);
    check(
        index.id(cats, true) == 102
            && index.id(cats, false) == 102
            && index.key(cats, 102, 512).equals(cats),
        "Unsupported dark drawable falls back to the same year");
    index.unavailable(cats, 102);
    check(
        index.id(cats, true) == 0 && index.id(cats, false) == 0,
        "Return to normal source fallback");
    requests.clear();
    check(
        index.id(cats + "?wrong=1", true) == 0
            && index.id("file:///tmp/crest", true) == 0
            && requests.isEmpty(),
        "Do not derive drawable names from untrusted text");
    // Replay every provider mapping including dark aliases, alternate hosts and national flags.
    Set<String> sources = new HashSet<>(), urls = new HashSet<>();
    for (String row : Files.readAllLines(TestData.root.resolve("tools/crest_sources.tsv"))) {
      String[] fields = row.split("\t");
      String name = fields[0], url = fields[2];
      check(
          sources.add(name) && urls.add(url) && name.equals(CrestIndex.provider(url)),
          "Provider identity " + name);
      check(fields[1].matches("[a-f0-9]{64}"), "Missing source digest " + name);
      CrestInk ink = CrestInk.find(url);
      boolean separate = !fields[3].equals("-");
      check(
          separate == (ink != null) && (!separate || ink.hash.equals(fields[1])),
          "Provider night edition " + name);
      CrestIndex exact =
          new CrestIndex(
              key ->
                  key.equals("snapshot_" + name)
                      ? 1
                      : separate && key.equals("snapshot_" + name + "_night") ? 2 : 0);
      check(
          exact.id(url, false) == 1
              && exact.id(url, true) == (separate ? 2 : 1)
              && exact.id(url + "?year=1996", false) == 0,
          "Offline lookup " + name);
    }
    String provider = "https://a.espncdn.com/i/teamlogos/";
    for (String bad :
        new String[] {
          "nba/500/tor.dark.png",
          "soccer/500/../12.png",
          "nba/500/tor_dark.png",
          "countries/500/fifa.armenia.png#other",
          "soccer/100/12.png"
        }) check(CrestIndex.provider(provider + bad) == null, "Non-canonical badge " + bad);
    check(
        !CrestIndex.provider(provider + "soccer/500/12.png")
            .equals(CrestIndex.provider(LogoCache.TEAM_BASE + "12.png")),
        "Keep providers distinct");
    for (String key : new String[] {"nba_lac_2021", "nba_lac_2026"}) {
      Match.Team team =
          HistoricalTeams.stint(
              Subject.team("12", "LA Clippers", "快船", "LAC", ""),
              key.endsWith("2021") ? "2019-2021" : "2022-2026");
      check(key.equals(SeasonMarks.resource(team.logo)), "Kawhi Leonard " + key);
    }
    return checks;
  }
}
