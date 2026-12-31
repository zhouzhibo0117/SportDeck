package tv.sportdeck;

import java.io.IOException;
import java.util.*;

/**
 * One row per competition/event, with the next fixture per interest and explicit roster evidence.
 */
final class FollowRecap implements MatchExtras.Page {
  private final long now, leftAt;
  private final Map<String, Match> matches = new LinkedHashMap<>();
  private final Set<String> future = new LinkedHashSet<>();

  FollowRecap(Deck d, long now) {
    this.now = now;
    ExtraPreferences history = d.library.extras;
    leftAt = history.left <= now ? history.left : 0;
    List<Match> games = new ArrayList<>(d.boards.games());
    Collections.sort(games, (a, b) -> Long.compare(b.start, a.start));
    for (Match m : games) {
      if (m.state != Match.State.FINAL || !m.scored() || m.start <= 0 || m.start > now) continue;
      if (m.start < leftAt && !history.pending.contains(m.key)) continue;
      if (d.favorite(m)
          || d.library.match(m)
          || history.pending.contains(m.key)
          || expired(history, m)) matches.put(m.key, m);
    }
    Collections.reverse(games);
    Set<String> found = new HashSet<>();
    for (Match m : games) {
      if (m.state != Match.State.PRE || m.start <= now) continue;
      boolean accept = d.favorite(m);
      for (Subject s : d.library.following.values())
        if (interested(d, s, m) && found.add(s.key)) accept = true;
      for (ShortFollow f : history.follows.values())
        if (!f.expired && f.includes(m) && found.add(f.key())) accept = true;
      if (accept) {
        matches.put(m.key, m);
        future.add(m.key);
      }
    }
  }

  private boolean expired(ExtraPreferences history, Match m) {
    for (ShortFollow f : history.follows.values())
      if (f.expired && f.includes(m) && m.start >= f.start) return true;
    return false;
  }

  private static boolean interested(Deck d, Subject s, Match m) {
    if (s.player == null && s.team == null) return s.league == m.league;
    if (s.league.basketball() != m.nba()) return false;
    if (m.key.equals(d.library.nextGames.get(s.key))) return true;
    return s.team != null
        && !s.team.id.isEmpty()
        && (s.team.id.equals(m.away.id) || s.team.id.equals(m.home.id));
  }

  private List<Subject> players(Deck d, Match m) {
    List<Subject> result = new ArrayList<>();
    for (Subject s : d.library.following.values())
      if (s.player != null && interested(d, s, m)) result.add(s);
    return result;
  }

  static void show(Deck d, long now) {
    FollowRecap summary = new FollowRecap(d, now);
    Studio.Screen s = MatchExtras.open(d, summary, 0);
    List<Match> needed = new ArrayList<>();
    for (Match m : summary.matches.values()) {
      if (m.state != Match.State.FINAL
          || ViewerPlayback.hidden(d, m)
          || summary.players(d, m).isEmpty()
          || d.boards.details(m) != null) continue;
      needed.add(m);
      if (needed.size() == 4) break;
    }
    if (!needed.isEmpty()) {
      s.query =
          feed -> {
            Explorer.Data data = new Explorer.Data();
            for (Match m : needed) {
              if (Thread.currentThread().isInterrupted()) throw new IOException("Cancelled");
              try {
                Match.Detail detail = feed.detail(m);
                if (detail != null && m.key.equals(detail.key)) data.recap.put(m.key, detail);
              } catch (IOException | RuntimeException ignored) {
                // One failed lineup must not erase the other games.
              }
            }
            if (data.recap.isEmpty()) throw new IOException("Missing lineups");
            return data;
          };
      d.studio.rebuild();
    }
  }

  static Appearances.Status status(Match m, Match.Detail detail, Subject s) {
    if (s.player == null
        || detail == null
        || !m.key.equals(detail.key)
        || s.league.basketball() != m.nba()) return Appearances.Status.UNKNOWN;
    for (int side = 0; side < 2; side++)
      if (s.team != null && m.team(side).id.equals(s.team.id))
        return detail.sides[side].appearances.status(s.player.id);
    for (Match.Side side : detail.sides) {
      Appearances.Status state = side.appearances.status(s.player.id);
      if (state == Appearances.Status.PLAYED || state == Appearances.Status.UNUSED) return state;
    }
    return Appearances.Status.UNKNOWN;
  }

  private final Map<String, Integer> pages = new HashMap<>();

  public boolean move(Studio u, Studio.Screen s, int dx) {
    Studio.Row row = u.selected();
    if (row == null
        || row.game == null
        || row.aside == null
        || ViewerPlayback.hidden(u.d, row.game)) return false;
    int total = (players(u.d, row.game).size() + 5) / 6;
    if (total < 2) return false;
    String key = row.game.key;
    pages.put(key, Deck.wrap(page(key) + dx, total));
    return true;
  }

  private int page(String key) {
    Integer page = pages.get(key);
    return page == null ? 0 : page;
  }

  public void build(Studio u, Studio.Screen s) {
    Deck d = u.d;
    ExtraPreferences history = d.library.extras;
    u.title = u.t("我错过了什么", "While you were away");
    u.caption =
        leftAt > 0
            ? u.t("上次离开  ", "Last exit  ") + Dates.stamp(leftAt, d.english)
            : u.t("首次查看 · 已载入的比赛", "First visit · Loaded games");
    for (Match original : matches.values()) {
      Match m = d.boards.match(original.key);
      if (m == null || m.state != original.state || future.contains(m.key) && m.start <= now)
        continue;
      if (m.state == Match.State.FINAL && !m.scored()) continue;
      Match current = m;
      boolean next = future.contains(m.key), hidden = ViewerPlayback.hidden(d, m);
      List<Subject> people = hidden || next ? Collections.emptyList() : players(d, m);
      Match.Detail v = null;
      StringBuilder note = new StringBuilder();
      if (hidden) note.append(u.t("揭晓后查看", "Reveal to view"));
      else if (!next) {
        v = d.boards.details(m);
        if (v == null && s.data != null) v = d.library.playback.detail(m, s.data.recap.get(m.key));
        for (Subject player : people) {
          if (note.length() > 0) note.append("   ·   ");
          note.append(player.name(d.english))
              .append("  ")
              .append(status(m, v, player).label(d.english));
        }
      }
      if (note.length() == 0)
        note.append(m.league.label(d.english))
            .append("   ·   ")
            .append(Dates.stamp(m.start, d.english));
      Studio.Row r =
          u.row(
              next ? Icon.CLOCK : Icon.HISTORY,
              (next ? u.t("下一场   ", "Next   ") : "") + u.pair(m),
              note.toString(),
              hidden
                  ? u.t("已隐藏", "Hidden")
                  : next ? Dates.format(m.start, "HH:mm") : m.displayScore(),
              () -> d.visit(current));
      if (!hidden) r.game = m;
      FollowPanels.recap(r, m, people, v, pages);
    }
    if (u.rows.isEmpty())
      u.info(
          Icon.INFO,
          u.t("暂无比赛记录", "No games available"),
          u.t("仅查看已载入的赛程和赛果", "Coverage limited to the loaded schedule"),
          "");
    u.action(
        Icon.SYNC,
        u.t("重新汇总", "Refresh recap"),
        u.t("仅限已载入的比赛 · 未取得名单时标为未知", "Loaded games only · Missing lineups are unknown"),
        () -> {
          u.back();
          show(d, System.currentTimeMillis());
        });
    u.action(
        Icon.CLOCK,
        u.t("管理临时关注", "Temporary follows"),
        u.t("到期、续订或移除", "Expiry, renewal and removal"),
        () -> ShortFollow.manage(d));
    if (history.left > 0)
      u.action(
          Icon.DELETE,
          u.t("清除离开记录", "Clear exit history"),
          u.t("保留关注和收藏", "Keeps follows and favourites"),
          () -> {
            history.left = 0;
            history.pending.clear();
            d.changed = true;
            u.back();
            show(d, now);
          });
  }
}
