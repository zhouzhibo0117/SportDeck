package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** A bounded drill-down. Leaving a player restores the exact team row or original match/list. */
final class Directory {
  static final int ROWS = 6;
  static final int STINTS = 4;

  interface ImageState {
    boolean failed(String url);
  }

  boolean retryPhoto, photoFailed;
  ImageState images = url -> false;
  Entry current;
  Entry parent;
  final Map<String, Archive.Identity> identities =
      new LinkedHashMap<String, Archive.Identity>(32, .75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, Archive.Identity> e) {
          return size() > 64;
        }
      };

  boolean missing(String url) {
    return url == null || url.isEmpty() || images.failed(url);
  }

  boolean needsPhoto(Match.Player p, Profile profile) {
    return p != null
        && missing(p.photo)
        && missing(p.alternate)
        && (profile == null || missing(profile.photo));
  }

  static final class Entry {
    final League league;
    final Match.Team team;
    final Match.Player athlete;
    final String key;
    final Set<String> loaded = new HashSet<>(), pending = new HashSet<>(), errors = new HashSet<>();
    final List<Archive.Season> history = new ArrayList<>();
    final List<Archive.Award> awards = new ArrayList<>();
    Archive.Roster roster;
    Archive.Club club;
    Archive.Bio bio;
    int tab, position, trend = -1, point;
    Archive.Side scope;
    final CareerTeams career = new CareerTeams(this);
    final Set<Integer> requestedYears = new LinkedHashSet<>();
    int rangeStart, rangeEnd;

    void addYears(List<Integer> years) {
      if (years.isEmpty()) return;
      requestedYears.addAll(years);
      rangeEnd = years.get(0);
      rangeStart = years.get(years.size() - 1);
      cursor[1] = point = 0;
    }

    void allLoaded() {
      rangeStart = rangeEnd = cursor[1] = point = 0;
    }

    String rangeLabel(Deck d) {
      if (rangeStart == 0) return "";
      String caption =
          rangeStart == rangeEnd ? String.valueOf(rangeStart) : rangeStart + "–" + rangeEnd;
      if (busy()) return caption + d.tr("   读取中", "   Loading");
      if (failed()) return caption + d.tr("   读取失败", "   Unavailable");
      for (Archive.Season row : history)
        if (row.year >= rangeStart && row.year <= rangeEnd) return caption;
      return caption + d.tr("   未取得记录", "   No records returned");
    }

    boolean splitCareer() {
      return person() && !league.basketball();
    }

    boolean includes(Archive.Side side) {
      for (Archive.Season row : history) if (row.side == side) return true;
      return false;
    }

    Archive.Side selectedSide() {
      if (scope != null && includes(scope)) return scope;
      Archive.Side preferred = league.nationalTeams() ? Archive.Side.NATIONAL : Archive.Side.CLUB;
      return includes(preferred) || history.isEmpty() ? preferred : history.get(0).side;
    }

    List<Archive.Season> records() {
      if (!person() && rangeStart > 0) {
        List<Archive.Season> matches = new ArrayList<>();
        for (Archive.Season row : history)
          if (row.year >= rangeStart && row.year <= rangeEnd) matches.add(row);
        return matches;
      }
      if (!splitCareer()) return history;
      List<Archive.Season> out = new ArrayList<>();
      Archive.Side selected = selectedSide();
      for (Archive.Season s : history) if (s.side == selected) out.add(s);
      return out;
    }

    List<Match.Player> squad() {
      if (roster == null) return Collections.emptyList();
      if (position == 0) return roster.players;
      List<Match.Player> out = new ArrayList<>();
      for (Match.Player p : roster.players)
        if (ArchiveTools.position(league.basketball(), p.position) == position) out.add(p);
      return out;
    }

    final int[] cursor = new int[4];

    Entry(League l, Match.Team t, Match.Player a) {
      league = l;
      team = t;
      athlete = a;
      key = l.sport() + "." + (a == null ? t.id : a.id);
    }

    boolean person() {
      return athlete != null;
    }

    int count() {
      switch (tab) {
        case 0:
          return bio == null ? 0 : bio.rows();
        case 1:
          return records().size();
        case 2:
          return awards.size();
        case 3:
          return squad().size();
        default:
          return 0;
      }
    }

    int size() {
      return tab == 0 ? STINTS : ROWS;
    }

    int offset() {
      return cursor[tab] / size() * size();
    }

    int pages() {
      return Math.max(1, (count() + size() - 1) / size());
    }

    String name(boolean en) {
      return person() ? athlete.en : team.name(en);
    }

    String title(Deck d, int n) {
      switch (n) {
        case 0:
          return d.tr("概览", "Overview");
        case 1:
          return d.tr("历年数据", "Seasons");
        case 2:
          return d.tr("荣誉", "Honours");
        default:
          return d.tr("球员名单", "Squad");
      }
    }

    String focus(Deck d) {
      String label = name(d.english) + "  " + title(d, tab);
      if (career.active())
        label +=
            "  "
                + career.column.label(d)
                + "  "
                + career.selected().team.name(d.english)
                + "  "
                + career.selected().label(d);
      if (tab == 1 && splitCareer() && !history.isEmpty()) label += "  " + selectedSide().label(d);
      if (tab == 3 && count() > 0) label += "  " + squad().get(cursor[3]).en;
      return label;
    }

    void addSeason(Archive.Season row) {
      List<Archive.Season> visible = trend >= 0 ? records() : Collections.emptyList();
      Archive.Season focus = point < visible.size() ? visible.get(point) : null;
      history.add(row);
      Collections.sort(history, (a, b) -> Integer.compare(b.year, a.year));
      if (focus != null) point = Math.max(0, records().indexOf(focus));
    }

    String dataSource(Deck d) {
      if (tab == 0 && club != null) return "ESPN  ·  TheSportsDB";
      if (tab != 2) return "ESPN";
      if (!person()) return d.tr("历届冠军索引", "Historical title index");
      for (Archive.Award award : awards)
        if (!award.titleZh.isEmpty()) return d.tr("球员荣誉索引", "Player honours index");
      return "ESPN  ·  TheSportsDB";
    }

    boolean busy() {
      return relevant(pending);
    }

    boolean failed() {
      return relevant(errors);
    }

    private boolean relevant(Set<String> tags) {
      for (String tag : tags) if (relevant(tag)) return true;
      return false;
    }

    boolean relevant(String tag) {
      switch (tab) {
        case 0:
          return tag.equals("club")
              || tag.equals("bio")
              || tag.equals("profile")
              || tag.equals("roster");
        case 1:
          if (!tag.startsWith("season")) return false;
          if (rangeStart == 0) return true;
          for (int year = rangeStart; year <= rangeEnd; year++)
            if (tag.equals("season" + year)) return true;
          return false;
        case 2:
          return person()
              && (tag.equals("bio")
                  || tag.equals("profile")
                  || tag.equals("identity")
                  || tag.equals("honours"));
        default:
          return tag.equals("roster");
      }
    }
  }

  void open(League l, Match.Team t, Match.Player p) {
    parent = current;
    current = new Entry(l, t, p);
  }

  void input(Deck.Key key) {
    Entry e = current;
    if (key == BACK) {
      current = parent;
      parent = null;
      return;
    }
    int n = e.person() ? 3 : 4;
    if (key == LEFT || key == RIGHT) {
      e.tab = (e.tab + (key == LEFT ? -1 : 1) + n) % n;
      return;
    }
    if (key == OK) {
      if (e.tab == 3 && e.count() > 0) {
        open(e.league, e.team, e.squad().get(e.cursor[3]));
        return;
      }
      if (e.failed()) {
        for (Iterator<String> it = e.errors.iterator(); it.hasNext(); ) {
          String tag = it.next();
          if (e.relevant(tag)) {
            e.loaded.remove(tag);
            it.remove();
          }
        }
        return;
      }
    }
    int by = key == UP || key == PREV ? -1 : key == DOWN || key == NEXT || key == OK ? 1 : 0;
    if (by == 0) return;
    if (e.tab == 3 && key != NEXT && key != PREV)
      e.cursor[3] = Math.max(0, Math.min(e.count() - 1, e.cursor[3] + by));
    else e.cursor[e.tab] = e.size() * ((e.offset() / e.size() + by + e.pages()) % e.pages());
  }
}
