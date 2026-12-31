package tv.sportdeck;

import static tv.sportdeck.Studio.*;

import java.util.*;

/** Detail, Following and Discover use the regular Studio stack and its Back behavior. */
final class MatchExtras {
  interface Page {
    void build(Studio u, Screen s);

    default boolean move(Studio u, Screen s, int dx) {
      return false;
    }

    default boolean preview(ExtraPainter painter, Row row) {
      return false;
    }
  }

  static Screen open(Deck d, Page page, int cursor) {
    Screen s = new Screen(View.EXTRA);
    s.extra = page;
    s.cursor = cursor;
    s.parent = d.studio.screen;
    d.studio.screen = s;
    d.studio.rebuild();
    return s;
  }

  static String headline(Deck d, Match m, Match.Detail v) {
    if (v == null || !m.scored() || ViewerPlayback.hidden(d, m)) return "";
    ScoreStory story = d.detailControls.story(m, v);
    return story == null ? "" : story.headline(d.english);
  }

  static boolean graph(Deck d, Match m, Match.Detail v) {
    if (v == null || ViewerPlayback.hidden(d, m)) return false;
    ScoreStory story = d.detailControls.story(m, v);
    if (story == null) return false;
    story.turns(d, d.leadPeriod);
    return true;
  }

  static boolean protectedGame(Studio u, Match m) {
    if (!ViewerPlayback.hidden(u.d, m)) return false;
    boolean wait = !u.d.library.playback.protectedScore(m);
    u.action(
        Icon.SHIELD,
        wait ? u.t("等待延迟比分", "Waiting for delay") : u.t("比分已隐藏", "Scores hidden"),
        wait
            ? u.t("同步后自动显示", "Appears when synced")
            : u.t("揭晓本场后查看", "Reveal this game to continue"),
        () -> ViewerPlayback.menu(u.d, m));
    return true;
  }

  static void menu(Deck d, Match m) {
    if (m == null) {
      recap(d);
      return;
    }
    Match source = ViewerPlayback.original(m);
    open(d, (u, s) -> report(u, s, ViewerPlayback.visible(d, GameTimeline.latest(d, source))), 0);
  }

  private static void report(Studio u, Screen s, Match m) {
    Deck d = u.d;
    u.title = u.t("本场解读", "Game insights");
    u.caption = u.pair(m);
    if (!protectedGame(u, m)) {
      if (m.state != Match.State.PRE && d.boards.details(m) == null && s.query == null) {
        s.query =
            feed -> {
              Explorer.Data result = new Explorer.Data();
              result.detail = feed.detail(m);
              return result;
            };
      }
      Qualification q = Qualification.forGame(d, m);
      if (!q.line().isEmpty())
        u.row(
            Icon.BRACKET,
            q.line(),
            q.reason.isEmpty() ? m.context.label(d.english) : q.reason,
            m.displayScore(), null).aside = MatchVisuals.qualification(q);
      Match.Detail v = d.boards.details(m);
      if (v == null && s.data != null) v = d.library.playback.detail(m, s.data.detail);
      if (v == null && s.data != null && s.data.detail != null && !s.error)
        u.info(
            Icon.CLOCK,
            u.t("本场数据同步中", "Waiting for delayed stats"),
            u.t("到达延迟时间后显示", "Appears when synced"),
            "");
      if (v != null && m.state != Match.State.PRE) {
        Match.Detail detail = v;
        u.action(
            Icon.TARGET,
            u.t("按区域对比两队", "Compare shot zones"),
            u.t("有效位置与缺失次数分开", "Located and unmapped attempts shown separately"),
            () -> open(d, new ShotZones(m, detail), 0));
      }
      if (v != null && !m.nba() && m.state != Match.State.PRE) {
        Match.Detail detail = v;
        u.action(
            Icon.TACTICS,
            u.t("按分钟看在场名单", "Lineup by minute"),
            u.t("按分钟查看阵容变化", "Lineup changes by minute"),
            () -> open(d, new FieldView(m, detail), 0));
      }
      ScoreStory story = d.detailControls.story(m, v);
      if (story != null) {
        if (!story.headline(d.english).isEmpty())
          u.action(
              Icon.PULSE,
              story.headline(d.english),
              u.t("查看对应得分记录", "Open these scoring plays"),
              () -> story.records(d));
        u.action(
            Icon.INSIGHTS,
            u.t("比赛转折点", "Turning points"),
            u.t("追平、反超与最大领先", "Ties, lead changes and biggest leads"),
            () -> story.turns(d, 0));
      } else if (v != null) {
        u.info(
            Icon.INFO,
            u.t("暂无得分过程", "Scoring sequence unavailable"),
            u.t("逐球数据需要与比分一致", "Requires plays matching the scoreboard"),
            "");
      }
      ShortFollow.options(u, m);
      if (u.rows.isEmpty() && s.query == null)
        u.info(Icon.CLOCK, u.t("尚未开赛", "Upcoming"), Dates.stamp(m.start, d.english), "");
    }
  }

  static void recap(Deck d) {
    FollowRecap.show(d, System.currentTimeMillis());
  }

  static void depart(Deck d, long now) {
    ExtraPreferences history = d.library.extras;
    history.left = now;
    history.pending.clear();
    for (Match m : d.boards.games()) {
      if (m.state != Match.State.LIVE
          && m.state != Match.State.PAUSED
          && !(m.state == Match.State.PRE && m.start <= now)) continue;
      if (d.favorite(m) || d.library.match(m)) history.pending.add(m.key);
      if (history.pending.size() == 96) break;
    }
    d.changed = true;
  }

  static void resume(Deck d) {
    d.library.extras.expire(d);
  }
}
