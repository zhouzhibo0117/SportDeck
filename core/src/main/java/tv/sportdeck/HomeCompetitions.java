package tv.sportdeck;

import java.util.*;

/** Home is a view of the shared board. Pins, follows and schedule data stay intact. */
final class HomeCompetitions {
  static final int COLUMNS = 4;
  static final int ALL = 0, TOP = 1, CLEAR = 2, DONE = 3;
  private static final Set<League> MAJOR =
      EnumSet.of(
          League.PREMIER,
          League.LIGA,
          League.SERIE_A,
          League.BUNDESLIGA,
          League.LIGUE_1,
          League.CHAMPIONS,
          League.WORLD,
          League.NBA);
  private final EnumSet<League> enabled = EnumSet.allOf(League.class);
  private List<Match> source, filtered;
  int cursor = -1;

  boolean open() {
    return cursor >= 0;
  }

  boolean includes(League l) {
    return enabled.contains(l);
  }

  boolean pending(Boards boards) {
    for (League l : enabled) if (boards.pending(l)) return true;
    return false;
  }

  boolean failed(Boards boards) {
    for (League l : enabled) if (boards.failed(l)) return true;
    return false;
  }

  long latest(Boards boards) {
    long latest = 0;
    for (League l : enabled) latest = Math.max(latest, boards.fetched(l));
    return latest;
  }

  boolean all() {
    return enabled.size() == League.ALL.size();
  }

  int count() {
    return enabled.size();
  }

  // Missing preference follows future catalog additions. An empty set is deliberate.
  void restore(Set<String> keys) {
    enabled.clear();
    for (League l : League.ALL) if (keys == null || keys.contains(l.key)) enabled.add(l);
    if (enabled.isEmpty() && keys != null && !keys.isEmpty()) enabled.addAll(League.ALL);
    source = null;
  }

  Set<String> save() {
    if (all()) return null;
    Set<String> keys = new HashSet<>();
    for (League l : enabled) keys.add(l.key);
    return keys;
  }

  List<Match> games(List<Match> board) {
    if (all()) return board;
    if (source != board) {
      List<Match> games = new ArrayList<>();
      for (Match m : board) if (includes(m.league)) games.add(m);
      filtered = Collections.unmodifiableList(games);
      source = board;
    }
    return filtered;
  }

  void move(int dx, int dy) {
    int last = League.ALL.size() + COLUMNS - 1;
    if (dx != 0 && cursor / COLUMNS == (cursor + dx) / COLUMNS)
      cursor = Math.max(0, Math.min(last, cursor + dx));
    if (dy < 0 && cursor >= COLUMNS) cursor -= COLUMNS;
    if (dy > 0 && cursor / COLUMNS < last / COLUMNS) cursor = Math.min(last, cursor + COLUMNS);
  }

  void toggle() {
    if (cursor == ALL) enabled.addAll(League.ALL);
    else if (cursor == CLEAR) enabled.clear();
    else if (cursor == TOP) {
      enabled.clear();
      enabled.addAll(MAJOR);
    } else {
      League league = League.ALL.get(cursor - COLUMNS);
      if (!enabled.remove(league)) enabled.add(league);
    }
    source = null;
  }

  String label(Deck d, int index) {
    switch (index) {
      case ALL:
        return d.tr("全选", "Select all");
      case TOP:
        return d.tr("热门八项", "Top eight");
      case CLEAR:
        return d.tr("清空选择", "Clear selection");
      case DONE:
        return d.tr("完成", "Done");
      default:
        return League.ALL.get(index - COLUMNS).label(d.english);
    }
  }

  String focus(Deck d) {
    String name = label(d, cursor);
    if (cursor < COLUMNS) return name;
    return name
        + "  "
        + (includes(League.ALL.get(cursor - COLUMNS)) ? d.tr("已选", "Selected") : d.tr("未选", "Off"));
  }
}
