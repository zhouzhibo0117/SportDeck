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
    if (t.id.indexOf('+') >= 0) return name;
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
      case "Liverpool":
        return "Liverpool";
      case "Paris Saint Germain":
        return "PSG";
      case "Athletic Club":
        return "Athletic";
      case "Borussia Dortmund":
        return "Dortmund";
      case "Bayern Munich":
        return "Bayern";
      case "Real Madrid":
        return "Real Madrid";
      case "Internazionale":
        return "Inter";
      case "Crystal Palace":
        return "Palace";
      case "Newcastle United":
        return "Newcastle";
      case "Nottingham Forest":
        return "Nottm Forest";
      case "Queens Park Rangers":
        return "QPR";
      case "Sheffield Wednesday":
        return "Sheff Wed";
      case "Sheffield United":
        return "Sheff United";
      case "West Bromwich Albion":
        return "West Brom";
      case "Atlético Madrid":
      case "Atletico Madrid":
        return "Atlético";
      case "Bayer 04 Leverkusen":
        return "Leverkusen";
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
        // A provider may send initials, the name, or the full text for one club
        // depending on the endpoint. Only reviewed forms are used as nicknames.
        return full;
    }
  }

  static void draw(
      Surface s, Match m, boolean english, boolean large, float x, float y, float room, int color) {
    draw(s, m, english, large, x, y, room, color, false);
  }

  static void draw(
      Surface s,
      Match m,
      boolean english,
      boolean large,
      float x,
      float y,
      float room,
      int color,
      boolean zoom) {
    Match.Team a = m.teamAt(0), b = m.teamAt(1);
    String first = compact(a, m.nba(), english), second = compact(b, m.nba(), english);
    if (Subject.fold(first).equals(Subject.fold(second))) {
      first = a.name(english);
      second = b.name(english);
    }
    int min = large ? 29 : 24, font = large ? 36 : 29;
    if (zoom) {
      min += 1;
      font += 3;
    }
    if (!m.nba()) {
      first = fit(s, a, first, b, min, font, room, english);
      second = fit(s, b, second, a, min, font, room, english);
      if (Subject.fold(first).equals(Subject.fold(second))) {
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
      Surface s,
      Match.Team team,
      String text,
      Match.Team other,
      int min,
      int font,
      float room,
      boolean english) {
    if (!english && !team.name(false).equals(team.en)) return text;
    if (text.equals("Palace")
        && team.en.equals("Crystal Palace")
        && s.measure(team.en, font, true) <= room) return team.en;
    // Apply the same width rule to reviewed short forms and provider labels on both sides.
    if (s.measure(text, min, true) <= room
        || team.abbr.equalsIgnoreCase(other.abbr)
        || team.abbr.length() < 2
        || team.abbr.length() > 5
        || s.measure(team.abbr, min, true) > room) return text;
    return team.abbr;
  }
}
