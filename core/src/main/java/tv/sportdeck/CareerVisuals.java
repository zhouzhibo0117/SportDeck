package tv.sportdeck;

/** Edition-specific labels and badges. A player name is never a key for a team. */
final class CareerVisuals {
  private CareerVisuals() {}

  static String competition(String key, boolean en) {
    League league = League.of(key);
    if (league != null) return league.compact(en);
    return key.matches("[a-z0-9_-]+(?:[.][a-z0-9_-]+)+") ? "" : key.trim();
  }

  static String suffix(String key, boolean en) {
    String scope = competition(key, en);
    return scope.isEmpty() ? "" : "   ·   " + scope;
  }

  static boolean change(Archive.Season previous, Archive.Season row) {
    if (!previous.competition.equals(row.competition) || previous.combined != row.combined)
      return true;
    if (!previous.teamId.isEmpty() || !row.teamId.isEmpty()) return !previous.teamId.equals(row.teamId);
    return !previous.team.equals(row.team);
  }

  static Match.Team club(Catalog names, Directory.Entry entry, Archive.Season row) {
    if (names == null || row.combined || row.teamId.isEmpty() || row.year <= 0) return null;
    League l = League.of(row.competition);
    if (l == null || !l.sport().equals(entry.league.sport())
        || l.nationalTeams() != (row.side == Archive.Side.NATIONAL)) return null;
    return SeasonAwards.team(names, l, row.teamId, RankingSeason.edition(l, row.year));
  }

  static String side(Deck d, Directory.Entry entry, Archive.Award award) {
    if (entry.league.basketball() || award.team.isEmpty() || d.catalog == null)
      return award.side(d.english);
    Match.Team team = honourTeam(d.catalog, entry, award);
    if (team != null) return team.name(d.english);
    if (d.english || !award.teamZh.isEmpty()) return award.side(d.english);
    return d.catalog.get("soccer.", 1, award.team);
  }

  private static boolean matches(Match.Team team, String source) {
    if (team == null) return false;
    if (Subject.fold(team.en).equals(source)) return true;
    // Provider short form, accepted only with the same ID in this player's career.
    return team.id.equals("93") && ("athbilbao".equals(source) || "athleticbilbao".equals(source));
  }

  static Match.Team honourTeam(Catalog names, Directory.Entry e, Archive.Award award) {
    String year = HonourList.year(award.years);
    if (names == null || award.team.isEmpty() || year.isEmpty()) return null;
    int edition = Integer.parseInt(year);
    League l = League.of(award.competition);
    if (l == null) l = award.league;
    if (l != null && !e.league.sport().equals(l.sport())) return null;
    String source = Subject.fold(award.team);
    if (source.isEmpty()) return null;
    Match.Team found = null;
    if (e.league.basketball()) {
      for (int i = 1; i <= 30; i++) {
        Match.Team team = SeasonAwards.team(names, League.NBA, String.valueOf(i), edition);
        if (team == null || !Subject.fold(team.en).equals(source)) continue;
        if (found != null && !team.id.equals(found.id)) return null;
        found = team;
      }
      return found;
    }
    Archive.Bio bio = e.shownBio();
    if (bio == null) return null;
    for (Archive.Side side : Archive.Side.values()) {
      boolean national = side == Archive.Side.NATIONAL;
      if (side == Archive.Side.OTHER || l != null && l.nationalTeams() != national) continue;
      for (CareerTeams.Stint stint : bio.spells(side)) {
        if (!stint.valid || edition < stint.start || edition > stint.end
            || !matches(stint.team, source)) continue;
        if (found != null && !stint.team.id.equals(found.id)) return null;
        League scope = l == null ? stint.route : l;
        if (scope == null) scope = national ? League.WORLD : League.PREMIER;
        if (scope.basketball() || scope.nationalTeams() != national) continue;
        Match.Team dated = SeasonAwards.team(names, scope, stint.team.id, edition);
        found = dated == null ? stint.team : dated;
      }
    }
    return found;
  }

  static SemanticRow awardYear(String year, String side, Match.Team team) {
    return (p, x, y, w, h, active) -> {
      float cy = y + h / 2;
      p.left(year, x + 40, cy, 244, 31, p.blue);
      if (team != null) p.badge(team, x + 329, cy, 61);
      if (side.isEmpty()) p.left(p.t("未注明球队", "Team not listed"), x + 383, cy, w - 451, 25, p.muted);
      else p.teamLabel(side, x + 383, cy, w - 451, 30, p.ink);
      Icon.RIGHT.draw(p.s, x + w - 36, cy, 28, active ? p.blue : p.muted);
      return true;
    };
  }

  static String basis(Deck d, Directory.Entry e) {
    return !e.league.basketball() || e.totals && e.hasTotals()
        ? d.tr("累计", "Totals") : d.tr("场均", "Per game");
  }

  static String span(String period) {
    if (!period.matches("[0-9]{4}-[0-9]{2}-[0-9]{2} – [0-9]{4}-[0-9]{2}-[0-9]{2}")) return period;
    String start = period.substring(0, 10), end = period.substring(13);
    if (start.equals(end)) return start;
    if (start.regionMatches(0, end, 0, 4)) return start + "–" + end.substring(5);
    return start.substring(2) + "–" + end.substring(2);
  }

  static SemanticRow split(String name, String note, Match.Team team, String[] labels,
      Archive.Season source, boolean summary) {
    return (p, x, y, w, h, active) -> {
      float cy = y + h / 2;
      if (team != null) p.badge(team, x + 42, cy, 51);
      float inset = team == null ? 24 : 80;
      p.left(name, x + inset, cy - 16, 294 - inset, 25, summary ? p.blue : p.ink);
      p.left(span(note), x + inset, cy + 17, 294 - inset, 20, p.muted);
      boolean heading = summary || p.d.menu.items.size() > MenuLayout.ROWS;
      float step = (w - 320) / labels.length;
      p.s.line(x + 302, y + 14, x + 302, y + h - 14, 2, p.soft);
      for (int i = 0; i < labels.length; i++) {
        float cx = x + 309 + (i + .5f) * step;
        String value = source == null || i >= source.values.length ? "–" : source.values[i];
        if (heading) p.mid(labels[i], cx, cy - 17, step - 3, 21, p.muted);
        p.mid(value, cx, heading ? cy + 15 : cy, step - 5, 26, summary ? p.blue : p.ink);
      }
      return true;
    };
  }
}
