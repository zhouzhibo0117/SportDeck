package tv.sportdeck;

import java.io.*;
import java.util.*;

/** Only known team titles route to an edition, with each link gated by its actual payload. */
final class Championship implements Studio.Load {
  private final Subject champion;
  private final int year;

  Championship(Subject subject, int year) {
    champion = subject;
    this.year = year;
  }

  static Subject subject(Deck d, Directory.Entry e, Archive.Award award) {
    League l = League.of(award.competition);
    if (e.person() || l == null || d.catalog == null || l.basketball() != e.league.basketball())
      return null;
    String stamp = HonourList.year(award.years);
    for (DataIndex.Entry entry : d.catalog.champions(l))
      if (entry.year.equals(stamp) && entry.subject.team.id.equals(e.team.id)) return entry.subject;
    return null;
  }

  static void open(Deck d, Directory.Entry e, Archive.Award award) {
    Subject subject = subject(d, e, award);
    if (subject == null) return;
    int year = Integer.parseInt(HonourList.year(award.years));
    d.studio.read(Studio.View.TITLE_PATH, new Championship(subject, year));
    Studio.Screen screen = d.studio.screen;
    screen.game = null;
    screen.subject = subject;
    screen.league = subject.league;
    screen.year = year;
    d.studio.rebuild();
  }

  @Override
  public Explorer.Data load(Feed feed) throws IOException {
    League l = champion.league;
    Explorer.Data result = new Explorer.Data();
    if (BracketSeason.supports(l) && (l != League.NBA || year >= NbaPlayoffs.FIRST)) {
      try {
        Explorer.Data games = feed.explorer().rounds(l, year);
        result.partial = games.partial;
        for (Match game : games.games)
          if (game.league == l
              && BracketSeason.forGame(game) == year
              && game.state == Match.State.FINAL
              && game.scored()) result.games.add(game);
      } catch (IOException ex) {
        result.partial = true;
      }
    }
    if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
    try {
      if (feed.squads() != null
          && RankingSeason.years(l, System.currentTimeMillis()).contains(year))
        for (Match.Player person : feed.squads().participants(l, champion.team, year))
          result.people.add(new Subject(l, champion.team, person));
    } catch (IOException ex) {
      result.partial = true;
    }
    if (result.partial && result.people.isEmpty() && result.games.isEmpty())
      throw new IOException("Season records unavailable");
    return result;
  }

  private static boolean championship(String stage) {
    return stage.equals("final")
        || stage.equals("finals")
        || stage.equals("nba-finals")
        || stage.equals("mls-cup");
  }

  static void build(Studio ui, Studio.Screen s) {
    ui.title = ui.t("夺冠回顾", "Title history");
    if (!(s.query instanceof Championship)) return;
    Championship request = (Championship) s.query;
    Subject who = request.champion;
    ui.caption =
        who.team.name(ui.d.english) + "   ·   " + RankingSeason.label(who.league, request.year);
    if (s.data == null) return;
    for (Match game : s.data.games) {
      if (game.league != who.league || !ViewerPlayback.hidden(ui.d, game)) continue;
      ui.title = ui.t("防剧透", "Scores hidden");
      ui.caption = RankingSeason.label(who.league, request.year);
      ui.action(
          Icon.SHIELD,
          ui.t("本届对阵已隐藏", "Tournament results hidden"),
          ui.t("观赛设置", "Viewing options"),
          () -> ViewerPlayback.menu(ui.d, game));
      return;
    }
    String team = who.team.id;
    if (s.data.tree == null) s.data.tree = new Bracket(who.league, s.data.games, s.data.partial);
    List<Match> route = new ArrayList<>();
    for (Match game : s.data.games)
      if (game.league == who.league
          && BracketSeason.forGame(game) == request.year
          && (team.equals(game.home.id) || team.equals(game.away.id))) route.add(game);
    Collections.sort(route, (a, b) -> Long.compare(a.start, b.start));
    String loaded = ui.t("已载入 " + route.size() + " 场",
        route.size() + (route.size() == 1 ? " game loaded" : " games loaded"));
    for (Bracket.Tie tie : s.data.tree.ties) {
      if (!tie.has(team)
          || !championship(tie.stage)
          || tie.edition != request.year
          || !route.containsAll(tie.games)
          || !tie.winner.isEmpty() && !team.equals(tie.winner)) continue;
      Studio.Row row = ui.row(
          Icon.CUP,
          ui.t("决赛", "Final"),
          ui.pair(tie.game),
          tie.result(ui.d.english),
          () -> BracketView.recorded(ui, s, tie.games, tie.stage));
      KnockoutVisuals.title(row, tie, loaded);
    }
    if (!route.isEmpty())
      ui.action(
          Icon.BRACKET,
          ui.t("晋级之路", "Route to the title"),
          loaded,
          () -> BracketView.recorded(ui, s, route, ""));
    if (!s.data.people.isEmpty())
      ui.action(
          Icon.JERSEY,
          ui.t("当季阵容", "Season roster"),
          who.league.basketball() ? ui.t("常规赛出场名单", "Regular-season participants") : ui.caption,
          () -> request.roster(ui.d, s.data));
    if (s.data.partial)
      ui.action(
          Icon.SYNC,
          ui.t("部分资料未取得", "Partial coverage"),
          ui.t("确定重试", "OK to retry"),
          () -> {
            s.due = 0;
            s.error = false;
            ui.rebuild();
          });
    else if (ui.rows.isEmpty())
      ui.info(Icon.INFO, ui.t("暂无夺冠历程", "No title run details available"), ui.caption, "");
  }

  private void roster(Deck d, Explorer.Data snapshot) {
    Directory.Entry before = d.directory.current;
    ProfilePeriod.visit(d, champion, year);
    Directory.Entry e = d.directory.current;
    if (e == null || e == before) return;
    Archive.Roster roster = new Archive.Roster();
    roster.year = RankingSeason.provider(champion.league, year);
    roster.record = "";
    for (Subject s : snapshot.people)
      if (s.player != null && s.league == champion.league && champion.team.id.equals(s.team.id))
        roster.players.add(s.player);
    if (!roster.players.isEmpty()) {
      e.roster = roster;
      e.loaded.add("roster");
    }
    e.tab = 3;
  }
}
