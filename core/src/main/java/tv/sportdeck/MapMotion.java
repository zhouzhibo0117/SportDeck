package tv.sportdeck;

/** Camera coordinates in projected degrees. A new destination starts at the current pose. */
final class MapMotion {
  static final class Pose {
    static final VectorPath[] COUNTRIES = {Land.GBR, Land.FRA, Land.ITA, Land.ESP, Land.DEU};
    final float[] strength = new float[COUNTRIES.length];
    final float longitude, northing, zoom;

    Pose(float longitude, float northing, float zoom) {
      this(longitude, northing, zoom, null);
    }

    Pose(float longitude, float northing, float zoom, VectorPath highlight) {
      for (int i = 0; i < COUNTRIES.length; i++) if (COUNTRIES[i] == highlight) strength[i] = 1;
      this.longitude = longitude;
      this.northing = northing;
      this.zoom = zoom;
    }

    static Pose anchored(
        float lon, float north, float scale, float x, float y, VectorPath highlight) {
      return new Pose(lon + (960 - x) / scale, north + (y - 540) / scale, scale, highlight);
    }

    float x(float lon) {
      return 960 + (lon - longitude) * zoom;
    }

    float y(float north) {
      return 540 + (northing - north) * zoom;
    }

    boolean same(Pose other) {
      return other != null
          && longitude == other.longitude
          && northing == other.northing
          && zoom == other.zoom
          && java.util.Arrays.equals(strength, other.strength);
    }
  }

  private Pose from, target;
  private long start;
  private int duration;
  private float longitudeDelta;
  private double ratio, retreat;

  void freeze(long now) {
    if (target != null && moving(now)) {
      target = sample(now);
      from = target;
      duration = 0;
    }
  }

  boolean move(Pose destination, long now, boolean animate) {
    if (destination.same(target) && (animate || !moving(now))) return false;
    from = target == null ? destination : sample(now);
    target = destination;
    start = now;
    duration = 0;
    if (animate && !from.same(target)) {
      longitudeDelta = target.longitude - from.longitude;
      if (longitudeDelta > 180) longitudeDelta -= 360;
      if (longitudeDelta < -180) longitudeDelta += 360;
      double distance = Math.hypot(longitudeDelta, target.northing - from.northing);
      double span = distance * Math.min(from.zoom, target.zoom);
      duration = span > 1800 ? 320 : 250;
      ratio = Math.log(target.zoom / from.zoom);
      // Briefly pull back on a long trip to keep both coasts in context.
      retreat = Math.max(0, Math.log(Math.max(1, span / 2100)));
    }
    return true;
  }

  boolean moving(long now) {
    return now < start + duration;
  }

  Pose sample(long now) {
    if (!moving(now)) return target;
    if (now <= start) return from;
    float t = (float) (now - start) / duration;
    t = t * t * (3 - 2 * t);
    float zoom = (float) (from.zoom * Math.exp(ratio * t - retreat * 4 * t * (1 - t)));
    Pose frame =
        new Pose(
            wrap(from.longitude + t * longitudeDelta),
            from.northing + t * (target.northing - from.northing),
            zoom);
    for (int i = 0; i < Pose.COUNTRIES.length; i++)
      frame.strength[i] = from.strength[i] + t * (target.strength[i] - from.strength[i]);
    return frame;
  }

  private static float wrap(float lon) {
    return lon > 180 ? lon - 360 : lon < -180 ? lon + 360 : lon;
  }
}
