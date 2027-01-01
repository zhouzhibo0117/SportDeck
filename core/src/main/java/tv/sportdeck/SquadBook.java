package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** One competition and edition at a time. Only choosing all teams starts a league-wide read. */
final class SquadBook {
  static final int BATCH = 48;
  final DataHub hub;
  final Deck d;
  League league;
  int edition, generation, limit;
  long opened;
  SquadFeed.Clubs clubs;
  final Map<String, List<Match.Player>> squads = new HashMap<>();
  final Set<String> failed = new HashSet<>();
  private final SortedMap<String, Subject> people = new TreeMap<>();

  final List<Subject> rows = new ArrayList<>();
  boolean players, anchored;
  int club, at, header = -1, letter, position;

  String number = "";
  private final List<Integer> applied = new ArrayList<>();

  SquadBook(DataHub hub) {
    this.hub = hub;
    d = hub.d;
  }

  String t(String cn, String en) {
    return d.tr(cn, en);
  }

  void open(boolean all, long now) {
    generation++;
    if (league != hub.b.league
        || edition != hub.b.season
        || now < opened
        || now - opened >= 600000L
        || clubs == null
        || clubs.partial) {
      league = hub.b.league;
      edition = hub.b.season;
      opened = now;
      clubs = SquadFeed.fromTable(league, edition, hub.b.ranking);
      squads.clear();
      failed.clear();
      people.clear();
      limit = BATCH;
    }
    players = all;
    chooseClub(all ? 0 : 1);
  }

  void accept(SquadFeed.Clubs incoming) {
    if (incoming == null) {
      Map<String, Match.Team> found = new HashMap<>();
      Rankings table = hub.b.ranking;
      if (table != null && table.edition == edition && table.league == league)
        for (Rankings.Page page : table.pages)
          for (Rankings.Row r : page.rows)
            if (r.team.id.matches("[0-9]{1,16}")) found.put(r.team.id, r.team);
      if (edition == 0)
        for (Match m : d.boards.games(league))
          for (int i = 0; i < 2; i++)
            if (m.team(i).id.matches("[0-9]{1,16}")) found.put(m.team(i).id, m.team(i));
      // A single game day can omit most clubs. The local index covers current NBA teams only.
      if (edition == 0 && league == League.NBA && d.catalog != null) {
        RankingParser parser = new RankingParser(d.catalog);
        org.json.JSONObject empty = new org.json.JSONObject();
        for (int i = 1; i < Catalog.NBA_NAMES.length; i++) {
          String id = Integer.toString(i);
          if (!found.containsKey(id) && !d.catalog.get("nba." + id, 2, "").isEmpty())
            found.put(id, parser.team(league, empty, id, 0));
        }
      }
      incoming = new SquadFeed.Clubs(found.values(), true, RankingSeason.provider(league, edition));
    }
    clubs = incoming;
    club = Math.min(club, count());
    refresh();
  }

  boolean historical() {
    return league == League.NBA && edition > 0;
  }

  int count() {
    return clubs == null ? 0 : clubs.teams.size();
  }

  Match.Team team(int n) {
    return n <= 0 || n > count() ? null : clubs.teams.get(n - 1);
  }

  String name(int n) {
    if (n == 0) return t("全部球队", "All teams");
    return team(n) == null ? t("正在加载球队", "Loading teams") : team(n).name(d.english);
  }

  private static String surname(Match.Player p) {
    String shortName = p.shortEn;
    if (shortName.isEmpty()
        || shortName.equals(p.en)
        || shortName.matches("(?i)Jr[.]?|Sr[.]?|II|III|IV")) {
      String full = p.en.replaceFirst("(?i) (Jr[.]?|Sr[.]?|II|III|IV)$", "");
      shortName = full.substring(full.lastIndexOf(' ') + 1);
    }
    return Subject.fold(shortName);
  }

  void receive(Match.Team team, List<Match.Player> data) {
    if (data == null || data.isEmpty()) {
      failed.add(team.id);
      return;
    }
    squads.put(team.id, data);
    for (Match.Player p : data)
      people.put(
          surname(p) + " " + p.en + " " + p.id + " " + team.id, new Subject(league, team, p));
  }

  void refresh() {
    String anchor = anchored && !rows.isEmpty() ? rows.get(at).key : "";
    rows.clear();
    at = 0;
    Set<String> shown = new HashSet<>();
    String initial = letter == 0 ? "" : initial(letter).toLowerCase(Locale.ROOT);
    for (Map.Entry<String, Subject> entry : people.entrySet()) {
      Subject s = entry.getValue();
      if (club != 0 && (team(club) == null || !team(club).id.equals(s.team.id))) continue;
      if (letter != 0 && !entry.getKey().startsWith(initial)) continue;
      if (position != 0
          && ArchiveTools.position(league.basketball(), s.player.position) != position) continue;
      if (!number.isEmpty() && !s.player.number.equals(number)) continue;
      if (!shown.add(s.key)) continue;
      if (anchor.equals(s.key)) at = rows.size();
      rows.add(s);
    }
    if (header == 2 && !more()) header = 1;
  }

  private void chooseClub(int n) {
    club = n;
    number = "";
    applied.clear();
    letter = position = 0;
    anchored = false;
    header = -1;
    refresh();
  }

  int size() {
    return hub.pageSize();
  }

  int first(int row) {
    return row / size() * size();
  }

  String pageKey() {
    return club + "/" + first(at);
  }

  boolean busy() {
    if (clubs == null) return true;
    if (club > 0) return !done(team(club).id);
    for (int n = 1; n <= Math.min(limit, count()); n++) if (!done(team(n).id)) return true;
    return false;
  }

  boolean done(String id) {
    return squads.containsKey(id) || failed.contains(id);
  }

  boolean more() {
    if (busy()) return false;
    if (club > 0) return failed.contains(team(club).id);
    return clubs.partial || !failed.isEmpty() || nextBatch();
  }

  private boolean nextBatch() {
    return club == 0 && count() > limit;
  }

  private void retry() {
    if (!more()) return;
    generation++;
    if (nextBatch()) limit += BATCH;
    else if (!failed.isEmpty()) {
      failed.clear();
      if (historical()) {
        squads.clear();
        people.clear();
        refresh();
      }
    } else {
      clubs = null;
      squads.clear();
      people.clear();
      chooseClub(0);
    }
    header = -1;
  }

  private String initial(int n) {
    return n == 0 ? t("全部", "All") : String.valueOf((char) ('A' + n - 1));
  }

  String label(int item) {
    if (item == 0) return t("姓氏  ", "Surname  ") + (letter == 0 ? "A–Z" : initial(letter));
    if (item == 1)
      return position == 0
          ? t("全部位置", "All positions")
          : ArchiveTools.group(d, league.basketball(), position);
    if (item == 3) return number.isEmpty() ? t("球衣号码", "Shirt no.") : "#" + number;
    if (item == 4) return t("清除筛选", "Clear all");
    if (more()) {
      if (nextBatch()) return t("更多球队  ", "More  ") + Math.min(limit, count()) + "/" + count();
      return t("重试", "Retry")
          + (club == 0 && !failed.isEmpty() ? "  " + failed.size() + t(" 队", " teams") : "");
    }
    return t("正在加载", "Loading…");
  }

  boolean waitingForRows() {
    return applied.isEmpty() && busy();
  }

  String empty() {
    if (!applied.isEmpty())
      return t("已载入名单中无匹配 · 确认撤销上次筛选", "No matches in loaded squads · OK to undo last filter");
    if (busy()) return t("正在加载阵容…", "Loading squads…");
    if (more())
      return nextBatch()
          ? t("确认加载更多球队", "OK to load more teams")
          : t("名单不完整，确认重试", "Incomplete squads · OK to retry");
    return t("没有匹配的球员，按右键调整筛选", "No matches · Right to change filters");
  }

  String focus() {
    if (header >= 0) return label(header);
    if (!players) return name(club);
    if (rows.isEmpty()) return empty();
    Subject s = rows.get(at);
    return s.player.en
        + "  "
        + s.player.number
        + "  "
        + s.player.position
        + "  "
        + s.team.name(d.english);
  }

  private void filter(int item, int n) {
    if (item == 0) letter = n;
    if (item == 1) position = n;
    if (item == 3 && n == 0) number = "";
    applied.remove(Integer.valueOf(item));
    if (n > 0) applied.add(item);
    players = true;
    anchored = false;
    header = -1;
    refresh();
  }

  private void menu(int item) {
    if (item == 4) {
      chooseClub(club);
      players = true;
      return;
    }
    if (item == 3) {
      shirts();
      return;
    }
    if (item == 2) {
      retry();
      return;
    }
    QuickMenu m = d.menu;
    m.start(
        Icon.FILTER,
        item == 0 ? t("按姓氏首字母筛选", "Filter by surname initial") : t("按位置筛选", "Filter by position"));
    if (item == 0) m.columns = 6;
    for (int i = 0; i <= (item == 0 ? 26 : 5); i++) {
      if (item == 1 && i == 4 && league.basketball()) continue;
      int n = i;
      boolean current = n == (item == 0 ? letter : position);
      if (current) m.cursor = m.items.size();
      m.add(
              item == 0 ? initial(n) : ArchiveTools.group(d, league.basketball(), n),
              () -> filter(item, n))
          .current(current);
    }
  }

  private void shirts() {
    Set<String> numbers =
        new TreeSet<>(
            (a, b) -> {
              int order = Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
              return order == 0 ? a.compareTo(b) : order;
            });
    for (Subject s : people.values()) {
      if (club != 0 && (team(club) == null || !s.team.id.equals(team(club).id))) continue;
      if (s.player.number.matches("[0-9]{1,3}")) numbers.add(s.player.number);
    }
    QuickMenu m = d.menu;
    m.start(
        Icon.JERSEY,
        numbers.isEmpty()
            ? t("已载入名单未提供号码", "No numbers in loaded squads")
            : t("按球衣号码筛选", "Choose a shirt number"));
    m.columns = 6;
    m.add(t("全部", "All"), () -> filter(3, 0)).current(number.isEmpty());
    for (String value : numbers) {
      if (value.equals(number)) m.cursor = m.items.size();
      m.add(
              "#" + value,
              () -> {
                number = value;
                filter(3, 1);
              })
          .current(value.equals(number));
    }
  }

  boolean input(Deck.Key key, long now) {
    if (header >= 0) {
      if (key == LEFT || key == RIGHT) {
        int delta = key == LEFT ? -1 : 1;
        header = Deck.clamp(header + delta, 5);
        if (header == 2 && !more()) header += delta;
      } else if (key == DOWN || key == BACK) header = -1;
      else if (key == OK) menu(header);
      return true;
    }
    if (key == BACK || key == LEFT) {
      if (players && (key == LEFT || club != 0 || hub.cursor == DataHub.TEAM_BOOK)) players = false;
      else hub.control(hub.cursor);
    } else if (key == RIGHT) {
      if (players) header = 0;
      else players = true;
    } else if (key == UP || key == DOWN || key == PREV || key == NEXT) {
      int delta = key == UP ? -1 : key == DOWN ? 1 : key == NEXT ? size() : -size();
      if (key == UP && (players ? at : club) == 0) header = 0;
      else if (players) {
        at = Deck.clamp(at + delta, rows.size());
        anchored = !rows.isEmpty();
      } else if (clubs != null) {
        int n = Deck.clamp(club + delta, count() + 1);
        if (n != club) chooseClub(n);
      }
    } else if (key == OK || key == STAR) {
      if (!players && club == 0 && count() > 0) {
        if (key == OK) players = true;
        return true;
      }
      if (players ? rows.isEmpty() : team(club) == null) {
        if (key == OK) {
          if (players && !applied.isEmpty()) filter(applied.get(applied.size() - 1), 0);
          else if (more()) retry();
          else if (!busy()) header = 0;
        }
        return true;
      }
      Subject s = players ? rows.get(at) : new Subject(league, team(club), null);
      if (EarlyBasketball.card(d, s.player, edition, key == STAR, now)) return true;
      if (key == STAR) d.studio.toggle(s);
      else {
        anchored = players;
        d.visit(s);
        hub.carrySeason(edition);
      }
    }
    return true;
  }

  static int toolX(int i) {
    return 720 + 224 * i;
  }

  int top(int i) {
    return 343 + (i % size()) * hub.rowHeight();
  }

  private void focusOn(boolean right, int index, int control) {
    d.navigation = false;
    if (control < 0) {
      if (right) {
        at = index;
        anchored = true;
      } else if (index != club) chooseClub(index);
    }
    header = control;
    players = right;
  }

  void controls(SpokenControls c) {
    boolean list = !d.navigation && header < 0;
    int h = hub.rowHeight() - 10;
    for (int i = 0; i < 5; i++) {
      if (i == 2 && !more()) continue;
      int n = i;
      c.button(
          label(i),
          toolX(i),
          169,
          212,
          76,
          !d.navigation && header == i,
          () -> focusOn(players, 0, n));
      c.identify("squad/filter/" + n);
    }
    for (int i = first(club); i < first(club) + size() && i <= Math.max(club, count()); i++) {
      int n = i;
      c.button(
          name(n), 100, top(i), 476, h, list && !players && club == i, () -> focusOn(false, n, -1));
      c.identify("squad/" + league.key + "/" + (team(i) == null ? i : team(i).id));
    }
    if (rows.isEmpty())
      c.button(empty(), 640, 565, 1164, 105, list && players, () -> focusOn(true, 0, -1));
    for (int i = first(at); i < first(at) + size() && i < rows.size(); i++) {
      int n = i;
      Subject s = rows.get(i);
      c.button(
          s.player.en
              + "  "
              + s.player.number
              + "  "
              + s.player.position
              + "  "
              + s.team.name(d.english),
          624,
          top(i),
          1196,
          h,
          list && players && at == i,
          () -> focusOn(true, n, -1));
      c.identify("squad/" + s.key);
    }
  }
}
