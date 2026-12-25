package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.util.*;
import org.json.JSONObject;

/** Competition context carried by the scoreboard, independent of the detail feed. */
final class GameInfo {
  static final GameInfo EMPTY = new GameInfo(0, "", 0, -1, -1, "", "");
  final int year, leg, home, away;
  final String stage, advancing, cards;
  final List<String> goals;
  final Geography.City city;

  GameInfo(int year, String stage, int leg, int home, int away, String advancing, String cards) {
    this(year, stage, leg, home, away, advancing, cards, null, Collections.emptyList());
  }

  private GameInfo(
      int year,
      String stage,
      int leg,
      int home,
      int away,
      String advancing,
      String cards,
      Geography.City city,
      List<String> goals) {
    this.goals = goals;
    this.city = city;
    this.year = year;
    this.stage = stage;
    this.leg = leg;
    this.home = home;
    this.away = away;
    this.advancing = advancing;
    this.cards = cards;
  }

  boolean series() {
    return home >= 0 && away >= 0;
  }

  static GameInfo read(
      League league,
      JSONObject event,
      JSONObject c,
      Match.Team home,
      Match.Team away,
      Geography.City city) {
    JSONObject season = obj(event, "season"), series = obj(c, "series");
    int[] counts = {-1, -1};
    String winner = "", matchWinner = "";
    boolean multi = series.optJSONArray("competitors") != null || c.has("leg");
    boolean playoff = league.basketball() && "playoff".equals(series.optString("type"));
    int leg = obj(c, "leg").optInt("value", 0);
    for (JSONObject team : list(series, "competitors")) {
      String id = team.optString("id");
      int side = id.equals(home.id) ? 0 : id.equals(away.id) ? 1 : -1;
      if (side < 0) continue;
      counts[side] = playoff ? team.optInt("wins", -1) : team.optInt("aggregateScore", -1);
      if (team.optBoolean("winner") && (!playoff || series.optBoolean("completed"))) winner = id;
    }
    for (JSONObject team : list(c, "competitors")) {
      String id = obj(team, "team").optString("id");
      int side = id.equals(home.id) ? 0 : id.equals(away.id) ? 1 : -1;
      if (side < 0) continue;
      if (!league.basketball() && counts[side] < 0)
        counts[side] = team.optInt("aggregateScore", -1);
      multi |= team.has("aggregateScore");
      if (!league.basketball() && team.optBoolean("winner")) matchWinner = id;
    }
    if (!multi && winner.isEmpty()) winner = matchWinner;
    if (series.has("completed") && !series.optBoolean("completed")) winner = "";
    List<String> goals = new ArrayList<>();
    StringBuilder cards = new StringBuilder();
    for (JSONObject item : list(c, "details")) {
      String type = obj(item, "type").optString("text").toLowerCase(Locale.US);
      if (!league.basketball()
          && item.optBoolean("scoringPlay")
          && !item.optBoolean("shootout")
          && !type.contains("shootout")
          && !type.contains("miss")
          && !type.contains("own goal")) {
        String team = obj(item, "team").optString("id");
        String clock = obj(item, "clock").optString("displayValue");
        String id = item.optString("id");
        if (id.isEmpty() && !clock.isEmpty())
          id = clock + "/" + obj(first(item, "athletesInvolved"), "athlete").optString("id");
        if (!team.isEmpty() && !id.isEmpty() && (team.equals(home.id) || team.equals(away.id)))
          goals.add(team + "/" + id);
      }
      if (item.optBoolean("redCard") || type.contains("red card") || type.contains("second yellow"))
        cards
            .append(obj(item, "team").optString("id"))
            .append('/')
            .append(obj(item, "clock").optString("displayValue"))
            .append(',');
    }
    String stage = season.optString("slug");
    if (playoff)
      stage = first(c, "notes").optString("headline", stage).replaceFirst(" - Game [0-9]+.*$", "");
    return new GameInfo(
        season.optInt("year"),
        stage,
        leg,
        counts[0],
        counts[1],
        winner,
        cards.toString(),
        city,
        Collections.unmodifiableList(goals));
  }

  String label(boolean en) {
    if (stage.equals("knockout-round-playoffs") || stage.equals("knockout-round-play-offs"))
      return en ? "Knockout play-offs" : "淘汰赛附加赛";
    if (en) return stage.replace('-', ' ');
    switch (stage) {
      case "mls-cup":
        return "美职联总决赛";
      case "semifinals":
        return "半决赛";
      case "quarterfinals":
        return "四分之一决赛";
      case "final":
      case "finals":
        return "决赛";
      case "group-stage":
        return "小组赛";
      case "round-of-16":
        return "十六强";
      case "round-of-32":
        return "三十二强";
      case "league-phase":
        return "联赛阶段";
      case "regular-season":
        return "常规赛";
      case "post-season":
        return "季后赛";
      default:
        return stage
            .replace("eastern-conference-playoffs---", "东部 · ")
            .replace("western-conference-playoffs---", "西部 · ")
            .replace("round-one", "首轮")
            .replace("wild-card", "外卡赛")
            .replace("semifinals", "半决赛")
            .replace("final", "决赛")
            .replace("East ", "东部")
            .replace("West ", "西部")
            .replace("Semifinals", "半决赛")
            .replace("1st Round", "首轮")
            .replace("Finals", "决赛")
            .replace('-', ' ');
    }
  }

  String seriesLabel(Match m, boolean en) {
    if (!series()) return leg > 0 ? (en ? "Leg " + leg : "第 " + leg + " 回合") : "";
    return (m.nba() ? (en ? "Series " : "系列赛 ") : (en ? "Aggregate " : "总比分 "))
        + (m.nba() ? away + "–" + home : home + "–" + away);
  }

  boolean confirmed(Match m) {
    if (advancing.isEmpty() || m.state != Match.State.FINAL || leg == 1) return false;
    return m.nba()
        ? series()
        : leg >= 2
            || stage.matches("round-of-.*|quarterfinals|semifinals|finals?|.*knockout.*|mls-cup");
  }
}
