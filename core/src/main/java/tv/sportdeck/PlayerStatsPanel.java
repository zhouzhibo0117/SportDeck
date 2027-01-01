package tv.sportdeck;

import static tv.sportdeck.Surface.*;

import java.util.*;
import tv.sportdeck.Match.*;

/**
 * Published box-score lines for one team. A refresh can change the order without changing focus.
 */
final class PlayerStatsPanel {
  private static final int VISIBLE = 4;
  // SummaryParser's per-player fields. The first three are the columns in the scrolling list.
  private static final int[] BASKETBALL = {0, 1, 2, 6, 5, 11, 3, 4, 10, 7, 8, 9};
  private static final int[] FOOTBALL = {0, 1, 2, 3, 4, 5, 6, 7, 8};

  private final boolean en, dark;
  private final int ink, muted, track;
  private final String title;
  private String[] headers;
  private int[] order;
  private int slot, index;
  private String key = "", teamId = "";
  private List<Player> list = Collections.emptyList();
  private boolean active;

  PlayerStatsPanel(boolean en, boolean dark, int ink, int muted, int track) {
    this.en = en;
    this.dark = dark;
    this.ink = ink;
    this.muted = muted;
    this.track = track;
    title = t("球员数据", "Player stats");
  }

  private String t(String zh, String english) {
    return en ? english : zh;
  }

  boolean active() {
    return active;
  }

  void open() {
    close();
    active = true;
  }

  boolean close() {
    boolean wasOpen = active;
    active = false;
    slot = index = 0;
    key = teamId = "";
    list = Collections.emptyList();
    return wasOpen;
  }

  void move(int step) {
    if (!list.isEmpty()) index = Deck.clamp(index + step, list.size());
  }

  void team(int step) {
    slot = Deck.wrap(slot + step, 2);
    index = 0;
    list = Collections.emptyList();
  }

  private void roster(Match game, Detail detail) {
    Team team = game.teamAt(slot);
    if (!key.equals(game.key) || !teamId.equals(team.id)) {
      key = game.key;
      teamId = team.id;
      index = 0;
      list = Collections.emptyList();
      order = game.nba() ? BASKETBALL : FOOTBALL;
      headers =
          (game.nba()
                  ? t(
                      "得分|篮板|助攻|分钟|正负值|犯规|投篮中/投|三分中/投|罚球中/投|抢断|盖帽|失误",
                      "PTS|REB|AST|MIN|+/-|PF|FGM/A|3PM/A|FTM/A|STL|BLK|TO")
                  : t(
                      "进球|助攻|射门|射正|被犯规|犯规|黄牌|红牌|扑救",
                      "Goals|Assists|Shots|On target|Fouls won|Fouls|Yellow|Red|Saves"))
              .split("[|]");
    }
    // Pre-game lists contain season leaders, not this game's player lines.
    List<Player> next =
        detail == null || game.state == State.PRE
            ? Collections.emptyList()
            : detail.sides[game.sideAt(slot)].players;
    if (next == list) return;
    String id = list.isEmpty() ? "" : list.get(index).id;
    list = next;
    index = 0;
    if (!id.isEmpty())
      for (int i = 0; i < list.size(); i++) {
        if (id.equals(list.get(i).id)) {
          index = i;
          break;
        }
      }
  }

  private String value(Player p, int col) {
    int field = order[col];
    if (BoxScore.missing(p, field)) return "–";
    String v = p.stats[field];
    return order == BASKETBALL && (field == 3 || field == 4 || field == 10) ? BoxScore.made(v) : v;
  }

  String bind(Match game, Detail detail, String fallback) {
    roster(game, detail);
    StringBuilder text = new StringBuilder(title).append("  ").append(game.teamAt(slot).name(en));
    if (list.isEmpty()) return text.append("  ").append(fallback).toString();
    Player player = list.get(index);
    text.append("  ").append(player.en);
    for (int i = 0; i < order.length; i++)
      text.append("  ").append(headers[i]).append("  ").append(value(player, i));
    return text.toString();
  }

  int slot() {
    return slot;
  }

  String focusKey() {
    if (list.isEmpty() || order != BASKETBALL) return "";
    Player p = list.get(index);
    return teamId + "/" + (p.id == null || p.id.isEmpty() ? index + "/" + p.en : p.id)
        + "/" + value(p, 6) + "/" + value(p, 7) + "/" + value(p, 8);
  }

  void draw(
      Surface s,
      CompanionScore score,
      Catalog names,
      TeamColors colors,
      String notice,
      String empty,
      boolean relay,
      float shots) {
    int color = colors.slot(slot);
    Match game = score.game;
    if (!relay) {
      for (int i = 0; i < 2; i++) {
        int x = i == 0 ? 36 : 338;
        if (slot == i) {
          s.box(x - 16, 21, 158, 71, 18, Painter.alpha(colors.slot(i), 34));
          s.border(x - 16, 21, 158, 71, 18, 2, colors.slot(i));
        }
        if (!BadgePainter.crest(s, names, dark, game.teamAt(i), x + 14, 56, 48, 48))
          Icon.JERSEY.draw(s, x + 14, 56, 40, muted);
        line(
            s,
            i == 0 ? score.left : score.right,
            x + 86,
            56,
            88,
            25,
            CENTER,
            slot == i ? color : muted);
      }
      line(s, score.center, 250, 44, 118, 34, CENTER, ink);
      line(s, score.status, 250, 80, 138, 20, CENTER, muted);
    }
    line(s, title, 30, notice.isEmpty() ? 132 : 119, 190, notice.isEmpty() ? 26 : 23, LEFT, ink);
    if (!notice.isEmpty()) line(s, notice, 30, 144, 194, 20, LEFT, muted);
    if (list.isEmpty()) {
      Icon.JERSEY.draw(s, 250, 345, 72, muted);
      line(s, game.teamAt(slot).name(en), 250, 439, 434, 30, CENTER, color);
      line(s, empty, 250, 496, 434, 26, CENTER, muted);
    } else {
      for (int i = 0; i < 3; i++) line(s, headers[i], 277 + 76 * i, 132, 73, 22, CENTER, muted);
      int first = Math.max(0, Math.min(index - 1, list.size() - VISIBLE));
      for (int i = first; i < Math.min(first + VISIBLE, list.size()); i++) {
        int y = 179 + (i - first) * 45;
        boolean chosen = i == index;
        if (chosen) {
          s.box(19, y - 21, 452, 42, 12, Painter.alpha(color, dark ? 48 : 30));
          s.box(19, y - 13, 5, 26, 2, color);
        }
        Player p = list.get(i);
        String name = PlayerNames.onAir(p.en, p.shortEn);
        line(s, name, 35, y, 202, 23, LEFT, chosen ? ink : muted);
        for (int j = 0; j < 3; j++)
          line(s, value(p, j), 277 + 76 * j, y, 70, 25, CENTER, chosen ? color : ink);
      }
      if (list.size() > VISIBLE) {
        float step = 177f / list.size();
        s.box(477, 157, 4, 177, 2, track);
        s.box(477, 157 + first * step, 4, VISIBLE * step, 2, color);
      }
      Player p = list.get(index);
      s.box(18, 352, 464, 309, 21, dark ? 0xff0c1b30 : 0xffe4eef9);
      line(s, PlayerNames.onAir(p.en, p.shortEn), 34, 383, 324, 27, LEFT, ink);
      line(s, (index + 1) + " / " + list.size(), 464, 383, 101, 22, RIGHT, color);
      s.line(34, 411, 466, 411, 1, track);
      int rows = (order.length - 3) / 3;
      for (int i = 3; i < order.length; i++) {
        float x = 250 + (i % 3 - 1) * 149;
        float y = 418 + (i / 3 - .5f) * 238 / rows;
        line(s, headers[i], x, y - 17, 140, 21, CENTER, muted);
        String number = value(p, i);
        line(s, number, x, y + 15, 141, 30, CENTER, ink);
        if (order == BASKETBALL && i >= 6 && i <= 8)
          PanelCues.attempts(s, number, x, y+15, shots, track, color);
      }
    }
    Icon.UPDOWN.draw(s, 28, 724, 32, 0xffbad6f3);
    line(s, t("选人", "Player"), 53, 724, 96, 23, LEFT, 0xffe7f1ff);
    Icon.LEFTRIGHT.draw(s, 188, 724, 32, 0xffbad6f3);
    line(s, t("换队", "Team"), 215, 724, 94, 23, LEFT, 0xffe7f1ff);
    Icon.RETURN.draw(s, 374, 724, 27, 0xffbad6f3);
    line(s, t("返回", "Back"), 400, 724, 84, 23, LEFT, 0xffe7f1ff);
  }

  private static void line(
      Surface s, String text, float x, float y, float room, float size, int align, int ink) {
    TextFit.line(s, text, x, y, room, size, true, align, ink);
  }
}
