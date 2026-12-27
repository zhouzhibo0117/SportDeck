package tv.sportdeck;

import java.util.*;

/** A half-open period in the TV's time zone. The provider uses Eastern dates, including DST. */
final class GamePeriod {
  enum Unit {
    WEEK,
    DAY,
    MONTH,
    NIGHT
  }

  final Unit unit;
  final String key, zone;
  final long start, end;

  private GamePeriod(Calendar c, Unit unit) {
    this.unit = unit;
    c.set(Calendar.HOUR_OF_DAY, unit == Unit.NIGHT ? 18 : 0);
    c.set(Calendar.MINUTE, 0);
    c.set(Calendar.SECOND, 0);
    c.set(Calendar.MILLISECOND, 0);
    if (unit == Unit.WEEK) c.add(Calendar.DATE, -(c.get(Calendar.DAY_OF_WEEK) + 5) % 7);
    if (unit == Unit.MONTH) c.set(Calendar.DATE, 1);
    zone = c.getTimeZone().getID();
    start = c.getTimeInMillis();
    key = Dates.format(start, unit == Unit.MONTH ? "yyyyMM" : "yyyyMMdd");
    advance(c, 1);
    if (unit == Unit.NIGHT) c.set(Calendar.HOUR_OF_DAY, 12);
    end = c.getTimeInMillis();
  }

  private void advance(Calendar c, int delta) {
    c.add(
        unit == Unit.MONTH ? Calendar.MONTH : Calendar.DATE, unit == Unit.WEEK ? 7 * delta : delta);
  }

  static GamePeriod night(long now) {
    Calendar c = Calendar.getInstance(TimeZone.getDefault(), Locale.US);
    c.setTimeInMillis(now);
    if (c.get(Calendar.HOUR_OF_DAY) < 12) c.add(Calendar.DATE, -1);
    return new GamePeriod(c, Unit.NIGHT);
  }

  static GamePeriod week(long now) {
    Calendar c = Calendar.getInstance(TimeZone.getDefault(), Locale.US);
    c.setTimeInMillis(now);
    return new GamePeriod(c, Unit.WEEK);
  }

  static GamePeriod date(String key) {
    if (Dates.pretty(key, true).isEmpty()) throw new IllegalArgumentException("Invalid date");
    Calendar c = Calendar.getInstance(TimeZone.getDefault(), Locale.US);
    c.clear();
    c.set(
        Integer.parseInt(key.substring(0, 4)),
        Integer.parseInt(key.substring(4, 6)) - 1,
        key.length() == 6 ? 1 : Integer.parseInt(key.substring(6)));
    return new GamePeriod(c, key.length() == 6 ? Unit.MONTH : Unit.DAY);
  }

  GamePeriod next(int delta) {
    Calendar c = Calendar.getInstance(TimeZone.getDefault(), Locale.US);
    c.setTimeInMillis(start);
    advance(c, delta);
    return new GamePeriod(c, unit);
  }

  boolean contains(long time) {
    return time >= start && time < end;
  }

  String label(boolean en) {
    if (unit == Unit.NIGHT)
      return Dates.shortDate(start, en) + " 18:00 – " + Dates.shortDate(end, en) + " 12:00";
    if (unit != Unit.WEEK) return Dates.pretty(key, en);
    long last = end - 1;
    boolean same = Dates.format(start, "yyyy").equals(Dates.format(last, "yyyy"));
    if (en)
      return (same ? Dates.shortDate(start, true) : Dates.full(start, true))
          + " – "
          + Dates.full(last, true);
    return Dates.full(start, false)
        + " – "
        + (same ? Dates.shortDate(last, false) : Dates.full(last, false));
  }
}
