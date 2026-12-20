package tv.sportdeck;

/** Bounds shared by the Home action row and its accessibility nodes. */
final class HeroActions {
  static final int HEIGHT = 74, ICON = 68;
  private static final int GAP = 18;
  final int centerY, detailsX, detailsWidth, watchX, watchWidth, starX, rotationX;
  final boolean watch, rotation;

  HeroActions(Deck d, Match game, long now) {
    watch = d.video.watchable(game, now);
    rotation = d.auto();
    centerY = rotation ? 644 : 610;
    detailsWidth = d.english ? 324 : 262;
    watchWidth = watch ? (d.english ? 242 : 200) : 0;
    int video = watch ? GAP + watchWidth : 0;
    int width = detailsWidth + video + GAP + ICON + (rotation ? GAP + ICON : 0);
    detailsX = 960 - width / 2;
    watchX = detailsX + detailsWidth + GAP;
    starX = watchX + video;
    rotationX = starX + ICON + GAP;
  }

  int top() {
    return centerY - HEIGHT / 2;
  }

  int iconTop() {
    return centerY - ICON / 2;
  }
}
