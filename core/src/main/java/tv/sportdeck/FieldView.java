package tv.sportdeck;

import java.util.*;

/** The match clock selects a list, not a tactical shape. The adjacent arrow visits one minute. */
final class FieldView implements MatchExtras.Page {
  final Match game;
  final Match.Detail detail;
  final List<Integer> times;
  final boolean[] valid = new boolean[2];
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
    u.action(
        Icon.CLOCK,
        label + "   ·   " + u.t("选择分钟", "Choose minute"),
        u.t("按名单查看，不推断站位", "Roster only · No position estimates"),
        () -> {
          u.d.menu.start(Icon.CLOCK, u.t("选择分钟", "Choose minute"));
          for (int i = 0; i < times.size(); i++) {
            int item = i;
            int mark = times.get(i);
            boolean change = false;
            for (Match.Side side : detail.sides)
              if (side.field != null && side.field.at.containsKey(mark)) change = true;
            u.d
                .menu
                .add(
                    FieldList.minute(mark),
                    () -> {
                      index = item;
                      u.rebuild();
                    })
                .detail(change ? u.t("名单变化", "Lineup change") : "")
                .current(index == i);
          }
          u.d.menu.cursor = index;
        });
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
}
