package tv.sportdeck;

import static tv.sportdeck.Deck.*;

/** One level of drill-down, including temporary filters for the originating match. */
final class Visit {
  final Studio.Screen screen;
  final Directory.Entry entry, parent;
  final Match game;
  final Page base, from;
  final boolean bar, profile, navActive, person, shooting, events, team;
  final int tab, extra, col, side, selected, quarter, eventPage, period, shotSide;
  final String home, away, athlete, shotTitle, identity;

  Visit(Deck d, boolean person) {
    this.person = person;
    screen = d.studio.screen;
    entry = d.directory.current;
    parent = d.directory.parent;
    game = d.held;
    base = d.page;
    from = d.origin;
    bar = d.tools;
    profile = d.profiles;
    navActive = d.navigation;
    shooting = d.shooting;
    tab = d.tab;
    extra = d.extra;
    col = d.col;
    side = d.playerSide;
    selected = d.pick;
    quarter = d.leadPeriod;
    team = d.pickTeam;
    events = d.detailControls.focusEvents;
    eventPage = d.detailControls.eventPage;
    MatchChoices c = d.choices;
    identity = c.game;
    period = c.period;
    shotSide = c.side;
    home = c.pair[0];
    away = c.pair[1];
    athlete = c.athlete;
    shotTitle = c.shotTitle;
  }

  void restore(Deck d) {
    d.held = game;
    d.page = base;
    d.origin = from;
    d.tab = tab;
    d.extra = extra;
    d.col = col;
    d.playerSide = side;
    d.pick = selected;
    d.pickTeam = team;
    d.directory.parent = parent;
    d.directory.current = entry;
    d.tools = bar;
    d.profiles = profile;
    d.shooting = shooting;
    d.leadPeriod = quarter;
    d.navigation = navActive;
    d.detailControls.focusEvents = events;
    d.detailControls.eventPage = eventPage;
    MatchChoices c = d.choices;
    c.game = identity;
    c.period = period;
    c.side = shotSide;
    c.pair[0] = home;
    c.pair[1] = away;
    c.athlete = athlete;
    c.shotTitle = shotTitle;
    d.studio.screen = screen;
    d.studio.rebuild();
  }
}
