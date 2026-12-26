package tv.sportdeck;

import java.util.*;

/** The route is provider-specific. Stable keys are used in favorites and disk snapshots. */
public enum League {
  BUNDESLIGA("ger.1", "德甲", "Bundesliga"),
  NBA("nba", "NBA", "NBA"),
  PREMIER("eng.1", "英超", "Premier League"),
  SERIE_A("ita.1", "意甲", "Serie A"),
  LIGA("esp.1", "西甲", "LaLiga"),
  LIGUE_1("fra.1", "法甲", "Ligue 1"),
  CHAMPIONS("uefa.champions", "欧冠", "Champions League"),
  WORLD("fifa.world", "世界杯", "World Cup"),
  EURO("uefa.euro", "欧洲杯", "EURO"),
  EUROPA("uefa.europa", "欧联杯", "Europa League"),
  CONFERENCE("uefa.europa.conf", "欧协联", "Conference League"),
  NATIONS("uefa.nations", "欧国联", "Nations League"),
  FA_CUP("eng.fa", "英格兰足总杯", "FA Cup"),
  EFL_CUP("eng.league_cup", "英格兰联赛杯", "EFL Cup"),
  COPA("esp.copa_del_rey", "西班牙国王杯", "Copa del Rey"),
  POKAL("ger.dfb_pokal", "德国杯", "DFB-Pokal"),
  COPPA("ita.coppa_italia", "意大利杯", "Coppa Italia"),
  COUPE("fra.coupe_de_france", "法国杯", "Coupe de France"),
  EURO_QUAL("uefa.euroq", "欧洲杯预选赛", "EURO Qualifiers"),
  WORLD_QUAL("fifa.worldq.uefa", "世预赛 · 欧洲", "WCQ Europe"),
  ASIAN("afc.asian.cup", "亚洲杯", "Asian Cup"),
  CLUB_WORLD("fifa.cwc", "世俱杯", "Club World Cup"),
  AMERICAS("conmebol.america", "美洲杯", "Copa América"),
  MLS("usa.1", "美职联", "MLS"),
  CHAMPIONSHIP("eng.2", "英冠", "Championship"),
  SEGUNDA("esp.2", "西乙", "LaLiga 2"),
  SERIE_B("ita.2", "意乙", "Serie B"),
  BUNDESLIGA_2("ger.2", "德乙", "2. Bundesliga"),
  LIGUE_2("fra.2", "法乙", "Ligue 2");

  // One stable display order for navigation, search and filters. Fetch order and saved keys
  // are independent of where an item appears on screen.
  static final List<League> ALL =
      Collections.unmodifiableList(
          Arrays.asList(
              NBA,
              PREMIER,
              LIGA,
              SERIE_A,
              BUNDESLIGA,
              LIGUE_1,
              MLS,
              CHAMPIONSHIP,
              SEGUNDA,
              SERIE_B,
              BUNDESLIGA_2,
              LIGUE_2,
              CHAMPIONS,
              EUROPA,
              CONFERENCE,
              CLUB_WORLD,
              FA_CUP,
              EFL_CUP,
              COPA,
              COPPA,
              POKAL,
              COUPE,
              WORLD,
              EURO,
              ASIAN,
              AMERICAS,
              NATIONS,
              WORLD_QUAL,
              EURO_QUAL));

  int position() {
    return ALL.indexOf(this);
  }

  boolean startsGroup() {
    return this == PREMIER
        || this == CHAMPIONSHIP
        || this == CHAMPIONS
        || this == FA_CUP
        || this == WORLD;
  }

  private static final EnumSet<League> KNOCKOUT =
      EnumSet.of(FA_CUP, EFL_CUP, COPA, POKAL, COPPA, COUPE);

  public boolean knockoutOnly() {
    return KNOCKOUT.contains(this);
  }

  boolean nationalTeams() {
    return groups() && this != CLUB_WORLD;
  }

  public boolean groups() {
    return this == WORLD
        || this == ASIAN
        || this == CLUB_WORLD
        || this == AMERICAS
        || this == EURO
        || this == NATIONS
        || this == EURO_QUAL
        || this == WORLD_QUAL;
  }

  String tile(boolean english) {
    if (!english) {
      switch (this) {
        case FA_CUP:
          return "足总杯";
        case EFL_CUP:
          return "联赛杯";
        case COPA:
          return "国王杯";
        default:
          return compact(false);
      }
    }
    switch (this) {
      case CHAMPIONSHIP:
        return "CH";
      case SEGUNDA:
        return "LL2";
      case SERIE_B:
        return "ITA 2";
      case BUNDESLIGA_2:
        return "BL2";
      case LIGUE_2:
        return "L2";
      case PREMIER:
        return "EPL";
      case BUNDESLIGA:
        return "BL";
      case WORLD:
        return "WC";
      case EURO_QUAL:
        return "EQ";
      case CLUB_WORLD:
        return "CWC";
      case ASIAN:
        return "AFC";
      case AMERICAS:
        return "Copa";
      case POKAL:
        return "DFB";
      case COPA:
        return "CdR";
      case COPPA:
        return "Coppa";
      case COUPE:
        return "CdF";
      case FA_CUP:
        return "FA";
      case EFL_CUP:
        return "EFL";
      case LIGUE_1:
        return "L1";
      case SERIE_A:
        return "ITA";
      default:
        return compact(true);
    }
  }

  String compact(boolean english) {
    if (!english) return this == EURO_QUAL ? "欧预赛" : this == WORLD_QUAL ? "世预赛" : zh;
    switch (this) {
      case CHAMPIONS:
        return "UCL";
      case EUROPA:
        return "UEL";
      case CONFERENCE:
        return "UECL";
      case EURO_QUAL:
        return "EURO Q.";
      case WORLD_QUAL:
        return "WCQ";
      case NATIONS:
        return "UNL";
      case COUPE:
        return "French Cup";
      default:
        return en;
    }
  }

  public final String key, zh, en;

  League(String key, String zh, String en) {
    this.key = key;
    this.zh = zh;
    this.en = en;
  }

  static League of(String key) {
    for (League l : ALL) if (l.key.equals(key)) return l;
    return null;
  }

  public boolean basketball() {
    return this == NBA;
  }

  public String sport() {
    return basketball() ? "nba" : "soccer";
  }

  public String label(boolean english) {
    return english ? en : zh;
  }
}
