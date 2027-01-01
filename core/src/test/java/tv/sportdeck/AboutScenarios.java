package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

final class AboutScenarios {
  private int count;
  private final long now = Dates.parse("2026-12-18T20:12Z");

  private void check(boolean value, String why) {
    count++;
    if (!value) throw new AssertionError(why);
  }

  private void open(Deck d) {
    d.input(MENU, now);
    for (int i = 0; i < ViewerOptions.rows(d).length - 1; i++) d.input(DOWN, now);
    check(ViewerOptions.at(d) == ViewerOptions.ABOUT, "About stays last in Settings");
    d.input(OK, now);
    check(d.about.topic() == About.Topic.APP && d.about.page() == 0, "open overview");
  }

  int run() throws Exception {
    checkLicence();
    status();
    accessibility();
    for (boolean english : new boolean[] {false, true}) {
      for (int theme : new int[] {1, 2}) {
        for (int effects : new int[] {0, 1, 2}) {
          screens(english, theme, effects);
        }
      }
    }
    return count;
  }

  private void screens(boolean english, int theme, int effects) throws Exception {
    Deck d = new Deck(new Boards());
    d.english = english;
    d.appearance = theme;
    d.effects = effects;
    d.about.installed("0.12.0-candidate-with-a-long-build-name");
    d.about.platform = "Android 14  ·  API 34";
    d.go(1, now);
    open(d);
    AboutContent overview = AboutContent.current(d);
    check(
        overview.rows.size() == 3 && overview.rows.get(0).icon == Icon.PACKAGE,
        "overview only shows version, platform and rules");
    DesktopSurface surface = new DesktopSurface();
    try {
      for (About.Topic topic : About.TOPICS) {
        check(d.about.topic() == topic && d.about.page() == 0, "move and show first page");
        for (int p = 0; p < topic.count; p++) {
          check(d.about.page() == p, "page order");
          if (topic == About.Topic.REMOTE && p == 0) {
            List<AboutContent.Row> rows = AboutContent.current(d).rows;
            String up = d.tr("上", "Up"), left = d.tr(" → 左", " → Left"), ok = d.tr(" → 确定", " → OK");
            check(rows.get(1).icon == Icon.SEARCH && rows.get(1).value.endsWith(up + left + left + left + ok),
                "Search follows three Left presses");
            check(rows.get(2).icon == Icon.FILTER && rows.get(2).value.equals(up + left + ok),
                "Filter is beside Games");
            check(rows.get(3).icon == Icon.LAYOUT && rows.get(3).value.equals(up + left + left + ok),
                "Layout follows two Left presses");
          }
          surface.labels.clear();
          new DeckPainter(surface, d, now).draw();
          surface.textBounds.check(153, 973);
          check(surface.focusCount == 1, "one visible focused topic");
          check(surface.labels.contains(topic.title(d)), "translated topic");
          check(
              FocusLabels.focusLabel(d).contains(topic.title(d)), "spoken focus follows selection");
          check(surface.requested.isEmpty(), "About does not fetch remote images");
          check(
              !d.retry
                  && !d.clearImages
                  && !d.changed
                  && d.video.service.action == LiveSettings.Action.NONE,
              "browsing does not request a refresh, delete or save");
          d.input(RIGHT, now);
        }
        check(d.about.page() == 0, "right wraps");
        d.input(LEFT, now);
        check(d.about.page() == topic.count - 1, "left wraps");
        if (topic.count == 1) {
          d.input(OK, now);
          check(d.about.page() == 0, "single-page topic");
          check(d.about.update.phase() == UpdateState.Phase.CHECKING, "OK starts a manual check");
          d.input(OK, now);
          continue;
        }
        d.input(BACK, now);
        check(
            d.about.isOpen() && d.about.page() == 0,
            "Back from a secondary page keeps the heading");
        d.input(OK, now);
        check(d.about.page() == 1, "OK moves one page");
        d.input(DOWN, now);
      }
      d.input(BACK, now);
      check(
          !d.about.isOpen()
              && d.page == Deck.Page.SETTINGS
              && ViewerOptions.at(d) == ViewerOptions.ABOUT,
          "return to the invoking row");
      new DeckPainter(surface, d, now).draw();
      surface.textBounds.check(153, 975);
      check(surface.focusCount == 1, "settings focus restored");
      d.input(BACK, now);
      check(d.page == Deck.Page.SCHEDULE, "return to originating section");
    } finally {
      surface.g.dispose();
    }
  }

  private void accessibility() {
    Deck d = new Deck(new Boards());
    d.english = true;
    d.about.installed(null);
    check(d.about.build(d).equals("Version unavailable"), "no guessed build");
    d.about.installed("0.12.0-v36");
    open(d);
    check(
        AboutContent.current(d).rows.get(0).value.equals("0.12.0-v36")
            && AboutContent.current(d).spoken().contains("0.12.0-v36")
            && d.about.build(d).equals("Version 0.12.0-v36"),
        "read the installed build including trial suffix");
    SpokenIds ids = new SpokenIds();
    Map<Integer, SpokenControls.Item> visible = ids.update(d, now);
    check(visible.size() == About.TOPICS.length + 3, "topics, content, next and back");
    for (SpokenControls.Item item : visible.values())
      if (item.text.equals("Updates & feedback")) item.focus.run();
    d.input(OK, now);
    check(
        d.about.topic() == About.Topic.HELP && d.about.page() == 0,
        "accessibility opens the chosen topic on its first page");
    AboutContent help = AboutContent.current(d);
    check(
        help.link == AboutLink.CODE
            && AboutLink.PROJECT.equals(
                "https://github.com/search?q=SportDeck+topic%3Aandroid-tv&type=repositories"),
        "account-free project lookup");
    check(
        help.spoken().contains("GitHub") && !help.spoken().contains("https://"),
        "read project name");
    check(
        ids.update(d, now).size() == About.TOPICS.length + 3, "update action on the project page");
    d.input(MENU, now);
    check(
        !d.about.isOpen() && ViewerOptions.at(d) == ViewerOptions.ABOUT,
        "menu returns to settings");
  }

  private void status() {
    Boards b = new Boards();
    Deck d = new Deck(b);
    d.english = true;
    b.restore(
        Collections.singletonList(
            new Feed.Saved(League.NBA, Collections.emptyList(), now - 60000)));
    open(d);
    d.input(DOWN, now);
    check(
        AboutContent.current(d).spoken().contains("0 / " + League.ALL.size() + " synced"),
        "disk restore is not a network result");
    d.input(RIGHT, now);
    check(
        AboutContent.current(d).spoken().contains("Waiting    ·    Cached"),
        "pending with a snapshot");
    b.fail(League.NBA);
    check(
        AboutContent.current(d).spoken().contains("Failed    ·    Cached"),
        "failure keeps the last good timestamp");
    b.replace(League.NBA, Collections.emptyList(), now);
    check(
        !AboutContent.current(d).spoken().contains("Cached"), "new empty response clears failure");
    Set<String> leagues = new HashSet<>();
    for (int i = 1; i < About.Topic.STATUS.count; i++) {
      for (AboutContent.Row row : AboutContent.current(d).rows) leagues.add(row.name);
      d.input(NEXT, now);
    }
    check(leagues.size() == League.ALL.size(), "every league appears in status");
    check(
        AboutContent.current(d).spoken().contains("1 / " + League.ALL.size() + " synced"),
        "a valid empty response counts");
  }

  private void checkLicence() throws Exception {
    String original = new String(Files.readAllBytes(Paths.get("LICENSE")), StandardCharsets.UTF_8);
    String text =
        String.join("\n", LicenceText.PAGES[0]) + "\n\n" + String.join("\n", LicenceText.PAGES[1]);
    check(original.trim().equals(text), "offline licence equals repository LICENSE");
  }
}
