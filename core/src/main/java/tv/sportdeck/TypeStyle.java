package tv.sportdeck;

/** Font roles use the board's design units, independent of the television resolution. */
enum TypeStyle {
  BODY("Inter-400"),
  NUMBER("Inter-500"),
  LABEL("Inter-600"),
  TITLE("Inter-700"),
  STAT("BarlowCondensed-Bold"),
  SCORE("BarlowCondensed-ExtraBold");

  final String asset;

  TypeStyle(String face) {
    asset = "fonts/" + face + ".ttf";
  }

  static TypeStyle of(String text, float size, boolean strong) {
    if (size >= 72 && text.equals("–")) return SCORE;
    if (numeric(text)) {
      if (size >= 72) return SCORE;
      if (strong && size >= 29) return STAT;
      return strong ? LABEL : NUMBER;
    }
    return !strong ? BODY : size >= 36 ? TITLE : LABEL;
  }

  boolean tabular(String text) {
    return this == SCORE || this == STAT || this == NUMBER || this == LABEL && numeric(text);
  }

  /** Compact figures, clocks and ratios. Names, dates with words and shirt labels stay in Inter. */
  private static boolean numeric(String text) {
    boolean digit = false;
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c >= '0' && c <= '9') digit = true;
      else if (".,–−—+-/: %’'×".indexOf(c) < 0) return false;
    }
    return digit;
  }
}
