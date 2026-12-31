package tv.sportdeck;

import static tv.sportdeck.Studio.*;
import static tv.sportdeck.Surface.*;

import java.util.List;

/** One preview for the focused item. All figures refer to on-screen or already loaded records. */
final class CenterAside extends Painter {
  private final Studio ui;
  private final Screen screen;
  private final CenterRows rows;

  CenterAside(Surface surface, Deck deck, long now, CenterRows rows) {
    super(surface, deck, now);
    ui = d.studio;
    screen = ui.screen;
    this.rows = rows;
  }

  boolean preview(Row row) {
    if (row == null) return false;
    if (screen.view == View.FIND) {
      if (row.subject != null && !ui.personal.shelf.isEmpty()) recent();
      else if (row.icon == Icon.CUP) competitions();
      else if (row.icon == Icon.SEARCH || row.icon == Icon.CALENDAR) examples(row);
      else return false;
      return true;
    }
    if (screen.view == View.FOLLOW && row.icon == Icon.SEARCH) {
      summary(false);
      return true;
    }
    if (screen.view == View.SEARCH && row.icon == Icon.SEARCH) {
      summary(true);
      return true;
    }
    if (screen.view == View.REPLAY && screen.cursor == 0) {
      replay();
      return true;
    }
    if (row.game != null && screen.view != View.RECENT && screen.view != View.RACE) {
      game(row.game);
      return true;
    }
    Subject who =
        screen.view == View.RACE
                || screen.view == View.PERSON
                || screen.view == View.RECENT
                || screen.view == View.TARGET
            ? screen.subject
            : row.subject;
    if (who != null) {
      subject(who);
      return true;
    }
    switch (screen.view) {
      case MATCH:
      case NBA:
      case FOOT:
      case PREVIEW:
      case AVAILABILITY:
      case STARTERS:
      case UNITS:
        if (screen.game == null) return false;
        game(screen.game);
        return true;
      default:
        return false;
    }
  }

  private void wash(int color) {
    if (d.glass()) s.tint(89, 345, 648, 578, 37, blend(card, color, dark ? .17f : .1f), card);
  }

  private void summary(boolean search) {
    int[] totals = new int[4];
    if (search) {
      for (Row r : ui.rows) {
        if (r.game != null) totals[0]++;
        else if (r.subject != null) totals[ui.personal.kind(r.subject)]++;
      }
    } else for (Subject item : d.library.following.values()) totals[ui.personal.kind(item)]++;
    wash(blue);
    centered(
        search ? Icon.SEARCH : Icon.STARRED,
        search ? t("匹配结果", "Search results") : t("关注分布", "Your follows"),
        413,
        413,
        556,
        32,
        ink);
    int begin = search ? 0 : 1, peak = 1;
    for (int n : totals) peak = Math.max(peak, n);
    for (int i = begin; i < totals.length; i++) {
      String label;
      Icon mark;
      if (i == 0) {
        label = t("比赛", "Games");
        mark = Icon.ARENA;
      } else if (i == 1) {
        label = t("球队", "Teams");
        mark = Icon.SHIELD;
      } else if (i == 2) {
        label = t("球员", "Players");
        mark = Icon.JERSEY;
      } else {
        label = t("赛事", "Competitions");
        mark = Icon.CUP;
      }
      float y = 525 + (i - begin) * (search ? 86 : 107);
      heading(mark, label, 134, y, 209, 26, ink);
      s.box(361, y - 9, 244, 18, 9, soft);
      if (totals[i] > 0) s.box(361, y - 9, 244f * totals[i] / peak, 18, 9, i == 3 ? orange : blue);
      right("" + totals[i], 688, y, 70, 33, ink);
    }
    String hint =
        !search
            ? t("按确定添加关注", "Press OK to find more")
            : screen.error
                ? t("网络查询失败", "Online search unavailable")
                : screen.query != null && screen.data == null
                    ? t("正在查询网络", "Searching online")
                    : t("按确定修改搜索词", "Press OK to edit your search");
    mid(hint, 413, 860, 561, 26, search && screen.error ? red : muted);
  }

  private void examples(Row row) {
    wash(blue);
    boolean calendar = row.icon == Icon.CALENDAR;
    centered(
        row.icon,
        calendar ? t("按日期浏览", "Browse dates") : t("试试这些搜索词", "Try searching for"),
        413,
        416,
        568,
        32,
        ink);
    Match sample = screen.game;
    String month = Dates.format(now, "yyyyMM"), day = Dates.format(now, "yyyyMMdd");
    String first = sample == null ? League.NBA.label(en) : sample.teamAt(0).name(en);
    String[] names =
        calendar
            ? new String[] {Dates.pretty(day, en), t("最近七天", "Past week"), t("其他日期", "More dates")}
            : new String[] {first, month, day};
    for (int i = 0; i < names.length; i++) {
      float cy = 542 + i * 128;
      s.box(126, cy - 52, 574, 104, 23, blend(card, blue, .08f));
      if (i == 0 && !calendar && sample != null) badge(sample.teamAt(0), 186, cy, 69);
      else
        (i == 0 && !calendar ? Icon.BASKETBALL : i == 1 ? Icon.HISTORY : Icon.CALENDAR)
            .draw(s, 186, cy, 51, blue);
      left(names[i], 245, cy, calendar || i == 0 ? 422 : 186, 34, ink);
      if (!calendar && i != 0) right(Dates.pretty(names[i], en), 670, cy, 219, 23, muted);
    }
  }

  private void competitions() {
    wash(blue);
    int count = League.ALL.size();
    centered(Icon.CUP, count + t(" 项赛事", " competitions"), 413, 408, 562, 32, ink);
    // The heading owns its own band. Centre the last row even when it's incomplete.
    s.line(134, 447, 692, 447, 1.5f, alpha(muted, 56));
    CompetitionGrid grid = new CompetitionGrid(count);
    for (int n = 0; n < count; n++)
      rows.competition(League.ALL.get(n), grid.x(n), grid.y(n), grid.size);
  }

  private void recent() {
    wash(blue);
    List<Subject> items = ui.personal.shelf;
    centered(Icon.HISTORY, t("最近浏览", "Recently viewed"), 413, 421, 564, 29, muted);
    for (int j = 0; j < items.size(); j++) {
      Subject item = items.get(j);
      float x = 413 + (j - (items.size() - 1) * .5f) * 202;
      boolean chosen = screen.option == j;
      s.box(x - 92, 483, 184, 235, 25, chosen ? blend(card, blue, .2f) : soft);
      if (chosen) s.border(x - 92, 483, 184, 235, 25, 3, blue);
      if (item.player != null) {
        ViewerType.player(this, item.league, item.player, x, 563, 117);
      } else if (item.team != null) badge(item.team, x, 563, 106);
      else rows.competition(item.league, x, 563, 109);
      playerLabel(item.name(en), x, 661, 165, 24, CENTER);
    }
    centered(
        items.size() > 1 ? Icon.LEFTRIGHT : Icon.HISTORY,
        items.get(screen.option).meta(en),
        413,
        812,
        562,
        27,
        muted);
  }

  private void replay() {
    wash(blue);
    int count = ui.replay.games.size();
    if (count < 2) {
      centered(Icon.HISTORY, t("末轮争冠演示", "Final-day demo"), 413, 427, 535, 36, ink);
      mid(t("虚构的四支球队 · 两场比赛", "Four fictional teams · Two games"), 413, 520, 540, 27, muted);
      mid(t("A 队与 B 队同积 70 分", "Teams A and B start level on 70 points"), 413, 599, 539, 27, ink);
      mid(t("保留已选比赛", "Keeps your own games"), 413, 770, 540, 26, muted);
      return;
    }
    centered(
        Icon.HISTORY,
        count + t(" 场已加入", count == 1 ? " game added" : " games added"),
        413,
        416,
        564,
        31,
        ink);
    for (int i = 0; i < 4; i++) {
      float cy = 524 + i * 88;
      s.box(135, cy - 36, 556, 72, 18, blend(card, blue, .07f));
      if (i < count) {
        Match game = ui.replay.games.get(i).game;
        badge(game.teamAt(0), 183, cy, 55);
        badge(game.teamAt(1), 642, cy, 55);
        mid(ui.pair(game), 413, cy, 376, 24, ink);
      } else {
        s.line(178, cy, 646, cy, 3, alpha(muted, 61));
        disc(413, cy, 21, card);
        mid("" + (i + 1), 413, cy, 37, 24, muted);
      }
    }
    mid(
        count >= 2
            ? t("按确定同步开始", "OK to play together")
            : t("至少选择两场比赛", "Choose at least two games"),
        413,
        863,
        556,
        26,
        muted);
  }

  private void subject(Subject who) {
    int accent = who.team == null ? blue : blend(blue, who.team.color, .53f);
    wash(accent);
    boolean following = d.library.has(who);
    String kind =
        who.player != null
            ? t("球员", "Player")
            : who.team != null ? t("球队", "Team") : t("赛事", "Competition");
    heading(
        who.player != null ? Icon.JERSEY : who.team != null ? Icon.SHIELD : Icon.CUP,
        kind,
        130,
        402,
        311,
        25,
        muted);
    if (following)
      caption(Icon.STARRED, t("已关注", "Following"), 694, 402, 230, 25, orange, RIGHT, true, false);
    if (who.player != null || who.team == null) {
      disc(413, 572, 138, blend(card, accent, .13f));
      s.border(263, 422, 300, 300, 150, 2, alpha(accent, 81));
    }
    if (who.player != null) {
      ViewerType.player(this, who.league, who.player, 413, 572, 260);
      if (who.team != null && !who.team.id.isEmpty())
        badgeBesidePortrait(who.team, 413, 572, 150, 84);
    } else if (who.team != null) badge(who.team, 413, 572, 247, 209);
    else {
      Trophy trophy = Trophy.find(who.league.key);
      if (trophy == null) Icon.BALL.draw(s, 413, 572, 131, blue);
      else trophy.draw(s, 413, 572, 214, dark);
    }
    if (screen.view == View.PERSON && who.player == null) {
      int live = 0, next = 0, finals = 0;
      for (Row r : ui.rows) {
        if (r.game == null) continue;
        if (r.game.live()) live++;
        if (r.game.state == Match.State.PRE) next++;
        if (r.game.state == Match.State.FINAL) finals++;
      }
      if (live + next + finals > 0) {
        mid(t("已加载比赛", "Loaded games"), 413, 766, 546, 24, muted);
        centered(Icon.FINISH, t("完场 ", "Final ") + finals, 223, 843, 180, 26, ink);
        centered(
            live > 0 ? Icon.LIVE : Icon.PULSE,
            t("进行中 ", "Live ") + live,
            413,
            843,
            180,
            26,
            live > 0 ? red : ink);
        centered(Icon.CLOCK, t("赛前 ", "Next ") + next, 603, 843, 180, 26, ink);
        return;
      }
    }
    String identity = who.name(en), detail = who.meta(en);
    if (screen.view == View.RACE && screen.data != null && !ui.rows.isEmpty())
      detail = who.league.label(en) + "    " + ui.rows.get(0).value;
    else if (screen.view == View.PERSON) {
      identity =
          who.team != null && who.player != null && !who.team.name(en).isEmpty()
              ? who.team.name(en)
              : who.name(en);
      if (who.player != null) {
        String role =
            who.league.basketball() ? who.player.position : Formation.role(who.player, en);
        detail = who.league.label(en) + (role.isEmpty() ? "" : "   ·   " + role);
      }
    }
    playerLabel(identity, 413, 787, 565, 38, CENTER);
    mid(detail, 413, 869, 570, 26, muted);
  }

  private void game(Match source) {
    Match game = ViewerPlayback.visible(d, source);
    wash(blue);
    league(game, 151, 405, 47);
    left(game.league.label(en), 189, 405, 284, 27, ink);
    right(Dates.full(game.start, en), 695, 405, 210, 24, muted);
    for (int side = 0; side < 2; side++) {
      float x = side == 0 ? 236 : 590;
      Match.Team team = game.teamAt(side);
      badge(team, x, 550, 146, 129);
      playerLabel(team.name(en), x, 686, 246, 31, CENTER);
    }
    String display =
        game.scored()
            ? game.displayScore()
            : game.state == Match.State.PRE ? Dates.format(game.start, "HH:mm") : "–";
    mid(display, 413, 527, 192, 57, ink);
    centered(statusIcon(game), phaseLabel(game), 413, 594, 193, 24, game.live() ? red : muted);
    s.line(133, 746, 693, 746, 1.5f, alpha(muted, 57));
    String series = game.context.seriesLabel(game, en);
    if (series.isEmpty() && (game.nba() ? periods(game) : possession(game))) return;
    String context = game.context.label(en);
    if (!series.isEmpty()) context = context.isEmpty() ? series : context + "   ·   " + series;
    if (context.isEmpty() && game.venue.isEmpty()) context = game.league.label(en);
    if (!context.isEmpty()) mid(context, 413, game.venue.isEmpty() ? 832 : 799, 562, 28, ink);
    if (!game.venue.isEmpty())
      centered(Icon.LOCATION, game.venue, 413, context.isEmpty() ? 832 : 863, 560, 25, muted);
  }

  private boolean possession(Match game) {
    if (game.state != Match.State.FINAL && !game.live()) return false;
    String a = value(game.teamAt(0), "possessionPct"), b = value(game.teamAt(1), "possessionPct");
    if (!a.endsWith("%") || !b.endsWith("%")) return false;
    float first, second;
    try {
      first = Float.parseFloat(a.substring(0, a.length() - 1));
      second = Float.parseFloat(b.substring(0, b.length() - 1));
    } catch (NumberFormatException ex) {
      return false;
    }
    if (!(first >= 0
        && first <= 100
        && second >= 0
        && second <= 100
        && Math.abs(first + second - 100) < .11f)) return false;
    left(a, 136, 801, 135, 29, GameChart.team(this, 0));
    mid(t("控球率", "Possession"), 413, 801, 240, 25, ink);
    right(b, 690, 801, 135, 29, GameChart.team(this, 1));
    float split = 554 * first / (first + second);
    if (split > 2) s.box(136, 847, split - 2, 15, 7, GameChart.team(this, 0));
    if (split < 552) s.box(138 + split, 847, 552 - split, 15, 7, GameChart.team(this, 1));
    return true;
  }

  private boolean periods(Match m) {
    if (!m.nba() || !m.scored() || m.state != Match.State.FINAL) return false;
    int count = m.home.periods.size();
    if (count < 4 || count > 7 || m.away.periods.size() != count) return false;
    for (int side = 0; side < 2; side++) {
      Match.Team team = m.teamAt(side);
      int sum = 0;
      for (String value : team.periods) {
        try {
          int parsed = Integer.parseInt(value);
          if (parsed < 0 || parsed > 99) return false;
          sum += parsed;
        } catch (NumberFormatException e) {
          return false;
        }
      }
      if (sum != team.score) return false;
    }
    float step = 457f / count;
    for (int i = 0; i < count; i++) {
      float x = 232 + (i + .5f) * step;
      mid(i < 4 ? "Q" + (i + 1) : "OT" + (i - 3), x, 782, step - 5, 21, muted);
      for (int side = 0; side < 2; side++) {
        Match.Team team = m.teamAt(side);
        String points = team.periods.get(i);
        boolean leader =
            Integer.parseInt(points) > Integer.parseInt(m.teamAt(1 - side).periods.get(i));
        int y = 828 + 45 * side;
        int tint = GameChart.team(this, side);
        if (i == 0) left(team.scoreLabel(en), 136, y, 91, 24, tint);
        if (leader) s.box(x - step * .4f, y - 19, step * .8f, 38, 11, alpha(tint, 38));
        mid(points, x, y, step - 8, 26, leader ? tint : ink);
      }
    }
    return true;
  }
}
