package tv.sportdeck;

import android.graphics.*;

/** Draw a cropped photo directly into an oval or rounded rectangle, without a path mask. */
final class ImageBrush {
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private final RectF last = new RectF();
  private final Matrix transform = new Matrix();
  private Bitmap bitmap;

  Paint at(Bitmap source, RectF dst) {
    if (bitmap != source) {
      bitmap = source;
      paint.setShader(new BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
      last.setEmpty();
    }
    if (!last.equals(dst)) {
      transform.setScale(dst.width() / source.getWidth(), dst.height() / source.getHeight());
      transform.postTranslate(dst.left, dst.top);
      paint.getShader().setLocalMatrix(transform);
      last.set(dst);
    }
    return paint;
  }
}
