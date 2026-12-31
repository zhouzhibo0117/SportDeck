package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;
import java.util.regex.Pattern;

/** Two views of the same edition records. Keep the selected award across grouping and late data. */
final class HonourList {
  private final Directory.Entry e;
  private final List<List<Archive.Award>> views = new ArrayList<>();
  private int revision = -1;
  private Archive.Award selectedEdition;
  boolean grouped, active;

  HonourList(Directory.Entry e) {
    this.e = e;
  }

  private static final Pattern YEAR_SEPARATOR =
      Pattern.compile("[\\s\\p{Zs}]*[\\p{Pd}/][\\s\\p{Zs}]*");

  static String year(String value) {
    value = value.trim();
    if (value.length() > 4) value = YEAR_SEPARATOR.matcher(value).replaceAll("-");
    if (value.matches("[0-9]{4}[-/][0-9]{4}")) return value.substring(5);
    if (value.matches("[0-9]{4}[-/][0-9]{2}")) {
      int start = Integer.parseInt(value.substring(0, 4));
      int end = start / 100 * 100 + Integer.parseInt(value.substring(5));
      return "" + (end < start ? end + 100 : end);
    }
    return value.matches("[0-9]{4}") ? value : "";
  }

  static String key(Archive.Award a) {
    if (!a.competition.isEmpty()) return "club/" + a.competition;
    if (a.nba != null) return "nba/" + a.nba.name();
    return "individual/" + a.title.replace('’', '\'').trim().toLowerCase(Locale.ROOT);
  }

  static boolean same(Archive.Award a, Archive.Award b) {
    if (!key(a).equals(key(b))) return false;
    String edition = year(a.years);
    return edition.isEmpty() ? a.years.equals(b.years) : edition.equals(year(b.years));
  }

  void refresh() {
    revision = -1;
    if (e.tab == 2) rows();
  }

  List<List<Archive.Award>> rows() {
    if (revision == e.awards.size()) return views;
    Archive.Award anchor =
        !views.isEmpty() ? views.get(Deck.clamp(e.cursor[2], views.size())).get(0) : null;
    views.clear();
    Map<String, List<Archive.Award>> index = new LinkedHashMap<>();
    List<Archive.Award> ordered = new ArrayList<>();
    for (Archive.Award award : e.awards) if (visible(award)) ordered.add(award);
    Collections.sort(ordered, (a, b) -> year(b.years).compareTo(year(a.years)));
    for (Archive.Award a : ordered) {
      if (!grouped) {
        views.add(Collections.singletonList(a));
        continue;
      }
      String key = key(a);
      if (!index.containsKey(key)) {
        List<Archive.Award> group = new ArrayList<>();
        index.put(key, group);
        views.add(group);
      }
      index.get(key).add(a);
    }
    revision = e.awards.size();
    if (anchor != null) select(anchor);
    e.cursor[2] = Deck.clamp(e.cursor[2], views.size());
    return views;
  }

  private boolean visible(Archive.Award record) {
    if (!e.through) return true;
    String dated = year(record.years);
    return !dated.isEmpty() && Integer.parseInt(dated) <= e.careerYear;
  }

  int total() {
    int n = 0;
    for (List<Archive.Award> group : rows()) n += count(group);
    return n;
  }

  private void select(Archive.Award record) {
    for (int i = 0; i < views.size(); i++)
      if (views.get(i).contains(record)) {
        e.cursor[2] = i;
        return;
      }
  }

  void toggle() {
    List<Archive.Award> chosen = rows().get(e.cursor[2]);
    if (!grouped || !chosen.contains(selectedEdition)) selectedEdition = chosen.get(0);
    Archive.Award anchor = selectedEdition;
    grouped = !grouped;
    revision = -1;
    rows();
    select(anchor);
  }

  String mode(Deck d) {
    return grouped ? d.tr("按荣誉", "By honour") : d.tr("按时间", "Timeline");
  }

  static int count(List<Archive.Award> records) {
    int count = 0;
    for (Archive.Award a : records) count += a.count;
    return count;
  }

  static String date(Archive.Award a, boolean en) {
    if (!a.years.isEmpty()) return a.years;
    return (en ? "Undated" : "未标年份") + (a.count == 1 ? "" : " × " + a.count);
  }

  String label(Deck d, int i) {
    List<Archive.Award> group = rows().get(i);
    Archive.Award a = group.get(0);
    String value = RecordPainter.awardName(a, d.english, grouped);
    if (grouped) return value + " × " + count(group);
    return date(a, d.english) + "  " + value + "  " + CareerVisuals.side(d, e, a);
  }

  boolean input(Deck d, Deck.Key key) {
    if (e.tab != 2 || rows().isEmpty()) return false;
    if (key == LEFT || key == RIGHT) {
      active = false;
      return false;
    }
    if (key == OK) {
      if (active) details(d);
      else toggle();
      return true;
    }
    if (key == BACK && active) {
      active = false;
      return true;
    }
    if (key == DOWN && !active) {
      active = true;
      return true;
    }
    if (!active) return false;
    if (key == UP && e.cursor[2] == 0) {
      active = false;
      return true;
    }
    if (key == UP || key == DOWN || key == NEXT || key == PREV) {
      int step = key == NEXT || key == PREV ? e.size() : 1;
      e.cursor[2] =
          Deck.clamp(e.cursor[2] + (key == NEXT || key == DOWN ? step : -step), views.size());
      return true;
    }
    return false;
  }

  void details(Deck d) {
    List<Archive.Award> chosen = rows().get(e.cursor[2]);
    Archive.Award first = chosen.get(0);
    String target = year(first.years);
    List<Archive.Award> records = new ArrayList<>();
    if (grouped) records.addAll(chosen);
    else {
      for (Archive.Award a : e.awards) if (year(a.years).equals(target)) records.add(a);
      Collections.sort(
          records, (a, b) -> Boolean.compare(!a.competition.isEmpty(), !b.competition.isEmpty()));
    }
    String title =
        grouped
            ? RecordPainter.awardName(first, d.english, true)
            : target.isEmpty() ? d.tr("未标年份", "Undated") : target;
    if (grouped && e.person()) title += first.competition.isEmpty()
        ? d.tr(" · 个人奖项", " · Individual") : d.tr(" · 球队冠军", " · Team title");
    d.menu.start(Icon.CUP, title + "   ·   " + count(records));
    d.menu.yearAwards = true;
    for (Archive.Award a : records) {
      boolean personal = a.competition.isEmpty();
      String name = RecordPainter.awardName(a, d.english, false);
      String date = date(a, d.english);
      QuickMenu.Choice item =
          d.menu
              .add(
                  personal ? Icon.MEDAL : Icon.CUP,
                  grouped ? date : name,
                  () -> {
                    if (grouped) toggle();
                    select(a);
                    active = true;
                    if (!e.person()) Championship.open(d, e, a);
                  })
              .award(a);
      String side = CareerVisuals.side(d, e, a);
      item.detail(side.isEmpty() ? (grouped ? name : date) : side);
      if (!e.person() && Championship.subject(d, e, a) != null)
        item.value(d.tr("夺冠回顾", "Title history"));
      if (grouped && e.person()) {
        Match.Team team = CareerVisuals.honourTeam(d.catalog, e, a);
        item.team(team);
        item.visual = CareerVisuals.awardYear(date, side, team);
      } else if (e.person())
        item.value(personal ? d.tr("个人奖项", "Individual") : d.tr("球队冠军", "Team title"));
      if (a == (grouped && chosen.contains(selectedEdition) ? selectedEdition : first))
        d.menu.cursor = d.menu.items.size() - 1;
    }
    if (e.failed()) d.menu.add(Icon.SYNC, d.tr("重试", "Retry"), () -> d.directory.input(OK));
  }

  void controls(Deck d, SpokenControls controls) {
    controls.button(
        mode(d) + d.tr(" · 切换显示方式", " · Toggle view"),
        1300,
        422,
        488,
        59,
        !active,
        () -> active = false);
    controls.identify("profile/honours/mode");
    for (int i = e.offset(); i < Math.min(e.offset() + e.size(), e.count()); i++) {
      final int pos = i;
      controls.button(
          label(d, i),
          115,
          492 + 75 * (i - e.offset()),
          1688,
          68,
          active && e.cursor[2] == i,
          () -> {
            e.cursor[2] = pos;
            active = true;
          });
      controls.identify("profile/honours/" + i);
    }
  }
}
