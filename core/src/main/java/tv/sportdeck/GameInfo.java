package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.util.*;
import org.json.JSONObject;

/** Competition context carried by the scoreboard, independent of the detail feed. */
final class GameInfo {
  static final GameInfo EMPTY = new GameInfo(0, "", 0, -1, -1, "", "");
  final int year, leg, home, away, week;
  final String stage, advancing, cards;
  final List<String> goals;
  final Geography.City city;

  GameInfo(int year, String stage, int leg, int home, int away, String advancing, String cards) {
    this(year, stage, leg, home, away, advancing, cards, null, Collections.emptyList(), 0);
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
      List<String> goals,
      int week) {
    this.week = week > 0 && week < 100 ? week : 0;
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
    // A regular-season fixture can carry the later playoff series for the same two teams.
    if (league.basketball()
        && (season.optInt("type") == 2 || "regular-season".equals(season.optString("slug"))))
      series = new JSONObject();
    int[] counts = {-1, -1};
    String winner = "", matchWinner = "";
    boolean multi = series.optJSONArray("competitors") != null || c.has("leg");
    boolean playoff = league.basketball() && "playoff".equals(series.optString("type"));
    int leg = obj(c, "leg").optInt("value", 0);
    if (league == League.MLS
        && !multi
        && (season.optInt("year") == 2004 || season.optInt("year") == 2005)) {
      leg = FootballCorrections.mlsLeg(event, home, away);
      multi = leg != 0;
    }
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
    if (playoff
        && series.optBoolean("completed")
        && counts[0] >= 0
        && counts[1] >= 0
        && counts[0] != counts[1]) winner = counts[0] > counts[1] ? home.id : away.id;
    if (series.has("completed") && !series.optBoolean("completed")) winner = "";
    // In older shootouts (including 1990) the winner flags sometimes contradict the kicks.
    if (!league.basketball()
        && home.pens >= 0
        && away.pens >= 0
        && home.pens != away.pens
        && obj(obj(c, "status"), "type").optString("state").equals("post"))
      winner = home.pens > away.pens ? home.id : away.id;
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
    String stage =
        league.basketball()
            ? BracketSeason.nbaStage(season, c)
            : FootballStages.read(league, event, season, home, away);
    return new GameInfo(
        season.optInt("year"),
        stage,
        leg,
        counts[0],
        counts[1],
        winner,
        cards.toString(),
        city,
        Collections.unmodifiableList(goals),
        obj(event, "week").optInt("number", obj(c, "week").optInt("number")));
  }

  String label(boolean en) {
    // Provider season identifiers (e.g. 2026-27-english-premier-league) are not rounds.
    // Keep the original key for joins, but only show a recognised stage.
    String name = RoundName.label(stage, en);
    return name == null ? "" : name;
  }

  String suffix(boolean en) {
    String name = label(en);
    return name.isEmpty() ? "" : "   ·   " + name;
  }

  String seriesLabel(Match m, boolean en) {
    if (!series()) return leg > 0 ? (en ? "Leg " + leg : "第 " + leg + " 回合") : "";
    return (m.nba() ? (en ? "Series " : "系列赛 ") : (en ? "Aggregate " : "总比分 "))
        + (m.nba() ? away + "–" + home : home + "–" + away);
  }

  boolean confirmed(Match m) {
    if (advancing.isEmpty() || m.state != Match.State.FINAL || leg == 1) return false;
    return m.nba() ? series() : BracketSeason.supports(m.league) && BracketSeason.knockout(m);
  }
}
