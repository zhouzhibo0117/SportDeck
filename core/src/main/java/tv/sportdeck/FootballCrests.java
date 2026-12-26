package tv.sportdeck;

import java.util.*;

/** ESPN reuses current club art at old season URLs. See the dated cutovers in docs/SOURCES.md. */
final class FootballCrests {
  private FootballCrests() {}

  // First edition using today's design. European seasons use their ending year.
  private static int first(String id) {
    switch (id) {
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
      case "185":
        return 2005; // Dallas
      case "186":
        return 2011; // Kansas City
      case "9720":
        return 2023; // Montréal
      default:
        return 0;
    }
  }

  static Match.Team game(League league, Match.Team team, long start) {
    return game(league, team, start, 0);
  }

  static Match.Team game(League league, Match.Team team, long start, int providerYear) {
    if (league.basketball() || league.nationalTeams()) return team;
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
    boolean mls = team.id.equals("185") || team.id.equals("186") || team.id.equals("9720");
    // The extended 2019/20 season ran into July. Juventus debuted the bare J on 1 August.
    int month = year == 2020 && team.id.equals("111") ? Calendar.AUGUST : Calendar.JULY;
    return competition(league, team, !mls && c.get(Calendar.MONTH) >= month ? year + 1 : year);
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
  static Match.Team restore(Match.Team team, boolean missingCrest) {
    if (team == null) return null;
    if (first(team.id) == 0 && !ClubMarks.championsOnly(team.logo)) return team;
    if (ClubMarks.matches(team.logo, team.id)) {
      String key = ClubMarks.resource(team.logo);
      int year = Integer.parseInt(key.substring(key.lastIndexOf('_') + 1));
      return ClubMarks.championsOnly(team.logo)
          ? competition(League.CHAMPIONS, team, year)
          : season(team, year);
    }
    if (first(team.id) == 0) return team;
    if (team.id.equals("185") && team.en.equals("Dallas Burn")) return season(team, 2004);
    if (team.id.equals("186") && team.en.equals("Kansas City Wiz")) return season(team, 1996);
    if (team.id.equals("186") && team.en.equals("Kansas City Wizards"))
      return copy(team, team.en, "堪萨斯城巫师", team.en, "KC", "");
    if (team.id.equals("9720") && team.en.equals("Montreal Impact"))
      return copy(team, team.en, "蒙特利尔冲击", team.en, "MTL", "");
    if (!missingCrest) return team;
    return copy(team, team.en, team.zh, team.shortEn, team.abbr, "");
  }

  static Match.Team stint(Match.Team team, String years) {
    if (first(team.id) == 0) return team;
    String end = years.substring(years.lastIndexOf('-') + 1).trim();
    if (!end.matches("[0-9]{4}[*]?")) return team;
    return season(team, Integer.parseInt(end.substring(0, 4)));
  }

  static Match.Team season(Match.Team team, int year) {
    if (year <= 0 || year >= first(team.id)) return team;
    String logo = ClubMarks.season(team.id, year);
    if (logo == null && team.id.equals("1068") && year >= 2001) return team;
    String en = team.en, zh = team.zh, shortName = team.shortEn, abbr = team.abbr;
    switch (team.id) {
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
        team.stats);
  }
}
