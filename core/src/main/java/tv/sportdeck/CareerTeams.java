package tv.sportdeck;

import static tv.sportdeck.Archive.Side.NATIONAL;
import static tv.sportdeck.Deck.Key.*;

import java.util.*;
import java.util.regex.*;

/** Focus moves through the columns in the same order as the player overview. */
final class CareerTeams {
  private static final Pattern PERIOD =
      Pattern.compile("([0-9]{4}[*]?)(?:[-–—]([0-9]{4}[*]?|CURRENT))?");
  private static final int PRESENT = 10000;

  static final class Stint {
    final Match.Team team;
    final League route;
    final boolean valid;
    final String term;
    final int start, end;

    Stint(Match.Team team, String dates, League route) {
      this.team = team;
      this.route = route;
      valid = team.id.matches("[1-9][0-9]{0,15}");
      Matcher m = PERIOD.matcher(dates);
      if (m.matches()) {
        String from = m.group(1), until = m.group(2) == null ? from : m.group(2);
        start = Integer.parseInt(from.substring(0, 4));
        end = until.equals("CURRENT") ? PRESENT : Integer.parseInt(until.substring(0, 4));
        term = from.equals(until) ? from : from + "–" + until;
      } else {
        start = end = dates.equals("CURRENT") ? PRESENT : 0;
        term = dates.isEmpty() ? "–" : dates;
      }
    }

    String label(Deck d) {
      return term.replace("CURRENT", d.tr("至今", "present"));
    }

    boolean active() {
      return end == PRESENT;
    }
  }

  // Split at real breaks before choosing the season-specific name and badge.
  static void add(
      List<Stint> rows,
      Match.Team team,
      String years,
      League route,
      League source,
      Archive.Side side) {
    for (String value : years.split("[,;，]")) {
      String raw = value.trim().replace('–', '-').replace('—', '-').replaceAll(" *- *", "-");
      Match.Team dated =
          source.basketball()
              ? HistoricalTeams.stint(team, raw)
              : side == Archive.Side.CLUB ? FootballCrests.stint(team, raw) : team;
      Stint next = new Stint(dated, raw, route);
      boolean seen = false;
      for (Stint previous : rows)
        if (next.valid
            && previous.team.id.equals(team.id)
            && previous.term.equals(next.term)
            && previous.team.en.equals(dated.en)) {
          seen = true;
          break;
        }
      if (!seen) rows.add(next);
    }
  }

  static void order(List<Stint> rows, Archive.Side side) {
    // Keep the supplied order for moves within the same transfer window.
    Collections.sort(
        rows,
        (a, b) ->
            a.end != b.end ? Integer.compare(b.end, a.end) : Integer.compare(b.start, a.start));
    // The international feed often splits a continuous run at every tournament.
    if (side != Archive.Side.NATIONAL) return;
    for (int i = 1; i < rows.size(); ) {
      Stint recent = rows.get(i - 1), earlier = rows.get(i);
      if (earlier.valid
          && earlier.start > 0
          && recent.start > 0
          && earlier.team.id.equals(recent.team.id)
          && earlier.end + 1 >= recent.start
          && !earlier.term.contains("*")
          && !recent.term.contains("*")) {
        int start = Math.min(earlier.start, recent.start);
        rows.set(
            i - 1,
            new Stint(
                recent.team,
                start + "-" + (recent.active() ? "CURRENT" : Integer.toString(recent.end)),
                recent.route));
        rows.remove(i);
      } else i++;
    }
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
    return e.tab == 0 && e.person() && e.shownBio() != null && e.shownBio().rows() > 0;
  }

  boolean active() {
    return available() && column != null;
  }

  Stint selected() {
    return e.shownBio().spells(column).get(e.cursor[0]);
  }

  Subject destination(Deck d) {
    Stint row = selected();
    String id = row.team.id;
    if (!row.valid) return null;
    if (e.careerYear > 0
        && e.team.id.equals(id)
        && e.league.nationalTeams() == (column == NATIONAL))
      return new Subject(e.league, e.team, null);
    if (row.team.former && row.route != null) return new Subject(row.route, row.team, null);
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
      List<Stint> items = e.shownBio().spells(SIDES[i]);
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
      if (destination != null) {
        if (e.careerYear > 0) TeamPeers.options(d, e, selected(), destination, now);
        else TeamPeers.visit(d, e, destination, 0, false);
      } else d.message(d.tr("暂无球队档案", "Team profile unavailable"), now);
    } else if (key == UP || key == DOWN || key == NEXT || key == PREV) {
      int delta = key == UP ? -1 : key == DOWN ? 1 : key == NEXT ? e.size() : -e.size();
      e.cursor[0] =
          Math.max(0, Math.min(e.shownBio().spells(column).size() - 1, e.cursor[0] + delta));
    } else return false;
    return true;
  }
}
