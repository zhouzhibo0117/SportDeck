package tv.sportdeck;

import static tv.sportdeck.Rankings.Metric;

import java.util.*;

/** Only consult the coverage index when resolving a missing result, never while picking a year. */
final class EditionGuide {
  private final DataHub hub;
  private final Browse b;
  private final Deck d;
  private Browse prior;
  private int jump = -1;
  private int previousView, previousHeader;

  EditionGuide(DataHub hub) {
    this.hub = hub;
    b = hub.b;
    d = hub.d;
  }

  private String t(String zh, String en) {
    return d.tr(zh, en);
  }

  int earliest() {
    if (b.league.basketball()) return EarlyBasketball.since(b.metric());
    if (b.league == League.WORLD && b.metric() == Metric.ASSISTS) return 1966;
    return 0;
  }

  boolean early() {
    return b.season > 0 && b.season < earliest();
  }

  private boolean indexed(int year, Metric metric) {
    if (d.catalog == null) return false;
    if (b.league.basketball())
      return year >= EarlyBasketball.since(metric)
          && !d.catalog.get("early.table." + year, 1, "").isEmpty();
    return !d.catalog.get("leaders." + b.league.key + "." + year + "." + metric, 1, "").isEmpty();
  }

  void seasons(long now) {
    QuickMenu m = d.menu;
    m.start(
        Icon.CALENDAR,
        b.league.label(d.english) + "   ·   " + b.metric().title(d.english, b.league));
    m.columns = 4;
    m.add(t("最新", "Latest"), () -> choose(0)).current(b.season == 0);
    for (int year : RankingSeason.years(b.league, now)) {
      if (year == b.season) m.cursor = m.items.size();
      m.add(RankingSeason.label(b.league, year), () -> choose(year)).current(b.season == year);
    }
  }

  private void choose(int year) {
    b.chooseSeason(year);
    hub.header = -1;
    hub.index.reset();
  }

  private void jump(int year, int metric) {
    prior = new Browse();
    prior.large = b.large;
    prior.copyFrom(b);
    previousView = hub.view;
    previousHeader = hub.header;
    choose(year);
    hub.table(metric);
    jump = b.revision;
  }

  boolean back() {
    if (jump != b.revision || prior == null || d.pick >= 0 || hub.view != DataHub.TABLE)
      return false;
    b.copyFrom(prior);
    hub.view = previousView;
    hub.header = previousHeader;
    prior = null;
    hub.index.reset();
    return true;
  }

  String next() {
    if (b.noGroups()) return t("确定查看本届对阵", "OK for this edition’s bracket");
    if (early()) return t("确定跳至 ", "OK to jump to ") + RankingSeason.label(b.league, earliest());
    if (b.season > 0) return t("确定查看其他数据", "OK for more stats");
    return t("确定选择其他赛季", "OK to choose another season");
  }

  void resolve(long now) {
    if (b.noGroups()) BracketView.open(d.studio, b.league, b.season, BracketView.TREE, "");
    else if (early()) jump(earliest(), b.metricIndex);
    else if (b.season == 0) seasons(now);
    else {
      QuickMenu m = d.menu;
      m.start(Icon.HISTORY, b.seasonLabel(d.english) + t(" · 其他数据", " · More stats"));
      List<Metric> metrics = Metric.forLeague(b.league);
      for (int i = 0; i < metrics.size(); i++) {
        Metric stat = metrics.get(i);
        if (i == b.metricIndex
            || !indexed(b.season, stat) && !SeasonCoverage.verified(b.league, b.season, stat))
          continue;
        int index = i;
        m.add(stat.title(d.english, b.league), () -> jump(b.season, index));
      }
      for (int year : RankingSeason.years(b.league, now)) {
        if (year != b.season
            && (indexed(year, b.metric()) || SeasonCoverage.verified(b.league, year, b.metric())))
          m.add(b.metric().title(d.english, b.league), () -> jump(year, b.metricIndex))
              .value(RankingSeason.label(b.league, year));
      }
      if (hub.view <= DataHub.HUB
          && hub.titles()
          && (d.catalog.awards(b.league, b.season).length > 1 || title(b.season)))
        m.add(Icon.CUP, t("本届奖项", "Season awards"), hub.awards::open);
      m.add(Icon.CALENDAR, t("选择其他赛季", "Choose another season"), () -> seasons(now));
    }
  }

  private boolean title(int season) {
    for (DataIndex.Entry e : hub.index.winners())
      if (Integer.toString(season).equals(e.year)) return true;
    return false;
  }
}
