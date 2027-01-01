package tv.sportdeck;

import java.util.*;

/** One foreground board owns time, visibility and the events consumed by its crests. */
final class CrestTimeline {
  enum Cue { FOCUS, DETAIL, FOLLOW, START, SCORE, WIN, ADVANCE, TITLE }

  static final class Play {
    final Cue cue;
    final String id, key;
    final boolean nba;
    final int wait;
    String artwork = "";
    private long start = -1;
    private boolean played, finished;

    Play(Cue cue, String id, String key, boolean nba, int wait) {
      this.cue = cue;
      this.id = id;
      this.key = key;
      this.nba = nba;
      this.wait = wait;
    }

    int duration(int normal, int score, boolean small) {
      if (cue == Cue.SCORE)
        return nba ? Math.max(350, Math.min(550, score)) : Math.min(760, score + 130);
      if (cue == Cue.TITLE || cue == Cue.DETAIL)
        return Math.max(1200, Math.min(1800, normal * 8 / 5 + (cue == Cue.TITLE ? 240 : 0)));
      if (small && cue == Cue.FOCUS) return Math.min(550, score);
      return Math.max(700, Math.min(1000, normal));
    }

    // Arm only when art is ready. A selection lost during the dwell consumes no first play.
    float phase(long uptime, int duration) {
      if (start < 0) start = uptime + wait;
      if (uptime < start) return 0;
      played = true;
      finished = uptime - start >= duration;
      return finished ? 1 : (uptime - start) / (float) duration;
    }
  }

  private static final class Slot {
    Play play;
    int frame;
    Match last;
    long issued;
    boolean focused;
  }

  private final Map<String, Slot> slots = new HashMap<>();
  private final Set<String> seen = new LinkedHashSet<>();
  private final Map<String, Long> scores = new LinkedHashMap<>();
  private final Set<String> wins = new LinkedHashSet<>();
  private String section = "", added = "";
  private int frame;
  private long time;
  private boolean enabled;

  void followed(Subject who, boolean on) {
    added = on && who.team != null && who.player == null ? who.key : "";
  }

  void begin(Deck d, long now) {
    String next = SceneKey.section(d);
    enabled = d.animated() && d.logoMotion && !d.menu.active() && !d.studio.replaying();
    if (!section.equals(next) || now < time || !enabled) {
      for (Slot slot : slots.values()) remember(slot.play);
      slots.clear();
      if (!section.equals(next) || now < time) seen.clear();
      section = next;
    }
    frame++;
    time = now;
  }

  private void remember(Play p) {
    if (p == null || !p.played) return;
    if (seen.size() >= 512) seen.remove(seen.iterator().next());
    seen.add(p.key);
    if (p.cue == Cue.WIN || p.cue == Cue.TITLE || p.cue == Cue.ADVANCE) {
      if (wins.size() >= 128) wins.remove(wins.iterator().next());
      wins.add(p.key);
    }
  }

  void end() {
    added = "";
    for (Iterator<Slot> it = slots.values().iterator(); it.hasNext(); ) {
      Slot slot = it.next();
      remember(slot.play);
      if (slot.frame != frame) it.remove();
    }
  }

  void reset() {
    for (Slot slot : slots.values()) remember(slot.play);
    slots.clear();
    seen.clear();
    scores.clear();
    added = "";
    enabled = false;
  }

  // A current crest URL must match the sport and the ID. Old art, including a former team
  // with today's franchise ID, never inherits a set of anchors for a different mark.
  static boolean supported(Catalog catalog, League league, Match.Team team, int edition) {
    if (catalog == null || team == null || team.former || team.id.isEmpty()
        || league == null || league.nationalTeams() || team.logo.isEmpty()) return false;
    if (edition != 0 && edition < (league == League.MLS ? 2026 : 2027)) return false;
    if (league.basketball() && HistoricalTeams.code(team.id, "").isEmpty()) return false;
    String expected = league.basketball()
        ? catalog.badge(league, team.id, "") : catalog.clubBadge(league, team.id);
    return !expected.isEmpty() && team.logo.equals(expected);
  }

  static boolean current(Match m) {
    if (m.context.year != 0) return m.context.year >= (m.nba() ? 2027 : 2026);
    // Undated samples are not evidence for a historical edition.
    if (m.start <= 0) return false;
    return m.start >= (m.league == League.MLS ? 1767225600000L : 1782864000000L);
  }

  static boolean discovery(Deck d, Match game) {
    return game == null || current(game) && safe(d, game);
  }

  private static String winner(Match m) {
    if (m.state != Match.State.FINAL || !m.scored()) return "";
    int gap = m.home.score - m.away.score;
    if (gap == 0 && m.home.pens >= 0 && m.away.pens >= 0) gap = m.home.pens - m.away.pens;
    return gap > 0 ? m.home.id : gap < 0 ? m.away.id : "";
  }

  private static Cue result(Match m, Qualification q) {
    if (q.winner.isEmpty()) return Cue.WIN;
    return Qualification.titleRound(m.context.stage) ? Cue.TITLE : Cue.ADVANCE;
  }

  private static String recipient(Match m, Qualification q) {
    return q.winner.isEmpty() ? winner(m) : q.winner;
  }

  private static boolean comparable(Match old, Match m) {
    return old != null && old.key.equals(m.key) && old.home.id.equals(m.home.id)
        && old.away.id.equals(m.away.id) && old.state == m.state
        && old.home.score == m.home.score && old.away.score == m.away.score;
  }

  private static boolean safe(Deck d, Match m) {
    return m.original == null && !ViewerPlayback.hidden(d, m) && !d.library.playback.delayed(m)
        && !m.away.id.isEmpty() && !m.home.id.isEmpty() && !m.home.id.equals(m.away.id);
  }

  Play game(Deck d, Match m, int side, boolean focus, boolean detail, Bracket.Tie tie) {
    Match.Team team = m.teamAt(side);
    if (!enabled || !safe(d, m) || !current(m)) return null;
    String key = m.key + "/" + team.id;
    Slot slot = slots.get(key);
    if (slot == null || slot.last != m) {
      if (!supported(d.catalog, m.league, team, 0)) return null;
      if (slot == null) slots.put(key, slot = new Slot());
    }
    slot.frame = frame;
    Match old = slot.last;
    slot.last = m;
    boolean fresh = d.boards.match(m.key) == m && !d.boards.stale(m, time);
    LiveMoments.Change c = fresh ? d.moments.crest(m, time) : null;
    boolean entering = focus && !slot.focused;
    slot.focused = focus;
    remember(slot.play);
    if (tie != null) {
      if (!focus || tie.incomplete) return null;
      for (Match leg : tie.games) if (!safe(d, leg)) return null;
      if (!tie.winner.isEmpty()) {
        if (!tie.winner.equals(team.id)) return null;
        return select(slot, key, team, m.nba(), tie.champion() ? Cue.TITLE : Cue.ADVANCE, 200);
      }
    }
    if (!added.isEmpty() && d.studio.screen != null && d.studio.screen.view == Studio.View.PERSON
        && added.equals(m.league.sport() + "/t/" + team.id)) {
      added = "";
      return event(slot, key, team, m, Cue.FOLLOW, 30);
    }
    if (old != null && !comparable(old, m)) {
      slot.play = null;
      if (c == null || !comparable(old, c.from)) return null;
      if (c.from.state == Match.State.PRE && m.live())
        return event(slot, key, team, m, Cue.START, side * 100);
      if (!c.from.live() || c.delta(0) < 0 || c.delta(1) < 0) return null;
      if (m.state == Match.State.FINAL) {
        Qualification q = Qualification.forGame(d, m);
        Cue outcome = team.id.equals(recipient(m, q)) ? result(m, q) : null;
        return event(slot, key, team, m, outcome, 0);
      }
      // Two changed sides or an implausible jump cannot identify one scoring play.
      if (!m.live() || c.delta(side) <= 0 || c.delta(1 - side) != 0
          || c.delta(side) > (m.nba() ? 4 : 1) || !m.nba() && (m.period >= 5 || m.phase.contains("PENALT"))) return null;
      Long previous = scores.get(key);
      if (previous != null && time - previous < (m.nba() ? 3800 : 1000)) return null;
      if (scores.size() >= 128) scores.remove(scores.keySet().iterator().next());
      scores.put(key, time);
      return event(slot, key, team, m, Cue.SCORE, 0);
    }
    if (slot.play != null && slot.play.cue != Cue.FOCUS && slot.play.cue != Cue.DETAIL) {
      if (!fresh && slot.play.cue != Cue.FOLLOW
          || slot.play.start < 0 && time - slot.issued > 1250) slot.play = null;
      else if (!slot.play.finished) return slot.play;
    }
    if (!focus) {
      slot.play = null;
      return null;
    }
    if (entering && fresh && m.state == Match.State.FINAL
        && (d.library.team(m.league, m.home.id) || d.library.team(m.league, m.away.id))
        && !d.archived()) {
      Qualification q = Qualification.forGame(d, m);
      String id = recipient(m, q);
      if (!id.isEmpty() && d.library.team(m.league, id) && !wins.contains(m.key + "/" + id))
        return id.equals(team.id) ? event(slot, key, team, m, result(m, q), 200) : null;
    }
    if (!entering && slot.play == null) return null;
    return select(slot, key, team, m.nba(), detail ? Cue.DETAIL : Cue.FOCUS, 200 + side * 100);
  }

  private Play event(Slot slot, String key, Match.Team team, Match m, Cue cue, int wait) {
    if (seen.size() >= 512) seen.remove(seen.iterator().next());
    seen.add(key);
    slot.issued = time;
    return slot.play = cue == null ? null : new Play(cue, team.id, key, m.nba(), wait);
  }

  private Play select(Slot slot, String key, Match.Team team, boolean nba, Cue cue, int wait) {
    if (slot.play != null && slot.play.cue == cue)
      return slot.play.finished ? null : slot.play;
    if (seen.contains(key)) return null;
    return slot.play = new Play(cue, team.id, key, nba, wait);
  }

  Play team(Deck d, League l, Match.Team t, int edition, boolean focus, boolean detail) {
    return subject(d, l, t, edition, focus, detail ? Cue.DETAIL : Cue.FOCUS);
  }

  Play subject(Deck d, League l, Match.Team t, int edition, boolean focus, Cue cue) {
    if (!enabled || !focus || !supported(d.catalog, l, t, edition)) return null;
    String key = l.sport() + "/t/" + t.id;
    Slot slot = slots.get(key);
    if (slot == null) {
      slot = new Slot();
      slots.put(key, slot);
    }
    slot.frame = frame;
    if (key.equals(added)) {
      added = "";
      slot.play = new Play(Cue.FOLLOW, t.id, key, l.basketball(), 30);
    }
    if (slot.play != null && slot.play.cue == Cue.FOLLOW)
      return slot.play.finished ? null : slot.play;
    return select(slot, key, t, l.basketball(), cue, 200);
  }
}
