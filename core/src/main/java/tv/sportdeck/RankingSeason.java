package tv.sportdeck;

import java.util.*;

/** Public keys share the draw's final year. Zero selects the provider's current edition. */
final class RankingSeason {
  private RankingSeason() {}

  private static boolean split(League l) {
    return l != League.MLS && !l.groups() || l == League.NATIONS;
  }

  static String label(League l, int year) {
    if (!split(l)) return Integer.toString(year);
    return (year - 1) + "/" + String.format(Locale.US, "%02d", year % 100);
  }

  static int edition(League l, int providerYear) {
    // The 2021 Copa América retained the original 2020 identifier across ESPN feeds.
    if (l == League.AMERICAS && providerYear == 2020) return 2021;
    if (l == League.WORLD_QUAL && providerYear == 2015) return 2018;
    if (BracketSeason.qualifiers(l)) return providerYear + 1;
    return split(l) && !l.basketball() ? providerYear + 1 : providerYear;
  }

  static int provider(League l, int year) {
    if (year == 0) return 0;
    if (l == League.AMERICAS && year == 2021) return 2020;
    if (l == League.WORLD_QUAL && year == 2018) return 2015;
    if (BracketSeason.qualifiers(l)) return year - 1;
    return split(l) && !l.basketball() ? year - 1 : year;
  }

  /** The stats endpoints have shorter archives than the lists of past champions. */
  static List<Integer> years(League l, long now) {
    Calendar calendar = Calendar.getInstance();
    calendar.setTimeInMillis(now);
    List<Integer> years = new ArrayList<>();
    if (BracketSeason.qualifiers(l)) {
      int latest = calendar.get(Calendar.YEAR) + 1;
      int first = l == League.WORLD_QUAL ? 2010 : 2012;
      for (int y = latest - (latest - first) % 4; y >= first; y -= 4) years.add(y);
      return years;
    }
    for (int y : SeasonIndex.years(l, calendar)) {
      if (y < first(l)) break;
      if (l == League.WORLD && (y == 1934 || y == 1938)) continue;
      years.add(edition(l, y));
    }
    return years;
  }

  private static int first(League l) {
    switch (l) {
      case NBA:
        return 1990;
      case WORLD:
        return 1930;
      case MLS:
        return 2003;
      case AMERICAS:
        return 2001;
      case EURO:
        return 2004;
      case ASIAN:
        return 2007;
      case EUROPA:
        return 2009;
      default:
        return 2002;
    }
  }

  // Standings have no league slug. Use the sport and competition segments of their UID.
  static String uid(League l) {
    switch (l) {
      case NBA:
        return "s:40~l:46";
      case CHAMPIONSHIP:
        return "s:600~l:3914";
      case SEGUNDA:
        return "s:600~l:3921";
      case SERIE_B:
        return "s:600~l:3931";
      case BUNDESLIGA_2:
        return "s:600~l:3927";
      case LIGUE_2:
        return "s:600~l:3926";
      case PREMIER:
        return "s:600~l:700";
      case LIGUE_1:
        return "s:600~l:710";
      case BUNDESLIGA:
        return "s:600~l:720";
      case SERIE_A:
        return "s:600~l:730";
      case LIGA:
        return "s:600~l:740";
      case MLS:
        return "s:600~l:770";
      case WORLD:
        return "s:600~l:606";
      case CHAMPIONS:
        return "s:600~l:775";
      case EUROPA:
        return "s:600~l:776";
      case CONFERENCE:
        return "s:600~l:20296";
      case EURO:
        return "s:600~l:781";
      case AMERICAS:
        return "s:600~l:780";
      case WORLD_QUAL:
        return "s:600~l:786";
      case EURO_QUAL:
        return "s:600~l:3947";
      case NATIONS:
        return "s:600~l:2395";
      case ASIAN:
        return "s:600~l:20219";
      case CLUB_WORLD:
        return "s:600~l:5501";
      default:
        return "";
    }
  }
}
