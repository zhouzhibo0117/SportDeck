package tv.sportdeck;

import java.text.BreakIterator;
import java.util.Locale;

/** Fit the glyphs actually drawn. Width can change discontinuously at a font-role boundary. */
final class TextFit {
  private TextFit() {}

  static void line(
      Surface s,
      String value,
      float x,
      float y,
      float room,
      float size,
      boolean strong,
      int align,
      int ink) {
    if (value == null || value.isEmpty() || room <= 0 || size <= 0) return;
    value = clean(value);
    float width = s.measure(value, size, strong);
    if (width > room) {
      float floor = Math.min(20, size);
      for (int i = 0; size > floor && width > room && i < 3; i++) {
        size = Math.max(floor, size * room / width * .993f);
        width = s.measure(value, size, strong);
      }
      if (width > room) {
        size = floor;
        if (s.measure(value, size, strong) > room) {
          if (s.measure("…", size, strong) > room) return;
          value = shorten(s, value, room, size, strong);
        }
      }
    }
    s.label(value, x, y, size, strong, align, ink);
  }

  static void fixed(
      Surface s, String text, float x, float y, float room, float size, int align, int color) {
    text = clean(text);
    if (s.measure(text, size, true) > room) {
      if (s.measure("…", size, true) > room) return;
      text = shorten(s, text, room, size, true);
    }
    s.label(text, x, y, size, true, align, color);
  }

  // Provider line breaks, soft breaks and tabs must not become boxes or new rows on Canvas.
  static String clean(String text) {
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c < ' ' || c == '\u2028' || c == '\u2029' || c == '\u200b' || c == '\ufeff')
        return text.replaceAll("[\\u200b\\ufeff]", "")
            .replaceAll("[\\x00-\\x1f\\u2028\\u2029 ]+", " ")
            .trim();
    }
    return text;
  }

  private static String shorten(Surface s, String text, float room, float size, boolean strong) {
    BreakIterator chars = BreakIterator.getCharacterInstance(Locale.ROOT);
    chars.setText(text);
    int low = 0, high = text.length();
    while (chars.following(low) < high) {
      int mid = chars.following((low + high) >>> 1);
      if (mid == high) mid = chars.previous();
      if (s.measure(text.substring(0, mid) + "…", size, strong) <= room) low = mid;
      else high = mid;
    }
    return text.substring(0, low).trim() + "…";
  }

  /** Break at word boundaries first. Split an unbroken name only when the full line cannot fit. */
  static void twoLines(
      Surface s,
      String text,
      float x,
      float y,
      float room,
      float size,
      int align,
      int ink,
      float single) {
    if (text == null || text.isEmpty() || room <= 0) return;
    text = clean(text);
    if (s.measure(text, single, true) <= room) {
      line(s, text, x, y, room, size, true, align, ink);
      return;
    }
    float font = size > 31 ? Math.min(size, 35) : Math.min(size, 23);
    float floor = Math.min(20, font);
    int split = split(s, text, room, floor);
    if (split <= 0 || split >= text.length()) {
      line(s, text, x, y, room, size, true, align, ink);
      return;
    }
    String first = text.substring(0, split).trim(), last = text.substring(split).trim();
    float widest = Math.max(s.measure(first, font, true), s.measure(last, font, true));
    if (widest > room) font = Math.max(floor, font * room / widest * .99f);
    // A narrow two-line cell must not silently shrink just one line.
    if (s.measure(first, font, true) > room || s.measure(last, font, true) > room) font = floor;
    float delta = Math.round(font * .63f);
    fixed(s, first, x, y - delta, room, font, align, ink);
    fixed(s, last, x, y + delta, room, font, align, ink);
  }

  private static int split(Surface s, String text, float room, float size) {
    float best = Float.MAX_VALUE;
    int split = -1;
    for (int i = 1; i < text.length() - 1; i++) {
      char c = text.charAt(i);
      boolean space = Character.isWhitespace(c);
      if (!space && c != '-' && c != '‐') continue;
      int pos = space ? i : i + 1;
      float widest = widest(s, text, pos, size);
      if (widest <= room && widest < best) {
        split = pos;
        best = widest;
      }
    }
    if (split >= 0 || s.measure(text, size, true) <= room) return split;
    BreakIterator chars = BreakIterator.getCharacterInstance(Locale.ROOT);
    chars.setText(text);
    // The closest boundary on either side of half the rendered width minimizes the longer line.
    float half = s.measure(text, size, true) / 2;
    int left = 0, right = text.length();
    while (chars.following(left) < right) {
      int mid = chars.following((left + right) >>> 1);
      if (mid == right) mid = chars.previous();
      if (s.measure(text.substring(0, mid), size, true) < half) left = mid;
      else right = mid;
    }
    if (left == 0) return right;
    if (right == text.length()) return left;
    return widest(s, text, left, size) <= widest(s, text, right, size) ? left : right;
  }

  private static float widest(Surface s, String text, int pos, float size) {
    return Math.max(
        s.measure(text.substring(0, pos).trim(), size, true),
        s.measure(text.substring(pos).trim(), size, true));
  }
}
