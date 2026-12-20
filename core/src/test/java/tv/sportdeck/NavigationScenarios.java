package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;

import java.util.*;

/** Focus, visible matches and return destinations across page boundaries. */
final class NavigationScenarios {
  private int count;

  private void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
    count++;
  }

  int run() throws Exception {
    TestData data = new TestData();
    Deck deck = data.deck;
    long now = data.now;
    List<Match> board = data.boards.games();
    Match first = deck.hero();
    deck.input(DOWN, now);
    deck.input(NEXT, now);
    check(deck.inRail() && deck.current() == board.get(5), "Page over four cards");
    Match selected = deck.current();
    deck.input(OK, now);
    check(deck.page == DETAIL && deck.current() == selected, "Open focused card");
    deck.input(LEFT, now);
    check(deck.tab == Deck.DETAIL_TABS - 1 && deck.extra == 0, "Wrap detail tabs");
    deck.input(BACK, now);
    check(deck.inRail() && deck.current() == selected && deck.hero() == first, "Restore rail");
    deck.input(UP, now);
    deck.input(UP, now);
    deck.input(RIGHT, now);
    deck.input(OK, now);
    check(deck.page == SCHEDULE && deck.filterFocus, "Schedule opens on competitions");
    deck.input(RIGHT, now);
    deck.input(NEXT, now);
    check(deck.current() == board.get(6), "Schedule page step");
    deck.input(OK, now);
    deck.input(BACK, now);
    check(deck.page == SCHEDULE && deck.current() == board.get(6), "Return to the same row");
    deck.input(BACK, now);
    check(deck.page == SCHEDULE && deck.filterFocus, "Return to competition");
    deck.input(BACK, now);
    check(deck.navigation && deck.nav == 1, "Return to schedule tab");
    deck.input(BACK, now);
    check(deck.page == HOME && deck.hero() == first, "Return to the original game");

    Library library = deck.library;
    library.assign(0, selected.key);
    library.assign(2, board.get(8).key);
    List<Match> wall = library.wall(board);
    check(wall.get(0) == selected && wall.get(2) == board.get(8), "Pin order");
    check(library.wall(board) == wall, "Reuse an unchanged wall");
    library.layout = 1;
    check(library.wall(board).get(2) == board.get(2), "Ignore out-of-layout pins");
    library.layout = 2;
    library.assign(1, selected.key);
    check(library.wall(board).get(1) == selected, "Relocate an existing pin");
    check(wall.get(0) == selected && board.get(0) == first, "Previous snapshots remain stable");
    deck.showWall();
    deck.input(RIGHT, now);
    check(deck.current() == selected, "Focus second pinned game");
    deck.input(DOWN, now);
    check(deck.current() == board.get(8), "Asymmetric wall bottom slot");
    deck.input(LEFT, now);
    check(deck.current() == library.wall(board).get(0), "Return to primary slot");

    Studio studio = deck.studio;
    studio.root();
    Studio.Screen root = studio.screen;
    deck.search("  ");
    check(studio.screen == root, "Ignore empty input");
    deck.search("20260229");
    check(studio.screen == root && deck.toast.contains("日期无效"), "Reject impossible day");
    deck.search("20240229");
    check(studio.screen.view == Studio.View.LEAGUES, "Accept leap day");
    check(studio.rows.size() == League.ALL.size(), "Offer every competition for a date");
    deck.input(OK, now);
    check(
        studio.screen.view == Studio.View.MONTH && studio.screen.text.equals("20240229"),
        "Preserve day through competition selection");
    deck.input(BACK, now);
    deck.input(BACK, now);
    check(studio.screen == root, "Return to Game Center");
    deck.search("Bayern");
    check(studio.screen.view == Studio.View.SEARCH && studio.screen.query != null, "Online search");
    check(studio.rows.stream().anyMatch(r -> r.game == first), "Local games before the response");
    studio.screen.error = true;
    studio.rebuild();
    check(studio.rows.get(studio.rows.size() - 1).icon == Icon.SYNC, "Retry after failure");
    studio.rows.get(studio.rows.size() - 1).select.run();
    check(!studio.screen.error && studio.screen.due == 0, "Retry keeps the same query");
    return count;
  }
}
