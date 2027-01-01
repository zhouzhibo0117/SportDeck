package tv.sportdeck;

import static tv.sportdeck.DataHub.*;
import static tv.sportdeck.Surface.*;

import java.util.List;

/**
 * One row opens one profile. Competition groups and the sorted column stay in view on every page.
 */
final class DataRows extends Painter {
  private static final int HEAD = 303;
  private final DataHub hub;
  private final Browse b;
  private final boolean players, titles, nba, large;
  private final int nameSize, headSize, badgeSize, teamX;
  private boolean grouped, sources;
  private final RankColumns fields;
  private String[] columns;
  private int primary;
  private float start, step;

  DataRows(Surface s, Deck d, long now) {
    super(s, d, now);
    hub = d.data;
    b = d.browse;
    players = hub.view == PLAYERS;
    titles = hub.view == CHAMPIONS;
    nba = b.league.basketball();
    large = b.large;
    nameSize = large ? 35 : 30;
    headSize = large ? 28 : 24;
    badgeSize = large ? 66 : 53;
    fields = b.ranking == null ? null : b.ranking.expanded;
    teamX = (nba ? 733 : 840) + (players && fields != null ? fields.shift(nba) : 0);
  }

  void draw(List<DataIndex.Entry> list, int first) {
    int count = hub.index.limit() - first;
    int height = 80 + count * hub.rowHeight();
    panelBox(88, 270, 1744, height, 30);
    if (titles) {
      heading(Icon.DOWN, t("赛季", "Season"), 135, HEAD, 212, headSize, orange);
      left(t("冠军球队", "Champion"), 415, HEAD, 528, headSize, muted);
      left(t("赛事", "Competition"), 1080, HEAD, 384, headSize, muted);
      mid(t("此前夺冠记录", "Prior title"), 1614, HEAD, 260, headSize, muted);
    } else {
      sources = !players && (b.league.knockoutOnly() || list.get(0).record == null);
      if (sources) {
        left(t("球队", "Team"), 222, HEAD, 606, headSize, muted);
        left(t("来源", "Source"), 850, HEAD, 289, headSize, muted);
        if (b.league.knockoutOnly()) {
          left(t("球员", "Player"), 1140, HEAD, 433, headSize, muted);
          mid(t("个人进球", "Goals"), 1668, HEAD, 158, headSize, muted);
        }
      } else {
        for (DataIndex.Entry e : list)
          if (!e.group.isEmpty()) {
            grouped = true;
            break;
          }
        columns(height);
      }
    }
    for (int i = first; i < first + count; i++) {
      DataIndex.Entry entry = list.get(i);
      int top = hub.rowTop(i), heightRow = hub.rowHeight();
      float y = top + heightRow / 2f;
      boolean hot = !d.navigation && hub.header < 0 && i == hub.index.at;
      boolean divider = i != first && !entry.group.equals(list.get(i - 1).group);
      s.line(119, top, 1801, top, divider ? 2.5f : 1.4f, alpha(muted, divider ? 118 : 47));
      int tint = titles ? orange : blue;
      if (hot) {
        s.box(
            LIST_X, top + 2, LIST_WIDTH, heightRow - 4, 17, blend(card, tint, dark ? .21f : .13f));
        ring(LIST_X, top + 4, LIST_WIDTH, heightRow - 8, 16);
      }
      if (titles) champion(entry, y, hot);
      else if (sources) source(entry, y, hot);
      else ranked(entry, y, hot);
      if (d.library.has(entry.subject)) star(1787, y, 13, true, orange);
      else Icon.RIGHT.draw(s, 1787, y, 25, hot ? tint : muted);
    }
  }

  private void columns(int height) {
    mid(t("排名", "Rank"), 158, HEAD, 89, headSize, muted);
    left(players ? t("球员", "Player") : t("球队", "Team"), 290, HEAD, 330, headSize, muted);
    if (players) {
      left(t("球队", "Team"), teamX + 39, HEAD, 321, headSize, muted);
      columns = RankColumns.headings(d, false, b.totals);
      start = teamX + (nba ? 439 : 508);
    } else {
      if (grouped)
        mid(
            nba || b.league == League.MLS ? t("分区", "Conference") : t("分组", "Group"),
            844,
            HEAD,
            224,
            headSize,
            muted);
      columns = RankColumns.headings(d, true, b.totals && hub.basisControl());
      start = grouped ? 980 : 831 + (8 - fields.count()) * 60;
    }
    columns = fields.labels(columns, hub.ranks);
    primary = fields.primary;
    step = (1748 - start) / columns.length;
    if (primary >= 0)
      s.box(
          start + step * primary + 2,
          279,
          step - 4,
          height - 18,
          16,
          blend(card, blue, dark ? .12f : .08f));
    for (int i = 0; i < columns.length; i++) {
      float cx = start + step * (i + .5f);
      boolean sorted = players && i == primary;
      mid(
          columns[i],
          cx,
          sorted ? HEAD - 5 : HEAD,
          step - 10,
          headSize,
          i == primary ? blue : muted);
      if (sorted) Icon.DOWN.draw(s, cx, HEAD + 19, 19, blue);
    }
  }

  private void ranked(DataIndex.Entry entry, float y, boolean hot) {
    Subject who = entry.subject;
    int place = entry.rank();
    int color = place == 1 ? orange : place == 2 || place == 3 ? blue : muted;
    if (place > 0 && place <= 3) disc(158, y, large ? 28 : 24, blend(card, color, .16f));
    mid(entry.place(), 158, y, 81, large ? 32 : 27, color);
    if (players) {
      playerPortrait(who.league, who.player, 240, y, large ? 78 : 62);
      playerLabel(who.name(en), 290, y, teamX - 338, nameSize, LEFT);
      if (!RankVisuals.shared(this, who.team, teamX - 22, y, start - teamX + 9)) {
        badge(who.team, teamX, y, large ? 57 : 46);
        left(who.team.name(en), teamX + 39, y, start - teamX - 50, large ? 32 : 26, muted);
      }
    } else {
      CrestBadges.team(this, who.league, who.team, b.season, hot, 240, y, badgeSize, badgeSize);
      left(who.name(en), 290, y, (grouped ? 715 : start - 15) - 290, nameSize, ink);
      if (entry.record == null) {
        left(t("近期比赛", "Recent games"), start + 16, y, 430, headSize, muted);
        return;
      }
      if (grouped) {
        String group = entry.group;
        if (group.startsWith("Eastern Conference")) group = "East";
        if (group.startsWith("Western Conference")) group = "West";
        mid(group, 844, y, 225, large ? 31 : 26, muted);
      }
    }
    for (int i = 0; i < columns.length; i++) {
      boolean active = i == primary;
      int field = fields.index(i);
      String value = entry.cell(field);
      if (active && hub.ranks.mode() > 0) value = hub.ranks.gap(entry.record, field);
      if (!players && nba && b.totals && (field == 4 || field == 5) && hub.basisControl())
        value = entry.record.value(field, true);
      text(
          value,
          start + step * (i + .5f),
          y,
          step - 10,
          (large ? 32 : 27) + (active ? 4 : 0),
          active,
          CENTER,
          active ? blue : ink);
    }
  }

  private void source(DataIndex.Entry entry, float y, boolean hot) {
    CrestBadges.team(this, b.league, entry.subject.team, b.season, hot, 167, y, badgeSize, badgeSize);
    left(entry.subject.name(en), 222, y, 595, nameSize, ink);
    if (entry.fromScorer()) {
      left(t("射手榜", "Top scorers"), 850, y, 262, headSize, muted);
      playerLabel(entry.record.player, 1140, y, 431, nameSize, LEFT);
      mid(entry.cell(1), 1668, y, 148, nameSize, blue);
    } else left(t("近期比赛", "Recent games"), 850, y, 269, headSize, muted);
  }

  private void champion(DataIndex.Entry entry, float y, boolean hot) {
    left(entry.season(), 135, y, 182, nameSize, orange);
    CrestBadges.champion(this, b.league, entry.subject.team, Integer.parseInt(entry.year),
        hot, 363, y, badgeSize);
    left(entry.subject.name(en), 415, y, 545, nameSize, ink);
    Trophy cup = Trophy.find(b.league.key);
    if (cup != null) cup.drawForYear(s, 1034, y, badgeSize, dark, entry.year);
    String name = cup == null ? b.league.label(en) : cup.title(en, entry.year);
    left(name, 1080, y, 388, large ? 31 : 26, muted);
    mid(entry.prior.isEmpty() ? "–" : entry.prior, 1614, y, 241, large ? 32 : 27, muted);
  }
}
