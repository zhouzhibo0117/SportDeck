package tv.sportdeck;

import java.util.*;

/** Calendar-based day selection. All date arithmetic uses the viewer's zone. */
final class DatePicker {
  final Calendar date = Calendar.getInstance(TimeZone.getDefault(), Locale.US);
  final Deck d;
  final QuickMenu q;
  private final League league;
  private final long now;

  DatePicker(Deck d, League league, long now) {
    this.d = d;
    this.now = now;
    this.league = league;
    date.setTimeInMillis(now);
    date.set(Calendar.DATE, 1);
    q = d.menu;
  }

  private void open(String key) {
    d.timeline.jump(league, key, now);
  }

  void year() {
    q.start(Icon.CALENDAR, d.tr("年份", "Year"));
    q.columns = 4;
    int thisYear = date.get(Calendar.YEAR);
    int selected = thisYear;
    if (d.page == Deck.Page.SCHEDULE
        && d.timeline.period != null
        && !d.timeline.period.contains(now)) {
      date.setTimeInMillis(d.timeline.period.start);
      date.set(Calendar.DATE, 1);
      selected = date.get(Calendar.YEAR);
    } else if (d.page == Deck.Page.RANKINGS && d.browse.season > 0) {
      selected = d.browse.season;
      date.set(Calendar.MONTH, Calendar.JANUARY);
    }
    for (int i = thisYear + 1; i >= 1900; i--) {
      int y = i;
      q.add(
          y + d.tr("年", ""),
          () -> {
            date.set(Calendar.YEAR, y);
            month();
          });
    }
    q.cursor = Deck.clamp(thisYear + 1 - selected, q.items.size());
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
    date.set(Calendar.DATE, 1);
    q.columns = 7;
    q.weekday = (date.get(Calendar.DAY_OF_WEEK) + 5) % 7;
    q.add(d.tr("整月", "Full month"), () -> open(Dates.format(date.getTimeInMillis(), "yyyyMM")));
    int[] marks = new int[32];
    int[] counts = new int[32];
    Calendar dayOf = (Calendar) date.clone();
    for (Match match : d.timeline.known()) {
      if (league != null && match.league != league) continue;
      dayOf.setTimeInMillis(match.start);
      if (dayOf.get(Calendar.YEAR) != date.get(Calendar.YEAR)
          || dayOf.get(Calendar.MONTH) != date.get(Calendar.MONTH)) continue;
      int index = dayOf.get(Calendar.DAY_OF_MONTH);
      boolean tracked = d.favorite(match) || d.library.match(match);
      if (d.page == Deck.Page.SCHEDULE && d.timeline.followingOnly && !tracked) continue;
      counts[index]++;
      marks[index] = Math.max(marks[index], tracked ? 2 : 1);
    }
    q.title += d.tr("   · 已载场次   ★ 关注", "   · Loaded   ★ Following");
    for (int i = 1; i <= date.getActualMaximum(Calendar.DAY_OF_MONTH); i++) {
      int day = i;
      QuickMenu.Choice choice =
          q.add(
              day + (marks[i] == 0 ? "" : (marks[i] == 2 ? " ★" : " · ") + counts[i]),
              () -> {
                date.set(Calendar.DATE, day);
                open(Dates.format(date.getTimeInMillis(), "yyyyMMdd"));
              });
      choice.visual =
          (p, x, y, w, h, active) -> {
            float cy = y + h / 2;
            int count = counts[day];
            // The date anchor never moves with a count, star, focus or text-size setting.
            p.mid(String.valueOf(day), x + w / 2, cy, 48, 31, active ? p.blue : p.ink);
            if (count > 0) {
              boolean favorite = marks[day] == 2;
              int hue = favorite ? p.orange : p.blue;
              float badge = count < 10 ? 28 : count < 100 ? 34 : 40;
              float right = x + w - 4, top = y + 3;
              p.s.box(right - badge, top, badge, 28, 14, hue);
              p.mid(
                  count > 99 ? "99+" : Integer.toString(count),
                  right - badge / 2,
                  top + 14,
                  badge - 4,
                  count > 99 ? 16 : 19,
                  p.bg);
              if (active) new GuideCues(p).ticks(day,count,hue,x,y,w,h);
              if (favorite) Icon.STARRED.draw(p.s, x + 19, y + 18, 21, p.orange);
            }
            return true;
          };
    }
  }
}
