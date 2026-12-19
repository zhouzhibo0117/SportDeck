package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

/** Exercise the footer independently of TV frame cadence and network refresh time. */
final class NoteScenarios {
  private int checks;

  private void check(boolean value, String reason) {
    checks++;
    if (!value) throw new AssertionError(reason);
  }

  int run(DesktopSurface canvas) throws Exception {
    TestData data = new TestData();
    Deck deck = data.deck;
    FooterNote.Timeline timeline = new FooterNote.Timeline();
    check(timeline.opacity(0, true) == 0, "No initial notice");
    try {
      for (boolean english : new boolean[] {false, true}) {
        for (int theme : new int[] {1, 2}) {
          deck.english = english;
          deck.appearance = theme;
          deck.page = Deck.Page.HOME_FILTER;
          deck.home.start();
          canvas.noteAlpha = 255;
          new DeckPainter(canvas, deck, data.now).draw();
          FooterNote first = canvas.note;
          check(
              first != null && first.icon == Icon.CHECK && first.width <= 832,
              "Save notice with checkmark");
          check(timeline.bind(first, 100), "Enter a page");
          check(
              timeline.opacity(1099, true) == 255 && !timeline.fading(1099, true),
              "One second hold");
          check(
              timeline.opacity(1100, true) == 255 && timeline.fading(1100, true),
              "Start fading at one second");
          check(
              timeline.opacity(1100, false) == 0 && !timeline.fading(1100, false),
              "Reduced motion skips fade");
          canvas.noteAlpha = timeline.opacity(1225, true);
          new DeckPainter(canvas, deck, data.now).draw();
          check(
              canvas.noteAlpha == 128
                  && canvas.noteGlyphAlpha == 128
                  && canvas.noteTextAlpha == 128,
              "Fade both the vector and the text");
          check(!timeline.bind(canvas.note, 1225), "Freshly rendered copy retains deadline");
          int previous = 255;
          for (int ms = 1100; ms <= 1350; ms++) {
            int opacity = timeline.opacity(ms, true);
            if (opacity > previous || opacity < 0) throw new AssertionError("Opacity increases");
            previous = opacity;
          }
          check(previous == 0 && !timeline.fading(1350, true), "Stops at 1250 ms");
          canvas.noteAlpha = 0;
          canvas.labels.clear();
          new DeckPainter(canvas, deck, data.now).draw();
          check(
              canvas.noteGlyphAlpha == 0
                  && canvas.noteTextAlpha == 0
                  && !canvas.labels.contains(first.text),
              "No residual note");
          check(canvas.labels.contains(english ? "Select" : "选择"), "Key guide remains");
          check(
              !timeline.bind(canvas.note, 4400) && timeline.opacity(4400, true) == 0,
              "Late artwork cannot replay the fade");
          deck.page = Deck.Page.SETTINGS;
          new DeckPainter(canvas, deck, data.now).draw();
          check(
              timeline.bind(canvas.note, 4500) && timeline.opacity(4500, true) == 255,
              "New page cancels old deadline");
          check(
              timeline.bind(null, 4501) && timeline.opacity(4501, true) == 0,
              "Empty page clears notice");
        }
      }
      canvas.noteAlpha = 255;
      deck.page = Deck.Page.SCHEDULE;
      deck.filterFocus = true;
      new DeckPainter(canvas, deck, data.now).draw();
      check(canvas.note.icon == Icon.CLOCK, "Schedule uses local time");
      timeline.bind(canvas.note, 5000);
      FooterNote changed =
          new FooterNote(canvas, deck, Icon.CLOCK, "Local time  12:01:23", 0xffeeeeee);
      check(
          !timeline.bind(changed, 8000) && timeline.opacity(8000, true) == 0,
          "Clock updates stay quiet");
      deck.page = Deck.Page.RANKINGS;
      deck.browse.enter(League.PREMIER, data.now, false);
      deck.browse.ranking =
          new RankingParser(data.names)
              .parse(League.PREMIER, Rankings.Metric.TABLE, TestData.bytes("standings-eng"));
      deck.browse.focus = Browse.Focus.RESULTS;
      deck.browse.pending = 1;
      new DeckPainter(canvas, deck, data.now).draw();
      check(canvas.note.icon == Icon.TABLE, "Background refresh leaves the table explainer alone");
      deck.browse.failed = 1;
      new DeckPainter(canvas, deck, data.now).draw();
      check(
          canvas.note.icon == Icon.WARNING && timeline.bind(canvas.note, 8100),
          "Failure replaces the legend");
      deck.page = Deck.Page.HOME;
      deck.studio.root();
      new DeckPainter(canvas, deck, data.now).draw();
      check(canvas.note == null, "Center dashboard clears the previous caption");
      TestData game = new TestData();
      Deck match = game.deck;
      match.english = true;
      match.input(OK, game.now);
      match.boards.detailError = match.current().key;
      canvas.noteAlpha = 0;
      canvas.labels.clear();
      new DeckPainter(canvas, match, game.now).draw();
      check(
          canvas.labels.contains("Stats delayed") && canvas.note.icon == Icon.WARNING,
          "Stale stats remain marked after the caption disappears");
      match.boards.detailError = "";
      canvas.labels.clear();
      new DeckPainter(canvas, match, game.now).draw();
      check(!canvas.labels.contains("Stats delayed"), "Fresh stats clear the warning");
      match.input(UP, game.now);
      match.input(OK, game.now);
      Directory.Entry club = match.directory.current;
      club.roster =
          Archive.roster(
              Archive.json(TestData.bytes("roster-132")), "132", club.league, game.names);
      club.tab = 3;
      canvas.labels.clear();
      new DeckPainter(canvas, match, game.now).draw();
      check(
          club.pages() > 1
              && canvas.labels.contains("1 / " + club.pages())
              && !canvas.note.text.contains(" / "),
          "The page count does not fade with the source");
    } finally {
      canvas.noteAlpha = 255;
    }
    return checks;
  }
}
