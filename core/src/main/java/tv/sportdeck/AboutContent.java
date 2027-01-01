package tv.sportdeck;

import java.util.*;

/** One copy of the current page supplies both the canvas and the accessibility reader. */
final class AboutContent {
  static final class Row {
    final Icon icon;
    final String name, value;
    String status, stamp;
    League league;

    Row(Icon icon, String name, String value) {
      this.icon = icon;
      this.name = name;
      this.value = value;
    }
  }

  final String title;
  final List<Row> rows = new ArrayList<>();
  AboutLink link;
  int[] counts;
  String[] licence;

  AboutContent(String title) {
    this.title = title;
  }

  AboutContent add(Icon icon, String name, String value) {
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
        return ReleaseHighlights.page(d);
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

  private static int order(Boards b, League l) {
    return b.failed(l) ? 0 : (b.pending(l) || b.fetched(l) <= 0) ? 1 : 2;
  }

  private static AboutContent status(Deck d, int page) {
    Boards b = d.boards;
    if (page == 0) {
      int pending = 0, success = 0;
      for (League league : League.ALL) {
        if (b.failed(league)) continue;
        if (b.pending(league) || b.fetched(league) <= 0) pending++;
        else success++;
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
      AboutContent status = new AboutContent(d.tr("服务状态", "Service status"));
      status.counts = new int[] {b.failures(), pending, success};
      return status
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
    List<League> ordered = new ArrayList<>(League.ALL);
    Collections.sort(ordered, (a, z) -> Integer.compare(order(b, a), order(b, z)));
    int start = (page - 1) * 8;
    for (int i = start; i < Math.min(start + 8, League.ALL.size()); i++) {
      League league = ordered.get(i);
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
      Row row = result.rows.get(result.rows.size() - 1);
      row.league = league;
      row.status = status;
      row.stamp = stamp;
    }
    return result;
  }

  private static AboutContent guide(Deck d, int page) {
    switch (page) {
      case 0:
        return new AboutContent(d.tr("比赛 · 主赛场", "Games · Spotlight"))
            .add(
                Icon.LEFTRIGHT,
                d.tr("切换页签", "Switch tabs"),
                d.tr("上 → 左右 → 选择页签", "Up → Left / Right → Select tab"))
            .add(
                Icon.SEARCH,
                d.tr("查找", "Search"),
                d.tr("连按两次上，或上 → 左 → 左 → 左 → 确定", "Up twice, or Up → Left → Left → Left → OK"))
            .add(Icon.FILTER, d.tr("赛事筛选", "Competitions"), d.tr("上 → 左 → 确定", "Up → Left → OK"))
            .add(
                Icon.LAYOUT,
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
                    "左 → 本场数据  ·  右 → 旁场  ·  下 → 比分  ·  确定 → 暂停或继续",
                    "Left → Stats  ·  Right → Other games  ·  Down → Score  ·  OK → Pause / resume"));
      case 2:
        return new AboutContent(d.tr("比赛与发现", "Games and Discover"))
            .add(
                Icon.GRID,
                d.tr("赛事分类", "Competition groups"),
                d.tr("赛事列表 → 左", "Competition list → Left"))
            .add(
                Icon.CALENDAR,
                d.tr("比赛日期", "Match date"),
                d.tr("比赛 → 下 → 切换周、选择日期或搜索", "Games → Down → Week, date or search"))
            .add(
                Icon.BALL,
                d.tr("发现", "Discover"),
                d.tr("经典比赛 → 上 → 换一批、关联或近期焦点", "Classic → Up → Shuffle, Related or In form"));
      default:
        return new AboutContent(d.tr("数据与档案", "Stats and profiles"))
            .add(
                Icon.TABLE,
                d.tr("球员档案", "Player profile"),
                d.tr(
                    "阵容或球员统计 → 确定 → 选择球员 → 确定", "Lineup or player stats → OK → Select player → OK"))
            .add(
                Icon.HISTORY,
                d.tr("效力经历", "Team history"),
                d.tr("球员概览 → 右 → 选择球队 → 确定", "Player overview → Right → Select team → OK"))
            .add(
                Icon.SEARCH,
                d.tr("历史数据", "History"),
                d.tr("数据 → 搜索 NBA 2016 或日期 20221218", "Data → Search NBA 2016 or 20221218"));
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
            d.tr("顶栏按上 → 最近浏览", "Press Up on a tab → Recently viewed"))
        .add(
            Icon.SYNC,
            d.tr("自动检查规则", "Automatic rule checks"),
            d.tr("设置 → 直播服务 → 自动更新", "Settings → Live TV → Automatic updates"));
  }

  private static AboutContent credits(Deck d, int page) {
    if (page == 3)
      return new AboutContent(d.tr("场馆摄影", "Venue photography"))
          .add(
              Icon.ARENA,
              "ESPN  ·  The Stadium Guide  ·  StadiumDB  ·  UEFA",
              d.tr(
                  "另有俱乐部供图。以下照片来自维基共享资源，画面经取景裁切。",
                  "Also via clubs. The Wikimedia Commons photos below are cropped."))
          .add(
              Icon.PHOTO,
              "Toronto Raptors Court.jpg  ·  Aarondavis.01",
              "CC BY 4.0   creativecommons.org/licenses/by/4.0/")
          .add(
              Icon.PHOTO,
              "San Francisco - Chase Center 002.jpg  ·  Américo Toledano",
              "CC BY-SA 4.0   creativecommons.org/licenses/by-sa/4.0/")
          .add(
              Icon.PHOTO,
              "SCOHAC.JPG  ·  M. Mouchoir",
              "CC BY-SA 3.0   creativecommons.org/licenses/by-sa/3.0/");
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
    UpdateState update = d.about.update;
    if (update.phase() == UpdateState.Phase.LISTENING
        || update.phase() == UpdateState.Phase.RECEIVING)
      return info.add(update.icon(), update.title(d), update.detail(d))
          .add(Icon.TIMER, update.note(d), d.tr("返回取消", "Back to cancel"));
    info.link = AboutLink.CODE;
    return info.add(update.icon(), update.title(d), update.detail(d))
        .add(Icon.INFO, update.note(d), update.command(d))
        .add(
            Icon.FEEDBACK,
            d.tr("项目主页", "Project page"),
            d.tr("扫码下载与反馈", "Scan for releases and issues"));
  }
}
