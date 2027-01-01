package tv.sportdeck;

/** A fixed caption with animated opacity. */
final class FooterNote {
  static final int HOLD_MS = 1000, FADE_MS = 250;
  private static final int RIGHT = 1832, Y = 1004, ICON = 26, GAP = 9, MAX_TEXT = 797;

  final Icon icon;
  final String text;
  final float width;
  private final int tint;
  private final float size;
  private final Object screen;
  private final int section;
  private final boolean english;

  FooterNote(Surface s, Deck d, Icon icon, String text, int tint) {
    this.icon = icon;
    int split = text.indexOf("·");
    if (split > 0
        && (text.length() > (d.english ? 24 : 12) || s.measure(text, 23, false) > MAX_TEXT))
      text = text.substring(0, split).trim();
    if (s.measure(text, 23, false) > MAX_TEXT) text = d.tr("查看详情", "Details");
    this.text = text;
    this.tint = tint;
    english = d.english;
    float measured = s.measure(text, 23, false);
    size = measured > MAX_TEXT ? 23 * MAX_TEXT / measured : 23;
    width = ICON + GAP + Math.min(MAX_TEXT, measured);
    if (d.studio.screen != null) {
      screen = d.studio.screen;
      section = 0;
    } else if (d.directory.current != null) {
      screen = d.directory.current;
      section = d.directory.current.tab;
    } else {
      screen = d.page;
      section =
          d.page == Deck.Page.DETAIL
              ? d.tab
              : d.page == Deck.Page.RANKINGS ? d.browse.metricIndex : d.mode;
    }
  }

  private boolean continues(FooterNote other) {
    if (other == null
        || screen != other.screen
        || section != other.section
        || english != other.english
        || icon != other.icon) return false;
    // Polling changes timestamps without creating a new instruction.
    return icon == Icon.SYNC
        || icon == Icon.CLOCK
        || icon == Icon.WARNING
        || text.equals(other.text);
  }

  void draw(Surface s, int opacity) {
    draw(s, opacity, 0);
  }

  private void draw(Surface s, int opacity, long phase) {
    if (opacity <= 0) return;
    int color = Painter.alpha(tint, opacity);
    if (icon == Icon.LOADING)
      LivePulse.loading(s, RIGHT - width + ICON / 2f, Y, ICON, color, phase);
    else icon.draw(s, RIGHT - width + ICON / 2f, Y, ICON, color);
    s.label(text, RIGHT, Y, size, false, Surface.RIGHT, color);
  }

  /** Uses the UI's monotonic clock. Empty screens clear the last note immediately. */
  static final class Timeline {
    private FooterNote current;
    private long start;

    boolean bind(FooterNote next, long now) {
      boolean changed = next == null ? current != null : !next.continues(current);
      if (changed) start = now;
      current = next;
      return changed;
    }

    int opacity(long now, boolean animate) {
      if (current == null) return 0;
      long elapsed = now - start;
      if (elapsed < HOLD_MS) return 255;
      if (!animate || elapsed >= HOLD_MS + FADE_MS) return 0;
      float t = (float) (elapsed - HOLD_MS) / FADE_MS;
      return Math.round(255 * (1 - t * t * (3 - 2 * t)));
    }

    boolean fading(long now, boolean animate) {
      return current != null
          && animate
          && now - start >= HOLD_MS
          && now - start < HOLD_MS + FADE_MS;
    }

    boolean loading() {
      return current != null && current.icon == Icon.LOADING;
    }

    void draw(Surface s, int opacity) {
      draw(s, opacity, 0);
    }

    void draw(Surface s, int opacity, long phase) {
      if (current != null) current.draw(s, opacity, phase);
    }
  }
}
