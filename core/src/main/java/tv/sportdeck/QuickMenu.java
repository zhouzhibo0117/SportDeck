package tv.sportdeck;

import static tv.sportdeck.Deck.*;

import java.util.*;

/** Short, synchronous actions. Returning without OK leaves the invoking control intact. */
final class QuickMenu {
  static final class Choice {
    final String label;
    final Icon icon;
    final Runnable action;
    String detail = "", value = "", rank = "";
    boolean current;
    Match.Team team;
    League league;
    Match.Player player;
    Archive.Award award;
    SemanticRow visual;

    Choice(Icon icon, String label, Runnable action) {
      this.icon = icon;
      this.label = label;
      this.action = action;
    }

    Choice detail(String text) {
      detail = text;
      return this;
    }

    Choice value(String text) {
      value = text;
      return this;
    }

    Choice current(boolean active) {
      current = active;
      return this;
    }

    Choice team(Match.Team t) {
      team = t;
      return this;
    }

    Choice rank(int place) {
      if (place > 0) rank = "" + place;
      return this;
    }

    Choice league(League l) {
      league = l;
      return this;
    }

    Choice player(League l, Match.Player p) {
      league = l;
      player = p;
      return this;
    }

    Choice award(Archive.Award a) {
      award = a;
      return this;
    }

    String spoken(boolean en) {
      String text = rank.isEmpty() ? label : rank + "  " + label;
      if (!detail.isEmpty()) text += "  " + detail;
      if (!value.isEmpty()) text += "  " + value;
      if (current) text += en ? "  Current" : "  当前";
      return text;
    }
  }

  final List<Choice> items = new ArrayList<>();
  String title = "";
  Icon symbol = Icon.GRID;
  int cursor, revision, columns = 1;
  boolean yearAwards, readOnly;
  int weekday = -1, firstDay = 1;

  void start(Icon icon, String name) {
    close();
    revision++;
    symbol = icon;
    title = name;
  }

  Choice add(Icon icon, String name, Runnable action) {
    Choice item = new Choice(icon, name, action);
    items.add(item);
    return item;
  }

  Choice add(String text, Runnable action) {
    return add(symbol, text, action);
  }

  void close() {
    columns = 1;
    weekday = -1;
    firstDay = 1;
    yearAwards = readOnly = false;
    cursor = 0;
    items.clear();
  }

  boolean active() {
    return !items.isEmpty();
  }

  void choose(int index) {
    if (index < 0 || index >= items.size()) return;
    Runnable go = items.get(index).action;
    close();
    go.run();
  }

  void input(Key key) {
    if (weekday >= 0 && (key == Key.DOWN || key == Key.UP)) {
      if (key == Key.DOWN) {
        if (cursor == 0) cursor = firstDay;
        else if (cursor + 7 < items.size()) cursor += 7;
        else if ((weekday + cursor - 1) / 7 < (weekday + items.size() - 2) / 7)
          cursor = items.size() - 1;
      } else if (cursor > 7) cursor -= 7;
      else if (weekday + cursor > 7) cursor = 1;
      else if (cursor > 0) {
        firstDay = cursor;
        cursor = 0;
      }
      return;
    }
    if (columns > 1) {
      int delta =
          key == Key.UP
              ? -columns
              : key == Key.DOWN
                  ? columns
                  : key == Key.PREV ? -columns * 5 : key == Key.NEXT ? columns * 5 : 0;
      if (delta != 0) {
        cursor = clamp(cursor + delta, items.size());
        return;
      }
    }
    switch (key) {
      case BACK:
      case MENU:
        close();
        break;
      case OK:
        choose(cursor);
        break;
      case UP:
      case LEFT:
        cursor = clamp(cursor - 1, items.size());
        break;
      case DOWN:
      case RIGHT:
        cursor = clamp(cursor + 1, items.size());
        break;
      case PREV:
      case NEXT:
        cursor = clamp(cursor + (key == Key.NEXT ? 6 : -6), items.size());
        break;
      default:
        break;
    }
  }
}
