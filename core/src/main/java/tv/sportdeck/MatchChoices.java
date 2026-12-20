package tv.sportdeck;

import static tv.sportdeck.Match.*;

import java.util.*;

/** Player selection scoped to the active game. */
final class MatchChoices {
  final Deck d;
  String[] pair = {"", ""};
  String game = "", athlete = "", shotTitle = "";
  int period, side = -1;

  MatchChoices(Deck d) {
    this.d = d;
  }

  void reset(Match m) {
    game = m.key;
    pair[0] = pair[1] = "";
    all();
  }

  void all() {
    period = 0;
    side = -1;
    athlete = shotTitle = "";
  }

  boolean custom() {
    return !pair[0].isEmpty();
  }

  boolean filtered() {
    return period > 0 || side >= 0;
  }

  String t(String cn, String en) {
    return d.tr(cn, en);
  }

  Player player(Detail detail, int i, int index) {
    if (detail.key.equals(game) && custom()) {
      Player[] players = new Player[2];
      for (int a = 0; a < 2; a++)
        for (Player p : detail.sides[a].players) if (p.id.equals(pair[a])) players[a] = p;
      return players[i];
    }
    return detail.player(i, index);
  }

  String id(Detail detail, int i) {
    Player p = player(detail, i, d.extra);
    return p == null ? "" : p.id;
  }

  boolean pairMenu(Detail detail) {
    if (detail == null || d.current().state == State.PRE) return false;
    int fixed = d.playerSide;
    Player p = player(detail, fixed, d.extra);
    if (p == null || p.id.isEmpty() || detail.sides[1 - fixed].players.isEmpty()) return false;
    d.menu.start(Icon.SWAP, t("固定  ", "Keep  ") + p.en);
    d.menu.add(
        Icon.SYNC,
        t("恢复默认对位", "Reset matchup"),
        () -> {
          pair[0] = pair[1] = "";
          d.profiles = false;
        });
    for (Player other : detail.sides[1 - fixed].players)
      if (!other.id.isEmpty()) {
        d.menu
            .add(
                Icon.JERSEY,
                other.en,
                () -> {
                  pair[fixed] = p.id;
                  pair[1 - fixed] = other.id;
                  d.profiles = false;
                })
            .player(d.current().league, other)
            .detail(d.current().team(1 - fixed).name(d.english))
            .value(other.position)
            .current(other.id.equals(pair[1 - fixed]));
      }
    return true;
  }

  boolean filtered(int team) {
    return period > 0 || side == team;
  }

  boolean include(int i, Shot a) {
    return a.visible()
        && (period == 0 || a.period == period)
        && (side < 0 || i == side && a.player.equals(athlete));
  }

  boolean shotMenu(Detail info) {
    if (info == null) return false;
    Set<Integer> periods = new TreeSet<>();
    for (Side team : info.sides)
      for (Shot shot : team.shots) {
        if (shot.visible() && shot.period > 0) periods.add(shot.period);
      }
    d.menu.start(Icon.TARGET, t("有坐标的投篮", "Located shots"));
    d.menu
        .add(Icon.TARGET, t("全场 · 两队", "Full game · Both teams"), this::all)
        .current(period == 0 && side < 0);
    for (int value : periods)
      d.menu
          .add(
              Icon.CLOCK,
              LeadPlot.label(value),
              () -> {
                all();
                period = value;
                shotTitle = LeadPlot.label(value);
              })
          .current(period == value);
    for (int slot = 0; slot < 2; slot++) {
      final int j = d.current().sideAt(slot);
      final int team = j;
      Set<String> ids = new HashSet<>();
      for (Shot shot : info.sides[j].shots)
        if (shot.visible() && shot.period > 0 && !shot.player.isEmpty()) ids.add(shot.player);
      for (Player p : info.sides[j].players)
        if (ids.contains(p.id))
          d.menu
              .add(
                  Icon.JERSEY,
                  p.en,
                  () -> {
                    all();
                    side = team;
                    athlete = p.id;
                    shotTitle = p.en;
                  })
              .player(d.current().league, p)
              .value(d.current().team(j).abbr)
              .current(side == j && athlete.equals(p.id));
    }
    if (d.menu.items.size() < 2) d.menu.close();
    return d.menu.active();
  }

  boolean field(Detail detail) {
    if (detail == null) return false;
    d.menu.start(Icon.TACTICS, t("场上球员", "On the field"));
    for (int i = 0; i < 2; i++) {
      final int j = i;
      Side s = detail.sides[i];
      if (!s.verifiedLineup.isEmpty())
        d.menu
            .add(
                Icon.SHIELD,
                d.current().team(i).name(d.english),
                () -> {
                  d.menu.start(Icon.SHIELD, d.current().team(j).name(d.english));
                  for (String name : s.verifiedLineup) d.menu.add(Icon.JERSEY, name, () -> {});
                })
            .team(d.current().team(i))
            .value("" + s.verifiedLineup.size());
    }
    return d.menu.active();
  }
}
