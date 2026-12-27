package tv.sportdeck;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Keep raw keys for grouping. Localize text only when rendering a page or row.
final class StandingLanguage {
  private StandingLanguage() {}

  private static final Pattern GROUP = Pattern.compile("(?i)^(?:(.+?) *- *)?group +([A-Z0-9]+)$");

  static String group(String raw, boolean en) {
    String g = TextFit.clean(raw).trim();
    if (g.startsWith("archive.")) return LeaderHistory.title(g, en);
    Matcher m = GROUP.matcher(g);
    if (m.matches()) {
      String prefix = m.group(1), id = m.group(2).toUpperCase(Locale.ROOT);
      String name = en ? "Group " + id : id + " 组";
      if (prefix == null) return name;
      if (prefix.equalsIgnoreCase("Second Round"))
        return (en ? "Second round · " : "第二阶段 · ") + name;
      if (prefix.toUpperCase(Locale.ROOT).startsWith("LEAGUE "))
        return (en ? "League " + prefix.substring(7) + " · " : prefix.substring(7) + " 级 · ")
            + name;
      return name;
    }
    switch (g.toLowerCase(Locale.ROOT)) {
      case "central division":
        return en ? "Central Division" : "中部";
      case "eastern conference":
      case "eastern conference table":
        return en ? "Eastern Conference" : "东部";
      case "western conference":
      case "western conference table":
        return en ? "Western Conference" : "西部";
      case "league phase":
        return en ? "League Phase" : "联赛阶段";
      case "regular season":
        return en ? "Regular season" : "常规赛";
      case "final stage":
        return en ? "Final Stage" : "决赛阶段";
      default:
        return g;
    }
  }

  static String note(String raw, boolean en, String zone) {
    String text = TextFit.clean(raw).trim();
    if (text.isEmpty()) return zone;
    if (en) return text;
    String key = text.toLowerCase(Locale.ROOT).replace("play-off", "playoff");
    if (key.matches("-?[0-9]+ points? deduction"))
      return "扣除 " + key.substring(key.startsWith("-") ? 1 : 0, key.indexOf(' ')) + " 分";
    switch (key) {
      case "uefa champions league":
        return "欧冠席位";
      case "source order":
        return "按公布顺序";

      case "relegation":
        return "降级";
      case "champions league":
        return "欧冠席位";
      case "qualifies for round of 16":
        return "晋级十六强";
      case "promotion":
        return "升级";
      case "europa league":
        return "欧联杯席位";
      case "eliminated":
        return "出局";
      case "champions league qualifying":
        return "欧冠资格赛";
      case "uefa cup":
        return "欧洲联盟杯席位";
      case "knockout phase playoffs - seeded":
        return "淘汰赛附加赛 · 种子队";
      case "knockout phase playoffs - unseeded":
        return "淘汰赛附加赛 · 非种子队";
      case "europa league qualifying":
        return "欧联杯资格赛";
      case "qualifies for mls cup playoffs - round one best-of-3 series":
        return "美职联季后赛首轮 · 三场两胜制";
      case "advance to round of 16":
        return "晋级十六强";
      case "advance to the round of 16":
        return "晋级十六强";
      case "qualifies for round of 32":
        return "晋级三十二强";
      case "qualifies for world cup":
        return "晋级世界杯正赛";
      case "qualifies for finals":
        return "晋级决赛阶段";
      case "relegated":
        return "已降级";
      case "qualifies for us open cup":
        return "晋级美国公开杯";
      case "promotion playoffs":
        return "升级附加赛";
      case "promotion via playoffs":
        return "通过附加赛升级";
      case "qualifies for knockout round playoffs":
        return "晋级淘汰赛附加赛";
      case "drops to europa conference league knockout round playoffs":
        return "转入欧协联淘汰赛附加赛";
      case "qualifies for mls cup playoffs round one":
        return "晋级美职联季后赛首轮";
      case "advance to round of 32":
        return "晋级三十二强";
      case "advance to quarter-finals":
        return "晋级八强";
      case "europa league knockout round playoffs":
        return "欧联杯淘汰赛附加赛";
      case "qualifies for quarterfinals":
        return "晋级八强";
      case "qualifies for world cup playoffs":
        return "晋级世预赛附加赛";
      case "europa conference league qualifying":
        return "欧协联资格赛";
      case "playoff for world cup qualification in november 2013 for eight best":
        return "成绩最好的八支小组第二参加 2013 年 11 月世预赛附加赛";
      case "four best 3rd placed nations qualify for round of 16":
        return "成绩最好的四支小组第三晋级十六强";
      case "qualifies for mls cup playoffs - wild card matches":
        return "晋级美职联季后赛外卡赛";
      case "relegation via playoff":
        return "附加赛失利降级";
      case "relegation playoff":
        return "保级附加赛";
      case "conference league qualifying":
        return "欧协联资格赛";
      case "best 8 advance":
        return "前八名晋级";
      case "qualifies for mls playoffs":
        return "晋级美职联季后赛";
      case "playoff for world cup qualification in november 2009 for eight best":
        return "成绩最好的八支小组第二参加 2009 年 11 月世预赛附加赛";
      case "minimum playoff":
        return "至少获得附加赛资格";
      case "promotion playoff":
        return "升级附加赛";
      case "qualifies for europa league round of 32":
        return "晋级欧联杯三十二强";
      case "drops into europa league":
        return "转入欧联杯";
      case "qualifies":
        return "晋级";
      case "qualifies for mls cup playoffs":
        return "晋级美职联季后赛";
      case "four best third-placed teams qualify for round of 16":
        return "成绩最好的四支小组第三晋级十六强";
      case "qualifies for mls cup playoffs in both conferences":
        return "东西部均晋级美职联季后赛";
      case "qualifies for conference playoffs":
        return "晋级分区季后赛";
      case "first round conference playoff home tie":
        return "分区季后赛首轮享有主场优势";
      case "qualifies for mls cup playoffs conference semifinals":
        return "晋级美职联分区半决赛";
      case "promotion to league c":
        return "升入 C 级";
      case "relegation via playoffs":
        return "附加赛失利降级";
      case "relegated to league b":
        return "降入 B 级";
      case "two best third-placed teams advance":
        return "成绩最好的两支小组第三晋级";
      case "a, b: relegation; c: relegation or playoffs":
        return "A、B 级降级 · C 级降级或参加附加赛";
      case "a: qualifies for qfs; b-d: promotion playoffs":
        return "A 级晋级八强 · B 至 D 级参加升级附加赛";
      case "a: qualifies for qfs; b-d: promotion":
        return "A 级晋级八强 · B 至 D 级升级";
      case "a, b: relegation playoffs":
        return "A、B 级参加保级附加赛";
      case "relegation playoffs":
        return "保级附加赛";
      case "qualifies for mls cup playoffs (western); qualifies for play-in round (eastern)":
        return "西部晋级季后赛 · 东部参加附加赛";
      case "qualifies for play-in round (eastern only)":
        return "东部参加附加赛";
      case "first round bye / home ties throughout conference playoffs":
        return "首轮轮空 · 分区季后赛全程享有主场优势";
      case "a: qualifies for finals; c-d: promotion":
        return "A 级晋级决赛阶段 · C、D 级升级";
      case "club dissolved":
        return "俱乐部已解散";
      case "a: qualifies for finals; b-d: promotion":
        return "A 级晋级决赛阶段 · B 至 D 级升级";
      case "a-c: relegation":
        return "A 至 C 级降级";
      case "relegated after playoff":
        return "附加赛失利降级";
      case "relegation and qualification for europa league group stage":
        return "降级并获得欧联杯小组赛资格";
      case "europa league playoffs":
        return "欧联杯附加赛";
      case "europa conference league":
        return "欧协联席位";
      case "relegated via playoff":
        return "附加赛失利降级";
      case "conference league playoff round":
        return "欧协联附加赛";
      default:
        return zone;
    }
  }
}
