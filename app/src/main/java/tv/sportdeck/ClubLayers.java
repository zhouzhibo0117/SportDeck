package tv.sportdeck;

import android.graphics.*;

/** Isolate disconnected wings and colour plates once on the image worker, never on a frame. */
final class ClubLayers {
  private ClubLayers() {}

  static Bitmap[] prepare(String id, Bitmap source, int mask) {
    if (mask == 0) return null;
    int w = source.getWidth(), h = source.getHeight();
    int[] pixels = new int[w * h];
    source.getPixels(pixels, 0, w, 0, 0, w, h);
    Bitmap[] layers = new Bitmap[mask + 1];
    if (mask > 5) {
      for (int i = 0; i < pixels.length; i++) {
        int color = pixels[i];
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        float alpha;
        if (mask == 6) alpha = Math.max(ease(196, 59, r), ease(75, 205, b));
        else if (mask == 7)
          alpha = Math.max(i / w > h * .397f ? ease(136, 50, r) * ease(35, 82, b) : 0,
              ease(55, 197, g));
        else if (mask == 8) alpha = ease(129, 40, Math.max(r, Math.max(g, b)));
        else alpha = ease(14, 120, r - g);
        pixels[i] = (Math.round(alpha * Color.alpha(color)) << 24) | (color & 0xffffff);
      }
      Bitmap b = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888);
      layers[mask] = mask == 9 ? outline(b) : b;
    } else {
      int[] tags = components(id, pixels, w, h);
      int[] layer = new int[w * h];
      for (int i = 1; i <= mask; i++) {
        for (int j = 0; j < layer.length; j++) layer[j] = tags[j] == i ? pixels[j] : 0;
        layers[i] = Bitmap.createBitmap(layer, w, h, Bitmap.Config.ARGB_8888);
      }
    }
    return layers;
  }

  private static float ease(int from, int to, int value) {
    return MotionTimeline.smooth((value - from) / (float) (to - from));
  }

  private static Bitmap outline(Bitmap src) {
    Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(out);
    Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
    p.setColorFilter(new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN));
    float radius = src.getWidth() * .0105f;
    for (int n = 0; n < 16; n++) {
      double a = Math.PI * n / 8;
      c.drawBitmap(src, (float) Math.sin(a) * radius, (float) Math.cos(a) * radius, p);
    }
    c.drawBitmap(src, 0, 0, null);
    return out;
  }

  private static int[] components(String id, int[] pixels, int w, int h) {
    int[] tags = new int[pixels.length], stack = new int[pixels.length];
    for (int i = 0; i < tags.length; i++) {
      if (tags[i] != 0 || Color.alpha(pixels[i]) < 103) continue;
      int left = w, right = 0, top = h, count = 1;
      tags[i] = -1;
      stack[0] = i;
      for (int read = 0; read < count; read++) {
        int point = stack[read], x = point % w;
        left = Math.min(x, left);
        right = Math.max(x, right);
        top = Math.min(point / w, top);
        for (int j = 0; j < 4; j++) {
          if (j == 0 && x == 0 || j == 1 && x == w - 1) continue;
          int n = point + (j == 0 ? -1 : j == 1 ? 1 : j == 2 ? -w : w);
          if (n < 0 || n >= tags.length || tags[n] != 0 || Color.alpha(pixels[n]) < 103) continue;
          tags[n] = -1;
          stack[count++] = n;
        }
      }
      int part = layer(id, 100f * left / w, 100f * right / w, 100f * top / h, 100f * count / w / h);
      for (int j = 0; j < count; j++) tags[stack[j]] = part;
    }
    // Keep the antialias fringe attached to each moving piece.
    for (int pass = 0; pass < 3; pass++) {
      for (int i = 0; i < tags.length; i++) {
        if (tags[i] != 0 || Color.alpha(pixels[i]) == 0) continue;
        int n = i % w == 0 ? 0 : tags[i - 1];
        if (n == 0 && i % w < w - 1) n = tags[i + 1];
        if (n == 0 && i + w < tags.length) n = tags[i + w];
        if (n == 0 && i >= w) n = tags[i - w];
        tags[i] = n;
      }
    }
    return tags;
  }

  private static int layer(String id, float x, float right, float y, float area) {
    switch (id) {
      case "119": return right < 42.3f ? 2 : x > 57.7f ? 3 : 1;
      case "314": return y < 40 ? 2 : 1;
      case "318": return area < 1.6f ? 1 : y < 25 ? 2 : y < 39 ? 3 : y < 46 ? 4 : 5;
      case "2923": return area < 1.45f || y > 60 || x > 34 ? 1 : y < 16 ? 2 : y < 26 ? 3 : 4;
      default: throw new IllegalArgumentException("Unknown separated artwork");
    }
  }
}
