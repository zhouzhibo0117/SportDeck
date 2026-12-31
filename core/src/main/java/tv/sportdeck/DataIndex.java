package tv.sportdeck;

import java.util.*;

/** A snapshot of the selected competition. No cross-sport joins or inferred honours. */
final class DataIndex {
  static final class Entry {
    final Subject subject;
    final String year, group;
    final Rankings.Row record;
    boolean tied;
    String prior = "";

    Entry(Subject subject, String year, String group, Rankings.Row record) {
      this.subject = subject;
      this.year = year;
      this.group = group;
      this.record = record;
    }

    String key() {
      return year + "/" + subject.key;
    }

    String season() {
      return RankingSeason.label(subject.league, Integer.parseInt(year));
    }

    boolean fromScorer() {
      return subject.player == null && record != null && record.athlete != null;
    }

    int rank() {
      return record == null || fromScorer() ? 0 : record.rank;
    }

    String place() {
      return rank() <= 0 ? "–" : (tied ? "=" : "") + rank();
    }

    String cell(int index) {
      if (record == null || index >= record.cells.length) return "–";
      String value = record.cells[index];
      return value == null || value.isEmpty() ? "–" : value;
    }

    String stat(Deck d) {
      boolean nba = subject.league.basketball();
      if (d.browse.metric() == Rankings.Metric.TABLE) return cell(nba ? 2 : 7);
      return cell(nba ? d.browse.metricIndex : 1);
    }

    String label(Deck d) {
      String name = subject.name(d.english);
      if (!year.isEmpty())
        return season()
            + d.tr("  冠军  ", "  Champion  ")
            + name
            + (prior.isEmpty() ? "" : d.tr("  此前夺冠记录  ", "  Prior title  ") + prior);
      if (record == null) return name + d.tr("  近期比赛", "  Recent games");
      if (fromScorer())
        return name
            + "  "
            + d.browse.metric().title(d.english, subject.league)
            + "  "
            + record.player;
      String where = group.isEmpty() ? "" : group + "  ";
      if (rank() > 0)
        where +=
            d.tr((tied ? "并列" : "") + "第 " + rank() + " 名", (tied ? "Tied " : "") + "#" + rank())
                + "  ";
      boolean nba = subject.league.basketball();
      String metric = nba ? d.tr("胜率", "Win pct") : d.tr("积分", "Points");
      if (subject.player != null) {
        name += "  " + where + subject.team.name(d.english);
        where = "";
        metric = d.browse.metric().average().title(d.english, subject.league);
        if (nba) metric = d.browse.basis(d.english) + (d.english ? " " : "") + metric;
      }
      return where + name + "  " + metric + "  " + stat(d);
    }
  }

  private final Deck d;
  private final List<Entry> entries = new ArrayList<>();
  private final Map<League, List<Entry>> champions = new EnumMap<>(League.class);
  private League league;
  private int view;
  private boolean english;
  private Rankings ranking;
  private List<Match> recent;
  int at;
  private int capacity;
  private final List<Integer> starts = new ArrayList<>();

  // Pack complete groups where possible. A conference spanning multiple pages starts at row one.
  private void paginate() {
    int size = d.data.pageSize();
    if (size == capacity) return;
    capacity = size;
    starts.clear();
    int first = 0;
    while (first < entries.size()) {
      starts.add(first);
      int end = Math.min(first + size, entries.size());
      if (view == DataHub.TEAMS && end < entries.size()) {
        String group = entries.get(end).group;
        int boundary = end;
        while (boundary > first && entries.get(boundary - 1).group.equals(group)) boundary--;
        if (boundary > first) end = boundary;
      }
      first = end;
    }
    starts.add(first);
  }

  int page() {
    paginate();
    int i = Collections.binarySearch(starts, at);
    return i < 0 ? -i - 2 : i;
  }

  int pages() {
    paginate();
    return starts.size() - 1;
  }

  int first() {
    return starts.get(page());
  }

  int limit() {
    return entries.isEmpty() ? 0 : starts.get(page() + 1);
  }

  void flip(int step) {
    int current = page(), target = current + step;
    if (target < 0 || entries.isEmpty()) at = 0;
    else if (target >= pages()) at = entries.size() - 1;
    else at = Math.min(starts.get(target + 1) - 1, starts.get(target) + at - starts.get(current));
  }

  DataIndex(Deck deck) {
    d = deck;
  }

  List<Entry> winners() {
    League l = d.browse.league;
    if (d.catalog == null) return Collections.emptyList();
    if (!champions.containsKey(l)) {
      List<Entry> titles = d.catalog.champions(l);
      Map<String, String> last = new HashMap<>();
      for (int i = titles.size() - 1; i >= 0; i--) {
        Entry winner = titles.get(i);
        String previous = last.put(winner.subject.key, winner.season());
        if (previous != null) winner.prior = previous;
      }
      champions.put(l, titles);
    }
    return champions.get(l);
  }

  private void add(Subject who, Set<String> keys, String group, Rankings.Row r) {
    if (who.team == null
        || (!who.valid() && (r == null || who.player == null || !who.player.id.startsWith("@")))
        || !keys.add(who.key)) return;
    entries.add(new Entry(who, "", group, r));
  }

  List<Entry> list() {
    Browse b = d.browse;
    Rankings selected = b.ranking;
    if (selected != null
        && (selected.league != b.league
            || selected.metric != b.metric()
            || selected.edition != b.season)) selected = null;
    int mode = d.data.view;
    boolean teams = mode == DataHub.TEAMS;
    List<Match> slate = teams && b.season == 0 ? d.boards.games(b.league) : null;
    if (league == b.league
        && ranking == selected
        && mode == view
        && slate == recent
        && english == d.english) return entries;
    String key =
        league == b.league && mode == view && at < entries.size() ? entries.get(at).key() : "";
    league = b.league;
    english = d.english;
    ranking = selected;
    recent = slate;
    view = mode;
    entries.clear();
    capacity = 0;
    if (view == DataHub.CHAMPIONS) {
      entries.addAll(winners());
    } else {
      Set<String> keys = new HashSet<>();
      if (ranking != null) {
        for (Rankings.Page page : ranking.pages) {
          for (Rankings.Row r : page.rows) {
            if (!teams && r.athlete == null) continue;
            add(
                new Subject(league, r.team, teams ? null : r.athlete),
                keys,
                page.title(d.english),
                r);
          }
        }
        // Ranks are supplied per group and may tie across two provider pages.
        Map<String, Entry> places = new HashMap<>();
        for (Entry entry : entries) {
          if (entry.rank() <= 0) continue;
          Entry peer = places.put(entry.group + "/" + entry.rank(), entry);
          if (peer != null) entry.tied = peer.tied = true;
        }
      }
      if (slate != null)
        for (Match m : slate)
          for (int i = 0; i < 2; i++) add(new Subject(league, m.team(i), null), keys, "", null);
    }
    if (view == DataHub.PLAYERS && d.data.ranks.minimum() > 0) {
      for (Iterator<Entry> it = entries.iterator(); it.hasNext(); ) {
        String games = it.next().cell(0);
        if (!games.matches("[0-9]{1,6}") || Integer.parseInt(games) < d.data.ranks.minimum())
          it.remove();
      }
    }
    at = 0;
    if (!key.isEmpty())
      for (int i = 0; i < entries.size(); i++)
        if (entries.get(i).key().equals(key)) {
          at = i;
          break;
        }
    return entries;
  }

  void reset() {
    league = null;
    at = 0;
  }
}
