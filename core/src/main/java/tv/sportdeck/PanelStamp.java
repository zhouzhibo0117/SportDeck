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
    DEFENSE
  }

  final Slot slot;
  final Match game;
  final Match.Detail detail;
  final boolean dark, english, glass, compact;

  PanelStamp(Slot slot, Match game, Match.Detail detail, Deck d, Surface s) {
    this.slot = slot;
    this.game = game;
    this.detail = detail;
    dark = d.dark();
    english = d.english;
    glass = d.glass();
    compact = s.compactDisplay();
  }

  boolean same(PanelStamp b) {
    return b != null
        && slot == b.slot
        && game == b.game
        && detail == b.detail
        && dark == b.dark
        && english == b.english
        && glass == b.glass
        && compact == b.compact;
  }
}
