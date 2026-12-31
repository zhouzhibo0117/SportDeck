package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.io.IOException;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** An athlete's current profile is independent of the club and statistics of a historical match. */
final class Profile {
  final String name, birthday, team, teamZh, jersey, teamId, sport;
  final String position, origin, originZh, height, weight, draft, college, season, photo;
  private final String bornZh, bornEn;
  String games = "";
  final List<ProfileLabels.Metric> columns;
  final List<String[]> metrics = new ArrayList<>();
  private static final Pattern HEIGHT = Pattern.compile("(\\d+)'\\s*(\\d+)\\x22");
  private static final Pattern KG = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*lbs?");
  private static final Pattern YEAR = Pattern.compile("\\b(?:19|20)\\d\\d\\b");

  static Profile parse(byte[] bytes, String id, Catalog catalog) throws IOException {
    try {
      JSONObject a = new JSONObject(new String(bytes, "UTF-8")).getJSONObject("athlete");
      if (!id.equals(a.optString("id"))) throw new IOException("Wrong athlete");
      return new Profile(a, catalog);
    } catch (JSONException e) {
      throw new IOException("Invalid player profile", e);
    }
  }

  static String isoDate(String date) {
    if (!date.matches("[0-9]{1,2}/[0-9]{1,2}/[12][0-9]{3}")) return "";
    String[] parts = date.split("/");
    Calendar c = new GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.US);
    c.setLenient(false);
    c.clear();
    c.set(Integer.parseInt(parts[2]), Integer.parseInt(parts[1]) - 1, Integer.parseInt(parts[0]));
    try {
      return String.format(
          Locale.US,
          "%04d-%02d-%02d",
          c.get(Calendar.YEAR),
          c.get(Calendar.MONTH) + 1,
          c.get(Calendar.DAY_OF_MONTH));
    } catch (IllegalArgumentException invalid) {
      return "";
    }
  }

  String born(boolean en) {
    return en ? bornEn : bornZh;
  }

  private Profile(JSONObject a, Catalog names) {
    team = obj(a, "team").optString("displayName");
    teamId = Archive.field(obj(a, "team"), "id");
    sport = a.optString("uid").startsWith("s:40~") ? "nba" : "soccer";
    name =
        names.normalizePlayer(
                sport.equals("nba") ? League.NBA : League.PREMIER,
                new Match.Player(
                    a.optString("id"), PlayerNames.full(a), "", "", "", "", new String[0]))
            .en;
    teamZh = names.get(sport + "." + teamId, 1, team);
    jersey = a.optString("jersey");
    birthday = isoDate(a.optString("displayDOB"));
    position = obj(a, "position").optString("abbreviation");
    origin = a.optString("citizenship", a.optString("displayBirthPlace"));
    String code = obj(a, "citizenshipCountry").optString("abbreviation");
    originZh =
        code.equals("GUA") && origin.equalsIgnoreCase("Guam")
            ? "关岛"
            : names.get("country." + code, 1, origin);
    Matcher y = YEAR.matcher(a.optString("displayDOB"));
    String year = y.find() ? y.group() : "";
    String birth = birthday.replace("-", "");
    bornEn = birth.isEmpty() ? year : Dates.civil(birth, true, false);
    bornZh = birth.isEmpty() ? year : Dates.civil(birth, false, false);
    Matcher h = HEIGHT.matcher(a.optString("displayHeight"));
    height =
        h.matches()
            ? Math.round(
                    (Double.parseDouble(h.group(1)) * 12 + Double.parseDouble(h.group(2))) * 2.54)
                + " cm"
            : a.optString("displayHeight");
    Matcher w = KG.matcher(a.optString("displayWeight"));
    weight =
        w.matches()
            ? Math.round(Double.parseDouble(w.group(1)) * .45359237) + " kg"
            : a.optString("displayWeight");
    draft = a.optString("displayDraft");
    college = obj(a, "college").optString("name");
    photo = obj(a, "headshot").optString("href");
    JSONObject summary = obj(a, "statsSummary");
    season = summary.optString("displayName");
    for (JSONObject stat : list(summary, "statistics")) {
      String value = Archive.field(stat, "displayValue").trim();
      if (stat.optString("name").equals("gamesPlayed")
          || stat.optString("abbreviation").equals("GP")) games = value;
      if (value.isEmpty() || metrics.size() >= 4) continue;
      metrics.add(
          new String[] {
            stat.optString("name"),
            stat.optString("abbreviation", stat.optString("displayName")),
            value
          });
    }
    columns = ProfileLabels.columns(this);
  }

  String sample(java.util.List<Archive.Season> history) {
    if (!season.endsWith(" regular season stats")) return "";
    String sample = "";
    for (Archive.Season row : history) {
      if (!row.competition.equals("nba")
          || !season.equals(row.label + " regular season stats")
          || row.values.length < 5
          || !row.values[0].matches("[1-9][0-9]*")) continue;
      if (!sample.isEmpty()) return "";
      if (!team.isEmpty() && !team.equals(row.team)) return "";
      for (String[] metric : metrics) {
        int index =
            metric[0].equals("avgPoints")
                ? 2
                : metric[0].equals("avgRebounds") ? 3 : metric[0].equals("avgAssists") ? 4 : -1;
        if (index >= 0 && !metric[2].equals(row.values[index])) return "";
      }
      sample = row.values[0];
    }
    return sample;
  }
}
