package tv.sportdeck;

import static tv.sportdeck.Rankings.*;

import java.io.IOException;
import java.util.*;

/** Both columns always use one competition, edition, stage and metric. */
final class PlayerCompare {
  private final Deck d;
  private Subject first, second;
  private int year;
  private Metric metric;

  PlayerCompare(Deck deck) {
    d = deck;
  }

  boolean pending() {
    return first != null && second == null;
  }

  // Derive the cue from the actual comparison, never from a row index or a fading toast.
  boolean showProgress() {
    if (!pending() || d.studio.screen != null || d.about.isOpen()) return false;
    if (d.directory.current != null) return d.directory.current.person();
    return d.page == Deck.Page.RANKINGS
        && (d.data.view == DataHub.PLAYERS
            || d.data.view <= DataHub.HUB && d.browse.metric() != Metric.TABLE);
  }

  String nextStep() {
    return d.tr("再选一人", "Pick one more");
  }

  String progress() {
    return d.tr("已选 ", "Selected ") + first.player.en + " · " + nextStep();
  }

  String hint() {
    return first == null
        ? d.tr("先选一名球员", "Pick a first player")
        : first.player.en + (second == null ? "" : "  /  " + second.player.en);
  }

  // Show the effect of confirming, including the two cases that open another menu.
  String action(League league, Match.Player who) {
    if (!pending()) return d.tr("加入球员对比", "Compare players");
    if (league != first.league) return d.tr("重新选择赛事…", "Start a new comparison…");
    if (first.player.id.equals(who.id)) return d.tr("管理已选球员…", "Manage first pick…");
    return d.tr("与 " + first.player.en + " 对比", "Compare with " + first.player.en);
  }

  String detail(League league, Match.Player who) {
    if (!pending()) return hint();
    if (first.league != league) return first.league.label(d.english) + " → " + league.label(d.english);
    if (first.player.id.equals(who.id)) return progress();
    return first.player.en + "   ×   " + who.en;
  }

  String cancelLabel() {
    return d.tr("清除已选的 " + first.player.en, "Clear " + first.player.en);
  }

  void fromProfile(Directory.Entry e) {
    boolean nba = e.league.basketball();
    Metric stat = nba ? (e.totals ? Metric.PTS_TOTAL : Metric.PTS) : Metric.GOALS;
    if (d.browse.league == e.league
        && d.browse.metric() != Metric.TABLE
        && d.browse.season == e.careerYear) stat = d.browse.metric();
    add(new Subject(e.league, e.team, e.athlete), e.careerYear, stat);
  }

  void add(Subject who, int edition, Metric stat) {
    if (who.player == null || who.player.id.isEmpty()) {
      d.message(d.tr("缺少球员编号", "Missing athlete ID"), System.currentTimeMillis());
      return;
    }
    if (first == null || who.league != first.league) {
      if (first != null) {
        d.menu.start(Icon.WARNING, d.tr("赛事不同，重新选择？", "Different competition · Start over?"));
        d.menu
            .add(
                who.player.en,
                () -> {
                  clear();
                  add(who, edition, stat);
                })
            .detail(who.league.label(d.english));
        return;
      }
      first = who;
      metric = stat;
      year = edition;
      if (!showProgress()) d.message(progress(), System.currentTimeMillis());
      return;
    }
    if (edition != year && !who.league.basketball() && (!who.valid() || !first.valid())) {
      d.message(
          d.tr("该球员暂不支持跨赛季对比", "Season comparison unavailable for this player"),
          System.currentTimeMillis());
      return;
    }
    if (second != null && !first.key.equals(who.key) && !second.key.equals(who.key)) {
      d.menu.start(Icon.SWAP, d.tr("更换一名球员", "Replace one player"));
      d.menu.add(
          first.player.en,
          () -> {
            first = who;
            show();
          });
      d.menu.add(
          second.player.en,
          () -> {
            second = who;
            show();
          });
    } else if (first.key.equals(who.key) && second == null) {
      d.menu.start(Icon.PEOPLE, first.player.en);
      d.menu.add(d.tr("移出对比", "Remove from comparison"), this::clear);
    } else {
      if (second == null) second = who;
      show();
    }
  }

  void clear() {
    first = second = null;
  }

  private void show() {
    d.toastUntil = 0;
    Pair request = new Pair(first, second, metric, year);
    d.studio.read(Studio.View.COMPARE, request);
    Studio.Screen s = d.studio.screen;
    s.league = first.league;
    s.year = year;
    s.game = null;
    Rankings available = d.browse.ranking;
    if (request.matches(available)
        && request.row(available, first) != null
        && request.row(available, second) != null) {
      s.data = new Explorer.Data();
      s.data.table = available;
      s.due = Long.MAX_VALUE;
    }
    d.studio.rebuild();
  }

  static final class Pair implements Studio.Load {
    final Subject a, b;
    final Metric metric;
    final int edition;

    Pair(Subject a, Subject b, Metric metric, int year) {
      this.a = a;
      this.b = b;
      this.metric = metric;
      edition = year;
    }

    boolean matches(Rankings table) {
      return table != null
          && table.league == a.league
          && table.edition == edition
          && table.metric == metric;
    }

    Row row(Rankings table, Subject who) {
      if (!matches(table)) return null;
      for (Page page : table.pages)
        for (Row r : page.rows)
          if (r.athlete != null && who.player.id.equals(r.athlete.id)) return r;
      return null;
    }

    private Row fallback(Feed feed, Subject who, int at) throws IOException {
      if (feed.archive() == null || !who.valid() || at <= 0) return null;
      League l = who.league;
      Archive.Season found = null;
      for (Archive.Season item : feed.archive().seasons(l, who.player.id, who.team.id)) {
        if (item.year != RankingSeason.provider(l, at)
            || !l.key.equals(item.competition)
            || (!l.basketball()
                && (l.nationalTeams() ? Archive.Side.NATIONAL : Archive.Side.CLUB) != item.side))
          continue;
        if (found != null) return null;
        found = item;
      }
      if (found == null) return null;
      if (metric.isTotal()) found = found.cumulative;
      if (found == null || found.values.length < 7) return null;
      String[] c = found.values;
      String[] values =
          l.basketball()
              ? new String[] {c[0], c[2], c[3], c[4], c[5], c[6]}
              : new String[] {"–", c[metric == Metric.GOALS ? 1 : 2]};
      return new Row(
          0, Subject.team("", found.team, found.zh, "", ""), who.player.en, values, who.player);
    }

    public Explorer.Data load(Feed feed) throws IOException {
      Rankings table = feed.rankings(a.league, metric, edition);
      if (!matches(table)) throw new IOException("Mismatched season");
      String end = HonourList.year(table.season);
      int at = edition > 0 ? edition : end.isEmpty() ? 0 : Integer.parseInt(end);
      Explorer.Data data = new Explorer.Data();
      List<Row> pair = new ArrayList<>();
      for (Subject who : Arrays.asList(a, b)) {
        Row line = row(table, who);
        if (line == null) {
          try {
            line = fallback(feed, who, at);
          } catch (IOException ex) {
            data.partial = true;
          }
        }
        if (line != null) pair.add(line);
      }
      List<Page> pages = new ArrayList<>();
      paginate(pages, "", pair);
      data.table = new Rankings(a.league, metric, table.season, pages, edition);
      return data;
    }
  }

  private void seasons(Pair p) {
    if (!p.a.league.basketball() && (!p.a.valid() || !p.b.valid())) {
      d.menu.start(
          Icon.INFO, d.tr("该球员暂不支持跨赛季对比", "Season comparison unavailable for this player"));
      d.menu.add(RankingSeason.label(p.a.league, p.edition), () -> {}).current(true);
      return;
    }
    d.menu.start(Icon.HISTORY, d.tr("同时切换赛季", "Season for both players"));
    d.menu.columns = 4;
    List<Integer> years = RankingSeason.years(p.a.league, System.currentTimeMillis());
    years.add(0, 0);
    for (int y : years) {
      if (y == p.edition) d.menu.cursor = d.menu.items.size();
      d.menu
          .add(
              y == 0 ? d.tr("最新", "Latest") : RankingSeason.label(p.a.league, y),
              () -> {
                first = p.a;
                second = p.b;
                year = y;
                metric = p.metric;
                d.studio.back();
                show();
              })
          .current(y == p.edition);
    }
  }

  void build(Studio.Screen s) {
    Studio ui = d.studio;
    ui.title = d.tr("球员对比", "Player comparison");
    if (!(s.query instanceof Pair)) return;
    Pair p = (Pair) s.query;
    League l = p.a.league;
    Rankings table = s.data == null ? null : s.data.table;
    String label =
        p.edition > 0
            ? RankingSeason.label(l, p.edition)
            : table == null || table.season.isEmpty() ? d.tr("最新", "Latest") : table.season;
    ui.caption = l.label(d.english) + "   ·   " + label;
    String scope =
        l.basketball()
            ? p.metric.isTotal()
                ? d.tr("常规赛累计", "Regular season totals")
                : d.tr("常规赛场均", "Regular season per game")
            : p.metric.title(d.english, l) + d.tr(" · 赛季累计", " · Season totals");
    ui.action(Icon.CALENDAR, d.tr("更换赛季", "Change season"), scope, () -> seasons(p));
    StatGaps gaps =
        table == null || s.data.partial || s.error ? null : StatGaps.compare(p, table);
    for (Subject who : Arrays.asList(p.a, p.b)) {
      Row row = p.row(table, who);
      String note =
          table == null
              ? d.tr("等待同口径数据", "Waiting for comparable records")
              : s.data.partial
                  ? d.tr("部分读取失败", "Partial load failure")
                  : d.tr("本赛季暂无该项数据", "No matching record this season");
      String difference = gaps == null ? "" : gaps.note(who == p.a, d.english);
      String spoken = null;
      if (row != null) {
        String[] labels =
            l.basketball()
                ? d.tr("出场|分|板|助|断|帽", "GP|PTS|REB|AST|STL|BLK").split("[|]")
                : new String[] {d.tr("出场", "GP"), p.metric.title(d.english, l)};
        StringBuilder values = new StringBuilder();
        for (int i = 0; i < labels.length; i++)
          values.append(labels[i]).append(" ").append(row.value(i, false)).append("    ");
        spoken = scope + "    " + values.toString().trim();
        if (!difference.isEmpty()) spoken += d.tr("    差值 ", "    Difference ") + difference;
        note = d.tr("出场 ", "GP ") + row.value(0, false) + "   ·   ";
        note += gaps != null ? (who == p.a ? d.tr("左侧", "Left") : d.tr("右侧", "Right"))
            : s.data.partial || s.error ? d.tr("部分数据读取失败", "Partial load failure")
            : d.tr("缺少同口径数据", "Incomplete comparison");
      }
      Subject entry = row == null ? who : new Subject(l, row.team, row.athlete);
      Studio.Row item = ui.row(
          Icon.JERSEY, who.player.en, note, row == null ? "" : row.team.name(d.english),
          row != null && entry.valid() ? () -> ProfilePeriod.visit(d, entry, p.edition) : null);
      item.subject = entry;
      item.spokenNote = spoken;
    }
    ui.action(
        Icon.SWAP,
        d.tr("更换球员", "Replace a player"),
        d.tr("返回榜单或档案，再选一人加入对比", "Add another player from rankings or a profile"),
        ui::back);
    ui.action(
        Icon.DELETE,
        d.tr("清空对比", "Clear comparison"),
        "",
        () -> {
          clear();
          ui.back();
        });
  }
}
