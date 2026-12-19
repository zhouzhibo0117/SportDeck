package tv.sportdeck;

import java.nio.file.*;
import java.util.*;

final class LogoScenarios {
  private static final String TEAM = "https://a.espncdn.com/i/teamlogos/soccer/500/132.png";
  private static final String FLAG = "https://a.espncdn.com/i/teamlogos/countries/500/esp.png";
  private static final String LEAGUE = "https://a.espncdn.com/i/leaguelogos/soccer/500/10.png";
  private int checks;

  private void check(boolean ok, String why) {
    checks++;
    if (!ok) throw new AssertionError(why);
  }

  int run() throws Exception {
    for (String s : Arrays.asList(TEAM, FLAG, LEAGUE, TEAM.replace("soccer", "nba")))
      check(LogoCache.accepts(s), "Expected logo");
    for (String s :
        Arrays.asList(
            TEAM + "?version=1",
            TEAM.replace("https:", "http:"),
            TEAM.replace("teamlogos", "headshots"),
            TEAM.replace("teamlogos", "venues"),
            TEAM.replace("a.espncdn.com", "test.invalid"),
            "",
            null)) check(!LogoCache.accepts(s), "Unexpected logo");
    Path folder = Files.createTempDirectory("sd-logos-");
    Disk storage = new Disk(folder.toFile(), 180);
    LogoCache cache = new LogoCache(storage);
    long now = System.currentTimeMillis();
    byte[] original = new byte[80];
    original[0] = 42;
    Web.Response response =
        new Web.Response(original, 60, "\"tag\"", "Wed, 11 Nov 2026 12:00:00 GMT");
    try {
      cache.migrate(TEAM, new Disk.Entry(now - 60000, now + 30000, original));
      check(cache.get(TEAM, now).expires == now + 30000, "Promoted logo keeps server deadline");
      cache.put(TEAM, response, now);
      cache = new LogoCache(new Disk(folder.toFile(), 180));
      LogoCache.Saved fresh = cache.get(TEAM, now + 1000);
      check(
          fresh.fresh(now + 1000) && Arrays.equals(fresh.response.bytes, original),
          "New process reads local bytes");
      long later = now + 86400000L * 100;
      LogoCache.Saved stale = cache.get(TEAM, later);
      check(!stale.fresh(later) && stale.canValidate(), "Retained for revalidation, not fresh");
      Web.Response same = stale.confirm("max-age=90", null, null);
      check(
          same.bytes == stale.response.bytes
              && same.cacheSeconds == 90
              && same.tag.equals(response.tag),
          "304 reuses payload");
      cache.put(TEAM, same, later);
      check(cache.get(TEAM, later + 89000).fresh(later + 89000), "304 resets deadline");
      cache.put(TEAM, stale.confirm("no-store", null, null), later);
      check(cache.get(TEAM, later) == null, "Discard on no-store");
      cache.put(TEAM, new Web.Response(original, 2), now);
      check(cache.get(TEAM, now + 3000) == null, "No validator means a new request");
      cache.put(FLAG, response, now);
      cache.put(LEAGUE, response, now);
      check(folder.toFile().list().length == 1, "Bounded storage");
      cache.clear();
      check(folder.toFile().list().length == 0, "Explicit purge");
      storage.put(FLAG, new byte[] {0, 2, 65}, now, 30);
      check(cache.get(FLAG, now) == null, "Corrupt record");
      check(LogoCache.header("bad\r\nline").isEmpty(), "Only single-line validators");
      cache.put(FLAG, new Web.Response(new byte[524289], 30), now);
      check(cache.get(FLAG, now) == null, "Reject oversized files");
    } finally {
      cache.clear();
      Files.delete(folder);
    }
    return checks;
  }
}
