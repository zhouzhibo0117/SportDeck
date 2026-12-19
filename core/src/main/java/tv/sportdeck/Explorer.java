package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.io.*;
import java.net.URLEncoder;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** Read-only lookups. The live scoreboard never accepts a page of search results. */
final class Explorer {
  static final class Data {
    final List<Subject> people = new ArrayList<>();
    final List<Match> games = new ArrayList<>();
    final List<Appearance> logs = new ArrayList<>();
    Rankings table;
    String next = "", nextName = "", nextKey = "";
    Match.Detail detail;

    final Map<String, Integer> rest = new HashMap<>();
    boolean partial;
  }

  static final class Appearance {
    final long start;
    final String id, team, en, zh, result, statistics, competition;
    final League league;

    Appearance(
        long start,
        String id,
        String team,
        String en,
        String zh,
        String result,
        String statistics,
        String competition,
        League league) {
      this.start = start;
      this.id = id;
      this.team = team;
      this.en = en;
      this.zh = zh;
      this.result = result;
      this.statistics = statistics;
      this.competition = competition;
      this.league = league;
    }
  }

  static League loggedLeague(League subject, String name) {
    if (subject.basketball()) return League.NBA;
    String normal = Subject.fold(name);
    for (League l : League.ALL) {
      if (!l.basketball()
          && (Subject.fold(l.en).equals(normal) || Subject.fold(l.compact(true)).equals(normal)))
        return l;
    }
    switch (normal) {
      case "uefachampionsleague":
        return League.CHAMPIONS;
      case "uefaeuropaleague":
        return League.EUROPA;
      case "uefaconferenceleague":
        return League.CONFERENCE;
      case "uefanationsleague":
        return League.NATIONS;
      case "englishpremierleague":
        return League.PREMIER;
      case "fifaworldcup":
        return League.WORLD;
      case "fifaclubworldcup":
        return League.CLUB_WORLD;
      case "afcasiancup":
        return League.ASIAN;
      default:
        return null;
    }
  }

  private final EspnFeed feed;
  private final Catalog names;

  Explorer(EspnFeed f, Catalog c) {
    feed = f;
    names = c;
  }

  private static JSONObject load(String url) throws IOException {
    return Archive.json(Web.get(url, false).bytes);
  }

  Data search(String text) throws IOException {
    String url =
        "https://site.api.espn.com/apis/search/v2?query="
            + URLEncoder.encode(names.searchText(text), "UTF-8")
            + "&limit=15";
    return results(load(url));
  }

  Data results(JSONObject root) {
    Data data = new Data();
    for (JSONObject section : list(root, "results")) {
      String type = section.optString("type");
      boolean player = type.equals("player");
      if (!player && !type.equals("team")) continue;
      for (JSONObject r : list(section, "contents")) {
        League l = League.of(r.optString("defaultLeagueSlug"));
        if (l == null) continue;
        String uid = r.optString("uid");
        if (!uid.startsWith(l.basketball() ? "s:40~l:46~" : "s:600~")) continue;
        String name = Archive.field(r, "displayName"), desc = Archive.field(r, "subtitle");
        Matcher match =
            Pattern.compile(player ? "~a:([0-9]{1,16})$" : "~t:([0-9]{1,16})$").matcher(uid);
        if (!match.find() || name.isEmpty()) continue;
        String id = match.group(1);
        Match.Player p =
            player
                ? names.player(
                    l, id, name, name, "", "", obj(r, "image").optString("default"), new String[0])
                : null;
        Match.Team team =
            player
                ? Subject.team("", desc, desc, "", "")
                : Subject.team(
                    id,
                    name,
                    names.get(l.sport() + "." + id, 1, name),
                    name,
                    obj(r, "image").optString("default"));
        data.people.add(new Subject(l, team, p));
      }
    }
    return data;
  }

  Data recent(Subject subject) throws IOException {
    return recent(
        load(EspnArchive.athlete(subject.league, subject.player.id) + "/overview"), subject.league);
  }

  Data recent(JSONObject root, League l) {
    Data data = new Data();
    JSONObject g = obj(root, "gameLog"), games = obj(g, "events");
    JSONObject stat = first(g, "statistics");
    JSONArray fields = stat.optJSONArray("names");
    Set<String> seen = new HashSet<>();
    for (JSONObject row : list(stat, "events")) {
      String id = row.optString("eventId");
      JSONObject game = obj(games, id);
      long at = Dates.parse(game.optString("gameDate"));
      if (at == 0 || !seen.add(id)) continue;
      JSONObject o = obj(game, "opponent"), t = obj(game, "team");

      String team = Archive.field(t, "abbreviation");
      String competition = Archive.field(game, "leagueAbbreviation");
      League league = loggedLeague(l, competition);
      String name = Archive.field(o, "displayName");
      if (name.isEmpty()) name = o.optString("abbreviation", "–");
      JSONArray values = row.optJSONArray("stats");
      String[] selected =
          l.basketball()
              ? new String[] {"points", "totalRebounds", "assists", "minutes"}
              : new String[] {"totalGoals", "goalAssists", "totalShots", "saves", "appearances"};
      String[] labels =
          l.basketball()
              ? new String[] {"PTS", "REB", "AST", "MIN"}
              : new String[] {"G", "A", "SH", "SV", "APP"};
      StringBuilder line = new StringBuilder();
      if (values != null && fields != null)
        for (int i = 0; i < selected.length; i++)
          for (int k = 0; k < fields.length(); k++)
            if (fields.optString(k).equals(selected[i]) && !values.isNull(k))
              line.append(labels[i]).append(' ').append(values.optString(k)).append("   ");
      data.logs.add(
          new Appearance(
              at,
              id,
              team,
              name,
              names.get(l.sport() + "." + o.optString("id"), 1, name),
              game.optString("gameResult") + "  " + game.optString("score"),
              line.toString().trim(),
              competition,
              league));
      if (data.logs.size() == 5) break;
    }
    JSONObject league = obj(obj(root, "nextGame"), "league"), next = first(league, "events");
    long when = Dates.parse(next.optString("date"));
    League nextLeague = League.of(league.optString("slug"));
    if (when > 0
        && nextLeague != null
        && nextLeague.sport().equals(l.sport())
        && next.optString("id").matches("[0-9]{1,16}"))
      data.nextKey = nextLeague.key + ":" + next.optString("id");
    if (when > 0) {
      data.next = Dates.format(when, "MM/dd  HH:mm");
      data.nextName = next.optString("shortName", next.optString("name"));
    }
    return data;
  }

  List<Match> schedule(Subject s, int season) throws IOException {
    if (s.team == null || !s.team.id.matches("[0-9]{1,16}")) throw new IOException("No team ID");
    String url =
        EspnFeed.base(s.league)
            + "teams/"
            + s.team.id
            + "/schedule"
            + (season > 0 ? "?season=" + season : "");
    List<Match> answer = new ArrayList<>();
    for (Match m : feed.parse(s.league, Web.get(url, false).bytes))
      if (s.team.id.equals(m.home.id) || s.team.id.equals(m.away.id)) answer.add(m);
    Collections.sort(answer, (a, b) -> Long.compare(b.start, a.start));
    return answer;
  }

  Data team(Subject s, int year) throws IOException {
    Data data = new Data();
    data.games.addAll(schedule(s, year));
    return data;
  }

  static Data day(Feed feed, League league, String date) throws IOException {
    Calendar local = Calendar.getInstance(TimeZone.getDefault(), Locale.US);
    local.clear();
    local.set(
        Integer.parseInt(date.substring(0, 4)),
        Integer.parseInt(date.substring(4, 6)) - 1,
        Integer.parseInt(date.substring(6)));
    long start = local.getTimeInMillis();
    local.add(Calendar.DATE, 1);
    long end = local.getTimeInMillis();
    Data result = new Data();
    Set<String> keys = new HashSet<>();
    int loaded = 0;
    for (String day : HistoryWeek.providerDays(start, end - 1)) {
      if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
      try {
        for (Match m : feed.board(league, day))
          if (league == m.league && m.start >= start && m.start < end && keys.add(m.key))
            result.games.add(m);
        loaded++;
      } catch (IOException e) {
        result.partial = true;
      }
    }
    if (loaded == 0) throw new IOException("Date unavailable");
    Collections.sort(result.games, (a, b) -> Long.compare(a.start, b.start));
    return result;
  }

  Data month(League l, String date) throws IOException {
    Data data = new Data();
    data.games.addAll(calendar(l, date));
    return data;
  }

  List<Match> calendar(League l, String date) throws IOException {
    if (!date.matches("[0-9]{4}([0-9]{2})?")) throw new IOException("Invalid calendar");
    String url =
        EspnFeed.base(l)
            + "scoreboard?dates="
            + date
            + "&limit="
            + (date.length() == 4 ? 280 : 160);
    return feed.parse(l, Web.get(url, false).bytes);
  }

  Data rounds(League l, int year) throws IOException {
    Data result = new Data();
    boolean league = l == League.CHAMPIONS || l == League.EUROPA || l == League.CONFERENCE;
    if (l.basketball() || l == League.MLS) {
      for (String month :
          l.basketball() ? new String[] {"04", "05", "06"} : new String[] {"10", "11", "12"}) {
        try {
          for (Match m : calendar(l, year + month))
            if (l.basketball()
                ? m.context.series()
                : m.context.stage.contains("playoffs") || m.context.stage.equals("mls-cup"))
              result.games.add(m);
        } catch (IOException ex) {
          result.partial = true;
        }
      }
    } else {
      for (Match m : calendar(l, Integer.toString(year))) {
        if (league && m.context.year > 0 && m.context.year != year - 1) continue;
        if (!m.context.stage.contains("league-phase")
            && !m.context.stage.contains("group-stage")
            && !m.context.stage.contains("regular-season")) result.games.add(m);
      }
    }
    Collections.sort(result.games, (a, b) -> Long.compare(a.start, b.start));
    return result;
  }

  Data preview(Match m) throws IOException {
    Data data = new Data();
    for (int side = 0; side < 2; side++) {
      if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
      Match.Team team = m.team(side);
      try {
        for (Match game : schedule(new Subject(m.league, team, null), m.context.year)) {
          if (game.start >= m.start || game.state != Match.State.FINAL) continue;
          data.rest.put(team.id, restDays(game.start, m.start));
          break;
        }
      } catch (IOException ex) {
        data.partial = true;
      }
    }
    return data;
  }

  static int restDays(long before, long now) {
    Calendar a = Calendar.getInstance(TimeZone.getTimeZone("America/New_York"), Locale.US);
    a.setTimeInMillis(before);
    a.set(Calendar.HOUR_OF_DAY, 0);
    a.set(Calendar.MINUTE, 0);
    a.set(Calendar.SECOND, 0);
    a.set(Calendar.MILLISECOND, 0);
    int days = 0;
    while (days < 366) {
      a.add(Calendar.DATE, 1);
      if (a.getTimeInMillis() > now) break;
      days++;
    }
    return Math.max(0, days - 1);
  }
}
