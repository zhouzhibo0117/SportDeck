package tv.sportdeck;

import java.util.*;

/** Calendar-based day selection. All date arithmetic uses the viewer's zone. */
final class DatePicker {
  final Calendar date = Calendar.getInstance(TimeZone.getDefault(), Locale.US);
  final Deck d;
  final QuickMenu q;
  final long now;
  final boolean history;

  DatePicker(Deck d, boolean history, long now) {
    this.d = d;
    this.history = history;
    this.now = now;
    date.setTimeInMillis(now);
    date.set(Calendar.DATE, 1);
    q = d.menu;
  }

  void year() {
    q.start(Icon.CALENDAR, d.tr("年份", "Year"));
    q.columns = 4;
    int thisYear = date.get(Calendar.YEAR);
    for (int i = history ? 0 : 1; i >= -40; i--) {
      int y = thisYear + i;
      q.add(
          y + d.tr("年", ""),
          () -> {
            date.set(Calendar.YEAR, y);
            month();
          });
    }
    q.cursor = history ? 0 : 1;
  }

  void month() {
    q.start(Icon.CALENDAR, d.tr("月份", "Month") + "   " + date.get(Calendar.YEAR) + d.tr("年", ""));
    q.columns = 4;
    String[] months = new java.text.DateFormatSymbols(Locale.US).getMonths();
    for (int i = 0; i < 12; i++) {
      int m = i;
      q.add(
          d.english ? months[i] : (i + 1) + "月",
          () -> {
            date.set(Calendar.MONTH, m);
            days();
          });
    }
    q.cursor = date.get(Calendar.MONTH);
  }

  void days() {
    q.start(Icon.CALENDAR, Dates.pretty(Dates.format(date.getTimeInMillis(), "yyyyMM"), d.english));
    q.columns = 7;
    if (!history)
      q.add(
          d.tr("整月", "Full month"),
          () -> d.studio.results(Dates.format(date.getTimeInMillis(), "yyyyMM")));
    for (int i = 1; i <= date.getActualMaximum(Calendar.DAY_OF_MONTH); i++) {
      int day = i;
      q.add(
          "" + day,
          () -> {
            date.set(Calendar.DATE, day);
            long stamp = date.getTimeInMillis();
            if (!history) {
              d.studio.results(Dates.format(stamp, "yyyyMMdd"));
              return;
            }
            if (stamp > now) {
              d.message(d.tr("日期不能晚于今天", "Select today or earlier"), System.currentTimeMillis());
              return;
            }
            int index = (int) ((now - stamp) / (7L * 86400000));
            HistoryWeek w = new HistoryWeek(now, index);
            if (stamp < w.start) index++;
            else if (stamp >= w.end) index--;
            d.browse.changeWeek(index - d.browse.weeksAgo, now);
          });
    }
  }
}
