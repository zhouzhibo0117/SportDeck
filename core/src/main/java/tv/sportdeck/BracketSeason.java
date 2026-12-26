package tv.sportdeck;

import java.util.*;
import org.json.JSONObject;

/**
 * Public season keys use the year of the final. Provider football seasons can start a year earlier.
 */
final class BracketSeason {
  private BracketSeason() {}

  static boolean supports(League l) {
    return l == League.NBA || l == League.MLS || l.knockoutOnly() || l.groups() || european(l);
  }

  static boolean european(League l) {
    return l == League.CHAMPIONS || l == League.EUROPA || l == League.CONFERENCE;
  }

  static boolean split(League l) {
    return l.knockoutOnly() || european(l) || l == League.NATIONS;
  }

  static String label(League l, int year) {
    return split(l) || l == League.NBA
        ? (year - 1) + "/" + String.format(Locale.US, "%02d", year % 100)
        : Integer.toString(year);
  }

  static boolean qualifiers(League l) {
    return l == League.EURO_QUAL || l == League.WORLD_QUAL;
  }

  static boolean earlierQualifiers(League l, int year) {
    return l == League.EURO_QUAL && year < 2020 || l == League.WORLD_QUAL && year < 2022;
  }

  static int forGame(Match game) {
    League l = game.league;
    int season = game.context.year;
    if (l == League.AMERICAS && season > 0) return RankingSeason.edition(l, season);
    if (!qualifiers(l) && season > 0) return season + (split(l) ? 1 : 0);
    String day = Dates.eventDate(game.start, 0);
    int year = Integer.parseInt(day.substring(0, 4));
    int month = Integer.parseInt(day.substring(4, 6));
    if (qualifiers(l)) {
      for (int finalYear = year; finalYear <= year + 2; finalYear++)
        if (held(l, finalYear)) return finalYear;
      return year;
    }
    if (split(l)) return year + (month >= 7 ? 1 : 0);
    if (l == League.CLUB_WORLD && year == 2023) return month < 7 ? 2022 : 2023;
    if (calendarYear(l, year - 1) == year) return year - 1;
    return year;
  }

  // A postponed tournament keeps its original edition. Two Club World Cups took place in 2023.
  static int calendarYear(League l, int year) {
    if (l == League.CLUB_WORLD && year >= 2020 && year <= 2022
        || l == League.EURO && year == 2020
        || l == League.ASIAN && year == 2023) return year + 1;
    return year;
  }

  private static boolean held(League l, int year) {
    if (l == League.CLUB_WORLD)
      return year == 2000 || year >= 2005 && year <= 2023 || year >= 2025 && year % 4 == 1;
    if (l == League.ASIAN) return year >= 2007 ? year % 4 == 3 : year % 4 == 0;
    if (l == League.AMERICAS && year >= 1987 && year < 2024)
      return year == 2021
          || year == 2019
          || year == 2016
          || year == 2015
          || year == 2011
          || year == 2007
          || year == 2004
          || year <= 2001 && year % 2 == 1;
    if (l == League.NATIONS) return year >= 2019 && year % 2 == 1;
    if (l == League.EURO || l == League.EURO_QUAL || l == League.AMERICAS) return year % 4 == 0;
    if (l == League.WORLD || l == League.WORLD_QUAL)
      return year % 4 == 2 && year != 1942 && year != 1946;
    return true;
  }

  static int latest(League l, long at) {
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis(at);
    int year = c.get(Calendar.YEAR), month = c.get(Calendar.MONTH) + 1;
    if (l == League.NBA) return month < 4 ? year - 1 : year;
    if (european(l)) return month < 2 ? year - 1 : year;
    if (l.knockoutOnly()) return month >= 7 ? year + 1 : year;
    if (l == League.MLS) return month < 10 ? year - 1 : year;
    while (year > 1900 && (!held(l, year) || calendarYear(l, year) > c.get(Calendar.YEAR))) year--;
    return Math.max(l == League.NATIONS ? 2019 : 1900, year);
  }

  static int newest(League l, long now) {
    if (!european(l)) return latest(l, now);
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis(now);
    return c.get(Calendar.YEAR) + (c.get(Calendar.MONTH) >= Calendar.JULY ? 1 : 0);
  }

  private static int first(League l) {
    switch (l) {
      case NATIONS:
        return 2019;
      case CLUB_WORLD:
        return 2000;
      case CONFERENCE:
        return 2022;
      case NBA:
        return NbaPlayoffs.FIRST;
      case MLS:
        return 1996;
      case WORLD:
      case WORLD_QUAL:
        return 1930;
      case EURO:
      case EURO_QUAL:
        return 1960;
      case ASIAN:
        return 1956;
      default:
        return 1900;
    }
  }

  static int next(League l, int year, int step) {
    if (step == 0) return year;
    int max = Math.max(year, newest(l, System.currentTimeMillis()));
    int min = first(l);
    if (l.knockoutOnly() || european(l) || l == League.AMERICAS || l == League.ASIAN) {
      List<Integer> editions = SeasonIndex.years(l, Calendar.getInstance());
      for (int index = 0; index < editions.size(); index++)
        editions.set(index, RankingSeason.edition(l, editions.get(index)));
      if (!editions.isEmpty()) min = Math.max(min, editions.get(editions.size() - 1));
      for (int i = year + step; i >= min && i <= max; i += step)
        if (editions.contains(i)) return i;
      return year;
    }
    for (int i = year + step; i >= min && i <= max; i += step) if (held(l, i)) return i;
    return year;
  }

  static boolean includes(League l, int year, Match m) {
    return m.league == l && forGame(m) == year;
  }

  static String nbaStage(JSONObject season, JSONObject c) {
    String slug = season.optString("slug");
    if (season.optInt("type") == 2 || slug.equals("regular-season")) return "regular-season";
    boolean playIn = slug.contains("play-in");
    if (!playIn
        && season.optInt("type") != 3
        && !slug.contains("post-season")
        && !"playoff".equals(EspnFeed.obj(c, "series").optString("type"))) return slug;
    String title = EspnFeed.first(c, "notes").optString("headline").toLowerCase(Locale.US);
    String side = title.contains("east") ? "east-" : title.contains("west") ? "west-" : "";
    if (playIn || title.contains("play-in"))
      return side + (title.contains("8th seed") ? "play-in-final" : "play-in");
    if (title.contains("semi")) return side + "semifinals";
    if (title.contains("1st") || title.contains("first") || title.contains("round 1"))
      return side + "first-round";
    if (title.contains("final")) return side.isEmpty() ? "nba-finals" : side + "finals";
    return side + "post-season";
  }

  static boolean knockout(Match m) {
    String stage = m.context.stage;
    if (stage.equals("regular-season")) return false;
    if (m.nba())
      return stage.contains("play-in")
          || stage.endsWith("post-season")
          || stage.endsWith("first-round")
          || stage.endsWith("finals")
          || m.context.series();
    if (m.league == League.MLS) return stage.contains("playoff") || stage.equals("mls-cup");
    if (m.league == League.WORLD_QUAL || m.league == League.EURO_QUAL)
      return stage.contains("playoff") || stage.contains("play-off");
    if (stage.contains("group")
        || stage.contains("league-phase")
        || stage.contains("regular-season")
        || stage.contains("league-") && !stage.contains("playoff")) return false;
    return m.league.knockoutOnly()
        || m.context.leg != 0
        || stage.matches(".*(final|round|playoff|play-off|knockout|place|play-in).*");
  }
}
