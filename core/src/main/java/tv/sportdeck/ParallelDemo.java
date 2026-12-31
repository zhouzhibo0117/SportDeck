package tv.sportdeck;

import java.util.*;
import org.json.*;

/** A fictional final day, parsed and validated like a normal match. Never added to Boards. */
final class ParallelDemo {
  private static Match.Team team(String letter, int score) {
    String name = "Team " + letter;
    return new Match.Team(
        "sample-" + letter,
        name,
        letter + " 队",
        name,
        letter,
        "",
        "",
        0xff506586,
        score,
        -1,
        Collections.emptyList(),
        Collections.emptyMap());
  }

  private static void add(ParallelDay day, String a, String b, int[] home, int[] away)
      throws JSONException {
    Match game =
        new Match(
            League.PREMIER,
            "sample-" + a,
            0,
            Match.State.FINAL,
            "STATUS_FULL_TIME",
            "",
            2,
            team(a, home.length),
            team(b, away.length),
            "",
            "",
            "");
    JSONArray events = new JSONArray();
    for (int side = 0; side < 2; side++)
      for (int minute : side == 0 ? home : away) {
        JSONObject play =
            new JSONObject()
                .put("id", game.id + "/" + minute)
                .put("period", new JSONObject().put("number", minute <= 45 ? 1 : 2))
                .put("type", new JSONObject().put("text", "Goal"))
                .put("team", new JSONObject().put("id", game.team(side).id))
                .put(
                    "clock",
                    new JSONObject().put("value", minute * 60).put("displayValue", minute + "′"));
        events.put(play);
      }
    Match.Detail data = new Match.Detail(game.key, 0);
    data.analysis.parse(new JSONObject().put("keyEvents", events), game, data);
    if (ScoreStory.create(game, data) != null) day.toggle(game, data);
  }

  static ParallelDay sample() {
    ParallelDay day = new ParallelDay();
    day.demo = true;
    try {
      add(day, "A", "C", new int[] {28, 89}, new int[] {83});
      add(day, "B", "D", new int[] {84}, new int[] {87});
    } catch (JSONException ignored) {
      // Incomplete sample data cannot start a simulation.
    }
    day.elapsed = 82 * 60000;
    return day;
  }

  /** Use real finals only when a single competition/date has at least two independent tracks. */
  static ParallelDay loaded(Deck d) {
    Map<String, ParallelDay> days = new LinkedHashMap<>();
    for (Match m : d.boards.games()) {
      if (m.state != Match.State.FINAL || m.start == 0 || ViewerPlayback.hidden(d, m)) continue;
      Match.Detail data = d.boards.details(m);
      if (data == null || !data.analysis.complete || !m.scored()) continue;
      List<Analysis.Play> plays = data.analysis.plays;
      Analysis.Play last = plays.isEmpty() ? null : plays.get(plays.size() - 1);
      if (m.home.score != (last == null ? 0 : last.home)
          || m.away.score != (last == null ? 0 : last.away)) continue;
      String key = m.league.key + "/" + Dates.format(m.start, "yyyyMMdd");
      if (!days.containsKey(key)) days.put(key, new ParallelDay());
      ParallelDay day = days.get(key);
      day.toggle(m, data);
      if (day.games.size() >= 2) return day;
    }
    return null;
  }

  static void launch(Studio u, ParallelDay day) {
    if (day == null || day.games.size() < 2) return;
    for (ParallelDay.Track track : day.games)
      if (!day.demo && ViewerPlayback.hidden(u.d, track.game)) return;
    u.savedDay = u.replay;
    u.replay = day;
    u.open(Studio.View.PLAY);
    day.play(System.currentTimeMillis());
  }

  static void options(Studio u) {
    u.action(
                Icon.PLAY,
                u.t("一键演示 · 末轮争冠", "Play demo · Final-day title race"),
                u.t("模拟四队，从第 82 分钟开始", "4 fictional teams · Starts at 82′"),
                () -> launch(u, sample()))
            .aside =
        ReplayPanels::demo;
    ParallelDay auto = loaded(u.d);
    if (auto != null)
      u.action(
                  Icon.HISTORY,
                  u.t("自动同步同日比赛", "Replay two games from one day"),
                  u.t("同一赛事的两场比赛", "Two games from the same competition"),
                  () -> launch(u, auto))
              .aside =
          p -> ReplayPanels.slots(p, auto, true);
  }
}
