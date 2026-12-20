package tv.sportdeck;

final class WallLayout {
  final int x, y, width, height;

  WallLayout(int slots, int index) {
    if (slots == 6) {
      x = 88 + 591 * (index % 3);
      y = 279 + 350 * (index / 3);
      width = 562;
      height = 321;
    } else if (slots == 2) {
      x = 88 + 887 * index;
      y = 279;
      width = 856;
      height = 671;
    } else {
      x = index == 0 ? 88 : 1169;
      y = index == 2 ? 629 : 279;
      width = index == 0 ? 1050 : 662;
      height = index == 0 ? 671 : 321;
    }
  }
}
