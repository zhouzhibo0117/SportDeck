package tv.sportdeck;

import java.io.*;
import java.net.URLEncoder;
import java.util.*;
import org.json.JSONObject;

/**
 * ESPN owns the athlete/team IDs. The optional secondary source requires an exact identity match.
 */
final class EspnArchive implements ArchiveFeed {
  private final Catalog names;
  private final ArrayDeque<Long> secondaryRequests = new ArrayDeque<>();

  EspnArchive(Catalog names) {
    this.names = names;
  }

  private static JSONObject read(String url) throws IOException {
    if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
    return Archive.json(Web.get(url, false).bytes);
  }

  private static String id(String v) throws IOException {
    if (!v.matches("[0-9]{1,16}")) throw new IOException("Invalid ID");
    return v;
  }

  static String athlete(League l, String identifier) throws IOException {
    return "https://site.api.espn.com/apis/common/v3/sports/"
        + (l.basketball() ? "basketball/nba" : "soccer")
        + "/athletes/"
        + id(identifier);
  }

  public Archive.Club club(League l, Match.Team team) throws IOException {
    if (team.en.isEmpty() || team.en.equals("–")) return null;
    return Archive.club(
        secondary("searchteams.php?t=" + URLEncoder.encode(team.en, "UTF-8").replace("+", "_")),
        l,
        team.id,
        names);
  }

  public Archive.Roster roster(League l, String team) throws IOException {
    return Archive.roster(read(EspnFeed.base(l) + "teams/" + id(team) + "/roster"), team, l, names);
  }

  public Archive.Season record(League l, String team, int year) throws IOException {
    return Archive.record(
        read(EspnFeed.base(l) + "teams/" + id(team) + "?season=" + year), l, team, year);
  }

  public List<Archive.Award> titles(League l, String team) {
    return Archive.titles(names.get("honors." + l.sport() + "." + team, 1, ""));
  }

  public Archive.Bio biography(League l, String aid) throws IOException {
    return Archive.bio(read(athlete(l, aid) + "/bio"), l, names);
  }

  public List<Archive.Season> seasons(League l, String aid, String team) throws IOException {
    String url = athlete(l, aid) + "/stats";
    List<Archive.Season> results = new ArrayList<>();
    IOException failure = null;
    try {
      results.addAll(Archive.career(read(url), l, names));
    } catch (IOException ex) {
      failure = ex;
    }
    if (!l.basketball() && team.matches("[0-9]{1,16}")) {
      boolean included = false;
      for (Archive.Season s : results) if (s.competition.equals(l.key)) included = true;
      if (!included) {
        try {
          List<Archive.Season> extra =
              Archive.career(read(url + "?league=" + l.key + "&team=" + team), l, names);
          for (Archive.Season s : extra) if (s.competition.equals(l.key)) results.add(s);
        } catch (IOException ex) {
          failure = ex;
        }
      }
    }
    if (results.isEmpty() && failure != null) throw failure;
    Collections.sort(results, (a, b) -> Integer.compare(b.year, a.year));
    return results;
  }

  private JSONObject secondary(String route) throws IOException {
    synchronized (secondaryRequests) {
      long now = System.nanoTime();
      while (!secondaryRequests.isEmpty() && now - secondaryRequests.peekFirst() > 60_000_000_000L)
        secondaryRequests.removeFirst();
      if (secondaryRequests.size() >= 9) throw new IOException("Secondary feed busy");
      secondaryRequests.addLast(now);
    }
    return read("https://www.thesportsdb.com/api/v1/json/123/" + route);
  }

  public Archive.Identity identity(League l, Profile p) throws IOException {
    if (p.birthday.isEmpty() || p.name.isEmpty()) return null;
    return Archive.identify(
        secondary("searchplayers.php?p=" + URLEncoder.encode(p.name, "UTF-8").replace("+", "%20")),
        p,
        l);
  }

  public List<Archive.Award> honours(League l, Archive.Identity who) throws IOException {
    return Archive.honours(secondary("lookuphonours.php?id=" + id(who.id)), who, l);
  }
}
