package tv.sportdeck;

import java.util.*;

/** Ranking controls, pagination, and the last published table. */
final class Browse {
  enum Focus {
    LEAGUE,
    OPTIONS,
    RESULTS
  }

  Focus focus = Focus.LEAGUE;
  League league = League.ALL.get(0);
  int metricIndex, page, season, revision;

  Rankings ranking;
  int pending, failed;
  long received;
  boolean retry, large, more, totals;
  final Map<String, Integer> positions = new HashMap<>();

  Rankings.Metric metric() {
    Rankings.Metric selected = Rankings.Metric.forLeague(league).get(metricIndex);
    return totals ? selected.total() : selected;
  }

  boolean noGroups() {
    return league == League.CLUB_WORLD
        && season > 0
        && metric() == Rankings.Metric.TABLE
        && ranking != null
        && !hasRows()
        && failed == 0
        && pending == 0;
  }

  boolean nbaPlayers() {
    return league.basketball() && metricIndex > 0;
  }

  boolean hasTeamScores() {
    if (!league.basketball() || metricIndex != 0 || ranking == null) return false;
    for (Rankings.Page p : ranking.pages)
      for (Rankings.Row row : p.rows) if (row.scoring != null) return true;
    return false;
  }

  String basis(boolean en) {
    if (totals) return en ? "Totals" : "累计";
    return en ? "Per game" : "场均";
  }

  void toggleBasis() {
    if (!nbaPlayers()) return;
    totals = !totals;
    reset();
  }

  String seasonLabel(boolean english) {
    return season == 0 ? (english ? "Latest" : "最新") : RankingSeason.label(league, season);
  }

  void chooseSeason(int year) {
    if (year == season) {
      if (failed > 0) retry = true;
      return;
    }
    season = year;
    reset();
    if (focus == Focus.RESULTS) focus = Focus.OPTIONS;
  }

  /** A refresh can reorder the selection across pages or remove it entirely. */
  void replaceRanking(Deck deck, Rankings updated, long at) {
    Rankings.Row anchor = null;
    if (deck.pick >= 0 && page < pages()) {
      List<Rankings.Row> rows = ranking.pages.get(page).rows;
      if (deck.pick < rows.size()) anchor = rows.get(deck.pick);
    }
    deck.data.ranks.capture(ranking, updated);
    boolean initial = ranking == null;
    ranking = large ? updated.resize(6) : updated;
    if (initial) more = startOnExtraColumns();
    received = at;
    page = Math.max(0, Math.min(page, pages() - 1));
    if (deck.page == Deck.Page.RANKINGS
        && deck.data.view == DataHub.HUB
        && deck.data.cursor == DataHub.CONTEXT
        && !nbaPlayers()
        && !hasGroups())
      deck.data.cursor = metric() == Rankings.Metric.TABLE ? DataHub.CLUBS : DataHub.PEOPLE;
    if (deck.data.ranks.follow(at)) return;
    if (pages() == 0) {
      if (focus == Focus.RESULTS) focus = Focus.OPTIONS;
      deck.pick = -1;
      deck.pickTeam = false;
      return;
    }
    if (deck.pick < 0) return;
    if (anchor != null) {
      for (int i = 0; i < pages(); i++) {
        List<Rankings.Row> rows = ranking.pages.get(i).rows;
        for (int j = 0; j < rows.size(); j++) {
          Rankings.Row row = rows.get(j);
          if (!anchor.team.id.equals(row.team.id)) continue;
          if (ranking.metric == Rankings.Metric.TABLE
              ? anchor.team.id.isEmpty()
              : anchor.athlete == null
                  || row.athlete == null
                  || anchor.athlete.id.isEmpty()
                  || !anchor.athlete.id.equals(row.athlete.id)) continue;
          page = i;
          deck.pick = j;
          return;
        }
      }
    }
    deck.pick = -1;
    deck.pickTeam = false;
  }

  boolean hasGroups() {
    if (page < 0 || page >= pages() || ranking.metric != Rankings.Metric.TABLE) return false;
    String group = ranking.pages.get(page).group;
    if (group.isEmpty()) return false;
    for (Rankings.Page other : ranking.pages)
      if (!other.group.isEmpty() && !other.group.equals(group)) return true;
    return false;
  }

  boolean hasExtraColumns() {
    return large && pages() > 0 && ranking.compact.count() > 4;
  }

  int rowHeight() {
    if (large) return 90;
    if (league.groups()
        && metric() == Rankings.Metric.TABLE
        && hasRows()
        && ranking.pages.get(page).rows.size() <= 4) return 107;
    return 68;
  }

  boolean startOnExtraColumns() {
    if (ranking != null && ranking.metric == metric() && ranking.league == league)
      return large && ranking.compact.primary >= 4;
    return large
        && (nbaPlayers()
            ? metricIndex >= 4
            : !league.basketball() && metric() == Rankings.Metric.TABLE);
  }

  int pages() {
    return ranking == null ? 0 : ranking.pages.size();
  }

  boolean hasRows() {
    return pages() > 0;
  }

  /** Restore only view state and published snapshots. Requests belong to BrowseEngine. */
  void copyFrom(Browse saved) {
    reset();
    focus = saved.focus;
    league = saved.league;
    metricIndex = saved.metricIndex;
    totals = saved.totals;
    season = saved.season;
    ranking = saved.ranking;
    if (ranking != null && large != saved.large) ranking = ranking.resize(large ? 6 : 8);
    page = Math.min(saved.page, Math.max(0, pages() - 1));
    more = large == saved.large ? saved.more : startOnExtraColumns();
    if (large == saved.large) positions.putAll(saved.positions);
    received = saved.received;
  }

  void reset() {
    revision++;
    more = startOnExtraColumns();
    positions.clear();
    page = 0;
    ranking = null;
    received = 0;
    failed = 0;
    pending = 0;
    retry = false;
  }

  void enter(League from) {
    league = from;
    metricIndex = season = 0;
    focus = Focus.LEAGUE;
    reset();
  }

  /** True requests focus on the top-level navigation. */
  boolean move(int dx, int dy, int pg, boolean ok) {
    if (pg != 0 && pages() > 0) {
      page = Math.max(0, Math.min(pages() - 1, page + pg));
      focus = Focus.RESULTS;
      return false;
    }
    if (focus == Focus.LEAGUE) {
      int index = league.position();
      if (dy < 0 && index == 0) return true;
      if (dy != 0 && index + dy < League.ALL.size()) {
        league = League.ALL.get(index + dy);
        metricIndex = season = 0;
        reset();
      }
      if (ok && failed > 0) retry = true;
      else if (ok && hasRows()) focus = Focus.RESULTS;
      else if (dx > 0 || ok) focus = Focus.OPTIONS;
    } else if (focus == Focus.OPTIONS) {
      if (dy < 0) return true;
      if (dx != 0) {
        int count = Rankings.Metric.forLeague(league).size();
        if (dx < 0 && metricIndex == 0) {
          focus = Focus.LEAGUE;
          return false;
        }
        metricIndex = (metricIndex + dx + count) % count;
        reset();
      }
      if (ok || dy > 0) {
        if (ok && failed > 0) {
          retry = true;
          return false;
        }
        if (hasRows()) focus = Focus.RESULTS;
        else if (ok && pending == 0) retry = true;
      }
    } else {
      if (dx < 0) focus = Focus.LEAGUE;
      else if (dy < 0 && page == 0) focus = Focus.OPTIONS;
      else if (pages() > 0)
        page = ok ? (page + 1) % pages() : Math.max(0, Math.min(pages() - 1, page + dy + dx));
    }
    return false;
  }
}
