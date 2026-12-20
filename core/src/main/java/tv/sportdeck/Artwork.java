package tv.sportdeck;

/** Immutable display measurements. The bitmap keeps its original colours and transparency. */
final class Artwork {
  interface Pixel {
    int argb(int x, int y);
  }

  interface Rows {
    void read(int y, int[] row);
  }

  final float light, offsetX, offsetY;
  private final float width, height, scalePerUnit;

  private Artwork(
      float light, float offsetX, float offsetY, float width, float height, float scale) {
    this.light = light;
    this.offsetX = offsetX;
    this.offsetY = offsetY;
    this.width = width;
    this.height = height;
    this.scalePerUnit = scale;
  }

  static Artwork backdrop(int w, int h, Pixel pixel) {
    int count = 0, step = Math.max(1, Math.max(w, h) / 36);
    float lum = 0;
    for (int y = step / 2; y < h; y += step)
      for (int x = step / 2; x < w; x += step)
        if (x > w / 9 && x < w * 8 / 9 && y > h / 6 && y < h * 3 / 5) {
          int c = pixel.argb(x, y);
          lum += (c >> 16 & 255) * .21f + (c >> 8 & 255) * .72f + (c & 255) * .07f;
          count++;
        }
    return new Artwork(count > 0 ? lum / count / 255 : .5f, 0, 0, w, h, 0);
  }

  /** Read one row at a time on the decode worker. Include anti-aliased edges in the bounds. */
  static Artwork crest(int w, int h, Rows rows) {
    int left = w, right = -1, top = h, bottom = -1;
    long alpha = 0;
    int[] row = new int[w];
    for (int y = 0; y < h; y++) {
      rows.read(y, row);
      for (int x = 0; x < w; x++) {
        int a = row[x] >>> 24;
        if (a == 0) continue;
        left = Math.min(left, x);
        right = Math.max(right, x);
        top = Math.min(top, y);
        bottom = y;
        alpha += a;
      }
    }
    if (alpha == 0) return new Artwork(.5f, 0, 0, w, h, 1f / Math.max(w, h));
    // Aim for the area of a circular badge roughly 87% as tall as the row's badge slot.
    // A wide wordmark can use extra horizontal room, but never crosses the slot boundary.
    float width = right + 1 - left, height = bottom + 1 - top;
    float scale = Math.max(.84f / Math.max(width, height), (float) Math.sqrt(.59 * 255 / alpha));
    return new Artwork(
        .5f, (w - left - right - 1) / 2f, (h - top - bottom - 1) / 2f, width, height, scale);
  }

  float scale(float slotWidth, float slotHeight) {
    return Math.min(Math.min(slotWidth / width, slotHeight / height), slotHeight * scalePerUnit);
  }
}
