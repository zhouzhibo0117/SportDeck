package tv.sportdeck;

import static tv.sportdeck.Deck.*;

import java.util.*;

/** Slices a loaded archive. No extra player lookups or whole-league requests. */
final class ArchiveTools {
  private final Deck d;
  private final Directory.Entry e;

  ArchiveTools(Deck d, Directory.Entry e) {
    this.d = d;
    this.e = e;
  }

  String t(String zh, String en) {
    return d.tr(zh, en);
  }

  static int position(boolean nba, String pos) {
    if (nba) {
      if (pos.contains("G")) return 1;
      if (pos.contains("F")) return 2;
      if (pos.contains("C")) return 3;
    } else {
      if (pos.equals("GK") || pos.equals("G")) return 1;
      if (pos.startsWith("D") || pos.endsWith("B") || pos.startsWith("CD")) return 2;
      if (pos.startsWith("M") || pos.endsWith("M")) return 3;
      if (pos.startsWith("F") || pos.endsWith("W") || pos.endsWith("F") || pos.equals("ST"))
        return 4;
    }
    return 5;
  }

  static String group(Deck d, boolean nba, int pos) {
    return (nba
            ? d.tr("全部|后卫|前锋|中锋||其他", "All|Guards|Forwards|Centers||Other")
            : d.tr("全部|门将|后卫|中场|前锋|其他", "All|Goalkeepers|Defenders|Midfielders|Forwards|Other"))
        .split("[|]")[pos];
  }

  boolean handle(Key k) {
    if (e.honours.input(d, k)) return true;
    if (e.era != null && e.tab == 0 && k == Key.OK) {
      e.tab = 1;
      return true;
    }
    if (e.tab == 3 && e.squadEdition > 0 && e.count() == 0 && k == Key.OK && !e.busy()) {
      if (e.position != 0) e.position = e.cursor[3] = 0;
      else {
        e.loaded.remove("roster");
        e.errors.remove("roster");
      }
      return true;
    }
    if (e.tab == 3 && e.position != 0 && k == Key.BACK) {
      e.position = e.cursor[3] = 0;
      return true;
    }
    if (e.tab == 0 && k == Key.DOWN && e.roster != null && !e.roster.players.isEmpty()) {
      d.menu.start(Icon.PEOPLE, t("球员位置与号码", "Position or shirt number"));
      Set<Integer> positions = new TreeSet<>();
      positions.add(0);
      for (Match.Player p : e.roster.players)
        positions.add(position(e.league.basketball(), p.position));
      for (int i : positions)
        d.menu
            .add(
                Icon.JERSEY,
                group(d, e.league.basketball(), i),
                () -> {
                  e.position = i;
                  e.tab = 3;
                  e.cursor[3] = 0;
                })
            .value("" + squadCount(i))
            .current(e.position == i);
      List<Match.Player> numbered = new ArrayList<>();
      for (Match.Player p : e.roster.players) if (p.number.matches("[0-9]{1,3}")) numbered.add(p);
      if (!numbered.isEmpty())
        d.menu.add(Icon.SEARCH, t("按号码定位", "Jump to a shirt number"), () -> numbers(numbered));
      return true;
    }
    if (k == Key.OK && e.tab == 1 && !e.person()) {
      d.menu.start(Icon.HISTORY, t("历年数据", "Seasons"));
      d.menu.add(Icon.CALENDAR, t("选择年份范围", "Choose years"), this::years);
      if (e.rangeStart > 0)
        d.menu.add(Icon.HISTORY, t("显示所有已加载赛季", "All loaded seasons"), e::allLoaded);
      basis();
      if (!e.records().isEmpty())
        d.menu.add(Icon.INSIGHTS, t("选择指标 · 历年走势", "Choose a stat · Career trend"), this::columns);
      if (e.failed()) d.menu.add(Icon.SYNC, t("重试", "Retry"), () -> d.directory.input(Key.OK));
      return true;
    }
    if (k != Key.OK) return false;
    if (e.tab == 1 && !e.records().isEmpty()) {
      d.menu.start(Icon.HISTORY, t("历年数据", "Seasons"));
      basis();
      if (e.splitCareer()) {
        for (Archive.Side side : Archive.Side.values()) {
          if (!e.includes(side)) continue;
          d.menu
              .add(
                  Icon.SHIELD,
                  side.label(d),
                  () -> {
                    e.scope = side;
                    e.cursor[1] = e.point = 0;
                  })
              .current(e.selectedSide() == side);
          if (e.selectedSide() == side) d.menu.cursor = d.menu.items.size() - 1;
        }
      }
      d.menu.add(Icon.INSIGHTS, t("选择指标 · 历年走势", "Choose a stat · Career trend"), this::columns);
      SeasonTotals.choices(d, e);
      if (e.failed()) d.menu.add(Icon.SYNC, t("重试", "Retry"), () -> d.directory.input(Key.OK));
      return true;
    }
    return false;
  }

  private void basis() {
    if (e.hasTotals())
      d.menu
          .add(
              Icon.SWAP,
              e.totals ? t("切换到场均", "Show per game") : t("切换到赛季累计", "Show season totals"),
              () -> e.totals = !e.totals)
          .value(e.totals ? t("累计", "Totals") : t("场均", "Per game"));
  }

  private void numbers(List<Match.Player> players) {
    Collections.sort(
        players, (a, b) -> Integer.compare(Integer.parseInt(a.number), Integer.parseInt(b.number)));
    d.menu.start(Icon.JERSEY, t("选择号码", "Choose a shirt"));
    for (Match.Player p : players) {
      d.menu
          .add(
              "#" + p.number + "    " + p.en,
              () -> {
                int old = e.position;
                e.position = 0;
                List<Match.Player> roster = e.squad();
                for (int i = 0; i < roster.size(); i++)
                  if (roster.get(i).id.equals(p.id)) {
                    e.tab = 3;
                    e.cursor[3] = i;
                    return;
                  }
                e.position = old;
                d.message(
                    t("名单已更新，请重新选择", "Roster updated · choose again"), System.currentTimeMillis());
              })
          .detail(p.position)
          .player(e.league, p);
    }
  }

  private int squadCount(int index) {
    int total = 0;
    for (Match.Player p : e.roster.players)
      if (index == 0 || position(e.league.basketball(), p.position) == index) total++;
    return total;
  }

  void years() {
    List<Integer> all = e.teamYears();
    boolean byYear = e.league.groups() || e.league == League.MLS || e.league.basketball();
    d.menu.start(
        Icon.CALENDAR, byYear ? t("选择年份", "Select years") : t("选择赛季起始年", "Season starting years"));
    for (int i = 0; i < all.size(); i += SeasonIndex.BATCH) {
      List<Integer> block = all.subList(i, Math.min(all.size(), i + SeasonIndex.BATCH));
      int last = block.get(0), first = block.get(block.size() - 1);
      String span = first == last ? String.valueOf(last) : first + " – " + last;
      if (e.rangeEnd == last) d.menu.cursor = d.menu.items.size();
      d.menu.add(Icon.CALENDAR, span, () -> e.addYears(block)).current(e.rangeEnd == last);
    }
  }

  void columns() {
    d.menu.start(Icon.INSIGHTS, t("选择指标", "Choose a stat"));
    String[] labels = RecordPainter.labels(d, e);
    for (int i = 0; i < labels.length; i++) {
      final int column = i;
      d.menu.add(
          Icon.INSIGHTS,
          labels[i],
          () -> {
            e.trend = column;
            e.point = Math.min(e.cursor[1], Math.max(0, e.count() - 1));
          });
    }
  }

  boolean input(Key key, long now) {
    if (e.trend >= 0) {
      if (key == Key.BACK || key == Key.OK) e.trend = -1;
      else
        e.point =
            clamp(
                e.point
                    + (key == Key.LEFT || key == Key.UP
                        ? 1
                        : key == Key.DOWN || key == Key.RIGHT ? -1 : 0),
                e.count());
      return true;
    }
    if (key == Key.UP && e.tab == 0 && !e.career.active()) {
      ProfilePeriod.tools(d, e, now);
      return true;
    }
    if (e.career.input(d, key, now) || handle(key)) return true;
    if (key == Key.OK
        && e.tab == 3
        && e.count() > 0
        && EarlyBasketball.card(d, e.squad().get(e.cursor[3]), e.squadEdition, false, now))
      return true;
    if (key == Key.STAR) {
      Subject subject = new Subject(e.league, e.team, e.athlete);
      d.studio.toggle(subject);
      d.message(
          d.library.has(subject) ? d.tr("已关注", "Following") : d.tr("已取消关注", "Unfollowed"), now);
      return true;
    }
    if (key == Key.OK && e.tab == 0) {
      d.studio.root();
      return true;
    }
    d.directory.input(key);
    if (d.directory.current != null && d.directory.current != e) d.rememberEntry();
    if (d.directory.current == null && !d.visits.isEmpty() && d.visits.peek().person)
      d.restoreVisit(now);
    return true;
  }
}
