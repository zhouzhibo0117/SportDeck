package tv.sportdeck;

import java.util.Locale;

final class StoragePanel {
  long photos = -1, logos = -1;
  boolean all;

  private static String size(long bytes) {
    return bytes < 0 ? "…" : String.format(Locale.ROOT, "%.1f MiB", bytes / 1048576.0);
  }

  String summary(Deck d) {
    return d.tr("徽标 ", "Logos ")
        + size(logos)
        + d.tr("   图片 ", "   Photos ")
        + size(photos)
        + d.tr("   ·   各限 32 MiB", "   ·   32 MiB each");
  }

  void open(Deck d) {
    d.menu.start(Icon.PHOTO, d.tr("图片缓存", "Image cache"));
    d.menu.add(
        Icon.PHOTO,
        d.tr("仅清理图片 · 保留徽标", "Photos only · Keep logos") + "   " + size(photos),
        () -> {
          all = false;
          d.clearImages = true;
        });
    d.menu.add(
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
        });
  }
}
