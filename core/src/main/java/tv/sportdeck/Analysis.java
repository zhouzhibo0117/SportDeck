package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.util.*;
import org.json.JSONObject;

/** Derived only from a single response. Missing observations never create points or locations. */
final class Analysis {
  static final class Play {
    final int period, elapsed, side, home, away, points;
    final String clock, player, label, athlete, id;
    final long wall;
    final boolean clutch;

    Play(
        JSONObject p,
        int period,
        int elapsed,
        int side,
        int home,
        int away,
        int points,
        String athlete,
        String player,
        String kind,
        boolean clutch) {
      this.period = period;
      this.elapsed = elapsed;
      this.side = side;
      this.home = home;
      this.away = away;
      this.points = points;
      this.athlete = athlete;
      this.player = player;
      this.label = kind;
      this.clutch = clutch;
      clock = obj(p, "clock").optString("displayValue").replace("'", "′");
      wall = Dates.parse(p.optString("wallclock"));
      id = p.optString("id");
    }

    String score() {
      return home + " – " + away;
    }
  }

  static final class Attempt {
    final int side, minute, bucket;
    final double x, y;
    final String kind, player;

    Attempt(int side, int minute, int bucket, double x, double y, String kind, String player) {
      this.side = side;
      this.minute = minute;
      this.bucket = bucket;
      this.x = x;
      this.y = y;
      this.kind = kind;
      this.player = player;
    }
  }

  static final class Record {
    final int side;
    final long date;
    final String title, detail, eventKey;
    final int homeClubScore, awayClubScore;

    Record(int side, long date, String title, String detail) {
      this(side, date, title, detail, "");
    }

    Record(int side, long date, String title, String detail, String eventKey) {
      this(side, date, title, detail, eventKey, -1, -1);
    }

    // Indexed by the teams in the current match, even for the reverse fixture.
    Record(int side, long date, String title, String detail, String eventKey, int home, int away) {
      this.homeClubScore = home;
      this.awayClubScore = away;
      this.eventKey = eventKey;
      this.side = side;
      this.date = date;
      this.title = title;
      this.detail = detail;
    }
  }

  BonusCue bonus;
  final List<Play> plays = new ArrayList<>();
  final List<Attempt> attempts = new ArrayList<>(), recorded = new ArrayList<>();
  final List<Record> meetings = new ArrayList<>(), availability = new ArrayList<>();
  final List<Rotation.Unit> units = new ArrayList<>();
  final List<Play> shootout = new ArrayList<>();
  int duration, redCards, penalties;
  boolean complete, mapAvailable;
  private boolean reliable = true;

  boolean reliable() {
    return reliable;
  }

  final int[] onTarget = new int[2], totalShots = new int[2];
  final int[][] shots = new int[25][2];
  final int[][] corners = new int[25][2];
  final Map<String, String> names = new HashMap<>();

  void parse(JSONObject root, Match m, Match.Detail detail) {
    for (int i = 0; i < 2; i++) {
      for (Match.Player player : detail.sides[i].players)
        if (!player.id.isEmpty()) names.put(player.id, player.en);
    }
    Map<String, Record> latest = new LinkedHashMap<>();
    for (JSONObject t : list(root, "injuries")) {
      int side = SummaryParser.side(m, t);
      if (side < 0) continue;
      for (JSONObject row : list(t, "injuries")) {
        String name = PlayerNames.full(obj(row, "athlete")), status = row.optString("status", "");
        if (name.isEmpty() || status.isEmpty()) continue;
        Record report = new Record(side, Dates.parse(row.optString("date")), name, status);
        // Historical summaries can include the team's latest injury feed.
        if (m.start > 0 && report.date > m.start) continue;
        String id = obj(row, "athlete").optString("id", "");
        if (id.isEmpty() || report.date <= 0) {
          availability.add(report);
          continue;
        }
        String key = side + "." + id;
        Record old = latest.get(key);
        if (old == null || old.date < report.date) latest.put(key, report);
        else if (old.date == report.date && !old.detail.equals(status)) availability.add(report);
      }
    }
    availability.addAll(latest.values());
    Set<String> previousGames = new HashSet<>();
    for (JSONObject series : list(root, "seasonseries")) {
      for (JSONObject e : list(series, "events")) {
        if (!obj(e, "statusType").optBoolean("completed") || m.id.equals(e.optString("id")))
          continue;
        long at = Dates.parse(e.optString("date"));
        if (at <= 0 || at >= m.start) continue;
        List<JSONObject> competitors = list(e, "competitors");
        if (competitors.size() != 2) continue;
        int[] score = {-1, -1};
        int host = -1;
        for (JSONObject c : competitors) {
          String id = obj(c, "team").optString("id");
          int side = SummaryParser.side(m, c);
          if (id.isEmpty() || side < 0) continue;
          score[side] = c.optInt("score", -1);
          if (c.optString("homeAway").equals("home")) host = host == -1 ? side : -2;
        }
        String id = e.optString("id");
        if (host < 0 || score[0] < 0 || score[1] < 0 || !id.isEmpty() && !previousGames.add(id))
          continue;
        meetings.add(
            new Record(
                host,
                at,
                m.teamAt(0).scoreLabel(true) + "  –  " + m.teamAt(1).scoreLabel(true),
                score[m.sideAt(0)] + " – " + score[m.sideAt(1)],
                id.isEmpty() ? "" : m.league.key + ":" + id,
                score[0], score[1]));
      }
    }
    Collections.sort(meetings, (a, b) -> Long.compare(b.date, a.date));
    if (m.nba()) basketball(root, m, detail);
    else soccer(root, m);
    Play last = plays.isEmpty() ? null : plays.get(plays.size() - 1);
    complete =
        reliable
            && m.state == Match.State.FINAL
            && m.scored()
            && (last != null
                ? last.home == m.home.score && last.away == m.away.score
                : m.home.score == 0 && m.away.score == 0 && !list(root, "commentary").isEmpty());
  }

  private void basketball(JSONObject root, Match m, Match.Detail d) {
    List<JSONObject> rows = list(root, "plays");
    Rotation rotation = new Rotation(d, names);
    int h = 0, a = 0;
    duration = GameClock.end(Math.max(4, m.period));
    Set<String> seen = new HashSet<>();
    for (JSONObject row : rows) {
      String id = row.optString("id");
      if (!id.isEmpty() && !seen.add(id)) continue;
      int period = obj(row, "period").optInt("number");
      int t = GameClock.remaining(obj(row, "clock").optString("displayValue"), period);
      if (t < 0) {
        rotation.invalidate();
        if (row.optBoolean("scoringPlay")) reliable = false;
        continue;
      }
      duration = Math.max(duration, GameClock.end(period));
      int time = GameClock.end(period) - t;
      int x = row.optInt("homeScore", -1), y = row.optInt("awayScore", -1);
      if (x < 0 || y < 0) {
        rotation.invalidate();
        if (row.optBoolean("scoringPlay")) reliable = false;
        continue;
      }
      rotation.accept(row, time, period, x - h, y - a);
      if (!plays.isEmpty() && (x == h && y == a || x + y - h - a == 1)) {
        BonusCue attempt = BonusCue.read(row, plays.get(plays.size() - 1), period, time, x, y);
        if (attempt != null) bonus = attempt;
      }
      if (x == h && y == a) continue;
      int side = x != h ? 0 : 1, change = x - h + y - a;
      boolean genuine =
          row.optBoolean("scoringPlay") && change > 0 && change <= 4 && (x == h || y == a);
      if (!plays.isEmpty() && time < plays.get(plays.size() - 1).elapsed) reliable = false;
      if (!genuine && change > 0) reliable = false;
      String athlete = obj(first(row, "participants"), "athlete").optString("id");
      String name = names.get(athlete);
      plays.add(
          new Play(
              row,
              period,
              time,
              side,
              x,
              y,
              genuine ? change : 0,
              athlete,
              name == null ? "" : name,
              genuine ? obj(row, "type").optString("text") : "Correction",
              period >= 4 && t <= 300000 && Math.abs(h - a) <= 5));
      h = x;
      a = y;
    }
    if (m.state == Match.State.FINAL && h == m.home.score && a == m.away.score)
      rotation.finish(duration, units);
  }

  private void soccer(JSONObject root, Match m) {
    JSONObject c = first(obj(root, "header"), "competitions");
    mapAvailable = c.optBoolean("shotMapAvailable");
    int maxPeriod = Math.max(m.period, obj(obj(c, "status"), "period").optInt("number"));
    List<JSONObject> events = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    for (JSONObject event : list(root, "keyEvents")) add(events, seen, event);
    for (JSONObject entry : list(root, "commentary")) add(events, seen, obj(entry, "play"));
    Collections.sort(
        events,
        (a, b) -> {
          int period =
              Integer.compare(obj(a, "period").optInt("number"), obj(b, "period").optInt("number"));
          return period != 0
              ? period
              : Long.compare(SummaryParser.clockOrder(a), SummaryParser.clockOrder(b));
        });
    int h = 0, a = 0, ph = 0, pa = 0;
    for (JSONObject row : events) {
      String kind = obj(row, "type").optString("text");
      int side = SummaryParser.side(m, row), period = obj(row, "period").optInt("number");
      if (side < 0 || period < 1) continue;
      JSONObject clock = obj(row, "clock");
      int sec = clock.optInt("value", -1);
      if (sec < 0) continue;
      JSONObject who = obj(first(row, "participants"), "athlete");
      String name = PlayerNames.full(who), id = who.optString("id");
      if (!name.isEmpty() && !id.isEmpty()) names.put(id, name);
      boolean goal =
          kind.equals("Goal")
              || kind.startsWith("Goal - ")
              || kind.equals("Own Goal")
              || kind.equals("Penalty - Scored")
              || row.optBoolean("scoringPlay");
      if (period == 5 || row.optBoolean("shootout")) {
        if (!kind.startsWith("Penalty")) continue;
        if (goal) {
          if (side == 0) ph++;
          else pa++;
        }
        shootout.add(new Play(row, 5, 7200000, side, ph, pa, goal ? 1 : 0, id, name, kind, false));
        continue;
      }
      if (kind.contains("Red Card") || kind.contains("Second Yellow")) redCards++;
      if (kind.startsWith("Penalty -")) penalties++;
      if (period > 2) maxPeriod = Math.max(maxPeriod, period);
      int bucket =
          Math.max(
              0,
              Math.min(23, Math.min(sec / 300, new int[] {0, 8, 17, 20, 23}[Math.min(period, 4)])));
      if (kind.contains("Corner")) corners[bucket][side]++;
      if (goal) {
        if (side == 0) h++;
        else a++;
        // On a shared match clock the first half ends at 45. Keep stoppage
        // goals at that boundary, in source order, with the original display clock.
        if (sec > 180 * 60) {
          reliable = false;
          continue;
        }
        int mark = period == 1 ? Math.min(sec, 2700) : period == 3 ? Math.min(sec, 6300) : sec;
        if (!plays.isEmpty()) {
          Play prev = plays.get(plays.size() - 1);
          if (prev.period == period && mark * 1000 < prev.elapsed) reliable = false;
          mark = Math.max(mark, prev.elapsed / 1000);
        }
        plays.add(new Play(row, period, mark * 1000, side, h, a, 1, id, name, kind, false));
      }
      if ((goal && !kind.contains("Own"))
          || kind.startsWith("Shot ")
          || kind.startsWith("Penalty -")) {
        shots[bucket][side]++;
        totalShots[side]++;
        if (goal || kind.equals("Shot On Target")) onTarget[side]++;
        double x = row.optDouble("fieldPositionX", -1), y = row.optDouble("fieldPositionY", -1);
        Attempt shot = new Attempt(side, sec / 60, bucket, x, y, kind, name);
        recorded.add(shot);
        if (mapAvailable && x >= 0 && y >= 0 && x <= 100 && y <= 100 && (x > 1 || y > 1))
          attempts.add(shot);
      }
    }
    if (m.state == Match.State.FINAL && (ph != m.home.pens || pa != m.away.pens)) shootout.clear();
    duration =
        maxPeriod > 2 && maxPeriod < 5 || maxPeriod == 5 && eventsHaveExtraTime(events)
            ? 7200000
            : 5400000;
    if (!plays.isEmpty()) duration = Math.max(duration, plays.get(plays.size() - 1).elapsed);
  }

  private static boolean eventsHaveExtraTime(List<JSONObject> events) {
    for (JSONObject r : events) if (obj(r, "period").optInt("number") == 4) return true;
    return false;
  }

  private static void add(List<JSONObject> out, Set<String> seen, JSONObject p) {
    String id = p.optString("id");
    if (!id.isEmpty() && seen.add(id)) out.add(p);
  }
}
