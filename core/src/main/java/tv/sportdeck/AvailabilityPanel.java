package tv.sportdeck;

import java.util.*;

final class AvailabilityPanel extends Painter {
  AvailabilityPanel(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  static void rows(Studio ui, Match game, Analysis a) {
    ui.title = ui.t("伤停报告", "Availability");
    List<List<Analysis.Record>> teams = Arrays.asList(new ArrayList<>(), new ArrayList<>());
    for (Analysis.Record r : a.availability) teams.get(game.sideAt(r.side)).add(r);
    for (List<Analysis.Record> team : teams)
      Collections.sort(
          team,
          (x, y) -> {
            int diff = MatchReports.severity(x.detail) - MatchReports.severity(y.detail);
            return diff != 0 ? diff : Long.compare(y.date, x.date);
          });
    for (int i = 0; i < Math.max(teams.get(0).size(), teams.get(1).size()); i++) {
      Analysis.Record[] pair = new Analysis.Record[2];
      StringBuilder note = new StringBuilder();
      for (int side = 0; side < 2; side++) {
        if (i >= teams.get(side).size()) continue;
        Analysis.Record r = pair[side] = teams.get(side).get(i);
        note.append(game.teamAt(side).name(ui.d.english))
            .append("  ")
            .append(r.title)
            .append("  ")
            .append(status(r.detail, ui.d))
            .append("  ")
            .append(stamp(ui.d, r))
            .append("  ");
      }
      ui.row(Icon.INFO, note.toString(), "", "", null).reports = pair;
    }
  }

  static String stamp(Deck d, Analysis.Record r) {
    return r.date <= 0 ? d.tr("时间待定", "Time unknown") : Dates.format(r.date, "yyyy/MM/dd   HH:mm");
  }

  private static String status(String value, Deck d) {
    if (d.english) return value;
    switch (value) {
      case "Day-To-Day":
        return "每日观察";
      case "Suspended":
        return "停赛";
      case "Out":
        return "缺阵";
      case "Doubtful":
        return "出战存疑";
      case "Questionable":
        return "出战未定";
      case "Probable":
        return "有望出场";
      default:
        return value;
    }
  }

  void draw(Studio ui) {
    int at = ui.screen.cursor, first = at / 7 * 7;
    heading(Icon.WARNING, ui.title, 88, 173, 640, 47, ink);
    right((first / 7 + 1) + " / " + ((ui.rows.size() + 6) / 7), 1832, 173, 450, 27, muted);
    for (int side = 0; side < 2; side++) {
      Match.Team team = ui.screen.game.teamAt(side);
      float x = 88 + side * 888;
      badge(team, x + 38, 252, 66);
      teamLabel(team.name(en), x + 92, 252, 745, 35, ink);
      for (int i = first; i < Math.min(ui.rows.size(), first + 7); i++) {
        Analysis.Record r = ui.rows.get(i).reports[side];
        float y = 306 + (i - first) * 93;
        if (r != null) s.box(x, y, 856, 83, 24, i == at ? blend(card, blue, .13f) : card);
        if (r == null) {
          if (i == 0) left(t("暂无报告", "No report"), x + 29, y + 41, 680, 27, muted);
          continue;
        }
        int level = MatchReports.severity(r.detail);
        playerLabel(r.title, x + 27, y + 26, 524, 29, Surface.LEFT);
        left(stamp(d, r), x + 27, y + 61, 500, 22, muted);
        right(
            status(r.detail, d),
            x + 828,
            y + 42,
            263,
            29,
            level == 0 ? red : level == 1 ? orange : muted);
      }
    }
    ring(84, 302 + (at - first) * 93, 1752, 91, 26);
    footer(
        Icon.INFO,
        t("按报告状态分组", "Grouped by reported status"),
        hint(Icon.UPDOWN, "选择", "Select"),
        hint(Icon.LEFTRIGHT, "翻页", "Page"),
        hint(Icon.RETURN, "返回", "Back"));
  }
}
