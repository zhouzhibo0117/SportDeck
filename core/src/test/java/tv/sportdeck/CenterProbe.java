package tv.sportdeck;

import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Opt-in checks for fixed game IDs. Provider gaps fail here without affecting offline builds. */
public final class CenterProbe {
  private final EspnFeed feed;

  private CenterProbe() throws Exception {
    try (InputStream names = new FileInputStream("app/src/main/assets/names.tsv")) {
      feed = new EspnFeed(new Catalog(names), null);
    }
  }

  private static void require(boolean value, String label) throws IOException {
    if (!value) throw new IOException(label);
  }

  private Match find(League league, String date, String id) throws IOException {
    for (Match m : feed.board(league, date)) if (m.id.equals(id)) return m;
    throw new IOException("Missing game " + league.key + " " + id);
  }

  private void tournament(League league, String date, String id) throws IOException {
    Match game = find(league, date, id);
    Match.Detail detail = feed.detail(game);
    Analysis a = detail.analysis;
    require(a.complete, "Unverified match timeline " + game.key);
    if (league == League.CHAMPIONS)
      require(a.shootout.size() == 10 && a.plays.size() == 2, "Shootout order");
    if (league == League.MLS) require(!a.attempts.isEmpty(), "Missing shot coordinates");
    System.out.println(
        game.key
            + " goals="
            + a.plays.size()
            + " penalties="
            + a.shootout.size()
            + " located shots="
            + a.attempts.size());
  }

  private void checkDate(League league, String date, String id) throws IOException {
    Explorer.Data result = Explorer.day(feed, league, date);
    int found = 0;
    for (Match game : result.games) {
      require(Dates.format(game.start, "yyyyMMdd").equals(date), "Unexpected local day");
      if (game.id.equals(id)) found++;
    }
    require(found == 1 && !result.partial, "Check date " + date + " for " + id);
    System.out.println(league.key + " local date=" + date + " match=" + id);
  }

  private void run() throws Exception {
    List<Match> slate = feed.board(League.NBA, "20261217");
    int checked = 0, total = 0;
    for (Match m : slate) {
      if (!Arrays.asList("401910130", "401910131", "401910132").contains(m.id)) continue;
      Match.Detail detail = feed.detail(m);
      require(
          detail.analysis.complete && !detail.analysis.units.isEmpty(),
          "Check game and minutes " + m.key);
      require(detail.analysis.plays.size() == detail.lead.size(), "Point count " + m.key);
      for (int i = 1; i < detail.lead.size(); i++)
        require(detail.lead.get(i)[0] >= detail.lead.get(i - 1)[0], "Non-monotonic clock");
      int verified = 0, located = 0;
      for (Match.Side side : detail.sides)
        for (Match.Shot shot : side.shots) {
          located++;
          if (!shot.player.isEmpty()) verified++;
        }
      total += detail.lead.size();
      checked++;
      System.out.println(
          m.key
              + " scores="
              + detail.lead.size()
              + " verified units="
              + detail.analysis.units.size()
              + " FG with athlete IDs="
              + verified
              + "/"
              + located
              + " reports="
              + detail.analysis.availability.size());
    }
    require(checked == 3 && total == 345, "NBA play count changed");
    tournament(League.CHAMPIONS, "20260530", "401862897");
    tournament(League.ASIAN, "20240210", "698531");
    tournament(League.CLUB_WORLD, "20250713", "735958");
    tournament(League.AMERICAS, "20240714", "703953");
    tournament(League.MLS, "20261031", "761922");
    TimeZone previous = TimeZone.getDefault();
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
      checkDate(League.MLS, "20261101", "761922");
      checkDate(League.CHAMPIONS, "20260531", "401862897");
    } finally {
      TimeZone.setDefault(previous);
    }
    Explorer explorer = feed.explorer();
    for (String name : new String[] {"Jamal Murray", "Harry Kane"}) {
      Subject selected = null;
      for (Subject s : explorer.search(name).people)
        if (s.player != null && s.player.en.equals(name)) selected = s;
      require(selected != null, "Missing search result " + name);
      Explorer.Data log = explorer.recent(selected);
      require(!log.logs.isEmpty() && log.logs.size() <= 5, "Game log " + name);
      System.out.println(
          name + " games=" + log.logs.size() + " upcoming=" + !log.nextKey.isEmpty());
    }
    for (Trophy t : new Trophy[] {Trophy.ASIAN, Trophy.AMERICAS, Trophy.CLUB_WORLD, Trophy.MLS}) {
      require(ImageIO.read(new ByteArrayInputStream(Web.get(t.url, true).bytes)) != null, t.name());
    }
    System.out.println(
        "PASS: three NBA games, five football games, two player searches and four trophies");
  }

  public static void main(String[] args) throws Exception {
    new CenterProbe().run();
  }
}
