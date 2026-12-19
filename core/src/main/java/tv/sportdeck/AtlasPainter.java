package tv.sportdeck;

/** Offline basemap. Only a match row, never the home team or a table, may supply a city. */
final class AtlasPainter extends Painter {
  private final Geography area;
  private final Geography.City city;
  private final float cx, cy;

  AtlasPainter(Surface surface, Deck deck, long now) {
    super(surface, deck, now);
    boolean schedule = d.page == Deck.Page.SCHEDULE;
    League league =
        schedule ? (d.filter == 0 ? null : League.ALL.get(d.filter - 1)) : d.browse.league;
    Match row =
        schedule
            ? (d.filterFocus ? null : d.current())
            : d.page == Deck.Page.HISTORY && d.browse.focus == Browse.Focus.RESULTS
                ? d.browse.current()
                : null;
    city = row == null ? null : row.context.city;
    area = city != null ? city.region : Geography.of(row == null ? league : row.league);
    cx = area == Geography.WORLD ? 960 : 1160;
    float center = area == Geography.WORLD ? 517 : 415;
    // Pan the entire projection by at most half a row. The marker stays on its coordinates
    // and remains visible between cards, including when Solid uses fully opaque panels.
    if (city != null) {
      float projected = center + (area.northing - city.northing) * area.zoom;
      center += markerLine(projected, schedule) - projected;
    }
    cy = center;
  }

  static float markerLine(float projected, boolean schedule) {
    float first = schedule ? 262.5f : 269.5f;
    int stride = schedule ? 116 : 115;
    return first + stride * Math.max(0, Math.min(6, Math.round((projected - first) / stride)));
  }

  String label() {
    return city != null ? t(city.zh, city.en) : t(area.zh, area.en);
  }

  void draw() {
    s.atlas(city == null ? area.name() : area.name() + "/" + cy, dark, this::base);
    if (city == null) return;
    float x = cx + (city.longitude - area.longitude) * area.zoom;
    float y = cy + (area.northing - city.northing) * area.zoom;
    if (x < 20 || x > 1900 || y < 20 || y > 1060) return;
    disc(x, y, 42, alpha(blue, 26));
    disc(x, y, 22, alpha(blue, 61));
    disc(x, y, 10, alpha(blue, 200));
    disc(x, y, 5, dark ? WHITE : blue);
  }

  private void base() {
    int sea = dark ? 0xff092036 : 0xffc8e0f4;
    int coast = dark ? 0xff67bde7 : 0xff347db5;
    int region = dark ? 0xff32c2c4 : 0xff209fa6;
    s.gradient(
        0, 0, 1920, 1080, true, new int[] {bg, sea, blend(sea, bg, .17f)}, new float[] {0, .7f, 1});
    // Identical projection for land, highlights, graticule and city markers.
    int step = area.zoom > 20 ? 2 : area.zoom > 10 ? 10 : 20;
    for (int i = -180; i <= 180; i += step) {
      float x = cx + (i - area.longitude) * area.zoom;
      if (x > 0 && x < 1920) s.line(x, 0, x, 1080, 1, alpha(coast, 28));
    }
    for (int i = -80; i <= 80; i += step) {
      float y = cy + (area.northing - Geography.mercator(i)) * area.zoom;
      if (y > 0 && y < 1080) s.line(0, y, 1920, y, 1, alpha(coast, 28));
    }
    VectorPath land = area.country == null ? Land.WORLD : Land.EUROPE;
    shape(land, 0, alpha(coast, dark ? 47 : 54));
    shape(land, 1.8f, alpha(coast, dark ? 93 : 112));
    if (area.country != null) {
      shape(area.country, 0, alpha(region, dark ? 77 : 80));
      shape(area.country, 2.6f, alpha(region, 160));
    }
    s.gradient(
        0,
        0,
        1920,
        1080,
        true,
        new int[] {alpha(bg, 231), alpha(bg, 164), alpha(bg, 0), alpha(bg, 20), alpha(bg, 72)},
        new float[] {0, .23f, .51f, .83f, 1});
    s.gradient(
        0,
        0,
        1920,
        1080,
        false,
        new int[] {alpha(bg, 182), alpha(bg, 20), alpha(bg, 0), alpha(bg, 95), alpha(bg, 245)},
        new float[] {0, .18f, .35f, .78f, 1});
  }

  private void shape(VectorPath land, float width, int color) {
    float unit = area.zoom / 40;
    s.vector(
        land,
        cx + 12 * unit - area.longitude * area.zoom,
        cy + 12 * unit + area.northing * area.zoom,
        24 * unit,
        width / unit,
        color,
        0);
  }
}
