package tv.sportdeck;

import static tv.sportdeck.Match.*;
import static tv.sportdeck.Surface.*;

/** Detail panels retain the scoreboard while the heavier event payload is in flight. */
final class DetailPainter extends Painter {
  DetailPainter(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void draw(Match m) {
    draw(m, null);
  }

  void draw(Match m, AtlasPainter map) {
    if (m == null) return;
    Detail detail = d.boards.details(m);
    if (map == null)
      s.matchBackdrop(blend(bg, m.teamAt(0).color, .16f), bg, blend(bg, m.teamAt(1).color, .16f));
    else
      s.gradient(
          0,
          0,
          1920,
          1080,
          false,
          new int[] {alpha(bg, 0), alpha(bg, 60), bg},
          new float[] {0, .38f, 1});
    symbol(122, 87, Icon.BACK, d.tools && d.col == 0, false);
    league(m, 205, 87, 45);
    left(m.league.label(en), 244, 87, 480, 28, ink);
    boolean liveVideo = d.video.watchable(m, now);
    if (liveVideo) watchButton(1258, 87, 242, d.tools && d.col == Deck.WATCH_TOOL);
    String where = m.venue;
    caption(
        where.isEmpty() ? Icon.CALENDAR : Icon.LOCATION,
        (d.archived() ? Dates.full(m.start, en) : Dates.compact(m.start, now, en))
            + (where.isEmpty() ? "" : "   ·   " + where),
        liveVideo ? 1115 : 1385,
        87,
        liveVideo ? 378 : 648,
        25,
        muted,
        RIGHT,
        false,
        false);
    boolean defaultTab = d.defaultTab == d.tab;
    control(1588, 53, 244, 68, 34, false);
    pill(
        1710,
        87,
        244,
        68,
        defaultTab ? Icon.CHECK : Icon.PIN,
        defaultTab ? t("默认页", "Default tab") : t("设为默认", "Set default"),
        defaultTab,
        d.tools && d.col == Deck.DEFAULT_TOOL);
    symbol(1534, 87, Icon.CENTER_HUB, d.tools && d.col == 4, false);
    symbol(1440, 87, d.favorite(m) ? Icon.STARRED : Icon.STAR, d.tools && d.col == 3, false);
    if (d.video.lost()) ring(740, 151, 440, 158, 35);
    else if (d.tools && (d.col == 1 || d.col == 2)) {
      float x = d.col == 1 ? 84 : 1194;
      control(x, 151, 642, 158, 39, false);
      ring(x, 151, 642, 158, 39);
      boolean first = d.col == 1;
      caption(
          Icon.SHIELD,
          t("球队档案", "Team profile"),
          first ? 553 : 1367,
          279,
          465,
          23,
          muted,
          first ? RIGHT : LEFT,
          true,
          false);
    }
    teamLabel(m.teamAt(0).name(en), 553, 230, 461, 42, RIGHT, ink);
    s.beginMatch(m);
    new BoardEffects(s, d, now).net(m, true);
    CrestBadges.game(this, m, 0, true, 646, 230, 146, 126);
    boolean concealed = m.original != null;
    boolean waiting = concealed && m.phase.equals("WAIT");
    if (concealed) (waiting ? Icon.TIMER : Icon.SHIELD).draw(s, 960, 230, 77, blue);
    else if (m.scored() && m.state != State.PRE) s.scoreboard(m, 208, 88, 446, ink);
    else
      mid(
          m.state == State.PRE ? Dates.format(m.start, "HH:mm") : m.displayScore(),
          960,
          208,
          446,
          88,
          ink);
    CrestBadges.game(this, m, 1, true, 1274, 230, 146, 126);
    s.endMatch();
    String status = m.state == State.PRE ? m.status(en) : phase(m, false);
    String story = "";
    if (!d.tools && !concealed) {
      Qualification q = Qualification.forGame(d, m);
      if (q.beneficiary >= 0) {
        boolean first = q.beneficiary == m.sideAt(0);
        boolean title = !q.winner.isEmpty() && Qualification.titleRound(m.context.stage);
        caption(
            title ? Icon.CUP : Icon.BRACKET,
            q.outlook,
            first ? 553 : 1367,
            283,
            461,
            24,
            title ? orange : blue,
            first ? RIGHT : LEFT,
            true,
            false);
      }
      if (q.line().isEmpty()) {
        if (d.tab == 0) story = MatchExtras.headline(d, m, detail);
      } else {
        story = q.score;
        if (story.equals(status)) story = "";
        else if (story.endsWith(" · " + status))
          story = story.substring(0, story.length() - status.length() - 3);
        if (q.beneficiary < 0 && !q.outlook.isEmpty())
          story += (story.isEmpty() ? "" : "   ·   ") + q.outlook;
      }
    }
    if (!story.isEmpty()) mid(story, 960, 303, 452, 23, muted);
    int y = story.isEmpty() ? 282 : 268;
    if (!concealed) {
      centered(statusIcon(m), status, 960, y, 460, 26, m.live() ? red : muted);
      float statusWidth = Math.min(380, s.measure(status, ViewerType.size(d, 26), true) + 44);
      if (statusWidth < 380) MatchAccent.forGame(d, m, now).trim(this, m, y, statusWidth, true);
    }

    teamLabel(m.teamAt(1).name(en), 1367, 230, 463, 42, ink);
    control(389, 327, 1142, 78, 39, false);
    choiceFill(960 + (d.tab - 2) * 225 - 102.5f, 335, 205, 62);
    for (int i = 0; i < Deck.DETAIL_TABS; i++)
      pill(
          960 + (i - 2f) * 225,
          366,
          205,
          62,
          TABS[i],
          tab(i),
          false,
          i == d.tab && !d.tools && !d.profiles && !d.detailControls.periods && d.pick < 0);
    Brand.tab(this, "matchTabs", 960 + (d.tab - 2) * 225, 399);
    boolean statsDelayed = DetailPanels.delayed(d, m, detail, now);
    if (statsDelayed) new DetailPanels(s, d, now, m, detail).warning(1132, 424);
    s.beginContent();
    String foot = sync(m);
    Icon footIcon = syncIcon(m);
    Hint more = null, select = null;
    if (concealed) {
      mid(waiting ? m.status(en) : t("比分已隐藏", "Score hidden"), 960, 617, 1024, 48, ink);
      if (!d.tools) {
        s.box(763, 682, 394, 74, 37, blend(card, blue, .15f));
        centered(
            Icon.OK,
            waiting ? t("观赛设置", "Viewing options") : t("揭晓选项", "Reveal options"),
            960,
            719,
            348,
            29,
            blue);
      }
    } else if (detail == null) {
      empty(
          d.boards.detailError.equals(m.key) ? Icon.WARNING : Icon.LOADING,
          d.boards.detailError.equals(m.key)
              ? t("详情加载失败", "Couldn’t load details")
              : t("正在读取比赛数据", "Loading game details"),
          t("比分照常更新，详情会自动重试", "Scores update independently. Details retry automatically."),
          960,
          661,
          1450);
    } else {
      DetailPanels panels = new DetailPanels(s, d, now, m, detail);
      int total = d.infoCount(m), index = d.extra % total;
      if (total > 1) more = new Hint(Icon.DOWN, t("换一组  ", "Next  ") + (index + 1) + " / " + total);
      if (d.tab == 4) {
        new BoxScore(s, d, now, m, detail).draw(index);
        if (index < 2) select = hint(Icon.OK, "球队与名单", "Teams / players");
        if (index >= 2) select = hint(Icon.OK, "选择球员", "Select player");
        if (total > 1)
          more = new Hint(Icon.UPDOWN, t("翻页  ", "Page  ") + (index + 1) + " / " + total);
        if (m.state != State.PRE) {
          footIcon = index < 2 ? Icon.TABLE : Icon.PEOPLE;
          foot =
              index < 2
                  ? t("球队统计", "Team stats")
                  : m.nba()
                      ? d.pick >= 0
                          ? (d.shooting ? t("投篮明细", "Shooting") : t("基础统计", "Basic stats"))
                          : t("选择球员", "Select player")
                      : t("已出场球员", "Players used");
        }
      } else if (d.tab == 3) {
        InsightsPainter insights = new InsightsPainter(s, d, now, m, detail);
        if (index == 2) {
          footIcon = Icon.INSIGHTS;
          insights.difference();
          foot = t("分差拆解", "Scoring breakdown");
          more = hint(Icon.UP, "球队荣誉", "Team honours");
        } else if (index == 0 && m.scored()) {
          footIcon = Icon.INSIGHTS;
          reusable(PanelStamp.Slot.RATES, m, detail, insights::rates);
          more = hint(Icon.DOWN, "球队荣誉", "Team honours");
          foot =
              m.nba()
                  ? t(
                      "有效命中率计入三分加成，真实命中率还计入罚球",
                      "Effective FG% weights threes. TS% includes free throws.")
                  : t("射正率和进球转化率均按总射门次数计算", "Shot accuracy and conversion use all attempts.");
          select = hint(Icon.OK, "指标说明", "Definitions");
        } else {
          footIcon = Icon.CUP;
          insights.honors();
          more =
              total == 3
                  ? hint(Icon.DOWN, "分差拆解", "Scoring breakdown")
                  : total > 1 ? hint(Icon.UP, "高阶数据", "Advanced stats") : null;
          foot =
              m.nba()
                  ? t("NBA 历届冠军 · 按球队沿革统计", "NBA titles by franchise")
                  : t(
                      "主要联赛及杯赛冠军   ·   按赛季结束年或届次",
                      "Selected titles   ·   Season ending year or edition");
        }
      } else if (d.tab == 2) {
        if (d.profiles) new InsightsPainter(s, d, now, m, detail).profiles(index);
        else panels.players(index);
        if (detail.pairs() > 0) {
          more =
              total > 1
                  ? new Hint(Icon.DOWN, t("换人  ", "Next player  ") + (index + 1) + " / " + total)
                  : null;
          select =
              d.profiles ? hint(Icon.OK, "个人档案", "Open player") : hint(Icon.OK, "球员资料", "Profiles");
          if (d.profiles) {
            footIcon = Icon.PEOPLE;
            if (m.state != State.PRE) more = hint(Icon.DOWN, "自选对位", "Pick matchup");
            foot = t("当前球员资料", "Current profiles");
          }
        }
      } else if (d.tab == 1) {
        if (m.state == State.PRE
            && (m.nba()
                || detail.sides[0].starters.isEmpty() && detail.sides[1].starters.isEmpty()))
          empty(
              m.nba() ? t("等待开赛", "Waiting for tipoff") : t("首发尚未公布", "Lineups pending"),
              m.nba()
                  ? t("开赛后显示实际出手位置", "Shot locations appear after tipoff")
                  : t("球队公布首发后显示阵型", "Formations appear when confirmed"),
              960,
              660,
              1400);
        else {
          if (m.nba()) {
            more = hint(Icon.DOWN, "区域对比", "Compare zones");
            if (!statsDelayed && !d.choices.filtered() && !d.tools && m.scored()) {
              String insight = StatGaps.shots(m, detail, en);
              if (!insight.isEmpty()) mid(insight, 960, 424, 1570, 24, blue);
            }
            if (d.choices.filtered()) {
              panels.court(0);
              panels.court(1);
            } else
              reusable(
                  PanelStamp.Slot.COURTS,
                  m,
                  detail,
                  () -> {
                    panels.court(0);
                    panels.court(1);
                  });
            for (int i = 0; i < 2; i++) badge(m.teamAt(i), 140 + 889 * i, 496, 45);
            for (Side team : detail.sides)
              for (Shot shot : team.shots)
                if (shot.visible() && (shot.period > 0 || !shot.player.isEmpty())) {
                  select = hint(Icon.OK, "筛选投篮", "Filter shots");
                  break;
                }
          } else panels.tactics(index > 0);
          if (!m.nba()
              && (!detail.sides[0].starters.isEmpty() || !detail.sides[1].starters.isEmpty()))
            select = hint(Icon.OK, "选择球员", "Select player");
          if (!m.nba() && total > 1)
            more =
                index == 0
                    ? hint(Icon.DOWN, "首发全名", "Full names")
                    : hint(Icon.DOWN, "阵型", "Formation");
          if (!m.nba()
              && index == total - 1
              && (!detail.sides[0].verifiedLineup.isEmpty()
                  || !detail.sides[1].verifiedLineup.isEmpty()))
            more = hint(Icon.DOWN, "按分钟看名单", "Lineup by minute");
          footIcon = m.nba() ? Icon.RIM : index > 0 || total == 1 ? Icon.JERSEY : Icon.TACTICS;
          foot =
              m.nba()
                  ? t("不含罚球与超远出手", "Excludes free throws and heaves")
                  : index > 0 || total == 1
                      ? t("首发名单", "Starting XI")
                      : t("开场阵型 · 向右进攻", "Starting formation · Attacking right");
        }
      } else if (m.state == State.PRE) {
        panels.recent(0);
        panels.recent(1);
      } else if (m.nba()) {
        if (!detail.lead.isEmpty()) select = hint(Icon.OK, "选择节次", "Pick period");
        if (d.leadPeriod == 0 && !d.detailControls.periods)
          reusable(PanelStamp.Slot.LEAD, m, detail, panels::lead);
        else panels.lead();
        if (index == 0) {
          reusable(PanelStamp.Slot.PERIODS, m, detail, panels::periods);
          if (!m.teamAt(0).periods.isEmpty() || !m.teamAt(1).periods.isEmpty())
            for (int j = 0; j < 2; j++) badge(m.teamAt(j), 1038, 705 + j * 109, 53);
        } else panels.stats();
      } else {
        if (d.detailControls.hasEvents(detail))
          select =
              d.detailControls.focusEvents
                  ? hint(Icon.OK, "全部事件", "All events")
                  : hint(Icon.OK, "进球与红牌", "Goals & red cards");
        panels.moments(index);
        panels.stats();
      }
      if (statsDelayed) {
        footIcon = Icon.WARNING;
        foot = t("详情上次更新  ", "Stats last updated  ") + Dates.format(detail.fetched, "HH:mm:ss");
      }
    }
    if (d.tools && d.col == Deck.DEFAULT_TOOL) {
      footIcon = Icon.PIN;
      foot = t("默认打开", "Default view · ") + tab(d.tab);
    }
    if (d.tools && d.col == 3) {
      footIcon = Icon.STAR;
      foot = d.favorite(m) ? t("取消关注本场", "Unfollow game") : t("关注本场", "Follow game");
    }
    if (d.tools && d.col == 4) {
      footIcon = Icon.CENTER_HUB;
      foot = t("本场分析", "Match center");
    }
    if (d.detailControls.periods)
      footer(
          footIcon,
          foot,
          hint(Icon.LEFTRIGHT, "选择节次", "Period"),
          detail != null
                  && !ViewerPlayback.hidden(d, m)
                  && d.detailControls.story(m, detail) != null
              ? hint(Icon.OK, "转折点", "Turning points")
              : null,
          hint(Icon.RETURN, "切换视图", "Tabs"));
    else if (d.tools)
      footer(
          footIcon,
          foot,
          hint(Icon.LEFTRIGHT, "选择", "Select"),
          (d.col == 1 || d.col == 2)
              ? hint(Icon.OK, "球队档案", "Open team")
              : hint(Icon.OK, "确认", "Confirm"),
          hint(Icon.DOWN, "切换视图", "Tabs"));
    else if (d.pick >= 0 && d.tab == 1)
      footer(
          footIcon,
          foot,
          hint(Icon.DPAD, "选择首发", "Select player"),
          hint(Icon.OK, "个人档案", "Open player"),
          hint(Icon.RETURN, "取消选择", "Deselect"));
    else if (d.pick >= 0)
      footer(
          footIcon,
          foot,
          hint(Icon.UPDOWN, "选择球员", "Select player"),
          m.nba() ? hint(Icon.LEFTRIGHT, "基础 / 投篮", "Stats / Shooting") : null,
          hint(Icon.OK, "个人档案", "Open player"),
          hint(Icon.RETURN, "统计", "Stats"));
    else if (d.profiles)
      footer(
          footIcon,
          foot,
          hint(Icon.LEFTRIGHT, "选择球员", "Select player"),
          select,
          more,
          hint(Icon.RETURN, "对比", "Compare"));
    else
      footer(
          footIcon,
          foot,
          hint(Icon.LEFTRIGHT, "切换视图", "Tabs"),
          d.extra == 0 ? hint(Icon.UP, "选球队", "Teams") : null,
          more,
          select == null ? hint(Icon.RETURN, "上一页", "Return") : select);
  }

  void prepareShots(Match m, Detail data) {
    new DetailPanels(s, d, now, m, data).prepareShots();
  }
}
