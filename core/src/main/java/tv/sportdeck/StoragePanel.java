package tv.sportdeck;

import java.util.Locale;

final class StoragePanel {
  static final int PHOTO_MIB = 32;
  long photos = -1, logos = -1;
  boolean all;

  private static String size(long bytes) {
    return bytes < 0 ? "…" : amount(bytes) + " MiB";
  }

  private static String amount(long bytes) {
    return bytes < 0 ? "…" : String.format(Locale.ROOT, "%.1f", bytes / 1048576.0);
  }

  String summary(Deck d) {
    return d.tr("徽标 ", "Logos ")
        + amount(logos)
        + "/"
        + LogoCache.DISK_MIB
        + " MiB"
        + d.tr("   图片 ", "   Photos ")
        + amount(photos)
        + "/"
        + PHOTO_MIB
        + " MiB";
  }

  void bars(Painter p, float x, float y, float width) {
    for (int i = 0; i < 2; i++) {
      long used = i == 0 ? logos : photos;
      int cap = i == 0 ? LogoCache.DISK_MIB : PHOTO_MIB;
      float left = x + width * i / 2, span = width / 2 - 332;
      p.left(i == 0 ? p.t("徽标", "Logos") : p.t("照片", "Photos"), left, y, 93, 23, p.muted);
      p.s.box(left + 98, y - 6, span, 12, 6, Painter.alpha(p.muted, 48));
      if (used > 0)
        p.s.box(
            left + 98,
            y - 6,
            Math.max(3, span * Math.min(1, used / (1048576f * cap))),
            12,
            6,
            i == 0 ? p.blue : p.orange);
      p.left(amount(used) + " / " + cap + " MiB", left + 114 + span, y, 197, 23, p.ink);
    }
  }

  private String saving(Deck d, long bytes) {
    return bytes < 0 ? d.tr("计算中", "Measuring") : d.tr("释放 ", "Free ") + size(bytes);
  }

  void open(Deck d) {
    d.menu.start(Icon.PHOTO, d.tr("图片缓存", "Image cache"));
    d.menu
        .add(
            Icon.PHOTO,
            d.tr("仅清理图片 · 保留徽标", "Photos only · Keep logos"),
            () -> {
              all = false;
              d.clearImages = true;
            })
        .value(saving(d, photos));
    d.menu
        .add(
            Icon.DELETE,
            d.tr("清理全部图片和徽标", "Clear photos and logos"),
            () -> {
              d.menu.start(
                  Icon.WARNING,
                  d.tr("预计释放 ", "Estimated space ")
                      + size(photos < 0 || logos < 0 ? -1 : photos + logos));
              d.menu.add(Icon.RETURN, d.tr("取消", "Cancel"), () -> {});
              d.menu.add(
                  Icon.DELETE,
                  d.tr("确认清理全部图片和徽标", "Clear all photos and logos"),
                  () -> {
                    all = true;
                    d.clearImages = true;
                  });
            })
        .value(saving(d, photos < 0 || logos < 0 ? -1 : photos + logos));
  }
}
