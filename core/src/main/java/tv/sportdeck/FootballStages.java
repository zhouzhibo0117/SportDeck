package tv.sportdeck;

import java.util.Locale;
import org.json.JSONObject;

/** The schedule exposes a stage name, the scoreboard a slug. Older seasons use both dialects. */
final class FootballStages {
  private FootballStages() {}

  static String read(
      League league, JSONObject event, JSONObject season, Match.Team home, Match.Team away) {
    String stage = season.optString("slug").trim().toLowerCase(Locale.US);
    if (stage.isEmpty() && BracketSeason.supports(league))
      stage =
          EspnFeed.obj(event, "seasonType")
              .optString("name")
              .trim()
              .toLowerCase(Locale.US)
              .replace(' ', '-');
    int year = season.optInt("year");
    if (league == League.MLS && year == 2004)
      stage = FootballCorrections.mlsStage(event, home, away, stage);
    if (stage.startsWith("regular-season-")) return "regular-season";
    if (stage.equals(year + "-group-stage") || stage.equals("group-stage-" + year))
      return "group-stage";
    if (stage.equals("quarter-finals")) stage = "quarterfinals";
    // The 2003 provider calls both legs of both semis quarter-finals. UEFA's season review
    // identifies Milan v Inter and Madrid v Juventus. Keep the correction within those events.
    if (league == League.CHAMPIONS
        && year == 2002
        && stage.equals("quarterfinals")
        && event.optString("date").startsWith("2003-05-")) {
      switch (event.optString("id") + "/" + home.id + "/" + away.id) {
        case "97613/86/111":
        case "97674/103/110":
        case "97859/110/103":
        case "97885/111/86":
          return "semifinals";
      }
    }
    if (stage.equals("semi-finals")) return "semifinals";
    if (stage.equals("3rd-place")) return "third-place";
    if ((stage.equals("play-off-round") || stage.equals("playoff-round"))
        && BracketSeason.european(league)) return "playoffs";
    if (stage.equals("knockout-round-play-offs")) return "knockout-round-playoffs";
    if (league == League.CHAMPIONS && stage.equals(year + "-second-phase"))
      return "second-group-stage";
    if (league == League.WORLD) {
      // In 1950 the final four played a group. The 1974–82 second rounds were also groups.
      if (year == 1950 && stage.equals("final-stage")) return "final-group";
      if (stage.equals("second-round")) {
        if (year == 1974 || year == 1978 || year == 1982) return "second-group-stage";
        if (year >= 1986 && year <= 2022) return "round-of-16";
      }
      if ((year == 1934 || year == 1938) && stage.equals("preliminary-round")) return "round-of-16";
    }
    return league == League.MLS ? mls(stage, year) : stage;
  }

  // UEFA full-time report: https://www.uefa.com/newsfiles/UCL/2002/1045288_FR.pdf
  static boolean missingShootout(JSONObject event, String phase, Match.Team home, Match.Team away) {
    return event.optString("id").equals("98095")
        && EspnFeed.obj(event, "season").optInt("year") == 2002
        && event.optString("date").startsWith("2003-05-28T")
        && phase.equals("STATUS_FINAL_PEN")
        && home.id.equals("103")
        && away.id.equals("111")
        && home.score == 0
        && away.score == 0
        && home.pens == -1
        && away.pens == -1;
  }

  static Match.Team kicks(Match.Team team, int pens) {
    return new Match.Team(
        team.id,
        team.en,
        team.zh,
        team.shortEn,
        team.abbr,
        team.logo,
        team.record,
        team.color,
        team.score,
        pens,
        team.periods,
        team.stats,
        team.former,
        team.alternateColor);
  }

  private static String mls(String stage, int year) {
    if (stage.equals("final")) return "mls-cup";
    if (stage.equals(year + "-playoffs")) return "conference-playoffs---playoffs";
    String side =
        stage.contains("eastern") ? "eastern-" : stage.contains("western") ? "western-" : "";
    // A missing conference stays unspecified. Never infer a side from the order of fixtures.
    String prefix = side + "conference-playoffs---";
    String round =
        stage
            .replace(side + "conference-playoffs---", "")
            .replace(side + "conference-", "")
            .replace("---eastern-conf", "")
            .replace("---western-conf", "");
    switch (round) {
      case "knockout":
      case "first-round":
        return prefix + "round-one";
      case "play-in-round":
        return prefix + "wild-card";
      case "semi-finals":
      case "semifinals":
        return prefix + "semifinals";
      case "finals":
      case "final":
        return prefix + "final";
      default:
        return stage;
    }
  }
}
