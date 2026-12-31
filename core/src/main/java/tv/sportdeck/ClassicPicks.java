package tv.sportdeck;

import java.util.*;

/** The local collection supplies the only frequency measure. No popularity feed is implied. */
final class ClassicPicks implements MatchExtras.Page {
  private final Deck deck;
  private final ExtraPreferences prefs;
  private final Classics index;
  private final Map<String, Integer> counts = new HashMap<>();
  private final Map<String, Subject> teams = new LinkedHashMap<>();
  private final SortedSet<Integer> decades = new TreeSet<>();

  ClassicPicks(Deck d, Classics classics) {
    deck = d;
    prefs = d.library.extras;
    index = classics;
    for (Classics.Entry entry : index.entries) {
      decades.add(decade(entry.game));
      for (Subject item : entry.cards)
        if (item.player == null) {
          teams.put(item.key, item);
          counts.put(item.key, counts.containsKey(item.key) ? counts.get(item.key) + 1 : 1);
        }
    }
  }

  boolean active() {
    return prefs.kind != 0
        || prefs.decade != 0
        || prefs.rare
        || !prefs.watched.isEmpty()
        || !prefs.less.isEmpty()
        || !prefs.drawn.isEmpty();
  }

  private static int decade(Match m) {
    return Integer.parseInt(Dates.eventDate(m.start, 0).substring(0, 3)) * 10;
  }

  private boolean matches(Classics.Entry entry) {
    Match m = entry.game;
    if (!deck.discover.accepts(m)
        || prefs.decade != 0 && prefs.decade != decade(m)
        || prefs.watched.contains(m.key)
        || prefs.drawn.contains(m.key)
        || ViewerPlayback.hidden(deck, m)) return false;
    if (prefs.kind == 1 && !Qualification.titleRound(m.context.stage)
        || prefs.kind == 2 && m.context.leg == 0 && !(m.nba() && m.context.series())
        || prefs.kind == 3 && !m.league.nationalTeams()) return false;
    return !prefs.rare
        || counts.get(entry.cards[0].key) == 1
        || counts.get(entry.cards[3].key) == 1;
  }

  List<Classics.Entry> available() {
    List<Classics.Entry> remaining = new ArrayList<>();
    for (Classics.Entry e : index.entries) if (matches(e)) remaining.add(e);
    return remaining;
  }

  boolean pick(long now) {
    List<Classics.Entry> choices = available();
    if (choices.isEmpty()) return false;
    if (choices.size() > 1) choices.remove(deck.discover.feature);
    List<Classics.Entry> preferred = new ArrayList<>();
    for (Classics.Entry e : choices)
      if (!prefs.less.contains(e.cards[0].key) && !prefs.less.contains(e.cards[3].key))
        preferred.add(e);
    if (!preferred.isEmpty()) choices = preferred;
    Collections.shuffle(choices);
    Classics.Entry entry = choices.get(0);
    prefs.drawn.add(entry.game.key);
    deck.changed = true;
    deck.discover.pick(entry, now);
    return true;
  }

  private String kind(int value) {
    switch (value) {
      case 1:
        return deck.tr("决赛", "Finals");
      case 2:
        return deck.tr("系列赛或两回合", "Series or two legs");
      case 3:
        return deck.tr("国家队", "National teams");
      default:
        return deck.tr("全部对决", "All matchups");
    }
  }

  private String decade(int year) {
    return year == 0 ? deck.tr("不限年代", "Any decade") : year + deck.tr(" 年代", "s");
  }

  private void refresh() {
    deck.changed = true;
    deck.studio.rebuild();
  }

  private void toggle(Set<String> keys, String id) {
    if (!keys.remove(id)) keys.add(id);
    if (keys == prefs.watched && !keys.contains(id)) prefs.drawn.remove(id);
    refresh();
  }

  private void reset() {
    prefs.watched.clear();
    prefs.less.clear();
    prefs.drawn.clear();
    prefs.decade = 0;
    prefs.kind = 0;
    prefs.rare = false;
    refresh();
  }

  private void undo(Studio u) {
    QuickMenu menu = deck.menu;
    menu.start(Icon.RETURN, u.t("撤销偏好", "Undo preferences"));
    for (Classics.Entry entry : index.entries)
      if (prefs.watched.contains(entry.game.key))
        menu.add(Icon.HISTORY, u.pair(entry.game), () -> toggle(prefs.watched, entry.game.key))
            .detail(u.t("恢复推荐", "Allow again"))
            .value(Dates.full(entry.game.start, deck.english));
    for (Subject team : teams.values())
      if (prefs.less.contains(team.key))
        menu.add(Icon.SHIELD, team.name(deck.english), () -> toggle(prefs.less, team.key))
            .team(team.team)
            .detail(u.t("恢复这队的推荐频率", "Restore normal priority"));
    menu.add(Icon.SYNC, u.t("重置偏好和抽选记录", "Reset preferences and draw history"), this::reset);
  }

  public void build(Studio u, Studio.Screen s) {
    u.title = u.t("经典抽选与专题", "Classic picks & stories");
    u.caption =
        deck.discover.control(deck.discover.filter)
            + "   ·   "
            + decade(prefs.decade)
            + "   ·   "
            + kind(prefs.kind);
    int n = available().size();
    u.row(
        Icon.SYNC,
        n == 0 ? u.t("当前范围已抽完", "No picks left in this selection") : u.t("随机抽一场", "Draw a game"),
        n == 0
            ? u.t("确认重开一批，或调整偏好", "OK for a new round or change filters")
            : u.t("抽完前不重复 · 已看过的除外", "No repeats · Watched games excluded"),
        u.t("剩余 ", "Left ") + n,
        () -> {
          if (n == 0) {
            prefs.drawn.clear();
            refresh();
            if (available().isEmpty())
              deck.message(
                  u.t("请调整筛选或撤销偏好", "Change filters or undo preferences"),
                  System.currentTimeMillis());
          } else if (pick(System.currentTimeMillis())) u.back();
        });
    u.action(
        Icon.PEOPLE,
        u.t("三至五场短专题", "Stories in 3–5 games"),
        u.t("球员与球队 · 从上次进度继续", "Players and teams · Resume where you left off"),
        () -> ClassicStories.show(deck, index));
    u.row(
        Icon.CALENDAR,
        u.t("比赛年代", "Decade"),
        u.t("按比赛日期", "By game date"),
        decade(prefs.decade),
        () -> {
          deck.menu.start(Icon.CALENDAR, u.t("选择年代", "Choose decade"));
          Set<Integer> choices = new TreeSet<>(decades);
          choices.add(0);
          for (int value : choices)
            deck.menu
                .add(
                    decade(value),
                    () -> {
                      prefs.decade = value;
                      refresh();
                    })
                .current(prefs.decade == value);
        });
    u.row(
        Icon.FILTER,
        u.t("对决类型", "Matchup"),
        "",
        kind(prefs.kind),
        () -> {
          deck.menu.start(Icon.FILTER, u.t("对决类型", "Matchup"));
          for (int i = 0; i < 4; i++) {
            int k = i;
            deck.menu
                .add(
                    kind(i),
                    () -> {
                      prefs.kind = k;
                      refresh();
                    })
                .current(prefs.kind == i);
          }
        });
    u.row(
        Icon.SHIELD,
        u.t("少见球队", "Rarely featured teams"),
        u.t("至少一队在精选库中仅出现一次", "At least one team appears only once in this collection"),
        u.on(prefs.rare),
        () -> {
          prefs.rare = !prefs.rare;
          refresh();
        });
    Classics.Entry entry = deck.discover.feature;
    boolean watched = prefs.watched.contains(entry.game.key);
    u.action(
        Icon.HISTORY,
        watched ? u.t("撤销看过了", "Undo watched") : u.t("这场看过了", "Mark this game watched"),
        u.pair(entry.game),
        () -> toggle(prefs.watched, entry.game.key));
    for (int side : new int[] {0, 3}) {
      Subject team = entry.cards[side];
      u.action(
                  Icon.SHIELD,
                  team.name(deck.english),
                  prefs.less.contains(team.key)
                      ? u.t("恢复推荐", "Restore priority")
                      : u.t("少推这队 · 排在其他候选之后", "Show less · Draw other teams first"),
                  () -> toggle(prefs.less, team.key))
              .subject =
          team;
    }
    u.action(
        Icon.RETURN,
        u.t("撤销或重置偏好", "Undo or reset"),
        u.t("包含看过的比赛和少推的球队", "Watched games and teams shown less"),
        () -> undo(u));
    SemanticAside summary =
        ClassicPanels.picks(
            entry.game,
            n,
            u.caption + (prefs.rare ? u.t(" · 少见球队", " · Rare teams") : ""),
            watched);
    int seen = 0;
    for (Classics.Entry classic : index.entries)
      if (prefs.watched.contains(classic.game.key)) seen++;
    u.caption = u.t("已看过 ", "Watched ") + seen + " / " + index.entries.size();
    for (Studio.Row row : u.rows) if (row.subject == null) row.aside = summary;
  }
}
