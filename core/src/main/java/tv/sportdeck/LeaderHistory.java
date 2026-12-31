package tv.sportdeck;

import static tv.sportdeck.Rankings.*;

import java.util.*;

/** Edition-specific, curated results. An archive identity never becomes a network ID. */
final class LeaderHistory {
  private LeaderHistory() {}

  static Match.Team club(Catalog c, League l, int year, String id) {
    if (id.startsWith("@")) {
      String key = "club." + id.substring(1);
      return Subject.team(id, c.get(key, 2, ""), c.get(key, 1, ""), "", "");
    }
    if (id.indexOf('+') >= 0) {
      StringBuilder zh = new StringBuilder(), en = new StringBuilder();
      for (String part : id.split("[+]")) {
        Match.Team t = club(c, l, year, part);
        if (zh.length() > 0) {
          zh.append(" / ");
          en.append(" / ");
        }
        zh.append(t.zh);
        en.append(t.en);
      }
      return Subject.team(id, en.toString(), zh.toString(), "", "");
    }
    return l.basketball() ? EarlyBasketball.team(c, id, year) : FootballAward.team(c, l, id, year);
  }

  static Row entry(
      Catalog c,
      League l,
      int year,
      int rank,
      String name,
      String team,
      String id,
      String[] cells) {
    Match.Player player =
        id.startsWith("@")
            ? new Match.Player(id, name, PlayerNames.tail(name), "", "", "", new String[0])
            : c.player(l, id, name, name, "", "", "", new String[0]);
    player = PlayerNames.at(l, player, year, 0);
    return new Row(rank, club(c, l, year, team), player.en, cells, player);
  }

  static Rankings get(Catalog c, League l, Metric m, int year) {
    if (year == 0 || c == null) return null;
    if (l.basketball()) {
      return year >= 1947 && year < 1990 && !c.get("early.table." + year, 1, "").isEmpty()
          ? EarlyBasketball.load(c, m, year)
          : null;
    }
    if (m == Metric.TABLE) return null;
    String key = "leaders." + l.key + "." + year + "." + m;
    String source = c.get(key, 1, "");
    if (source.isEmpty()) return null;
    List<Row> rows = new ArrayList<>();
    String last = "";
    int rank = 0;
    for (String line : c.get(key, 2, "").split(";")) {
      String[] a = line.split("~");
      if (a.length != 4) return null;
      if (!last.equals(a[2])) rank = rows.size() + 1;
      last = a[2];
      rows.add(entry(c, l, year, rank, a[0], a[1], a[3], new String[] {"–", last}));
    }
    List<Page> pages = new ArrayList<>();
    paginate(pages, "archive." + source, rows);
    return new Rankings(l, m, RankingSeason.label(l, year), pages, year);
  }

  static String title(String group, boolean en) {
    switch (group) {
      case "archive.I":
        return en ? "FIFA · Joint leaders included" : "国际足联 · 仅列助攻王（含并列）";
      case "archive.U":
        return en ? "UEFA · Leaders" : "欧足联 · 领先球员";
      case "archive.F":
        return en ? "Foot Mercato · Leaders" : "Foot Mercato · 领先球员";
      case "archive.S":
        return en ? "Statbunker · Leaders" : "Statbunker · 领先球员";
      case "archive.B":
        return en ? "BeSoccer · Leaders" : "BeSoccer · 领先球员";
      case "archive.D":
        return en ? "From the round of 64" : "从 64 强起统计";
      case "archive.P":
        return en ? "Top scorers only" : "仅列最佳射手";
      default:
        return en ? "Season leaders" : "赛季领先球员";
    }
  }

  static String missing(Browse b, boolean en) {
    if (b.noGroups()) return en ? "Knockout format · No groups" : "本届仅设淘汰赛";
    if (b.season > 0 && b.league.basketball() && b.season < EarlyBasketball.since(b.metric())) {
      String first = RankingSeason.label(b.league, EarlyBasketball.since(b.metric()));
      return b.metric().average().title(en, b.league)
          + (en ? " recorded from " : "自 ")
          + first
          + (en ? "" : " 赛季起统计");
    }
    if (b.league == League.WORLD && b.season > 0 && b.season < 1966 && b.metric() == Metric.ASSISTS)
      return en ? "FIFA assist records begin in 1966" : "国际足联从 1966 年起记录世界杯助攻";
    if (b.season > 0 && b.metric() == Metric.ASSISTS)
      return en ? "No assists data for this edition" : "暂无本届助攻数据";
    if (b.season > 0 && b.metric() == Metric.GOALS)
      return en ? "No goals data for this edition" : "暂无本届进球数据";
    return en ? "No rankings available" : "暂无排名数据";
  }

  static boolean local(Subject who) {
    return !who.valid();
  }

  static boolean open(Deck d, Subject who, Row row, boolean star, long now) {
    if (row == null) return false;
    if (!star && row.athlete != null && row.team.id.contains("+") && d.browse.season > 0) {
      RankVisuals.membership(d, who, row, now);
      return true;
    }
    if (!local(who)) return false;
    if (EarlyBasketball.card(d, who.player, d.browse.season, star, now)) return true;
    Browse b = d.browse;
    if (star) {
      d.message(d.tr("本地档案暂不支持关注", "Following unavailable for archive entries"), now);
      return true;
    }
    d.menu.start(Icon.HISTORY, who.name(d.english));
    String heading = b.ranking.season + " · " + b.metric().title(d.english, b.league);
    if (row.athlete == null) {
      d.menu.readOnly = true;
      d.menu
          .add(Icon.TABLE, heading, () -> {})
          .value(row.cells[0] + "–" + row.cells[1])
          .rank(row.rank);
    } else {
      Subject team = new Subject(b.league, row.team, null);
      Runnable act =
          () -> {
            if (!local(team)) {
              d.visit(team);
              d.data.carrySeason(b.season);
            }
          };
      d.menu
          .add(Icon.JERSEY, row.team.name(d.english), act)
          .team(row.team)
          .detail(heading)
          .value(row.cells[b.league.basketball() ? b.metricIndex : 1])
          .rank(row.rank);
    }
    return true;
  }
}
