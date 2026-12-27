package tv.sportdeck;

import java.util.*;
import org.json.JSONArray;

/** Edition-bound interests. Expiry never edits a permanent follow, favourite or reminder. */
final class ShortFollow {
  final League league;
  final int year;
  final String round, team;
  final long start;
  boolean expired;

  ShortFollow(Match m, String round, String team) {
    this(m.league, m.context.year, round, team, m.start, false);
  }

  private ShortFollow(League l, int y, String r, String t, long start, boolean expired) {
    league = l;
    year = y;
    round = r;
    team = t;
    this.start = start;
    this.expired = expired;
  }

  String key() {
    return league.key + "/" + year + "/" + round + "/" + team;
  }

  private static String round(Match m) {
    if (m.context.week > 0 && !BracketSeason.knockout(m)) return "week-" + m.context.week;
    String stage = m.context.stage;
    return BracketSeason.knockout(m)
            && !stage.endsWith("post-season")
            && !stage.isEmpty()
            && stage.matches("[a-z0-9-]{1,70}")
        ? stage
        : "";
  }

  boolean includes(Match m) {
    if (m.league != league || m.context.year != year) return false;
    if (!team.isEmpty()) return team.equals(m.home.id) || team.equals(m.away.id);
    return round.isEmpty() || round.equals(round(m));
  }

  boolean finished(Deck d) {
    boolean later = false, open = false;
    for (Match m : d.boards.games(league)) {
      if (m.context.year != year || m.start < start || ViewerPlayback.hidden(d, m)) continue;
      if (m.state != Match.State.FINAL) {
        if (includes(m) && m.state != Match.State.CANCELLED) open = true;
        if (!m.live()) continue;
      }
      if (!round.isEmpty() && !round(m).isEmpty() && !round.equals(round(m))) {
        String other = round(m);
        if (round.startsWith("week-") && other.startsWith("week-")) {
          if (Integer.parseInt(other.substring(5)) > Integer.parseInt(round.substring(5)))
            later = true;
        } else if (level(other) > level(round) && level(round) > 0) later = true;
      }
      if (m.state != Match.State.FINAL || !m.scored()) continue;
      boolean finalRound = Qualification.titleRound(m.context.stage);
      if (!finalRound && (team.isEmpty() || !includes(m) || m.context.stage.contains("play-in")))
        continue;
      String winner = Qualification.forGame(d, m).winner;
      if (!winner.isEmpty() && (finalRound || !winner.equals(team))) return true;
    }
    return later && !open;
  }

  private static int level(String name) {
    String label = name.replaceFirst("^(east|west)-", "");
    if (label.equals("first-round") || label.equals("round-of-32")) return 1;
    if (label.equals("round-of-16")) return 2;
    if (label.equals("quarterfinals")) return 3;
    if (label.equals("semifinals")) return 4;
    if (name.equals("east-finals") || name.equals("west-finals")) return 5;
    return Qualification.titleRound(label) ? 6 : 0;
  }

  JSONArray encode() {
    return new JSONArray().put(league.key).put(year).put(round).put(team).put(start).put(expired);
  }

  static ShortFollow decode(JSONArray a) {
    if (a == null) return null;
    League l = League.of(a.optString(0));
    int year = a.optInt(1);
    String stage = a.optString(2), id = a.optString(3);
    if (l == null
        || year < 1900
        || year > 2100
        || !stage.matches("[a-z0-9-]{0,70}")
        || stage.startsWith("week-") && !stage.matches("week-[1-9][0-9]?")
        || !id.matches("[0-9]{0,16}")
        || !stage.isEmpty() && !id.isEmpty()) return null;
    return new ShortFollow(l, year, stage, id, a.optLong(4), a.optBoolean(5));
  }

  private String label(Deck d) {
    if (!team.isEmpty()) {
      String name = "";
      for (Match m : d.boards.games(league))
        for (int side = 0; side < 2; side++)
          if (m.team(side).id.equals(team)) name = m.team(side).name(d.english);
      if (name.isEmpty() && d.catalog != null)
        name = d.catalog.get(league.sport() + "." + team, d.english ? 2 : 1, "");
      return d.tr("追到本队出局", "Until eliminated") + "   ·   " + (name.isEmpty() ? "#" + team : name);
    }
    if (round.isEmpty()) return d.tr("追到决赛", "Through the final");
    String text =
        round.startsWith("week-")
            ? d.tr("第 " + round.substring(5) + " 轮", "Week " + round.substring(5))
            : RoundName.name(round, d.english);
    return d.tr("只追本轮", "This round only") + "   ·   " + text;
  }

  private static boolean cup(Match m) {
    return BracketSeason.supports(m.league)
        && !BracketSeason.qualifiers(m.league)
        && (!m.nba() || BracketSeason.knockout(m));
  }

  private static boolean valid(Match m) {
    return m.context.year >= 1900
        && m.context.year <= 2100
        && (cup(m) || !round(m).isEmpty())
        && m.state != Match.State.CANCELLED;
  }

  static void options(Studio u, Match m) {
    if (!valid(m)) return;
    u.action(
        Icon.CLOCK,
        u.t("临时关注", "Temporary follows"),
        u.t("只订本轮、球队或本届杯赛", "Choose a round, team or tournament"),
        () ->
            MatchExtras.open(
                u.d,
                (ui, screen) -> {
                  ui.title = ui.t("临时关注", "Temporary follows");
                  ui.caption = ui.pair(m);
                  if (!round(m).isEmpty()) offer(ui, new ShortFollow(m, round(m), ""));
                  if (cup(m)) {
                    for (int i = 0; i < 2; i++) {
                      String id = m.teamAt(i).id;
                      if (id.matches("[0-9]{1,16}")) offer(ui, new ShortFollow(m, "", id));
                    }
                    offer(ui, new ShortFollow(m, "", ""));
                  }
                  ui.action(
                      Icon.STAR,
                      ui.t("管理临时关注", "Temporary follows"),
                      ui.t("保留原有长期关注", "Permanent follows stay unchanged"),
                      () -> manage(ui.d));
                },
                0));
  }

  private static void offer(Studio u, ShortFollow candidate) {
    Map<String, ShortFollow> items = u.d.library.extras.follows;
    ShortFollow current = items.get(candidate.key());
    boolean active = current != null && !current.expired;
    String help =
        active
            ? u.t("取消这一项", "Cancel this subscription")
            : candidate.finished(u.d)
                ? u.t("已到期 · 选择下一场续订", "Ended · Choose another game to renew")
                : !candidate.team.isEmpty()
                    ? u.t("淘汰赛出局或决赛结束时到期", "Ends on knockout elimination or final")
                    : u.t("确认订阅 · 仅在赛果明确后自动到期", "OK to follow · Ends on confirmed results");
    u.row(
        Icon.CLOCK,
        candidate.label(u.d),
        help,
        active ? u.t("已订阅", "Following") : "",
        () -> {
          if (active) {
            items.remove(candidate.key());
            change(u);
          } else if (candidate.finished(u.d)) renew(u, candidate);
          else add(u, candidate);
        });
  }

  private static void change(Studio u) {
    u.d.changed = true;
    u.d.reconcile(System.currentTimeMillis());
  }

  private static void add(Studio u, ShortFollow item) {
    Map<String, ShortFollow> items = u.d.library.extras.follows;
    if (items.size() >= 32 && !items.containsKey(item.key())) {
      u.d.message(u.t("请先清理临时关注", "Remove a subscription first"), System.currentTimeMillis());
      return;
    }
    items.put(item.key(), item);
    change(u);
  }

  private static void renew(Studio u, ShortFollow old) {
    Deck d = u.d;
    d.menu.start(Icon.CLOCK, u.t("选择续订范围", "Choose renewal"));
    Set<String> seen = new HashSet<>();
    for (Match m : d.boards.games(old.league)) {
      if (!valid(m) || m.state != Match.State.PRE && !m.live() || m.start <= old.start) continue;
      if (!old.team.isEmpty() && !old.team.equals(m.home.id) && !old.team.equals(m.away.id))
        continue;
      if (!old.round.isEmpty() && round(m).isEmpty()) continue;
      ShortFollow next = new ShortFollow(m, old.round.isEmpty() ? "" : round(m), old.team);
      if (next.key().equals(old.key()) || !seen.add(next.key()) || next.finished(d)) continue;
      d.menu
          .add(
              next.label(d),
              () -> {
                d.library.extras.follows.remove(old.key());
                add(u, next);
              })
          .detail(Dates.stamp(m.start, d.english) + "  ·  " + u.pair(m));
    }
    if (!d.menu.active()) d.menu.add(u.t("暂无可续订的赛程", "No eligible fixture yet"), () -> {});
  }

  static void manage(Deck d) {
    MatchExtras.open(
        d,
        (u, s) -> {
          u.title = u.t("临时关注", "Temporary follows");
          u.caption = u.t("只影响本次订阅", "Separate from permanent follows");
          for (ShortFollow f : d.library.extras.follows.values()) {
            String edition =
                BracketSeason.split(f.league)
                    ? BracketSeason.label(f.league, f.year + 1)
                    : f.league == League.NBA ? BracketSeason.label(f.league, f.year) : "" + f.year;
            String note = f.league.label(d.english) + "   ·   " + edition;
            u.row(
                Icon.CLOCK,
                f.label(d),
                note,
                f.expired ? u.t("已到期", "Ended") : u.t("生效中", "Active"),
                () -> {
                  d.menu.start(Icon.CLOCK, f.label(d));
                  if (f.expired) d.menu.add(Icon.SYNC, u.t("续订", "Renew"), () -> renew(u, f));
                  d.menu.add(
                      Icon.DELETE,
                      u.t("移除临时关注", "Remove subscription"),
                      () -> {
                        d.library.extras.follows.remove(f.key());
                        change(u);
                      });
                });
          }
          if (u.rows.isEmpty())
            u.info(
                Icon.INFO,
                u.t("暂无临时关注", "No subscriptions"),
                u.t("从比赛中心的本场解读添加", "Add one from Game insights in Match center"),
                "");
        },
        0);
  }
}
