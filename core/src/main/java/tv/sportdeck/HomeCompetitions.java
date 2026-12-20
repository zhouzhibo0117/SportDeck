package tv.sportdeck;

import java.util.*;

/** Home is a view of the shared board. Pins, follows and schedule data stay intact. */
final class HomeCompetitions {
  static final int COLUMNS = 4;
  static final int ALL = 0, CLEAR = 1, DONE = 2, FIRST = 3;
  private int lastColumn;
  private final EnumSet<League> enabled = EnumSet.allOf(League.class);
  private List<Match> source, filtered;
  int cursor;
  private EnumSet<League> undo;
  long undoUntil;

  boolean canUndo(long now) {
    return undo != null && now < undoUntil;
  }

  void expire(long now) {
    if (!canUndo(now)) {
      undo = null;
      undoUntil = 0;
    }
  }

  void start() {
    undo = null;
    undoUntil = 0;
    cursor = FIRST;
    lastColumn = 0;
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
    if (cursor < FIRST) {
      if (dx != 0) {
        cursor = Math.max(ALL, Math.min(DONE, cursor + dx));
        lastColumn = cursor == DONE ? COLUMNS - 1 : cursor;
      }
      if (dy > 0) cursor = FIRST + lastColumn;
      return;
    }
    int i = cursor - FIRST;
    int col = i % COLUMNS;
    if (dy < 0 && i < COLUMNS) {
      lastColumn = col;
      cursor = col == 0 ? ALL : col == COLUMNS - 1 ? DONE : CLEAR;
      return;
    }
    if (col + dx < 0 || col + dx >= COLUMNS) return;
    int to = i + dx + dy * COLUMNS;
    if (to >= 0 && to < League.ALL.size()) cursor = FIRST + to;
  }

  void toggle(long now) {
    if (cursor == DONE) return;
    expire(now);
    if (cursor != CLEAR) {
      undo = null;
      undoUntil = 0;
    }
    if (cursor == ALL) enabled.addAll(League.ALL);
    else if (cursor == CLEAR) {
      if (undo != null) {
        enabled.addAll(undo);
        undo = null;
        undoUntil = 0;
      } else if (!enabled.isEmpty()) {
        undo = enabled.clone();
        undoUntil = now + 5000;
        enabled.clear();
      }
    } else {
      League league = League.ALL.get(cursor - FIRST);
      if (!enabled.remove(league)) enabled.add(league);
    }
    source = null;
  }

  String label(Deck d, int index) {
    switch (index) {
      case ALL:
        return d.tr("全选", "Select all");
      case CLEAR:
        if (undo != null) return d.tr("撤销清空", "Undo clear");
        return d.tr("清空选择", "Clear selection");
      case DONE:
        return d.tr("完成", "Done");
      default:
        return League.ALL.get(index - FIRST).label(d.english);
    }
  }

  String focus(Deck d) {
    String name = label(d, cursor);
    if (cursor < FIRST) return name;
    return name
        + "  "
        + (includes(League.ALL.get(cursor - FIRST)) ? d.tr("已选", "Selected") : d.tr("未选", "Off"));
  }
}
