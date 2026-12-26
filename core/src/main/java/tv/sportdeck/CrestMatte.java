package tv.sportdeck;

/** Recover the outside transparency of opaque historical NBA crests on the decode worker. */
final class CrestMatte {
  private CrestMatte() {}

  interface Reader {
    void read(int[] pixels);
  }

  /** Null keeps the original, including any transparency supplied by the provider. */
  static int[] extract(int w, int h, Reader reader) {
    int limit = LogoCache.DECODE_SIZE * 3 / 2;
    if (w < 8 || h < 8 || w > limit || h > limit) return null;
    int[] pixels = new int[w * h];
    reader.read(pixels);
    int last = pixels.length - 1;
    if (!paper(pixels[0])
        || !paper(pixels[w - 1])
        || !paper(pixels[last - w + 1])
        || !paper(pixels[last])) return null;
    for (int p : pixels) if ((p >>> 24) != 255) return null;

    // Seed every side. Wordmarks touching a boundary can divide the background into islands.
    int[] queue = new int[pixels.length];
    int end = 0;
    for (int x = 0; x < w; x++) {
      end = visit(pixels, queue, end, x);
      end = visit(pixels, queue, end, x + (h - 1) * w);
    }
    for (int y = 1; y < h - 1; y++) {
      end = visit(pixels, queue, end, y * w);
      end = visit(pixels, queue, end, y * w + w - 1);
    }
    if (end < w + h - 2) return null; // Less than half the perimeter is white.

    // Four neighbours keep enclosed lettering white even across one-pixel diagonal outlines.
    for (int start = 0; start < end; start++) {
      int i = queue[start];
      if (i >= w) end = visit(pixels, queue, end, i - w);
      if (i + w <= last) end = visit(pixels, queue, end, i + w);
      if (i % w > 0) end = visit(pixels, queue, end, i - 1);
      if (i % w < w - 1) end = visit(pixels, queue, end, i + 1);
    }
    // Reject nearly blank images and isolated white corners on a filled rectangular badge.
    if (end * 20 < pixels.length || (pixels.length - end) * 100 < pixels.length) return null;
    unmatte(w, h, pixels, queue);
    return queue;
  }

  private static int minimum(int p) {
    return Math.min(p & 255, Math.min(p >> 8 & 255, p >> 16 & 255));
  }

  // Estimate edge coverage against the closest interior ink. A transparent pixel must
  // stay transparent. Painting an extra contour here creates a pale halo on dark cards.
  private static void unmatte(int w, int h, int[] pixels, int[] output) {
    for (int i = 0; i < pixels.length; i++) {
      int c = pixels[i];
      output[i] = c;
      if (c == 0 || paper(c)) continue;
      int x = i % w, y = i / w;
      boolean boundary = false;
      int strength = 255 - minimum(c), best = strength;
      for (int dy = Math.max(-1, -y); dy <= 1 && y + dy < h; dy++) {
        for (int dx = Math.max(-1, -x); dx <= 1 && x + dx < w; dx++) {
          int other = pixels[i + dy * w + dx];
          if (other == 0) {
            boundary = true;
            continue;
          }
          int darker = 255 - minimum(other);
          if (darker <= best) continue;
          // Compare colours after removing the estimated dilution by the white page.
          int error = 0;
          for (int bits = 0; bits <= 16; bits += 8) {
            int diff =
                (255 - (c >> bits & 255)) * darker - (255 - (other >> bits & 255)) * strength;
            error = Math.max(error, Math.abs(diff));
          }
          if (error <= darker * 24) best = darker;
        }
      }
      if (!boundary || best == strength) continue;
      int alpha = (strength * 255 + best - 1) / best;
      output[i] =
          alpha << 24 | unmix(c >> 16, alpha) << 16 | unmix(c >> 8, alpha) << 8 | unmix(c, alpha);
    }
  }

  // Undo white already mixed into anti-aliased edge pixels before changing their alpha.
  private static int unmix(int channel, int alpha) {
    return 255 - (255 - (channel & 255)) * 255 / alpha;
  }

  private static int visit(int[] pixels, int[] queue, int end, int i) {
    if (paper(pixels[i])) {
      pixels[i] = 0;
      queue[end++] = i;
    }
    return end;
  }

  // Indexed PNGs often quantize the white canvas to a slightly off-white palette entry.
  private static boolean paper(int pixel) {
    return minimum(pixel) >= 235;
  }
}
