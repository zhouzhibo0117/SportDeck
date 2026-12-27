package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** Archive-only players do not have a verified provider profile. Use their recorded awards. */
final class WinnerCard {
  private final SeasonAwards parent;
  private final Deck d;
  private final List<FootballAward> honours;
  private int cursor;
  private static final int PAGE = 6;

  WinnerCard(SeasonAwards parent, SeasonAwards.Row row) {
    this.parent = parent;
    d = parent.d;
    honours = new ArrayList<>(d.catalog.footballAwards(row.local));
    Collections.sort(honours, (a, b) -> Integer.compare(b.year, a.year));
    for (int i = 0; i < honours.size(); i++) {
      FootballAward item = honours.get(i);
      if (item.league == parent.league && item.year == parent.year && item.type == row.type)
        cursor = i;
    }
  }

  int first() {
    return cursor / PAGE * PAGE;
  }

  FootballAward selected() {
    return honours.get(cursor);
  }

  private String label(FootballAward item) {
    return item.name
        + " · "
        + RankingSeason.label(item.league, item.year)
        + " · "
        + item.type.text(d.english, item.league)
        + " · "
        + item.team(d.catalog).name(d.english);
  }

  String label() {
    return label(selected());
  }

  boolean input(Deck.Key k) {
    if (k == BACK) parent.archive = null;
    else if (k == OK) {
      FootballAward item = selected();
      Match.Team team = item.team(d.catalog);
      d.visit(new Subject(item.league, team, null));
      Directory.Entry entry = d.directory.current;
      if (entry != null && entry.team == team) entry.forEdition(item.year);
    } else if (k == UP || k == DOWN || k == PREV || k == NEXT) {
      int by = k == UP ? -1 : k == DOWN ? 1 : k == NEXT ? PAGE : -PAGE;
      cursor = Deck.clamp(cursor + by, honours.size());
    }
    return true;
  }

  void controls(SpokenControls c) {
    for (int i = first(); i < Math.min(first() + PAGE, honours.size()); i++) {
      final int row = i;
      c.button(
          label(honours.get(i)),
          808,
          343 + (i - first()) * 97,
          1006,
          84,
          !d.navigation && i == cursor,
          () -> {
            d.navigation = false;
            cursor = row;
          });
      c.identify("award-profile/" + selected().player + "/" + i);
    }
  }

  void draw(Painter p) {
    FootballAward a = selected();
    Match.Team team = a.team(d.catalog);
    p.heading(Icon.HISTORY, d.tr("历史球员档案", "Archive profile"), 93, 210, 720, 35, p.ink);
    p.panelBox(88, 268, 675, 678, 28);
    p.panelBox(790, 268, 1042, 678, 28);
    p.badge(team, 426, 415, 174);
    p.mid(a.name, 426, 570, 615, 42, p.ink);
    p.mid(team.name(p.en), 426, 633, 592, 31, p.blue);
    p.mid(
        a.league.label(p.en) + "   ·   " + RankingSeason.label(a.league, a.year),
        426,
        690,
        602,
        27,
        p.muted);
    p.s.line(142, 743, 709, 743, 1.5f, p.soft);
    if (a.goals.isEmpty()) {
      HonourArt.draw(p.s, a.league, a.type, a.year, 201, 837, 105, p.dark);
      p.mid(a.type.text(d.english, a.league), 487, 837, 439, 34, p.orange);
    } else {
      p.mid(a.games, 284, 817, 230, 44, p.ink);
      p.mid(d.tr("联赛出场", "League games"), 284, 881, 248, 25, p.muted);
      p.mid(a.goals, 568, 817, 230, 44, p.orange);
      p.mid(d.tr("联赛进球", "League goals"), 568, 881, 248, 25, p.muted);
    }
    p.heading(Icon.CUP, d.tr("获奖记录", "Honours"), 836, 307, 655, 29, p.ink);
    p.right((cursor + 1) + "  /  " + honours.size(), 1775, 307, 205, 25, p.muted);
    for (int i = first(); i < Math.min(first() + PAGE, honours.size()); i++) {
      FootballAward item = honours.get(i);
      float top = 343 + (i - first()) * 97;
      if (!d.navigation && cursor == i) {
        p.s.box(808, top, 1006, 84, 17, p.soft);
        p.ring(808, top, 1006, 84, 17);
      }
      HonourArt.draw(p.s, item.league, item.type, item.year, 851, top + 42, 57, p.dark);
      p.left(RankingSeason.label(item.league, item.year), 897, top + 42, 149, 27, p.blue);
      p.left(item.type.text(d.english, item.league), 1058, top + 42, 312, 28, p.ink);
      p.right(item.team(d.catalog).name(p.en), 1732, top + 42, 337, 25, p.muted);
      Icon.RIGHT.draw(p.s, 1771, top + 42, 26, p.muted);
    }
    p.footer(
        Icon.INFO,
        d.tr("按获奖年份排列", "By award year"),
        p.hint(Icon.UPDOWN, "选择记录", "Select record"),
        p.hint(Icon.OK, "球队档案", "Team profile"),
        p.hint(Icon.RETURN, "返回", "Back"));
  }
}
