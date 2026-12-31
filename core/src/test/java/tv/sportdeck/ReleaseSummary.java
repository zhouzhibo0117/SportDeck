package tv.sportdeck;

/** Prints the bilingual release highlights directly from the About page. */
public final class ReleaseSummary {
  public static void main(String[] args) throws Exception {
    Deck d = new TestData().deck;
    for (boolean en : new boolean[] {false, true}) {
      d.english = en;
      d.about.installed(ReleaseHighlights.VERSION);
      AboutContent content = ReleaseHighlights.page(d);
      System.out.println("## " + content.title + "\n");
      for (AboutContent.Row row : content.rows)
        System.out.println("- **" + row.name + "**  " + row.value);
      System.out.println();
    }
  }
}
