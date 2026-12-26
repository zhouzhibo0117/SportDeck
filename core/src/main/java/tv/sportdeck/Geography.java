package tv.sportdeck;

/** Map extents for competitions and verified host cities. Distances use Mercator degrees. */
enum Geography {
  WORLD("全球", "World", 0, 20, 5.25f, null),
  GBR("英国", "United Kingdom", -3, 54, 42, Land.GBR),
  ESP("西班牙", "Spain", -3, 40, 46, Land.ESP),
  GER("德国", "Germany", 10, 51, 46, Land.DEU),
  ITA("意大利", "Italy", 12, 42, 40, Land.ITA),
  FRA("法国", "France", 2, 46, 44, Land.FRA),
  EUROPE("欧洲", "Europe", 10, 50, 16, null),
  NORTH("北美洲", "North America", -96, 40, 13, null),
  SOUTH("南美洲", "South America", -60, -16, 9, null),
  ASIA("亚洲", "Asia", 99, 36, 8.5f, null);
  final String zh, en;
  final float longitude, northing, zoom;
  final VectorPath country;

  Geography(String zh, String en, float longitude, float latitude, float zoom, VectorPath country) {
    this.zh = zh;
    this.en = en;
    this.longitude = longitude;
    northing = mercator(latitude);
    this.zoom = zoom;
    this.country = country;
  }

  static float mercator(float latitude) {
    return (float) Math.toDegrees(Math.log(Math.tan(Math.PI / 4 + Math.toRadians(latitude) / 2)));
  }

  static Geography of(League league) {
    if (league == null) return WORLD;
    switch (league) {
      case NBA:
      case MLS:
        return NORTH;
      case CHAMPIONSHIP:
      case PREMIER:
      case FA_CUP:
      case EFL_CUP:
        return GBR;
      case BUNDESLIGA_2:
      case BUNDESLIGA:
      case POKAL:
        return GER;
      case SEGUNDA:
      case LIGA:
      case COPA:
        return ESP;
      case SERIE_B:
      case SERIE_A:
      case COPPA:
        return ITA;
      case LIGUE_2:
      case LIGUE_1:
      case COUPE:
        return FRA;
      case CHAMPIONS:
      case EUROPA:
      case CONFERENCE:
      case EURO:
      case NATIONS:
      case EURO_QUAL:
      case WORLD_QUAL:
        return EUROPE;
      case ASIAN:
        return ASIA;
      case AMERICAS:
        return SOUTH;
      default:
        return WORLD;
    }
  }

  static final class City {
    final String zh, en;
    final float longitude, northing;
    final Geography region;

    private City(Geography region, String zh, String en, float longitude, float latitude) {
      this.region = region;
      this.zh = zh;
      this.en = en;
      this.longitude = longitude;
      northing = mercator(latitude);
    }

    static City lookup(Catalog catalog, String key) {
      String region = catalog.get(key, 3, "");
      if (region.isEmpty()) return null;
      try {
        String cn = catalog.get(key, 4, ""), en = catalog.get(key, 5, "");
        float lon = Float.parseFloat(catalog.get(key, 6, "")),
            lat = Float.parseFloat(catalog.get(key, 7, ""));
        if (cn.isEmpty() || en.isEmpty() || !(Math.abs(lon) <= 180 && Math.abs(lat) < 85))
          return null;
        return new City(valueOf(region), cn, en, lon, lat);
      } catch (IllegalArgumentException invalid) {
        return null;
      }
    }
  }
}
