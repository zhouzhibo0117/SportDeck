package tv.sportdeck;

/** Optional visual content within a focused row. Its text model remains available to readers. */
interface SemanticRow {
  boolean draw(Painter p, float x, float y, float w, float h, boolean active);
}
