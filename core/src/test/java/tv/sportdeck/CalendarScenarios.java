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
      historyHeader(canvas);
      return count;
    } finally {
      TimeZone.setDefault(home);
    }
  }

  /** Day and week actions must select what their labels promise, even on an empty day. */
  private void dayMenu(TestData data) {
    Match result =
        data.boards.games().stream().filter(m -> m.state == Match.State.FINAL).findFirst().get();
    String selected = Dates.format(result.start, "yyyyMMdd");
    for (boolean en : new boolean[] {false, true}) {
      for (int offset : new int[] {0, 2}) {
        for (boolean empty : new boolean[] {false, true}) {
          Deck d = new Deck(new Boards());
          d.catalog = data.names;
          d.english = en;
          long now = result.start + 7L * offset * 86400000;
          d.go(1, now);
          GameTimeline timeline = d.timeline;
          timeline.jump(result.league, selected, now);
          List<Match> rows = empty ? Collections.emptyList() : Collections.singletonList(result);
          timeline.publish(result.league, rows, now);
          check(
              timeline.bar == 3 && timeline.period.unit == GamePeriod.Unit.DAY,
              "Date control stays focused after a jump");
          check(d.list().equals(rows), "Selected local day includes only its games");
          d.input(OK, now);
          check(d.menu.active() && d.menu.columns == 4, "Date control reopens the calendar");
          d.input(BACK, now);
          check(
              selected.equals(timeline.period.key) && !d.menu.active(),
              "Dismissing calendar keeps the day");
          d.input(PREV, now);
          check(
              !timeline.period.contains(result.start) && d.list().isEmpty(),
              "Previous day cannot show the selected result");
          d.input(NEXT, now);
          check(
              timeline.period.key.equals(selected) && timeline.received == 0,
              "Channel buttons advance by one selected unit");
          timeline.publish(result.league, rows, now);
          d.input(DOWN, now);
          if (empty) {
            check(d.filterFocus, "An empty day keeps competition choices reachable");
            d.input(RIGHT, now);
          } else {
            check(!d.filterFocus && d.current() == result, "Enter the day's results");
            d.input(OK, now);
            check(
                d.archived() && d.boards.games().isEmpty(),
                "Final is separate from the live board");
            d.input(BACK, now);
            check(d.page == SCHEDULE && d.current() == result, "Back restores the day and row");
            d.input(UP, now);
          }
          check(timeline.bar == 0, "Return to This week from a day");
          d.input(OK, now);
          check(
              timeline.period.unit == GamePeriod.Unit.WEEK
                  && timeline.period.contains(now)
                  && d.filterFocus
                  && d.list().isEmpty(),
              "This week clears obsolete day data");
          d.input(RIGHT, now);
          for (int i = 0; i < offset; i++) d.input(PREV, now);
          check(timeline.period.contains(result.start), "Navigate to the result's week");
          timeline.publish(result.league, Collections.singletonList(result), now);
          d.input(OK, now);
          check(timeline.period.contains(now), "This week always restores the current week");
        }
      }
    }
  }

  private void historyHeader(DesktopSurface canvas) throws Exception {
    TestData sample = new TestData();
    long now = sample.now;
    Deck deck = sample.deck;
    deck.go(1, now);
    GameTimeline view = deck.timeline;
    view.bar = 3;
    deck.input(OK, now);
    check(deck.menu.active(), "choose date inside Games");
    deck.input(BACK, now);
    view.jump(League.PREMIER, "200512", now);
    deck.input(OK, now);
    check(
        deck.menu.items.get(deck.menu.cursor).label.startsWith("2005"),
        "date picker reopens on period year");
    deck.input(BACK, now);
    view.failed = 1;
    deck.input(DOWN, now);
    deck.input(OK, now);
    check(view.retry && !deck.menu.active(), "a failed period keeps its retry action");
    view.jump(League.WORLD, "202512", now);
    view.publish(League.WORLD, Collections.emptyList(), now);
    deck.input(DOWN, now);
    check(view.nearby() != null, "offer the nearest known match in a quiet cup");
    deck.input(OK, now);
    check(
        deck.current() != null
            && deck.current().league == League.WORLD
            && view.period.contains(deck.current().start),
        "jump to that match's week");
    for (String key : new String[] {"20261213", "202501", "20240101"}) {
      view.jump(League.PREMIER, key, now);
      view.publish(
          League.PREMIER, sample.feed.parse(League.PREMIER, TestData.bytes("results-eng")), now);
      for (int bar = 0; bar < GameTimeline.ICONS.length; bar++)
        for (boolean english : new boolean[] {false, true}) {
          deck.english = english;
          deck.appearance = english ? 1 : 2;
          view.bar = bar;
          new DeckPainter(canvas, deck, now).draw();
          canvas.textBounds.check(171, 242);
          check(canvas.focusCount == 1, "one focus on timeline header");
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
    GamePeriod year = GamePeriod.week(midnight);
    check(year.label(true).equals("Dec 28, 2026 – Jan 3, 2027"), "new year range");
    check(year.label(false).equals("2026年12月28日 – 2027年1月3日"), "cross-year range");
    GamePeriod month = GamePeriod.week(Dates.parse("2026-07-01T07:00Z"));
    check(month.label(true).equals("Jun 29 – Jul 5, 2026"), "cross-month range");
    check(month.label(false).equals("2026年6月29日 – 7月5日"), "month range");
    TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
    check(Dates.full(midnight, true).equals("Dec 31, 2026"), "TV zone change");
    check(Dates.civil("19960622", true, false).equals("Jun 22, 1996"), "civil date");
    long spring = Dates.parse("2026-03-08T05:00Z"), fall = Dates.parse("2026-11-01T04:00Z");
    long hour = 3600000;
    check(Dates.compact(spring + 23 * hour, spring, true).equals("Tomorrow"), "short day");
    check(Dates.compact(fall + 24 * hour, fall, true).equals("Today"), "long day");
    GamePeriod shortDay = GamePeriod.date("20260308"), longDay = GamePeriod.date("20261101");
    check(
        shortDay.end - shortDay.start == 23 * hour && longDay.end - longDay.start == 25 * hour,
        "Game days follow daylight saving");
    check(
        shortDay.next(1).start == shortDay.end && longDay.next(-1).end == longDay.start,
        "Adjacent days are contiguous");
    check(GamePeriod.date("202402").next(1).key.equals("202403"), "Leap month boundaries");
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
  }

  private void pages(TestData sample, DesktopSurface canvas) {
    Deck deck = new Deck(new Boards());
    deck.catalog = sample.names;
    GameTimeline timeline = deck.timeline;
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
        deck.go(1, now);
        timeline.publish(ref.league, results, now);
        timeline.bar = 0;
        boolean spoken = false;
        for (SpokenControls.Item item : new SpokenControls(deck, now).items)
          if (item.identity.equals("games/time/0")
              && item.selected
              && item.text.contains(timeline.period.label(en))) spoken = true;
        check(spoken, "spoken week");
        timeline.bar = -1;
        deck.focusGame(deck.list().get(0));
        for (int page = 0; page < 2; page++) {
          if (page == 1) deck.input(NEXT, now);
          check(deck.selected(deck.list()) == page * 6, "first game on each results page");
          new DeckPainter(canvas, deck, now).draw();
          canvas.textBounds.check(171, 968);
          List<String> text = canvas.textBounds.text;
          check(text.contains(timeline.period.label(en)), "complete cross-year header");
          check(
              Collections.frequency(text, Dates.relative(now, now, en)) == 1, "one date per page");
          Match selected = deck.current();
          check(selected.spoken(en).contains(Dates.stamp(selected.start, en)), "spoken result");
          deck.input(OK, now);
          check(deck.archived(), "archive opened");
          deck.input(BACK, now);
          check(
              deck.page == SCHEDULE && deck.current().key.equals(selected.key), "return to result");
        }
      }
    }
    schedule(canvas, sample.boards.games(League.NBA).get(0));
  }

  private void schedule(DesktopSurface canvas, Match ref) {
    Boards boards = new Boards();
    Deck deck = new Deck(boards);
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
      deck.go(1, time);
      deck.timeline.jump(null, Dates.format(kickoff, "yyyyMMdd"), time);
      deck.timeline.bar = -1;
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
