package tv.sportdeck;

import java.util.*;

/** The match clock selects a list, not a tactical shape. The adjacent arrow visits one minute. */
final class FieldView implements MatchExtras.Page {
  final Match game;
  final Match.Detail detail;
  final List<Integer> times;
  final boolean[] valid = new boolean[2];
  final NavigableSet<Integer> changes = new TreeSet<>();
  int index;

  FieldView(Match game, Match.Detail detail) {
    this.game = game;
    this.detail = detail;
    int end =
        game.live()
            ? FieldList.mark(game.clock)
            : detail.analysis.duration >= 7200000 ? 12000 : 9000;
    TreeSet<Integer> available = new TreeSet<>();
    for (int i = 0; i < 2; i++) {
      FieldList field = detail.sides[i].field;
      if (field == null || game.live() && field.at.lastKey() > end) continue;
      valid[i] = true;
      available.addAll(field.at.keySet());
    }
    changes.addAll(available);
    changes.remove(0);
    if (!available.isEmpty()) {
      for (int m = 0; m <= end; m += 100) available.add(m);
      if (end > 0) available.add(end);
    }
    times = new ArrayList<>(available);
    index = times.size() - 1;
  }

  public void build(Studio u, Studio.Screen s) {
    u.title = u.t("场上名单", "On the pitch");
    u.caption = u.pair(game);
    if (MatchExtras.protectedGame(u, game)) return;
    if (index < 0) {
      u.info(
          Icon.INFO,
          u.t("仅能确认首发名单", "Starting XI only"),
          u.t("暂无完整的阵容变化记录", "Lineup changes unavailable"),
          "");
      return;
    }
    u.tip = u.t("左右逐分钟", "Left / right · Minute");
    int time = times.get(index);
    String label = FieldList.minute(time);
    u.caption = label + "   ·   " + u.t("已记录的换人和罚下", "Recorded changes & dismissals");
    Studio.Row minute = u.action(
        Icon.CLOCK,
        label + "   ·   " + u.t("选择分钟", "Choose minute"),
        u.t("按名单查看，不推断站位", "Roster only · No position estimates"),
        () -> {
          u.d.menu.start(Icon.CLOCK, u.t("选择分钟", "Choose minute"));
          for (int i = 0; i < times.size(); i++) {
            int item = i;
            int mark = times.get(i);
            boolean change = changes.contains(mark);
            u.d
                .menu
                .add(
                    change ? changeIcon(mark) : Icon.CLOCK, FieldList.minute(mark),
                    () -> {
                      index = item;
                      u.rebuild();
                    })
                .detail(change ? description(u, mark) : "")
                .current(index == i);
          }
          u.d.menu.cursor = index;
        });
    minute.aside = p -> preview(p, time);
    if (!changes.isEmpty()) {
      jump(u, s, changes.lower(time), true);
      jump(u, s, changes.higher(time), false);
    }
    for (int i = 0; i < 2; i++) {
      Match.Side side = detail.sides[i];
      Match.Team team = game.team(i);
      if (!valid[i]) {
        u.info(
            Icon.INFO, team.name(u.d.english), u.t("无法确认该队在场名单", "On-field list unavailable"), "");
        continue;
      }
      List<Match.Player> players = side.field.at.floorEntry(time).getValue();
      for (Match.Player p : players) {
        Subject who = new Subject(game.league, team, p);
        String tag =
            side.field.in.get(p.id) == 0
                ? u.t("首发", "Starter")
                : FieldList.minute(side.field.in.get(p.id)) + u.t(" 替补登场", " on");
        u.row(
                    Icon.JERSEY,
                    p.en,
                    team.name(u.d.english) + "   ·   " + tag,
                    p.number.isEmpty() ? "" : "#" + p.number,
                    () -> u.d.visit(who))
                .subject =
            who;
      }
    }
  }

  public boolean move(Studio u, Studio.Screen s, int dx) {
    index = Deck.clamp(index + dx, times.size());
    s.cursor = 0;
    u.rebuild();
    return true;
  }

  private boolean dismissal(FieldList field, int time) {
    for (String id : field.dismissed) if (field.out.get(id) == time) return true;
    return false;
  }

  private Icon changeIcon(int time) {
    for (int i = 0; i < 2; i++)
      if (valid[i] && dismissal(detail.sides[i].field, time)) return Icon.CARD;
    return Icon.SWAP;
  }

  private String description(Studio u, int time) {
    StringBuilder text = new StringBuilder();
    for (int i = 0; i < 2; i++) {
      if (!valid[i]) continue;
      FieldList field = detail.sides[i].field;
      if (!field.at.containsKey(time)) continue;
      if (text.length() > 0) text.append("    ·    ");
      text.append(game.team(i).scoreLabel(u.d.english)).append("  ");
      if (field.in.containsValue(time)) text.append(u.t("换人", "Substitution"));
      if (dismissal(field, time)) {
        if (field.in.containsValue(time)) text.append(" + ");
        text.append(u.t("罚下", "Dismissal"));
      }
    }
    return text.toString();
  }

  private void jump(Studio u, Studio.Screen s, Integer time, boolean back) {
    if (time == null) return;
    String label = back ? u.t("上一个变化", "Previous change") : u.t("下一个变化", "Next change");
    Studio.Row row = u.row(changeIcon(time), label, description(u, time), FieldList.minute(time),
        () -> {
          index = Collections.binarySearch(times, time);
          s.cursor = 0;
          u.rebuild();
        });
    row.aside = p -> preview(p, time);
  }

  private boolean preview(Painter p, int time) {
    if (ViewerPlayback.hidden(p.d, game)) return false;
    if (changes.contains(time)) {
      Icon icon = changeIcon(time);
      p.centered(icon, FieldList.minute(time), 413, 412, 530, 43,
          icon == Icon.CARD ? p.red : p.blue);
    } else p.mid(FieldList.minute(time), 413, 412, 530, 47, p.ink);
    int end = times.get(times.size() - 1);
    p.s.line(145, 502, 681, 502, 4, p.soft);
    for (int mark : changes) {
      float x = 145 + 536f * mark / Math.max(1, end);
      p.s.line(x, 490, x, 514, 5, changeIcon(mark) == Icon.CARD ? p.red : p.blue);
    }
    float cursor = 145 + 536f * time / Math.max(1, end);
    p.disc(cursor, 502, 12, p.ink);
    p.disc(cursor, 502, 7, p.bg);
    p.left("0′", 136, 546, 180, 23, p.muted);
    p.right(FieldList.minute(end), 689, 546, 180, 23, p.muted);
    p.s.line(413, 600, 413, 865, 2, p.soft);
    for (int i = 0; i < 2; i++) {
      float x = 257 + i * 312;
      p.badge(game.team(i), x, 613, 73);
      String label = game.team(i).scoreLabel(p.en);
      FieldList field = detail.sides[i].field;
      String count = valid[i] ? Integer.toString(field.at.floorEntry(time).getValue().size()) : "—";
      p.mid(label + "   ·   " + count, x, 690, 266, 29, GameChart.bySide(p, game, i));
      if (!valid[i] || time == 0 || !field.at.containsKey(time)) {
        p.mid(!valid[i] ? p.t("名单未知", "Unavailable")
            : time == 0 ? p.t("首发", "Starters") : p.t("本分钟无变化", "No change this minute"),
            x, 774, 265, 23, p.muted);
        continue;
      }
      List<Match.Player> changes = new ArrayList<>();
      for (Match.Player player : detail.sides[i].players)
        if (Integer.valueOf(time).equals(field.out.get(player.id))
            || Integer.valueOf(time).equals(field.in.get(player.id))) changes.add(player);
      int limit = changes.size() > 4 ? 3 : changes.size();
      for (int j = 0; j < limit; j++) {
        Match.Player player = changes.get(j);
        boolean off = Integer.valueOf(time).equals(field.out.get(player.id));
        boolean red = off && field.dismissed.contains(player.id);
        p.heading(red ? Icon.CARD : off ? Icon.DOWN : Icon.UP, player.en,
            x - 132, 746 + j * 41, 264, 23, red ? p.red : off ? p.orange : p.blue);
      }
      if (changes.size() > limit) p.mid("+" + (changes.size() - limit), x, 869, 140, 23, p.muted);
    }
    return true;
  }
}
