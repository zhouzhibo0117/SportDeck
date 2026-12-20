package tv.sportdeck;

import java.util.*;

/** Half-open interval in the viewer's calendar, including the end date. */
final class HistoryWeek {
  final long start, end;
  final List<String> days;

  HistoryWeek(long now, int weeksAgo) {
    Calendar c = Calendar.getInstance(TimeZone.getDefault(), Locale.US);
    c.setTimeInMillis(now);
    c.set(Calendar.HOUR_OF_DAY, 0);
    c.set(Calendar.MINUTE, 0);
    c.set(Calendar.SECOND, 0);
    c.set(Calendar.MILLISECOND, 0);
    c.add(Calendar.DATE, 1 - 7 * weeksAgo);
    end = c.getTimeInMillis();
    c.add(Calendar.DATE, -7);
    start = c.getTimeInMillis();
    // Provider event days and local calendar dates can differ across midnight or DST.
    days = providerDays(start, Math.min(end - 1, now));
  }

  static List<String> providerDays(long start, long last) {
    LinkedHashSet<String> keys = new LinkedHashSet<>();
    for (long t = last; t > start; t -= 12 * 3600000L) keys.add(Dates.eventDate(t, 0));
    keys.add(Dates.eventDate(start, 0));
    return Collections.unmodifiableList(new ArrayList<>(keys));
  }

  boolean contains(Match m) {
    return m.state == Match.State.FINAL && m.start >= start && m.start < end;
  }

  String label(boolean en) {
    long last = end - 1;
    if (!Dates.format(start, "yyyy").equals(Dates.format(last, "yyyy")))
      return Dates.full(start, en) + " – " + Dates.full(last, en);
    boolean same = Dates.format(start, "M").equals(Dates.format(last, "M"));
    if (en)
      return Dates.shortDate(start, true)
          + (same ? "–" : " – ")
          + Dates.format(last, same ? "d, yyyy" : "MMM d, yyyy");
    return Dates.full(start, false) + " – " + Dates.format(last, same ? "d日" : "M月d日");
  }
}
