package tv.sportdeck;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapRegionDecoder;
import android.graphics.Rect;
import java.io.IOException;

/** Bounded image decoding and texture preparation stay off the input and drawing threads. */
final class PictureDecoder {
  private PictureDecoder() {}

  // Decode visible rows to preserve detail within the bitmap budget.
  private static Bitmap venue(byte[] data, VenuePhoto photo) {
    if (!photo.matches(data)) return null;
    try {
      BitmapRegionDecoder reader = BitmapRegionDecoder.newInstance(data, 0, data.length, false);
      if (reader == null) return null;
      try {
        if (reader.getWidth() != photo.width || reader.getHeight() != photo.height) return null;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = Math.max(1, photo.span / VenuePhoto.WIDTH);
        Rect region = new Rect(photo.left, photo.top, photo.left + photo.span, photo.top + photo.rows);
        return reader.decodeRegion(region, options);
      } finally {
        reader.recycle();
      }
    } catch (IOException invalid) {
      return null;
    }
  }

  static Bitmap decode(byte[] data, int target, String url, boolean dark) {
    VenuePhoto photo = VenuePhoto.find(url);
    if (photo != null) return venue(data, photo);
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
