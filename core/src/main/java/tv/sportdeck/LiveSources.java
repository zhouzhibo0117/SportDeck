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
  // The public menu never selects a CDN address directly. Only a verified master can name it.
  private static final String DISTRIBUTION_HOST =
      "v4-3c05bb0d3292d24d38cd557f07a641ef.livehwc4.com";
  private static final String[] NBA =
      (" 老鹰 凯尔特人 鹈鹕 公牛 骑士 独行侠 掘金 活塞 勇士 火箭 步行者 快船 湖人 热火 雄鹿 森林狼 篮网 尼克斯 魔术 76人 太阳 开拓者 国王 马刺 雷霆 爵士 奇才"
              + " 猛龙 灰熊 黄蜂")
          .split(" ");

  static final class Game {
    final String key, page, title;

    Game(String key, String page, String title) {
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

  private static boolean name(Match.Team side, boolean nba, String actual) {
    if (actual.isEmpty() || side.id.isEmpty()) return false;
    if (actual.equals(side.zh)) return true;
    if (nba) {
      for (int i = 1; i < NBA.length; i++)
        if (Integer.toString(i).equals(side.id)) return actual.equals(NBA[i]);
      return false;
    }
    switch (side.id) {
      case "367":
        return actual.equals("热刺");
      case "83":
        return actual.equals("巴萨");
      case "86":
        return actual.equals("皇马");
      case "1068":
        return actual.equals("马竞");
      case "110":
        return actual.equals("国米");
      case "111":
        return actual.equals("尤文");
      case "124":
        return actual.equals("多特");
      case "132":
        return actual.equals("拜仁");
      case "160":
        return actual.equals("巴黎");
      case "361":
        return actual.equals("纽卡斯尔");
      default:
        return false;
    }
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

  static Game find(Match m, JSONArray schedule) throws JSONException {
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
          || state.isEmpty()
          || state.matches(".*[未完延期取消断待].*")
          || !name(m.home, m.nba(), home)
          || !name(m.away, m.nba(), away)) continue;
      String page = r.optString(5);
      if (!matchPage(page)) continue;
      if (game != null) return null;
      game =
          new Game(
              m.key,
              "https" + page.substring(page.indexOf(':')),
              league + "-" + kickoff + "-" + home + "-" + away);
    }
    return game;
  }

  static String normalize(String text) {
    return text.replaceAll("[\\s　]+", "");
  }

  static boolean chinese(String label) {
    return label.startsWith("中文") || label.startsWith("国语");
  }

  static List<String> labels(JSONArray items) {
    Map<String, Integer> counts = new LinkedHashMap<>();
    for (int i = 0; i < Math.min(items.length(), 80); i++) {
      String s = normalize(items.optString(i));
      if (s.length() <= 24 && LABEL.matcher(s).matches())
        counts.put(s, counts.containsKey(s) ? 2 : 1);
    }
    List<String> out = new ArrayList<>();
    for (String label : counts.keySet()) if (counts.get(label) == 1) out.add(label);
    Collections.sort(out, (a, b) -> Integer.compare(priority(a), priority(b)));
    return Collections.unmodifiableList(out);
  }

  private static int priority(String label) {
    return (chinese(label) ? 0 : 4)
        + (label.contains("1080") ? 0 : 2)
        + (label.contains("M") ? 1 : 0);
  }

  static String display(String label, boolean english) {
    return english
        ? label
            .replace("中文", "Chinese ")
            .replace("国语", "Chinese ")
            .replace("高清直播", "HD Live ")
            .replace("超清直播", "HQ Live ")
            .replace("高清", "HD ")
            .replace("超清", "HQ ")
            .replace("解说", "")
            .replace("直播", "Live ")
            .trim()
        : label;
  }

  static boolean playlist(String address) {
    return playlist(address, false);
  }

  static boolean playlist(String address, boolean listed) {
    if (address == null || address.length() > 7100 || address.indexOf('\\') >= 0) return false;
    try {
      URI uri = new URI(address);
      return mediaHost(uri, listed) && uri.getRawPath().endsWith(".m3u8");
    } catch (java.net.URISyntaxException bad) {
      return false;
    }
  }

  static boolean mediaHost(URI uri, boolean listed) {
    String host = uri.getHost();
    return host != null
        && (listed && host.equals(DISTRIBUTION_HOST)
            || host.matches(
                "(?:[a-z0-9-]+\\.)*(?:njscwh\\.com|njyg56\\.com|hunbiad\\.cn|qdpengsen\\.com|ooo0ooo\\.top)"))
        && "https".equals(uri.getScheme())
        && uri.getPort() == -1
        && uri.getRawUserInfo() == null
        && uri.getRawFragment() == null
        && uri.getRawPath() != null;
  }

  private LiveSources() {}
}
