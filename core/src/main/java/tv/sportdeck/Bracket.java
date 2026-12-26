package tv.sportdeck;

import java.util.*;

/**
 * A tournament is a graph, not a power-of-two grid. Byes, replays and placement games are legal.
 */
final class Bracket {
  static final class Tie {
    final String key;
    final int edition;
    String stage;
    final List<Match> games = new ArrayList<>();
    final List<Tie> sources = new ArrayList<>();
    Match game;
    Tie next, secondChance;
    String winner = "";
    int column, row, index;
    final int[] score = {-1, -1};
    boolean series, aggregate, incomplete;

    Tie(String key, Match first) {
      this.key = key;
      edition = BracketSeason.forGame(first);
      this.stage = first.context.stage;
      game = first;
    }

    boolean has(String team) {
      return !team.isEmpty() && (game.home.id.equals(team) || game.away.id.equals(team));
    }

    private int side(Match.Team team) {
      return game.teamAt(0).id.equals(team.id) ? 0 : 1;
    }

    void finish(boolean partial) {
      int completed = 0;
      for (Match m : games) {
        if (m.state == Match.State.FINAL) completed++;
        if (!game.live() && (m.live() || m.state == Match.State.FINAL)) game = m;
        if (stage.endsWith("post-season") && !m.context.stage.endsWith("post-season"))
          stage = m.context.stage;
      }
      series =
          game.nba() && !stage.contains("play-in")
              || game.league == League.MLS
                  && stage.endsWith("round-one")
                  && (games.size() > 1 || game.context.year >= 2023);
      if (partial && series && game.nba() && !game.context.series()) {
        incomplete = true;
        return;
      }
      if (!series
          && game.context.leg == 2
          && !game.context.series()
          && games.size() == 2
          && completed == 2
          && games.get(0).context.leg == 1
          && games.get(0).scored()
          && game.scored()) {
        score[0] = score[1] = 0;
        for (Match m : games) {
          score[side(m.home)] += m.home.score;
          score[side(m.away)] += m.away.score;
        }
        aggregate = true;
      } else if (game.context.series()) {
        aggregate = !series;
        score[side(game.home)] = game.context.home;
        score[side(game.away)] = game.context.away;
      } else if (series && completed > 0) {
        score[0] = score[1] = 0;
        for (Match m : games)
          if (m.state == Match.State.FINAL && m.scored()) {
            int result = m.home.score - m.away.score;
            if (result == 0) result = m.home.pens - m.away.pens;
            if (result != 0) score[side(result > 0 ? m.home : m.away)]++;
          }
      } else if (game.scored()) {
        score[0] = game.teamAt(0).score;
        score[1] = game.teamAt(1).score;
      }
      if (game.state != Match.State.FINAL || game.context.leg == 1 || completed != games.size())
        return;
      if (has(game.context.advancing) && (!series || game.nba())) winner = game.context.advancing;
      if (series
          && game.league == League.MLS
          && Math.max(score[0], score[1]) >= 2
          && score[0] != score[1]) winner = game.teamAt(score[0] > score[1] ? 0 : 1).id;
      if (series
          && game.nba()
          && Math.max(score[0], score[1]) == NbaPlayoffs.toWin(edition, stage)
          && score[0] != score[1]) winner = game.teamAt(score[0] > score[1] ? 0 : 1).id;
      if (!winner.isEmpty() || series) return;
      int delta = score[0] - score[1];
      if (game.context.leg > 1 && !aggregate) return;
      if (delta == 0 && penalties()) delta = game.teamAt(0).pens - game.teamAt(1).pens;
      if (delta != 0) winner = game.teamAt(delta > 0 ? 0 : 1).id;
    }

    boolean penalties() {
      return game.home.pens >= 0 && game.away.pens >= 0 && game.home.pens != game.away.pens;
    }

    String result(boolean en) {
      return result(en, game);
    }

    String result(boolean en, Match shown) {
      int top = side(shown.teamAt(0));
      if (incomplete) return en ? "Incomplete series" : "系列赛不完整";
      if (score[0] < 0 || score[1] < 0) return game.status(en);
      String line = score[top] + "–" + score[1 - top];
      if (series) line = (en ? "Series " : "系列赛 ") + line;
      else if (aggregate) line = (en ? "Aggregate " : "总比分 ") + line;
      else if (game.context.leg > 0) line = game.context.seriesLabel(game, en) + "  " + line;
      if (penalties())
        line +=
            (en ? "  ·  Pens " : "  ·  点球 ")
                + game.teamAt(top).pens
                + "–"
                + game.teamAt(1 - top).pens;
      return line;
    }

    boolean champion() {
      return !winner.isEmpty()
          && (stage.equals("nba-finals")
              || stage.equals("final")
              || stage.equals("finals")
              || stage.equals("mls-cup"));
    }

    long start() {
      return games.get(0).start;
    }

    boolean placement() {
      return stage.contains("place") || stage.contains("relegation");
    }
  }

  static final class Round {
    final String stage;
    final List<Tie> ties = new ArrayList<>();

    Round(String stage) {
      this.stage = stage;
    }
  }

  final List<Round> columns = new ArrayList<>();
  final List<Tie> ties = new ArrayList<>();
  final Map<String, Tie> byGame = new HashMap<>();
  final boolean mirrored;
  int center = -1;

  Bracket(League league, List<Match> slate) {
    this(league, slate, false);
  }

  Bracket(League league, List<Match> slate, boolean partial) {
    boolean nba = league.basketball();
    mirrored = nba || league == League.MLS && namedConferences(slate);
    Map<String, Tie> pairs = new LinkedHashMap<>();
    List<Match> ordered = new ArrayList<>(slate);
    Collections.sort(ordered, (a, b) -> Long.compare(a.start, b.start));
    Map<String, Round> phases = new LinkedHashMap<>();
    for (Match m : ordered) {
      if (m.state == Match.State.CANCELLED
          || m.state == Match.State.POSTPONED
          || m.league != league
          || !BracketSeason.knockout(m)
          || byGame.containsKey(m.key)
          || m.home.id.isEmpty()
          || m.away.id.isEmpty()
          || m.home.id.equals(m.away.id)) continue;
      String ids =
          m.home.id.compareTo(m.away.id) < 0
              ? m.home.id + "/" + m.away.id
              : m.away.id + "/" + m.home.id;
      String stage = m.context.stage;
      String key =
          league.key
              + "/"
              + BracketSeason.forGame(m)
              + "/"
              + (nba && !stage.contains("play-in") ? "series" : stage)
              + "/"
              + ids;
      Tie tie = pairs.get(key);
      if (tie == null) {
        tie = new Tie(key, m);
        pairs.put(key, tie);
      }
      tie.games.add(m);
      byGame.put(m.key, tie);
    }
    Set<String> preliminary = new HashSet<>();
    for (Tie t : pairs.values()) {
      t.finish(partial);
      if (BracketSeason.european(league) && t.stage.equals("preliminary-round")) {
        if (preliminary.contains(t.game.home.id) || preliminary.contains(t.game.away.id))
          t.stage = "preliminary-final";
        if (!t.winner.isEmpty()) preliminary.add(t.winner);
      }
      Round r = phases.get(t.stage);
      if (r == null) {
        r = new Round(t.stage);
        phases.put(t.stage, r);
      }
      r.ties.add(t);
    }
    if (mirrored)
      conferences(phases, nba, pairs.isEmpty() ? 0 : pairs.values().iterator().next().edition);
    else {
      completeRounds(phases);
      Round last = phases.get("final");
      if (last != null) {
        for (String name : new String[] {"3rd-place-match", "third-place", "third-place-match"}) {
          Round bronze = phases.remove(name);
          if (bronze != null) last.ties.addAll(bronze.ties);
        }
      }
      columns.addAll(phases.values());
      // Replays may follow the start of a later round. The first fixture dates the round.
      Collections.sort(columns, (a, b) -> Integer.compare(order(a.stage), order(b.stage)));
    }
    for (int i = 0; i < columns.size(); i++) for (Tie t : columns.get(i).ties) t.column = i;
    for (Tie t : pairs.values()) connect(t, pairs.values());
    // Sort from the final outwards so two feeders occupy adjacent slots, even after a redraw.
    if (mirrored) for (int i = center; i < columns.size(); i++) place(i);
    for (int i = mirrored ? center - 1 : columns.size() - 1; i >= 0; i--) place(i);
    for (Round round : columns)
      for (Tie t : round.ties) {
        t.index = ties.size();
        ties.add(t);
      }
  }

  // Some MLS archives do not identify the conference. Keep their rounds together.
  private static boolean namedConferences(List<Match> games) {
    for (Match m : games)
      if (m.league == League.MLS && m.context.stage.startsWith("conference-playoffs---"))
        return false;
    return true;
  }

  private static void completeRounds(Map<String, Round> phases) {
    String[] order = {"round-of-32", "round-of-16", "quarterfinals", "semifinals", "final"};
    boolean begun = phases.containsKey("knockout-round-playoffs");
    for (String name : order) {
      if (name.equals("round-of-32") && !phases.containsKey(name)) continue;
      if (phases.containsKey(name)
          || name.equals("final")
              && (phases.containsKey("finals") || phases.containsKey("mls-cup"))) begun = true;
      else if (begun) phases.put(name, new Round(name));
    }
  }

  private void conferences(Map<String, Round> phases, boolean nba, int year) {
    String[] names =
        nba
            ? new String[] {
              "east-play-in",
              "east-play-in-final",
              "east-first-round",
              "east-semifinals",
              "east-finals",
              "nba-finals",
              "west-finals",
              "west-semifinals",
              "west-first-round",
              "west-play-in-final",
              "west-play-in"
            }
            : new String[] {
              "eastern-conference-playoffs---wild-card",
              "eastern-conference-playoffs---round-one",
              "eastern-conference-playoffs---semifinals",
              "eastern-conference-playoffs---final",
              "mls-cup",
              "western-conference-playoffs---final",
              "western-conference-playoffs---semifinals",
              "western-conference-playoffs---round-one",
              "western-conference-playoffs---wild-card"
            };
    boolean standard = false;
    for (String name : names) if (phases.containsKey(name)) standard = true;
    for (String name : names) {
      Round r = phases.remove(name);
      if (name.equals("nba-finals") || name.equals("mls-cup")) {
        center = columns.size();
      }
      if (r == null && !nba && year <= 2010 && name.endsWith("round-one")) continue;
      if (r == null && standard && !name.contains("play-in") && !name.contains("wild-card"))
        r = new Round(name);
      if (r != null) columns.add(r);
    }
    columns.addAll(phases.values());
  }

  private static int order(String stage) {
    if (stage.contains("relegation")) return 0;
    if (stage.contains("wild-card")
        || stage.contains("qualifying")
        || stage.contains("preliminary")) return 1;
    if (stage.contains("knockout")) return 2;
    if (stage.contains("round-one")) return 5;
    if (stage.startsWith("round-of-")) {
      try {
        return 200 - Integer.parseInt(stage.substring(9));
      } catch (NumberFormatException ignored) {
        return 10;
      }
    }
    if (stage.startsWith("quarter")) return 210;
    if (stage.contains("semi")) return 220;
    if (stage.contains("place")) return 225;
    if (stage.equals("mls-cup")) return 240;
    if (stage.contains("final")) return 230;
    return 10;
  }

  private void connect(Tie t, Collection<Tie> all) {
    if (t.placement() || t.game.state != Match.State.FINAL || t.game.context.leg == 1) return;
    Tie dest = null;
    for (Tie n : all) {
      if (n.start() <= t.game.start
          || n.column == t.column
          || n.placement()
          || t.edition != n.edition) continue;
      if (mirrored
          ? Math.abs(n.column - center) >= Math.abs(t.column - center)
              || (n.column - center) * (t.column - center) < 0
          : n.column < t.column) continue;
      if ((BracketSeason.european(t.game.league) || t.game.league == League.CLUB_WORLD)
          && qualifying(t.stage) != qualifying(n.stage)) continue;
      if (t.stage.endsWith("-play-in")
          && n.stage.endsWith("-play-in-final")
          && !t.winner.isEmpty()
          && !n.has(t.winner)
          && (n.has(t.game.home.id) || n.has(t.game.away.id))) t.secondChance = n;
      if (t.winner.isEmpty() || !n.has(t.winner)) continue;
      if (dest == null || n.start() < dest.start()) dest = n;
    }
    if (dest != null) {
      t.next = dest;
      dest.sources.add(t);
    }
  }

  private static boolean qualifying(String stage) {
    return stage.startsWith("qualifying")
        || stage.startsWith("preliminary-")
        || stage.equals("playoffs");
  }

  private void place(int column) {
    List<Tie> list = columns.get(column).ties;
    Collections.sort(
        list,
        (a, b) ->
            Integer.compare(
                a.next == null ? Integer.MAX_VALUE : a.next.row,
                b.next == null ? Integer.MAX_VALUE : b.next.row));
    for (int i = 0; i < list.size(); i++) list.get(i).row = i;
  }

  Tie initial(String key) {
    if (byGame.containsKey(key)) return byGame.get(key);
    for (Tie t : ties) if (t.game.live()) return t;
    if (mirrored)
      for (Tie t : ties)
        if (t.stage.equals("east-first-round") || t.stage.endsWith("round-one")) return t;
    for (Tie t : ties) if (t.stage.equals("round-of-16")) return t;
    for (Round r : columns)
      if (!r.ties.isEmpty()
          && r.ties.size() <= 8
          && !r.ties.get(0).placement()
          && !qualifying(r.stage)) return r.ties.get(0);
    return ties.isEmpty() ? null : ties.get(0);
  }

  Tie adjacent(Tie from, int dx, Tie previous) {
    int col = from.column + dx;
    if (previous != null && (previous.column - from.column) * dx > 0 && previous.next == from)
      return previous;
    if (from.next != null && (from.next.column - from.column) * dx > 0) return from.next;
    if (from.secondChance != null && from.secondChance.column == col) return from.secondChance;
    for (Tie source : from.sources) if (source.column == col) return source;
    while (col >= 0 && col < columns.size()) {
      List<Tie> options = columns.get(col).ties;
      if (!options.isEmpty()) {
        int index =
            (int) ((from.row + .5f) * options.size() / columns.get(from.column).ties.size());
        return options.get(Math.min(index, options.size() - 1));
      }
      col += dx;
    }
    return from;
  }
}
