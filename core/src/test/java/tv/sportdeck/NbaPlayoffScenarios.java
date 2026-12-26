package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.League.NBA;

import java.util.*;

/** Small, offline samples of the corrected public archive. */
final class NbaPlayoffScenarios {
  private int checks;

  private void check(boolean value, String why) {
    if (!value) throw new AssertionError(why);
    checks++;
  }

  private static Match.Team side(int id, int pts) {
    return new Match.Team(
        "" + id,
        "Team " + id,
        "球队 " + id,
        "",
        "",
        "",
        "",
        0,
        pts,
        -1,
        Collections.emptyList(),
        Collections.emptyMap());
  }

  private static Match game(String id, int home, int h, int away, int a) {
    int year = 1980 + Integer.parseInt(id.substring(0, 2));
    String date = year + "-" + id.substring(2, 4) + "-" + id.substring(4, 6);
    return new Match(
        NBA,
        id,
        Dates.parse(date + "T22:00Z"),
        Match.State.FINAL,
        "STATUS_FINAL",
        "",
        4,
        side(home, h),
        side(away, a),
        "",
        "",
        "",
        "",
        new GameInfo(year, "post-season", 0, -1, -1, "", ""));
  }

  private static Explorer.Data load(int year, Match... input) {
    Explorer.Data data = new Explorer.Data();
    data.games.addAll(Arrays.asList(input));
    NbaPlayoffs.reconcile(year, data);
    data.tree = new Bracket(NBA, data.games, data.partial);
    return data;
  }

  private void stages() {
    Match opener = game("270607024", 24, 85, 5, 76);
    Match clincher = game("270614005", 5, 82, 24, 83);
    Explorer.Data data =
        load(
            2007,
            clincher,
            opener,
            game("270610024", 24, 103, 5, 92),
            game("270612005", 5, 72, 24, 75),
            game("270521008", 8, 79, 5, 76),
            game("270524008", 8, 79, 5, 76),
            game("270527005", 5, 88, 8, 82),
            game("270529005", 5, 91, 8, 87),
            game("270531008", 8, 107, 5, 109),
            game("270602005", 5, 98, 8, 82));
    Bracket.Tie finals = data.tree.byGame.get(opener.key);
    Bracket.Tie east = data.tree.byGame.get("nba:270521008");
    check(
        finals == data.tree.byGame.get(clincher.key)
            && finals.champion()
            && finals.result(true).equals("Series 4–0"),
        "Spurs sweep, independent of home court");
    check(
        east.next == finals && east.winner.equals("5") && east.stage.equals("east-finals"),
        "2007 Eastern Conference winner reaches title game");
    check(
        data.partial && data.tree.center == 3 && data.tree.columns.size() == 7,
        "partial archive keeps its real columns");
    data = load(2007, opener, clincher);
    finals = data.tree.byGame.get(opener.key);
    check(
        finals.incomplete && finals.winner.isEmpty() && finals.score[0] < 0,
        "missing games cannot become a completed series");
    data =
        load(
            2002,
            game("220420003", 3, 80, 19, 79),
            game("220423003", 3, 103, 19, 111),
            game("220427019", 19, 100, 3, 110),
            game("220430019", 19, 85, 3, 102));
    Bracket.Tie first = data.tree.ties.get(0);
    check(
        first.stage.equals("east-first-round")
            && first.winner.equals("3")
            && first.result(true).equals("Series 3–1"),
        "2002 first round is best of five");
    check(
        NbaPlayoffs.toWin(2003, first.stage) == 4 && NbaPlayoffs.toWin(2002, "west-finals") == 4,
        "first round switched in 2003, other rounds stayed best of seven");
    check(BracketSeason.next(NBA, 1984, -1) == 1984, "oldest complete bracket");
  }

  private void corrections() throws Exception {
    Explorer.Data data =
        load(
            1990,
            game("100605008", 8, 105, 22, 99),
            game("100607008", 8, 105, 22, 106),
            game("100610022", 22, 106, 8, 121),
            game("100612022", 22, 109, 8, 112),
            game("100614008", 8, 90, 22, 92));
    Bracket.Tie finals = data.tree.ties.get(0);
    check(
        finals.champion()
            && finals.winner.equals("8")
            && finals.game.home.id.equals("22")
            && finals.game.away.score == 92,
        "Pistons won in Portland");
    data = load(2001, game("210615020", 20, 96, 13, 108));
    finals = data.tree.ties.get(0);
    check(
        finals.games.size() == 5
            && finals.champion()
            && finals.winner.equals("13")
            && finals.result(true).equals("Series 4–1"),
        "2001 Finals restored from verified scores");
    check(
        BracketView.date(finals.games.get(0), true, true).equals("Jun 6, 2001"),
        "a civil date is not a guessed kickoff");
    TestData sample = new TestData();
    Deck d = sample.deck;
    Studio ui = d.studio;
    BracketView.open(ui, NBA, 2001, BracketView.TREE, "");
    ui.screen.data = data;
    ui.rebuild();
    d.input(OK, sample.now);
    check(ui.rows.size() == 5 && ui.selected().select != null, "ESPN game keeps details");
    d.input(PREV, sample.now);
    check(
        ui.selected().select == null && BracketView.scoreOnly(ui.selected().game),
        "score-only game must not open an ESPN link");
    Studio.Screen before = ui.screen;
    d.input(OK, sample.now);
    check(ui.screen == before, "no request for a local game");
    d.input(BACK, sample.now);
    check(ui.screen.bracket.selected == finals, "restore final after score-only game");
    d.input(UP, sample.now);
    d.input(OK, sample.now);
    check(
        d.menu.items.get(d.menu.cursor).current
            && d.menu.columns == 4
            && d.menu.items.get(d.menu.items.size() - 1).label.equals("1983/84"),
        "all supported seasons in picker");
  }

  int run() throws Exception {
    stages();
    corrections();
    check(
        BracketPainter.nbaName(HistoricalTeams.season(side(17, 0), 2007)).equals("篮网"),
        "New Jersey nickname");
    check(
        BracketPainter.nbaName(HistoricalTeams.season(side(6, 0), 2007)).equals("小牛"),
        "Dallas historical nickname");
    return checks;
  }
}
