package tv.sportdeck;

import java.util.*;

/** Keep the selected season explicit even when another source only offers a current record. */
final class ProfilePeriod {
  private ProfilePeriod() {}

  static int edition(Match game) {
    return BracketSeason.supports(game.league)
        ? BracketSeason.forGame(game)
        : RankingSeason.edition(game.league, game.context.year);
  }

  static String mode(Deck d, Directory.Entry e) {
    return e.through ? d.tr("截至 ", "Through ") + e.careerYear : d.tr("完整生涯", "Full career");
  }

  static Archive.Bio until(Archive.Bio bio, League league, int year) {
    Archive.Bio data = new Archive.Bio();
    for (Archive.Side side : Archive.Side.values())
      for (CareerTeams.Stint item : bio.spells(side)) {
        if (item.start <= 0 || item.start > year) continue;
        if (item.end <= year) data.spells(side).add(item);
        else {
          Match.Team t = item.team;
          if (league.basketball()) t = HistoricalTeams.season(t, year);
          else if (side == Archive.Side.CLUB) t = FootballCrests.season(t, year);
          data.spells(side).add(new CareerTeams.Stint(t, item.start + "-" + year, item.route));
        }
      }
    return data;
  }

  static String age(Deck d, Directory.Entry e, Profile profile) {
    if (profile == null || profile.birthday.isEmpty()) return "";
    int year = e.careerYear;
    if (!e.through) {
      for (Archive.Season s : e.history) {
        League l = League.of(s.competition);
        if (l != null) year = Math.max(year, RankingSeason.edition(l, s.year));
      }
      if (e.bio != null)
        for (Archive.Side side : Archive.Side.values())
          for (CareerTeams.Stint row : e.bio.spells(side))
            if (!row.active()) year = Math.max(year, row.end);
    }
    int age = year - Integer.parseInt(profile.birthday.substring(0, 4));
    return age < 0 || age > 120 ? "" : year + "-12-31   ·   " + age + d.tr(" 岁", " yr");
  }

  private static String modeAction(Deck d, Directory.Entry e) {
    return e.through
        ? d.tr("查看完整生涯", "Show full career")
        : d.tr("仅看到 ", "Through ") + e.careerYear + d.tr(" 年", "");
  }

  static void actions(Deck d, Directory.Entry e, Subject subject) {
    Studio ui = d.studio;
    int year = e.person() ? e.careerYear : e.squadEdition;
    ui.caption = e.league.label(d.english) + "  ·  " + RankingSeason.label(e.league, year);
    if (e.person()) {
      ui.action(
          Icon.HISTORY,
          modeAction(d, e),
          mode(d, e),
          () -> {
            e.changePeriod();
            ui.back();
          });
      ui.action(
          Icon.PEOPLE,
          d.data.comparison.action(e.league, e.athlete),
          d.data.comparison.detail(e.league, e.athlete),
          () -> d.data.comparison.fromProfile(e));
      if (d.directory.photoFailed)
        ui.action(
            Icon.PHOTO,
            d.tr("重新加载头像", "Retry portrait"),
            e.name(d.english),
            () -> {
              d.directory.retryPhoto = true;
              ui.back();
            });
    }
    ui.action(
        Icon.CALENDAR,
        d.tr("当季资料", "Season archive"),
        ui.caption,
        () -> tools(d, e, System.currentTimeMillis()));
    if (!e.errors.isEmpty())
      ui.action(
          Icon.SYNC,
          d.tr("重新加载档案", "Reload profile"),
          ui.caption,
          () -> {
            e.loaded.removeAll(e.errors);
            e.errors.clear();
            ui.back();
          });
    boolean followed = d.library.has(subject);
    ui.action(
        followed ? Icon.STARRED : Icon.STAR,
        followed ? d.tr("取消关注", "Unfollow") : d.tr("长期关注", "Follow"),
        subject.meta(d.english),
        () -> ui.toggle(subject));
  }

  static void tools(Deck d, Directory.Entry e, long now) {
    boolean person = e.person();
    int year = person ? e.careerYear : e.squadEdition;
    QuickMenu m = d.menu;
    m.start(
        Icon.HISTORY,
        e.league.label(d.english)
            + "   ·   "
            + (year == 0 ? e.name(d.english) : RankingSeason.label(e.league, year)));
    if (year > 0 && person)
      m.add(Icon.HISTORY, modeAction(d, e), e::changePeriod).detail(mode(d, e));
    if (person) {
      m.add(Icon.PEOPLE, d.data.comparison.action(e.league, e.athlete), () -> d.data.comparison.fromProfile(e))
          .detail(d.data.comparison.detail(e.league, e.athlete));
      if (e.shownBio() != null && e.shownBio().rows() > 0)
        m.add(Icon.JERSEY, d.tr("当季队友", "Season teammates"), () -> TeamPeers.stints(d, e, now))
            .detail(d.tr("按效力经历和赛季选择", "Select team and season"));
      int count = 0;
      for (Archive.Award award : e.awards) if (HonourList.year(award.years).isEmpty()) count++;
      if (count > 0)
        m.add(Icon.MEDAL, d.tr("未标年份的荣誉", "Undated honours"), () -> undated(d, e))
            .detail(d.tr("不计入截至某年的统计", "Excluded from dated totals"));
    } else if (e.league.basketball())
      m.add(Icon.SHIELD, d.tr("队名与队徽沿革", "Team names and marks"), () -> TeamEras.show(d, e));
    if (year > 0) {
      m.add(Icon.CUP, d.tr("当季奖项", "Season awards"), () -> awards(d, e.league, year));
      if (BracketSeason.supports(e.league)
          && (e.league != League.NBA || year >= NbaPlayoffs.FIRST)
          && year <= BracketSeason.newest(e.league, now))
        m.add(
            Icon.BRACKET,
            d.tr("当季对阵", "Season draw"),
            () ->
                BracketView.open(
                    d.studio,
                    e.league,
                    year,
                    BracketSeason.qualifiers(e.league) || e.league == League.WORLD && year == 1950
                        ? BracketView.ROUNDS
                        : BracketView.TREE,
                    ""));
      if (person || e.era == null)
        m.add(Icon.CALENDAR, d.tr("打开最新档案", "Open latest profile"), () -> latest(d, e))
            .detail(d.tr("保留本页，返回恢复所选赛季", "Back restores this edition"));
    }
    if (m.items.isEmpty()) m.add(Icon.INFO, e.name(d.english), () -> {}).detail(e.dataSource(d));
  }

  private static void latest(Deck d, Directory.Entry e) {
    Match.Team team = e.team;
    if (d.catalog != null && team.id.matches("[0-9]+")) {
      String key = e.league.sport() + "." + team.id;
      String current = d.catalog.get(key, 2, "");
      if (!current.isEmpty())
        team =
            Subject.team(
                team.id,
                current,
                d.catalog.get(key, 1, current),
                "",
                d.catalog.badge(e.league, team.id, ""));
    }
    Match.Player p = PlayerNames.at(e.league, e.athlete, 0, 0);
    if (p != null)
      p = new Match.Player(p.id, p.en, p.shortEn, "", "", p.photo, p.alternate, new String[0]);
    d.visit(new Subject(e.league, team, p));
    Directory.Entry current = d.directory.current;
    if (current == null || current == e) return;
    current.careerYear = current.squadEdition = current.rangeStart = current.rangeEnd = 0;
    current.requestedYears.clear();
  }

  private static void undated(Deck d, Directory.Entry e) {
    d.menu.start(Icon.MEDAL, d.tr("年份不详", "Year unknown"));
    for (Archive.Award a : e.awards)
      if (HonourList.year(a.years).isEmpty())
        d.menu
            .add(RecordPainter.awardName(a, d.english, false), () -> {})
            .award(a)
            .value(HonourList.date(a, d.english));
  }

  static void awards(Deck d, League l, int year) {
    QuickMenu m = d.menu;
    m.start(Icon.CUP, l.label(d.english) + "  ·  " + RankingSeason.label(l, year));
    if (d.catalog != null) {
      for (DataIndex.Entry entry : d.catalog.champions(l))
        if (Integer.toString(year).equals(entry.year))
          m.add(Icon.CUP, entry.subject.name(d.english), () -> visit(d, entry.subject, year))
              .team(entry.subject.team)
              .detail(d.tr("球队冠军", "Team title"));
      String[] fields = d.catalog.awards(l, year);
      for (int i = 1; i < fields.length; i++) {
        int eq = fields[i].indexOf('=');
        if (eq <= 0) continue;
        AwardType type = AwardType.valueOf(fields[i].substring(0, eq));
        for (String winner : fields[i].substring(eq + 1).split(";")) {
          String[] p = winner.split("~");
          Subject subject = SeasonAwards.linked(d.catalog, l, year, p);
          m.add(
                  Icon.MEDAL,
                  p[0],
                  () -> {
                    if (subject != null) visit(d, subject, year);
                  })
              .award(Archive.Award.season(l, type, year))
              .detail(type.label(d))
              .value(subject == null ? d.tr("仅名单", "List only") : d.tr("档案", "Profile"));
        }
      }
    }
    if (m.items.isEmpty()) m.add(d.tr("暂无本季奖项记录", "No awards available for this season"), () -> {});
  }

  static void visit(Deck d, Subject subject, int year) {
    Directory.Entry prior = d.directory.current;
    d.visit(subject);
    if (d.directory.current != null && d.directory.current != prior)
      d.directory.current.forEdition(year);
  }
}
