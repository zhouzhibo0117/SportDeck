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
    final SimpleDateFormat source = make("yyyy-MM-dd'T'HH:mm", UTC);
    final SimpleDateFormat day = make("yyyyMMdd", EAST);
    final Calendar eastern = Calendar.getInstance(EAST, Locale.US);
    final Date scratch = new Date(0);
    TimeZone zone = TimeZone.getDefault();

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

  public static String format(long ms, String pattern) {
    Formats formats = LOCAL.get();
    TimeZone current = TimeZone.getDefault();
    if (!formats.zone.getID().equals(current.getID())) {
      formats.zone = current;
      formats.display.clear();
    }
    SimpleDateFormat f = formats.display.get(pattern);
    if (f == null) {
      f = Formats.make(pattern, current);
      if (formats.display.size() >= 12) formats.display.clear();
      formats.display.put(pattern, f);
    }
    formats.scratch.setTime(ms);
    return f.format(formats.scratch);
  }

  public static String eventDate(long ms, int dayOffset) {
    Formats formats = LOCAL.get();
    Calendar c = formats.eastern;
    c.setTimeInMillis(ms);
    c.add(Calendar.DATE, dayOffset);
    return formats.day.format(c.getTime());
  }
}
