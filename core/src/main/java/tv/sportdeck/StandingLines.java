package tv.sportdeck;

import java.util.*;

/** Compare published positions and actual games played, without simulating unverified rules. */
final class StandingLines {
  private final Deck d;
  private final Rankings.Row ref;
  private final String group;

  StandingLines(Deck d, Rankings.Row ref, String group) {
    this.d = d;
    this.ref = ref;
    this.group = group;
  }

  boolean boundary(List<Rankings.Row> all, int j) {
    Rankings.Row row = all.get(j);
    if (d.browse.league.basketball()) {
      if (StandingsVisuals.playIn(d.browse.ranking) && StandingsVisuals.boundary(row.rank)) return true;
      String a = row.note;
      return !a.isEmpty()
          && (j == 0
              || !a.equals(all.get(j - 1).note)
              || j + 1 == all.size()
              || !a.equals(all.get(j + 1).note));
    }
    return j > 0 && !row.zone.equals(all.get(j - 1).zone)
        || j + 1 < all.size() && !row.zone.equals(all.get(j + 1).zone);
  }

  String distance(Rankings.Row row) {
    return distance(d, ref, row, d.browse.league.basketball());
  }

  static String distance(Deck d, Rankings.Row ref, Rankings.Row row, boolean nba) {
    try {
      if (nba) {
        int wins = Integer.parseInt(row.cells[0]) - Integer.parseInt(ref.cells[0]);
        int losses = Integer.parseInt(row.cells[1]) - Integer.parseInt(ref.cells[1]);
        return String.format(Locale.US, "%+.1f", (wins - losses) * .5) + d.tr(" 胜场", " games");
      }
      int gap = Integer.parseInt(row.cells[7]) - Integer.parseInt(ref.cells[7]);
      return gap == 0 && row != ref
          ? d.tr("同分", "Level on points")
          : String.format(Locale.US, "%+d", gap) + d.tr(" 分", " pts");
    } catch (NumberFormatException | IndexOutOfBoundsException missing) {
      return "–";
    }
  }

  private int games(Rankings.Row row) {
    int n = Integer.parseInt(row.cells[0]);
    return d.browse.league.basketball() ? n + Integer.parseInt(row.cells[1]) : n;
  }

  String context(Rankings.Row row, String zone) {
    String note = StandingLanguage.note(row.note, d.english, zone);
    try {
      int diff = games(row) - games(ref);
      if (diff != 0)
        note +=
            d.english
                ? "   " + Math.abs(diff) + (diff < 0 ? " in hand" : " more played")
                : (diff < 0 ? "   少赛 " : "   多赛 ") + Math.abs(diff) + " 场";
    } catch (NumberFormatException | IndexOutOfBoundsException ignored) {
    }
    Rankings.Row prior = d.data.ranks.previous(row, group);
    if (prior != null && prior.rank > 0 && row.rank > 0)
      note += d.tr("   上次更新 #", "   Previous #") + prior.rank + " → #" + row.rank;
    return note.trim();
  }

  void actions() {
    d.menu
        .add(
            Icon.INFO,
            d.tr("同分顺序与扣分按来源记录", "Tie-breaks and deductions follow the source"),
            () -> {})
        .detail(
            d.tr(
                "分差相对选中球队 · 少赛按已公布场次计算",
                "Gaps relative to selected team · games played as listed"));
    d.menu.add(Icon.INSIGHTS, d.tr("切换差距列", "Change gap column"), () -> d.data.ranks.menu(ref));
  }
}
