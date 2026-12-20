package tv.sportdeck;

/** Venue names follow the provider's Latin spelling in both broadcast languages. */
final class Venue {
  private Venue() {}

  static String name(String full, String shortName) {
    String label = clean(full);
    return label.isEmpty() ? clean(shortName) : label;
  }

  private static String clean(String value) {
    if (value == null) return "";
    String name = value.trim();
    if (name.isEmpty() || name.equalsIgnoreCase("null") || name.equalsIgnoreCase("TBD")) return "";
    boolean latin = false;
    for (int i = 0; i < name.length(); ) {
      int c = name.codePointAt(i);
      if (Character.isLetter(c)) {
        // Latin-1, Extended A/B and Latin Extended Additional cover the feed's diacritics.
        if (c > 0x024f && !(c >= 0x1e00 && c <= 0x1eff)) return "";
        latin = true;
      }
      i += Character.charCount(c);
    }
    if (!latin) return "";
    return name.contains("  ") || name.indexOf('\n') >= 0 || name.indexOf('\t') >= 0
        ? name.replaceAll("\\s+", " ")
        : name;
  }
}
