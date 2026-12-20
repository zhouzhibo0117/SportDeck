package tv.sportdeck;

/** One set of TV-space bounds for the renderer and Android accessibility controls. */
final class MenuLayout {
  static final int ROWS = 6;
  final int columns, first, count, width, height, top, bottom, step;
  final boolean grid;

  MenuLayout(QuickMenu q) {
    columns = q.columns;
    grid = columns > 1;
    int total = q.items.size(), capacity = grid ? 5 * columns : ROWS;
    int start = q.cursor / capacity * capacity;
    first = grid ? start : Math.min(start, Math.max(0, total - capacity));
    count = Math.min(total - first, capacity);
    step = grid ? 1000 / columns : 0;
    width = grid ? step - 12 : 1044;
    height = grid ? 76 : 89;
    int h = 208 + (grid ? Math.max(2, (count + columns - 1) / columns) * 90 : count * 101);
    top = (1080 - h) / 2;
    bottom = top + h;
  }

  int x(int index) {
    return grid ? 960 - step * columns / 2 + 6 + index % columns * step : 438;
  }

  int y(int index) {
    return top + 118 + index / columns * (grid ? 90 : 101);
  }
}
