package tv.sportdeck;

import static tv.sportdeck.Archive.Side.NATIONAL;
import static tv.sportdeck.Deck.Key.*;

import java.util.List;

/** Focus moves through the columns in the same order as the player overview. */
final class CareerTeams {
  static final class Stint {
    final Match.Team team;
    final List<String> years;
    final League route;
    final boolean valid;

    Stint(Match.Team team, String years, League route) {
      this.team = team;
      this.years = Archive.stintLines(years);
      this.route = route;
      valid = team.id.matches("[1-9][0-9]{0,15}");
    }

    String label(Deck d) {
      return join(years).replace("CURRENT", d.tr("至今", "present"));
    }
  }

  private static String join(Iterable<String> values) {
    StringBuilder text = new StringBuilder();
    for (String s : values) {
      if (text.length() > 0) text.append(", ");
      text.append(s);
    }
    return text.toString();
  }

  // A provider can return one long season string or separate rows for a returning player.
  // Keep the gaps and order, but wrap the dates without creating additional focus targets.
  static void add(List<Stint> rows, Match.Team team, String years, League route) {
    Stint next = new Stint(team, years, route);
    if (next.valid)
      for (Stint item : rows) {
        if (!item.team.id.equals(team.id)) continue;
        java.util.Set<String> terms = new java.util.LinkedHashSet<>();
        for (List<String> source : java.util.Arrays.asList(item.years, next.years))
          for (String line : source)
            for (String term : line.split(", ")) if (!term.isEmpty()) terms.add(term);
        item.years.clear();
        item.years.addAll(Archive.stintLines(join(terms)));
        return;
      }
    rows.add(next);
  }

  static League route(
      Catalog catalog, League source, Archive.Side side, Match.Team team, String competition) {
    if (!team.id.matches("[1-9][0-9]{0,15}")) return null;
    if (source.basketball()) return League.NBA;
    League supplied = League.of(competition);
    if (supplied != null
        && !supplied.basketball()
        && supplied.nationalTeams() == (side == NATIONAL)) return supplied;
    if (side == NATIONAL) return source.nationalTeams() ? source : League.WORLD;
    // When teamHistory omits its league, use the club's indexed home region for the data feed.
    Geography.City city = catalog.base(League.CHAMPIONS, team);
    if (city != null) {
      switch (city.region) {
        case GBR:
          return League.PREMIER;
        case ESP:
          return League.LIGA;
        case GER:
          return League.BUNDESLIGA;
        case ITA:
          return League.SERIE_A;
        case FRA:
          return League.LIGUE_1;
        case NORTH:
          return League.MLS;
        default:
          break;
      }
    }
    return null;
  }

  private static final Archive.Side[] SIDES = Archive.Side.values();
  private final Directory.Entry e;
  Archive.Side column;

  CareerTeams(Directory.Entry entry) {
    e = entry;
  }

  boolean available() {
    return e.tab == 0 && e.person() && e.bio != null && e.bio.rows() > 0;
  }

  boolean active() {
    return available() && column != null;
  }

  Stint selected() {
    return e.bio.spells(column).get(e.cursor[0]);
  }

  Subject destination(Deck d) {
    Stint row = selected();
    String id = row.team.id;
    if (!row.valid) return null;
    for (Match m : d.boards.games()) {
      if (m.nba() != e.league.basketball() || m.league.nationalTeams() != (column == NATIONAL))
        continue;
      if (m.league != row.route && row.route != null) continue;
      for (int i = 0; i < 2; i++)
        if (m.team(i).id.equals(id)) return new Subject(m.league, m.team(i), null);
    }
    if (row.route != null) return new Subject(row.route, row.team, null);
    if (e.team.id.equals(id) && e.league.nationalTeams() == (column == NATIONAL))
      return new Subject(e.league, e.team, null);
    return null;
  }

  private void moveColumn(int by) {
    int at = column == null ? -1 : column.ordinal();
    for (int i = at + by; i >= 0 && i < SIDES.length; i += by) {
      List<Stint> items = e.bio.spells(SIDES[i]);
      if (!items.isEmpty()) {
        column = SIDES[i];
        e.cursor[0] = Math.min(e.cursor[0], items.size() - 1);
        return;
      }
    }
    column = null;
    if (by > 0) e.tab = 1;
  }

  boolean input(Deck d, Deck.Key key, long now) {
    if (!available()) return false;
    if (column == null) {
      if (key != RIGHT && key != DOWN) return false;
      moveColumn(1);
    } else if (key == BACK || key == UP && e.cursor[0] == 0) column = null;
    else if (key == LEFT || key == RIGHT) moveColumn(key == LEFT ? -1 : 1);
    else if (key == OK) {
      Subject destination = destination(d);
      if (destination != null) d.visit(destination);
      else d.message(d.tr("暂无球队档案", "Team profile unavailable"), now);
    } else if (key == UP || key == DOWN || key == NEXT || key == PREV) {
      int delta = key == UP ? -1 : key == DOWN ? 1 : key == NEXT ? e.size() : -e.size();
      e.cursor[0] = Math.max(0, Math.min(e.bio.spells(column).size() - 1, e.cursor[0] + delta));
    } else return false;
    return true;
  }
}
