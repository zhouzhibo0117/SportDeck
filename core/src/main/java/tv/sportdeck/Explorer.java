package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.io.*;
import java.net.URLEncoder;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** Search results use a separate read-only collection. */
final class Explorer {
  static final class Data {
    final List<Subject> people = new ArrayList<>();
    final List<Match> games = new ArrayList<>();
    final List<Appearance> logs = new ArrayList<>();
    Rankings table;
    Bracket tree;
    long nextStart;
    String nextName = "", nextKey = "";
    Match.Detail detail;
    final Map<String, Match.Detail> recap = new HashMap<>();

    final Map<String, Integer> rest = new HashMap<>();
    boolean partial;
  }

  static final class Appearance {
    final long start;
    final String id, team, en, zh, result, competition;
    final List<ProfileLabels.Metric> metrics;
    final League league;

    Appearance(
        long start,
        String id,
        String team,
        String en,
        String zh,
        String result,
        List<ProfileLabels.Metric> metrics,
        String competition,
        League league) {
      this.start = start;
      this.id = id;
      this.team = team;
      this.en = en;
      this.zh = zh;
      this.result = result;
      this.metrics = metrics;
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
        if (!player) name = Catalog.full(l, id, name);
        Match.Player p =
            player
                ? names.player(
                    l, id, name, name, "", "", obj(r, "image").optString("default"), new String[0])
                : null;
        Match.Team team =
            player
                ? Subject.team("", desc, names.get(l.sport() + ".", 1, desc), "", "")
                : Subject.team(
                    id,
                    name,
                    names.get(l.sport() + "." + id, 1, name),
                    names.code(l, id, ""),
                    names.badge(l, id, obj(r, "image").optString("default")));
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
      List<ProfileLabels.Metric> metrics = new ArrayList<>();
      if (values != null && fields != null)
        for (String key : selected) {
          for (int k = 0; k < fields.length(); k++) {
            if (!fields.optString(k).equals(key) || values.isNull(k)) continue;
            String value = values.optString(k).trim();
            if (!value.isEmpty()) metrics.add(new ProfileLabels.Metric(key, value, ""));
            break;
          }
        }
      data.logs.add(
          new Appearance(
              at,
              id,
              team,
              name,
              names.get(l.sport() + "." + o.optString("id"), 1, name),
              game.optString("gameResult") + "  " + game.optString("score"),
              metrics,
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
      data.nextStart = when;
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
    return schedule(s, season, load(url));
  }

  List<Match> schedule(Subject s, int season, JSONObject root) throws IOException {
    // An archive schedule can still identify the current season at the root. Only event years
    // identify the requested edition, including postponed competitions such as EURO 2020.
    boolean football = !s.league.basketball();
    Set<String> foreign = new HashSet<>(), seen = new HashSet<>();
    if (football) {
      String team = obj(root, "team").optString("id");
      if (!team.isEmpty() && !team.equals(s.team.id)) throw new IOException("Wrong team");
      for (JSONObject event : list(root, "events")) {
        String slug = obj(event, "league").optString("slug");
        if (!slug.isEmpty() && !s.league.key.equals(slug)) foreign.add(event.optString("id"));
      }
    }
    List<Match> answer = new ArrayList<>();
    for (Match m : feed.parseBoard(s.league, root)) {
      if (football
          && (season > 0 && m.context.year != season || foreign.contains(m.id) || !seen.add(m.key)))
        continue;
      if (s.team.id.equals(m.home.id) || s.team.id.equals(m.away.id)) answer.add(m);
    }
    Collections.sort(answer, (a, b) -> Long.compare(b.start, a.start));
    return answer;
  }

  Data team(Subject s, int year) throws IOException {
    Data data = new Data();
    if (FootballEuro.covers(s.league, year) && s.team != null) {
      for (Match game : rounds(s.league, year).games)
        if (s.team.id.equals(game.home.id) || s.team.id.equals(game.away.id)) data.games.add(game);
      Collections.reverse(data.games);
    } else data.games.addAll(schedule(s, year));
    return data;
  }

  interface CalendarRead {
    List<Match> load(String key, Data result) throws IOException;
  }

  static Data day(Feed feed, League league, String date) throws IOException {
    if (date.length() != 8) throw new IOException("Invalid day");
    return calendar(league, date, (key, result) -> feed.board(league, key));
  }

  Data month(League league, String date) throws IOException {
    if (date.length() != 6 || Dates.pretty(date, true).isEmpty())
      throw new IOException("Invalid month");
    return period(league, GamePeriod.date(date));
  }

  Data period(League league, GamePeriod period) throws IOException {
    return calendar(
        league,
        period,
        (key, result) -> {
          // A regular NBA month can exceed 220 games. Flag a capped or incomplete response.
          int limit = 280;
          JSONObject root = load(base(league) + "scoreboard?dates=" + key + "&limit=" + limit);
          List<Match> games = feed.parseBoard(league, root);
          int count = root.optJSONArray("events").length();
          if (count >= limit || games.size() < count) result.partial = true;
          return games;
        });
  }

  private static List<String> providerDays(long start, long last) {
    LinkedHashSet<String> keys = new LinkedHashSet<>();
    for (long t = last; t > start; t -= 12 * 3600000L) keys.add(Dates.eventDate(t, 0));
    keys.add(Dates.eventDate(start, 0));
    return Collections.unmodifiableList(new ArrayList<>(keys));
  }

  /** ESPN groups games in Eastern time. Filter both calendar views by the same local interval. */
  static Data calendar(League league, String date, CalendarRead read) throws IOException {
    if (Dates.pretty(date, true).isEmpty()) throw new IOException("Invalid calendar date");
    return calendar(league, GamePeriod.date(date), read);
  }

  // The scoreboard accepts a provider day or month. A week needs at most two month slices.
  static Data calendar(League league, GamePeriod period, CalendarRead read) throws IOException {
    long start = period.start, end = period.end;
    Set<String> queries = new LinkedHashSet<>();
    if (period.unit == GamePeriod.Unit.MONTH) queries.add(period.key);
    for (String day : providerDays(start, end - 1)) {
      if (period.unit == GamePeriod.Unit.WEEK) queries.add(day.substring(0, 6));
      else if (period.unit == GamePeriod.Unit.DAY
          || period.unit == GamePeriod.Unit.NIGHT
          || !day.startsWith(period.key)) queries.add(day);
    }
    Data result = new Data();
    Set<String> keys = new HashSet<>();
    int loaded = 0;
    for (String query : queries) {
      if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
      try {
        for (Match m : read.load(query, result))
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

  Data rounds(League l, int year) throws IOException {
    return feed.tournaments.load(l, year);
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
