package tv.sportdeck;

import java.util.*;

/**
 * Historical query audit in docs/EMULATOR_QA.md. This is an index of checked entries, not a promise
 * that the upstream service can currently return one. New seasons start unverified.
 */
final class SeasonCoverage {
  static final String SNAPSHOT = "2026-12-27";
  private static final EnumMap<League, List<Integer>> years = new EnumMap<>(League.class);

  static {
    long at = Dates.parse(SNAPSHOT + "T12:00Z");
    for (League l : League.ALL) years.put(l, RankingSeason.years(l, at));
  }

  private SeasonCoverage() {}

  static boolean applicable(League l, int y, Rankings.Metric m) {
    if (l == League.NBA) return y >= EarlyBasketball.since(m);
    if (l == League.WORLD && m == Rankings.Metric.ASSISTS) return y >= 1966;
    return l != League.CLUB_WORLD || m != Rankings.Metric.TABLE || y < 2005 || y > 2023;
  }

  static boolean verified(League l, int y, Rankings.Metric m) {
    if (!years.get(l).contains(y)
        || !applicable(l, y, m)
        || !Rankings.Metric.forLeague(l).contains(m.average())) return false;
    if (m != Rankings.Metric.ASSISTS) return true;
    switch (l) {
      case AMERICAS:
        return y != 2001 && y != 2007;
      case ASIAN:
        return y != 2007 && y != 2011 && y != 2015;
      case BUNDESLIGA:
      case SERIE_A:
        return y > 2005;
      case BUNDESLIGA_2:
        return y > 2008 && y != 2013 && y != 2015;
      case CLUB_WORLD:
        return y > 2006 && y != 2008 && y != 2014;
      case COPA:
        return y > 2014;
      case COPPA:
      case COUPE:
        return y > 2015;
      case EFL_CUP:
        return y != 2003;
      case FA_CUP:
        return y != 2005 && y != 2009;
      case LIGA:
        return y > 2004;
      case LIGUE_1:
        return y > 2006;
      case LIGUE_2:
        return y > 2008 && y != 2014 && y != 2015;
      case POKAL:
        return y > 2008 && y != 2012 && y != 2018;
      case SEGUNDA:
        return y > 2008 && y != 2010 && (y < 2012 || y > 2017);
      case SERIE_B:
        return y > 2009 && (y < 2011 || y > 2015);
      case WORLD_QUAL:
        return y != 2010;
      default:
        return true;
    }
  }
}
