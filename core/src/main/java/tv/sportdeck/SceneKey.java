package tv.sportdeck;

/** Boundaries for content transitions. A focus move within one frame needs no page animation. */
final class SceneKey {
  private SceneKey() {}

  static String section(Deck d) {
    Studio.Screen screen = d.studio.screen;
    if (screen != null)
      return "center/"
          + screen.view
          + "/"
          + (screen.bracket == null ? "" : screen.bracket.mode + "/");
    Directory.Entry entry = d.directory.current;
    return entry == null ? d.page.name() + "/" : "directory/" + entry.key + "/";
  }

  static String frame(Deck d, String section) {
    if (d.studio.screen != null) {
      BracketView draw = d.studio.screen.bracket;
      return section + (draw == null ? d.studio.screen.cursor / d.studio.pageSize() : draw.frame());
    }
    Directory.Entry entry = d.directory.current;
    if (entry != null) return section + entry.tab + "/" + entry.offset();
    String next = section + d.mode;
    if (d.page == Deck.Page.DETAIL) return next + "/" + d.tab + "/" + d.extra + "/" + d.profiles;
    if (d.page == Deck.Page.HOME && d.mode != 1 && d.hero() != null)
      return next + "/" + d.hero().key;
    if (d.about.isOpen()) return next + "/about/" + d.about.topic() + "/" + d.about.page();
    if (d.page == Deck.Page.RANKINGS) return next + d.data.transitionKey();
    if (d.page == Deck.Page.SCHEDULE && d.timeline.period != null)
      return next + "/" + d.timeline.period.unit + "/" + d.timeline.period.key;
    return next;
  }
}
