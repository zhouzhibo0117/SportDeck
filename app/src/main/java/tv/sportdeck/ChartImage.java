package tv.sportdeck;

import android.graphics.Bitmap;

// Three small tiles (~2.2 MiB total) avoid replaying hundreds of strokes per animation frame.
// Published details are replaced atomically. Labels and scores remain outside the cache.
final class ChartImage {
  final Bitmap bitmap;
  Match.Detail data;
  long style;
  boolean dark;

  ChartImage(Surface.Chart chart) {
    bitmap = Bitmap.createBitmap(chart.width, chart.height, Bitmap.Config.ARGB_8888);
    bitmap.setDensity(Bitmap.DENSITY_NONE);
  }
}
