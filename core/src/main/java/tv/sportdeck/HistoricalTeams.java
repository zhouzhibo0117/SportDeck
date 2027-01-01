package tv.sportdeck;

/**
 * ESPN team IDs follow franchises across moves. Basketball Reference's NBA marks instead use a team
 * code and closing year. Keep the ESPN ID on the record for score and player joins.
 */
final class HistoricalTeams {
  private HistoricalTeams() {}

  private static final String BASE = "https://cdn.ssref.net/req/202412290/tlogo/bbr/";
  private static final int LAST = 2026;
  // These are display codes. The feed's URL slugs (gs, ny, sa...) and
  // Basketball Reference season keys (BRK, CHO, PHO...) stay independent.
  private static final String[] CODES =
      ("- ATL BOS NOP CHI CLE DAL DEN DET GSW HOU IND LAC LAL MIA MIL MIN BKN NYK ORL PHI PHX POR"
              + " SAC SAS OKC UTA WAS TOR MEM CHA")
          .split(" ");

  static String code(String id, String fallback) {
    if (id.isEmpty() || id.length() > 2 || id.charAt(0) == '0') return fallback;
    int n = 0;
    for (int i = 0; i < id.length(); i++) {
      char c = id.charAt(i);
      if (c < '0' || c > '9') return fallback;
      n = n * 10 + (c - '0');
    }
    return n < CODES.length ? CODES[n] : fallback;
  }

  static final class Era {
    final String id, code, en, zh;
    final int first, last, color;

    Era(int id, int start, String code) {
      this(id, start, LAST, code, "", "", 0);
    }

    Era(int id, int first, int last, String code, String en, String zh, int color) {
      this.id = Integer.toString(id);
      this.first = first;
      this.last = last;
      this.code = code;
      this.en = en;
      this.zh = zh;
      this.color = color;
    }

    boolean includes(int year) {
      return year >= first && year <= last;
    }
  }

  // Current names are localized by Catalog. Earlier names must never inherit current art.
  private static final Era[] ERAS = {
    new Era(1, 1950, 1951, "TRI", "Tri-Cities Blackhawks", "三城黑鹰", 0xffbe2734),
    new Era(1, 1952, 1955, "MLH", "Milwaukee Hawks", "密尔沃基老鹰", 0xffbe2734),
    new Era(1, 1956, 1968, "STL", "St. Louis Hawks", "圣路易斯老鹰", 0xffbe2734),
    new Era(1, 1969, "ATL"),
    new Era(2, 1947, "BOS"),
    new Era(3, 1989, 2002, "CHH", "Charlotte Hornets", "夏洛特黄蜂", 0xff00788c),
    new Era(3, 2003, 2005, "NOH", "New Orleans Hornets", "新奥尔良黄蜂", 0xff007999),
    new Era(3, 2006, 2007, "NOK", "New Orleans/Oklahoma City Hornets", "新奥尔良/俄城黄蜂", 0xff007999),
    new Era(3, 2008, 2013, "NOH", "New Orleans Hornets", "新奥尔良黄蜂", 0xff007999),
    new Era(3, 2014, "NOP"),
    new Era(4, 1967, "CHI"),
    new Era(5, 1971, "CLE"),
    // Dallas changed its Chinese name in January 2018. The franchise and English name stayed.
    new Era(6, 1981, 2017, "DAL", "", "达拉斯小牛", 0),
    new Era(6, 2018, "DAL"),
    new Era(7, 1977, "DEN"),
    new Era(8, 1949, 1957, "FTW", "Fort Wayne Pistons", "韦恩堡活塞", 0xff23508d),
    new Era(8, 1958, "DET"),
    new Era(9, 1947, 1962, "PHW", "Philadelphia Warriors", "费城勇士", 0xff3159a3),
    new Era(9, 1963, 1971, "SFW", "San Francisco Warriors", "旧金山勇士", 0xff3159a3),
    new Era(9, 1972, "GSW"),
    new Era(10, 1968, 1971, "SDR", "San Diego Rockets", "圣迭戈火箭", 0xff1d714d),
    new Era(10, 1972, "HOU"),
    new Era(11, 1977, "IND"),
    new Era(12, 1971, 1978, "BUF", "Buffalo Braves", "布法罗勇敢者", 0xff17518b),
    new Era(12, 1979, 1984, "SDC", "San Diego Clippers", "圣迭戈快船", 0xff236589),
    new Era(12, 1985, "LAC"),
    new Era(13, 1949, 1960, "MNL", "Minneapolis Lakers", "明尼阿波利斯湖人", 0xff1e6096),
    new Era(13, 1961, "LAL"),
    new Era(14, 1989, "MIA"),
    new Era(15, 1969, "MIL"),
    new Era(16, 1990, "MIN"),
    new Era(17, 1977, 1977, "NYN", "New York Nets", "纽约篮网", 0xff1b497b),
    new Era(17, 1978, 2012, "NJN", "New Jersey Nets", "新泽西篮网", 0xff17375d),
    new Era(17, 2013, "BRK"),
    new Era(18, 1947, "NYK"),
    new Era(19, 1990, "ORL"),
    new Era(20, 1950, 1963, "SYR", "Syracuse Nationals", "锡拉丘兹民族", 0xff17375d),
    new Era(20, 1964, "PHI"),
    new Era(21, 1969, "PHO"),
    new Era(22, 1971, "POR"),
    new Era(23, 1949, 1957, "ROC", "Rochester Royals", "罗切斯特皇家", 0xff392d64),
    new Era(23, 1958, 1972, "CIN", "Cincinnati Royals", "辛辛那提皇家", 0xff203b6a),
    new Era(23, 1973, 1975, "KCO", "Kansas City-Omaha Kings", "堪萨斯城-奥马哈国王", 0xff224683),
    new Era(23, 1976, 1985, "KCK", "Kansas City Kings", "堪萨斯城国王", 0xff224683),
    new Era(23, 1986, "SAC"),
    new Era(24, 1977, "SAS"),
    new Era(25, 1968, 2008, "SEA", "Seattle SuperSonics", "西雅图超音速", 0xff00653a),
    new Era(25, 2009, "OKC"),
    new Era(26, 1975, 1979, "NOJ", "New Orleans Jazz", "新奥尔良爵士", 0xff563687),
    new Era(26, 1980, "UTA"),
    new Era(27, 1962, 1962, "CHP", "Chicago Packers", "芝加哥包装工", 0xff994133),
    new Era(27, 1963, 1963, "CHZ", "Chicago Zephyrs", "芝加哥西风", 0xff994133),
    new Era(27, 1964, 1973, "BAL", "Baltimore Bullets", "巴尔的摩子弹", 0xffb13b36),
    new Era(27, 1974, 1974, "CAP", "Capital Bullets", "首都子弹", 0xff284898),
    new Era(27, 1975, 1997, "WSB", "Washington Bullets", "华盛顿子弹", 0xff274784),
    new Era(27, 1998, "WAS"),
    new Era(28, 1996, "TOR"),
    new Era(29, 1996, 2001, "VAN", "Vancouver Grizzlies", "温哥华灰熊", 0xff007b74),
    new Era(29, 2002, "MEM"),
    new Era(30, 2005, 2014, "CHA", "Charlotte Bobcats", "夏洛特山猫", 0xffaf481a),
    new Era(30, 2015, "CHO")
  };

  static java.util.List<Era> eras(String id) {
    java.util.List<Era> out = new java.util.ArrayList<>();
    for (Era e : ERAS) if (e.id.equals(id)) out.add(e);
    return out;
  }

  private static Era former(Match.Team team) {
    for (Era e : ERAS)
      if (e.id.equals(team.id) && !e.en.isEmpty() && e.en.equals(team.en)) return e;
    return null;
  }

  static boolean allowed(String url) {
    if (url == null || !url.startsWith(BASE)) return false;
    return badgeEra(url) != null;
  }

  static Era period(Match.Team team) {
    return allowed(team.logo) ? badgeEra(team.logo) : former(team);
  }

  static int badgeYear(Match.Team team) {
    if (!allowed(team.logo)) return 0;
    int end = team.logo.length() - 4;
    return Integer.parseInt(team.logo.substring(end - 4, end));
  }

  // The team endpoint can return modern details without a season header. The standings
  // response checks the league, the edition and the regular-season stage before publishing.
  static Archive.Season record(RankingFeed feed, Rankings table, Match.Team team, int year)
      throws java.io.IOException {
    if (table == null
        || table.league != League.NBA
        || table.metric != Rankings.Metric.TABLE
        || table.edition != year) table = feed.rankings(League.NBA, Rankings.Metric.TABLE, year);
    if (table == null
        || table.edition != year
        || table.league != League.NBA
        || table.metric != Rankings.Metric.TABLE) throw new java.io.IOException("Wrong season");
    for (Rankings.Page page : table.pages)
      for (Rankings.Row row : page.rows) {
        if (!row.team.id.equals(team.id) || !row.team.en.equals(team.en)) continue;
        String[] c = row.cells;
        if (c.length < 6 || !c[0].matches("[0-9]{1,3}") || !c[1].matches("[0-9]{1,3}")) continue;
        int games = Integer.parseInt(c[0]) + Integer.parseInt(c[1]);
        if (games == 0) continue;
        String[] cells = {"" + games, c[0], c[1], c[4], c[5], row.rank > 0 ? "" + row.rank : "–"};
        return TeamScoring.attach(
            new Archive.Season(
                year,
                RankingSeason.label(League.NBA, year),
                team.en,
                team.zh,
                League.NBA.key,
                cells,
                true,
                false),
            row.scoring);
      }
    return null;
  }

  private static Era badgeEra(String url) {
    int start = BASE.length();
    if (url.length() != start + 12 || url.charAt(start + 3) != '-' || !url.endsWith(".png"))
      return null;
    int year = 0;
    for (int i = start + 4; i < start + 8; i++) {
      char c = url.charAt(i);
      if (c < '0' || c > '9') return null;
      year = year * 10 + (c - '0');
    }
    for (Era e : ERAS) if (url.startsWith(e.code, start) && e.includes(year)) return e;
    return null;
  }

  // Previously saved cards may pair an old name with a GUID pointing to a current logo.
  static Match.Team restore(Match.Team team) {
    if (team == null) return null;
    Era name = former(team);
    Era image = team.logo.startsWith(BASE) ? badgeEra(team.logo) : null;
    if (name != null)
      return copy(team, name, image != null && name.code.equals(image.code) ? team.logo : "");
    if (team.logo.startsWith(BASE)
        && (image == null || !image.id.equals(team.id) || !image.en.isEmpty()))
      return copy(team, null, "");
    if (image != null && !image.zh.isEmpty()) return copy(team, image, team.logo);
    return team;
  }

  static Match.Team season(Match.Team team, int year) {
    if (year < 1947 || year > LAST) return restore(team);
    for (Era era : ERAS)
      if (era.id.equals(team.id) && era.includes(year)) {
        if (era.en.isEmpty() && former(team) != null) return restore(team);
        return copy(team, era, BASE + era.code + "-" + year + ".png");
      }
    // Missing or unrecognized IDs cannot safely borrow a current logo.
    return copy(team, former(team), "");
  }

  // A biography's seasons are ranges of calendar years, e.g. 2011-2014 for Kemba Walker's
  // Bobcats stint. Only the closing year of a completed stint supplies a mark.
  static Match.Team stint(Match.Team team, String seasons) {
    int end = seasons.lastIndexOf('-') + 1;
    if (end > 0 && seasons.substring(end).matches("[0-9]{4}[*]?"))
      return season(team, Integer.parseInt(seasons.substring(end, end + 4)));
    return restore(team);
  }

  private static Match.Team copy(Match.Team t, Era e, String logo) {
    boolean old = e != null && !e.en.isEmpty();
    String en = t.en;
    if ("12".equals(t.id)
        && (en.equals("LA Clippers") || en.equals("Los Angeles Clippers"))
        && logo.startsWith(BASE + "LAC-"))
      en = logo.compareTo(BASE + "LAC-2016") < 0 ? "Los Angeles Clippers" : "LA Clippers";
    return new Match.Team(
        t.id,
        old ? e.en : en,
        e != null && !e.zh.isEmpty() ? e.zh : t.zh,
        old ? e.en.substring(e.en.lastIndexOf(' ') + 1) : t.shortEn,
        old ? e.code : code(t.id, t.abbr),
        logo,
        t.record,
        old ? e.color : t.color,
        t.score,
        t.pens,
        t.periods,
        t.stats,
        old,
        old ? 0 : t.alternateColor);
  }
}
