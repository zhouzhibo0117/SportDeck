package tv.sportdeck;

import java.util.*;
import java.util.regex.*;

/** Keep the provider's season independent of the tournament where the player was opened. */
final class ProfileLabels {
  private static final Pattern STARTS = Pattern.compile("^([0-9]+)\\s*\\(\\s*([0-9]+)\\s*\\)$");
  private static final Pattern YEAR =
      Pattern.compile("^((?:19|20)\\d{2})(?:[-–/](\\d{2}|\\d{4}))?(?:\\s+|$)");

  private ProfileLabels() {}

  static final class Metric {
    final String key, value, abbreviation;

    Metric(String key, String value, String abbreviation) {
      this.key = key;
      this.value = value;
      this.abbreviation = abbreviation;
    }

    String label(boolean en, boolean compact) {
      switch (key) {
        case "starts":
          return en ? "Starts" : "首发";
        case "subIns":
          return en ? "As substitute" : "替补出场";
        case "starts-subIns":
          return en ? "Starts (sub)" : "首发（替补）";
        case "points":
        case "avgPoints":
          return en ? (compact ? "PTS" : "Points") : "得分";
        case "totalRebounds":
        case "avgRebounds":
          return en ? (compact ? "REB" : "Rebounds") : "篮板";
        case "avgAssists":
        case "assists":
        case "goalAssists":
          return en ? (compact ? "AST" : "Assists") : "助攻";
        case "fieldGoalPct":
          return en ? "FG%" : "投篮命中率";
        case "minutes":
          return en ? (compact ? "MIN" : "Minutes") : "分钟";
        case "goals":
        case "totalGoals":
          return en ? "Goals" : "进球";
        case "shots":
        case "totalShots":
          return en ? "Shots" : "射门";
        case "shotsOnTarget":
          return en ? "On target" : "射正";
        case "threePointFieldGoalsMade":
          return en ? (compact ? "3PM" : "Threes made") : "三分命中";
        case "saves":
          return en ? "Saves" : "扑救";
        case "cleanSheet":
        case "cleanSheets":
          return en ? "Clean sheets" : "零封";
        case "goalsConceded":
          return en ? "Conceded" : "失球";
        case "foulsCommitted":
          return en ? "Fouls" : "犯规";
        case "yellowCards":
          return en ? "Yellow cards" : "黄牌";
        case "appearances":
        case "gamesPlayed":
          return en ? (compact ? "Apps" : "Games") : "出场";
        default:
          return abbreviation;
      }
    }
  }

  // The first three box score fields use SummaryParser's sport-specific order.
  static List<Metric> box(boolean nba, Match.Player player) {
    String[] keys =
        nba
            ? new String[] {"points", "totalRebounds", "assists"}
            : new String[] {"totalGoals", "goalAssists", "totalShots"};
    List<Metric> values = new ArrayList<>(keys.length);
    for (int i = 0; i < keys.length && i < player.stats.length; i++) {
      String value = player.stats[i];
      values.add(new Metric(keys[i], value == null || value.isEmpty() ? "–" : value, ""));
    }
    return values;
  }

  static List<Metric> box(Subject subject) {
    boolean nba = subject.league.basketball();
    if (subject.player != null) return box(nba, subject.player);
    List<Metric> cells = new ArrayList<>(2);
    for (String key :
        nba
            ? new String[] {"assists", "threePointFieldGoalsMade"}
            : new String[] {"totalShots", "shotsOnTarget"}) {
      String value = subject.team.stats.get(key);
      if (value != null && !value.isEmpty()) cells.add(new Metric(key, value, ""));
    }
    return cells;
  }

  static String spoken(List<Metric> cells, boolean en) {
    StringBuilder label = new StringBuilder();
    for (Metric m : cells)
      label.append("  ").append(m.label(en, false)).append(" ").append(m.value);
    return label.toString().trim();
  }

  static List<Metric> columns(Profile p) {
    List<Metric> list = new ArrayList<>();
    for (String[] stat : p.metrics) {
      String value = stat[2].trim();
      if (value.isEmpty() || value.equalsIgnoreCase("null")) continue;
      if ("starts-subIns".equals(stat[0])) {
        Matcher pair = STARTS.matcher(value);
        if (pair.matches()) {
          list.add(new Metric("starts", pair.group(1), ""));
          list.add(new Metric("subIns", pair.group(2), ""));
          continue;
        }
      }
      if ("fieldGoalPct".equals(stat[0]) && value.matches("[0-9]+(?:[.][0-9]+)?")) value += "%";
      list.add(new Metric(stat[0], value, stat[1]));
    }
    return Collections.unmodifiableList(list);
  }

  static String title(String source, boolean en) {
    String caption = source.trim().replaceFirst("(?i)(?:^|\\s+)stats$", "").trim();
    Matcher date = YEAR.matcher(caption);
    String years = "";
    if (date.find()) {
      years = date.group(1);
      if (date.group(2) != null) years += "/" + date.group(2).substring(date.group(2).length() - 2);
      caption = caption.substring(date.end()).trim();
    }
    if (caption.equalsIgnoreCase("regular season")) caption = en ? "Regular season" : "常规赛";
    else if (caption.equalsIgnoreCase("postseason") || caption.equalsIgnoreCase("playoffs"))
      caption = en ? "Playoffs" : "季后赛";
    else {
      if (caption.equalsIgnoreCase("UEFA European Championship")) caption = League.EURO.label(en);
      else if (caption.equalsIgnoreCase("Major League Soccer")) caption = League.MLS.label(en);
      else if (caption.equalsIgnoreCase("English League Championship"))
        caption = League.CHAMPIONSHIP.label(en);
      String name =
          caption.replaceFirst("(?i)^(UEFA|FIFA|English|Spanish|German|French|Italian)\\s+", "");
      for (League league : League.ALL)
        if (league.en.equalsIgnoreCase(name) || league.en.equalsIgnoreCase(caption)) {
          caption = league.label(en);
          break;
        }
    }
    if (caption.isEmpty()) caption = en ? "Player stats" : "个人统计";
    return years.isEmpty() ? caption : years + "  ·  " + caption;
  }

  static String scope(Profile p, boolean nba, boolean en, List<Archive.Season> history) {
    String title = title(p.season, en);
    String games = p.games;
    if (nba) {
      boolean averages = false;
      for (Metric item : p.columns) if (item.key.startsWith("avg")) averages = true;
      if (averages) title += en ? "  ·  Per game" : "  ·  场均";
      if (games.isEmpty() && history != null) games = p.sample(history);
    }
    for (Metric item : p.columns)
      if (item.key.equals("gamesPlayed") || item.abbreviation.equals("GP")) return title;
    return games.isEmpty() ? title : title + "  ·  " + games + (en ? " GP" : " 场");
  }

  static void draw(
      Painter p, List<Metric> cells, float x, float w, float top, float h, boolean compact) {
    if (cells.isEmpty()) return;
    float width = w / cells.size();
    for (int i = 0; i < cells.size(); i++) {
      Metric m = cells.get(i);
      float cx = x + (i + .5f) * width;
      if (i > 0)
        p.s.line(x + i * width, top + h * .1f, x + i * width, top + h * .90f, 1.5f, p.soft);
      p.mid(m.value, cx, top + h * .28f, width - 12, Math.min(compact ? 29 : 48, h * .43f), p.blue);
      p.mid(
          m.label(p.en, compact),
          cx,
          top + h * .77f,
          width - 10,
          Math.min(compact ? 22 : 26, h * .29f),
          p.muted);
    }
  }

  // A selected stint and the profile team's current name are not evidence for the summary.
  static String overview(Profile p, Directory.Entry e, boolean en) {
    boolean nba = e.league.basketball();
    String scope = scope(p, nba, en, e.history);
    String fallback = (en ? "Season stats" : "赛季统计") + "  ·  " + scope;
    if (!YEAR.matcher(p.season).find()) return scope;
    if (!e.league.sport().equals(p.sport) || !p.teamId.matches("[1-9][0-9]*")) return fallback;
    String caption = title(p.season, true);
    Archive.Season match = null;
    for (Archive.Season row : e.history) {
      League league = League.of(row.competition);
      if (league == null || league.basketball() != nba) continue;
      String year = RankingSeason.label(league, RankingSeason.edition(league, row.year));
      if (!caption.equals(year + "  ·  " + (nba ? "Regular season" : league.label(true)))) continue;
      if (match != null
          || row.combined
          || !row.parts.isEmpty()
          || !row.teamId.equals(p.teamId)
          || row.team.isEmpty()) return fallback;
      match = row;
    }
    if (match == null) return fallback;
    String club = en || match.zh.isEmpty() ? match.team : match.zh;
    return (en ? "Season stats" : "赛季统计") + "  ·  " + club + "  ·  " + scope;
  }

  static void footer(Painter p, Directory.Entry e, Profile profile, String extra) {
    String scope = overview(profile, e, p.en);
    p.s.box(835, 789, 973, 147, 21, Painter.blend(p.card, p.blue, p.dark ? .08f : .055f));
    p.s.line(855, 789, 1788, 789, 2, Painter.blend(p.card, p.blue, .3f));
    float detail = extra.isEmpty() ? 0 : Math.min(368, p.s.measure(extra, 22, true) + 26);
    p.heading(Icon.INSIGHTS, scope, 853, 817, 932 - detail, 24, p.ink);
    if (!extra.isEmpty()) p.right(extra, 1790, 817, detail - 18, 22, p.muted);
    draw(p, profile.columns, 844, 955, 843, 89, false);
  }
}
