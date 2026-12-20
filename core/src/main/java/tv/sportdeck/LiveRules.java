package tv.sportdeck;

import java.util.*;
import java.util.regex.*;

/** Immutable after parsing. Only fixed identifiers and literal data reach the listing reader. */
final class LiveRules {
  static final LiveRules BUNDLED = new LiveRules(0, Long.MAX_VALUE);
  static final long MAX_AGE = 366L * 86400;
  private static final Pattern LABEL =
      Pattern.compile(
          "((?:中文|国语|普通话)?(?:高清|超清|超高清|蓝光|高清直播|超清直播|超高清直播|直播|解说|全高清|原声|体育|赛事|流畅|标清|高清解说|直播高清|1080[Pp]|4K|HD|UHD|FHD)(?:1080[Pp]?)?[A-Z]?)(?:[①-⑳]|[0-9]{1,2})?");
  private static final Pattern CUSTOM =
      Pattern.compile("(?:中文|国语|普通话|高清|超清|超高清)[\\u4e00-\\u9fffA-Z]{1,12}");
  private static final Pattern BLOCKED =
      Pattern.compile("主播|直播间|广告|付费|会员|赞助|推荐|下载|推广|福利|美女|彩票|博彩|下注|VIP|APP|CHAT|HOST");
  private static final Pattern HOST =
      Pattern.compile("(?=.{4,180}$)(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,24}");
  private static final Set<String> SELECTORS =
      new HashSet<>(
          Arrays.asList(
              "loc-data-list",
              "item",
              "lab_channel",
              "lab_events",
              "lab_time",
              "lab_team_home",
              "lab_team_away",
              "name",
              "lab_vs",
              "sub_channel",
              "play"));
  final long version, expires;
  private final Map<String, String> english = new HashMap<>();
  private final Map<String, Integer> ranks = new HashMap<>();
  private final Map<String, String> tokens = new HashMap<>(), teams = new HashMap<>();
  private final Set<String> roots = new HashSet<>(), children = new HashSet<>();

  private LiveRules(long version, long expires) {
    this.version = version;
    this.expires = expires;
  }

  static LiveRules parse(String body, long now) {
    String[] lines = body.split("\n", -1);
    if (lines.length < 3 || lines.length > 258 || !lines[lines.length - 1].isEmpty())
      throw invalid();
    String[] header = lines[0].split(" ", -1);
    if (header.length != 4 || !header[0].equals("sportdeck-v1")) throw invalid();
    long version = number(header[1]), issued = number(header[2]), until = number(header[3]);
    if (issued > now / 1000 + 300
        || until <= issued
        || until - issued > MAX_AGE
        || until <= now / 1000) throw invalid();
    LiveRules result = new LiveRules(version, until * 1000);
    for (int i = 1; i < lines.length - 1; i++) result.add(lines[i]);
    return result;
  }

  private static long number(String value) {
    if (!value.matches("[1-9][0-9]{0,9}")) throw invalid();
    return Long.parseLong(value);
  }

  private void add(String line) {
    String[] parts = line.split(" ", -1);
    if (parts.length == 4 && parts[0].equals("channel")) {
      String family = parts[1];
      if (!CUSTOM.matcher(family).matches()
          || BLOCKED.matcher(family).find()
          || !parts[2].matches("[0-9]")
          || !parts[3].matches("[A-Za-z][A-Za-z0-9_-]{0,22}")
          || ranks.put(family, Integer.valueOf(parts[2])) != null) throw invalid();
      english.put(family, parts[3].replace('_', ' '));
      return;
    }
    if (parts.length < 2 || parts.length > 3) throw invalid();
    String key = parts[1], value = parts.length == 3 ? parts[2] : "";
    switch (parts[0]) {
      case "label":
        Matcher match = LABEL.matcher(key);
        if (!match.matches()
            || !key.equals(match.group(1))
            || !value.matches("[0-9]")
            || ranks.put(key, Integer.valueOf(value)) != null) throw invalid();
        break;
      case "alias":
        if (!key.matches("(?:nba|soccer)/[1-9][0-9]{0,9}")
            || !value.matches("[a-zA-Z0-9\\u4e00-\\u9fff·-]{2,32}")
            || LiveSources.conflict(key, value)
            || teams.put(key.substring(0, key.indexOf('/') + 1) + value, key) != null)
          throw invalid();
        break;
      case "selector":
        if (!SELECTORS.contains(key)
            || !value.matches("[A-Za-z_][A-Za-z0-9_-]{0,39}")
            || tokens.put(key, value) != null) throw invalid();
        break;
      case "root":
      case "cdn":
        if (parts.length != 2
            || !HOST.matcher(key).matches()
            || key.matches(".*\\.(?:localhost|local|internal|lan|home|arpa|onion|invalid)")
            || LiveSources.bundledHost(key, true)
            || roots.contains(key)
            || children.contains(key)) throw invalid();
        (parts[0].equals("root") ? roots : children).add(key);
        break;
      default:
        throw invalid();
    }
  }

  boolean alias(boolean nba, String id, String text) {
    String sport = nba ? "nba/" : "soccer/";
    return (sport + id).equals(teams.get(sport + text));
  }

  int rank(String label) {
    if (ranks.isEmpty()) return -1;
    Integer result = ranks.get(family(label));
    return result == null ? -1 : result;
  }

  private static final Pattern NUMBER = Pattern.compile("(?:[①-⑳]|[0-9]{1,2})$");

  private String family(String label) {
    if (ranks.containsKey(label)) return label;
    return NUMBER.matcher(label).replaceFirst("");
  }

  String display(String label, boolean en) {
    if (en && !english.isEmpty()) {
      String family = family(label), name = english.get(family);
      if (name != null) return (name + " " + label.substring(family.length())).trim();
    }
    return LiveSources.display(label, en);
  }

  boolean permits(String host, boolean listed) {
    return roots.contains(host) || listed && children.contains(host);
  }

  String token(String name) {
    String token = tokens.get(name);
    return token == null ? name : token;
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("Invalid Live TV rule");
  }
}
