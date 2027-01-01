package tv.sportdeck;

import java.util.*;

/** ESPN reuses current club art at old season URLs. See the dated cutovers in docs/SOURCES.md. */
final class FootballCrests {
  private FootballCrests() {}

  // First edition using today's design. European seasons use their ending year.
  private static int first(String id) {
    switch (id) {
      case "2997":
        return 2011; // Aachen restored the triangular badge in June 2010.
      case "2719":
        return 2020; // Banants became Urartu in 2019.
      case "104":
        return 2017; // Roma
      case "83":
        return 2003; // Barcelona
      case "86":
        return 2002; // Real Madrid
      case "1068":
        return 2025; // Atlético returned to its earlier design
      case "382":
        return 2017; // Manchester City
      case "111":
        return 2021; // Juventus, without the wordmark
      case "110":
        return 2022; // Inter
      case "363":
        return 2007; // Chelsea, after the centenary kit
      case "182":
      case "189":
        return 2022;
      case "183":
      case "6077":
        return 2021;
      case "184":
      case "187":
        return 2007;
      case "190":
        return 2008;
      case "191":
        return 2014;
      case "193":
        return 2016;
      case "4771":
        return 2010;
      case "9723":
        return 2019;
      case "9726":
        return 2024;
      case "10739":
        return 2018;
      case "12009":
        return 2021;
      case "185":
        return 2005; // Dallas
      case "186":
        return 2011; // Kansas City
      case "9720":
        return 2023; // Montréal
      default:
        return ClubMarks.replacementSince(id);
    }
  }

  static final String KINGDOM =
      "https://upload.wikimedia.org/wikipedia/commons/e/e5/Flag_of_Yugoslavia_(1918%E2%80%931941).svg";
  static final String UNION =
      "https://upload.wikimedia.org/wikipedia/commons/3/3e/Flag_of_Serbia_and_Montenegro_(1992%E2%80%932006).svg";

  static String flagAsset(String url) {
    return KINGDOM.equals(url) ? "flag_6647" : UNION.equals(url) ? "flag_446" : null;
  }

  // The same federation ID spans three flag periods. SER points to the present Serbian flag.
  static Match.Team national(Match.Team team, int year) {
    if (!team.id.equals("6647") || year <= 0) return team;
    String flag =
        year < 1942
            ? KINGDOM
            : year >= 1992 ? UNION : "https://a.espncdn.com/i/teamlogos/countries/500/yug.png";
    return copy(team, team.en, team.zh, team.shortEn, team.abbr, flag);
  }

  static Match.Team game(League league, Match.Team team, long start) {
    return game(league, team, start, 0);
  }

  static Match.Team game(League league, Match.Team team, long start, int providerYear) {
    if (league.basketball()) return team;
    if (league.nationalTeams()) {
      // The local score-only EURO archive intentionally omits all artwork.
      if (team.logo.isEmpty()) return team;
      if (!team.id.equals("6647") || start <= 0) return national(team, providerYear);
      Calendar date = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US);
      date.setTimeInMillis(start);
      return national(team, date.get(Calendar.YEAR));
    }
    if (first(team.id) == 0 && league != League.CHAMPIONS) return team;
    // UEFA qualifying can begin in June. Use the competition's opening year where known.
    if (providerYear > 0
        && BracketSeason.european(league)
        && !(team.id.equals("111") && providerYear == 2019 && start > 0))
      return competition(league, team, providerYear + 1);
    if (start == 0) return team;
    Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US);
    c.setTimeInMillis(start);
    int year = c.get(Calendar.YEAR);
    boolean mls = league == League.MLS || calendarYear(team.id);
    if (team.id.equals("187") && year == 2007 && start < Dates.parse("2007-07-13T00:00Z"))
      return season(team, 2006);
    // The extended 2019/20 season ran into July. Juventus debuted the bare J on 1 August.
    int month = year == 2020 && team.id.equals("111") ? Calendar.AUGUST : Calendar.JULY;
    return competition(league, team, !mls && c.get(Calendar.MONTH) >= month ? year + 1 : year);
  }

  private static boolean calendarYear(String id) {
    switch (id) {
      case "182":
      case "183":
      case "184":
      case "185":
      case "186":
      case "187":
      case "189":
      case "190":
      case "191":
      case "193":
      case "4771":
      case "6077":
      case "9720":
      case "9723":
      case "9726":
      case "10739":
      case "12009":
        return true;
      default:
        return false;
    }
  }

  static Match.Team competition(League league, Match.Team team, int edition) {
    if (league != League.CHAMPIONS || first(team.id) != 0) return season(team, edition);
    String logo = ClubMarks.season(team.id, edition);
    if (!ClubMarks.championsOnly(logo)) return team;
    // IDs stay unchanged for matching scores. The feed assigned another club's label to
    // two legs each of CSKA Sofia v Tirana and Maccabi Haifa v Borac, and some names drifted.
    switch (team.id) {
      case "515":
        if (edition == 2006) return copy(team, "KF Tirana", "地拉那", "Tirana", "TIR", logo);
        return copy(team, "Dinamo Tirana", "地拉那迪纳摩", "Dinamo Tirana", "DIN", logo);
      case "6948":
        return copy(team, "Borac Banja Luka", "巴尼亚卢卡战士", "Borac", "BOR", logo);
      case "6737":
        return copy(team, "FC Rànger's", "安道尔流浪者", "Rànger's", "RAN", logo);
      case "8258":
        return copy(team, "Inter Baku", "巴库国际", "Inter Baku", "INT", logo);
      case "11497":
        return copy(team, "Olimpi Rustavi", "鲁斯塔维奥林匹", "Olimpi", "OLI", logo);
      default:
        return copy(team, team.en, team.zh, team.shortEn, team.abbr, logo);
    }
  }

  // Preserve dated crests on return. Legacy favorites omitted the year and the badge.
  // For those records, a club name alone cannot distinguish multiple past designs.
  static Match.Team restore(Match.Team team, String savedLogo) {
    if (team == null) return null;
    if (first(team.id) == 0 && !ClubMarks.championsOnly(team.logo)) return team;
    int since = ClubMarks.replacementSince(team.id);
    if (since != 0) {
      // Catalog resolves incoming ESPN references to the current mark. A saved reference can
      // instead be the only surviving indication of the older design.
      if (savedLogo.isEmpty()) return copy(team, team.en, team.zh, team.shortEn, team.abbr, "");
      return savedLogo.equals(ClubMarks.season(team.id, since - 1))
          ? season(team, since - 1)
          : team;
    }
    if (ClubMarks.matches(team.logo, team.id)) {
      String key = ClubMarks.resource(team.logo);
      int year = Integer.parseInt(key.substring(key.lastIndexOf('_') + 1));
      return ClubMarks.championsOnly(team.logo)
          ? competition(League.CHAMPIONS, team, year)
          : season(team, year);
    }
    if (first(team.id) == 0) return team;
    if (team.id.equals("2719") && team.en.equals("FC Banants")) return season(team, 2015);
    if (team.id.equals("190") && team.en.equals("NY/NJ MetroStars")) return season(team, 1997);
    if (team.id.equals("12009") && team.en.startsWith("Guangzhou Evergrande"))
      return season(team, team.en.endsWith("Taobao") ? 2018 : 2013);
    if (team.id.equals("190") && team.en.equals("MetroStars"))
      return copy(team, team.en, "纽约大都会明星", team.en, "MET", "");
    if (team.id.equals("191") && team.en.equals("San Jose Clash")) return season(team, 1999);
    if (team.id.equals("185") && team.en.equals("Dallas Burn")) return season(team, 2004);
    if (team.id.equals("186") && team.en.equals("Kansas City Wiz")) return season(team, 1996);
    if (team.id.equals("186") && team.en.equals("Kansas City Wizards"))
      return copy(team, team.en, "堪萨斯城巫师", team.en, "KC", "");
    if (team.id.equals("9720") && team.en.equals("Montreal Impact"))
      return copy(team, team.en, "蒙特利尔冲击", team.en, "MTL", "");
    if (!savedLogo.isEmpty()) return team;
    return copy(team, team.en, team.zh, team.shortEn, team.abbr, "");
  }

  static Match.Team stint(Match.Team team, String years) {
    if (first(team.id) == 0) return team;
    String end = years.substring(years.lastIndexOf('-') + 1).trim();
    if (!end.matches("[0-9]{4}[*]?")) return team;
    return season(team, Integer.parseInt(end.substring(0, 4)));
  }

  static Match.Team season(Match.Team team, int year) {
    int since = ClubMarks.replacementSince(team.id);
    if (since != 0 && year > 0) {
      String previous = ClubMarks.season(team.id, since - 1), current = ClubMarks.current(team.id);
      if (!previous.equals(team.logo) && !current.equals(team.logo)) return team;
      String logo = year < since ? previous : current;
      return logo.equals(team.logo)
          ? team
          : copy(team, team.en, team.zh, team.shortEn, team.abbr, logo);
    }
    if (team.id.equals("2719") && year > 0 && year < 2020)
      return copy(team, "FC Banants", "巴南茨", "Banants", "", team.logo);
    if (team.id.equals("190") && year >= 2008 && year < 2026)
      return copy(team, "New York Red Bulls", "纽约红牛", "NY Red Bulls", "RBNY", team.logo);
    if (year <= 0 || year >= first(team.id)) return team;
    String logo = ClubMarks.season(team.id, year);
    if (logo == null && team.id.equals("1068") && year >= 2001) return team;
    String en = team.en, zh = team.zh, shortName = team.shortEn, abbr = team.abbr;
    switch (team.id) {
      case "190":
        if (year < 1996) return team;
        if (year < 2006) {
          en = shortName = year < 1998 ? "NY/NJ MetroStars" : "MetroStars";
          zh = year < 1998 ? "纽约新泽西大都会明星" : "纽约大都会明星";
          abbr = "MET";
        } else {
          en = "New York Red Bulls";
          zh = "纽约红牛";
          shortName = "NY Red Bulls";
          abbr = "RBNY";
        }
        break;
      case "191":
        if (year < 2000) {
          en = shortName = "San Jose Clash";
          zh = "圣何塞冲击";
          abbr = "SJ";
        }
        break;
      case "12009":
        if (year >= 2010) {
          en = shortName = year < 2015 ? "Guangzhou Evergrande" : "Guangzhou Evergrande Taobao";
          zh = year < 2015 ? "广州恒大" : "广州恒大淘宝";
        }
        break;
      case "182":
        if (year < 2020) {
          en = "Chicago Fire";
          shortName = en;
        }
        break;
      case "183":
        if (year >= 2015) en = "Columbus Crew SC";
        break;
      case "6077":
        en = "Houston Dynamo";
        break;
      case "185":
        if (year < 1996) return team;
        en = shortName = "Dallas Burn";
        zh = "达拉斯燃烧";
        abbr = "DAL";
        break;
      case "186":
        if (year < 1996) return team;
        en = shortName = year == 1996 ? "Kansas City Wiz" : "Kansas City Wizards";
        zh = year == 1996 ? "堪萨斯城奇才" : "堪萨斯城巫师";
        abbr = "KC";
        break;
      case "9720":
        if (year < 2021) {
          en = shortName = "Montreal Impact";
          zh = "蒙特利尔冲击";
        }
        abbr = "MTL";
        break;
    }
    if (abbr.isEmpty() || abbr.equals("–")) {
      switch (team.id) {
        case "382":
          abbr = "MCI";
          break;
        case "110":
          abbr = "INT";
          break;
        case "111":
          abbr = "JUV";
          break;
        case "363":
          abbr = "CHE";
          break;
        case "104":
          abbr = "ROM";
          break;
        case "83":
          abbr = "BAR";
          break;
        case "86":
          abbr = "RMA";
          break;
        case "1068":
          abbr = "ATM";
          break;
      }
    }
    return copy(team, en, zh, shortName, abbr, logo == null ? "" : logo);
  }

  private static Match.Team copy(
      Match.Team team, String en, String zh, String shortName, String abbr, String logo) {
    return new Match.Team(
        team.id,
        en,
        zh,
        shortName,
        abbr,
        logo,
        team.record,
        team.color,
        team.score,
        team.pens,
        team.periods,
        team.stats,
        team.former,
        team.alternateColor);
  }
}
