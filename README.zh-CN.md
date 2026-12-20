<h1 align="center"><img src="docs/images/mark.svg" width="42" align="absmiddle" alt=""> SportDeck</h1>

<p align="center"><strong>Android TV 上的足球与 NBA 实时比分</strong><br>
六场比分同屏。按确认看阵型和投篮图，有可用信号时可直接看直播。</p>

<p align="center">
  <a href="https://github.com/zhouzhibo0117/SportDeck/releases/tag/v0.8.1"><kbd>v0.8.1</kbd></a>
  <a href="#安装"><kbd>Android TV 6.0+</kbd></a>
  <a href="LICENSE"><kbd>MIT</kbd></a>
  <a href="https://github.com/zhouzhibo0117/SportDeck/actions/workflows/check.yml"><img src="https://github.com/zhouzhibo0117/SportDeck/actions/workflows/check.yml/badge.svg?branch=main" alt="持续集成" align="absmiddle"></a>
</p>

<p align="center">
  <a href="README.md">English</a> · <a href="https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1.apk"><strong>下载 APK</strong></a> · <a href="#安装">安装</a> · <a href="#遥控器速查">按键</a>
</p>

![主赛场显示拜仁慕尼黑对云达不来梅的比分，下方列出另外四场比赛](docs/images/spotlight-zh.webp)

## 安装

需要 Android TV 6.0 及以上系统、方向键遥控器和网络连接。

**0.8.1**　修复了部分 NBA 比赛缺少「[看直播](#视频直播)」入口的问题，新增对「中文高清 Q」编号线路的支持。[更新记录](CHANGELOG.md)

1. 下载[正式版 APK](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1.apk)（337 KiB）和 [SHA-256 校验文件](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1.apk.sha256)，按[校验说明](docs/VERIFICATION.md#release-files)核对文件。
2. 在电视上打开 U 盘里的 `SportDeck-0.8.1.apk`，按提示确认安装。部分 TCL 机型也支持通过多屏互动发送安装包。
3. 在电视应用列表打开 SportDeck。通过顶部齿轮进入「设置」，可以切换语言和亮暗主题。「视觉效果」可选「减少动态」或「简洁高对比」。[无障碍说明（英文）](docs/ACCESSIBILITY.md)

<details>
<summary>覆盖升级与 ADB 安装</summary>

从 0.5.0 至 0.8.0 的正式版升级时，直接覆盖安装即可保留关注、布局和设置。卸载会清除这些记录。调试包签名不同，无法覆盖正式版。

已连接电视并完成 ADB 授权时，可执行 `adb install -r SportDeck-0.8.1.apk`。

[签名指纹](docs/VERIFICATION.md#release-files) · [TCL 直播实测](docs/VERIFICATION.md#tcl-live-playback) · [全部版本](https://github.com/zhouzhibo0117/SportDeck/releases)

</details>

## 看第一场比赛

1. 在主赛场选中「比赛详情」，按**确认**。换场时按**下**进入底部列表，**左右**选场，再按**确认**。
2. 进入详情后，**左右**切页。「战术」看足球阵型或 NBA 投篮图，「技术统计」看球队和球员数据。
3. 按**返回**回到主赛场。在主比分区按**上**，从顶部导航进入「赛程」「历史」「排行」或「中心」。

| 多场同屏 · 六场比赛同时看 | NBA · 两队投篮分布 |
| --- | --- |
| ![六格同屏展示足球和 NBA 比赛](docs/images/multiview.webp) | ![浅色模式下，掘金和老鹰的投篮位置](docs/images/nba.webp) |
| **足球 · 每五分钟的射门与角球** | **球员专注 · 近期表现与本场目标** |
| ![夏洛特与奥兰多的射门位置和分时段统计](docs/images/football.webp) | ![Jamal Murray 的近期比赛、下一场和得分目标](docs/images/player.webp) |

<details>
<summary>查看 NBA 比分走势、投篮图和亮暗主题切换</summary>

![四张 TCL 真机截图依次展示深色和浅色的比分走势与投篮图](docs/images/nba-tabs.webp)

四张 TCL Q9L Pro 真机截图，每两秒切换一张。[截图来源](docs/MEDIA.md#readme-images)

</details>

## 视频直播

「比赛详情」旁出现「看直播」时，按**右 → 确认**即可播放。电视会优先选择中文解说，并尝试匹配 1080p 线路。

按**上**打开线路列表，选中「中文高清 Q⑤」「中文高清 M⑥」等线路后按**确认**切换。按**返回**收起列表。列表关闭时，按**确认**暂停或继续，按**返回**回到比分页。

线路编号和清晰度随场次变化。掘金对湖人的[电视实测](docs/VERIFICATION.md#tcl-live-playback)中，两条中文线路均为 720p。实际分辨率以播放器显示为准。

## 比赛日

| 首页 · 选择关注的赛事 | 观赛中心 · 六个常用入口 |
| --- | --- |
| ![浅色模式下的首页赛事筛选器](docs/images/filter-zh.webp) | ![观赛中心的比分和六个快捷入口](docs/images/center-zh.webp) |

- **首页赛事**　从主比分按 **↑、←、确认** 打开漏斗。默认全选 24 项，逐项勾选后自动保存。主赛场、更多赛事、同屏和自动导播共用这份选择。完整赛程不受影响。
- **首页布局**　选漏斗左侧的布局图标，切换主赛场、同屏或自动导播。这里也可以固定比赛、调整轮播间隔、开启智能导播。
- **球员档案**　在「中心 → 搜索」输入球员英文名，看历年数据与荣誉。在「球员专注」设定本场目标。比赛旁的星标仅收藏单场比赛。
- **比赛分析**　从详情页顶部星标旁进入比赛中心，回看点球大战、连续得分或五人组表现。NBA「深度分析」还提供真实命中率和估算百回合得分。
- **同步复盘**　把两到四场已完赛的比赛加入「平行比赛日」，按比赛时间同步回看。全选足球比赛时，可查看只计这几场的临时积分。

## 覆盖赛事

| 类别 | 赛事 |
| --- | --- |
| 篮球 | NBA |
| 足球联赛 | 英超、西甲、意甲、德甲、法甲、美职联 |
| 跨国俱乐部赛事 | 欧冠、欧联杯、欧协联、世俱杯 |
| 国内杯赛 | 英格兰足总杯、英格兰联赛杯、西班牙国王杯、意大利杯、德国杯、法国杯 |
| 国家队赛事 | 世界杯、欧洲杯、亚洲杯、美洲杯、欧国联、世预赛欧洲区、欧洲杯预选赛 |

24 项赛事均已接入比分。排行榜、球员履历、伤停和射门坐标的覆盖范围因赛事和赛季而异。[数据来源与计算方法](docs/SOURCES.md)

## 遥控器速查

| 想做什么 | 操作 |
| --- | --- |
| 进入顶部导航 | 从主比分区按上。焦点在底部列表时，先按上回到主比分区。 |
| 切换直播线路 | 播放时按上打开列表，选好线路后按确认。 |
| 看历史赛果 | 「历史」选赛事，向右到周选择器，左右换周，向下选比赛。 |
| 看排行榜 | 「排行」选赛事，向右切换类别，向下浏览，按确认选行。 |
| 进入比赛中心 | 详情页回到第一页，按上进入工具栏，选星标旁的比赛中心。 |
| 自定义单场默认页 | 切到喜欢的页签，在顶部工具栏选择「设为默认」。 |
| 管理关注 | 在「关注」的第一行按上，选择「管理关注」或「赛场动态」。 |
| 关注球队或球员 | 在档案的「概览」按确认，选择「长期关注」。 |
| 暂停自动导播 | 按播放暂停键，或选中画面上的暂停按钮。 |
| 返回或进入设置 | 返回键逐层退出。设置可从顶部齿轮进入。 |

[完整按键指南（英文）](docs/REMOTE.md)

## 常见问题

**为什么有实时比分却没有「看直播」？** 选中进行中的比赛后，停留几秒。电视需要通过 Android System WebView 查找[第三方线路](docs/SOURCES.md#live-video)。如果没有找到当地可用且通过检查的信号，页面只显示比分和数据。

**比分为什么没变？** 应用在前台时，进行中的赛事通常每 15 秒刷新一次。看到「上次更新」或「部分赛事延迟」时，留意时间戳。空白页提示连接失败，可按确认重试。赛场提醒只在前台工作。

**怎么查更早的比赛？** 进入「中心 → 搜索 → 输入名称或比赛日期」，按 `YYYYMMDD` 或 `YYYYMM` 输入日期，再选择赛事。时间以电视所在时区为准。

**排行榜为什么是空的？** 部分赛季尚未发布榜单，可切换类别。「数据暂时不可用」表示请求失败。

**为什么头像显示成球衣？** 图片按需加载。缺图或无法确认球员身份时，会显示占位图。「设置 → 图片缓存 → 清理缓存」会保留个人偏好。[图片来源](docs/MEDIA.md)

**图片会占多少空间？** 队徽、国旗和赛事标志共用 32 MiB，其他图片另用 32 MiB。重启后仍可读取有效的徽标，过期后联网核实是否有更新。[缓存规则](docs/SOURCES.md#local-storage)

**哪些信息会联网传输？** 比分和图片来自外部服务，文字搜索会发往 ESPN。电视会访问 JRS 地址发布页、公开赛程和[信号提供方](docs/SOURCES.md#live-video)，查询直播线路并播放视频。关注、目标、布局和最近浏览记录保存在电视上。无需账号，未集成分析 SDK。[本地存储与缓存](docs/SOURCES.md#local-storage)

还有问题？可以直接[反馈应用故障](https://github.com/zhouzhibo0117/SportDeck/issues/new?template=bug_report.yml)或[纠正比赛数据](https://github.com/zhouzhibo0117/SportDeck/issues/new?template=data.yml)，支持中文。反馈比分时，请附上比赛双方和当地时间。

## 构建

[0.8.1 源码 ZIP](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1-source.zip) · [SHA-256 校验文件](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1-source.zip.sha256)

安装 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0，设置 `ANDROID_HOME`，在仓库根目录运行 Gradle Wrapper。

```sh
./gradlew :app:assembleDebug
```

Windows 使用 `gradlew.bat :app:assembleDebug`。调试包生成在 `app/build/outputs/apk/debug/app-debug.apk`。运行 `./gradlew :core:check` 可测试核心模块。

[SDK 构建脚本](docs/DEVELOPMENT.md#sdk-harness)需要 Python 3.9+ 和 JSON-java 20250107，默认每次使用新的临时签名。[代码结构](docs/DEVELOPMENT.md#code-structure) · [测试与预览](docs/DEVELOPMENT.md#checks)

[参与贡献](CONTRIBUTING.md) · [问题列表](https://github.com/zhouzhibo0117/SportDeck/issues) · [安全反馈](SECURITY.md) · [版本记录](CHANGELOG.md) · [持续集成](https://github.com/zhouzhibo0117/SportDeck/actions/workflows/check.yml)

SportDeck 自有代码采用 [MIT 许可证](LICENSE)。第三方数据、标志、照片和测试样本的权利归原权利人所有。[来源与许可](docs/SOURCES.md#images-and-fixtures)
