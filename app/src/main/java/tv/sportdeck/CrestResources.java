package tv.sportdeck;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/**
 * Optional artwork packaged with the private Beta. Resource IDs are queried once per visible crest.
 */
final class CrestResources {
  private final Resources res;
  final CrestIndex index;

  CrestResources(Context context) {
    res = context.getResources();
    String app = context.getPackageName();
    index = new CrestIndex(name -> res.getIdentifier(name, "drawable", app));
  }

  // Run on the badge worker. Each request owns its Drawable and never modifies the shared state.
  Bitmap render(int id, int edge) {
    Drawable badge = res.getDrawable(id, null).mutate();
    int w = Math.max(1, badge.getIntrinsicWidth()), h = Math.max(1, badge.getIntrinsicHeight());
    // Supersample thin paths before the TV performs its final fractional scaling.
    // A single bilinear sample of a 512px wordmark can skip entire letter stems.
    int bound = edge == 512 && res.getDisplayMetrics().widthPixels <= 1920 ? 256 : edge;
    int raster = edge == 128 ? 256 : edge;
    float scale = (float) raster / Math.max(w, h);
    Bitmap image =
        Bitmap.createBitmap(
            Math.max(1, Math.round(w * scale)),
            Math.max(1, Math.round(h * scale)),
            Bitmap.Config.ARGB_8888);
    Canvas canvas = new Canvas(image);
    badge.setBounds(0, 0, image.getWidth(), image.getHeight());
    badge.draw(canvas);
    image = BadgeBitmap.reduce(image, bound);
    image.setHasMipMap(true);
    image.prepareToDraw();
    return image;
  }
}
