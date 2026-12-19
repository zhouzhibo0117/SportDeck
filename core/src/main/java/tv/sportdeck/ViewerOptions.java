package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;

/** A remote row and its choices share an owner with the screen that uses them. */
enum ViewerOptions {
  MODE(Icon.LAYOUT, "首页布局", "Home layout", 3),
  WALL(Icon.GRID, "编辑同屏", "Customize multiview", 1),
  PACE(Icon.TIMER, "轮播间隔", "Rotation interval", 3),
  SMART(Icon.DIRECTOR, "智能导播", "Smart rotation", 2),
  LANGUAGE(Icon.LANGUAGE, "界面语言", "Language", 2),
  THEME(Icon.CONTRAST, "外观", "Appearance", 3),
  EFFECTS(Icon.SPARK, "视觉效果", "Visual effects", 3),
  CACHE(Icon.PHOTO, "图片缓存", "Image cache", 1);

  private static final ViewerOptions[] HOME_ROWS = {MODE, WALL, PACE, SMART};
  private static final ViewerOptions[] GLOBAL_ROWS = {LANGUAGE, THEME, EFFECTS, CACHE};
  final Icon icon;
  private final String zh, en;
  final int size;

  ViewerOptions(Icon icon, String zh, String en, int size) {
    this.icon = icon;
    this.zh = zh;
    this.en = en;
    this.size = size;
  }

  static boolean active(Deck.Page page) {
    return page == SETTINGS || page == HOME_LAYOUT;
  }

  static ViewerOptions[] rows(Deck d) {
    return d.page == HOME_LAYOUT ? HOME_ROWS : GLOBAL_ROWS;
  }

  static ViewerOptions at(Deck d) {
    return rows(d)[d.row];
  }

  static void input(Deck d, int dx, int dy, boolean ok, long now) {
    if (dy != 0) {
      d.row = Math.max(0, Math.min(rows(d).length - 1, d.row + dy));
      d.col = at(d).choice(d);
    }
    ViewerOptions item = at(d);
    if (dx != 0) d.col = (d.col + dx + item.size) % item.size;
    if (!ok) return;
    switch (item) {
      case MODE:
        d.setLayout(d.col, now);
        break;
      case WALL:
        d.studio.open(Studio.View.WALL);
        return;
      case PACE:
        d.pace = d.col;
        break;
      case SMART:
        d.library.smart = d.col == 1;
        break;
      case LANGUAGE:
        d.english = d.col == 1;
        break;
      case THEME:
        d.appearance = d.col;
        break;
      case EFFECTS:
        d.effects = d.col;
        break;
      case CACHE:
        d.clearImages = true;
        return;
    }
    d.changed = true;
  }

  int choice(Deck d) {
    switch (this) {
      case MODE:
        return d.mode;
      case PACE:
        return d.pace;
      case SMART:
        return d.library.smart ? 1 : 0;
      case LANGUAGE:
        return d.english ? 1 : 0;
      case THEME:
        return d.appearance;
      case EFFECTS:
        return d.effects;
      default:
        return 0;
    }
  }

  String title(Deck d) {
    return d.tr(zh, en);
  }

  String value(Deck d, int i) {
    switch (this) {
      case MODE:
        return i == 0
            ? d.tr("主赛场", "Spotlight")
            : i == 1 ? d.tr("多场同屏", "Multiview") : d.tr("自动导播", "Auto Director");
      case WALL:
        return d.tr("编辑", "Edit");
      case PACE:
        return Deck.SPEEDS[i] + d.tr(" 秒", " sec");
      case SMART:
        return i == 0 ? d.tr("关闭", "Off") : d.tr("开启", "On");
      case LANGUAGE:
        return i == 0 ? "简体中文" : "English";
      case THEME:
        return i == 0 ? d.tr("跟随系统", "System") : i == 1 ? d.tr("浅色", "Light") : d.tr("深色", "Dark");
      case EFFECTS:
        return i == 0
            ? d.tr("完整", "Full")
            : i == 1 ? d.tr("减少动态", "Less Motion") : d.tr("简洁高对比", "Solid");
      case CACHE:
        return d.tr("清理缓存", "Clear cache");
      default:
        throw new AssertionError(this);
    }
  }

  String note(Deck d) {
    switch (this) {
      case WALL:
        return d.tr("切换分屏布局，固定比赛位置", "Choose a grid and pin games to slots");
      case PACE:
        return d.tr("自动导播切换比赛的间隔", "Time between games in Auto Director");
      case SMART:
        return d.tr("优先直播，决胜时刻留在本场", "Favor live games and hold close finishes");
      case LANGUAGE:
        return d.tr("球员姓名保留原文", "Player names keep their original spelling");
      case THEME:
        return d.tr("可随电视系统切换亮暗主题", "Follow the TV theme or choose a fixed appearance");
      case EFFECTS:
        return d.tr("控制焦点动效、直播呼吸灯和透明度", "Adjust focus animation, live icons and transparency");
      case CACHE:
        return d.tr("徽标 32 MiB · 其他图片 32 MiB", "Logos 32 MiB · Other images 32 MiB");
      default:
        return "";
    }
  }
}
