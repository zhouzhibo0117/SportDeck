package tv.sportdeck;

import java.util.*;

/** One copy of the current page supplies both the canvas and the accessibility reader. */
final class AboutContent {
  static final class Row {
    final Icon icon;
    final String name, value;

    Row(Icon icon, String name, String value) {
      this.icon = icon;
      this.name = name;
      this.value = value;
    }
  }

  final String title;
  final List<Row> rows = new ArrayList<>();
  AboutLink link;
  String[] licence;

  private AboutContent(String title) {
    this.title = title;
  }

  private AboutContent add(Icon icon, String name, String value) {
    rows.add(new Row(icon, name, value));
    return this;
  }

  String spoken() {
    StringBuilder text = new StringBuilder(title);
    for (Row row : rows) text.append(". ").append(row.name).append(". ").append(row.value);
    if (link != null) text.append(". GitHub. SportDeck.");
    if (licence != null) for (String line : licence) text.append(' ').append(line);
    return text.toString();
  }

  static AboutContent current(Deck d) {
    int page = d.about.page();
    switch (d.about.topic()) {
      case APP:
        if (page == 0)
          return new AboutContent("SportDeck")
              .add(Icon.PACKAGE, d.tr("应用版本", "App version"), d.about.version())
              .add(Icon.SCREEN, d.tr("电视系统", "TV software"), d.about.platform)
              .add(Icon.SHIELD, d.tr("直播规则", "Live rules"), d.video.service.version(d));
        return new AboutContent(d.tr("本版更新", "What’s new"))
            .add(
                Icon.TABLE,
                d.tr("焦点与比分", "Focus and scores"),
                d.tr("连按方向键时焦点跟手，比分只滚动变化的数字", "Faster navigation and rolling score digits"))
            .add(
                Icon.GRID,
                d.tr("比赛分析", "Game analysis"),
                d.tr("回看足球射门时段，按得分方式拆解 NBA 分差", "Shot intervals and NBA scoring breakdowns"))
            .add(
                Icon.WATCH,
                d.tr("直播旁场", "Other scores"),
                d.tr("播放时按左或右，查看另外两场比赛", "Press Left or Right during playback"));
      case STATUS:
        return status(d, page);
      case REMOTE:
        return guide(d, page);
      case PRIVACY:
        return privacy(d, page);
      case CREDITS:
        return credits(d, page);
      case HELP:
        return help(d);
      default:
        throw new AssertionError(d.about.topic());
    }
  }

  private static AboutContent status(Deck d, int page) {
    Boards b = d.boards;
    if (page == 0) {
      int pending = 0, success = 0;
      for (League league : League.ALL) {
        if (b.pending(league)) pending++;
        else if (!b.failed(league) && b.fetched(league) > 0) success++;
      }
      LiveSettings live = d.video.service;
      String summary =
          success
              + " / "
              + League.ALL.size()
              + d.tr(" 项已同步   ·   等待 ", " synced   ·   Waiting ")
              + pending
              + d.tr("   ·   失败 ", "   ·   Failed ")
              + b.failures();
      return new AboutContent(d.tr("服务状态", "Service status"))
          .add(
              b.failures() > 0 ? Icon.WARNING : Icon.SYNC,
              summary,
              b.lastSuccess == 0
                  ? d.tr("等待首次同步", "Awaiting first sync")
                  : d.tr("最近同步  ", "Last sync  ")
                      + Dates.full(b.lastSuccess, d.english)
                      + "  "
                      + Dates.format(b.lastSuccess, "HH:mm:ss"))
          .add(
              Icon.WATCH,
              live.version(d),
              live.state.checked > 0
                  ? live.status(d) + "   ·   " + live.lastCheck(d)
                  : live.status(d))
          .add(Icon.PHOTO, d.tr("图片缓存", "Image cache"), d.cache.summary(d));
    }
    AboutContent result = new AboutContent(d.tr("比分同步", "Score updates"));
    int start = (page - 1) * 8;
    for (int i = start; i < Math.min(start + 8, League.ALL.size()); i++) {
      League league = League.ALL.get(i);
      long fetched = b.fetched(league);
      boolean failed = b.failed(league), waiting = b.pending(league) || fetched <= 0;
      String status =
          failed
              ? d.tr("更新失败", "Failed")
              : waiting ? d.tr("等待同步", "Waiting") : d.tr("已同步", "Synced");
      String stamp =
          fetched <= 0
              ? "—"
              : Dates.shortDate(fetched, d.english) + "  " + Dates.format(fetched, "HH:mm:ss");
      if ((waiting || failed) && fetched > 0) stamp = d.tr("缓存  ", "Cached  ") + stamp;
      result.add(
          failed ? Icon.WARNING : waiting ? Icon.CLOCK : Icon.CHECK,
          league.label(d.english),
          status + "    ·    " + stamp);
    }
    return result;
  }

  private static AboutContent guide(Deck d, int page) {
    switch (page) {
      case 0:
        return new AboutContent(d.tr("赛场 · 主比分", "Home · Main score"))
            .add(
                Icon.LEFTRIGHT,
                d.tr("切换页签", "Switch tabs"),
                d.tr("上 → 左右选择 → 下或确定", "Up → Left or Right → Down or OK"))
            .add(Icon.FILTER, d.tr("赛事筛选", "Competitions"), d.tr("上 → 左 → 确定", "Up → Left → OK"))
            .add(
                Icon.GRID,
                d.tr("首页布局", "Home layout"),
                d.tr("上 → 左 → 左 → 确定", "Up → Left → Left → OK"));
      case 1:
        return new AboutContent(d.tr("直播", "Live TV"))
            .add(Icon.WATCH, d.tr("播放", "Play"), d.tr("看直播 → 确定", "Watch live → OK"))
            .add(
                Icon.UPDOWN,
                d.tr("切换线路", "Switch feeds"),
                d.tr("上 → 选择线路 → 确定", "Up → Select feed → OK"))
            .add(
                Icon.PAUSE,
                d.tr("播放控制", "Playback"),
                d.tr(
                    "确定 暂停或继续　·　下 比分　·　左右 旁场",
                    "OK Pause or resume   ·   Down Score   ·   Left or Right Other scores"));
      case 2:
        return new AboutContent(d.tr("赛程与历史", "Schedule and results"))
            .add(
                Icon.GRID,
                d.tr("赛事分类", "Competition groups"),
                d.tr("赛事列表 → 左", "Competition list → Left"))
            .add(
                Icon.CALENDAR,
                d.tr("比赛日期", "Match date"),
                d.tr(
                    "历史 → 选择比赛 → 右 → 最近七天或日历",
                    "Results → Select game → Right → Last 7 days or calendar"))
            .add(
                Icon.RETURN,
                d.tr("返回", "Back"),
                d.tr("比赛列表 → 赛事列表 → 顶部页签", "Games → Competitions → Tabs"));
      default:
        return new AboutContent(d.tr("数据与档案", "Stats and profiles"))
            .add(
                Icon.TABLE,
                d.tr("球员档案", "Player profile"),
                d.tr(
                    "阵容或球员统计 → 确定 → 选择球员 → 确定", "Lineup or player stats → OK → Select player → OK"))
            .add(
                Icon.HISTORY,
                d.tr("效力经历", "Career history"),
                d.tr("球员概览 → 右 → 选择球队 → 确定", "Player overview → Right → Select team → OK"))
            .add(
                Icon.BASKETBALL,
                d.tr("NBA 节次", "NBA periods"),
                d.tr("赛况 → 确定 → 左右选节 → 返回", "Overview → OK → Left or Right → Back"));
    }
  }

  private static AboutContent privacy(Deck d, int page) {
    if (page == 0)
      return new AboutContent(d.tr("数据与隐私", "Data and privacy"))
          .add(
              Icon.SHIELD,
              d.tr("本机存储", "On this TV"),
              d.tr("设置、关注、最近浏览", "Settings, follows and recent items"))
          .add(
              Icon.SEARCH,
              d.tr("搜索与图片", "Search and images"),
              d.tr("搜索词发送至 ESPN，图片按需加载", "ESPN receives search queries. Images load on demand."))
          .add(
              Icon.WATCH,
              d.tr("网络服务", "Network services"),
              d.tr(
                  "直播 · 第三方平台　　更新 · GitHub、jsDelivr",
                  "Video · Providers     Updates · GitHub, jsDelivr"));
    return new AboutContent(d.tr("数据管理", "Manage data"))
        .add(
            Icon.PHOTO,
            d.tr("图片与徽标", "Photos and logos"),
            d.tr("设置 → 图片缓存 → 清理缓存", "Settings → Image cache → Clear cache"))
        .add(
            Icon.HISTORY,
            d.tr("最近浏览", "Recently viewed"),
            d.tr("观赛中心 → 搜索 → 最近浏览", "Center → Search → Recently viewed"))
        .add(
            Icon.SYNC,
            d.tr("自动检查规则", "Automatic rule checks"),
            d.tr("设置 → 直播服务 → 自动更新", "Settings → Live TV → Automatic updates"));
  }

  private static AboutContent credits(Deck d, int page) {
    if (page > 0) {
      AboutContent result =
          new AboutContent(
              page == 1
                  ? d.tr("开源许可", "Open-source licence")
                  : d.tr("免责声明", "Warranty disclaimer"));
      result.licence = LicenceText.PAGES[page - 1];
      return result;
    }
    return new AboutContent(d.tr("数据来源与许可", "Credits and licence"))
        .add(
            Icon.PULSE,
            d.tr("赛事与媒体", "Sports and media"),
            "ESPN  ·  FotMob  ·  TheSportsDB  ·  JRS")
        .add(
            Icon.LOCATION,
            d.tr("地图与城市坐标", "Maps and city coordinates"),
            d.tr(
                "Natural Earth  ·  GeoNames（CC BY 4.0，坐标经取整）",
                "Natural Earth  ·  GeoNames (CC BY 4.0, coordinates rounded)"))
        .add(Icon.LANGUAGE, d.tr("字体", "Typefaces"), "Inter  ·  Barlow Condensed  ·  SIL OFL 1.1")
        .add(
            Icon.SHIELD,
            d.tr("SportDeck 代码 · MIT", "SportDeck code · MIT"),
            d.tr(
                "数据、商标、照片与直播版权归原权利人。",
                "Data, marks, photos and streams belong to their respective owners."));
  }

  private static AboutContent help(Deck d) {
    AboutContent info = new AboutContent(d.tr("更新与反馈", "Updates & feedback"));
    info.link = AboutLink.CODE;
    UpdateState update = d.about.update;
    return info.add(update.icon(), update.title(d), update.detail(d))
        .add(Icon.INFO, update.note(d), update.command(d))
        .add(
            Icon.FEEDBACK,
            d.tr("项目主页", "Project page"),
            d.tr("扫码下载与反馈", "Scan for releases and issues"));
  }
}
