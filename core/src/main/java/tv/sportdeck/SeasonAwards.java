package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** Closing years are independent of the standings feed. Only the selected edition is decoded. */
final class SeasonAwards {
  static final int TOP = 169, WIDTH = 236;
  final DataHub hub;
  final Deck d;
  final List<Integer> years = new ArrayList<>();
  final List<Row> rows = new ArrayList<>();
  final List<Row> edition = new ArrayList<>();
  AwardLineup lineup;
  final List<Integer> groups = new ArrayList<>();
  int year, group, at, header;
  League league;
  WinnerCard archive;

  static final class Row {
    final AwardType type;
    final String name;
    final Subject subject;

    final String local;

    Row(AwardType type, String name, Subject subject) {
      this(type, name, subject, "");
    }

    Row(AwardType type, String name, Subject subject, String local) {
      this.local = local;
      this.type = type;
      this.name = name;
      this.subject = subject;
    }

    String name(Deck d) {
      return subject == null ? name : subject.name(d.english);
    }

    String label(Deck d) {
      return type.label(d) + "   " + name(d);
    }
  }

  SeasonAwards(DataHub hub) {
    this.hub = hub;
    d = hub.d;
  }

  void open() {
    hub.view = DataHub.AWARDS;
    league = hub.b.league;
    SortedSet<Integer> available = new TreeSet<>(Collections.reverseOrder());
    for (DataIndex.Entry title : hub.index.winners()) available.add(Integer.parseInt(title.year));
    available.addAll(d.catalog.awardYears(league));
    if (hub.b.season > 0) available.add(hub.b.season);
    years.clear();
    years.addAll(available);
    group = 0;
    choose(hub.b.season > 0 ? hub.b.season : years.get(0));
  }

  private void choose(int edition) {
    archive = null;
    lineup = null;
    year = edition;
    header = -1;
    at = 0;
    rows.clear();
    groups.clear();
    groups.add(0);
    for (DataIndex.Entry title : hub.index.winners())
      if (title.year.equals(Integer.toString(year)))
        rows.add(new Row(AwardType.TITLE, "", title.subject));
    String[] fields = d.catalog.awards(league, year);
    for (int i = 1; i < fields.length; i++) {
      int eq = fields[i].indexOf('=');
      if (eq < 1) continue;
      AwardType type = AwardType.valueOf(fields[i].substring(0, eq));
      if (!groups.contains(type.group)) groups.add(type.group);
      for (String winner : fields[i].substring(eq + 1).split(";")) {
        String[] parts = winner.split("~");
        String local = parts.length >= 3 && parts[1].startsWith("@") ? parts[1] : "";
        Subject who = linked(d.catalog, league, year, parts);
        rows.add(
            new Row(
                type, who != null && who.player != null ? who.player.en : parts[0], who, local));
      }
    }
    this.edition.clear();
    this.edition.addAll(rows);
    if (!groups.contains(group)) group = 0;
    if (group != 0)
      for (Iterator<Row> it = rows.iterator(); it.hasNext(); )
        if (it.next().type.group != group) it.remove();
    if (rows.isEmpty()) header = 0;
  }

  // Links are supplied only by an award record with verified athlete and team IDs.
  static Subject linked(Catalog c, League league, int year, String[] p) {
    if (p.length != 3) return null;
    if (!p[1].matches("[1-9][0-9]{0,15}") || !p[2].matches("[1-9][0-9]{0,15}")) return null;
    Match.Team t = team(c, league, p[2], year);
    if (t == null) return null;
    Match.Player a =
        PlayerNames.at(
            league, c.player(league, p[1], p[0], p[0], "", "", "", new String[0]), year, 0);
    return new Subject(league, t, a);
  }

  static Match.Team team(Catalog c, League league, String id, int year) {
    String key = league.sport() + "." + id, name = c.get(key, 2, "");
    if (name.isEmpty()) return null;
    return league.basketball()
        ? HistoricalTeams.season(
            Subject.team(
                id, name, c.get(key, 1, name), c.code(league, id, ""), c.badge(league, id, "")),
            year)
        : FootballAward.team(c, league, id, year);
  }

  String groupName(int which) {
    switch (which) {
      case 1:
        return d.tr("个人奖项", "Individual");
      case 2:
        return d.tr("最佳阵容", "Selections");
      case 3:
        return d.tr("特别荣誉", "Special awards");
      default:
        return d.tr("全部奖项", "All awards");
    }
  }

  boolean visible(int item) {
    return item == 0
        || item == 1 && groups.size() > 1
        || item == 2 && !hub.index.winners().isEmpty()
        || item == 3
        || item == 4 && groups.contains(2) && (group == 0 || group == 2);
  }

  String label(int item) {
    if (item == 0) return RankingSeason.label(league, year);
    if (item == 3) return d.tr("奖项一览", "Award list");
    if (item == 4) return d.tr("同屏阵容", "Full team");
    return item == 1 ? groupName(group) : d.tr("历届冠军", "Champions");
  }

  String focus() {
    if (archive != null) return archive.label();
    if (lineup != null) return rows.get(at).label(d);
    return header >= 0 ? label(header) : rows.get(at).label(d);
  }

  int first() {
    return at / hub.pageSize() * hub.pageSize();
  }

  int end() {
    return Math.min(rows.size(), first() + hub.pageSize());
  }

  int x(int item) {
    int x = 1848;
    for (int i = 4; i >= item; i--) if (visible(i)) x -= WIDTH + 16;
    return x;
  }

  int y(int index) {
    return 341 + (index - first()) * hub.rowHeight();
  }

  private void history() {
    hub.view = DataHub.CHAMPIONS;
    hub.index.reset();
    List<DataIndex.Entry> list = hub.index.list();
    for (int i = 0; i < list.size(); i++)
      if (list.get(i).year.equals(Integer.toString(year))) {
        hub.index.at = i;
        break;
      }
  }

  void select(AwardType type) {
    if (group != 0 && type.group != group) {
      group = 0;
      choose(year);
    }
    for (int i = 0; i < rows.size(); i++)
      if (rows.get(i).type == type) {
        header = -1;
        at = i;
        return;
      }
  }

  void activate() {
    QuickMenu m = d.menu;
    if (header == 0) {
      m.start(Icon.CALENDAR, league.label(d.english) + "   ·   " + hub.label(DataHub.TITLES));
      m.columns = 4;
      for (int y : years) {
        if (y == year) m.cursor = m.items.size();
        m.add(RankingSeason.label(league, y), () -> choose(y)).current(y == year);
      }
    } else if (header == 1) {
      m.start(Icon.FILTER, hub.label(DataHub.TITLES));
      for (int i : groups) {
        if (i == group) m.cursor = m.items.size();
        m.add(
                groupName(i),
                () -> {
                  group = i;
                  choose(year);
                })
            .current(i == group);
      }
      m.add(Icon.HISTORY, d.tr("历届得主", "Past winners"), this::pastWinners);
    } else if (header == 2) history();
    else if (header == 3) AwardCoverage.open(this);
    else if (header == 4) lineup = new AwardLineup(this);
    else {
      Row selected = rows.get(at);
      if (selected.subject != null) {
        d.visit(selected.subject);
        hub.carrySeason(year);
      } else if (!selected.local.isEmpty()) {
        archive = new WinnerCard(this, selected);
      } else otherYears(selected.type);
    }
  }

  private void pastWinners() {
    QuickMenu menu = d.menu;
    menu.start(Icon.HISTORY, d.tr("历届得主", "Past winners"));
    Set<AwardType> types = EnumSet.noneOf(AwardType.class);
    for (int y : years) {
      String[] fields = d.catalog.awards(league, y);
      for (int i = 1; i < fields.length; i++) {
        int eq = fields[i].indexOf('=');
        if (eq > 0) types.add(AwardType.valueOf(fields[i].substring(0, eq)));
      }
    }
    for (AwardType type : types)
      menu.add(type.label(d), () -> otherYears(type))
          .award(Archive.Award.season(league, type, year));
  }

  private void otherYears(AwardType type) {
    QuickMenu m = d.menu;
    m.start(Icon.HISTORY, type.label(d));
    String prefix = type.name() + "=";
    for (int y : years)
      for (String field : d.catalog.awards(league, y)) {
        if (!field.startsWith(prefix)) continue;
        for (String name : field.substring(prefix.length()).split(";")) {
          String[] parts = name.split("~");
          Subject personRef = linked(d.catalog, league, y, parts);
          String person = personRef == null ? parts[0] : personRef.player.en;
          if (year == y && rows.get(at).name.equals(person)) m.cursor = m.items.size();
          QuickMenu.Choice item = m.add(
                  person,
                  () -> {
                    group = 0;
                    choose(y);
                    for (int i = 0; i < rows.size(); i++)
                      if (rows.get(i).type == type && rows.get(i).name.equals(person)) at = i;
                  })
              .award(Archive.Award.season(league, type, y))
              .value(RankingSeason.label(league, y))
              .current(y == year);
          PlayerVisuals.winner(item, personRef);
          if (personRef != null) item.detail(personRef.team.name(d.english));
        }
      }
  }

  boolean input(Deck.Key k) {
    if (archive != null) return archive.input(k);
    if (lineup != null) return lineup.input(k);
    if (k == BACK) hub.control(DataHub.TITLES);
    else if (k == OK) activate();
    else if (header >= 0) {
      if (k == DOWN && !rows.isEmpty()) header = -1;
      if (k == LEFT || k == RIGHT) {
        int step = k == LEFT ? -1 : 1;
        for (int n = header + step; n >= 0 && n < 5; n += step)
          if (visible(n)) {
            header = n;
            break;
          }
      }
    } else if (k == LEFT || k == RIGHT) {
      int i = years.indexOf(year) + (k == LEFT ? 1 : -1);
      if (i >= 0 && i < years.size()) choose(years.get(i));
    } else if (k == UP && at == 0) header = 0;
    else if (k == UP || k == DOWN || k == NEXT || k == PREV) {
      int by = k == UP ? -1 : k == DOWN ? 1 : k == NEXT ? hub.pageSize() : -hub.pageSize();
      at = Deck.clamp(at + by, rows.size());
    } else if (k == STAR && rows.get(at).subject != null) d.studio.toggle(rows.get(at).subject);
    return true;
  }

  void controls(SpokenControls c) {
    if (archive != null) {
      archive.controls(c);
      return;
    }
    if (lineup != null) {
      lineup.controls(c);
      return;
    }
    for (int i = 0; i < 5; i++) {
      if (!visible(i)) continue;
      final int button = i;
      c.button(
          label(i),
          x(i),
          TOP,
          WIDTH,
          76,
          !d.navigation && header == i,
          () -> {
            d.navigation = false;
            header = button;
          });
      c.identify("awards/action/" + i);
    }
    for (int i = first(); i < end(); i++) {
      final int index = i;
      c.button(
          rows.get(i).label(d),
          100,
          y(i),
          1720,
          hub.rowHeight() - 9,
          !d.navigation && header < 0 && i == at,
          () -> {
            d.navigation = false;
            header = -1;
            at = index;
          });
      c.identify("awards/" + league.key + "/" + year + "/" + i);
    }
  }
}
