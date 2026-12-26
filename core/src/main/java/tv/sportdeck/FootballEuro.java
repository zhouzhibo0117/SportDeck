package tv.sportdeck;

import java.util.*;

/**
 * EURO final tournaments absent from the provider. Facts from public-domain openfootball/euro
 * (88d150a6), group dates from RSSSF 84e-full and 92e-full, 1968 coin toss from UEFA. The stable
 * local key encodes the civil date and source participants. Never use it for a summary.
 */
final class FootballEuro {
  private FootballEuro() {}

  static boolean covers(League league, int year) {
    return league == League.EURO && year >= 1960 && year <= 2000 && year % 4 == 0;
  }

  static void load(int year, List<Match> out) {
    String prefix = Integer.toString(year);
    for (String row : GAMES) {
      if (!row.startsWith(prefix)) continue;
      String[] f = row.split(" ");
      String score = f[4];
      boolean pens = score.length() == 5;
      Match.Team home = team(f[2], score.charAt(0) - '0', pens ? score.charAt(3) - '0' : -1);
      Match.Team away = team(f[3], score.charAt(1) - '0', pens ? score.charAt(4) - '0' : -1);
      String stage =
          f[1].equals("G")
              ? "group-stage"
              : f[1].equals("Q")
                  ? "quarterfinals"
                  : f[1].equals("S") ? "semifinals" : f[1].equals("T") ? "third-place" : "final";
      String phase =
          pens
              ? "STATUS_FINAL_PEN"
              : score.endsWith("g")
                  ? "STATUS_FINAL_AET_GOLDEN_GOAL"
                  : score.endsWith("c")
                      ? "STATUS_FINAL_COIN_TOSS"
                      : score.endsWith("a") ? "STATUS_FINAL_AET" : "STATUS_FULL_TIME";
      String day = f[0];
      // UTC noon is only a sort key. Use the source civil date in score-only views.
      long sortKey =
          Dates.parse(
              day.substring(0, 4) + "-" + day.substring(4, 6) + "-" + day.substring(6) + "T12:00Z");
      int difference = pens ? home.pens - away.pens : home.score - away.score;
      String winner =
          difference > 0 || score.endsWith("c") ? home.id : difference < 0 ? away.id : "";
      GameInfo info = new GameInfo(year, stage, 0, -1, -1, winner, "");
      out.add(
          new Match(
              League.EURO,
              "eu-" + day + "-" + f[2] + "-" + f[3],
              sortKey,
              Match.State.FINAL,
              phase,
              "",
              0,
              home,
              away,
              "",
              "",
              "",
              "",
              info));
    }
  }

  private static Match.Team team(String code, int score, int pens) {
    for (String row : TEAMS) {
      if (!row.startsWith(code + " ")) continue;
      String[] names = row.split(" ", 4);
      return new Match.Team(
          names[1],
          names[3],
          names[2],
          names[3],
          code,
          "",
          "",
          0xff465365,
          score,
          pens,
          Collections.emptyList(),
          Collections.emptyMap());
    }
    throw new IllegalArgumentException(code);
  }

  // Keep separate historical sides. No modern flags or club crests on these records.
  private static final String[] TEAMS = {
    "BEL 459 比利时 Belgium",
    "BUL 462 保加利亚 Bulgaria",
    "CIS eu-CIS 独联体 CIS",
    "CRO 477 克罗地亚 Croatia",
    "CZE 450 捷克 Czech Republic",
    "DEN 479 丹麦 Denmark",
    "ENG 448 英格兰 England",
    "ESP 164 西班牙 Spain",
    "FRA 478 法国 France",
    "FRG 6655 西德 West Germany",
    "GER 481 德国 Germany",
    "GRE 455 希腊 Greece",
    "HUN 480 匈牙利 Hungary",
    "IRL 476 爱尔兰 Republic of Ireland",
    "ITA 162 意大利 Italy",
    "NED 449 荷兰 Netherlands",
    "NOR 464 挪威 Norway",
    "POR 482 葡萄牙 Portugal",
    "ROU 473 罗马尼亚 Romania",
    "RUS 454 俄罗斯 Russia",
    "SCO 580 苏格兰 Scotland",
    "SUI 475 瑞士 Switzerland",
    "SVN 472 斯洛文尼亚 Slovenia",
    "SWE 466 瑞典 Sweden",
    "TCH 6648 捷克斯洛伐克 Czechoslovakia",
    "TUR 465 土耳其 Turkey",
    "URS 6680 苏联 Soviet Union",
    "YUG 6647 南斯拉夫 Yugoslavia",
  };

  // YYYYMMDD, stage, two participant codes, goals, optional a (AET), p + kicks, c (coin), g
  // (golden).
  private static final String[] GAMES = {
    "19600706 S FRA YUG 45",
    "19600706 S TCH URS 03",
    "19600709 T TCH FRA 20",
    "19600710 F URS YUG 21a",
    "19640617 S ESP HUN 21a",
    "19640617 S DEN URS 03",
    "19640620 T HUN DEN 31a",
    "19640621 F ESP URS 21",
    "19680605 S ITA URS 00c",
    "19680605 S YUG ENG 10",
    "19680608 T ENG URS 20",
    "19680608 F ITA YUG 11a",
    "19680610 F ITA YUG 20",
    "19720614 S FRG BEL 21",
    "19720614 S URS HUN 10",
    "19720617 T BEL HUN 21",
    "19720618 F FRG URS 30",
    "19760616 S TCH NED 31a",
    "19760617 S FRG YUG 42a",
    "19760619 T NED YUG 32a",
    "19760620 F TCH FRG 22p53",
    "19800611 G FRG TCH 10",
    "19800611 G NED GRE 10",
    "19800614 G FRG NED 32",
    "19800614 G TCH GRE 31",
    "19800617 G TCH NED 11",
    "19800617 G FRG GRE 00",
    "19800612 G BEL ENG 11",
    "19800612 G ESP ITA 00",
    "19800615 G ESP BEL 12",
    "19800615 G ITA ENG 10",
    "19800618 G ESP ENG 12",
    "19800618 G ITA BEL 00",
    "19800621 T TCH ITA 11p98",
    "19800622 F FRG BEL 21",
    "19840612 G FRA DEN 10",
    "19840613 G BEL YUG 20",
    "19840616 G FRA BEL 50",
    "19840616 G DEN YUG 50",
    "19840619 G FRA YUG 32",
    "19840619 G DEN BEL 32",
    "19840614 G FRG POR 00",
    "19840614 G ESP ROU 11",
    "19840617 G FRG ROU 21",
    "19840617 G POR ESP 11",
    "19840620 G FRG ESP 01",
    "19840620 G POR ROU 10",
    "19840623 S FRA POR 32a",
    "19840624 S ESP DEN 11p54",
    "19840627 F FRA ESP 20",
    "19880610 G FRG ITA 11",
    "19880611 G DEN ESP 23",
    "19880614 G FRG DEN 20",
    "19880614 G ITA ESP 10",
    "19880617 G FRG ESP 20",
    "19880617 G ITA DEN 20",
    "19880612 G ENG IRL 01",
    "19880612 G NED URS 01",
    "19880615 G ENG NED 13",
    "19880615 G IRL URS 11",
    "19880618 G ENG URS 13",
    "19880618 G IRL NED 01",
    "19880621 S FRG NED 12",
    "19880622 S URS ITA 20",
    "19880625 F NED URS 20",
    "19920610 G SWE FRA 11",
    "19920611 G DEN ENG 00",
    "19920614 G FRA ENG 00",
    "19920614 G SWE DEN 10",
    "19920617 G SWE ENG 21",
    "19920617 G FRA DEN 12",
    "19920612 G NED SCO 10",
    "19920612 G GER CIS 11",
    "19920615 G GER SCO 20",
    "19920615 G NED CIS 00",
    "19920618 G SCO CIS 30",
    "19920618 G NED GER 31",
    "19920621 S SWE GER 23",
    "19920622 S NED DEN 22p45",
    "19920626 F DEN GER 20",
    "19960608 G ENG SUI 11",
    "19960610 G NED SCO 00",
    "19960613 G SUI NED 02",
    "19960615 G SCO ENG 02",
    "19960618 G SCO SUI 10",
    "19960618 G NED ENG 14",
    "19960609 G ESP BUL 11",
    "19960610 G ROU FRA 01",
    "19960613 G BUL ROU 10",
    "19960615 G FRA ESP 11",
    "19960618 G FRA BUL 31",
    "19960618 G ROU ESP 12",
    "19960609 G GER CZE 20",
    "19960611 G ITA RUS 21",
    "19960614 G CZE ITA 21",
    "19960616 G RUS GER 03",
    "19960619 G RUS CZE 33",
    "19960619 G ITA GER 00",
    "19960609 G DEN POR 11",
    "19960611 G TUR CRO 01",
    "19960614 G POR TUR 10",
    "19960616 G DEN CRO 03",
    "19960619 G CRO POR 03",
    "19960619 G DEN TUR 30",
    "19960622 Q ENG ESP 00p42",
    "19960622 Q FRA NED 00p54",
    "19960623 Q GER CRO 21",
    "19960623 Q POR CZE 01",
    "19960626 S FRA CZE 00p56",
    "19960626 S ENG GER 11p56",
    "19960630 F GER CZE 21g",
    "20000612 G GER ROU 11",
    "20000612 G POR ENG 32",
    "20000617 G ROU POR 01",
    "20000617 G ENG GER 10",
    "20000620 G ENG ROU 23",
    "20000620 G POR GER 30",
    "20000610 G BEL SWE 21",
    "20000611 G TUR ITA 12",
    "20000614 G ITA BEL 20",
    "20000615 G SWE TUR 00",
    "20000619 G TUR BEL 20",
    "20000619 G ITA SWE 21",
    "20000613 G ESP NOR 01",
    "20000613 G YUG SVN 33",
    "20000618 G SVN ESP 12",
    "20000618 G NOR YUG 01",
    "20000621 G YUG ESP 34",
    "20000621 G SVN NOR 00",
    "20000611 G FRA DEN 30",
    "20000611 G NED CZE 10",
    "20000616 G CZE FRA 12",
    "20000616 G DEN NED 03",
    "20000621 G FRA NED 23",
    "20000621 G DEN CZE 02",
    "20000624 Q POR TUR 20",
    "20000624 Q ITA ROU 20",
    "20000625 Q NED YUG 61",
    "20000625 Q FRA ESP 21",
    "20000628 S POR FRA 12g",
    "20000629 S ITA NED 00p31",
    "20000702 F FRA ITA 21g",
  };
}
