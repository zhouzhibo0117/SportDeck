package tv.sportdeck;

import static tv.sportdeck.ViewerPlayback.*;

import java.util.*;

/** Foreground changes only. A cold load, stale snapshot or reconnection establishes a baseline. */
final class LiveMoments {
  static final class Notice {
    final Match game;
    final long at;
    final String zh, en;
    final int type;
    int scoreRaised = -1;
    private Icon mark;

    Icon icon() {
      return mark == null ? MomentBanner.icon(type) : mark;
    }

    Notice(Match game, long at, String zh, String en, int type) {
      this.type = type;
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

    long expires() {
      return at + ScoreMotion.duration(delta(0), delta(1));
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

  private final Deque<Change> pendingChanges = new ArrayDeque<>();
  private final Deque<Notice> pending = new ArrayDeque<>();
  private final Map<String, Long> corrections = new LinkedHashMap<>();
  private final Map<String, Change> changes = new HashMap<>();

  // Kickoff has no score delta and must not drive the existing scoreboard or goal net.
  private final Map<String, Change> starts = new HashMap<>();

  Change crest(Match m, long now) {
    if (ViewerPlayback.hidden(deck, m) || deck.library.playback.delayed(m)) return null;
    Long correction = corrections.get(m.key);
    if (correction != null && now - correction < 45000) return null;
    Change start = starts.get(m.key);
    if (start != null && start.to == m && now >= start.at && now < start.expires()) return start;
    return recent(m, now);
  }

  Change recent(Match m, long now) {
    if (ViewerPlayback.hidden(deck, m)) return null;
    Change c = changes.get(m.key);
    return c != null && c.to == m && now >= c.at && now < c.expires() ? c : null;
  }

  final List<Notice> entries = new ArrayList<>();
  private final EnumSet<League> ready = EnumSet.noneOf(League.class);
  private final Map<String, Long> warned = new HashMap<>();
  private final Map<String, Integer> leaders = new HashMap<>();
  private final Map<String, long[]> details = new HashMap<>();
  private long lastToast, bannerUntil;
  private Notice latest;
  private String bannerText;

  Notice banner() {
    return latest != null && bannerUntil == deck.toastUntil && bannerText.equals(deck.toast)
        ? latest
        : null;
  }

  private final Deck deck;

  LiveMoments(Deck d) {
    deck = d;
  }

  void resume() {
    ready.clear();
    pending.clear();
    pendingChanges.clear();
    corrections.clear();
    changes.clear();
    starts.clear();
    details.clear();
    warned.clear();
    marks.clear();
    leaders.clear();
    lastToast = 0;
  }

  void failed(League l) {
    ready.remove(l);
    for (Iterator<Notice> it = pending.iterator(); it.hasNext(); )
      if (it.next().game.league == l) it.remove();
    for (Iterator<Change> it = pendingChanges.iterator(); it.hasNext(); )
      if (it.next().to.league == l) it.remove();
    clear(l);
    Iterator<String> it = marks.keySet().iterator();
    while (it.hasNext()) if (it.next().startsWith(l.key + ":")) it.remove();
    leaders.clear();
  }

  boolean tracked(Match m) {
    return deck.library.match(m) || deck.favorite(m) || deck.library.pins.contains(m.key);
  }

  private void clear(League league) {
    Iterator<Change> kicks = starts.values().iterator();
    while (kicks.hasNext()) if (kicks.next().to.league == league) kicks.remove();
    Iterator<Change> it = changes.values().iterator();
    while (it.hasNext()) if (it.next().to.league == league) it.remove();
  }

  void change(League league, List<Match> next, long now) {
    if (now < deck.boards.fetched(league)) return;
    if (deck.library.playback.delay == 0) clear(league);
    if (!ready.add(league) && now - deck.boards.fetched(league) < 90000) {
      for (Match m : next) {
        if (deck.library.playback.protectedScore(m)) continue;
        Match before = deck.boards.match(m.key);
        if (before == null || (!m.live() && !before.live())) continue;
        if (!before.home.id.equals(m.home.id) || !before.away.id.equals(m.away.id)) continue;
        if (before.state == Match.State.PRE && m.live() && deck.library.playback.delay == 0
            && !deck.boards.stale(before, now) && !m.home.id.isEmpty() && !m.away.id.isEmpty()
            && !m.home.id.equals(m.away.id)) starts.put(m.key, new Change(before, m, now));
        boolean goal =
            m.scored()
                && before.scored()
                && (m.home.score != before.home.score || m.away.score != before.away.score);
        if ((goal || before.live() && m.state == Match.State.FINAL)
            && !m.home.id.isEmpty()
            && !m.away.id.isEmpty()
            && !m.home.id.equals(m.away.id)
            && !deck.boards.stale(before, now)) {
          Change c = new Change(before, m, now + deck.library.playback.offset());
          if (c.at == now) changes.put(m.key, c);
          else {
            if (pendingChanges.size() >= 256) pendingChanges.removeFirst();
            pendingChanges.addLast(c);
          }
        }
        boolean close = !GameClock.close(before) && GameClock.close(m);
        boolean finalScore = m.state == Match.State.FINAL;
        boolean scoredGoal = false;
        boolean repeated = false;
        if (goal) {
          boolean correction = m.home.score < before.home.score || m.away.score < before.away.score;
          int previous = before.home.score - before.away.score,
              margin = m.home.score - m.away.score;
          if (previous == 0 && leaders.containsKey(m.key)) previous = leaders.get(m.key);
          boolean lead = previous * margin < 0;
          if (leaders.size() > 128) leaders.clear();
          if (correction || m.state == Match.State.FINAL) leaders.remove(m.key);
          else leaders.put(m.key, margin != 0 ? margin : previous);
          scoredGoal =
              !correction
                  && !m.nba()
                  && !m.phase.contains("PENALT")
                  && m.home.score + m.away.score == before.home.score + before.away.score + 1;
          Long prior = corrections.get(m.key);
          if (correction) {
            if (corrections.size() >= 128) corrections.clear();
            corrections.put(m.key, now);
          }
          repeated = prior != null && now - prior < 45000;
          if (!repeated && !finalScore && !close && m.live() && before.live())
            add(
                m,
                now,
                correction ? "比分更正" : lead ? "反超" : scoredGoal ? "进球" : "比分变化",
                correction
                    ? "Correction"
                    : lead ? "Lead change" : scoredGoal ? "Goal" : "Score update",
                scoredGoal ? GOAL : SCORE,
                before,
                correction ? Icon.SYNC : null);
        }
        if (!m.context.cards.isEmpty() && !m.context.cards.equals(before.context.cards))
          red(m, now);
        if (finalScore)
          add(m, now, "完场", "Final", FINAL | (scoredGoal && !repeated ? GOAL : 0), before, null);
        else if (m.phase.contains("PENALT") && !before.phase.contains("PENALT"))
          add(m, now, "点球大战", "Shootout", EVENT, null, Icon.TARGET);
        else if (close && !repeated)
          add(m, now, "决胜时刻", "Close finish", CLOSE | (scoredGoal ? GOAL : 0), before, null);
        else if (before.halftime() && m.live() && !m.halftime())
          add(m, now, "比赛恢复", "Play resumed", EVENT, null, Icon.PLAY);
        else if (m.live() && !before.live()) add(m, now, "开赛", "Game started", START);
      }
    }
  }

  private void red(Match m, long now) {
    Long last = warned.get(m.key);
    if (last != null && now - last < 45000) return;
    if (warned.size() > 128) warned.clear();
    warned.put(m.key, now);
    add(m, now, "红牌更新", "Red card update", EVENT);
  }

  void detail(Match m, Match.Detail info, long now) {
    if (deck.library.playback.protectedScore(m) || !m.live() || !m.key.equals(info.key)) return;
    long[] prior = details.get(m.key);
    Match.Detail latest = deck.boards.details(m);
    if ((latest != null && latest.fetched > info.fetched)
        || (prior != null && prior[2] > info.fetched)) return;
    Analysis a = info.analysis;
    if (details.size() > 64) details.clear();
    details.put(m.key, new long[] {a.redCards, a.penalties, info.fetched});
    if (prior != null) {
      if (a.redCards > prior[0]) red(m, now);
      if (a.penalties > prior[1]) add(m, now, "点球事件", "Penalty update", EVENT, null, Icon.TARGET);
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
          add(m, now, p.en + " 达成目标", p.en + " · Target reached", EVENT, null, Icon.MEDAL);
      }
  }

  private final Map<String, Boolean> marks = new LinkedHashMap<>();

  void privacyChanged(boolean recalibrate) {
    starts.clear();
    for (Iterator<Notice> it = pending.iterator(); it.hasNext(); )
      if (deck.library.playback.protectedScore(it.next().game)) it.remove();
    for (Iterator<Change> it = pendingChanges.iterator(); it.hasNext(); )
      if (deck.library.playback.protectedScore(it.next().to) || recalibrate) it.remove();
    for (Iterator<Change> it = changes.values().iterator(); it.hasNext(); )
      if (deck.library.playback.protectedScore(it.next().to) || recalibrate) it.remove();
    for (Iterator<Notice> it = entries.iterator(); it.hasNext(); ) {
      Notice n = it.next();
      if (deck.library.playback.protectedScore(n.game)
          || recalibrate && n.at + deck.library.playback.offset() > System.currentTimeMillis())
        it.remove();
    }
  }

  private void add(Match m, long now, String zh, String en, int type) {
    add(m, now, zh, en, type, null, null);
  }

  private void add(Match m, long now, String zh, String en, int type, Match before, Icon mark) {
    Notice n = new Notice(m, now, zh, en, type);
    n.mark = mark;
    if (before != null && before.scored() && m.scored()) {
      Change c = new Change(before, m, now);
      // Highlight the score that increased, even if scorer details have not arrived.
      // The separate, stricter Change.goal() gate still governs confirmed goal effects.
      if (!m.home.id.isEmpty()
          && !m.away.id.isEmpty()
          && !m.home.id.equals(m.away.id)
          && (m.nba() || (type & GOAL) != 0)) {
        if (c.delta(0) > 0 && c.delta(1) == 0) n.scoreRaised = 0;
        else if (c.delta(1) > 0 && c.delta(0) == 0) n.scoreRaised = 1;
      }
    }
    if (deck.library.playback.delay == 0) announce(n, now);
    else {
      if (pending.size() >= 256) pending.removeFirst();
      pending.addLast(n);
    }
  }

  boolean publish(long now) {
    boolean changed = false;
    while (!pendingChanges.isEmpty() && pendingChanges.peekFirst().at <= now) {
      Change c = pendingChanges.removeFirst();
      if (!deck.library.playback.protectedScore(c.to) && now - c.at <= 1500)
        changes.put(c.to.key, new Change(c.from, c.to, now));
      changed = true;
    }
    while (!pending.isEmpty() && pending.peekFirst().at + deck.library.playback.offset() <= now) {
      Notice n = pending.removeFirst();
      if (!deck.library.playback.protectedScore(n.game)) announce(n, now);
      changed = true;
    }
    return changed;
  }

  private boolean watching(Match m) {
    if (deck.studio.screen != null) {
      Studio.Screen screen = deck.studio.screen;
      switch (screen.view) {
        case MATCH:
        case NBA:
        case FOOT:
        case UNITS:
        case PREVIEW:
        case STARTERS:
        case AVAILABILITY:
          return screen.game != null && m.key.equals(screen.game.key);
        default:
          return false;
      }
    }
    if (deck.directory.current != null) return false;
    Match focused =
        deck.page == Deck.Page.DETAIL
            ? deck.current()
            : deck.page == Deck.Page.HOME ? deck.hero() : null;
    return focused != null && focused.key.equals(m.key);
  }

  private void announce(Notice n, long now) {
    Match m = n.game;
    entries.add(0, n);
    if (entries.size() > 50) entries.remove(entries.size() - 1);
    if (!deck.library.alerts
        || (deck.library.playback.alerts & n.type) == 0
        || deck.library.playback.quiet && watching(m)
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
        m.teamAt(0).scoreLabel(deck.english)
            + "  "
            + m.displayScore()
            + "  "
            + m.teamAt(1).scoreLabel(deck.english)
            + "  ·  "
            + n.title(deck.english),
        now);
    latest = n;
    bannerUntil = deck.toastUntil;
    bannerText = deck.toast;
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
