package tv.sportdeck;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.*;

public final class Dates {
  private Dates() {}

  private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
  private static final TimeZone EAST = TimeZone.getTimeZone("America/New_York");

  // SimpleDateFormat is mutable. A private set per thread avoids allocation inside the TV draw
  // loop.
  private static final class Formats {
    final Map<String, SimpleDateFormat> display = new HashMap<>();
    final Map<Long, String> clocks = new HashMap<>(), days = new HashMap<>();
    final SimpleDateFormat source = make("yyyy-MM-dd'T'HH:mm", UTC);
    final Map<String, SimpleDateFormat> civil = new HashMap<>();
    final SimpleDateFormat day = make("yyyyMMdd", EAST);
    final Calendar eastern = Calendar.getInstance(EAST, Locale.US);
    final Date scratch = new Date(0);
    TimeZone zone = TimeZone.getDefault();
    final Calendar local = Calendar.getInstance(zone, Locale.US);
    long yesterday, today, tomorrow, afterTomorrow;

    void setDay(long now) {
      if (today <= now && now < tomorrow) return;
      local.setTimeInMillis(now);
      local.set(Calendar.HOUR_OF_DAY, 0);
      local.set(Calendar.MINUTE, 0);
      local.set(Calendar.SECOND, 0);
      local.set(Calendar.MILLISECOND, 0);
      today = local.getTimeInMillis();
      local.add(Calendar.DATE, -1);
      yesterday = local.getTimeInMillis();
      local.add(Calendar.DATE, 2);
      tomorrow = local.getTimeInMillis();
      local.add(Calendar.DATE, 1);
      afterTomorrow = local.getTimeInMillis();
    }

    private static SimpleDateFormat make(String pattern, TimeZone zone) {
      SimpleDateFormat value = new SimpleDateFormat(pattern, Locale.US);
      value.setTimeZone(zone);
      value.setLenient(false);
      return value;
    }
  }

  private static final ThreadLocal<Formats> LOCAL =
      new ThreadLocal<Formats>() {
        @Override
        protected Formats initialValue() {
          return new Formats();
        }
      };

  public static long parse(String iso) {
    if (iso.length() < 16) return 0;
    String s = iso.substring(0, 16);
    SimpleDateFormat f = LOCAL.get().source;
    Date dt = f.parse(s, new ParsePosition(0));
    if (dt == null) return 0;
    long ms = dt.getTime();
    if (iso.length() >= 19
        && iso.charAt(16) == ':'
        && Character.isDigit(iso.charAt(17))
        && Character.isDigit(iso.charAt(18))) {
      int seconds = Integer.parseInt(iso.substring(17, 19));
      if (seconds >= 60) return 0;
      ms += seconds * 1000L;
    }
    if (iso.length() >= 22 && iso.matches(".*[+-][0-9]{2}:[0-9]{2}$")) {
      int i = iso.length() - 6;
      int offset =
          Integer.parseInt(iso.substring(i + 1, i + 3)) * 60
              + Integer.parseInt(iso.substring(i + 4));
      ms -= (iso.charAt(i) == '+' ? 1 : -1) * offset * 60000L;
    }
    return ms;
  }

  private static Formats formats() {
    Formats formats = LOCAL.get();
    TimeZone current = TimeZone.getDefault();
    if (!formats.zone.getID().equals(current.getID())) {
      formats.zone = current;
      formats.display.clear();
      formats.clocks.clear();
      formats.days.clear();
      formats.local.setTimeZone(current);
      formats.today = formats.tomorrow = 0;
    }
    return formats;
  }

  public static String format(long ms, String pattern) {
    Formats formats = formats();
    // Visible schedule rows repeat the same kickoff times throughout a focus transition.
    Map<Long, String> cache =
        "HH:mm".equals(pattern) ? formats.clocks : "yyyyMMdd".equals(pattern) ? formats.days : null;
    Long key = null;
    if (cache != null) {
      key = ms >= 0 ? ms - ms % 60000 : ms;
      String text = cache.get(key);
      if (text != null) return text;
    }
    SimpleDateFormat f = formats.display.get(pattern);
    if (f == null) {
      f = Formats.make(pattern, formats.zone);
      if (formats.display.size() >= 32) formats.display.clear();
      formats.display.put(pattern, f);
    }
    formats.scratch.setTime(ms);
    String text = f.format(formats.scratch);
    if (cache != null) {
      if (cache.size() >= 128) cache.clear();
      cache.put(key, text);
    }
    return text;
  }

  public static String eventDate(long ms, int dayOffset) {
    Formats formats = LOCAL.get();
    Calendar c = formats.eastern;
    c.setTimeInMillis(ms);
    c.add(Calendar.DATE, dayOffset);
    return formats.day.format(c.getTime());
  }

  // Zero is the feed's missing-date sentinel. Older editions have valid negative timestamps.
  static String shortDate(long time, boolean en) {
    return time == 0 ? "—" : format(time, en ? "MMM d" : "M月d日");
  }

  static String full(long time, boolean en) {
    return time == 0 ? "—" : format(time, en ? "MMM d, yyyy" : "yyyy年M月d日");
  }

  static String stamp(long time, boolean en) {
    return time == 0 ? "—" : full(time, en) + "  " + format(time, "HH:mm");
  }

  static String compact(long time, long now, boolean en) {
    if (time == 0) return "—";
    Formats f = formats();
    f.setDay(now);
    if (time >= f.today && time < f.tomorrow) return en ? "Today" : "今天";
    if (time >= f.tomorrow && time < f.afterTomorrow) return en ? "Tomorrow" : "明天";
    if (time >= f.yesterday && time < f.today) return en ? "Yesterday" : "昨天";
    return shortDate(time, en);
  }

  static String kickoff(long time, long now, boolean en) {
    return time == 0 ? "—" : compact(time, now, en) + "  " + format(time, "HH:mm");
  }

  private static String weekday(long time, boolean en) {
    if (en) return format(time, "EEE");
    Calendar c = formats().local;
    c.setTimeInMillis(time);
    return "周" + "日一二三四五六".charAt(c.get(Calendar.DAY_OF_WEEK) - 1);
  }

  static String relative(long time, long now, boolean en) {
    return time == 0 ? "—" : compact(time, now, en) + "  " + weekday(time, en);
  }

  // Birthdays and calendar selections are civil dates, independent of the TV's time zone.
  private static SimpleDateFormat civilFormat(String pattern) {
    Map<String, SimpleDateFormat> cache = LOCAL.get().civil;
    SimpleDateFormat formatter = cache.get(pattern);
    if (formatter == null) {
      formatter = Formats.make(pattern, UTC);
      cache.put(pattern, formatter);
    }
    return formatter;
  }

  static String civil(String key, boolean en, boolean withWeekday) {
    if (key == null || !key.matches("[0-9]{6}([0-9]{2})?")) return "";
    boolean day = key.length() == 8;
    SimpleDateFormat parser = civilFormat(day ? "yyyyMMdd" : "yyyyMM");
    Date value = parser.parse(key, new ParsePosition(0));
    if (value == null) return "";
    String pattern = en ? (day ? "MMM d, yyyy" : "MMMM yyyy") : (day ? "yyyy年M月d日" : "yyyy年M月");
    String date = civilFormat(pattern).format(value);
    if (!day || !withWeekday) return date;
    if (en) return civilFormat("EEE").format(value) + ", " + date;
    int index = parser.getCalendar().get(Calendar.DAY_OF_WEEK) - 1;
    return date + "  周" + "日一二三四五六".charAt(index);
  }

  static String pretty(String key, boolean en) {
    return civil(key, en, true);
  }
}
