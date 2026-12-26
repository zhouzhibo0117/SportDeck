package tv.sportdeck;

import android.graphics.Bitmap;

/** Prepare transparent historical marks on an image worker, before any TV draw. */
final class BadgeBitmap {
  private BadgeBitmap() {}

  static Bitmap contrast(Bitmap src, CrestInk ink, byte[] bytes) {
    if (ink == null || !ink.matches(bytes)) return src;
    int w = src.getWidth(), h = src.getHeight();
    int[] pixels = new int[w * h];
    src.getPixels(pixels, 0, w, 0, 0, w, h);
    ink.apply(pixels, w, h);
    Bitmap result = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888);
    result.setHasMipMap(true);
    result.prepareToDraw();
    return result;
  }

  static Bitmap historical(Bitmap src) {
    int w = src.getWidth(), h = src.getHeight();
    int[] pixels = CrestMatte.extract(w, h, data -> src.getPixels(data, 0, w, 0, 0, w, h));
    return pixels == null ? src : Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888);
  }

  // A PNG subsample can discard alternate pixels. Prefilter premultiplied pixels at
  // each half step instead, keeping the tiny lettering from breaking up in a table.
  static Bitmap reduce(Bitmap src, int bound) {
    while (Math.max(src.getWidth(), src.getHeight()) > bound) {
      src =
          Bitmap.createScaledBitmap(
              src, Math.max(1, src.getWidth() / 2), Math.max(1, src.getHeight() / 2), true);
    }
    return src;
  }

  static Artwork measure(Bitmap src) {
    int w = src.getWidth();
    return Artwork.crest(w, src.getHeight(), (y, row) -> src.getPixels(row, 0, w, 0, y, w, 1));
  }
}
