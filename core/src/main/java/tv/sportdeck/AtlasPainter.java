package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;

import tv.sportdeck.MapMotion.Pose;

/** Shared offline projection. Event pins and club bases have distinct sources. */
final class AtlasPainter extends Painter {
  final Geography area;
  final Geography.City city;
  final Pose camera;
  private final boolean club;

  static AtlasPainter forScreen(Surface s, Deck d, long now) {
    if (d.studio.screen != null) {
      if (d.studio.atRoot() || d.studio.replaying()) return null;
      Studio.Row selected = d.studio.selected();
      Subject subject =
          selected != null && selected.subject != null ? selected.subject : d.studio.screen.subject;
      if (subject == null || (subject.team == null && subject.player == null)) return null;
      return new AtlasPainter(s, d, now, subject.league, subject.team);
    }
    Directory.Entry entry = d.directory.current;
    if (entry != null) return new AtlasPainter(s, d, now, entry.league, entry.team);
    if (d.page == DETAIL) {
      Match m = d.current();
      if (m == null) return null;
      int side = -1;
      if (d.tools) {
        if (d.col == 1 || d.col == 2) side = m.sideAt(d.col - 1);
      } else if (d.pick >= 0 && d.tab == 4) {
        Match.Detail info = d.boards.details(m);
        if (info != null && d.extra % BoxScore.pages(info) >= 2)
          side = BoxScore.side(m, info, d.extra % BoxScore.pages(info));
      } else if ((d.pick >= 0 && d.tab == 1) || d.profiles) side = d.playerSide;
      if (side < 0) return null;
      return new AtlasPainter(s, d, now, m.league, m.team(side));
    }
    if (d.page == RANKINGS && d.pick >= 0 && d.pick < d.rankingRows().size())
      return new AtlasPainter(s, d, now, d.browse.league, d.rankingRows().get(d.pick).team);
    return d.page == SCHEDULE || d.page == HISTORY || d.page == RANKINGS
        ? new AtlasPainter(s, d, now)
        : null;
  }

  private AtlasPainter(Surface s, Deck d, long now, League league, Match.Team team) {
    super(s, d, now);
    city = d.catalog == null ? null : d.catalog.base(league, team);
    club = city != null;
    area = club ? city.region : Geography.of(league);
    camera = focus();
  }

  AtlasPainter(Surface surface, Deck deck, long now) {
    super(surface, deck, now);
    boolean schedule = d.page == SCHEDULE;
    League league =
        schedule ? (d.filter == 0 ? null : League.ALL.get(d.filter - 1)) : d.browse.league;
    Match row =
        schedule
            ? (d.filterFocus ? null : d.current())
            : d.page == HISTORY && d.browse.focus == Browse.Focus.RESULTS
                ? d.browse.current()
                : null;
    city = row == null ? null : row.context.city;
    area = city != null ? city.region : Geography.of(row == null ? league : row.league);
    club = false;
    camera = focus();
  }

  private Pose focus() {
    if (city != null)
      return new Pose(city.longitude, city.northing, club ? 150 : area.zoom, area.country);
    boolean world = area == Geography.WORLD;
    return Pose.anchored(
        area.longitude,
        area.northing,
        area.zoom,
        world ? 960 : 1160,
        world ? 517 : 415,
        area.country);
  }

  boolean same(AtlasPainter other) {
    return other != null
        && area == other.area
        && dark == other.dark
        && city == other.city
        && club == other.club
        && camera.same(other.camera);
  }

  String regionLabel() {
    return city == null ? t(area.zh, area.en) : "";
  }

  void draw() {
    draw(camera);
  }

  void draw(Pose at) {
    int sea = dark ? 0xff092036 : 0xffc8e0f4;
    int coast = dark ? 0xff67bde7 : 0xff347db5;
    int region = dark ? 0xff32c2c4 : 0xff209fa6;
    s.gradient(
        0, 0, 1920, 1080, true, new int[] {bg, sea, blend(sea, bg, .17f)}, new float[] {0, .7f, 1});
    int step = at.zoom > 20 ? 2 : at.zoom > 10 ? 10 : 20;
    for (int i = -360; i <= 360; i += step) {
      float x = at.x(i);
      if (x > 0 && x < 1920) s.line(x, 0, x, 1080, 1, alpha(coast, 21));
    }
    for (int i = -80; i <= 80; i += step) {
      float y = at.y(Geography.mercator(i));
      if (y > 0 && y < 1080) s.line(0, y, 1920, y, 1, alpha(coast, 21));
    }
    // Use the detailed crop only while its entire edge is outside the viewport.
    boolean europe =
        at.x(-32) < 0
            && at.x(45) > 1920
            && at.y(Geography.mercator(17)) > 1080
            && at.y(Geography.mercator(73)) < 0;
    boolean north =
        at.x(-145) < 0
            && at.x(-49) > 1920
            && at.y(Geography.mercator(11)) > 1080
            && at.y(Geography.mercator(65)) < 0;
    VectorPath land = europe ? Land.EUROPE : north ? Land.NORTH : Land.WORLD;
    shape(at, land, 0, alpha(coast, dark ? 45 : 50));
    shape(at, land, 1.6f, alpha(coast, dark ? 88 : 104));
    if (land == Land.WORLD && (at.x(180) < 1920 || at.x(-180) > 0)) {
      Pose copy = new Pose(at.longitude + (at.longitude < 0 ? 360 : -360), at.northing, at.zoom);
      shape(copy, land, 0, alpha(coast, dark ? 45 : 50));
      shape(copy, land, 1.6f, alpha(coast, dark ? 88 : 104));
    }
    for (int i = 0; i < Pose.COUNTRIES.length; i++) {
      float weight = at.strength[i];
      if (weight < .015f) continue;
      shape(at, Pose.COUNTRIES[i], 0, alpha(region, Math.round(57 * weight)));
      shape(at, Pose.COUNTRIES[i], 2, alpha(region, Math.round(133 * weight)));
    }
    if (at.zoom > 46 && (europe || north)) {
      int strength = (int) Math.min(125, (at.zoom - 46) * 1.3f);
      shape(at, europe ? Land.EU_RIVERS : Land.NA_RIVERS, 2, alpha(coast, strength));
    }
    s.box(0, 0, 1920, 1080, 0, alpha(bg, dark ? 96 : 108));
    s.gradient(
        440,
        0,
        1480,
        1080,
        true,
        new int[] {alpha(bg, 0), alpha(bg, 62), alpha(bg, 83), alpha(bg, 24)},
        new float[] {0, .43f, .84f, 1});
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

  private void shape(Pose at, VectorPath land, float width, int color) {
    float unit = at.zoom / 40;
    s.vector(land, at.x(0) + 12 * unit, at.y(0) + 12 * unit, 24 * unit, width / unit, color, 0);
  }
}
