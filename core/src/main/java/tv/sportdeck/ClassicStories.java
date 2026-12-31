package tv.sportdeck;

import java.util.*;

/** A common player or team ID in the original game cards is required for every chapter. */
final class ClassicStories {
  final Subject subject;
  final List<Classics.Entry> chapters = new ArrayList<>();

  private ClassicStories(Subject subject) {
    this.subject = subject;
  }

  static List<ClassicStories> collect(Deck d, Classics index) {
    Map<String, ClassicStories> all = new LinkedHashMap<>();
    for (Classics.Entry e : index.entries) {
      if (!d.discover.accepts(e.game) || ViewerPlayback.hidden(d, e.game)) continue;
      for (Subject s : e.cards) {
        if (!s.valid()) continue;
        if (!all.containsKey(s.key)) all.put(s.key, new ClassicStories(s));
        all.get(s.key).chapters.add(e);
      }
    }
    List<ClassicStories> result = new ArrayList<>();
    for (ClassicStories story : all.values()) {
      List<Classics.Entry> list = story.chapters;
      if (list.size() < 3) continue;
      Collections.sort(list, (a, b) -> Long.compare(a.game.start, b.game.start));
      while (list.size() > 5) list.remove(0);
      result.add(story);
    }
    Collections.sort(
        result, (a, b) -> Boolean.compare(a.subject.player == null, b.subject.player == null));
    return result;
  }

  private int current(Deck d) {
    String key = d.library.extras.chapter.get(subject.key);
    for (int i = 0; i < chapters.size(); i++) if (chapters.get(i).game.key.equals(key)) return i;
    return -1;
  }

  private String relation(Classics.Entry e, boolean en) {
    Match m = e.game;
    for (Subject card : e.cards)
      if (subject.key.equals(card.key)) {
        if (card.player != null)
          return m.teamAt(0).name(en) + (en ? "  vs  " : "  对阵  ") + m.teamAt(1).name(en);
        Match.Team opponent = m.home.id.equals(card.team.id) ? m.away : m.home;
        return card.name(en) + (en ? " faced " : " 对阵 ") + opponent.name(en);
      }
    return "";
  }

  private void read(Deck d) {
    MatchExtras.open(
        d,
        (u, s) -> {
          u.title = subject.name(d.english);
          u.caption = u.t("按日期排列 · 确认查看本场记录", "By date · OK for the game record");
          int current = current(d);
          for (int i = 0; i < chapters.size(); i++) {
            Classics.Entry e = chapters.get(i);
            Match m = e.game;
            if (ViewerPlayback.hidden(d, m)) {
              u.info(Icon.INFO, u.t("已隐藏", "Hidden"), Dates.full(m.start, d.english), "");
              continue;
            }
            String caption =
                Dates.full(m.start, d.english)
                    + "   ·   "
                    + m.league.label(d.english)
                    + m.context.suffix(d.english);
            if (subject.player != null)
              for (Subject card : e.cards)
                if (card.key.equals(subject.key) && card.team != null) {
                  caption += "   ·   " + u.t("代表 ", "Played for ") + card.team.name(d.english);
                  break;
                }
            Studio.Row row =
                u.row(
                    Icon.HISTORY,
                    (i + 1) + "   " + relation(e, d.english),
                    caption,
                    current == i ? u.t("上次阅读", "Last read") : "",
                    () -> {
                      d.library.extras.chapter.put(subject.key, m.key);
                      d.changed = true;
                      d.visit(m);
                    });
            Subject hero = subject;
            for (Subject card : e.cards) if (card.key.equals(subject.key)) hero = card;
            ClassicPanels.chapter(row, hero, m, i + 1, chapters.size());
          }
        },
        Math.max(0, current(d)));
  }

  static void show(Deck d, Classics index) {
    MatchExtras.open(
        d,
        (u, s) -> {
          u.title = u.t("经典专题", "Classic stories");
          u.caption = u.t("依据比赛和出场记录", "Based on game and appearance records");
          for (ClassicStories story : collect(d, index)) {
            int last = story.current(d);
            String text =
                story.subject.player == null
                    ? u.t("同一球队的比赛", "Shared team")
                    : u.t("同一球员的出场记录", "Shared player");
            int size = story.chapters.size();
            u.row(
                        Icon.PEOPLE,
                        story.subject.name(d.english),
                        text,
                        last < 0 ? size + u.t(" 场", " games") : (last + 1) + " / " + size,
                        () -> story.read(d))
                    .subject =
                story.subject;
          }
          if (!d.library.extras.chapter.isEmpty())
            u.action(
                Icon.DELETE,
                u.t("清除阅读进度", "Clear reading progress"),
                "",
                () -> {
                  d.library.extras.chapter.clear();
                  d.changed = true;
                  u.rebuild();
                });
        },
        0);
  }
}
