package tv.sportdeck;

/** Lift dark lettering against the night surface. Never expand the silhouette or fill its holes. */
final class NightContrast {
  private NightContrast() {}

  // The edge of a dark or navy letter can disappear into the #191e28 card after downsampling.
  // Use a soft falloff *inside* the original mask. Leave contrasting rims and interior ink alone.
  static boolean apply(int[] pixels, int w, int h) {
    return apply(pixels, w, h, "");
  }

  static boolean small(int[] pixels, int w, int h) {
    if (w > 128 || h > 128 || w * h != pixels.length || w < 3 || h < 3) return false;
    // A rectangular opaque source is not a cutout. Never trace the canvas edges.
    int clear = 0;
    for (int c : pixels) if ((c >>> 24) < 20) clear++;
    return clear > pixels.length / 14 && apply(pixels, w, h, "");
  }

  static boolean apply(int[] pixels, int w, int h, String design) {
    if (w < 3 || h < 3) return false;
    boolean changed = lettering(design, pixels, w, h);
    int reach = Math.min(120, Math.max(6, Math.round(Math.max(w, h) * .041f)));
    byte[] distance = new byte[w * h];
    int dark = 0, edge = 0;
    for (int y = 0, i = 0; y < h; y++) {
      for (int x = 0; x < w; x++, i++) {
        if ((pixels[i] >>> 24) < 100) continue;
        int d = 3;
        if (x > 0 && y > 0 && x + 1 < w && y + 1 < h) {
          d = Math.min(reach, 3 + Math.min(distance[i - 1], distance[i - w]));
          d = Math.min(d, 4 + Math.min(distance[i - w + 1], distance[i - w - 1]));
        }
        distance[i] = (byte) d;
      }
    }
    for (int y = h - 1, i = w * h - 1; y >= 0; y--) {
      for (int x = w - 1; x >= 0; x--, i--) {
        int d = distance[i];
        if (d == 0) continue;
        if (d > 3) {
          d = Math.min(d, 3 + Math.min(distance[i + 1], distance[i + w]));
          d = Math.min(d, 4 + Math.min(distance[i + w - 1], distance[i + w + 1]));
          distance[i] = (byte) d;
        }
        if (d == 3) {
          edge++;
          if (light(pixels[i]) < 86) dark++;
        }
      }
    }
    if (dark < 5 || dark * 10 < edge) return changed;
    for (int i = 0; i < pixels.length; i++) {
      int c = pixels[i], lum = light(c);
      if ((c >>> 24) == 0 || lum >= 126 || distance[i] >= reach) continue;
      float amount =
          Math.min(1, (reach - distance[i]) * 1.8f / (reach - 3)) * Math.min(1, (126 - lum) / 72f);
      int tint = c & 0xff000000;
      for (int shift = 0; shift <= 16; shift += 8) {
        int channel = (c >> shift) & 255;
        tint |= Math.round(channel + (248 - channel) * amount * .70f) << shift;
      }
      pixels[i] = tint;
      changed = true;
    }
    return changed;
  }

  // Percentage bands are bounded by transparent gaps in each reviewed design. The Wolves
  // wordmark touches the trees, so select only the dark blue fill, leaving its black keyline.
  private static boolean lettering(String design, int[] pixels, int w, int h) {
    int start = 0, end = 100, tint;
    switch (design) {
      case "MIA1989":
        start = 75;
        tint = 0xf6f7fa;
        break;
      case "PHO1993":
        start = 72;
        tint = 0xc9adff;
        break;
      case "SEA1976":
        start = 62;
        tint = 0x71dc9b;
        break;
      case "MEM2005":
        start = 63;
        tint = 0x90c6f1;
        break;
      case "POR1971":
        end = 14;
        tint = 0xeeeeef;
        break;
      case "MIN1997":
        start = 74;
        tint = 0xb6d4f1;
        break;
      default:
        return false;
    }
    boolean changed = false, blue = design.equals("MIN1997");
    for (int i = start * h / 100 * w; i < end * h / 100 * w; i++) {
      int c = pixels[i];
      if ((c >>> 24) == 0 || light(c) > 112 || blue && ((c & 255) < 55 || ((c >>> 16) & 255) > 28))
        continue;
      pixels[i] = (c & 0xff000000) | tint;
      changed = true;
    }
    return changed;
  }

  private static int light(int c) {
    return (54 * ((c >> 16) & 255) + 183 * ((c >> 8) & 255) + 19 * (c & 255)) >> 8;
  }
}
