package tv.sportdeck;

/** Season honours have their own taxonomy. A team title never confers a player award. */
enum AwardType {
  TITLE(0, "冠军", "Champions"),
  MVP(1, "常规赛 MVP", "Most Valuable Player"),
  FMVP(1, "总决赛 MVP", "Finals MVP"),
  BEST(1, "最佳球员", "Player of the Season"),
  BALL(1, "金球奖", "Golden Ball"),
  DEF(1, "最佳防守球员", "Defensive Player of the Year"),
  ROY(1, "最佳新秀", "Rookie of the Year"),
  SIX(1, "最佳第六人", "Sixth Man of the Year"),
  MIP(1, "进步最快球员", "Most Improved Player"),
  CLUTCH(1, "年度最佳关键球员", "Clutch Player of the Year"),
  COACH(1, "最佳教练", "Coach of the Year"),
  EXEC(1, "年度最佳高管", "Executive of the Year"),
  BOOT(1, "金靴奖", "Golden Boot"),
  SCORER(1, "最佳射手", "Top Scorer"),
  HARD(1, "艾伦·哈达克奖 · 决赛最佳球员", "Alan Hardaker Trophy"),
  KEEPER(1, "最佳门将", "Goalkeeper of the Year"),
  MIDFIELD(1, "最佳中场", "Best Midfielder"),
  STRIKER(1, "最佳前锋", "Best Forward"),
  FINALS(1, "决赛阶段最佳球员", "Player of the Finals"),
  SILVER(1, "银球奖", "Silver Ball"),
  BRONZE(1, "铜球奖", "Bronze Ball"),
  NEWCOMER(1, "最佳新援", "Newcomer of the Year"),
  GLOVE(1, "金手套奖", "Golden Glove"),
  PLAY(1, "助攻王", "Playmaker"),
  PICHICHI(1, "皮奇奇奖", "Pichichi Trophy"),
  YOUNG(1, "最佳年轻球员", "Young Player"),
  BREAKOUT(1, "最佳突破球员", "Revelation of the Season"),
  EAST(1, "东部决赛 MVP", "Eastern Conference Finals MVP"),
  WEST(1, "西部决赛 MVP", "Western Conference Finals MVP"),
  STAR(1, "全明星赛 MVP", "All-Star Game MVP"),
  CUP(1, "NBA 杯 MVP", "NBA Cup MVP"),
  XI(2, "最佳阵容", "Team of the Season"),
  ALL1(2, "最佳阵容 · 一阵", "All-NBA First Team"),
  ALL2(2, "最佳阵容 · 二阵", "All-NBA Second Team"),
  ALL3(2, "最佳阵容 · 三阵", "All-NBA Third Team"),
  STOP1(2, "最佳防守阵容 · 一阵", "All-Defensive First Team"),
  STOP2(2, "最佳防守阵容 · 二阵", "All-Defensive Second Team"),
  ROOK1(2, "最佳新秀阵容 · 一阵", "All-Rookie First Team"),
  ROOK2(2, "最佳新秀阵容 · 二阵", "All-Rookie Second Team"),
  CUPTEAM(2, "NBA 杯最佳阵容", "NBA Cup All-Tournament Team"),
  HUSTLE(3, "最佳拼搏奖", "Hustle Award"),
  MATE(3, "最佳队友", "Teammate of the Year"),
  SPORT(3, "体育道德奖", "Sportsmanship Award"),
  JWK(3, "肯尼迪公民奖", "J. Walter Kennedy Citizenship Award"),
  SOCIAL(3, "社会正义奖", "Social Justice Champion");

  final int group;
  private final String zh, en;

  AwardType(int group, String zh, String en) {
    this.group = group;
    this.zh = zh;
    this.en = en;
  }

  String label(Deck d) {
    return text(d.english, d.browse.league);
  }

  String text(boolean english, League l) {
    if (l == null || l.basketball()) return text(english);
    switch (this) {
      case DEF:
        return english ? (l == League.MLS ? "Defender of the Year" : "Best Defender") : "最佳后卫";
      case COACH:
        return english ? "Manager of the Season" : "赛季最佳主教练";
      case BEST:
        if (l == League.MLS) return english ? "MLS MVP" : "美职联最有价值球员";
        if (l.nationalTeams()) return english ? "Player of the Tournament" : "赛事最佳球员";
        break;
      case YOUNG:
        if (l.nationalTeams()) return english ? "Young Player of the Tournament" : "赛事最佳年轻球员";
        return english ? "Young Player of the Season" : "赛季最佳年轻球员";
      case PLAY:
        return english ? "Playmaker of the Season" : "赛季助攻王";
      case KEEPER:
        if (l != League.MLS) return english ? "Best Goalkeeper" : "最佳门将";
        break;
      default:
        break;
    }
    return text(english);
  }

  String text(boolean english) {
    return english ? en : zh;
  }

  static final AwardType[] TYPES = values();
}
