package tv.sportdeck;

import org.json.JSONObject;

/** Preserve the English-language feed's spelling, including accents, across UI languages. */
final class PlayerNames {
  private PlayerNames() {}

  // A dated name must match both the NBA athlete ID and a known name for that ID.
  // For a full season use its final name. For an individual event use the game date.
  private static final Alias[] CHANGES = {
    new Alias("4145", "Lew Alcindor", "Kareem Abdul-Jabbar", 1972, "1971-07-01"),
    new Alias("619", "Akeem Olajuwon", "Hakeem Olajuwon", 1991, "1991-03-09"),
    new Alias("1", "Chris Jackson", "Mahmoud Abdul-Rauf", 1994, "1993-07-07"),
    new Alias("25", "Ron Artest", "Metta World Peace", 2012, "2011-09-16"),
    new Alias("6447", "Enes Kanter", "Enes Kanter Freedom", 2022, "2021-11-29"),
    new Alias("4961", "Lloyd Free", "World B. Free", 1982, "1981-12-08"),
    new Alias("@nbazh", "Lloyd Free", "World B. Free", 1982, "1981-12-08"),
    new Alias("3611", "Brian Williams", "Bison Dele", 1999, "1998-11-16")
  };

  private static final class Alias {
    final String id, early, later;
    final long since;
    final int year;

    Alias(String id, String early, String later, int year, String date) {
      this.id = id;
      this.early = early;
      this.later = later;
      this.year = year;
      this.since = Dates.parse(date + "T00:00Z");
    }
  }

  static Match.Player at(League league, Match.Player p, int year, long start) {
    if (p == null || !league.basketball()) return p;
    for (Alias a : CHANGES) {
      if (!a.id.equals(p.id)
          || !a.early.equals(p.en)
              && !a.later.equals(p.en)
              && !(p.id.equals("6447") && p.en.equals("Enes Freedom"))) continue;
      boolean before = start > 0 ? start < a.since : year > 0 && year < a.year;
      String name = before ? a.early : a.later;
      String brief = name.equals("Metta World Peace") ? "World Peace" : tail(name);
      if (name.equals(p.en) && brief.equals(p.shortEn)) return p;
      return new Match.Player(
          p.id, name, brief, p.number, p.position, p.photo, p.alternate, p.stats);
    }
    return p;
  }

  static String tail(String full) {
    int end = full.length();
    int space = full.lastIndexOf(' ');
    if (space > 0) {
      String suffix = full.substring(space + 1);
      switch (suffix) {
        case "Jr.":
        case "Jr":
        case "Sr.":
        case "Sr":
        case "II":
        case "III":
        case "IV":
        case "V":
          end = space;
          space = full.lastIndexOf(' ', space - 1);
          break;
      }
    }
    while (space > 0) {
      int previous = full.lastIndexOf(' ', space - 1);
      if (previous < 0) break;
      String particle = full.substring(previous + 1, space);
      if (!(" de van von den der da del dos das du di la le el "
              .contains(" " + particle.toLowerCase(java.util.Locale.ROOT) + " ")
          || full.endsWith(" Ben Yedder") && particle.equals("Ben"))) break;
      space = previous;
    }
    return full.substring(space + 1, end);
  }

  /** Initial and family name on the narrow video panel. Speech keeps the display name. */
  static String onAir(String name, String family) {
    String full = TextFit.clean(name).replace('\u00a0', ' ').trim();
    if (full.indexOf(' ') < 1) return full;
    String last = tail(full);
    // Preserve a supplied compound surname but never turn a nickname into a surname.
    if (family != null && family.length() > last.length() && full.endsWith(" " + family))
      last = family;
    int start = full.lastIndexOf(" " + last);
    if (start < 1 || last.isEmpty()) return full;
    return new StringBuilder()
        .appendCodePoint(Character.toUpperCase(full.codePointAt(0)))
        .append('.')
        .append(full.substring(start + 1))
        .toString();
  }

  static String full(JSONObject athlete) {
    for (String key : new String[] {"displayName", "fullName", "shortName"}) {
      if (!athlete.isNull(key)) {
        String value = athlete.optString(key).trim();
        if (!value.isEmpty() && !value.equalsIgnoreCase("null")) return TextFit.clean(value).trim();
      }
    }
    return "";
  }

  static String compact(JSONObject athlete, String full) {
    String last = athlete.isNull("lastName") ? "" : athlete.optString("lastName").trim();
    if (!last.isEmpty() && full.endsWith(last)) return last;
    String brief = athlete.isNull("shortName") ? "" : athlete.optString("shortName").trim();
    if (brief.matches("^[^ ]{1,3}[.] .+")) return brief.substring(brief.indexOf(' ') + 1);
    if (!brief.isEmpty() && !brief.equals(full)) return brief;
    return tail(full);
  }
}
