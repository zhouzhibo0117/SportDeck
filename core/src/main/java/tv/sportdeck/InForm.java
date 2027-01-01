package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/**
 * A timestamped sample of the loaded board, box scores and latest table. The viewer can refresh
 * this sample without leaving the grid. Background callbacks cannot move a selected profile.
 */
final class InForm {
  static final int COLUMNS = 4, COUNT = 8;
  private static final long WEEK = 7L * 86400000L;
  private final Deck d;
  private final Classics index;
  final Pick[] picks = new Pick[COUNT];
  int cursor;
  private int column;
  long at;
  Leaders leaders;

  static final class Pick {
    final Subject who;
    final Match game;
    final boolean classic;
    final Rankings ranking;
    final Rankings.Page group;
    final int rank;
    final long stamp;

    Pick(Subject who, Match game, boolean classic, long stamp) {
      this.who = who;
      this.game = game;
      this.classic = classic;
      ranking = null;
      group = null;
      rank = 0;
      this.stamp = stamp;
    }

    Pick(Subject who, Rankings ranking, Rankings.Page group, int rank) {
      this.who = who;
      this.ranking = ranking;
      this.group = group;
      this.rank = rank;
      game = null;
      classic = false;
      stamp = 0;
    }

    String source(Deck d) {
      if (ranking != null)
        return d.tr("排行榜", "Leaders") + (ranking.season.isEmpty() ? "" : "  ·  " + ranking.season);
      if (game.live())
        return d.tr("赛中快照", "Live snapshot") + "  ·  " + Dates.format(stamp, "HH:mm");
      return (classic ? d.tr("经典", "Classic") : d.tr("赛果", "Final"))
          + "  ·  "
          + Dates.full(game.start, d.english);
    }

    String note(Deck d) {
      if (ViewerPlayback.hidden(d, game)) return d.tr("已隐藏", "Hidden");
      if (ranking != null) {
        String title = group.title(d.english);
        if (title.isEmpty()) title = ranking.metric.title(d.english, ranking.league);
        return title + "   #" + rank;
      }
      if (who.player != null) return ProfileLabels.spoken(ProfileLabels.box(who), d.english);
      String value =
          game.teamAt(0).scoreLabel(d.english)
              + "   "
              + game.displayScore()
              + "   "
              + game.teamAt(1).scoreLabel(d.english);
      if (game.home.pens >= 0 && game.away.pens >= 0) value += "   ·   " + game.status(d.english);
      return value;
    }

    String key() {
      return who.key + "/" + (game == null ? who.league.key + "/" + ranking.metric : game.key);
    }
  }

  InForm(Deck d, Classics index, long now) {
    this.d = d;
    this.index = index;
    sample(now);
  }

  private static int count(String value) {
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException ignored) {
      return -1;
    }
  }

  private boolean standout(Subject s) {
    Match.Player p = s.player;
    if (p.stats.length < 3 || !s.valid() || p.en.isEmpty() || p.en.equals("–")) return false;
    boolean nba = s.league.basketball();
    int x = count(p.stats[0]), y = count(p.stats[1]), z = count(p.stats[2]);
    if (x < 0 || y < 0 || z < 0 || x > s.team.score) return false;
    return nba ? x >= 20 || y >= 10 || z >= 10 : x > 0 || y > 0;
  }

  private static boolean ahead(Match.Team team, Match.Team rival) {
    return team.score > rival.score
        || team.score == rival.score && team.pens > rival.pens && rival.pens >= 0;
  }

  private void games(List<Pick> picks) {
    for (Match m : ViewerPlayback.games(d)) {
      if (!d.discover.accepts(m)
          || !m.scored()
          || m.start > at
          || at - m.start > WEEK
          || !m.live() && m.state != Match.State.FINAL
          || m.live() && d.boards.stale(m, at)) continue;
      Match.Detail detail = d.boards.details(m);
      for (int side = 0; side < 2; side++) {
        Match.Team team = m.team(side), rival = m.team(1 - side);
        Subject club = new Subject(m.league, team, null);
        if (!club.valid()) continue;
        if (ahead(team, rival)) picks.add(new Pick(club, m, false, d.boards.fetched(m.league)));
        if (detail == null
            || !m.key.equals(detail.key)
            || detail.fetched < m.start
            || detail.fetched > at
            || m.live() && at - detail.fetched > 60000) continue;
        for (Match.Player p : detail.sides[side].players) {
          Subject player = new Subject(m.league, team, p);
          if (standout(player)) picks.add(new Pick(player, m, false, detail.fetched));
        }
      }
    }
  }

  private void loadedRanking(List<Pick> picks) {
    Browse b = d.browse;
    Rankings r = b.ranking;
    if (r == null
        || b.season != 0
        || r.edition != 0
        || b.failed > 0
        || b.received <= 0
        || at < b.received
        || at - b.received > 3600000
        || b.league != r.league
        || b.metric() != r.metric
        || !d.discover.acceptsLeague(r.league)) return;
    appendLeaders(picks, r);
  }

  private static void appendLeaders(List<Pick> picks, Rankings r) {
    int metric = r.league.basketball() ? Rankings.Metric.forLeague(r.league).indexOf(r.metric) : 1;
    if (metric < 0) return;
    for (Rankings.Page group : r.pages)
      for (Rankings.Row row : group.rows) {
        if (row.rank < 1
            || row.rank > 3
            || row.team == null
            || row.team.en.equals("–")
            || (r.metric == Rankings.Metric.TABLE) != (row.athlete == null)) continue;
        if (row.athlete == null
            && (row.cells.length < 2 || count(row.cells[0]) <= 0 && count(row.cells[1]) <= 0))
          continue;
        if (row.athlete != null
            && (row.cells.length <= metric || !row.cells[metric].matches("[0-9]+([.][0-9]+)?")))
          continue;
        Subject s = new Subject(r.league, row.team, row.athlete);
        if (s.valid() && new Subject(r.league, row.team, null).valid())
          picks.add(new Pick(s, r, group, row.rank));
      }
  }

  /** One request per eligible sport and sample. A new sample invalidates outstanding replies. */
  final class Leaders {
    final EnumSet<League> pending = EnumSet.noneOf(League.class);
    boolean started;
    private final List<Pick> candidates = new ArrayList<>();

    Leaders() {
      for (int i = COLUMNS; i < COUNT; i++) {
        if (picks[i] != null && !picks[i].classic) continue;
        if (d.discover.acceptsLeague(League.NBA)) pending.add(League.NBA);
        if (d.discover.acceptsLeague(League.PREMIER)) pending.add(League.PREMIER);
        break;
      }
    }

    void received(League league, Rankings ranking) {
      if (leaders != this || !pending.remove(league)) return;
      if (ranking != null) {
        List<Pick> items = new ArrayList<>();
        appendLeaders(items, ranking);
        candidates.addAll(0, items);
      }
      fill();
    }

    void fill() {
      if (candidates.isEmpty()) return;
      // While the second sport is loading, reserve half the row for its leaders.
      int limit = pending.isEmpty() ? COLUMNS : COLUMNS / 2;
      Set<String> seen = new HashSet<>();
      for (int i = COLUMNS; i < COUNT; i++) {
        if (picks[i] == null) continue;
        if (!picks[i].classic) limit--;
        if (!picks[i].classic || cursor == i) seen.add(picks[i].who.key);
      }
      for (Pick candidate : candidates) {
        if (limit <= 0) return;
        if (!seen.add(candidate.who.key)) continue;
        int slot = -1;
        for (int i = COLUMNS; i < COUNT; i++) {
          if (i == cursor || picks[i] != null && !picks[i].classic) continue;
          if (slot < 0 || picks[i] == null || picks[i].who.key.equals(candidate.who.key)) slot = i;
        }
        if (slot < 0) return;
        picks[slot] = candidate;
        limit--;
      }
    }
  }

  private void sample(long now) {
    at = now;
    Arrays.fill(picks, null);
    List<Pick> pool = new ArrayList<>();
    games(pool);
    loadedRanking(pool);
    Collections.shuffle(pool);
    List<Pick> archive = new ArrayList<>();
    for (Classics.Entry e : index.entries) {
      Match m = e.game;
      if (!d.discover.accepts(m) || ViewerPlayback.hidden(d, m)) continue;
      for (Subject item : e.cards) {
        boolean winner = ahead(item.team, item.team == m.home ? m.away : m.home);
        if (item.player == null ? winner : standout(item))
          archive.add(new Pick(item, m, true, m.start));
      }
    }
    Collections.shuffle(archive);
    pool.addAll(archive);
    Set<String> seen = new HashSet<>();
    int team = 0, player = COLUMNS;
    for (Pick item : pool) {
      if (!seen.add(item.who.key)) continue;
      if (item.who.player == null) {
        if (team < COLUMNS) picks[team++] = item;
      } else if (player < COUNT) picks[player++] = item;
      if (team == COLUMNS && player == COUNT) break;
    }
    leaders = new Leaders();
  }

  boolean refreshing() {
    return leaders.started && !leaders.pending.isEmpty();
  }

  String coverage() {
    if (refreshing())
      return d.tr("正在更新球员榜单…", "Updating player leaders…");
    int classic = 0, leaders = 0;
    for (Pick p : picks) {
      if (p == null) return d.tr("部分比赛已隐藏", "Some games are hidden");
      if (p.classic) classic++;
      else if (p.ranking != null) leaders++;
    }
    int recent = COUNT - classic - leaders;
    if (classic == COUNT)
      return d.tr("暂无近期记录，推荐经典场次中的出色表现", "No recent records. Showing classic performances.");
    String message =
        recent == 0 ? "" : d.tr("近七天 " + recent + " 项", recent + " from the last 7 days");
    if (leaders > 0)
      message +=
          (message.isEmpty() ? "" : "     ·     ")
              + d.tr("榜单前三 " + leaders + " 项", leaders + " from the top three");
    if (classic > 0)
      message +=
          "     ·     "
              + d.tr("经典回顾 " + classic + " 项", classic + (classic == 1 ? " classic" : " classics"));
    return message;
  }

  String label(int i) {
    if (i < 0) return d.tr("刷新推荐", "Refresh picks");
    Pick p = picks[i];
    if (p == null || ViewerPlayback.hidden(d, p.game)) {
      String hidden = d.tr("防剧透 · 已隐藏", "Spoilers hidden");
      return p != null && p.who.player == null
          ? hidden + "  " + Dates.full(p.game.start, d.english) + "  " + d.studio.pair(p.game)
          : hidden;
    }
    return p.who.name(d.english)
        + "  "
        + p.who.meta(d.english)
        + "  "
        + p.source(d)
        + "  "
        + p.note(d);
  }

  static int left(int i) {
    return 88 + 442 * (i % COLUMNS);
  }

  static int top(int i) {
    return i < COLUMNS ? 302 : 658;
  }

  void controls(SpokenControls c) {
    c.button(
        label(-1),
        1508,
        177,
        324,
        65,
        !d.navigation && cursor < 0,
        () -> {
          d.navigation = false;
          cursor = -1;
        });
    c.identify("form/refresh");
    for (int i = 0; i < COUNT; i++) {
      int target = i;
      c.button(
          label(i),
          left(i),
          top(i),
          418,
          279,
          !d.navigation && cursor == i,
          () -> {
            d.navigation = false;
            cursor = target;
          });
      c.identify("form/" + (picks[i] == null ? "hidden/" + i : picks[i].key()));
    }
  }

  void input(Deck.Key key, long now) {
    int previous = cursor;
    if (key == NEXT || key == PREV || cursor < 0 && key == OK) sample(now);
    else if (cursor < 0) {
      if (key == DOWN) cursor = column;
    } else if (key == UP) {
      column = cursor % COLUMNS;
      cursor = Math.max(-1, cursor - COLUMNS);
    } else if (key == DOWN && cursor < COLUMNS) cursor += COLUMNS;
    else if (key == LEFT && cursor % COLUMNS > 0) cursor--;
    else if (key == RIGHT && cursor % COLUMNS < COLUMNS - 1) cursor++;
    else if (picks[cursor] == null || ViewerPlayback.hidden(d, picks[cursor].game)) return;
    else if (key == OK) d.visit(picks[cursor].who);
    else if (key == STAR) d.studio.toggle(picks[cursor].who);
    if (previous != cursor) leaders.fill();
  }
}
