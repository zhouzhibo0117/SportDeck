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
    final HistoricalTeams.Era era;
    final int badgeYear;
    final Set<String> loaded = new HashSet<>(), pending = new HashSet<>(), errors = new HashSet<>();
    final List<Archive.Season> history = new ArrayList<>();
    final List<Archive.Season> cumulative = new ArrayList<>();
    boolean totals;
    PlayerLine leader;

    boolean hasTotals() {
      if (!league.basketball()) return false;
      if (person()) return !cumulative.isEmpty();
      for (Archive.Season row : history) if (row.cumulative != null && inRange(row)) return true;
      return false;
    }

    private boolean inRange(Archive.Season row) {
      return rangeStart <= 0 || row.year >= rangeStart && row.year <= rangeEnd;
    }

    String[] careerStats() {
      if (!person() || !league.basketball() || history.isEmpty()) return null;
      if (through) {
        List<Archive.Season> sample = period(history);
        return sample.isEmpty() ? null : SeasonTotals.sum(sample, true, totals && hasTotals());
      }
      Archive.Season first = history.get(0);
      return totals && hasTotals() ? first.careerTotals : first.career;
    }

    final List<Archive.Award> awards = new ArrayList<>();
    final HonourList honours = new HonourList(this);
    Archive.Roster roster;
    int squadEdition;

    void forEdition(int edition) {
      if (edition <= 0 || era != null && !era.includes(edition)) return;
      if (person()) {
        careerYear = edition;
        return;
      }
      squadEdition = edition;
      addYears(Collections.singletonList(RankingSeason.provider(league, edition)));
    }

    String squadLabel(Deck d) {
      if (squadEdition == 0) return d.tr("当前阵容", "Current squad");
      return RankingSeason.label(league, squadEdition) + d.tr(" 阵容", " squad");
    }

    Archive.Club club;
    Archive.Bio bio;
    String teammateOf = "";
    boolean through;
    private Archive.Bio dated, original;
    private int datedYear;

    Archive.Bio shownBio() {
      if (!through || bio == null) return bio;
      if (original != bio || datedYear != careerYear) {
        dated = ProfilePeriod.until(bio, league, careerYear);
        original = bio;
        datedYear = careerYear;
      }
      return dated;
    }

    List<Archive.Season> period(List<Archive.Season> list) {
      if (!through) return list;
      List<Archive.Season> visible = new ArrayList<>();
      for (Archive.Season item : list) {
        League l = League.of(item.competition);
        if (l != null && RankingSeason.edition(l, item.year) <= careerYear) visible.add(item);
      }
      return visible;
    }

    void changePeriod() {
      through = !through;
      honours.refresh();
      honours.active = false;
      career.column = null;
      cursor[0] = cursor[1] = cursor[2] = point = 0;
      highlightYear();
    }

    int tab, position, trend = -1, point;
    Archive.Side scope;
    final CareerTeams career = new CareerTeams(this);
    final Set<Integer> requestedYears = new LinkedHashSet<>();
    int rangeStart, rangeEnd, careerYear;

    boolean highlighted(Archive.Season row) {
      return careerYear > 0
          && row.year == RankingSeason.provider(league, careerYear)
          && league.key.equals(row.competition);
    }

    void loadCareer(List<Archive.Season> rows) {
      history.addAll(rows);
      if (person() && league.basketball()) {
        boolean available = false;
        for (Archive.Season row : rows) {
          available |= row.cumulative != null;
          if (row.cumulative == null) {
            String[] missing = {
              row.values.length > 0 ? row.values[0] : "–", "–", "–", "–", "–", "–", "–", "–"
            };
            cumulative.add(SeasonTotals.copy(row, missing));
          } else cumulative.add(row.cumulative);
        }
        if (!available) {
          cumulative.clear();
          totals = false;
        }
      }
      highlightYear();
    }

    private void highlightYear() {
      if (careerYear <= 0) return;
      List<Archive.Season> visible = records();
      for (int i = 0; i < visible.size(); i++)
        if (highlighted(visible.get(i))) {
          cursor[1] = i;
          point = i;
          break;
        }
    }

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
      for (Archive.Season row : period(history)) if (row.side == side) return true;
      return false;
    }

    Archive.Side selectedSide() {
      if (scope != null && includes(scope)) return scope;
      Archive.Side preferred = league.nationalTeams() ? Archive.Side.NATIONAL : Archive.Side.CLUB;
      List<Archive.Season> visible = period(history);
      return includes(preferred) || visible.isEmpty() ? preferred : visible.get(0).side;
    }

    List<Archive.Season> records() {
      if (!person()) {
        boolean points = totals && hasTotals();
        if (!points && rangeStart <= 0) return history;
        List<Archive.Season> matches = new ArrayList<>();
        for (Archive.Season row : history)
          if (inRange(row)) matches.add(points ? TeamScoring.view(row) : row);
        return matches;
      }
      if (totals && hasTotals()) return period(cumulative);
      if (!splitCareer()) return period(history);
      List<Archive.Season> out = new ArrayList<>();
      Archive.Side selected = selectedSide();
      for (Archive.Season s : period(history)) if (s.side == selected) out.add(s);
      return out;
    }

    List<Match.Player> squad() {
      if (roster == null
          || !teammateOf.isEmpty() && roster.year != RankingSeason.provider(league, squadEdition))
        return Collections.emptyList();
      if (position == 0 && teammateOf.isEmpty()) return roster.players;
      List<Match.Player> out = new ArrayList<>();
      boolean verified = teammateOf.isEmpty();
      for (Match.Player p : roster.players) {
        if (!teammateOf.isEmpty() && p.id.equals(teammateOf)) verified = true;
        else if (position == 0
            || ArchiveTools.position(league.basketball(), p.position) == position) out.add(p);
      }
      return verified ? out : Collections.emptyList();
    }

    final int[] cursor = new int[4];

    Entry(League l, Match.Team t, Match.Player a) {
      league = l;
      team = t;
      athlete = a;
      key = l.sport() + "." + (a == null ? t.id : a.id);
      era = a == null && t.former ? HistoricalTeams.period(t) : null;
      badgeYear = era == null ? 0 : HistoricalTeams.badgeYear(t);
      forEdition(badgeYear);
    }

    int tabs() {
      return person() || era != null && squadEdition == 0 ? 3 : 4;
    }

    List<Integer> teamYears() {
      List<Integer> years = SeasonIndex.years(league, Calendar.getInstance());
      if (era != null)
        for (Iterator<Integer> i = years.iterator(); i.hasNext(); )
          if (!era.includes(i.next())) i.remove();
      return years;
    }

    boolean person() {
      return athlete != null;
    }

    int count() {
      switch (tab) {
        case 0:
          return shownBio() == null ? 0 : shownBio().rows();
        case 1:
          return records().size();
        case 2:
          return honours.rows().size();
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
          return squadLabel(d);
      }
    }

    String focus(Deck d) {
      String label = name(d.english) + "  " + title(d, tab);
      if (person() && careerYear > 0) label += "  " + ProfilePeriod.mode(d, this);
      if (career.active())
        label +=
            "  "
                + career.column.label(d)
                + "  "
                + career.selected().team.name(d.english)
                + "  "
                + career.selected().label(d);
      if (tab == 1 && hasTotals())
        label += totals ? d.tr("  赛季累计", "  Season totals") : d.tr("  场均", "  Per game");
      if (tab == 1 && splitCareer() && !history.isEmpty()) label += "  " + selectedSide().label(d);
      if (tab == 2 && count() > 0)
        label +=
            "  " + honours.mode(d) + (honours.active ? "  " + honours.label(d, cursor[2]) : "");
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
          if (era != null) return tag.equals("season" + badgeYear);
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
    int n = e.tabs();
    if (key == LEFT || key == RIGHT) {
      e.tab = (e.tab + (key == LEFT ? -1 : 1) + n) % n;
      return;
    }
    if (key == OK) {
      if (e.tab == 3 && e.count() > 0) {
        open(e.league, e.team, e.squad().get(e.cursor[3]));
        current.careerYear = e.squadEdition;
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
