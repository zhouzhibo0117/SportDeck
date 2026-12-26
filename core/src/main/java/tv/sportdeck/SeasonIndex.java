package tv.sportdeck;

import java.util.*;

/**
 * Competition years are provider keys. NBA uses the closing year and European clubs the opening
 * year.
 */
final class SeasonIndex {
  private SeasonIndex() {}

  static final int BATCH = 5;

  static List<Integer> years(League league, Calendar now) {
    int year = now.get(Calendar.YEAR);
    int opening = year - (now.get(Calendar.MONTH) < Calendar.JULY ? 1 : 0);
    switch (league) {
      case ASIAN:
        return editions(
            year, 2027, 2023, 2019, 2015, 2011, 2007, 2004, 2000, 1996, 1992, 1988, 1984, 1980,
            1976, 1972, 1968, 1964, 1960, 1956);
      case CLUB_WORLD:
        return editions(
            year, 2025, 2023, 2022, 2021, 2020, 2019, 2018, 2017, 2016, 2015, 2014, 2013, 2012,
            2011, 2010, 2009, 2008, 2007, 2006, 2005, 2000);
      case AMERICAS:
        return editions(
            year, 2024, 2020, 2019, 2016, 2015, 2011, 2007, 2004, 2001, 1999, 1997, 1995, 1993,
            1991, 1989, 1987, 1983, 1979, 1975, 1967, 1963, 1959, 1957, 1956, 1955, 1953, 1949,
            1947, 1946, 1945, 1942, 1941, 1939, 1937, 1935, 1929, 1927, 1926, 1925, 1924, 1923,
            1922, 1921, 1920, 1919, 1917, 1916);
      case WORLD:
        return range(year, 1930, 4, 1942, 1946);
      case EURO:
        return range(year, 1960, 4);
      case NATIONS:
        return range(opening, 2018, 2);
      case WORLD_QUAL:
        // Qualifiers use provider season keys, not the year of the finals.
        return range(year, 1933, 1, 1942, 1943, 1944, 1945, 1946);
      case EURO_QUAL:
        return range(year + 1, 1958, 1);
      case NBA:
        return range(opening + 1, 1947, 1);
      case MLS:
        return range(year, 1996, 1);
      case CHAMPIONSHIP:
        return range(opening, 2004, 1);
      case SEGUNDA:
      case SERIE_B:
      case BUNDESLIGA_2:
      case LIGUE_2:
        return range(opening, 2006, 1);
      case PREMIER:
        return range(opening, 1992, 1);
      case BUNDESLIGA:
        return range(opening, 1963, 1);
      case LIGUE_1:
        return range(opening, 1932, 1, 1939, 1940, 1941, 1942, 1943, 1944);
      case LIGA:
        return range(opening, 1928, 1, 1936, 1937, 1938);
      case SERIE_A:
        return range(opening, 1929, 1, 1943, 1944);
      case CHAMPIONS:
        return range(opening, 1955, 1);
      case EUROPA:
        return range(opening, 1971, 1);
      case CONFERENCE:
        return range(opening, 2021, 1);
      case FA_CUP:
        return range(opening, 1871, 1, 1915, 1916, 1917, 1918, 1939, 1940, 1941, 1942, 1943, 1944);
      case EFL_CUP:
        return range(opening, 1960, 1);
      case COUPE:
        return range(opening, 1917, 1);
      case POKAL:
        return range(opening, 1935, 1, 1944, 1945, 1946, 1947, 1948, 1949, 1950, 1951);
      case COPA:
        return range(opening, 1903, 1, 1937, 1938);
      case COPPA:
        return range(opening, 1922, 1);
      default:
        throw new IllegalArgumentException(league.key);
    }
  }

  private static List<Integer> editions(int end, int... years) {
    List<Integer> result = new ArrayList<>();
    for (int y : years) if (y <= end) result.add(y);
    return result;
  }

  private static List<Integer> range(int end, int start, int step, int... canceled) {
    List<Integer> result = new ArrayList<>();
    if (end < start) return result;
    years:
    for (int y = end - (end - start) % step; y >= start; y -= step) {
      for (int missing : canceled) if (y == missing) continue years;
      result.add(y);
    }
    return result;
  }
}
