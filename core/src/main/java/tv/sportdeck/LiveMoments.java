package tv.sportdeck;

import java.util.*;

/** Foreground changes only. A cold load, stale snapshot or reconnection establishes a baseline. */
final class LiveMoments {
  static final class Notice {
    final Match game;
    final long at;
    final String zh, en;

    Notice(Match game, long at, String zh, String en) {
      this.game = game;
      this.at = at;
      this.zh = zh;
      this.en = en;
    }

    String title(boolean english) {
      return english ? en : zh;
    }
  }

  static final class Change {
    final Match from, to;
    final long at;

    Change(Match from, Match to, long at) {
      this.from = from;
      this.to = to;
      this.at = at;
    }

    int delta(int slot) {
      return to.scored() && from.scored() ? to.teamAt(slot).score - from.teamAt(slot).score : 0;
    }

    int goal() {
      if (to.nba() || !to.live() || !from.live() || to.period >= 5 || to.phase.contains("PENALT"))
        return -1;
      List<String> old = from.context.goals, next = to.context.goals;
      if (next.size() != old.size() + 1
          || !next.containsAll(old)
          || next.size() != to.home.score + to.away.score) return -1;
      for (int i = 0; i < 2; i++)
        if (delta(i) == 1 && delta(1 - i) == 0)
          for (String event : next)
            if (event.startsWith(to.teamAt(i).id + "/") && !old.contains(event)) return i;
      return -1;
    }
  }

  private final Map<String, Change> changes = new HashMap<>();

  Change recent(Match m, long now) {
    Change c = changes.get(m.key);
    return c != null && c.to == m && now >= c.at && now - c.at < ScoreMotion.HOLD ? c : null;
  }

  final List<Notice> entries = new ArrayList<>();
  private final EnumSet<League> ready = EnumSet.noneOf(League.class);
  private final Map<String, Long> warned = new HashMap<>();
  private final Map<String, Integer> leaders = new HashMap<>();
  private final Map<String, long[]> details = new HashMap<>();
  private long lastToast;
  private final Deck deck;

  LiveMoments(Deck d) {
    deck = d;
  }

  void resume() {
    ready.clear();
    changes.clear();
    details.clear();
    warned.clear();
    marks.clear();
    leaders.clear();
    lastToast = 0;
  }

  void failed(League l) {
    ready.remove(l);
    clear(l);
    Iterator<String> it = marks.keySet().iterator();
    while (it.hasNext()) if (it.next().startsWith(l.key + ":")) it.remove();
    leaders.clear();
  }

  boolean tracked(Match m) {
    return deck.library.match(m) || deck.favorite(m) || deck.library.pins.contains(m.key);
  }

  private void clear(League league) {
    Iterator<Change> it = changes.values().iterator();
    while (it.hasNext()) if (it.next().to.league == league) it.remove();
  }

  void change(League league, List<Match> next, long now) {
    if (now < deck.boards.fetched(league)) return;
    clear(league);
    if (!ready.add(league) && now - deck.boards.fetched(league) < 90000) {
      for (Match m : next) {
        Match before = deck.boards.match(m.key);
        if (before == null || (!m.live() && !before.live())) continue;
        if (!before.home.id.equals(m.home.id) || !before.away.id.equals(m.away.id)) continue;
        boolean goal =
            m.scored()
                && before.scored()
                && (m.home.score != before.home.score || m.away.score != before.away.score);
        if ((goal || before.live() && m.state == Match.State.FINAL)
            && !m.home.id.isEmpty()
            && !m.away.id.isEmpty()
            && !m.home.id.equals(m.away.id)
            && !deck.boards.stale(before, now)) changes.put(m.key, new Change(before, m, now));
        if (goal) {
          boolean correction = m.home.score < before.home.score || m.away.score < before.away.score;
          int previous = before.home.score - before.away.score,
              margin = m.home.score - m.away.score;
          if (previous == 0 && leaders.containsKey(m.key)) previous = leaders.get(m.key);
          boolean lead = previous * margin < 0;
          if (leaders.size() > 128) leaders.clear();
          if (correction || m.state == Match.State.FINAL) leaders.remove(m.key);
          else leaders.put(m.key, margin != 0 ? margin : previous);
          add(
              m,
              now,
              correction ? "比分更正" : lead ? "反超" : m.nba() ? "比分变化" : "比分更新",
              correction ? "Correction" : lead ? "Lead change" : "Score update",
              !m.nba() || lead || GameClock.close(m));
        }
        if (!m.context.cards.isEmpty() && !m.context.cards.equals(before.context.cards))
          red(m, now);
        if (m.phase.contains("PENALT") && !before.phase.contains("PENALT"))
          add(m, now, "点球大战", "Shootout", true);
        else if (!GameClock.close(before) && GameClock.close(m))
          add(m, now, "决胜时刻", "Close finish", true);
        else if (m.state == Match.State.FINAL) add(m, now, "完场", "Final", true);
        else if (before.halftime() && m.live() && !m.halftime())
          add(m, now, "比赛恢复", "Play resumed", true);
        else if (m.live() && !before.live()) add(m, now, "开赛", "Game started", true);
      }
    }
  }

  private void red(Match m, long now) {
    Long last = warned.get(m.key);
    if (last != null && now - last < 45000) return;
    if (warned.size() > 128) warned.clear();
    warned.put(m.key, now);
    add(m, now, "红牌更新", "Red card update", true);
  }

  void detail(Match m, Match.Detail info, long now) {
    if (!m.live() || !m.key.equals(info.key)) return;
    long[] prior = details.get(m.key);
    Match.Detail latest = deck.boards.details(m);
    if ((latest != null && latest.fetched > info.fetched)
        || (prior != null && prior[2] > info.fetched)) return;
    Analysis a = info.analysis;
    if (details.size() > 64) details.clear();
    details.put(m.key, new long[] {a.redCards, a.penalties, info.fetched});
    if (prior != null) {
      if (a.redCards > prior[0]) red(m, now);
      if (a.penalties > prior[1]) add(m, now, "点球事件", "Penalty update", true);
    }
    for (Match.Side side : info.sides)
      for (Match.Player p : side.players) {
        String key = m.league.sport() + "/p/" + p.id;
        String target = deck.library.goals.get(key);
        if (target == null || p.stats.length < 3) continue;
        int value = Milestone.progress(m.nba(), p, target);
        if (value < 0) continue;
        String id = m.key + "/" + key + "/" + target;
        if (marks.size() > 256) marks.clear();
        boolean reached = value >= Milestone.required(target);
        Boolean before = marks.put(id, reached);
        if (Boolean.FALSE.equals(before)
            && reached
            && prior != null
            && info.fetched - prior[2] < 90000)
          add(m, now, p.en + " 达成目标", p.en + " · Target reached", true);
      }
  }

  private final Map<String, Boolean> marks = new LinkedHashMap<>();

  private void add(Match m, long now, String zh, String en, boolean important) {
    if (!important) return;
    if (!entries.isEmpty()
        && entries.get(0).game.key.equals(m.key)
        && entries.get(0).at == now
        && entries.get(0).zh.equals("比分变化")) entries.remove(0);
    entries.add(0, new Notice(m, now, zh, en));
    if (entries.size() > 50) entries.remove(entries.size() - 1);
    if (!deck.library.alerts
        || deck.page == Deck.Page.HOME
            && deck.studio.screen == null
            && !deck.home.includes(m.league)
        || deck.library.muted.contains(m.key)
        || (!tracked(m) && !deck.hasTarget(m))
        || now - lastToast < 4500
        || deck.toastUntil > now
        || deck.studio.replaying()) return;
    lastToast = now;
    deck.message(
        m.teamAt(0).abbr
            + "  "
            + m.displayScore()
            + "  "
            + m.teamAt(1).abbr
            + "  ·  "
            + deck.tr(zh, en),
        now);
  }

  Match next(long now) {
    Match current = deck.hero();
    if (current == null) return null;
    List<Match> others = deck.others();
    if (others.isEmpty()) return current;
    if (!deck.library.smart) return others.get(0);
    if (GameClock.close(current) && !deck.boards.stale(current, now)) return current;
    int highest = -1;
    Match best = null;
    for (Match m : others) {
      if (!m.live() || deck.boards.stale(m, now)) continue;
      int rank = (GameClock.close(m) ? 100 : 0) + (tracked(m) ? 15 : 0) + (m.halftime() ? -30 : 30);
      if (rank > highest) {
        best = m;
        highest = rank;
      }
    }
    if (best != null) return best;
    if (current.live() && !deck.boards.stale(current, now)) return current;
    return others.get(0);
  }
}
