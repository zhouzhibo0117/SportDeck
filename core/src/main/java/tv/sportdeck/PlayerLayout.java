package tv.sportdeck;

/** Measured video and companion bounds. Never move either over a stale surface cutout. */
final class PlayerLayout {
  static final int PANEL_W = 500, PANEL_H = 756;
  final int x, y, width, height, column, panelWidth, panelHeight, inset, offset;

  PlayerLayout(int w, int h, int videoW, int videoH, boolean split) {
    this(w, h, videoW, videoH, split, false);
  }

  PlayerLayout(int w, int h, int videoW, int videoH, boolean split, boolean left) {
    float unit = Math.min(w / 1920f, h / 1080f);
    panelWidth = Math.round(PANEL_W * unit);
    panelHeight = Math.round(PANEL_H * unit);
    inset = Math.round(48 * unit);
    column = split ? w - inset - panelWidth - Math.round(28 * unit) : w;
    offset = left ? w - column : 0;
    if (videoW <= 0 || videoH <= 0) {
      videoW = w;
      videoH = h;
    }
    double fit = Math.min((double) column / videoW, (double) h / videoH);
    width = Math.max(1, (int) Math.round(videoW * fit));
    height = Math.max(1, (int) Math.round(videoH * fit));
    x = offset + (column - width) / 2;
    y = (h - height) / 2;
  }

  static int barTop(int track, int thumb, int offset, int count) {
    if (count <= 7) return 0;
    return Math.round((track - thumb) * ((float) offset / (count - 7)));
  }
}
