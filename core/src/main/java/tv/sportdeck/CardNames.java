package tv.sportdeck;

import static tv.sportdeck.Surface.LEFT;

/** Short scorecard labels never replace a saved name or the full name announced on focus. */
final class CardNames {
  private CardNames() {}

  private static final String[] NICKNAMES =
      ("|Hawks|Celtics|Pelicans|Bulls|Cavaliers|Mavericks|Nuggets|Pistons|Warriors|Rockets|Pacers|Clippers|Lakers|Heat|Bucks|Timberwolves|Nets|Knicks|Magic|76ers|Suns|Trail"
           + " Blazers|Kings|Spurs|Thunder|Jazz|Wizards|Raptors|Grizzlies|Hornets")
          .split("[|]");
  private static final String[] PAST = {
    "Blackhawks",
    "Capitols",
    "Steamrollers",
    "Huskies",
    "Stags",
    "Bombers",
    "Rebels",
    "Falcons",
    "Ironmen",
    "Jets",
    "Olympians",
    "Red Skins",
    "Bobcats",
    "Hornets",
    "Bullets",
    "SuperSonics",
    "Nationals",
    "Warriors",
    "Braves",
    "Rockets",
    "Lakers",
    "Nets",
    "Royals",
    "Kings",
    "Jazz",
    "Grizzlies",
    "Packers",
    "Zephyrs",
    "Pistons"
  };
  private static final String[] OLD = {
    "黑鹰", "国会", "蒸汽压路机", "哈士奇", "雄鹿", "轰炸机", "反叛者", "猎鹰", "铁人", "喷气机", "奥林匹亚", "红皮", "山猫", "黄蜂",
    "子弹", "超音速", "民族", "勇士", "勇敢者", "火箭", "湖人", "篮网", "皇家", "国王", "爵士", "灰熊", "包装工", "西风", "活塞",
    "小牛"
  };

  static String nba(Match.Team t, boolean english) {
    String name = t.name(english);
    String[] current = english ? NICKNAMES : Catalog.NBA_NAMES;
    // Check the name itself. A franchise may have moved or changed its nickname.
    for (int i = 1; i < current.length; i++)
      if (name.endsWith(current[i])
          && (!english
              || name.length() == current[i].length()
              || name.charAt(name.length() - current[i].length() - 1) == ' ')) return current[i];
    for (String n : english ? PAST : OLD) if (name.endsWith(n)) return n;
    return name;
  }

  static String compact(Match.Team team, boolean nba, boolean english) {
    if (nba) return nba(team, english);
    String full = team.name(english);
    if (!english && !full.equals(team.en)) {
      if (full.equals("达根汉姆和雷德布里奇")) return "达根汉姆";
      if (full.equals("圣文森特和格林纳丁斯")) return "圣文森特";
      if (full.equals("特克斯和凯科斯群岛")) return "特克斯和凯科斯";
      return full;
    }
    switch (full) {
      case "Manchester United":
        return "Man United";
      case "Manchester City":
        return "Man City";
      case "Brighton & Hove Albion":
        return "Brighton";
      case "Wolverhampton Wanderers":
        return "Wolves";
      case "Paris Saint-Germain":
        return "PSG";
      case "Tottenham Hotspur":
        return "Tottenham";
      case "West Ham United":
        return "West Ham";
      case "Borussia Mönchengladbach":
        return "M’gladbach";
      default:
        String shortName = team.shortEn;
        return shortName.trim().isEmpty()
                || shortName.equals("null")
                || shortName.length() > full.length()
            ? full
            : shortName;
    }
  }

  static void draw(
      Surface s, Match m, boolean english, boolean large, float x, float y, float room, int color) {
    Match.Team a = m.teamAt(0), b = m.teamAt(1);
    String first = compact(a, m.nba(), english), second = compact(b, m.nba(), english);
    if (first.equalsIgnoreCase(second)) {
      first = a.name(english);
      second = b.name(english);
    }
    int min = large ? 29 : 24, font = large ? 36 : 29;
    if (!m.nba()) {
      first = fit(s, a, first, b, min, room);
      second = fit(s, b, second, a, min, room);
      if (first.equalsIgnoreCase(second)) {
        first = a.name(english);
        second = b.name(english);
      }
    }
    // Both lines use the same type size. Moving the highlight cannot change the line count.
    float widest = Math.max(s.measure(first, font, true), s.measure(second, font, true));
    if (widest > room) font = Math.max(min, (int) (font * room / widest));
    TextFit.fixed(s, first, x, y, room, font, LEFT, color);
    TextFit.fixed(s, second, x, y + (large ? 91 : 68), room, font, LEFT, color);
  }

  private static String fit(
      Surface s, Match.Team team, String text, Match.Team other, int min, float room) {
    if (s.measure(text, min, true) <= room
        || team.abbr.equalsIgnoreCase(other.abbr)
        || team.abbr.length() < 2
        || team.abbr.length() > 5
        || !text.equals(team.shortEn) && !text.equals(team.en)) return text;
    return team.abbr;
  }
}
