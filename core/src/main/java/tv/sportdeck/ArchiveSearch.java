package tv.sportdeck;

import java.util.*;
import java.util.regex.*;

/** Season keys use the closing year. Match dates in the index use the TV's civil calendar. */
final class ArchiveSearch {
  private static final Pattern YEAR =
      Pattern.compile(
          "(?<![0-9])((?:19|20)[0-9]{2})(?:[-–/]([0-9]{2}|[0-9]{4})(?![-/][0-9]))?(?![0-9])");
  private final Studio ui;
  private final Deck d;
  private Classics classics;
  private final Map<String, String> terms = new HashMap<>();

  ArchiveSearch(Studio ui) {
    this.ui = ui;
    d = ui.d;
  }

  static int year(String query) {
    Matcher match = YEAR.matcher(query);
    if (!match.find()) return 0;
    int y = Integer.parseInt(match.group(1));
    String end = match.group(2);
    if (end == null) return y;
    return Integer.parseInt(end) == (y + 1) % (end.length() == 2 ? 100 : 10000) ? y + 1 : 0;
  }

  static boolean season(String query) {
    Matcher match = YEAR.matcher(query);
    return match.find() && match.group(2) != null && year(query) != 0;
  }

  private static boolean leagueName(League l, String key) {
    return Subject.fold(l.en).equals(key)
        || Subject.fold(l.zh).equals(key)
        || Subject.fold(l.compact(true)).equals(key)
        || Subject.fold(l.tile(true)).equals(key)
        || Subject.fold(l.key).equals(key);
  }

  private String keywords(Classics.Entry entry) {
    Match game = entry.game;
    if (terms.containsKey(game.key)) return terms.get(game.key);
    StringBuilder names = new StringBuilder();
    names
        .append(game.league.en)
        .append(' ')
        .append(game.league.zh)
        .append(' ')
        .append(entry.en)
        .append(' ')
        .append(entry.zh);
    for (Subject card : entry.cards) {
      names.append(' ').append(card.name(true)).append(' ').append(card.name(false));
      if (card.team != null) names.append(' ').append(card.team.abbr);
    }
    String value = Subject.fold(names.toString());
    terms.put(game.key, value);
    return value;
  }

  void addSubjects(Map<String, Subject> pool) {
    if (classics == null) classics = new Classics(d.catalog);
    for (Classics.Entry entry : classics.entries)
      for (Subject card : entry.cards)
        if (card.valid() && !pool.containsKey(card.key)) pool.put(card.key, card);
  }

  static boolean matches(Subject s, String key) {
    String aliases = "";
    if (s.player == null && s.team != null) {
      aliases = s.team.abbr;
      if (s.league.basketball() && s.team.en.equals("LA Clippers"))
        aliases += " Los Angeles Clippers";
      if (s.league.basketball() && s.team.en.equals("Los Angeles Lakers")) aliases += " LA Lakers";
    }
    return Subject.fold(s.name(true) + " " + s.name(false) + " " + aliases).contains(key);
  }

  private void seasonRow(League l, int year) {
    String label = RankingSeason.label(l, year);
    if (!RankingSeason.years(l, System.currentTimeMillis()).contains(year)) return;
    ui.action(
                Icon.PODIUM,
                l.label(d.english) + "   ·   " + label,
                ui.t("赛季榜单", "Season rankings") + "   ·   " + label,
                () -> {
                  ui.close();
                  d.tabs.search(System.currentTimeMillis());
                  ui.wantsKeyboard = false;
                  d.browse.enter(l);
                  d.browse.chooseSeason(year);
                  d.data.table(0);
                })
            .subject =
        new Subject(l, null, null);
  }

  void find(Studio.Screen screen, Set<String> seen) {
    if (classics == null) classics = new Classics(d.catalog);
    String input = SearchChoices.phrase(screen.text);
    int edition = year(input);
    String key = Subject.fold(edition == 0 ? input : YEAR.matcher(input).replaceFirst(""));
    League filter = null;
    for (League l : League.ALL)
      if (leagueName(l, key)) {
        filter = l;
        break;
      }
    League selected = filter;
    if (edition > 0
        && (filter != null || key.isEmpty())
        && (selected != null || d.page == Deck.Page.RANKINGS || d.page == Deck.Page.SCHEDULE)) {
      if (selected == null)
        selected = d.page == Deck.Page.RANKINGS ? d.browse.league : d.timeline.league();
      seasonRow(selected, edition);
    }
    if (key.isEmpty() && edition == 0) return;
    boolean bySeason = edition != 0 && season(input);
    Calendar local = Calendar.getInstance();
    for (Classics.Entry e : classics.entries) {
      Match m = e.game;
      if (edition > 0) {
        if (bySeason) {
          if (m.context.year != RankingSeason.provider(m.league, edition)) continue;
        } else {
          local.setTimeInMillis(m.start);
          if (local.get(Calendar.YEAR) != edition) continue;
        }
      }
      if (filter == null ? !key.isEmpty() && !keywords(e).contains(key) : m.league != filter)
        continue;
      if (seen.add(m.key)) ui.game(m);
    }
    if (selected != null && edition > 0) {
      drawRow(selected, edition);
      if (!bySeason) {
        League scope = selected;
        ui.action(
            Icon.CALENDAR,
            edition + ui.t(" 自然年比赛", " · Calendar year"),
            scope.label(d.english) + "   ·   " + edition + "/01 – " + edition + "/12",
            () -> {
              d.menu.start(Icon.CALENDAR, "" + edition);
              for (int i = 1; i <= 12; i++) {
                String month = String.format(Locale.ROOT, "%d%02d", edition, i);
                d.menu.add(
                    Dates.pretty(month, d.english),
                    () -> d.timeline.jump(scope, month, System.currentTimeMillis()));
              }
            });
      }
    }
  }

  // A tournament draw can exist years before its first complete player or standings table.
  private void drawRow(League league, int year) {
    long now = System.currentTimeMillis();
    if (!BracketSeason.supports(league)
        || year > BracketSeason.latest(league, now)
        || league == League.NBA && year < NbaPlayoffs.FIRST) return;
    boolean old =
        league == League.NBA && year >= NbaPlayoffs.FIRST
            || FootballEuro.covers(league, year)
            || league == League.WORLD && (year == 1934 || year == 1938);
    if (!old && !RankingSeason.years(league, now).contains(year)) return;
    boolean rounds = league == League.WORLD && year == 1950;
    String title = league.label(d.english) + "   ·   " + BracketSeason.label(league, year);
    String action =
        rounds
            ? ui.t("按轮次查看", "Browse rounds")
            : league == League.NBA ? ui.t("季后赛对阵", "Playoff bracket") : ui.t("淘汰赛对阵", "Bracket");
    ui.action(
                Icon.BRACKET,
                title + "   ·   " + action,
                ui.t("查看赛季对阵与赛果", "View draw and results"),
                () ->
                    BracketView.open(
                        ui, league, year, rounds ? BracketView.ROUNDS : BracketView.TREE, ""))
            .subject =
        new Subject(league, null, null);
  }
}
