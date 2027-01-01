package tv.sportdeck;

import static tv.sportdeck.Deck.Page.*;

/** A remote row and its choices share an owner with the screen that uses them. */
enum ViewerOptions {
  MODE(Icon.LAYOUT, "首页布局", "Home layout", 3),
  WALL(Icon.GRID, "编辑同屏", "Edit multiview", 1),
  PACE(Icon.TIMER, "轮播间隔", "Rotation interval", 3),
  SMART(Icon.DIRECTOR, "智能导播", "Smart rotation", 2),
  LANGUAGE(Icon.LANGUAGE, "界面语言", "Language", 2),
  THEME(Icon.CONTRAST, "外观", "Appearance", 3),
  EFFECTS(Icon.SPARK, "视觉效果", "Visual effects", 3),
  CACHE(Icon.PHOTO, "图片缓存", "Image cache", 1),
  TEXT(Icon.PEOPLE, "界面字号", "Text size", 2),
  LOGO_MOTION(Icon.SHIELD, "球队 Logo 动效", "Team logo animations", 2),
  SERVICE(Icon.WATCH, "直播服务", "Live TV", 1),
  ABOUT(Icon.INFO, "关于 SportDeck", "About SportDeck", 2),
  CHECK(Icon.SYNC, "检查规则更新", "Check for rule updates", 1),
  AUTO(Icon.CLOCK, "自动更新", "Automatic updates", 2),
  RESET(Icon.HISTORY, "恢复内置规则", "Restore built-in rules", 1);

  private static final ViewerOptions[][] HOME_ROWS = {{MODE}, {MODE, WALL}, {MODE, PACE, SMART}};
  private static final ViewerOptions[] GLOBAL_ROWS = {
    LANGUAGE, THEME, EFFECTS, CACHE, SERVICE, TEXT, LOGO_MOTION, ABOUT
  };
  private static final ViewerOptions[] SERVICE_ROWS = {CHECK, AUTO, RESET};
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
    if (d.video.service.open) return SERVICE_ROWS;
    return d.page == HOME_LAYOUT ? HOME_ROWS[d.previewMode] : GLOBAL_ROWS;
  }

  static ViewerOptions at(Deck d) {
    return rows(d)[d.row];
  }

  static void input(Deck d, int dx, int dy, boolean ok, long now) {
    LiveSettings service = d.video.service;
    if (dy != 0 || dx != 0) service.confirm = false;
    if (dy != 0) {
      d.row = Math.max(0, Math.min(rows(d).length - 1, d.row + dy));
      d.col = at(d).choice(d);
    }
    ViewerOptions item = at(d);
    if (dx != 0) d.col = (d.col + dx + item.size) % item.size;
    if (item == MODE) d.previewMode = d.col;
    if (!ok || service.open && service.loading) return;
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
      case LOGO_MOTION:
        d.logoMotion = d.col == 1;
        break;
      case TEXT:
        d.largeRankings(d.col == 1);
        break;
      case SERVICE:
        service.open = true;
        d.row = d.col = 0;
        return;
      case AUTO:
        service.action = d.col == 1 ? LiveSettings.Action.ENABLE : LiveSettings.Action.DISABLE;
        return;
      case CHECK:
        if (!service.checking) service.action = LiveSettings.Action.CHECK;
        return;
      case RESET:
        if (service.state.current == null && !service.state.automatic) return;
        if (service.confirm) service.action = LiveSettings.Action.RESET;
        service.confirm = !service.confirm;
        return;
      case ABOUT:
        if (d.col == 1) d.about.check();
        else d.about.open();
        return;
      case CACHE:
        d.cache.open(d);
        return;
    }
    d.changed = true;
  }

  int choice(Deck d) {
    switch (this) {
      case AUTO:
        return d.video.service.state.automatic ? 1 : 0;
      case MODE:
        return d.homeMode();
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
      case LOGO_MOTION:
        return d.logoMotion ? 1 : 0;
      case TEXT:
        return d.browse.large ? 1 : 0;
      default:
        return 0;
    }
  }

  String title(Deck d) {
    LiveSettings service = d.video.service;
    if (this == RESET && service.state.current == null && service.state.automatic)
      return d.tr("关闭自动更新", "Turn off automatic updates");
    if (this == RESET && service.confirm && service.state.current != null)
      return service.version(d) + d.tr(" → 内置规则", " → Built-in rules");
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
      case AUTO:
      case SMART:
      case LOGO_MOTION:
        return i == 0 ? d.tr("关闭", "Off") : d.tr("开启", "On");
      case LANGUAGE:
        return i == 0 ? "简体中文" : "English";
      case THEME:
        return i == 0 ? d.tr("跟随系统", "System") : i == 1 ? d.tr("浅色", "Light") : d.tr("深色", "Dark");
      case EFFECTS:
        return i == 0
            ? d.tr("完整", "Full")
            : i == 1 ? d.tr("减少动态", "Less Motion") : d.tr("简洁高对比", "Solid");
      case SERVICE:
        return d.tr("管理", "Manage");
      case TEXT:
        return i == 0 ? d.tr("标准", "Regular") : d.tr("大字", "Large");
      case CHECK:
        return d.video.service.checking ? d.tr("检查中…", "Checking…") : d.tr("立即检查", "Check now");
      case RESET:
        if (d.video.service.state.current == null && !d.video.service.state.automatic)
          return d.tr("已恢复", "Restored");
        if (d.video.service.confirm) return d.tr("确认", "Confirm");
        return d.video.service.state.current == null
            ? d.tr("关闭", "Turn off")
            : d.tr("恢复", "Restore");
      case ABOUT:
        return i == 0
            ? d.tr("查看", "View")
            : d.about.update.isolated
                ? d.tr("更新方式", "How to update")
                : d.tr("检查更新", "Check updates");
      case CACHE:
        return d.tr("清理缓存", "Clear cache");
      default:
        throw new AssertionError(this);
    }
  }

  String spoken(Deck d, int i) {
    String label = title(d) + " " + value(d, i);
    return this == LOGO_MOTION && i == 1 ? label + "  " + note(d) : label;
  }

  String note(Deck d) {
    switch (this) {
      case WALL:
        return d.tr("布局与固定场次", "Grid and pinned games");
      case PACE:
        return d.tr("自动导播", "Auto Director");
      case SMART:
        return d.tr("直播优先 · 关键时段停留", "Live games first · Hold close finishes");
      case LANGUAGE:
        return d.tr("球员姓名 · 原文", "Player names · Original spelling");
      case THEME:
        return "";
      case EFFECTS:
        return d.tr("动效与透明度", "Motion and transparency");
      case LOGO_MOTION:
        if (d.reduceMotion) return d.tr("系统已关闭动画", "System animations are off");
        if (!d.animated())
          return d.tr("视觉效果设为“完整”时播放", "Requires Full visual effects");
        return d.tr("聚焦或比分变化时播放", "Play on focus or score changes");
      case SERVICE:
        return d.tr("直播规则", "Live rules");
      case TEXT:
        return d.tr("比赛、榜单、档案与查找", "Games, tables, profiles and search");
      case AUTO:
        return d.tr("前台每 6 小时检查", "Every 6 hours while open");
      case CHECK:
        return d.video.service.lastCheck(d);
      case RESET:
        if (d.video.service.state.current == null) return d.tr("当前使用内置规则", "Using built-in rules");
        return d.video.service.state.automatic
            ? d.tr("同时关闭自动更新", "Also turn off automatic updates")
            : "";
      case ABOUT:
        return d.about.update.isolated
            ? d.about.update.title(d)
            : d.about.build(d) + "   ·   " + d.about.update.title(d);
      case CACHE:
        return d.cache.summary(d);
      default:
        return "";
    }
  }
}
