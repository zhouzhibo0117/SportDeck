package tv.sportdeck;

import java.util.HashSet;
import java.util.Set;

/** One preview per fixture. Only a pre-game standings snapshot is safe to project. */
final class StandingsVisuals {
  private StandingsVisuals() {}

  static boolean playIn(Rankings table) {
    if (table == null || table.league != League.NBA || table.metric != Rankings.Metric.TABLE)
      return false;
    if (table.edition != 0) return table.edition >= 2021;
    String end = HonourList.year(table.season);
    return !end.isEmpty() && Integer.parseInt(end) >= 2021;
  }

  static boolean boundary(int rank) {
    return rank == 6 || rank == 7 || rank == 10 || rank == 11;
  }

  static String line(Deck d, Rankings.Row row, boolean modern) {
    if (!modern) return "";
    if (row.rank == 6) return d.tr("直通季后赛", "Playoff cutoff");
    if (row.rank == 10) return d.tr("附加赛", "Play-In cutoff");
    return "";
  }

  static SemanticRow team(Rankings.Row row, boolean selected, String line, String context,
      String value, boolean action) {
    return (p, x, y, w, h, focus) -> {
      float cy = y + h / 2;
      p.mid(row.rank > 0 ? "#" + row.rank : "–", x + 55, cy, 83, 26,
          selected ? p.blue : p.muted);
      p.badge(row.team, x + 139, cy, 56);
      String description = line.isEmpty() ? context : context.isEmpty() ? line : line + " · " + context;
      p.left(row.team.name(p.en), x + 189, description.isEmpty() ? cy : cy - 15,
          w - 547, 30, selected ? p.blue : p.ink);
      if (!description.isEmpty()) p.left(description, x + 189, cy + 18, w - 525, 22,
          line.isEmpty() ? p.muted : p.blue);
      if (selected) Icon.CHECK.draw(p.s, x + w - 319, cy, 29, p.blue);
      p.right(selected && action ? p.t("所选球队", "Selected team") : value,
          x + w - 68, cy, 230, 27, selected ? p.blue : p.ink);
      if (action) Icon.RIGHT.draw(p.s, x + w - 34, cy, 25, focus ? p.blue : p.muted);
      if (!line.isEmpty()) p.s.line(x + 35, y + h - 4, x + w - 35, y + h - 4, 3, p.blue);
      return true;
    };
  }

  static SemanticRow own(Match.Team team, int points) {
    return (p, x, y, w, h, active) -> {
      float cy = y + h / 2;
      p.badge(team, x + 60, cy, 58);
      p.left(p.t("本队赛后积分", "Projected team points"), x + 108, cy, w - 591, 28, p.ink);
      String[] labels = p.t("胜|平|负", "Win|Draw|Loss").split("[|]");
      for (int i = 0; i < 3; i++) {
        float cx = x + w - 382 + 125 * i;
        p.mid(labels[i], cx, cy - 18, 108, 22, p.muted);
        p.mid(String.valueOf(project(points, 0, i)), cx, cy + 16, 108, 30, p.blue);
      }
      return true;
    };
  }

  static void fixtures(Studio ui, Rankings table, String group, String id, int base,
      Iterable<Match> games) {
    Set<String> seen = new HashSet<>();
    for (Match game : games) {
      if (game.league != table.league || game.state != Match.State.PRE && !game.live()
          || game.home.id.isEmpty() || game.away.id.isEmpty() || game.home.id.equals(game.away.id)
          || id.equals(game.home.id) || id.equals(game.away.id) || !seen.add(game.key)) continue;
      int[] scores = {-1, -1};
      for (Rankings.Page page : table.pages) {
        if (!page.group.equals(group)) continue;
        for (Rankings.Row candidate : page.rows) {
          if (candidate.team.id.equals(game.home.id)) scores[0] = CompetitionReports.points(candidate);
          if (candidate.team.id.equals(game.away.id)) scores[1] = CompetitionReports.points(candidate);
        }
      }
      if (!near(scores[0], base) && !near(scores[1], base)) continue;
      String time = Dates.format(game.start, "HH:mm");
      String note = game.live() ? ui.t("进行中，积分榜可能已更新", "Live · table may include this game")
          : time + ui.t("   主胜 / 平 / 客胜   ", "   Home / Draw / Away   ")
              + projections(scores[0], 0) + "   ·   " + projections(scores[1], 1);
      Studio.Row row = ui.action(Icon.PULSE, ui.pair(game), note, () -> ui.d.visit(game));
      row.game = game;
      row.visual = (p, x, y, w, h, active) -> {
        float cy = y + h / 2;
        p.mid(game.live() ? p.t("进行中", "Live") : time, x + 86, cy - 15, 140, 26, p.blue);
        p.mid(Dates.shortDate(game.start, p.en), x + 86, cy + 16, 140, 21, p.muted);
        if (!game.live())
          p.left(p.t("赛后积分", "Projected points"), x + 220, cy - 31, w - 687, 20, p.muted);
        for (int side = 0; side < 2; side++) {
          Match.Team club = side == 0 ? game.home : game.away;
          float baseline = game.live() ? cy + (side == 0 ? -21 : 21) : cy - 2 + side * 32;
          p.badge(club, x + 188, baseline, game.live() ? 38 : 31);
          p.left(club.name(p.en), x + 220, baseline, w - 687, 25, p.ink);
        }
        if (game.live()) {
          p.mid(p.t("积分榜可能已更新", "Table may include this game"),
              x + w - 252, cy, 395, 23, p.muted);
        } else {
          for (int k = 0; k < 3; k++) {
            float cx = x + w - 382 + k * 125;
            p.mid(k == 0 ? p.t("主胜", "Home") : k == 1 ? p.t("平", "Draw") : p.t("客胜", "Away"),
                cx, cy - 30, 107, 20, p.muted);
            for (int side = 0; side < 2; side++) {
              int value = project(scores[side], side, k);
              String suffix = value == base ? " =" : value > base && scores[side] <= base ? " ↑" : "";
              p.mid(value < 0 ? "–" : value + suffix, cx, cy - 2 + side * 32, 112, 24,
                  suffix.isEmpty() ? p.ink : p.blue);
            }
          }
        }
        Icon.RIGHT.draw(p.s, x + w - 36, cy, 24, active ? p.blue : p.muted);
        return true;
      };
    }
  }

  private static boolean near(int points, int base) {
    return points >= 0 && Math.abs(base - points) <= 3;
  }

  static int project(int points, int side, int outcome) {
    return points < 0 ? -1 : points + (outcome == 1 ? 1 : side * 2 == outcome ? 3 : 0);
  }

  private static String projections(int points, int side) {
    return points < 0 ? "–" : project(points, side, 0) + " / " + project(points, side, 1)
        + " / " + project(points, side, 2);
  }
}
