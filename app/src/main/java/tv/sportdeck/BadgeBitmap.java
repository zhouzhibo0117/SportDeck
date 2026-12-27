package tv.sportdeck;

import android.graphics.*;

/** Prepare transparent historical marks on an image worker, before any TV draw. */
final class BadgeBitmap {
  private BadgeBitmap() {}

  static Bitmap vector(String url, byte[] bytes) {
    Bitmap canvasImage = Bitmap.createBitmap(768, 768, Bitmap.Config.ARGB_8888);
    Canvas canvas = new Canvas(canvasImage);
    Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    Path path = new Path();
    try {
      MarkVector.draw(
          url,
          bytes,
          new MarkVector.Drawing() {
            public void size(float w, float h) {
              float zoom = 768 / Math.max(w, h);
              canvas.translate((768 - zoom * w) / 2, (768 - zoom * h) / 2);
              canvas.scale(zoom, zoom);
            }

            public VectorPath.Sink begin() {
              path.rewind();
              return AndroidPaths.sink(path);
            }

            public void paint(int color, float stroke, boolean evenOdd) {
              path.setFillType(evenOdd ? Path.FillType.EVEN_ODD : Path.FillType.WINDING);
              paint.setColor(color);
              paint.setStyle(stroke > 0 ? Paint.Style.STROKE : Paint.Style.FILL);
              paint.setStrokeWidth(stroke);
              paint.setStrokeMiter(40);
              canvas.drawPath(path, paint);
            }
          });
    } catch (java.io.IOException | IllegalArgumentException bad) {
      return null;
    }
    Bitmap result = reduce(canvasImage, 384);
    result.setHasMipMap(true);
    result.prepareToDraw();
    return result;
  }

  static Bitmap contrast(Bitmap src, String url, byte[] bytes) {
    CrestInk ink = CrestInk.find(url);
    if (ink != null && !ink.matches(bytes)) return src;
    int w = src.getWidth(), h = src.getHeight();
    int[] pixels = new int[w * h];
    src.getPixels(pixels, 0, w, 0, 0, w, h);
    if (ink != null) ink.apply(pixels, w, h);
    else if (!NightContrast.apply(pixels, w, h, SeasonMarks.design(url))) return src;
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
