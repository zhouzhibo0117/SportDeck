package tv.sportdeck;

/** Only immutable, media-free panel interiors are reusable. Overlays and badges stay live. */
final class PanelStamp {
  enum Slot {
    LEAD,
    PERIODS,
    COURTS,
    PITCH,
    RATES,
    TOTALS,
    DEFENSE,
    BRACKET
  }

  final Slot slot;
  final BracketLayout layout;
  final Match game;
  final Match.Detail detail;
  final boolean dark, english, glass, compact, large;

  PanelStamp(Slot slot, Match game, Match.Detail detail, Deck d, Surface s) {
    this(slot, game, detail, d, s, null);
  }

  PanelStamp(BracketLayout layout, Deck d, Surface s) {
    this(Slot.BRACKET, null, null, d, s, layout);
  }

  private PanelStamp(
      Slot slot, Match game, Match.Detail detail, Deck d, Surface s, BracketLayout layout) {
    this.layout = layout;
    this.slot = slot;
    this.game = game;
    this.detail = detail;
    dark = d.dark();
    large = d.browse.large;
    english = d.english;
    glass = d.glass();
    compact = s.compactDisplay();
  }

  boolean same(PanelStamp b) {
    return b != null
        && slot == b.slot
        && (layout == null || layout.sameWindow(b.layout))
        && game == b.game
        && detail == b.detail
        && dark == b.dark
        && english == b.english
        && glass == b.glass
        && large == b.large
        && compact == b.compact;
  }
}
