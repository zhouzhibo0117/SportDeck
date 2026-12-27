package tv.sportdeck;

import java.util.Locale;

/** Normalize feed stage identifiers without deriving a winner from the date or row order. */
final class RoundName {
  private RoundName() {}

  static String label(String stage, boolean en) {
    if (stage == null || stage.isEmpty()) return null;
    String side = "";
    if (stage.startsWith("group-stage-")) return en ? "Group stage" : "小组赛";
    if (stage.matches("league-[a-d]"))
      return (en ? "League " : "联赛 ") + stage.substring(7).toUpperCase(Locale.US);
    if (stage.startsWith("east-") || stage.startsWith("west-")) {
      side = stage.startsWith("east-") ? (en ? "East " : "东部") : (en ? "West " : "西部");
      stage = stage.substring(5);
    }
    switch (stage) {
      case "post-season":
        return side + (en ? "Playoffs" : "季后赛");
      case "play-in":
        return side + (en ? "Play-in" : "附加赛");
      case "play-in-final":
        return side + (en ? "8th seed" : "八号种子战");
      case "round-1":
      case "first-round":
        return side + (en ? "First Round" : "首轮");
      case "round-2":
      case "second-round":
        return en ? "Second round" : "第二轮";
      case "round-3":
      case "third-round":
        return en ? "Third round" : "第三轮";
      case "round-4":
      case "fourth-round":
        return en ? "Fourth round" : "第四轮";
      case "round-5":
      case "fifth-round":
        return en ? "Fifth round" : "第五轮";
      case "round-8":
      case "eighth-round":
        return en ? "Eighth round" : "第八轮";
      case "round-7":
      case "seventh-round":
        return en ? "Seventh round" : "第七轮";
      case "qualifying-first-round":
        return en ? "Qualifying 1" : "资格赛第一轮";
      case "qualifying-second-round":
        return en ? "Qualifying 2" : "资格赛第二轮";
      case "qualifying-third-round":
        return en ? "Qualifying 3" : "资格赛第三轮";
      case "preliminary-final":
        return en ? "Preliminary final" : "预赛决赛";
      case "playoff":
      case "playoffs":
        return en ? "Play-offs" : "附加赛";
      case "round-6":
      case "sixth-round":
        return en ? "Sixth round" : "第六轮";
      case "preliminary-round":
        return en ? "Preliminary" : "预赛";
      case "qualifying-round":
        return en ? "Qualifying" : "资格赛";
      case "qualifying-play-in":
        return en ? "Play-in" : "资格附加赛";
      case "quarterfinals":
      case "quarter-finals":
        return en ? "Quarter-finals" : "四分之一决赛";
      case "semifinals":
      case "semi-finals":
        return side + (en ? (side.isEmpty() ? "Semi-finals" : "Semifinals") : "半决赛");
      case "final":
      case "finals":
        return side + (en ? (side.isEmpty() ? "Final" : "Finals") : "决赛");
      case "nba-finals":
        return en ? "NBA Finals" : "总决赛";
      case "mls-cup":
        return en ? "MLS Cup" : "美职联总决赛";
      case "3rd-place-match":
      case "third-place-match":
      case "third-place":
        return en ? "Third place" : "季军赛";
      case "fifth-place":
        return en ? "Fifth place" : "第五名争夺战";
      case "playoff-semifinals":
      case "playoff---semifinals":
        return en ? "Play-off semis" : "附加赛半决赛";
      case "playoff-finals":
      case "playoff---final":
        return en ? "Play-off finals" : "附加赛决赛";
      case "relegation-playoffs":
        return en ? "Relegation" : "升降级附加赛";
      case "league-phase":
        return en ? "League phase" : "联赛阶段";
      case "group-stage":
        return en ? "Group stage" : "小组赛";
      case "final-group":
        return en ? "Final group" : "决赛小组赛";
      case "second-group-stage":
        return en ? "Second group stage" : "第二阶段小组赛";
      case "conference-playoffs---playoffs":
        return en ? "Playoffs" : "季后赛";
      case "conference-playoffs---round-one":
        return en ? "First round" : "首轮";
      case "conference-playoffs---semifinals":
        return en ? "Conference semis" : "分区半决赛";
      case "conference-playoffs---final":
        return en ? "Conference finals" : "分区决赛";
      case "regular-season":
        return en ? "Regular season" : "常规赛";
      case "knockout-round-playoffs":
      case "knockout-round-play-offs":
        return en ? "Knockout play-offs" : "淘汰赛附加赛";
      case "round-of-16":
        return en ? "Round of 16" : "十六强";
      case "round-of-32":
        return en ? "Round of 32" : "三十二强";
      default:
        if (stage.matches("round-of-[1-9][0-9]{0,2}"))
          return en ? "Round of " + stage.substring(9) : stage.substring(9) + " 强";
        if (stage.startsWith("eastern-conference-playoffs---")
            || stage.startsWith("western-conference-playoffs---")) {
          String part = stage.substring(stage.lastIndexOf("---") + 3);
          String prefix = stage.startsWith("east") ? (en ? "East " : "东部") : (en ? "West " : "西部");
          if (part.equals("round-one")) return prefix + (en ? "First round" : "首轮");
          if (part.equals("wild-card")) return prefix + (en ? "Wild card" : "外卡赛");
          String round = label(part, en);
          return round == null ? null : prefix + round;
        }
        return null;
    }
  }

  static String name(String stage, boolean en) {
    String label = label(stage, en);
    if (label != null) return label;
    return en ? "Knockout round" : "淘汰赛";
  }
}
