package tv.sportdeck;

import static tv.sportdeck.Surface.*;

import java.awt.Font;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.text.BreakIterator;
import java.util.Locale;
import java.util.TimeZone;

final class TypographyScenarios {
  private int checks;

  private void check(boolean ok, String reason) {
    checks++;
    if (!ok) throw new AssertionError(reason);
  }

  int run(DesktopSurface canvas) throws Exception {
    for (TypeStyle role : TypeStyle.values()) {
      Font font = Font.createFont(Font.TRUETYPE_FONT, new File("app/src/main/assets", role.asset));
      check(!font.canDisplay('篮'), "Chinese uses the system font");
      check(font.canDisplayUpTo("0123456789/–%:.-+") == -1, role + " score glyphs");
      if (role != TypeStyle.SCORE && role != TypeStyle.STAT)
        check(font.canDisplayUpTo("Đorđe Šeško Żółć İlkay João Gvardiol") == -1, "Latin accents");
    }
    for (String text : new String[] {"115", "22:30", "1 – 0", "–"})
      check(TypeStyle.of(text, 88, true) == TypeStyle.SCORE, "main score or separator");
    for (String text : new String[] {"43/98", "73.2%", "+12", "−4", "0.745"}) {
      check(TypeStyle.of(text, 30, true) == TypeStyle.STAT, "emphasized statistics");
      check(TypeStyle.of(text, 25, true) == TypeStyle.LABEL, "small table cells");
      check(TypeStyle.of(text, 30, false) == TypeStyle.NUMBER, "regular numbers");
    }
    check(TypeStyle.of("Jokić #15", 56, true) == TypeStyle.TITLE, "shirt number in a name");
    check(TypeStyle.of("12月 20日", 31, true) == TypeStyle.LABEL, "mixed date");
    check(TypeStyle.of("Game 7", 31, false) == TypeStyle.BODY, "mixed text");
    check(
        TypeStyle.LABEL.tabular("12.3") && !TypeStyle.LABEL.tabular("Team 12"),
        "tabular digits for statistical columns");
    TestData data = new TestData();
    data.deck.english = true;
    canvas.labels.clear();
    new DeckPainter(canvas, data.deck, data.now).draw();
    for (int i : new int[] {0, 2, 3, 4, 5}) {
      String tab = FocusLabels.NAV_EN[i];
      int j = canvas.textBounds.text.indexOf(tab);
      check(j >= 0, "full tab label " + tab);
      Rectangle2D box = canvas.textBounds.boxes.get(j);
      check(
          box.getMinX() >= data.deck.tabs.x(i) + 12 + (i == 5 ? 29 : 36)
              && box.getMaxX() <= data.deck.tabs.x(i) + data.deck.tabs.w(i) - 12,
          "tab padding " + tab);
    }
    kickoffCards(canvas, data);
    data.choose("401910132");
    data.deck.input(Deck.Key.OK, data.now);
    data.deck.input(Deck.Key.LEFT, data.now);
    data.deck.input(Deck.Key.LEFT, data.now);
    canvas.labels.clear();
    new DeckPainter(canvas, data.deck, data.now).draw();
    check(
        !canvas.labels.contains("Boards / chances")
            && canvas.labels.contains("18/53")
            && canvas.labels.contains("8/41"),
        "Keep the raw rebound counts without repeating the definition on the card");
    canvas.textBounds.check(436, 952);
    data.deck.input(Deck.Key.OK, data.now);
    check(data.deck.menu.active() && data.deck.menu.readOnly, "open metric definitions");
    canvas.labels.clear();
    canvas.beginFrame(true);
    new MenuSheet(canvas, data.deck, data.now).draw();
    check(canvas.labels.contains("OREB / (OREB + opp. DREB)"), "complete rebound formula");
    canvas.textBounds.check(132, 948);
    data.deck.input(Deck.Key.BACK, data.now);
    Painter painter = new DeckPainter(canvas, new Deck(new Boards()), 0);
    for (int align : new int[] {LEFT, CENTER, RIGHT}) {
      for (String value :
          new String[] {
            "Shai Gilgeous-Alexander",
            "Giannis Antetokounmpo",
            "Nickeil Alexander-Walker",
            "Jean-Christophe Alexander-Walker",
            "Trent Alexander-Arnold",
            "Joa\u0303o Fe\u0301lix",
            "Alexander-Walker-Smith",
            "W WMMMMMMMMMMMMMMMMM",
            "Paris Saint-Germain",
            "Borussia Mönchengladbach"
          }) {
        canvas.textBounds.clear();
        painter.playerLabel(value, 960, 566, 288, 30, align);
        DesktopSurface.ListBounds result = canvas.textBounds;
        check(result.text.size() <= 2, "at most two lines");
        check(
            String.join("", result.text).replace(" ", "").equals(value.replace(" ", "")),
            "incomplete name " + value);
        float start = 960 - (align + 1) * 144;
        for (Rectangle2D box : result.boxes)
          check(
              box.getMinX() >= start - .01
                  && box.getMaxX() <= start + 288.01
                  && box.getMinY() > 535
                  && box.getMaxY() < 597,
              "name outside row " + value);
        result.check(535, 597);
      }
    }
    String accent = "Ja\u0301n Vennegoor of Hesselink \uD835\uDD38 \uD835\uDD39";
    BreakIterator boundary = BreakIterator.getCharacterInstance(Locale.ROOT);
    boundary.setText(accent);
    for (int room = 2; room < 350; room += 3) {
      canvas.textBounds.clear();
      painter.left(accent, 100, 500, room, 29, Painter.WHITE);
      if (canvas.textBounds.text.isEmpty()) {
        check(canvas.measure("…", 20, true) > room, "unexpected hidden text");
        continue;
      }
      String shown = canvas.textBounds.text.get(0);
      check(canvas.textBounds.boxes.get(0).getWidth() <= room, "overflow at " + room);
      if (shown.endsWith("…"))
        check(boundary.isBoundary(shown.length() - 1), "split a character at " + room);
    }
    canvas.textBounds.clear();
    return checks;
  }

  private void kickoffCards(DesktopSurface canvas, TestData data) {
    TimeZone previous = TimeZone.getDefault();
    try {
      Match game = data.boards.games().get(4);
      check(game.league == League.PREMIER, "Premier League kickoff fixture");
      data.deck.input(Deck.Key.DOWN, data.now);
      int page = data.deck.others().indexOf(game) / 4;
      for (int i = 0; i < page; i++) data.deck.input(Deck.Key.NEXT, data.now);
      for (String zone :
          new String[] {"Asia/Shanghai", "UTC", "America/Los_Angeles", "Pacific/Kiritimati"}) {
        TimeZone.setDefault(TimeZone.getTimeZone(zone));
        new DeckPainter(canvas, data.deck, data.now).draw();
        DesktopSurface.ListBounds row = canvas.textBounds;
        int league = row.text.indexOf(game.league.compact(true));
        String full = Dates.kickoff(game.start, data.now, true);
        String dated = Dates.shortDate(game.start, true) + "  " + Dates.format(game.start, "HH:mm");
        int clock = row.text.indexOf(full);
        if (clock < 0) clock = row.text.indexOf(dated);
        check(league >= 0 && clock >= 0, "competition and kickoff in " + zone);
        check(
            row.boxes.get(league).getMaxX() + 6 <= row.boxes.get(clock).getMinX(),
            "competition and kickoff gap in " + zone);
      }
    } finally {
      data.deck.input(Deck.Key.UP, data.now);
      TimeZone.setDefault(previous);
    }
  }
}
