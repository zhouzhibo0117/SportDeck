package tv.sportdeck;

import org.json.JSONObject;

/** Preserve the English-language feed's spelling, including accents, across UI languages. */
final class PlayerNames {
  private PlayerNames() {}

  static String full(JSONObject athlete) {
    for (String key : new String[] {"displayName", "fullName", "shortName"}) {
      if (!athlete.isNull(key)) {
        String value = athlete.optString(key).trim();
        if (!value.isEmpty()) return value;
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
    int space = full.lastIndexOf(' ');
    return space >= 0 ? full.substring(space + 1) : full;
  }
}
