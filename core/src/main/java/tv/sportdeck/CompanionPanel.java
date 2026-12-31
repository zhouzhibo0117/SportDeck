package tv.sportdeck;

import static tv.sportdeck.Surface.*;

/** Two cards in a 500 × 756 column. The footer describes only actions that work right now. */
final class CompanionPanel {
  private final WatchSession session;
  private final boolean en, dark;
  private final int ink, subtle, accent;
  private final CompanionScore[] rows = new CompanionScore[2];
  private int count, cursor;
  private long now;
  private boolean busy;
  private String action;

  CompanionPanel(WatchSession session, boolean en, boolean dark) {
    this.session = session;
    this.en = en;
    this.dark = dark;
    ink = dark ? 0xfff7fbff : 0xff101e35;
    subtle = dark ? 0xffbbcee5 : 0xff405570;
    accent = dark ? 0xff84d6ff : 0xff075da7;
  }

  private String t(String zh, String english) {
    return en ? english : zh;
  }

  String bind(int selected, boolean failed, long time) {
    now = time;
    count = session.others.size();
    cursor = selected;
    busy = session.busy();
    action = "";
    if (count == 0) return t("暂无其他比赛", "No other games");
    for (int i = 0; i < count; i++)
      rows[i] = new CompanionScore(session, session.others.get(i), now, en);
    PlayerMotion.Score target = session.others.get(cursor);
    if (busy) action = t("切换中", "Switching…");
    else if (session.canSwitch(target)) {
      if (failed) action = t("重试", "Retry");
      else if (target.match.key.equals(session.previous)) action = t("上一场", "Previous");
      else action = t("切换比赛", "Switch");
    }
    CompanionScore r = rows[cursor];
    return r.league
        + "  "
        + r.game.teamAt(0).name(en)
        + "  "
        + r.center
        + "  "
        + r.game.teamAt(1).name(en)
        + "  "
        + r.status
        + "  "
        + action;
  }

  void draw(Surface s) {
    if (count == 0) {
      s.box(3, 192, 494, 308, 30, dark ? 0xff172d47 : 0xffe5eef8);
      Icon.CALENDAR.draw(s, 250, 289, 64, subtle);
      line(s, t("暂无其他比赛", "No other games"), 250, 368, 430, 31, CENTER, ink);
    } else {
      for (int i = 0; i < count; i++) {
        card(s, rows[i], count == 1 ? 175 : 350 * i, cursor == i);
      }
    }
    controls(s);
  }

  private void card(Surface s, CompanionScore row, float y, boolean focus) {
    Match m = row.game;
    int top = dark ? (focus ? 0xff194370 : 0xff1c304b) : (focus ? 0xffd9edff : 0xfff6faff);
    int base = dark ? (focus ? 0xff10294b : 0xff111f34) : (focus ? 0xfff5fbff : 0xffe5eef8);
    s.tint(3, y + 3, 494, 326, 30, top, base);
    s.border(
        3,
        y + 3,
        494,
        326,
        30,
        focus ? 5 : 2,
        focus ? (dark ? 0xff71ceff : 0xff298df0) : (dark ? 0xff314967 : 0xffb8cce0));
    if (!BadgePainter.leagueImage(s, dark, m.league, m, 48, y + 48, 44))
      (m.nba() ? Icon.BASKETBALL : Icon.BALL).draw(s, 48, y + 48, 35, ink);

    boolean live = row.revealed && m.live(), pre = m.state == Match.State.PRE;
    int statusInk = live ? (dark ? 0xffffb2ba : 0xffa1112b) : pre ? accent : subtle;
    String status = row.revealed && ViewerDesk.overdue(m, now) ? t("待确认", "Pending") : row.status;
    float pill = Math.min(264, 57 + s.measure(status, 23, true));
    float left = 472 - pill;
    float leagueRoom = left - 88;
    String league = s.measure(row.league, 21, true) <= leagueRoom ? row.league : m.league.tile(en);
    line(s, league, 77, y + 48, leagueRoom, 26, LEFT, ink);
    s.box(
        left,
        y + 26,
        pill,
        44,
        22,
        live ? (dark ? 0xff58283e : 0xffffe1e6) : Painter.blend(top, statusInk, .13f));
    Icon statusIcon =
        !row.revealed
            ? Icon.SHIELD
            : live ? Icon.LIVE : m.state == Match.State.FINAL ? Icon.FINISH : Icon.CLOCK;
    statusIcon.draw(s, left + 24, y + 48, 25, statusInk);
    line(s, status, left + 43, y + 48, pill - 54, 23, LEFT, statusInk);
    s.line(28, y + 91, 472, y + 91, 1.5f, Painter.alpha(subtle, 60));

    team(s, m.teamAt(0), row.left, 88, y);
    team(s, m.teamAt(1), row.right, 412, y);
    boolean date = pre || m.state == Match.State.FINAL && row.revealed;
    String detail = date ? Dates.compact(m.start, now, en) : row.updated;
    line(s, row.center, 250, y + (detail.isEmpty() ? 193 : 173), 175, 61, CENTER, ink);
    if (!detail.isEmpty()) {
      float textWidth = Math.min(144, s.measure(detail, 24, true));
      float start = 250 - (textWidth + 31) / 2;
      (date ? Icon.CALENDAR : Icon.SYNC).draw(s, start + 11, y + 231, 23, subtle);
      line(s, detail, start + 31, y + 231, 144, 24, LEFT, subtle);
    }
  }

  private void team(Surface s, Match.Team team, String name, float x, float y) {
    if (!BadgePainter.crest(s, session.names, dark, team, x, y + 181, 116, 108))
      Icon.JERSEY.draw(s, x, y + 181, 76, subtle);
    line(s, name, x, y + 275, 138, 30, CENTER, ink);
  }

  private void controls(Surface s) {
    // The footer is always on the black player surround, even with light cards.
    float y = count == 2 ? 721 : 557;
    if (busy) {
      Icon.SYNC.draw(s, 66, y, 27, 0xff84d6ff);
      line(s, action, 91, y, 203, 25, LEFT, 0xff84d6ff);
      Icon.RETURN.draw(s, 345, y, 27, 0xffbad6f3);
      line(s, t("取消", "Cancel"), 368, y, 117, 24, LEFT, 0xffe7f1ff);
      return;
    }
    if (count == 2) {
      s.box(12, y - 21, 61, 42, 12, 0xff23364e);
      Icon.UP.draw(s, 30, y, 23, 0xffd0eaff);
      Icon.DOWN.draw(s, 55, y, 23, 0xffd0eaff);
      line(s, t("选择", "Select"), 82, y, 80, 23, LEFT, 0xffe7f1ff);
    }
    if (!action.isEmpty()) {
      int start = count == 2 ? 191 : 34;
      s.box(start, y - 21, 54, 42, 12, 0xfface2ff);
      line(s, "OK", start + 27, y, 42, 22, CENTER, 0xff0b2842);
      line(s, action, start + 63, y, 312 - start, 23, LEFT, 0xffe7f1ff);
    }
    int x = count == 2 || !action.isEmpty() ? 399 : 216;
    Icon.RETURN.draw(s, x, y, 29, 0xffbad6f3);
    line(s, t("关闭", "Close"), x + 22, y, 78, 23, LEFT, 0xffe7f1ff);
  }

  private static void line(
      Surface s, String value, float x, float y, float room, float size, int align, int color) {
    TextFit.line(s, value, x, y, room, size, true, align, color);
  }
}
