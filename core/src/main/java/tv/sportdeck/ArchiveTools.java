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
    if (e.era != null && e.tab == 0 && k == Key.OK) {
      e.tab = 1;
      return true;
    }
    if (e.tab == 3 && e.position != 0 && k == Key.BACK) {
      e.position = e.cursor[3] = 0;
      return true;
    }
    if (e.tab == 0 && k == Key.DOWN && e.roster != null && !e.roster.players.isEmpty()) {
      d.menu.start(Icon.PEOPLE, t("选择位置", "Squad by position"));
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
    if (e.tab == 1 && !e.history.isEmpty()) {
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
      if (e.failed()) d.menu.add(Icon.SYNC, t("重试", "Retry"), () -> d.directory.input(Key.OK));
      return true;
    }
    if (e.tab == 2 && e.count() > 0) {
      honours();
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

  void honours() {
    d.menu.start(Icon.CUP, e.person() ? t("荣誉时间线", "Honours by year") : t("奖杯柜", "Trophy cabinet"));
    Map<String, List<Archive.Award>> groups = new TreeMap<>(Collections.reverseOrder());
    for (Archive.Award a : e.awards) {
      String id = e.person() ? a.years : a.competition;
      if (id.isEmpty()) id = t("未标年份", "Undated");
      if (!groups.containsKey(id)) groups.put(id, new ArrayList<>());
      groups.get(id).add(a);
    }
    for (Map.Entry<String, List<Archive.Award>> part : groups.entrySet()) {
      String id = part.getKey();
      List<Archive.Award> awards = part.getValue();
      Collections.sort(awards, (a, b) -> b.years.compareTo(a.years));
      Trophy cup = Trophy.find(id);
      String title = cup == null ? id : cup.historyTitle(d.english);
      Archive.Award latest = awards.get(0);
      QuickMenu.Choice item =
          d.menu.add(e.person() ? Icon.MEDAL : Icon.CUP, title, () -> honourYears(title, awards));
      item.value("× " + awards.size());
      if (!e.person()) item.award(latest).detail(t("最近夺冠  ", "Latest title  ") + latest.years);
      else item.detail(latest.name(d.english));
    }
    if (e.failed()) d.menu.add(Icon.SYNC, t("重试", "Retry"), () -> d.directory.input(Key.OK));
  }

  private void honourYears(String title, List<Archive.Award> awards) {
    d.menu.start(
        Icon.CUP,
        title
            + "   ·   "
            + (e.person() ? t("球员记录", "Player records") : t("已收录年份", "Recorded years")));
    if (e.person()) {
      d.menu.yearAwards = true;
      Collections.sort(
          awards, (a, b) -> Boolean.compare(!a.competition.isEmpty(), !b.competition.isEmpty()));
    }
    for (Archive.Award award : awards) {
      boolean personal = award.competition.isEmpty();
      QuickMenu.Choice item =
          d.menu
              .add(
                  personal ? Icon.MEDAL : Icon.CUP,
                  e.person() ? award.name(d.english) : award.years,
                  () -> {
                    int i = e.awards.indexOf(award);
                    if (i >= 0) e.cursor[2] = i;
                  })
              .award(award);
      if (e.person()) {
        item.value(personal ? t("个人奖项", "Individual") : t("球队冠军", "Team title"));
        if (!personal) item.detail(award.side(d.english));
      } else {
        Trophy trophy = Trophy.find(award.competition);
        if (trophy != null) item.detail(trophy.title(d.english, award.years));
      }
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
    if (e.career.input(d, key, now) || handle(key)) return true;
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
