package tv.sportdeck;

import static tv.sportdeck.League.*;

import java.util.*;

/**
 * Selected ESPN finals and turning points. Scoreboard keys link to the regular detail service.
 * The two featured player lines come from that game's summary, joined on the team ID, never
 * from the current roster. Building this index neither fetches artwork nor publishes live scores.
 */
final class Classics {
  static final class Entry {
    final Match game;
    final Subject[] cards = new Subject[4];
    final String zh, en;

    Entry(Match game, Match.Player home, Match.Player away, String zh, String en) {
      this.game = game;
      this.zh = zh;
      this.en = en;
      for (int slot = 0; slot < 2; slot++) {
        Match.Team team = game.teamAt(slot);
        Match.Player player = game.sideAt(slot) == 0 ? home : away;
        cards[slot == 0 ? 0 : 3] = new Subject(game.league, team, null);
        cards[slot + 1] = new Subject(game.league, team, player);
      }
    }

    String headline(boolean english) {
      return english ? en : zh;
    }

    /** Prefer a shared player even across a transfer, then a shared team. */
    Subject connection(Entry other) {
      if (other == this || game.nba() != other.game.nba()) return null;
      Subject shared = null;
      for (Subject item : cards)
        for (Subject candidate : other.cards)
          if (item.key.equals(candidate.key)) {
            if (item.player != null) return item;
            shared = item;
          }
      return shared;
    }
  }

  final List<Entry> entries = new ArrayList<>();
  private final Catalog names;
  private static final String ART = "https://a.espncdn.com/i/";

  // Football uses shots and shots on target. NBA uses assists and made three-pointers.
  private Match.Team team(League league, int team, String code, String name, int color, int score,
      int pens, String periods, int first, int second) {
    boolean nba = league.basketball();
    String id = Integer.toString(team);
    String key = league.sport() + "." + id;
    String path = league.nationalTeams() ? "countries" : league.sport();
    String file = nba || league.nationalTeams() ? code.toLowerCase(Locale.US) : id;
    String logo = ART + "teamlogos/" + path + "/500/" + file + ".png";
    Map<String, String> stats = new HashMap<>();
    stats.put(nba ? "assists" : "totalShots", Integer.toString(first));
    stats.put(nba ? "threePointFieldGoalsMade" : "shotsOnTarget", Integer.toString(second));
    return new Match.Team(
        id, name, names == null ? name : names.get(key, 1, name), name, code, logo, "", color,
        score, pens, nba ? Arrays.asList(periods.split(",")) : Collections.emptyList(), stats);
  }

  // PTS / REB / AST or goals / assists / shots, in SummaryParser's column order.
  private Match.Player player(League league, int player, String name, int a, int b, int c) {
    String[] stats = {Integer.toString(a), Integer.toString(b), Integer.toString(c)};
    String id = Integer.toString(player);
    return names == null
        ? new Match.Player(id, name, name, "", "", "", stats)
        : names.player(league, id, name, name, "", "", "", stats);
  }

  private void add(League l, String id, String date, String venue, int period,
      String zh, String en, GameInfo info, Match.Team home, Match.Player h,
      Match.Team away, Match.Player a) {
    String phase = l.basketball() ? "STATUS_FINAL"
        : period == 5 ? "STATUS_FINAL_PEN" : period == 4 ? "STATUS_FINAL_AET" : "STATUS_FULL_TIME";
    int code = l == WORLD ? 4 : l == EURO ? 74 : l == CHAMPIONS ? 2 : l == LIGA ? 15 : 23;
    String logo = ART + (l.basketball() ? "teamlogos/leagues/500/nba.png"
        : "leaguelogos/soccer/500/" + code + ".png");
    Match m = new Match(l, id, Dates.parse(date), Match.State.FINAL, phase, "", period,
        home, away, venue, "", logo, logo.replace("/500/", "/500-dark/"), info);
    entries.add(new Entry(m, h, a, zh, en));
  }

  Classics(Catalog names) {
    this.names = names;
    add(WORLD, "633850", "2022-12-18T15:00Z", "Lusail Stadium", 5,
        "帽子戏法，点球决胜", "A hat trick and a shootout",
        new GameInfo(2022, "final", 0, -1, -1, "202", ""),
        team(WORLD, 202, "ARG", "Argentina", 0xff74acdf, 3, 4, "", 20, 10),
        player(WORLD, 45843, "Lionel Messi", 2, 0, 5),
        team(WORLD, 478, "FRA", "France", 0xff000080, 3, 2, "", 10, 5),
        player(WORLD, 231388, "Kylian Mbappé", 3, 0, 6));
    add(WORLD, "498139", "2018-07-15T15:00Z", "Luzhniki Stadium", 2,
        "六球决赛，法国捧杯", "Six goals in Moscow",
        new GameInfo(2018, "final", 0, -1, -1, "478", ""),
        team(WORLD, 478, "FRA", "France", 0xff000080, 4, -1, "", 8, 6),
        player(WORLD, 231388, "Kylian Mbappé", 1, 0, 2),
        team(WORLD, 477, "CRO", "Croatia", 0xffff0000, 2, -1, "", 15, 3),
        player(WORLD, 103485, "Ivan Perisic", 1, 0, 2));
    add(WORLD, "633843", "2022-12-09T15:00Z", "Education City Stadium", 5,
        "第 117 分钟追平巴西", "Level in the 117th",
        new GameInfo(2022, "quarterfinals", 0, -1, -1, "477", ""),
        team(WORLD, 477, "CRO", "Croatia", 0xffff0000, 1, 4, "", 9, 1),
        player(WORLD, 182097, "Bruno Petkovic", 1, 0, 1),
        team(WORLD, 205, "BRA", "Brazil", 0xfffee000, 1, 2, "", 21, 11),
        player(WORLD, 132948, "Neymar", 1, 0, 5));
    add(WORLD, "383242", "2014-07-08T20:00Z", "Estadio Mineirão", 2,
        "半小时连进五球", "Five goals in 29 minutes",
        new GameInfo(2014, "semifinals", 0, -1, -1, "481", ""),
        team(WORLD, 205, "BRA", "Brazil", 0xfffee000, 1, -1, "", 18, 13),
        player(WORLD, 173667, "Oscar", 1, 0, 4),
        team(WORLD, 481, "GER", "Germany", 0xffFFFFFF, 7, -1, "", 14, 12),
        player(WORLD, 103173, "Toni Kroos", 2, 1, 3));
    add(WORLD, "498199", "2018-06-15T18:00Z", "Fisht Olympic Stadium", 2,
        "第 88 分钟，帽子戏法", "A hat trick in the 88th",
        new GameInfo(2018, "group-stage", 0, -1, -1, "", ""),
        team(WORLD, 482, "POR", "Portugal", 0xffda291c, 3, -1, "", 8, 3),
        player(WORLD, 22774, "Cristiano Ronaldo", 3, 0, 4),
        team(WORLD, 164, "ESP", "Spain", 0xffc60b1e, 3, -1, "", 12, 5),
        player(WORLD, 95410, "Diego Costa", 2, 0, 3));
    add(WORLD, "633844", "2022-12-09T19:00Z", "Lusail Stadium", 5,
        "补时第 11 分钟扳平", "Level in the 101st minute",
        new GameInfo(2022, "quarterfinals", 0, -1, -1, "202", ""),
        team(WORLD, 449, "NED", "Netherlands", 0xfffb5d00, 2, 3, "", 6, 2),
        player(WORLD, 177042, "Wout Weghorst", 2, 0, 2),
        team(WORLD, 202, "ARG", "Argentina", 0xff74acdf, 2, 4, "", 14, 5),
        player(WORLD, 45843, "Lionel Messi", 1, 1, 6));
    add(CHAMPIONS, "733620", "2025-05-31T19:00Z", "Allianz Arena", 2,
        "决赛五球，巴黎大胜", "Five goals in the final",
        new GameInfo(2024, "final", 0, -1, -1, "160", ""),
        team(CHAMPIONS, 160, "PSG", "Paris Saint-Germain", 0xff011F68, 5, -1, "", 23, 8),
        player(CHAMPIONS, 336388, "Désiré Doué", 2, 1, 4),
        team(CHAMPIONS, 110, "INT", "Internazionale", 0xff00239c, 0, -1, "", 8, 2),
        player(CHAMPIONS, 204441, "Nicolò Barella", 0, 0, 2));
    add(CHAMPIONS, "469090", "2017-03-08T19:45Z", "Spotify Camp Nou", 2,
        "第 88 分钟起连进三球", "Three goals from the 88th",
        new GameInfo(2016, "round-of-16", 2, 6, 5, "83", ""),
        team(CHAMPIONS, 83, "BAR", "Barcelona", 0xff990000, 6, -1, "", 20, 10),
        player(CHAMPIONS, 132948, "Neymar", 2, 1, 6),
        team(CHAMPIONS, 160, "PSG", "Paris Saint-Germain", 0xff011F68, 1, -1, "", 8, 3),
        player(CHAMPIONS, 95469, "Edinson Cavani", 1, 0, 5));
    add(CHAMPIONS, "538699", "2019-05-07T19:00Z", "Anfield", 2,
        "安菲尔德的四球逆转", "The Anfield comeback",
        new GameInfo(2018, "semifinals", 2, 4, 3, "364", ""),
        team(CHAMPIONS, 364, "LIV", "Liverpool", 0xffd11317, 4, -1, "", 13, 7),
        player(CHAMPIONS, 182033, "Divock Origi", 2, 0, 2),
        team(CHAMPIONS, 83, "BAR", "Barcelona", 0xff990000, 0, -1, "", 8, 5),
        player(CHAMPIONS, 45843, "Lionel Messi", 0, 0, 5));
    add(CHAMPIONS, "573704", "2020-08-14T19:00Z", "Estádio da Luz", 2,
        "里斯本的十球之夜", "Ten goals in Lisbon",
        new GameInfo(2019, "quarterfinals", 0, -1, -1, "132", ""),
        team(CHAMPIONS, 83, "BAR", "Barcelona", 0xff990000, 2, -1, "", 7, 5),
        player(CHAMPIONS, 45843, "Lionel Messi", 0, 0, 3),
        team(CHAMPIONS, 132, "MUN", "Bayern Munich", 0xffdc052d, 8, -1, "", 26, 14),
        player(CHAMPIONS, 190161, "Joshua Kimmich", 1, 1, 1));
    add(CHAMPIONS, "634249", "2022-05-04T19:00Z", "Estadio Bernabéu", 4,
        "90 分钟后的逆转", "A comeback at the death",
        new GameInfo(2021, "semifinals", 2, 6, 5, "86", ""),
        team(CHAMPIONS, 86, "RMA", "Real Madrid", 0xffffffff, 3, -1, "", 14, 5),
        player(CHAMPIONS, 267804, "Rodrygo", 2, 0, 3),
        team(CHAMPIONS, 382, "MNC", "Manchester City", 0xff99c5ea, 1, -1, "", 15, 10),
        player(CHAMPIONS, 199833, "Bernardo Silva", 0, 1, 1));
    add(CHAMPIONS, "702057", "2024-05-08T19:00Z", "Estadio Bernabéu", 2,
        "第 88 分钟起连进两球", "Two late goals in Madrid",
        new GameInfo(2023, "semifinals", 2, 4, 3, "86", ""),
        team(CHAMPIONS, 86, "RMA", "Real Madrid", 0xffffffff, 2, -1, "", 19, 7),
        player(CHAMPIONS, 134939, "Joselu", 2, 0, 2),
        team(CHAMPIONS, 132, "MUN", "Bayern Munich", 0xffdc052d, 1, -1, "", 8, 5),
        player(CHAMPIONS, 236721, "Alphonso Davies", 1, 0, 2));
    add(CHAMPIONS, "392450", "2014-05-24T18:45Z", "Estádio da Luz", 4,
        "补时扳平，加时三球", "Three goals in extra time",
        new GameInfo(2013, "final", 0, -1, -1, "86", ""),
        team(CHAMPIONS, 86, "RMA", "Real Madrid", 0xffffffff, 4, -1, "", 20, 9),
        player(CHAMPIONS, 22774, "Cristiano Ronaldo", 1, 1, 9),
        team(CHAMPIONS, 1068, "ATM", "Atlético Madrid", 0xffca3624, 1, -1, "", 11, 4),
        player(CHAMPIONS, 104564, "Diego Godín", 1, 0, 3));
    add(CHAMPIONS, "733619", "2025-05-06T19:00Z", "Stadio Giuseppe Meazza", 4,
        "两回合十三球", "Thirteen goals over two legs",
        new GameInfo(2024, "semifinals", 2, 7, 6, "110", ""),
        team(CHAMPIONS, 110, "INT", "Internazionale", 0xff00239c, 4, -1, "", 13, 7),
        player(CHAMPIONS, 219713, "Lautaro Martínez", 1, 0, 1),
        team(CHAMPIONS, 83, "BAR", "Barcelona", 0xff990000, 3, -1, "", 22, 10),
        player(CHAMPIONS, 231050, "Raphinha", 1, 0, 2));
    add(EURO, "703945", "2024-07-14T19:00Z", "Olympiastadion Berlin", 2,
        "第 86 分钟锁定冠军", "The 86th-minute winner",
        new GameInfo(2024, "final", 0, -1, -1, "164", ""),
        team(EURO, 164, "ESP", "Spain", 0xffc60b1e, 2, -1, "", 16, 6),
        player(EURO, 312146, "Nico Williams", 1, 0, 4),
        team(EURO, 448, "ENG", "England", 0xffFFFFFF, 1, -1, "", 9, 4),
        player(EURO, 296395, "Cole Palmer", 1, 0, 1));
    add(EURO, "560294", "2021-07-11T19:00Z", "Wembley Stadium", 5,
        "温布利的点球决战", "Shootout at Wembley",
        new GameInfo(2020, "final", 0, -1, -1, "162", ""),
        team(EURO, 162, "ITA", "Italy", 0xff103cd6, 1, 3, "", 20, 6),
        player(EURO, 74413, "Leonardo Bonucci", 1, 0, 2),
        team(EURO, 448, "ENG", "England", 0xffFFFFFF, 1, 2, "", 6, 1),
        player(EURO, 167127, "Luke Shaw", 1, 0, 2));
    add(LIGA, "458756", "2017-04-23T18:45Z", "Estadio Bernabéu", 2,
        "国家德比，补时绝杀", "A stoppage-time Clásico",
        new GameInfo(2016, "regular-season", 0, -1, -1, "83", ""),
        team(LIGA, 86, "RMA", "Real Madrid", 0xffffffff, 2, -1, "", 22, 14),
        player(LIGA, 22774, "Cristiano Ronaldo", 0, 0, 8),
        team(LIGA, 83, "BAR", "Barcelona", 0xff990000, 3, -1, "", 16, 9),
        player(LIGA, 45843, "Lionel Messi", 2, 0, 6));
    add(PREMIER, "318011", "2012-05-13T14:00Z", "Etihad Stadium", 2,
        "补时两球逆转夺冠", "Two in stoppage time",
        new GameInfo(2011, "regular-season", 0, -1, -1, "382", ""),
        team(PREMIER, 382, "MNC", "Manchester City", 0xff99c5ea, 3, -1, "", 44, 15),
        player(PREMIER, 44927, "Sergio Agüero", 1, 0, 7),
        team(PREMIER, 334, "QPR", "Queens Park Rangers", 0xff0000d4, 2, -1, "", 3, 3),
        player(PREMIER, 9282, "Djibril Cissé", 1, 0, 2));
    add(NBA, "400878160", "2016-06-20T00:00Z", "Oracle Arena", 4,
        "抢七之夜，三双夺冠", "A Game 7 triple-double",
        new GameInfo(2016, "nba-finals", 0, 3, 4, "5", ""),
        team(NBA, 9, "GS", "Golden State Warriors", 0xff00275D, 89, -1, "22,27,27,13", 22, 15),
        player(NBA, 3975, "Stephen Curry", 17, 5, 2),
        team(NBA, 5, "CLE", "Cleveland Cavaliers", 0xff061642, 93, -1, "23,19,33,18", 17, 6),
        player(NBA, 1966, "LeBron James", 27, 11, 11));
    add(NBA, "400467338", "2013-06-19T01:00Z", "Kaseya Center", 5,
        "总决赛第六场加时鏖战", "Overtime in Game 6",
        new GameInfo(2013, "nba-finals", 0, 3, 3, "", ""),
        team(NBA, 14, "MIA", "Miami Heat", 0xff000000, 103, -1, "27,17,21,30,8", 23, 11),
        player(NBA, 1966, "LeBron James", 32, 10, 11),
        team(NBA, 24, "SA", "San Antonio Spurs", 0xff000000, 100, -1, "25,25,25,20,5", 13, 5),
        player(NBA, 215, "Tim Duncan", 30, 17, 0));
    add(NBA, "401134820", "2019-06-14T01:00Z", "Oracle Arena", 4,
        "多伦多客场捧杯", "Toronto wins on the road",
        new GameInfo(2019, "nba-finals", 0, 2, 4, "28", ""),
        team(NBA, 9, "GS", "Golden State Warriors", 0xff003da5, 110, -1, "32,25,31,22", 28, 11),
        player(NBA, 3975, "Stephen Curry", 21, 3, 7),
        team(NBA, 28, "TOR", "Toronto Raptors", 0xffCE0F41, 114, -1, "33,27,26,28", 25, 13),
        player(NBA, 3149673, "Pascal Siakam", 26, 10, 3));
    add(NBA, "401129105", "2019-05-12T23:00Z", "Scotiabank Arena", 4,
        "抢七大战，压哨绝杀", "A Game 7 buzzer-beater",
        new GameInfo(2019, "east-semifinals", 0, 4, 3, "28", ""),
        team(NBA, 28, "TOR", "Toronto Raptors", 0xffCE0F41, 92, -1, "18,26,23,25", 15, 7),
        player(NBA, 6450, "Kawhi Leonard", 41, 8, 3),
        team(NBA, 20, "PHI", "Philadelphia 76ers", 0xff000000, 90, -1, "13,27,24,26", 16, 9),
        player(NBA, 3059318, "Joel Embiid", 21, 11, 4));
    add(NBA, "401344140", "2021-07-21T01:00Z", "Fiserv Forum", 4,
        "单场 50 分，主场捧杯", "50 points for the title",
        new GameInfo(2021, "nba-finals", 0, 4, 2, "15", ""),
        team(NBA, 15, "MIL", "Milwaukee Bucks", 0xff003813, 105, -1, "29,13,35,28", 20, 6),
        player(NBA, 3032977, "Giannis Antetokounmpo", 50, 14, 2),
        team(NBA, 21, "PHX", "Phoenix Suns", 0xff23006a, 98, -1, "16,31,30,21", 14, 6),
        player(NBA, 2779, "Chris Paul", 26, 2, 5));
    add(NBA, "401544850", "2023-06-13T00:30Z", "Ball Arena", 4,
        "丹佛五分险胜夺冠", "Denver wins it by five",
        new GameInfo(2023, "nba-finals", 0, 4, 1, "7", ""),
        team(NBA, 7, "DEN", "Denver Nuggets", 0xff0e2240, 94, -1, "22,22,26,24", 21, 5),
        player(NBA, 3112335, "Nikola Jokic", 28, 16, 4),
        team(NBA, 14, "MIA", "Miami Heat", 0xff98002e, 89, -1, "24,27,20,18", 18, 9),
        player(NBA, 6430, "Jimmy Butler III", 21, 3, 5));
    add(NBA, "401656363", "2024-06-18T00:30Z", "TD Garden", 4,
        "波士顿主场夺冠", "Boston clinches at home",
        new GameInfo(2024, "nba-finals", 0, 4, 1, "2", ""),
        team(NBA, 2, "BOS", "Boston Celtics", 0xff008348, 106, -1, "28,39,19,20", 25, 13),
        player(NBA, 4065648, "Jayson Tatum", 31, 8, 11),
        team(NBA, 6, "DAL", "Dallas Mavericks", 0xff0064b1, 88, -1, "18,28,21,21", 18, 11),
        player(NBA, 3945274, "Luka Doncic", 28, 12, 5));
    add(NBA, "401766128", "2025-06-23T00:00Z", "Paycom Center", 4,
        "抢七决胜，雷霆登顶", "Thunder takes Game 7",
        new GameInfo(2025, "nba-finals", 0, 4, 3, "25", ""),
        team(NBA, 25, "OKC", "Oklahoma City Thunder", 0xff007ac1, 103, -1, "25,22,34,22", 20, 11),
        player(NBA, 4278073, "Shai Gilgeous-Alexander", 29, 5, 12),
        team(NBA, 11, "IND", "Indiana Pacers", 0xff002d62, 91, -1, "22,26,20,23", 17, 11),
        player(NBA, 3149673, "Pascal Siakam", 16, 4, 2));
    add(NBA, "401332963", "2021-06-20T00:30Z", "Barclays Center", 5,
        "抢七加时，两人得分 40+", "Two stars over 40 in Game 7",
        new GameInfo(2021, "east-semifinals", 0, 3, 4, "15", ""),
        team(NBA, 17, "BKN", "Brooklyn Nets", 0xff000000, 111, -1, "28,25,28,28,2", 23, 12),
        player(NBA, 3202, "Kevin Durant", 48, 9, 6),
        team(NBA, 15, "MIL", "Milwaukee Bucks", 0xff003813, 115, -1, "25,22,35,27,6", 20, 15),
        player(NBA, 3032977, "Giannis Antetokounmpo", 40, 13, 5));
    add(NBA, "401541187", "2023-04-24T23:30Z", "Kaseya Center", 4,
        "56 分逆转之夜", "A 56-point comeback",
        new GameInfo(2023, "east-first-round", 0, 3, 1, "", ""),
        team(NBA, 14, "MIA", "Miami Heat", 0xff98002e, 119, -1, "28,22,28,41", 21, 13),
        player(NBA, 6430, "Jimmy Butler III", 56, 9, 2),
        team(NBA, 15, "MIL", "Milwaukee Bucks", 0xff00471b, 114, -1, "33,24,32,25", 28, 13),
        player(NBA, 3448, "Brook Lopez", 36, 11, 0));
    add(NBA, "401434115", "2022-05-16T00:00Z", "Mortgage Matchup Center", 4,
        "抢七客场大胜 33 分", "A 33-point Game 7 win",
        new GameInfo(2022, "west-semifinals", 0, 3, 4, "6", ""),
        team(NBA, 21, "PHX", "Phoenix Suns", 0xff23006a, 90, -1, "17,10,23,40", 22, 12),
        player(NBA, 3136193, "Devin Booker", 11, 3, 2),
        team(NBA, 6, "DAL", "Dallas Mavericks", 0xff0C479D, 123, -1, "27,30,35,31", 14, 19),
        player(NBA, 3945274, "Luka Doncic", 35, 10, 4));
    add(NBA, "401541184", "2023-04-25T02:00Z", "crypto.com Arena", 5,
        "加时大战，得分篮板双 20", "A 20–20 night in overtime",
        new GameInfo(2023, "west-first-round", 0, 3, 1, "", ""),
        team(NBA, 13, "LAL", "Los Angeles Lakers", 0xff552583, 117, -1, "29,25,27,23,13", 22, 10),
        player(NBA, 1966, "LeBron James", 22, 20, 7),
        team(NBA, 29, "MEM", "Memphis Grizzlies", 0xff5d76a9, 111, -1, "23,29,31,21,7", 26, 9),
        player(NBA, 4066320, "Desmond Bane", 36, 7, 3));
  }
}
