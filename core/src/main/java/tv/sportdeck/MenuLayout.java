package tv.sportdeck;

/** One set of TV-space bounds for the renderer and Android accessibility controls. */
final class MenuLayout {
  static final int ROWS = 6;
  final int weekday, columns, first, count, width, height, top, bottom, step;
  final boolean grid;

  MenuLayout(QuickMenu q) {
    weekday = q.weekday;
    columns = q.columns;
    grid = columns > 1;
    int total = q.items.size(), capacity = weekday >= 0 ? total : grid ? 5 * columns : ROWS;
    int start = q.cursor / capacity * capacity;
    first = grid ? start : Math.min(start, Math.max(0, total - capacity));
    count = Math.min(total - first, capacity);
    step = grid ? 1000 / columns : 0;
    width = grid ? step - 12 : 1044;
    height = weekday >= 0 ? 68 : grid ? 76 : 89;
    int h = 208 + (grid ? Math.max(2, (count + columns - 1) / columns) * 90 : count * 101);
    if (weekday >= 0) h = 345 + ((weekday + total - 2) / 7 + 1) * 80;
    top = (1080 - h) / 2;
    bottom = top + h;
  }

  int width(int index) {
    return weekday >= 0 && index == 0 ? step * 7 - 12 : width;
  }

  int x(int index) {
    if (weekday >= 0 && index > 0) index += weekday - 1;
    return grid ? 960 - step * columns / 2 + 6 + index % columns * step : 438;
  }

  int y(int index) {
    if (weekday >= 0 && index > 0) return top + 248 + (index - 1 + weekday) / 7 * 80;
    return top + 118 + index / columns * (grid ? 90 : 101);
  }
}
