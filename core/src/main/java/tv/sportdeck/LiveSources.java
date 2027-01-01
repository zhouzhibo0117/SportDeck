package tv.sportdeck;

import java.net.URI;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;

/**
 * A schedule link is usable only when both sides, competition and kickoff identify one live game.
 */
final class LiveSources {
  static final String MATCH_HOST = "play.sportsteam7777.com";
  private static final Pattern LABEL =
      Pattern.compile(
          "(?:(?:中文|国语)(?:高清|超清|直播|解说|1080[Pp])|高清直播|超清直播)(?:1080[Pp]?)?M?(?:[①-⑳]|[0-9]{1,2})?|中文高清Q[①-⑳]");
  // CDN addresses must come from a verified master playlist.
  private static final String DISTRIBUTION_HOST =
      "v4-3c05bb0d3292d24d38cd557f07a641ef.livehwc4.com";

  static final class Game {
    final String key, page, title;
    final LiveRules rules;

    Game(String key, String page, String title, LiveRules rules) {
      this.rules = rules;
      this.key = key;
      this.page = page;
      this.title = title;
    }

    boolean matches(String heading) {
      String clean = heading.replaceAll("\\s+", "").replace('－', '-');
      String identity = title.replace(" ", "");
      return clean.matches("(?:[0-9]+-)?" + Pattern.quote(identity) + "(?:-.*)?");
    }
  }

  private static final Map<String, String> SHORT_NAMES = new HashMap<>();

  static {
    for (int i = 1; i < Catalog.NBA_NAMES.length; i++)
      SHORT_NAMES.put("nba/" + Catalog.NBA_NAMES[i], "nba/" + i);
    String[] soccer = {
      "367 热刺",
      "83 巴萨",
      "86 皇马",
      "1068 马竞",
      "110 国米",
      "111 尤文",
      "124 多特",
      "132 拜仁",
      "160 巴黎",
      "361 纽卡斯尔"
    };
    for (String row : soccer) {
      String[] parts = row.split(" ");
      SHORT_NAMES.put("soccer/" + parts[1], "soccer/" + parts[0]);
    }
  }

  static boolean conflict(String team, String text) {
    String known = SHORT_NAMES.get(team.substring(0, team.indexOf('/') + 1) + text);
    return known != null && !team.equals(known);
  }

  private static boolean name(
      Match.Team side,
      Match.Team opponent,
      boolean nba,
      String actual,
      LiveRules rules,
      Catalog catalog) {
    if (actual.isEmpty() || side.id.isEmpty() || actual.equals(opponent.zh)) return false;
    String sport = nba ? "nba/" : "soccer/";
    String known = SHORT_NAMES.get(sport + actual);
    if (known != null) return known.equals(sport + side.id);
    if (actual.equals(side.zh)) return true;
    return rules.alias(nba, side.id, actual)
        && (catalog == null || !catalog.otherTeam(nba, side.id, actual));
  }

  private static final Pattern MATCH_PAGE =
      Pattern.compile("https?://" + Pattern.quote(MATCH_HOST) + "/play/steam[0-9]{1,20}\\.html");

  static boolean matchPage(String url) {
    return MATCH_PAGE.matcher(url).matches();
  }

  static boolean hasListings(JSONArray rows) {
    for (int i = 0; i < Math.min(400, rows.length()); i++) {
      JSONArray row = rows.optJSONArray(i);
      if (row != null
          && row.length() == 6
          && !row.optString(0).isEmpty()
          && !row.optString(1).isEmpty()
          && !row.optString(2).isEmpty()
          && !row.optString(3).isEmpty()
          && matchPage(row.optString(5))) return true;
    }
    return false;
  }

  // A period can be over while the match is still live. Only accept entire break labels so
  // suffixes such as 中断 or 取消 cannot make a stale listing eligible.
  private static final Pattern QUARTER_BREAK =
      Pattern.compile("第[一二三123]节(?:完|结束)");
  private static final Pattern EXTRA_BREAK =
      Pattern.compile("(?:第[四4]节|加时赛?)(?:完|结束)");
  private static final Pattern HALF_BREAK =
      Pattern.compile("(?:加时赛?)?上半场(?:完|结束)");
  private static final Pattern INACTIVE =
      Pattern.compile("[未完延期取消断待]|结束|终场|终止|腰斩|停赛");

  private static boolean activeListing(Match m, String raw) {
    String state = normalize(raw);
    if (state.isEmpty()) return false;
    if (m.nba()) {
      if (QUARTER_BREAK.matcher(state).matches()) return true;
      if (EXTRA_BREAK.matcher(state).matches())
        return m.scored() && m.home.score == m.away.score;
    } else if (HALF_BREAK.matcher(state).matches()) return true;
    return !INACTIVE.matcher(state).find();
  }

  static Game find(Match m, JSONArray schedule) throws JSONException {
    return find(m, schedule, LiveRules.BUNDLED, null);
  }

  static Game find(Match m, JSONArray schedule, LiveRules rules, Catalog catalog)
      throws JSONException {
    if (m == null || !m.live() || m.start <= 0 || m.home.id.equals(m.away.id)) return null;
    SimpleDateFormat format = new SimpleDateFormat("MM-dd HH:mm", Locale.US);
    format.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
    String kickoff = format.format(new Date(m.start));
    Game game = null;
    for (int i = 0; i < Math.min(400, schedule.length()); i++) {
      JSONArray r = schedule.optJSONArray(i);
      if (r == null || r.length() != 6) continue;
      String league = r.optString(0),
          home = r.optString(2),
          away = r.optString(3),
          state = r.optString(4);
      if (!league.equals(m.league.zh)
          || !kickoff.equals(r.optString(1))
          || !activeListing(m, state)
          || home.equals(away)
          || !name(m.home, m.away, m.nba(), home, rules, catalog)
          || !name(m.away, m.home, m.nba(), away, rules, catalog)) continue;
      String page = r.optString(5);
      if (!matchPage(page)) continue;
      if (game != null) return null;
      game =
          new Game(
              m.key,
              "https" + page.substring(page.indexOf(':')),
              league + "-" + kickoff + "-" + home + "-" + away,
              rules);
    }
    return game;
  }

  static String normalize(String text) {
    return text.replaceAll("[\\s　]+", "");
  }

  static boolean chinese(String label) {
    return label.startsWith("中文") || label.startsWith("国语") || label.startsWith("普通话");
  }

  static List<String> labels(JSONArray items) {
    return labels(items, LiveRules.BUNDLED);
  }

  static List<String> labels(JSONArray items, LiveRules rules) {
    Map<String, Integer> counts = new LinkedHashMap<>();
    for (int i = 0; i < Math.min(items.length(), 80); i++) {
      String s = normalize(items.optString(i));
      if (s.length() <= 24 && (LABEL.matcher(s).matches() || rules.rank(s) >= 0))
        counts.put(s, counts.containsKey(s) ? 2 : 1);
    }
    List<String> out = new ArrayList<>();
    for (String label : counts.keySet()) if (counts.get(label) == 1) out.add(label);
    Collections.sort(out, (a, b) -> Integer.compare(priority(a, rules), priority(b, rules)));
    return Collections.unmodifiableList(out);
  }

  private static int priority(String label, LiveRules rules) {
    int rank = rules.rank(label);
    return (chinese(label) ? 0 : 20)
        + (label.contains("1080") ? 0 : 10)
        + (rank >= 0 ? rank : label.contains("M") ? 6 : 5);
  }

  static String display(String label, boolean english) {
    return english
        ? label
            .replace("中文", "Chinese ")
            .replace("国语", "Chinese ")
            .replace("普通话", "Mandarin ")
            .replace("全高清", "FHD ")
            .replace("超高清", "UHD ")
            .replace("蓝光", "Blu-ray ")
            .replace("原声", "Original ")
            .replace("体育", "Sports ")
            .replace("赛事", "Game ")
            .replace("流畅", "Low ")
            .replace("标清", "SD ")
            .replace("高清直播", "HD Live ")
            .replace("超清直播", "HQ Live ")
            .replace("高清", "HD ")
            .replace("超清", "HQ ")
            .replace("解说", "Commentary ")
            .replace("直播", "Live ")
            .trim()
        : label;
  }

  static boolean playlist(String address) {
    return playlist(address, false);
  }

  static boolean playlist(String address, boolean listed) {
    return playlist(address, listed, LiveRules.BUNDLED);
  }

  static boolean playlist(String address, boolean listed, LiveRules rules) {
    if (address == null || address.length() > 7100 || address.indexOf('\\') >= 0) return false;
    try {
      URI uri = new URI(address);
      return mediaHost(uri, listed, rules) && uri.getRawPath().endsWith(".m3u8");
    } catch (java.net.URISyntaxException bad) {
      return false;
    }
  }

  static boolean bundledHost(String host, boolean listed) {
    return listed && host.equals(DISTRIBUTION_HOST)
        || host.matches(
            "(?:[a-z0-9-]+\\.)*(?:njscwh\\.com|njyg56\\.com|hunbiad\\.cn|qdpengsen\\.com|ooo0ooo\\.top)");
  }

  static boolean mediaHost(URI uri, boolean listed, LiveRules rules) {
    String host = uri.getHost();
    return host != null
        && (bundledHost(host, listed) || rules.permits(host, listed))
        && "https".equals(uri.getScheme())
        && uri.getPort() == -1
        && uri.getRawUserInfo() == null
        && uri.getRawFragment() == null
        && uri.getRawPath() != null;
  }

  private LiveSources() {}
}
