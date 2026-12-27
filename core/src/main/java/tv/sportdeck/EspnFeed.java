package tv.sportdeck;

import java.io.*;
import java.util.*;
import org.json.*;

/** Public ESPN website feed. It has no guaranteed availability or update interval. */
public final class EspnFeed implements Feed {
  private final Catalog names;
  private final ArchiveFeed archive;
  private final SquadFeed squads;

  public SquadFeed squads() {
    return squads;
  }

  public ArchiveFeed archive() {
    return archive;
  }

  private final Disk cache;
  private final SummaryParser summary;
  private final RankingArchive rankings;
  final SeasonFeed tournaments =
      new SeasonFeed(
          this,
          (league, date, limit) ->
              Web.get(base(league) + "scoreboard?dates=" + date + "&limit=" + limit, false).bytes);

  public EspnFeed(Catalog names, Disk cache) {
    this.names = names;
    archive = new EspnArchive(names);
    squads = new SquadFeed(names, url -> Archive.json(Web.get(url, false).bytes));
    this.cache = cache;
    this.summary = new SummaryParser(names);
    this.rankings = new RankingArchive(names, url -> Archive.json(Web.get(url, false).bytes));
  }

  @Override
  public Explorer explorer() {
    return new Explorer(this, names);
  }

  static String base(League l) {
    return "https://site.api.espn.com/apis/site/v2/sports/"
        + (l.basketball() ? "basketball/" : "soccer/")
        + l.key
        + "/";
  }

  @Override
  public List<Match> board(League l, String day) throws IOException {
    if (!day.isEmpty() && !day.matches("[0-9]{8}")) throw new IOException("Invalid date");
    String url = base(l) + "scoreboard" + (day.isEmpty() ? "" : "?dates=" + day + "&limit=280");
    byte[] raw = Web.get(url, false).bytes;
    List<Match> board = parse(l, raw);
    if (cache != null && day.isEmpty()) cache.put(l.key, raw, System.currentTimeMillis(), 86400);
    return board;
  }

  @Override
  public Rankings rankings(League league, Rankings.Metric metric) throws IOException {
    return rankings(league, metric, 0);
  }

  @Override
  public Rankings rankings(League league, Rankings.Metric metric, int season) throws IOException {
    return rankings.load(league, metric, season);
  }

  @Override
  public Profile profile(League league, String athleteId) throws IOException {
    String url = EspnArchive.athlete(league, athleteId);
    return Profile.parse(Web.get(url, false).bytes, athleteId, names);
  }

  @Override
  public Match.Detail detail(Match game) throws IOException {
    return summary.parse(
        game, Web.get(base(game.league) + "summary?event=" + game.id, false).bytes);
  }

  @Override
  public List<Saved> restore() {
    if (cache == null) return Collections.emptyList();
    List<Saved> batch = new ArrayList<>();
    for (League league : League.values()) {
      if (Thread.currentThread().isInterrupted()) break;
      Disk.Entry entry = cache.get(league.key, System.currentTimeMillis());
      if (entry == null) continue;
      try {
        batch.add(new Saved(league, parse(league, entry.data), entry.saved));
      } catch (IOException | RuntimeException ignored) {
        // Corrupt data for one competition must not prevent the other caches from loading.
      }
    }
    return batch;
  }

  public List<Match> parse(League l, byte[] data) throws IOException {
    try {
      return parseBoard(l, new JSONObject(new String(data, "UTF-8")));
    } catch (JSONException e) {
      throw new IOException("Invalid scoreboard", e);
    }
  }

  List<Match> parseBoard(League l, JSONObject root) throws IOException {
    JSONArray events = root.optJSONArray("events");
    if (events == null) throw new IOException("No events");
    JSONObject league = first(root, "leagues");
    String slug = league.optString("slug");
    if (!slug.isEmpty() && !slug.equals(l.key)) throw new IOException("Wrong competition");
    JSONArray logos = league.optJSONArray("logos");
    String logo = competitionLogo(logos, false);
    String darkLogo = competitionLogo(logos, true);
    List<Match> result = new ArrayList<>();
    for (int i = 0; i < events.length(); i++) {
      JSONObject e = events.optJSONObject(i);
      if (e == null) continue;
      JSONObject c = first(e, "competitions"), v = obj(c, "venue");
      JSONObject status = obj(c, "status");
      if (!status.has("type")) status = obj(e, "status");
      JSONObject type = obj(status, "type");
      String phase = type.optString("name"), id = e.optString("id");
      long start = Dates.parse(e.optString("date"));
      Match.State state = state(type);
      if (!id.matches("[0-9]{1,16}") || start == 0 || state == null) continue;
      Match.Team home = null, away = null;
      for (JSONObject t : list(c, "competitors")) {
        if ("home".equals(t.optString("homeAway"))) home = team(l, t, state);
        if ("away".equals(t.optString("homeAway"))) away = team(l, t, state);
      }
      if (home == null || away == null || home.id.equals(away.id)) continue;
      if (l == League.CHAMPIONS
          && state == Match.State.FINAL
          && FootballStages.missingShootout(e, phase, home, away)) {
        home = FootballStages.kicks(home, 3);
        away = FootballStages.kicks(away, 2);
      } else if ((l == League.MLS || l == League.ASIAN)
          && state == Match.State.FINAL
          && home.pens == -1
          && away.pens == -1) {
        String kicks = FootballCorrections.shootout(l, e, home, away);
        if (!kicks.isEmpty()) {
          home = FootballStages.kicks(home, kicks.charAt(0) - '0');
          away = FootballStages.kicks(away, kicks.charAt(1) - '0');
        }
      }
      String venue = Venue.name(v.optString("fullName"), v.optString("shortName")),
          venueId = v.optString("id"),
          key = "venue." + l.sport() + "." + venueId;
      String photo =
          l.basketball() && venueId.matches("[0-9]+")
              ? "https://a.espncdn.com/i/venues/nba/day/" + venueId + ".jpg"
              : "";
      result.add(
          new Match(
              l,
              id,
              start,
              state,
              phase,
              status.optString("displayClock").replace("'", "′"),
              status.optInt("period"),
              home,
              away,
              Venue.at(l, venueId, start, venue),
              names.get(key, 2, photo),
              logo,
              darkLogo,
              GameInfo.read(l, e, c, home, away, Geography.City.lookup(names, key))));
    }
    if (events.length() > 0 && result.isEmpty()) throw new IOException("Unrecognized event schema");
    return Collections.unmodifiableList(result);
  }

  // The feed labels the two themes in rel. Array order and CDN paths vary by competition.
  private static String competitionLogo(JSONArray logos, boolean dark) {
    if (logos == null) return "";
    String unlabelled = "";
    for (int i = 0; i < logos.length(); i++) {
      JSONObject entry = logos.optJSONObject(i);
      if (entry == null || entry.isNull("href")) continue;
      JSONArray tags = entry.optJSONArray("rel");
      boolean night = false, standard = false;
      for (int j = 0; tags != null && j < tags.length(); j++) {
        String tag = tags.optString(j);
        if ("dark".equalsIgnoreCase(tag)) night = true;
        if ("default".equalsIgnoreCase(tag)) standard = true;
      }
      if (night != dark) continue;
      String url = CompetitionMarks.secure(entry.optString("href").trim());
      if (url.isEmpty() || !Web.allowed(url, true)) continue;
      if (night || standard) return url;
      if (unlabelled.isEmpty()) unlabelled = url;
    }
    return unlabelled;
  }

  private static Match.State state(JSONObject type) {
    String n = type.optString("name");
    if (n.contains("CANCEL") || n.contains("ABANDON")) return Match.State.CANCELLED;
    if (n.contains("POSTPON")) return Match.State.POSTPONED;
    if (n.contains("SUSPEND") || n.contains("DELAY")) return Match.State.PAUSED;
    switch (type.optString("state")) {
      case "in":
        return Match.State.LIVE;
      case "post":
        return type.has("completed")
                && !type.optBoolean("completed")
                && !n.contains("FINAL")
                && !n.contains("FULL_TIME")
            ? Match.State.PAUSED
            : Match.State.FINAL;
      case "pre":
        return Match.State.PRE;
      default:
        return null;
    }
  }

  Match.Team team(League league, JSONObject c, Match.State state) {
    JSONObject t = obj(c, "team");
    String id = t.optString("id"),
        name = Catalog.full(league, id, t.optString("displayName", t.optString("name")));
    if (!id.matches("[0-9]{1,16}") || name.isEmpty() || "null".equals(name)) return null;
    List<String> quarters = new ArrayList<>();
    for (JSONObject q : list(c, "linescores"))
      quarters.add(q.optString("displayValue", String.valueOf(q.optInt("value"))));
    boolean played =
        state == Match.State.LIVE || state == Match.State.FINAL || state == Match.State.PAUSED;
    String logo = names.badge(league, id, t);
    return new Match.Team(
        id,
        name,
        names.get(league.sport() + "." + id, 1, name),
        t.optString("shortDisplayName", t.optString("name", name)),
        names.code(league, id, t.optString("abbreviation")),
        logo,
        first(c, "records").optString("summary"),
        color(t.optString("color")),
        played ? c.optInt("score", obj(c, "score").optInt("value", -1)) : -1,
        c.optInt("shootoutScore", -1),
        quarters,
        stats(c, "statistics"));
  }

  static int color(String value) {
    return value.matches("[a-fA-F0-9]{6}") ? 0xff000000 | Integer.parseInt(value, 16) : 0xff465365;
  }

  static JSONObject obj(JSONObject p, String k) {
    JSONObject o = p.optJSONObject(k);
    return o != null ? o : new JSONObject();
  }

  static JSONObject first(JSONObject p, String k) {
    JSONArray a = p.optJSONArray(k);
    JSONObject v = a == null ? null : a.optJSONObject(0);
    return v == null ? new JSONObject() : v;
  }

  static List<JSONObject> list(JSONObject p, String k) {
    JSONArray a = p.optJSONArray(k);
    List<JSONObject> out = new ArrayList<>();
    if (a != null)
      for (int i = 0; i < a.length(); i++)
        if (a.optJSONObject(i) != null) out.add(a.optJSONObject(i));
    return out;
  }

  static Map<String, String> stats(JSONObject p, String k) {
    Map<String, String> values = new HashMap<>();
    for (JSONObject s : list(p, k)) {
      String name = s.optString("name"), v = s.optString("displayValue");
      if (name.isEmpty() || v.isEmpty()) continue;
      if (name.endsWith("Pct") && !v.contains("%") && v.matches("[0-9.]+")) v += "%";
      values.put(name, v);
    }
    return values;
  }
}
