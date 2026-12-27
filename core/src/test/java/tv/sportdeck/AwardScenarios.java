package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** Audit every bundled award row and the join to the independent champions table offline. */
final class AwardScenarios {
  private int checks;
  private final Deck d = new Deck(new Boards());
  private final SeasonAwards a = d.data.awards;

  private void check(boolean condition, String what) {
    if (!condition) throw new AssertionError(what + " " + a.league + "/" + a.year);
    checks++;
  }

  int run(TestData data, DesktopSurface surface) {
    d.catalog = data.names;
    d.page = Deck.Page.RANKINGS;
    d.navigation = false;
    int editions = 0, people = 0, linked = 0, football = 0, archived = 0;
    Map<String, List<Archive.Award>> nba = new HashMap<>();
    for (League league : League.ALL) {
      d.browse.enter(league);
      if (!d.data.titles()) {
        check(BracketSeason.qualifiers(league), "missing competition");
        continue;
      }
      List<DataIndex.Entry> teams = d.data.index.winners();
      if (league.key.endsWith(".2"))
        check(teams.size() == (league == League.CHAMPIONSHIP ? 22 : 20), "tier two titles");
      for (int year : data.names.awardYears(league)) {
        d.browse.chooseSeason(year);
        a.open();
        check(year == a.year && !a.rows.isEmpty(), "selected edition");
        Set<String> names = new HashSet<>();
        for (SeasonAwards.Row row : a.rows) {
          if (row.type == AwardType.TITLE) {
            check(
                row.subject.player == null && row.subject.league == league,
                "title must belong to team");
            continue;
          }
          check(!row.name.isEmpty() && names.add(row.type + "/" + row.name), "unique honoree");
          check(row.type.group > 0 && !row.name.contains("~"), "valid honour");
          if (league == League.NBA && row.type != AwardType.COACH && row.type != AwardType.EXEC) {
            String alias = row.type.text(true).replace('-', ' ').toUpperCase(Locale.ROOT);
            check(PlayerHonours.nbaType(alias) == row.type, "NBA individual award alias " + alias);
            if (row.subject != null)
              nba.computeIfAbsent(row.subject.player.id, ignored -> new ArrayList<>())
                  .add(new Archive.Award(alias, "" + year, "", ""));
          }
          if (row.subject != null) {
            check(
                row.subject.valid()
                    && row.subject.league == league
                    && row.subject.team != null
                    && row.subject.player.en.equals(row.name),
                "athlete link");
            linked++;
          }
          if (!league.basketball() && row.type != AwardType.COACH) {
            check(
                (row.subject != null) != !row.local.isEmpty(),
                "each football player has one destination");
            if (row.subject == null) {
              WinnerCard card = new WinnerCard(a, row);
              FootballAward detail = card.selected();
              check(
                  detail.type == row.type
                      && detail.year == year
                      && detail.name.equals(row.name)
                      && detail.team(d.catalog) != null,
                  "right archive identity");
              archived++;
            } else {
              check(
                  !PlayerHonours.read(data.names, league, row.subject.player.id).isEmpty(),
                  "individual honour on profile");
              football++;
            }
          }
          people++;
        }
        editions++;
        if (league == League.NBA)
          check(count(AwardType.ALL1) >= 5 && count(AwardType.ALL2) >= 5, "All-NBA teams");
        if (league == League.PREMIER && year == 1998)
          check(count(AwardType.BOOT) == 3, "shared Golden Boot");
        if (league == League.NBA && year == 1999)
          check(count(AwardType.STAR) == 0, "no All-Star Game");
        if (league == League.NBA && year == 2000) check(count(AwardType.ROY) == 2, "co-rookies");
        if (count(AwardType.XI) != 0) check(count(AwardType.XI) == 11, "football XI");
      }
    }
    for (Map.Entry<String, List<Archive.Award>> player : nba.entrySet()) {
      Directory.Entry e = new Directory.Entry(League.NBA, data.deck.hero().home, null);
      PlayerHonours.merge(e, PlayerHonours.read(data.names, League.NBA, player.getKey()));
      int count = e.honours.total();
      check(
          count >= player.getValue().size(), "all linked NBA awards on profile " + player.getKey());
      PlayerHonours.merge(e, player.getValue());
      check(
          e.honours.total() == count,
          "replaying every linked NBA award as an alias " + player.getKey());
    }
    check(football >= 403 && football + archived >= 501, "football coverage");
    for (boolean en : new boolean[] {false, true}) {
      d.english = en;
      d.appearance = en ? 1 : 2;
      d.browse.enter(League.LIGA);
      d.browse.chooseSeason(1953);
      a.open();
      for (int i = 0; i < a.rows.size(); i++)
        if (a.rows.get(i).name.equals("Telmo Zarra")) a.at = i;
      a.input(OK);
      check(a.archive != null && a.archive.selected().year == 1953, "early Pichichi profile");
      new DeckPainter(surface, d, data.now).draw();
      check(surface.focusCount == 1 && surface.balanced(), "archive focus");
      surface.textBounds.check(164, 954);
      a.input(DOWN);
      check(a.archive.selected().year < 1953, "award history order");
      a.input(BACK);
      check(a.archive == null && a.rows.get(a.at).name.equals("Telmo Zarra"), "archive return");
    }
    check(editions >= 348 && people >= 3318 && linked >= 2262, "catalog coverage");
    d.browse.enter(League.NBA);
    for (boolean en : new boolean[] {false, true}) {
      d.english = en;
      d.largeRankings(en);
      d.appearance = en ? 1 : 2;
      d.reduceMotion = en;
      d.browse.chooseSeason(2024);
      a.open();
      for (int i = 0; i < a.rows.size(); i += d.data.pageSize()) {
        a.at = i;
        new DeckPainter(surface, d, data.now).draw();
        check(surface.focusCount == 1 && surface.balanced(), "single recipient focus");
        surface.textBounds.check(164, 954);
      }
      d.browse.chooseSeason(2027);
      a.open();
      check(a.rows.isEmpty() && a.header == 0, "no invented current award");
      new DeckPainter(surface, d, data.now).draw();
      check(surface.focusCount == 1 && surface.balanced(), "empty season focus");
      a.input(OK);
      check(
          d.menu.active() && d.menu.items.get(d.menu.cursor).current,
          "missing year still selectable");
      d.menu.choose(1);
      check(a.year == 2026 && d.browse.season == 2027, "return from empty year");
    }
    return checks;
  }

  private int count(AwardType type) {
    int total = 0;
    for (SeasonAwards.Row r : a.rows) if (r.type == type) total++;
    return total;
  }
}
