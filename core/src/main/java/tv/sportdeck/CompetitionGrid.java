package tv.sportdeck;

/** Competition marks in the Find preview, below the count and its divider. */
final class CompetitionGrid {
  private final int count, columns;
  private final float stepX, stepY;
  final float size;

  CompetitionGrid(int count) {
    this.count = count;
    columns = Math.max(1, (int) Math.ceil(Math.sqrt(count * 1.20)));
    int rows = Math.max(1, (count + columns - 1) / columns);
    stepX = Math.min(106f, 574f / columns);
    stepY = Math.min(100f, 450f / rows);
    size = Math.min(72f, Math.min(stepX, stepY) * .78f);
  }

  float x(int index) {
    int inRow = Math.min(columns, count - index / columns * columns);
    return 413 + (index % columns - (inRow - 1) * .5f) * stepX;
  }

  float y(int index) {
    int last = (count - 1) / columns;
    return 673 + (index / columns - last * .5f) * stepY;
  }
}
