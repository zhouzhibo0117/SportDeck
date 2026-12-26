package tv.sportdeck;

import org.json.JSONObject;

/**
 * Missing fields in a few finished archive records. Each key requires the UTC event day, ESPN event
 * ID, home ID and goals, away ID and goals. The league and provider edition are also checked.
 */
final class FootballCorrections {
  private FootballCorrections() {}

  private static String key(JSONObject event, Match.Team home, Match.Team away) {
    String date = event.optString("date");
    int year = EspnFeed.obj(event, "season").optInt("year");
    if (date.length() < 10 || !date.startsWith(year + "-")) return "";
    return date.substring(0, 10)
        + "/"
        + event.optString("id")
        + "/"
        + home.id
        + ":"
        + home.score
        + "/"
        + away.id
        + ":"
        + away.score;
  }

  // MLS Cup Playoffs record book, p. 13, 2004 and 2005 conference semifinal legs.
  // https://images.mlssoccer.com/image/upload/fl_attachment/prd-league/qpyatsqk5xbgwxbqe52y.pdf#page=13
  static int mlsLeg(JSONObject event, Match.Team home, Match.Team away) {
    switch (key(event, home, away)) {
      case "2004-10-22/167858/184:1/187:0":
      case "2004-10-23/167852/189:1/183:0":
      case "2004-10-23/167854/190:0/193:2":
      case "2004-10-24/167856/191:2/186:0":
      case "2005-10-22/190184/182:0/193:0":
      case "2005-10-22/190186/184:0/185:0":
      case "2005-10-22/190185/190:1/189:0":
      case "2005-10-23/190187/187:3/191:1":
        return 1;
      case "2004-10-30/167855/193:2/190:0":
      case "2004-10-30/167859/187:2/184:0":
      case "2004-10-30/167857/186:3/191:0":
      case "2004-10-31/167853/183:1/189:1":
      case "2005-10-29/190190/191:1/187:1":
      case "2005-10-29/190189/185:2/184:2":
      case "2005-10-30/190188/189:3/190:1":
      case "2005-10-30/190191/193:0/182:4":
        return 2;
      default:
        return 0;
    }
  }

  // ESPN filed both conference finals and MLS Cup 2004 under the regular season.
  static String mlsStage(JSONObject event, Match.Team home, Match.Team away, String stage) {
    switch (key(event, home, away)) {
      case "2004-11-06/168949/186:2/187:0":
        return "western-conference-playoffs---final";
      case "2004-11-07/168950/193:3/189:3":
        return "eastern-conference-playoffs---final";
      case "2004-11-14/168975/186:2/193:3":
        return "mls-cup";
      default:
        return stage;
    }
  }

  // Home and away kicks, in provider order. Asian Cup: https://www.rsssf.org/tables/07asch.html
  static String shootout(League l, JSONObject event, Match.Team home, Match.Team away) {
    int year = EspnFeed.obj(event, "season").optInt("year");
    if (l == League.MLS && (year == 2004 || year == 2005)) {
      switch (key(event, home, away)) {
        case "2004-11-07/168950/193:3/189:3":
          return "43";
        case "2005-10-29/190189/185:2/184:2":
          return "45";
      }
    }
    if (l == League.ASIAN && year == 2007) {
      switch (key(event, home, away)) {
        case "2007-07-21/221885/627:1/628:1":
        case "2007-07-25/222987/4375:0/451:0":
          return "43";
        case "2007-07-22/221887/469:0/451:0":
          return "24";
        case "2007-07-28/223072/451:0/627:0":
          return "65";
      }
    }
    return "";
  }
}
