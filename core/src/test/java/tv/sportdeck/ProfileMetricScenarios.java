package tv.sportdeck;

import java.util.*;

final class ProfileMetricScenarios {
  private int checks;

  private void check(boolean valid, String issue) {
    if (!valid) throw new AssertionError(issue);
    checks++;
  }

  int run() throws Exception {
    TestData t = new TestData();
    Deck d = t.deck;
    DesktopSurface s = new DesktopSurface();
    for (String id : new String[] {"312146", "323790", "3936299"}) {
      Profile p = Profile.parse(TestData.bytes("profile-" + id), id, t.names);
      boolean nba = id.equals("3936299"), keeper = id.equals("323790");
      League l = nba ? League.NBA : keeper ? League.BUNDESLIGA : League.LIGA;
      String club = nba ? "7" : keeper ? "132" : "93";
      d.openDirectory(
          l,
          Subject.team(club, p.team, p.teamZh, "", ""),
          new Match.Player(id, p.name, p.name, "7", p.position, "", new String[0]));
      Directory.Entry e = d.directory.current;
      d.profileCache.put(e.key, p);
      e.bio = new Archive.Bio();
      check(p.columns.size() == (nba ? 4 : 5), "Grouped appearance counts");
      if (!nba) check(p.columns.get(1).value.equals(keeper ? "1" : "4"), "Substitute appearances");
      else check(p.columns.get(3).value.equals("49.9%"), "FG% unit");
      for (int n = 0; n <= 4; n++) {
        if (n > 0) {
          e.bio.clubs.add(new CareerTeams.Stint(e.team, "2017-2019", l));
          if (!nba)
            e.bio.national.add(
                new CareerTeams.Stint(
                    Subject.team("164", "Spain", "西班牙", "ESP", ""), "2022-2026", League.EURO));
          e.cursor[0] = n - 1;
          e.career.column = nba ? Archive.Side.CLUB : Archive.Side.NATIONAL;
        }
        for (boolean en : new boolean[] {true, false})
          for (int look : new int[] {1, 2}) {
            d.english = en;
            d.appearance = look;
            d.effects = 1;
            s.labels.clear();
            new DeckPainter(s, d, t.now).draw();
            for (ProfileLabels.Metric m : p.columns)
              check(
                  s.labels.contains(m.label(en, false)) && s.labels.contains(m.value),
                  "Lost stat " + id + " " + n + " " + m.label(en, false) + " " + m.value);
            check(
                s.labels.stream()
                    .noneMatch(v -> v.contains("START (SUB)") || v.contains("LALIGA Stats")),
                "Untranslated raw statistics");
          }
      }
      if (id.equals("312146")) {
        Archive.Season row =
            new Archive.Season(2026, "2026-27", p.team, p.teamZh, l.key, new String[0]);
        row.teamId = club;
        e.history.add(row);
        check(ProfileLabels.overview(p, e, true).contains(p.team), "Confirmed club with season");
        check(ProfileLabels.overview(p, e, false).contains(p.teamZh), "Localized club with season");
        row.combined = true;
        check(!ProfileLabels.overview(p, e, true).contains(p.team), "No team on traded totals");
        row.combined = false;
        row.teamId = "83";
        check(!ProfileLabels.overview(p, e, true).contains(p.team), "Do not join by name");
        e.history.clear();
      }
      e.forEdition(2020);
      s.labels.clear();
      new DeckPainter(s, d, t.now).draw();
      check(
          s.labels.stream().noneMatch(v -> v.contains("2026/27")),
          "Current stats on a historical profile");
      d.directory.current = null;
    }
    check(
        ProfileLabels.title("2026-27 LALIGA Stats", true).equals("2026/27  ·  LaLiga"),
        "English LaLiga");
    check(
        ProfileLabels.title("2026-27 LALIGA Stats", false).equals("2026/27  ·  西甲"),
        "Chinese LaLiga");
    check(
        ProfileLabels.title("2024 UEFA European Championship Stats", true).contains("2024"),
        "Single-year competition");
    for (String v : new String[] {"13 (4)", "0 (0)", "13", "–", "3 (–)", "13 (4) 2"}) {
      Profile p =
          Profile.parse(
              ("{athlete:{id:12,statsSummary:{statistics:[{name:'starts-subIns',displayValue:'"
                      + v
                      + "'}]}}}")
                  .getBytes("UTF-8"),
              "12",
              t.names);
      boolean pair = v.equals("13 (4)") || v.equals("0 (0)");
      check(
          pair
              ? p.columns.size() == 2 && p.columns.get(0).value.equals(v.split(" ")[0])
              : p.columns.size() == 1 && p.columns.get(0).value.equals(v),
          "Safe split " + v);
    }
    String flag = "https://a.espncdn.com/i/teamlogos/countries/500/esp.png";
    check(
        t.names.nationalLabel("Spain U23", "Spain U23", flag).equals("西班牙 U23"),
        "Age group retained");
    check(
        t.names.nationalLabel("Portugal U17", "Portugal U17", flag).equals("Portugal U17"),
        "Mismatched flag");
    check(
        Formation.role("M", false).equals("中场") && Formation.role("M", true).equals("M"),
        "Soccer position");
    return checks;
  }
}
