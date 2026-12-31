package tv.sportdeck;

import java.util.*;

/**
 * The focused recap keeps the full, spoken player record. Its visual version has page-sized rows.
 */
final class FollowPanels {
  static void recap(
      Studio.Row row,
      Match game,
      List<Subject> people,
      Match.Detail detail,
      Map<String, Integer> pages) {
    if (people.isEmpty()) return;
    row.visual =
        (p, x, y, w, h, active) -> {
          if (ViewerPlayback.hidden(p.d, game)) return hidden(p, x, y, w, h);
          float cy = y + h / 2;
          p.badge(game.teamAt(0), x + 52, cy, 58);
          p.badge(game.teamAt(1), x + 116, cy, 58);
          p.left(row.name, x + 166, cy - 18, w - 381, 28, p.ink);
          Subject first = people.get(0);
          p.left(first.name(p.en), x + 166, cy + 19, 342, 24, p.muted);
          status(p, FollowRecap.status(game, detail, first), x + 607, cy + 19);
          int more = people.size() - 1;
          if (more > 0)
            p.left(
                p.t("另 " + more + " 人", "+" + more + " more"), x + 703, cy + 19, 125, 23, p.blue);
          p.right(game.displayScore(), x + w - 34, cy, 171, 34, p.ink);
          return true;
        };
    row.aside =
        p -> {
          if (ViewerPlayback.hidden(p.d, game)) return hidden(p, 88, 344, 650, 580);
          p.heading(Icon.PEOPLE, p.t("关注的球员", "Followed players"), 127, 404, 410, 31, p.ink);
          p.right("" + people.size(), 683, 404, 128, 32, p.blue);
          int total = (people.size() + 5) / 6;
          Integer saved = pages.get(game.key);
          int page = saved == null ? 0 : Math.min(total - 1, saved);
          int shown = Math.min(people.size() - page * 6, 6);
          for (int i = 0; i < shown; i++) {
            Subject who = people.get(i + page * 6);
            float cy = 488 + i * 67;
            int accent = who.team == null ? p.blue : who.team.color;
            p.disc(156, cy, 26, Painter.blend(p.soft, accent, .18f));
            ViewerType.player(p, who.league, who.player, 156, cy, 52);
            p.left(who.name(p.en), 202, cy, 318, 26, p.ink);
            status(p, FollowRecap.status(game, detail, who), 612, cy);
          }
          if (total > 1) {
            p.centered(
                Icon.LEFTRIGHT,
                p.t("球员 ", "Players ") + (page + 1) + " / " + total,
                413,
                884,
                530,
                24,
                p.blue);
          } else p.mid(Dates.stamp(game.start, p.en), 413, 884, 533, 24, p.muted);
          return true;
        };
  }

  private static boolean hidden(Painter p, float x, float y, float w, float h) {
    p.centered(
        Icon.SHIELD, p.t("揭晓后查看", "Reveal to view"), x + w / 2, y + h / 2, w - 72, 27, p.muted);
    return true;
  }

  private static void status(Painter p, Appearances.Status status, float x, float y) {
    boolean played = status == Appearances.Status.PLAYED;
    int color = played ? p.blue : p.muted;
    p.s.box(x - 81, y - 17, 162, 34, 17, Painter.alpha(color, played ? 35 : 21));
    p.mid(status.label(p.en), x, y, 149, 22, color);
  }

  static void tools(PersonalTools actions) {
    Studio u = actions.u;
    Deck d = u.d;
    int chosen = actions.tool;
    Icon[] icons = {Icon.SEARCH, Icon.HISTORY, Icon.CLOCK};
    String[] labels = {
      u.t("添加关注", "Find more"),
      u.t("我错过了什么", "While you were away"),
      u.t("临时关注", "Temporary follows")
    };
    Studio.Row action =
        u.action(
            icons[chosen],
            labels[chosen],
            u.t("左右切换操作", "Left / right for tools"),
            () -> {
              if (chosen == 0) u.open(Studio.View.FIND);
              else if (chosen == 1) MatchExtras.recap(d);
              else ShortFollow.manage(d);
            });
    action.spokenNote =
        u.t(
            "左右选择添加关注、我错过了什么或临时关注",
            "Left or right to find more, catch up, or manage temporary follows");
    action.visual =
        (p, x, y, w, h, active) -> {
          for (int i = 0; i < icons.length; i++) {
            float width = (w - 36) / 3, x0 = x + 18 + i * width;
            boolean hot = active && i == chosen;
            if (hot) p.s.box(x0 + 3, y + 15, width - 6, h - 30, 32, p.ink);
            p.centered(
                icons[i], labels[i], x0 + width / 2, y + h / 2, width - 28, 25, hot ? p.bg : p.ink);
          }
          return true;
        };
  }
}
