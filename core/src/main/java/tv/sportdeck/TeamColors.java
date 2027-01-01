package tv.sportdeck;

/**
 * The two colours of one match, in scoreboard order. The same swatch must work for a thin line, a
 * team code and a number on either the card or the lighter/darker inset used as its track.
 */
final class TeamColors {
  static final int UNKNOWN = 0xff465365;
  private static final int WHITE = 0xffffffff, BLACK = 0xff000000;
  private static final double[] LINEAR = new double[256];

  static {
    for (int i = 0; i < LINEAR.length; i++) {
      double c = i / 255.0;
      LINEAR[i] = c <= .04045 ? c / 12.92 : Math.pow((c + .055) / 1.055, 2.4);
    }
  }

  final boolean dark;
  final int left, right;

  TeamColors(Match.Team a, Match.Team b, boolean dark) {
    this.dark = dark;
    int u = primary(a), v = primary(b);
    int foreground = dark ? WHITE : BLACK;
    int x = readable(u == 0 ? foreground : u, dark);
    int y = readable(v == 0 ? foreground : v, dark);
    if (similar(x, y, dark)) {
      // Prefer an actual alternate shirt colour over inventing a new team hue.
      int ax = alternate(a, x, dark), by = alternate(b, y, dark);
      if (!similar(x, by, dark)) y = by;
      else if (!similar(ax, y, dark)) x = ax;
      else if (!similar(ax, by, dark)) {
        x = ax;
        y = by;
      } else {
        // Different shades of the original hues. Keep the known side intact when only one is present.
        if (u == 0 && v != 0) x = separate(y, x, dark);
        else y = separate(x, y, dark);
      }
    }
    left = x;
    right = y;
  }

  int slot(int index) {
    return index == 0 ? left : right;
  }

  long lineKey(int endPeriod) {
    return ((long) endPeriod << 48) | ((long) (left & 0xffffff) << 24) | (right & 0xffffff);
  }

  private static int primary(Match.Team t) {
    if (t == null) return 0;
    if (known(t.color)) return t.color;
    if (known(t.alternateColor)) return t.alternateColor;
    return CrestColors.swatch(t.logo, false);
  }

  private static boolean known(int color) {
    return color >>> 24 == 255 && color != UNKNOWN;
  }

  private static int alternate(Match.Team t, int base, boolean dark) {
    if (t == null) return base;
    if (known(t.alternateColor)) {
      int alt = readable(t.alternateColor, dark);
      if (!similar(alt, base, dark)) return alt;
    }
    int badge = CrestColors.swatch(t.logo, false);
    if (badge == 0) return base;
    int hue = readable(badge, dark);
    if (!similar(hue, base, dark)) return hue;
    int other = CrestColors.swatch(t.logo, true);
    return other == 0 ? base : readable(other, dark);
  }

  static double luminance(int c) {
    return .2126 * LINEAR[c >> 16 & 255] + .7152 * LINEAR[c >> 8 & 255] + .0722 * LINEAR[c & 255];
  }

  // Relative luminance bounds give at least 4.5:1 against both card and inset in each theme.
  private static boolean legible(int color, boolean dark) {
    return dark ? luminance(color) >= .335 : luminance(color) <= .105;
  }

  private static int readable(int color, boolean dark) {
    if (legible(color, dark)) return color;
    // Brighten a dark kit at constant hue before adding white, to avoid washing out navy or green.
    if (dark) {
      int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
      int peak = Math.max(r, Math.max(g, b));
      if (peak > 0) {
        int vivid = BLACK | r * 255 / peak << 16 | g * 255 / peak << 8 | b * 255 / peak;
        if (legible(vivid, true)) return toward(color, vivid, true);
        color = vivid;
      }
    }
    return toward(color, dark ? WHITE : BLACK, dark);
  }

  private static int toward(int from, int to, boolean dark) {
    int lo = 0, hi = 256;
    while (hi - lo > 1) {
      int mid = (lo + hi) / 2;
      if (legible(Painter.blend(from, to, mid / 256f), dark)) hi = mid;
      else lo = mid;
    }
    return Painter.blend(from, to, hi / 256f);
  }

  /** Weighted sRGB separation, with a lower threshold in the narrower gamut on pale surfaces. */
  static boolean similar(int a, int b, boolean dark) {
    int r = (a >> 16 & 255) - (b >> 16 & 255), g = (a >> 8 & 255) - (b >> 8 & 255);
    int blue = (a & 255) - (b & 255), limit = dark ? 48 : 40;
    return 2 * r * r + 4 * g * g + 3 * blue * blue < 9 * limit * limit;
  }

  private static int separate(int fixed, int other, boolean dark) {
    int paper = dark ? WHITE : BLACK;
    int tint = Painter.blend(other, paper, .73f);
    if (!similar(fixed, tint, dark)) return tint;
    int shade = toward(dark ? BLACK : WHITE, other, dark);
    if (!similar(fixed, shade, dark)) return shade;
    // Monochrome and unreported kits can be identical even at the two boundaries.
    int grey = dark ? 0xff9d9d9d : 0xff5a5a5a;
    return similar(fixed, paper, dark) ? grey : paper;
  }
}
