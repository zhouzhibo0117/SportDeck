package tv.sportdeck;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

/** Bounded image decoding and texture preparation stay off the input and drawing threads. */
final class PictureDecoder {
  private PictureDecoder() {}

  static Bitmap decode(byte[] data, int target, String url, boolean dark) {
    if (SeasonMarks.vector(url)) return BadgeBitmap.vector(url, data, dark);
    BitmapFactory.Options o = new BitmapFactory.Options();
    o.inJustDecodeBounds = true;
    BitmapFactory.decodeByteArray(data, 0, data.length, o);
    if (o.outWidth <= 0 || o.outHeight <= 0 || o.outWidth > 12000 || o.outHeight > 12000)
      return null;
    o.inJustDecodeBounds = false;
    o.inSampleSize = 1;
    boolean hd = SeasonMarks.allowed(url) || ClubMarks.mapped(url);
    while (!hd && Math.max(o.outWidth, o.outHeight) / o.inSampleSize > target * 1.5f
        || (long) o.outWidth * o.outHeight / o.inSampleSize / o.inSampleSize > 2400000L)
      o.inSampleSize *= 2;
    Bitmap decoded = BitmapFactory.decodeByteArray(data, 0, data.length, o);
    if (decoded != null && HistoricalTeams.allowed(url)) decoded = BadgeBitmap.historical(decoded);
    if (decoded != null && hd) decoded = BadgeBitmap.reduce(decoded, 420);
    if (decoded != null && LogoCache.accepts(url)) decoded.setHasMipMap(true);
    // Warm the decoded texture on this worker before the first TV frame using it.
    if (decoded != null && !Thread.currentThread().isInterrupted()) decoded.prepareToDraw();
    return decoded;
  }
}
