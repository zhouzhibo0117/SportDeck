package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.Deck.Page.*;

import java.util.*;

final class CalendarScenarios {
  private int count;

  private void check(boolean condition, String message) {
    count++;
    if (!condition) throw new AssertionError(message);
  }

  int run(DesktopSurface canvas) throws Exception {
    TimeZone home = TimeZone.getDefault();
    try {
      long last = Dates.parse("2026-12-18T15:59Z");
      TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
      check(Dates.format(last, "HH:mm").equals("15:59"), "Clock before a time zone change");
      check(Dates.format(last + 60000, "yyyyMMdd").equals("20261218"), "Original time zone date");
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
      check(Dates.format(last, "HH:mm").equals("23:59"), "Invalidate the old time zone");
      check(Dates.format(last + 59999, "HH:mm").equals("23:59"), "Keep the minute until its end");
      check(
          Dates.format(last + 59999, "HH:mm:ss").equals("23:59:59"),
          "Preserve sub-minute patterns");
      check(Dates.format(last + 60000, "HH:mm").equals("00:00"), "Refresh clock at midnight");
      check(Dates.format(last + 60000, "yyyyMMdd").equals("20261219"), "Refresh the civil day");
      TestData sample = new TestData();
      calendarLabels(sample.now);
      pages(sample, canvas);
      dayMenu(new TestData());
      return count;
    } finally {
      TimeZone.setDefault(home);
    }
  }

  /** Day and week actions must select what their labels promise, even on an empty day. */
  private void dayMenu(TestData data) {
    Deck d = data.deck;
    Browse b = d.browse;
    d.page = HISTORY;
    Match result =
        data.boards.games().stream().filter(m -> m.state == Match.State.FINAL).findFirst().get();
    for (boolean en : new boolean[] {false, true}) {
      d.english = en;
      for (int offset : new int[] {0, 2}) {
        for (boolean empty : new boolean[] {false, true}) {
          long now = result.start + (7L * offset + 2) * 86400000;
          b.enter(result.league, now, true);
          b.chooseDay(offset, result.start, now);
          String selected = b.day;
          if (!empty) b.publish(Collections.singletonList(result), now);
          d.input(OK, now);
          check(
              d.menu.active() && d.menu.items.size() >= 3,
              "Week action available on any selected day");
          d.input(NEXT, now);
          check(
              d.menu.items.get(d.menu.cursor).label.equals(en ? "Whole week" : "查看整周"),
              "Distinct week command in day mode");
          d.input(BACK, now);
          check(
              selected.equals(b.day) && !d.menu.active(), "Dismissing date choices keeps the day");
          d.input(OK, now);
          if (!empty) {
            d.input(NEXT, now);
            d.input(UP, now);
            check(
                d.menu.items.get(d.menu.cursor).label.equals(en ? "View day" : "查看当天"),
                "Day opens filtered results");
            d.input(OK, now);
            check(
                b.focus == Browse.Focus.RESULTS && b.day.equals(selected) && b.current() == result,
                "Stay on selected day");
            d.input(RIGHT, now);
          }
          d.input(NEXT, now);
          d.input(OK, now);
          check(
              b.focus == Browse.Focus.OPTIONS
                  && b.weeksAgo == offset
                  && b.day.isEmpty()
                  && b.results.isEmpty(),
              "Restore same week without stale rows");
          b.publish(Collections.singletonList(result), now);
          d.input(OK, now);
          d.input(NEXT, now);
          d.input(OK, now);
          check(
              b.focus == Browse.Focus.RESULTS && b.current() == result, "Weekly list still opens");
        }
      }
    }
  }

  private void calendarLabels(long now) {
    long midnight = Dates.parse("2026-12-31T16:00Z");
    check(Dates.kickoff(midnight, midnight - 1, false).equals("明天  00:00"), "midnight");
    check(Dates.relative(midnight, midnight, true).equals("Today  Fri"), "new year");
    check(Dates.compact(midnight - 1, midnight, false).equals("昨天"), "yesterday");
    check(Dates.compact(midnight, now, true).equals("Jan 1"), "upcoming");
    check(Dates.stamp(0, false).equals("—"), "unknown kickoff");
    check(Dates.pretty("20240229", false).equals("2024年2月29日  周四"), "leap day");
    check(Dates.pretty("20270229", true).isEmpty(), "invalid day");
    check(Dates.pretty("202407", true).equals("July 2024"), "month");
    HistoryWeek year = new HistoryWeek(midnight, 0);
    check(year.label(true).equals("Dec 26, 2026 – Jan 1, 2027"), "new year range");
    check(year.label(false).equals("2026年12月26日 – 2027年1月1日"), "cross-year range");
    HistoryWeek month = new HistoryWeek(Dates.parse("2026-06-03T07:00Z"), 0);
    check(month.label(true).equals("May 28 – Jun 3, 2026"), "cross-month range");
    check(month.label(false).equals("2026年5月28日 – 6月3日"), "month range");
    TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
    check(Dates.full(midnight, true).equals("Dec 31, 2026"), "TV zone change");
    check(Dates.civil("19960622", true, false).equals("Jun 22, 1996"), "civil date");
    long spring = Dates.parse("2026-03-08T05:00Z"), fall = Dates.parse("2026-11-01T04:00Z");
    long hour = 3600000;
    check(Dates.compact(spring + 23 * hour, spring, true).equals("Tomorrow"), "short day");
    check(Dates.compact(fall + 24 * hour, fall, true).equals("Today"), "long day");
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
  }

  private void pages(TestData sample, DesktopSurface canvas) {
    Deck deck = sample.deck;
    Browse b = deck.browse;
    deck.navigation = false;
    deck.page = HISTORY;
    long now = Dates.parse("2027-01-01T12:00Z");
    Match ref = sample.boards.games().get(0);
    List<Match> results = new ArrayList<>();
    for (int i = 0; i < 9; i++) {
      results.add(
          new Match(
              ref.league,
              "77" + i,
              now - i * 3600000,
              Match.State.FINAL,
              "",
              "",
              0,
              ref.home,
              ref.away,
              ref.venue,
              "",
              ""));
    }
    for (boolean en : new boolean[] {false, true}) {
      deck.english = en;
      for (int theme : new int[] {1, 2}) {
        deck.appearance = theme;
        b.enter(ref.league, now, true);
        b.publish(results, now);
        b.focus = Browse.Focus.OPTIONS;
        check(FocusLabels.focusLabel(deck).contains(b.week.label(en)), "spoken week");
        deck.input(DOWN, now);
        for (int page = 0; page < 2; page++) {
          if (page == 1) deck.input(NEXT, now);
          check(b.index() == page * 6, "first game on each results page");
          new DeckPainter(canvas, deck, now).draw();
          canvas.textBounds.check(171, 968);
          List<String> text = canvas.textBounds.text;
          check(text.contains(b.week.label(en)), "complete cross-year header");
          check(Collections.frequency(text, en ? "Jan" : "1月") == 1, "one date per page");
          Match selected = deck.current();
          check(selected.spoken(en).contains(Dates.stamp(selected.start, en)), "spoken result");
          deck.input(OK, now);
          check(deck.archived(), "archive opened");
          deck.input(BACK, now);
          check(
              deck.page == HISTORY && deck.current().key.equals(selected.key), "return to result");
        }
      }
    }
    schedule(canvas, sample.boards.games(League.NBA).get(0));
  }

  private void schedule(DesktopSurface canvas, Match ref) {
    Boards boards = new Boards();
    Deck deck = new Deck(boards);
    deck.page = SCHEDULE;
    deck.navigation = false;
    Calendar date = Calendar.getInstance();
    date.setTimeInMillis(ref.start);
    for (int day = 0; day < 7; day++) {
      long time = date.getTimeInMillis();
      date.add(Calendar.DATE, 1);
      long kickoff = date.getTimeInMillis();
      Match game =
          new Match(
              ref.league,
              "88",
              kickoff,
              Match.State.PRE,
              "",
              "",
              0,
              ref.home,
              ref.away,
              "",
              "",
              "");
      boards.replace(ref.league, Collections.singletonList(game), time);
      deck.reconcile(time);
      for (boolean en : new boolean[] {false, true}) {
        deck.english = en;
        for (int filter : new int[] {0, ref.league.position() + 1}) {
          deck.filter = filter;
          new DeckPainter(canvas, deck, time).draw();
          canvas.textBounds.check(269, 968);
          String expected = Dates.relative(kickoff, time, en);
          check(canvas.textBounds.text.contains(expected), "clipped weekday: " + expected);
        }
      }
    }
  }
}
