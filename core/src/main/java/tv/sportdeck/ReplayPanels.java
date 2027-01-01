package tv.sportdeck;

/** Preview a demonstration or a set of slots without changing the viewer's selected games. */
final class ReplayPanels {
  static boolean demo(Painter p) {
    p.centered(Icon.HISTORY, p.t("末轮争冠演示", "Final-day demo"), 413, 427, 535, 36, p.ink);
    p.mid(p.t("虚构演示 · 初始积分", "Fictional teams · Starting points"), 413, 490, 550, 26, p.muted);
    for (int i = 0; i < 2; i++) {
      float cy = 594 + i * 118;
      p.s.box(128, cy - 48, 570, 96, 21, Painter.blend(p.card, p.blue, .08f));
      p.mid(i == 0 ? p.t("A 队", "Team A") : p.t("B 队", "Team B"), 225, cy, 153, 30, p.ink);
      p.mid("70", 337, cy, 65, 31, p.blue);
      p.mid("vs", 413, cy, 55, 23, p.muted);
      p.mid("40", 489, cy, 65, 31, p.blue);
      p.mid(i == 0 ? p.t("C 队", "Team C") : p.t("D 队", "Team D"), 601, cy, 153, 30, p.ink);
    }
    String start = p.t("从第 82 分钟开始", "Start at 82′");
    p.centered(Icon.PLAY, start, 413, 837, 542, 27, p.blue);
    ReplayCues.align(p, start);
    return true;
  }

  static boolean slots(Painter p, ParallelDay day, boolean automatic) {
    int count = day.games.size();
    p.centered(
        Icon.HISTORY,
        automatic
            ? p.t("同日比赛", "Games from the same day")
            : count + p.t(" 场已加入", count == 1 ? " game added" : " games added"),
        413,
        416,
        564,
        31,
        p.ink);
    for (int i = 0; i < (automatic || count < 2 ? 2 : 4); i++) {
      float cy = automatic || count < 2 ? 556 + i * 138 : 524 + i * 88;
      p.s.box(135, cy - 36, 556, 72, 18, Painter.blend(p.card, p.blue, .07f));
      if (i < count) {
        Match game = day.games.get(i).game;
        p.badge(game.teamAt(0), 183, cy, 55);
        p.badge(game.teamAt(1), 642, cy, 55);
        p.mid(p.d.studio.pair(game), 413, cy, 376, 24, p.ink);
      } else {
        p.centered(Icon.ARENA, p.t("待选比赛 ", "Game slot ") + (i + 1), 413, cy, 430, 26, p.muted);
      }
    }
    p.mid(
        count >= 2
            ? p.t("按确定同步开始", "OK to play together")
            : p.t("至少选择两场比赛", "Choose at least two games"),
        413,
        863,
        556,
        26,
        p.muted);
    return true;
  }
}
