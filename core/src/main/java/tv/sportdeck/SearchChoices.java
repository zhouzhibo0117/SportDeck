package tv.sportdeck;

import static tv.sportdeck.Studio.*;

import java.util.*;

/** Query aliases change the phrase only. Provider IDs still decide which profile to open. */
final class SearchChoices {
  static String phrase(String query) {
    switch (Subject.fold(query)) {
      case "zmg":
      case "字母哥":
        return "Giannis Antetokounmpo";
      case "詹姆斯":
        return "James";
      case "zms":
      case "勒布朗":
      case "老詹":
        return "LeBron James";
      case "库里":
      case "萌神":
        return "Stephen Curry";
      case "科比":
      case "黑曼巴":
        return "Kobe Bryant";
      case "东契奇":
      case "东皇":
        return "Luka Doncic";
      case "约老师":
      case "约基奇":
        return "Nikola Jokic";
      case "乔丹":
        return "Jordan";
      case "飞人乔丹":
        return "Michael Jordan";
      case "姚明":
      case "大姚":
        return "Yao Ming";
      case "梅西":
      case "球王梅西":
        return "Lionel Messi";
      case "c罗":
      case "cr7":
        return "Cristiano Ronaldo";
      case "姆巴佩":
        return "Kylian Mbappe";
      case "哈兰德":
        return "Erling Haaland";
      case "曼联":
      case "红魔":
        return "Manchester United";
      case "曼城":
      case "蓝月亮":
        return "Manchester City";
      case "纽卡":
      case "喜鹊":
        return "Newcastle United";
      case "利物浦":
      case "红军":
        return "Liverpool";
      case "皇马":
      case "银河战舰":
        return "Real Madrid";
      case "巴萨":
      case "巴塞罗那":
        return "Barcelona";
      case "湖人":
      case "湖人队":
        return "Lakers";
      case "勇士":
      case "勇士队":
        return "Warriors";
      case "夏洛特山猫":
      case "山猫":
        return "Charlotte Bobcats";
      case "西雅图超音速":
      case "超音速":
        return "Seattle SuperSonics";
      default:
        return query;
    }
  }

  static void historic(Studio ui, String name) {
    boolean cats = name.equals("Charlotte Bobcats");
    if (!cats && !name.equals("Seattle SuperSonics")) return;
    int year = cats ? 2014 : 2008;
    Match.Team club =
        HistoricalTeams.season(Subject.team(cats ? "30" : "25", name, name, "", ""), year);
    Subject subject = new Subject(League.NBA, club, null);
    ui.action(
                Icon.SHIELD,
                subject.name(ui.d.english),
                "NBA   ·   " + RankingSeason.label(League.NBA, year),
                () -> ui.team(subject, year))
            .subject =
        subject;
  }

  private static int type(Row r) {
    if (r.game != null) return 3;
    if (r.subject == null || r.subject.team == null && r.subject.player == null) return 4;
    return r.subject.player == null ? 1 : 2;
  }

  static void arrange(Studio ui, Screen screen) {
    List<Row> hits = new ArrayList<>(ui.rows.subList(1, ui.rows.size()));
    ui.rows.subList(1, ui.rows.size()).clear();
    int[] count = ui.personal.searchCounts;
    Arrays.fill(count, 0);
    count[0] = hits.size();
    List<Row> games = new ArrayList<>();
    for (Row r : hits) {
      int group = type(r);
      count[group]++;
      if (screen.option != 0 && screen.option != group) continue;
      if (group == 3) games.add(r);
      else ui.rows.add(r);
    }
    Collections.sort(
        games,
        (a, b) -> {
          Match x = a.game, y = b.game;
          int a1 = phase(x), b1 = phase(y);
          if (a1 != b1) return a1 - b1;
          if (x.start == y.start) return x.key.compareTo(y.key);
          return a1 < 2 ? Long.compare(x.start, y.start) : Long.compare(y.start, x.start);
        });
    ui.rows.addAll(games);
    String[] categories = categories(ui.d.english);
    StringBuilder label = new StringBuilder();
    for (int i = 0; i < count.length; i++) {
      if (i > 0 && count[i] == 0 && i != screen.option) continue;
      if (label.length() > 0) label.append("   ");
      if (i == screen.option) label.append("‹");
      label.append(categories[i]);
      if (i > 0) label.append(" ").append(count[i]);
      if (i == screen.option) label.append("›");
    }
    ui.caption = label.toString();
    ui.tip = ui.t("左右切换分类", "Filter results");
    // Suggestions are actions, never hits. Keep the original query on the Back stack.
    if (count[0] == 0 && (screen.query == null || screen.data != null || screen.error)) {
      ui.action(
          Icon.CALENDAR,
          ui.t("选择日期", "Choose date"),
          ui.t("今天、最近七天或其他日期", "Today, past week or another date"),
          ui.personal::recent);
      ui.action(
          Icon.BASKETBALL,
          "NBA 2016",
          ui.t("试试搜索历史赛季", "Try a season search"),
          () -> {
            ui.open(View.SEARCH);
            ui.screen.text = "NBA 2016";
            ui.rebuild();
          });
    }
  }

  static String[] categories(boolean en) {
    // This group contains links to tables, brackets and calendar months, not unique leagues.
    return en
        ? new String[] {"All", "Teams", "Players", "Games", "Browse"}
        : new String[] {"全部", "球队", "球员", "比赛", "入口"};
  }

  private static int phase(Match m) {
    return m.live() ? 0 : m.state == Match.State.PRE ? 1 : m.state == Match.State.FINAL ? 2 : 3;
  }

  static void book(Deck d) {
    long now = System.currentTimeMillis();
    League active =
        d.page == Deck.Page.SCHEDULE && d.filter > 0 ? d.timeline.league() : d.browse.league;
    d.menu.start(Icon.PEOPLE, d.tr("按球队找球员", "Choose a squad"));
    for (League league : League.ALL) {
      if (league == active) d.menu.cursor = d.menu.items.size();
      d.menu
          .add(
              league.label(d.english),
              () -> {
                int season = d.browse.league == league ? d.browse.season : 0;
                d.studio.close();
                if (!d.tabs.search(now)) return;
                d.studio.wantsKeyboard = false;
                if (d.browse.league != league) d.browse.enter(league);
                if (season != 0 && season != d.browse.season) d.browse.chooseSeason(season);
                d.data.control(DataHub.TEAM_BOOK);
                d.data.view = DataHub.BOOK;
                d.data.book.open(false, now);
              })
          .league(league)
          .current(league == active)
          .detail(
              d.browse.league == league && d.browse.season > 0
                  ? RankingSeason.label(league, d.browse.season)
                  : "");
    }
  }
}
